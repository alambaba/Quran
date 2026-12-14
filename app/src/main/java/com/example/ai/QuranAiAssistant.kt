package com.example.ai

import android.content.Context
import android.util.Log
import com.example.model.AyahItem
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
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
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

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

  private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel {
    ensureFirebaseReady()
    return Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig =
        generationConfig {
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
      systemInstruction = systemInstructionContent,
    )
  }

  private val primaryModel: GenerativeModel by lazy {
    // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; use LOW.
    createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
  }

  private val fallbackModel: GenerativeModel by lazy {
    createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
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
