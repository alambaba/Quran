package com.example.ai

import android.content.Context
import android.util.Log
import com.example.model.AyahItem
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject

class QuranSindhiWordTranslator(context: Context) {

  companion object {
    private const val TAG = "QuranSindhiWordTranslator"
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
  }

  private val appContext: Context = context.applicationContext

  private fun isFirebaseReady(): Boolean {
    if (runCatching { FirebaseApp.getInstance() }.isSuccess) return true
    return runCatching { FirebaseApp.initializeApp(appContext) != null }.getOrDefault(false)
  }

  private val wordBatchSchema =
    Schema.obj(
      properties =
        mapOf(
          "ayahs" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "ayahNumber" to
                        Schema.integer(description = "The numberInSurah of the Ayah"),
                      "words" to
                        Schema.array(
                          items =
                            Schema.obj(
                              properties =
                                mapOf(
                                  "position" to
                                    Schema.integer(description = "1-based word position in the Ayah"),
                                  "sindhi" to
                                    Schema.string(
                                      description =
                                        "Accurate, idiomatic Quranic Sindhi (سنڌي) word-by-word meaning matching Alfaz-ul-Quran and Maulana Taj Mehmood Amroti"
                                    ),
                                )
                            )
                        ),
                    )
                )
            )
        )
    )

  private val translatorSystemInstruction by lazy {
    content {
      text(
        """
        You are an expert Quranic Arabic-to-Sindhi linguist specializing in word-by-word Quran translation (Alfaz-ul-Quran and Maulana Taj Mehmood Amroti's Sindhi translation & authentic Arabi-Sindhi Lughat).
        Task: For each Ayah and each numbered Arabic word, provide the exact, natural, grammatical Sindhi (سنڌي) word-by-word meaning.
        Rules:
        1. Output pure, authentic Sindhi script (سنڌي: سنڌي گرامر ۽ لفظ، جيئن الفاظ القرآن ۽ مولانا تاج محمود امروٽي جي ترجمي ۾ هوندو آهي).
        2. NEVER output Urdu words or Urdu postpositions (never use: کو، کا، کی، کے، ہے، ہیں، میں، سے، پر، تمہیں، انہوں، اس نے، ہم نے). Use proper Sindhi equivalents (کي، جو، جي، جا، آهي، آهن، ۾، کان/مان، تي، توهان کي، هنن، هن، اسان).
        3. Keep each word's Sindhi meaning concise (1 to 4 words) and faithful to the exact Arabic word morphology (prefixes وَ=۽، فَ=پوءِ، بِ=سان، لِ=لاءِ، suffixes هُ=سندس/ان جو، هُمْ=انهن جو، كُمْ=توهان جو، نَا=اسان جو، tense and person).
        4. Cross-check against the provided authentic Sindhi Ayah translation, dictionary hints, and Urdu/English glosses so every word meaning fits smoothly into the verse.
        5. Return one entry for every single word position given in each Ayah.
        """.trimIndent()
      )
    }
  }

  private fun createConfig(level: ThinkingLevel) = generationConfig {
    responseMimeType = "application/json"
    responseSchema = wordBatchSchema
    maxOutputTokens = 8192
    thinkingConfig = thinkingConfig { thinkingLevel = level }
  }

  private val primaryModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = createConfig(ThinkingLevel.LOW),
      systemInstruction = translatorSystemInstruction,
    )
  }

  private val fallbackModel: GenerativeModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = createConfig(ThinkingLevel.MINIMAL),
      systemInstruction = translatorSystemInstruction,
    )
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
      Log.w(TAG, "Primary WBW model timed out; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary WBW model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  /**
   * Returns map of `ayahNumberInSurah -> (wordPosition -> authenticSindhiWordMeaning)`.
   * Returns emptyMap() cleanly if Firebase is unavailable or offline.
   */
  suspend fun translateBatch(
    surahNumber: Int,
    ayahs: List<AyahItem>,
  ): Map<Int, Map<Int, String>> {
    if (ayahs.isEmpty() || !isFirebaseReady()) return emptyMap()

    val prompt =
      buildString {
        appendLine("Surah $surahNumber — Translate every numbered Arabic word into authentic Quranic Sindhi (سنڌي):")
        ayahs.forEach { ayah ->
          if (ayah.words.isEmpty()) return@forEach
          appendLine()
          appendLine("Ayah ${ayah.numberInSurah}:")
          ayah.sindhiText?.takeIf { it.isNotBlank() }?.let {
            appendLine("Authentic Sindhi Translation (Amroti): $it")
          }
          appendLine("Words:")
          ayah.words.forEach { w ->
            val ur = w.urduTranslation?.takeIf { it.isNotBlank() } ?: ""
            val en = w.englishTranslation?.takeIf { it.isNotBlank() } ?: ""
            val dict = w.dictionaryMeaning?.takeIf { it.isNotBlank() } ?: ""
            append("  ${w.position}. ${w.arabicWord}")
            if (ur.isNotEmpty() || en.isNotEmpty() || dict.isNotEmpty()) {
              append(" [")
              if (ur.isNotEmpty()) append("ur: $ur; ")
              if (en.isNotEmpty()) append("en: $en; ")
              if (dict.isNotEmpty()) append("ar-sd dict: $dict")
              append("]")
            }
            appendLine()
          }
        }
      }

    return try {
      val jsonString =
        runWithFallback { model ->
          val buffer = StringBuilder()
          model.generateContentStream(prompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
          }
          buffer.toString()
        }
      if (jsonString.isBlank()) return emptyMap()

      val root = JSONObject(jsonString)
      val ayahsArray = root.optJSONArray("ayahs") ?: return emptyMap()
      buildMap {
        for (i in 0 until ayahsArray.length()) {
          val ayahObj = ayahsArray.optJSONObject(i) ?: continue
          val ayahNum = ayahObj.optInt("ayahNumber", 0)
          if (ayahNum <= 0) continue
          val wordsArray = ayahObj.optJSONArray("words") ?: continue
          val wordMap =
            buildMap {
              for (j in 0 until wordsArray.length()) {
                val wObj = wordsArray.optJSONObject(j) ?: continue
                val pos = wObj.optInt("position", 0)
                val sd = wObj.optString("sindhi").trim()
                if (pos > 0 && sd.isNotEmpty()) {
                  put(pos, sd)
                }
              }
            }
          if (wordMap.isNotEmpty()) {
            put(ayahNum, wordMap)
          }
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "AI word-by-word Sindhi enrichment failed for Surah $surahNumber", e)
      emptyMap()
    }
  }
}
