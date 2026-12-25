package com.example.ai

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.model.AyahItem
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "QuranAiAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L
private const val TOTAL_BUDGET_MS = 80_000L

private val NON_TRANSIENT_AUTH_REGEX = Regex("\\b(?:401|403)\\b")

data class GeminiChatMessage(
  val id: String,
  val isUser: Boolean,
  val text: String,
)

sealed interface GeminiUiState {
  data object Idle : GeminiUiState

  data object Loading : GeminiUiState

  data class Streaming(val text: String) : GeminiUiState

  data class Success(val text: String) : GeminiUiState

  data class Error(val message: String) : GeminiUiState
}

class QuranAiAssistant(context: Context) {

  private val appContext: Context = context.applicationContext

  @Suppress("DiscouragedApi")
  private fun ensureFirebaseReady() {
    var initException: Throwable? = null
    if (runCatching { FirebaseApp.getInstance() }.isFailure) {
      val initResult = runCatching { FirebaseApp.initializeApp(appContext) }
      initException = initResult.exceptionOrNull()
      if (initException != null) {
        Log.e(TAG, "FirebaseApp.initializeApp failed", initException)
      }
    }
    val instanceCheck = runCatching { FirebaseApp.getInstance() }
    if (instanceCheck.isFailure) {
      val appIdResId =
        appContext.resources.getIdentifier("google_app_id", "string", appContext.packageName)
      val hasGoogleAppId =
        appIdResId != 0 && runCatching { appContext.getString(appIdResId).isNotBlank() }.getOrDefault(false)
      Log.e(
        TAG,
        "FirebaseApp.getInstance() unavailable (hasGoogleAppId=$hasGoogleAppId)",
        instanceCheck.exceptionOrNull() ?: initException,
      )
      val reason =
        if (!hasGoogleAppId) {
          "هن APK جي بلڊ ۾ google-services.json شامل نه هئي. جيڪڏهن توهان GitHub تان APK ٺاهيو آهي ته Secrets ۾ GOOGLE_SERVICES_JSON شامل ڪريو، يا AI Studio مان نئين APK ڊائون لوڊ ڪريو."
        } else {
          val detail = initException?.localizedMessage ?: instanceCheck.exceptionOrNull()?.localizedMessage
          if (!detail.isNullOrBlank()) {
            "Firebase شروع نه ٿي سگهيو: $detail"
          } else {
            "Firebase شروع نه ٿي سگهيو — مهرباني ڪري ايپ ٻيهر شروع ڪريو."
          }
        }
      throw IllegalStateException(reason)
    }
  }

  private val systemInstructionContent: Content by lazy {
    content {
      text(
        """
        You are a respectful, knowledgeable Quran study and Tafsir assistant inside a Quran recitation app.
        Help users understand Ayahs, authentic Tafsir context, vocabulary, themes, Duas, and general Islamic or Quranic questions accurately and concisely.
        Rules:
        - Answer in the same language the user uses in their question (Sindhi سنڌي, Urdu اردو, Arabic العربية, or English). Only use the fallback app language if the language is unclear or for short topic labels.
        - When referencing a Quran Ayah, quote the Arabic text accurately with Surah and Ayah number.
        - If the user asks a general question unrelated to the currently open Surah, answer their question directly instead of forcing it onto the open Surah.
        - Keep formatting simple, well-structured, and readable for elderly users without unnecessary jargon.
        - Never fabricate Hadith references, chains, or Tafsir citations; if something has scholarly differences, state that briefly and respectfully.
        """.trimIndent()
      )
    }
  }

  private data class AiAttempt(val modelName: String, val level: ThinkingLevel?)

  // Tried in order. Some models reject certain thinking levels with HTTP 400, so every model is
  // also tried without a thinking config. Order: best quality first, widest compatibility last.
  private val attempts =
    listOf(
      AiAttempt("gemini-4-hydrogen", ThinkingLevel.LOW),
      AiAttempt("gemini-4-hydrogen", null),
      AiAttempt("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL),
      AiAttempt("gemini-3.5-flash-lite", null),
      AiAttempt("gemini-3.1-flash-lite", null),
    )

  private val modelCache = HashMap<AiAttempt, GenerativeModel>()

  private fun modelFor(attempt: AiAttempt): GenerativeModel =
    synchronized(modelCache) {
      modelCache.getOrPut(attempt) {
        ensureFirebaseReady()
        Firebase.ai.generativeModel(
          modelName = attempt.modelName,
          generationConfig =
            attempt.level?.let { lvl ->
              generationConfig { thinkingConfig = thinkingConfig { thinkingLevel = lvl } }
            },
          systemInstruction = systemInstructionContent,
        )
      }
    }

  /** Errors that will fail identically on every model, so trying other models is pointless. */
  private fun isFatalForAllModels(e: Throwable): Boolean {
    val msg = (e.message.orEmpty() + " " + (e.cause?.message.orEmpty())).lowercase()
    return "app check" in msg ||
      "api key" in msg ||
      "permission_denied" in msg ||
      "permission denied" in msg ||
      "has not been used" in msg ||
      "is disabled" in msg ||
      "unauthenticated" in msg ||
      NON_TRANSIENT_AUTH_REGEX.containsMatchIn(msg) ||
      (e is IllegalStateException && ("google-services" in msg || "firebase" in msg))
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    var firstError: Exception? = null
    val deadline = System.currentTimeMillis() + TOTAL_BUDGET_MS
    for ((index, attempt) in attempts.withIndex()) {
      val remaining = deadline - System.currentTimeMillis()
      if (remaining <= 0L) break
      val timeout = minOf(if (index == 0) PRIMARY_TIMEOUT_MS else FALLBACK_TIMEOUT_MS, remaining)
      try {
        return withTimeout(timeout) { block(modelFor(attempt)) }
      } catch (e: TimeoutCancellationException) {
        currentCoroutineContext().ensureActive()
        Log.w(TAG, "Attempt $attempt timed out after ${timeout}ms", e)
        if (firstError == null) firstError = e
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Attempt $attempt failed: ${e.javaClass.simpleName}: ${e.message}", e)
        if (firstError == null) firstError = e
        if (isFatalForAllModels(e)) throw e
      }
    }
    throw firstError ?: IllegalStateException("Gemini: no attempt could be made")
  }

  /** Human-readable (Sindhi) explanation of an AI failure, with the technical detail appended. */
  fun describeFailure(e: Throwable): String {
    val raw = e.message.orEmpty()
    val low = (raw + " " + e.cause?.message.orEmpty()).lowercase()
    val detail =
      "${e.javaClass.simpleName}: ${raw.replace('\n', ' ').take(260)}".trim().trimEnd(':')
    val head =
      when {
        e is IllegalStateException && e.message?.contains("google-services") == true -> e.message.orEmpty()
        "app check" in low || ("403" in low && "token" in low) -> {
          val token = readAppCheckDebugToken()
          buildString {
            append("App Check تصديق ناڪام ٿي. ")
            if (token != null) {
              append("Firebase Console ← App Check ← Apps ← ايپ جي ٽن ڊٽن ← Manage debug tokens ۾ هي ٽوڪن شامل ڪريو:\n$token")
            } else {
              append("Firebase Console ۾ App Check کي ايپ لاءِ رجسٽر ڪريو يا Enforcement بند ڪريو.")
            }
          }
        }
        "api key" in low || "permission_denied" in low || "permission denied" in low ||
          "has not been used" in low || "is disabled" in low ->
          "Firebase AI Logic فعال ناهي يا API key تي پابندي آهي. Firebase Console ← Build ← AI Logic ۾ Get started ڪريو (Gemini Developer API)، ۽ Google Cloud ۾ API key جي پابندين ۾ Firebase AI Logic API / Generative Language API شامل ڪريو."
        "quota" in low || "429" in low || "resource_exhausted" in low || "rate limit" in low ->
          "هن وقت AI جي حد (quota) پوري ٿي وئي آهي. ٿورو دير کان پوءِ ٻيهر ڪوشش ڪريو."
        "unable to resolve host" in low || "failed to connect" in low || "timeout" in low ||
          "network" in low || "unknownhost" in low ->
          "انٽرنيٽ ڪنيڪشن نه مليو يا سست آهي — نيٽ ورڪ چيڪ ڪري ٻيهر ڪوشش ڪريو."
        else -> "AI کان جواب وٺڻ ۾ مسئلو آيو."
      }
    return "$head\n\n[$detail]"
  }

  /** Debug builds only: the App Check debug secret that must be registered in the Firebase console. */
  private fun readAppCheckDebugToken(): String? {
    if (!BuildConfig.DEBUG) return null
    return runCatching {
        val key = FirebaseApp.getInstance().persistenceKey
        appContext
          .getSharedPreferences("com.google.firebase.appcheck.debug.store.$key", Context.MODE_PRIVATE)
          .getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
      }
      .getOrNull()
      ?.takeIf { it.isNotBlank() }
  }

  private fun buildAlternatingSdkHistory(history: List<GeminiChatMessage>): List<Content> {
    val cleaned = mutableListOf<GeminiChatMessage>()
    for (msg in history) {
      if (msg.text.isBlank()) continue
      if (cleaned.isEmpty()) {
        if (msg.isUser) cleaned.add(msg)
      } else {
        val last = cleaned.last()
        if (last.isUser != msg.isUser) {
          cleaned.add(msg)
        } else if (msg.isUser) {
          // Replace unanswered user turn with latest user turn before a model turn
          cleaned[cleaned.lastIndex] = msg
        }
      }
    }
    // History passed to startChat() must end on a "model" turn before sendMessageStream() sends "user"
    if (cleaned.lastOrNull()?.isUser == true) {
      cleaned.removeAt(cleaned.lastIndex)
    }
    return cleaned.map { msg ->
      content(role = if (msg.isUser) "user" else "model") { text(msg.text) }
    }
  }

  /**
   * Adds Sindhi i'rab (zabar, zer, pesh, shadda) to translation lines. Returns one entry per input
   * line, or null for lines the model did not return. The caller must verify the words are unchanged.
   */
  suspend fun addSindhiHarakat(lines: List<String>): List<String?> {
    ensureFirebaseReady()
    val prompt =
      buildString {
        append("هيٺ قرآن جي سنڌي ترجمي جون سٽون آهن. هر سٽ ۾ ساڳيا لفظ، ساڳيو ترتيب ۽ ساڳيو معنيٰ رکي ")
        append("رڳو سنڌي اُچار لاءِ ضروري اعراب (زبر، زير، پيش، تشديد، جزم) شامل ڪريو. ")
        append("ڪو لفظ نه وڌايو، نه گھٽايو، نه بدلايو. ضروري نه هجي ته لفظ تي اعراب نه لڳايو. ")
        append("جواب ۾ رڳو سٽون ڏيو، هر سٽ نئين لڪير تي، فارميٽ: نمبر|متن. ڪابه وضاحت نه لکو.\n\n")
        lines.forEachIndexed { i, t -> append("${i + 1}|${t.replace('\n', ' ')}\n") }
      }
    val reply = runWithFallback { model -> model.generateContent(prompt).text.orEmpty() }
    val out = arrayOfNulls<String>(lines.size)
    reply.lines().forEach { line ->
      val bar = line.indexOf('|')
      if (bar > 0) {
        val idx = line.substring(0, bar).trim().toIntOrNull()?.minus(1)
        if (idx != null && idx in out.indices) out[idx] = line.substring(bar + 1).trim()
      }
    }
    return out.toList()
  }

  suspend fun streamChatTurn(
    history: List<GeminiChatMessage>,
    userPrompt: String,
    onDelta: (accumulatedText: String) -> Unit,
  ): String {
    ensureFirebaseReady()
    val sdkHistory = buildAlternatingSdkHistory(history)
    return runWithFallback { model ->
      val chat = model.startChat(history = sdkHistory)
      val accumulated = StringBuilder()
      chat.sendMessageStream(userPrompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          accumulated.append(delta)
          onDelta(accumulated.toString())
        }
      }
      accumulated.toString()
    }
  }

  fun buildAyahPrompt(
    surah: SurahInfo,
    ayah: AyahItem?,
    language: TranslationLanguage,
    question: String,
  ): String {
    val fallbackLangName =
      when (language) {
        TranslationLanguage.URDU -> "Urdu (اردو)"
        TranslationLanguage.ENGLISH -> "English"
        TranslationLanguage.SINDHI,
        TranslationLanguage.NONE -> "Sindhi (سنڌي)"
      }

    return buildString {
      appendLine("Preferred fallback language if not obvious from the question: $fallbackLangName.")
      if (ayah != null) {
        appendLine("Current Ayah context — Surah ${surah.number}: ${surah.nameArabic} (${surah.englishName}), Ayah ${ayah.numberInSurah}:")
        appendLine(ayah.arabicText)
        ayah.sindhiText?.takeIf { it.isNotBlank() }?.let { appendLine("Sindhi: $it") }
        ayah.urduText?.takeIf { it.isNotBlank() }?.let { appendLine("Urdu: $it") }
        ayah.englishText?.takeIf { it.isNotBlank() }?.let { appendLine("English: $it") }
      } else {
        appendLine("Currently open Surah (use only if the question is about it): Surah ${surah.number}: ${surah.nameArabic} (${surah.englishName}).")
      }
      appendLine()
      append(question)
    }
  }
}
