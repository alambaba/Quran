package com.example.data

import android.content.Context
import android.net.Uri
import com.example.BuildConfig
import com.example.ai.QuranSindhiWordTranslator
import com.example.data.local.CachedAyahEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.QuranDao
import com.example.data.local.QuranDatabase
import com.example.data.remote.ElevenLabsTtsRequest
import com.example.data.remote.ElevenLabsVoiceSettings
import com.example.data.remote.QuranComWordDto
import com.example.data.remote.QuranNetworkClients
import com.example.model.AudioTranslationMode
import com.example.model.AyahItem
import com.example.model.AyahWordItem
import com.example.model.ElevenLabsModelOption
import com.example.model.ElevenLabsVoice
import com.example.model.FavoriteAyahQuickItem
import com.example.model.FavoriteRecitation
import com.example.model.ReaderDisplayMode
import com.example.model.RecitationBookmark
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class MissingElevenLabsKeyException :
  IllegalStateException("ElevenLabs API Key سيٽ ناهي")

class ElevenLabsSynthesisException(
  val httpCode: Int?,
  message: String,
) : IllegalStateException(message)

class QuranRepository(
  private val context: Context,
  private val dao: QuranDao = QuranDatabase.getInstance(context).quranDao(),
) {
  val appContext: Context
    get() = context.applicationContext

  private val prefs by lazy {
    context.applicationContext.getSharedPreferences("quran_reader_prefs", Context.MODE_PRIVATE)
  }

  private val downloadsDir: File by lazy {
    File(context.applicationContext.filesDir, "quran_audio").apply { mkdirs() }
  }

  private val autoSurahAudioDir: File by lazy {
    File(context.applicationContext.filesDir, "quran_auto_audio_cache").apply { mkdirs() }
  }

  private val autoAyahAudioDir: File by lazy {
    File(context.applicationContext.filesDir, "quran_auto_ayah_cache").apply { mkdirs() }
  }

  private val ayahUrlMapCacheDir: File by lazy {
    File(context.applicationContext.filesDir, "quran_url_cache").apply { mkdirs() }
  }

  private val localQarisDir: File by lazy {
    File(context.applicationContext.filesDir, "local_qaris").apply { mkdirs() }
  }

  private val surahAyahsMemoryCache = ConcurrentHashMap<Int, List<AyahItem>>()

  private val elevenLabsCacheDir: File by lazy {
    File(context.applicationContext.cacheDir, "elevenlabs_tts").apply { mkdirs() }
  }

  private val localFavoritesState by lazy {
    MutableStateFlow(loadLocalFavoritesFromPrefs())
  }

  private val localBookmarksState by lazy {
    MutableStateFlow(loadLocalBookmarksFromPrefs())
  }

  private val pinnedFavoriteSurahsState by lazy {
    MutableStateFlow(loadPinnedFavoriteSurahsFromPrefs())
  }

  private val pinnedFavoriteAyahsState by lazy {
    MutableStateFlow(loadPinnedFavoriteAyahsFromPrefs())
  }

  private val sindhiWordTranslator by lazy {
    QuranSindhiWordTranslator(context.applicationContext)
  }

  init {
    ArabicSindhiDictionary.init(context.applicationContext)
    val customIds = getCustomElevenLabsVoices().map { it.voiceId }.toSet()
    if (!prefs.getBoolean("user_clone_voice_removed_v1", false)) {
      val editor = prefs.edit().putBoolean("user_clone_voice_removed_v1", true)
      if (prefs.getString("elevenlabs_voice_id", null) == "TjdkQvz34dpWLztGlIDI") {
        editor.remove("elevenlabs_voice_id")
      }
      if (prefs.getBoolean("user_clone_voice_applied_v1", false) && customIds.isEmpty()) {
        editor.putBoolean("use_elevenlabs_sindhi", false)
      }
      editor.apply()
    }
    if (!prefs.getBoolean("elevenlabs_v4_default_migrated_v1", false)) {
      prefs.edit()
        .putBoolean("elevenlabs_v4_default_migrated_v1", true)
        .putString("elevenlabs_model_id", ElevenLabsModelOption.ELEVEN_V4.modelId)
        .apply()
    }
    if (!prefs.getBoolean("elevenlabs_clone_only_migrated_v1", false)) {
      val legacyBuiltInIds =
        setOf(
          "JBFqnCBsd6RMkjVDRZzb",
          "pNInz6obpgDQGcFmaJgB",
          "TX3LPaxmHKxFdv7VOQHJ",
          "EXAVITQu4vr4xnSDxMaL",
          "21m00Tcm4TlvDq8ikWAM",
        )
      val currentId = prefs.getString("elevenlabs_voice_id", null)?.trim().orEmpty()
      val editor = prefs.edit().putBoolean("elevenlabs_clone_only_migrated_v1", true)
      if (currentId in legacyBuiltInIds || (currentId.isNotEmpty() && currentId !in customIds)) {
        val replacement = customIds.firstOrNull().orEmpty()
        editor.putString("elevenlabs_voice_id", replacement)
        if (replacement.isEmpty()) {
          editor.putBoolean("use_elevenlabs_sindhi", false)
        }
      }
      editor.apply()
    }
  }

  private fun sanitizeApiKey(raw: String?): String {
    var cleaned = raw.orEmpty().trim()
    if ((cleaned.startsWith("\"") && cleaned.endsWith("\"")) ||
      (cleaned.startsWith("'") && cleaned.endsWith("'"))
    ) {
      cleaned = cleaned.substring(1, cleaned.length - 1).trim()
    }
    if (cleaned.startsWith("Bearer ", ignoreCase = true)) {
      cleaned = cleaned.substring(7).trim()
    }
    if (cleaned.startsWith("xi-api-key:", ignoreCase = true)) {
      cleaned = cleaned.substringAfter(':').trim()
    }
    return cleaned.replace("\n", "").replace("\r", "").trim()
  }

  fun getUserElevenLabsApiKey(): String =
    sanitizeApiKey(prefs.getString("user_elevenlabs_api_key", null))

  fun setUserElevenLabsApiKey(apiKey: String) {
    val clean = sanitizeApiKey(apiKey)
    if (clean.isEmpty()) {
      prefs.edit().remove("user_elevenlabs_api_key").apply()
    } else {
      prefs.edit().putString("user_elevenlabs_api_key", clean).apply()
    }
  }

  fun clearUserElevenLabsApiKey() {
    prefs.edit().remove("user_elevenlabs_api_key").apply()
  }

  fun getMaskedUserElevenLabsApiKey(): String {
    val key = getUserElevenLabsApiKey()
    if (key.isEmpty()) return ""
    return if (key.length > 8) "${key.take(5)}••••${key.takeLast(4)}" else "••••${key.takeLast(3)}"
  }

  fun hasBundledElevenLabsApiKey(): Boolean {
    val primary = sanitizeApiKey(BuildConfig.ELEVENLABS_API_KEY)
    if (primary.isNotEmpty() && primary != "MY_ELEVENLABS_API_KEY") return true
    val envFallback = sanitizeApiKey(BuildConfig.ENV_ELEVENLABS_API_KEY)
    return envFallback.isNotEmpty() && envFallback != "MY_ELEVENLABS_API_KEY"
  }

  private fun resolveElevenLabsApiKey(): String {
    val userKey = getUserElevenLabsApiKey()
    if (userKey.isNotEmpty()) {
      return userKey
    }
    val primary = sanitizeApiKey(BuildConfig.ELEVENLABS_API_KEY)
    if (primary.isNotEmpty() && primary != "MY_ELEVENLABS_API_KEY") {
      return primary
    }
    val envFallback = sanitizeApiKey(BuildConfig.ENV_ELEVENLABS_API_KEY)
    if (envFallback.isNotEmpty() && envFallback != "MY_ELEVENLABS_API_KEY") {
      return envFallback
    }
    return ""
  }

  fun hasElevenLabsApiKey(): Boolean = resolveElevenLabsApiKey().isNotEmpty()

  fun isOffScreenPlayEnabled(): Boolean = prefs.getBoolean("off_screen_play", false)

  fun setOffScreenPlayEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("off_screen_play", enabled).apply()
  }

  fun getReaderDisplayMode(): ReaderDisplayMode =
    ReaderDisplayMode.fromCode(prefs.getString("reader_display_mode", null))

  fun setReaderDisplayMode(mode: ReaderDisplayMode) {
    prefs.edit().putString("reader_display_mode", mode.code).apply()
  }

  fun isAutoPhaseFullScreenEnabled(): Boolean =
    prefs.getBoolean("auto_phase_fullscreen_enabled", false)

  fun setAutoPhaseFullScreenEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("auto_phase_fullscreen_enabled", enabled).apply()
  }

  fun getAudioMode(): AudioTranslationMode {
    val saved = prefs.getString("audio_translation_mode", null)
    if (!saved.isNullOrBlank()) {
      return AudioTranslationMode.fromCode(saved)
    }
    if (isUseElevenLabsForSindhi() && getSelectedElevenLabsVoiceId().isNotBlank()) {
      return AudioTranslationMode.ARABIC_THEN_SINDHI
    }
    return AudioTranslationMode.ARABIC_ONLY
  }

  fun setAudioMode(mode: AudioTranslationMode) {
    prefs.edit().putString("audio_translation_mode", mode.code).apply()
  }

  fun isWordByWordEnabled(): Boolean = prefs.getBoolean("word_by_word_enabled", false)

  fun setWordByWordEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("word_by_word_enabled", enabled).apply()
  }

  fun isAutoFitFontEnabled(): Boolean = prefs.getBoolean("auto_fit_font_enabled", true)

  fun setAutoFitFontEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("auto_fit_font_enabled", enabled).apply()
  }

  fun isAudioMuted(): Boolean = prefs.getBoolean("audio_muted", false)

  fun setAudioMuted(muted: Boolean) {
    prefs.edit().putBoolean("audio_muted", muted).apply()
  }

  fun isUseElevenLabsForSindhi(): Boolean {
    val explicitlyDisabled = prefs.getBoolean("use_elevenlabs_explicit_off", false)
    if (explicitlyDisabled) return false
    val saved = prefs.getBoolean("use_elevenlabs_sindhi", false)
    if (saved) return true
    // If user has already added a custom cloned Voice ID and never turned ElevenLabs off, keep it active
    return getSelectedElevenLabsVoiceId().isNotBlank()
  }

  fun setUseElevenLabsForSindhi(enabled: Boolean) {
    prefs.edit()
      .putBoolean("use_elevenlabs_sindhi", enabled)
      .putBoolean("use_elevenlabs_explicit_off", !enabled)
      .apply()
  }

  fun getSelectedElevenLabsVoiceId(): String =
    prefs.getString("elevenlabs_voice_id", null)
      ?.trim()
      ?.takeIf { id -> id.isNotEmpty() && getCustomElevenLabsVoices().any { it.voiceId == id } }
      ?: getCustomElevenLabsVoices().firstOrNull()?.voiceId
      ?: ""

  fun setSelectedElevenLabsVoiceId(voiceId: String) {
    prefs.edit().putString("elevenlabs_voice_id", voiceId.trim()).apply()
  }

  fun getSelectedElevenLabsModelId(): String =
    prefs.getString("elevenlabs_model_id", null)
      ?.takeIf { it.isNotBlank() }
      ?: ElevenLabsModelOption.ELEVEN_V4.modelId

  fun setSelectedElevenLabsModelId(modelId: String) {
    prefs.edit().putString("elevenlabs_model_id", modelId.trim()).apply()
  }

  fun getCustomElevenLabsVoices(): List<ElevenLabsVoice> {
    val raw = prefs.getString("custom_elevenlabs_voices", null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("voiceId").trim()
          val name = obj.optString("name").trim()
          if (id.isNotEmpty()) {
            add(ElevenLabsVoice(voiceId = id, name = name.ifEmpty { id }, isCustom = true))
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  fun saveCustomElevenLabsVoices(voices: List<ElevenLabsVoice>) {
    val arr = JSONArray()
    voices.filter { it.isCustom && it.voiceId.isNotBlank() }.forEach { voice ->
      arr.put(
        JSONObject()
          .put("voiceId", voice.voiceId.trim())
          .put("name", voice.name.trim())
      )
    }
    prefs.edit().putString("custom_elevenlabs_voices", arr.toString()).apply()
  }

  suspend fun synthesizeSindhiElevenLabsAudio(
    cacheKey: String,
    text: String,
    voiceId: String,
    modelId: String,
    forceRefresh: Boolean = false,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      try {
        if (!hasElevenLabsApiKey()) {
          return@withContext Result.failure(MissingElevenLabsKeyException())
        }
        val cleanVoiceId = voiceId.trim()
        val cleanText = text.trim()
        if (cleanVoiceId.isEmpty() || cleanText.isEmpty()) {
          return@withContext Result.failure(IllegalArgumentException("آواز ID يا متن خالي آهي"))
        }

        val safeVoice = cleanVoiceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeModel = modelId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeKey = cacheKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val destFile = File(elevenLabsCacheDir, "${safeVoice}_${safeModel}_${safeKey}.mp3")
        if (!forceRefresh && destFile.exists() && destFile.length() > 0L) {
          return@withContext Result.success(destFile)
        }

        val apiKey = resolveElevenLabsApiKey()
        if (apiKey.isEmpty()) {
          return@withContext Result.failure(MissingElevenLabsKeyException())
        }
        val attempts =
          buildList {
            add(modelId to ElevenLabsVoiceSettings())
            add(modelId to null)
            if (modelId != ElevenLabsModelOption.ELEVEN_V3.modelId) {
              add(ElevenLabsModelOption.ELEVEN_V3.modelId to null)
            }
            if (modelId != ElevenLabsModelOption.MULTILINGUAL_V2.modelId) {
              add(ElevenLabsModelOption.MULTILINGUAL_V2.modelId to ElevenLabsVoiceSettings())
            }
          }

        var lastError: Exception? = null
        val tempFile = File(elevenLabsCacheDir, "${safeVoice}_${safeModel}_${safeKey}.part")

        for ((candidateModel, candidateSettings) in attempts) {
          try {
            val responseBody =
              QuranNetworkClients.elevenLabsApi.synthesizeSpeech(
                voiceId = cleanVoiceId,
                apiKey = apiKey,
                body =
                  ElevenLabsTtsRequest(
                    text = cleanText,
                    modelId = candidateModel,
                    voiceSettings = candidateSettings,
                  ),
              )
            if (tempFile.exists()) tempFile.delete()
            responseBody.byteStream().use { input ->
              FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
                output.flush()
              }
            }
            if (!tempFile.exists() || tempFile.length() == 0L) {
              throw ElevenLabsSynthesisException(null, "ElevenLabs آڊيو فائل خالي آهي")
            }
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
              tempFile.copyTo(destFile, overwrite = true)
              tempFile.delete()
            }
            return@withContext Result.success(destFile)
          } catch (e: CancellationException) {
            throw e
          } catch (http: HttpException) {
            val code = http.code()
            val detail = parseElevenLabsHttpError(http)
            lastError = ElevenLabsSynthesisException(code, detail)
            // Stop immediately on auth / quota / missing-voice errors where switching models won't help
            val isUnrecoverable =
              code == 401 ||
                code == 402 ||
                code == 403 ||
                code == 429 ||
                detail.contains("voice_not_found", ignoreCase = true) ||
                detail.contains("voice does not exist", ignoreCase = true)
            if (isUnrecoverable) {
              break
            }
          } catch (e: Exception) {
            lastError = e
            break
          }
        }
        Result.failure(lastError ?: ElevenLabsSynthesisException(null, "ElevenLabs آڊيو ناڪام ٿيو"))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  private fun parseElevenLabsHttpError(http: HttpException): String {
    val code = http.code()
    val rawBody = runCatching { http.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
    val extracted =
      runCatching {
        if (rawBody.isBlank()) return@runCatching ""
        val json = JSONObject(rawBody)
        val detail = json.opt("detail")
        when (detail) {
          is JSONObject -> {
            val status = detail.optString("status").trim()
            val msg = detail.optString("message").trim()
            listOf(status, msg).filter { it.isNotEmpty() }.joinToString(": ")
          }
          is String -> detail.trim()
          else -> json.optString("message").trim()
        }
      }.getOrDefault("")
    return when {
      extracted.isNotEmpty() -> "HTTP $code: $extracted"
      rawBody.isNotBlank() -> "HTTP $code: ${rawBody.take(160)}"
      else -> "HTTP $code"
    }
  }

  fun observeDownloadedSurahs(): Flow<List<DownloadedSurahEntity>> = dao.observeDownloadedSurahs()

  fun downloadKey(
    reciterId: String,
    surahNumber: Int,
    language: TranslationLanguage,
  ): String = "${reciterId}_${surahNumber}_${language.code}"

  private fun safeToken(raw: String): String =
    raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "item" }

  fun getLocalCustomReciters(): List<Reciter> {
    val raw = prefs.getString("local_custom_reciters_v1", null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id").trim()
          val name = obj.optString("name").trim()
          if (id.isBlank() || name.isBlank()) continue
          val tracksObj = obj.optJSONObject("tracks") ?: JSONObject()
          val surahSet = mutableSetOf<Int>()
          val keys = tracksObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            val sNum = k.substringBefore("_").toIntOrNull()
            val path = tracksObj.optString(k).trim()
            if (sNum != null && sNum in 1..114 && path.isNotEmpty() && File(path).exists()) {
              surahSet.add(sNum)
            }
          }
          add(
            Reciter(
              id = id,
              name = name,
              riwayat = obj.optString("riwayat").trim().ifBlank { "مقامي قاري رڪارڊنگ" },
              serverUrl = "",
              availableSurahs = surahSet.ifEmpty { (1..114).toSet() },
              countrySindhi = obj.optString("countrySindhi").trim().ifBlank { "سنڌ / مقامي" },
              isLocalCustom = true,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  fun createTempLocalQariRecordingFile(): File {
    val dir = File(context.applicationContext.cacheDir, "local_qari_recordings").apply { mkdirs() }
    return File(dir, "rec_${System.currentTimeMillis()}.m4a")
  }

  suspend fun importAudioUriToTempFile(uri: Uri): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val tempFile = createTempLocalQariRecordingFile()
        context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
          FileOutputStream(tempFile).use { output ->
            input.copyTo(output)
            output.flush()
          }
        } ?: error("آڊيو فائل کولي نه سگهجي")
        if (!tempFile.exists() || tempFile.length() <= 0L) {
          error("آڊيو فائل خالي آهي")
        }
        tempFile
      }
    }

  suspend fun saveLocalQariRecording(
    qariName: String,
    countryOrCity: String,
    surahNumber: Int,
    ayahNumber: Int?,
    sourceAudioFile: File,
  ): Result<Reciter> =
    withContext(Dispatchers.IO) {
      runCatching {
        if (!sourceAudioFile.exists() || sourceAudioFile.length() <= 0L) {
          error("آڊيو رڪارڊنگ موجود ناهي")
        }
        val cleanName = qariName.trim().ifBlank { "مقامي قاري" }
        val cleanCountry = countryOrCity.trim().ifBlank { "سنڌ / مقامي" }
        val cleanSurah = surahNumber.coerceIn(1, 114)
        val cleanAyah = ayahNumber?.takeIf { it >= 1 }

        val raw = prefs.getString("local_custom_reciters_v1", null)
        val arr = if (!raw.isNullOrBlank()) runCatching { JSONArray(raw) }.getOrDefault(JSONArray()) else JSONArray()

        var existingIndex = -1
        var targetId = "local_qari_${System.currentTimeMillis()}"
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          if (obj.optString("name").trim().equals(cleanName, ignoreCase = true)) {
            existingIndex = i
            targetId = obj.optString("id").trim().ifBlank { targetId }
            break
          }
        }

        val trackKey = if (cleanAyah != null) "${cleanSurah}_${cleanAyah}" else "${cleanSurah}_full"
        val ext = sourceAudioFile.extension.lowercase().takeIf { it in setOf("m4a", "mp3", "wav", "aac", "ogg") } ?: "m4a"
        val qariFolder = File(localQarisDir, safeToken(targetId)).apply { mkdirs() }
        val destFile = File(qariFolder, "${trackKey}.$ext")
        sourceAudioFile.copyTo(destFile, overwrite = true)

        val targetObj =
          if (existingIndex >= 0) {
            arr.optJSONObject(existingIndex) ?: JSONObject()
          } else {
            JSONObject()
          }
        val tracks = targetObj.optJSONObject("tracks") ?: JSONObject()
        tracks.put(trackKey, destFile.absolutePath)

        targetObj.put("id", targetId)
        targetObj.put("name", cleanName)
        targetObj.put("countrySindhi", cleanCountry)
        targetObj.put(
          "riwayat",
          if (cleanAyah != null) "مقامي رڪارڊنگ • سورة $cleanSurah آيت $cleanAyah"
          else "مقامي رڪارڊنگ • سورة $cleanSurah"
        )
        targetObj.put("tracks", tracks)

        if (existingIndex >= 0) {
          arr.put(existingIndex, targetObj)
        } else {
          // Put newest local Qari at index 0
          val newArr = JSONArray()
          newArr.put(targetObj)
          for (i in 0 until arr.length()) {
            newArr.put(arr.get(i))
          }
          prefs.edit().putString("local_custom_reciters_v1", newArr.toString()).apply()
          return@runCatching getLocalCustomReciters().first { it.id == targetId }
        }

        prefs.edit().putString("local_custom_reciters_v1", arr.toString()).apply()
        getLocalCustomReciters().first { it.id == targetId }
      }
    }

  suspend fun deleteLocalQari(reciterId: String) =
    withContext(Dispatchers.IO) {
      val raw = prefs.getString("local_custom_reciters_v1", null) ?: return@withContext
      val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return@withContext
      val nextArr = JSONArray()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        if (obj.optString("id") != reciterId) {
          nextArr.put(obj)
        }
      }
      prefs.edit().putString("local_custom_reciters_v1", nextArr.toString()).apply()
      runCatching { File(localQarisDir, safeToken(reciterId)).deleteRecursively() }
    }

  fun getLocalQariSurahAudioPath(reciterId: String, surahNumber: Int): String? {
    val raw = prefs.getString("local_custom_reciters_v1", null) ?: return null
    val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return null
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      if (obj.optString("id") == reciterId) {
        val tracks = obj.optJSONObject("tracks") ?: return null
        val fullPath = tracks.optString("${surahNumber}_full").trim()
        if (fullPath.isNotEmpty() && File(fullPath).exists() && File(fullPath).length() > 0L) {
          return fullPath
        }
      }
    }
    return null
  }

  fun getLocalQariAudioMap(reciterId: String, surahNumber: Int): Map<Int, String> {
    val raw = prefs.getString("local_custom_reciters_v1", null) ?: return emptyMap()
    val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyMap()
    val map = mutableMapOf<Int, String>()
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      if (obj.optString("id") == reciterId) {
        val tracks = obj.optJSONObject("tracks") ?: continue
        val prefix = "${surahNumber}_"
        val keys = tracks.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          if (k.startsWith(prefix)) {
            val ayahNum = k.removePrefix(prefix).toIntOrNull() ?: continue
            val path = tracks.optString(k).trim()
            if (path.isNotEmpty() && File(path).exists() && File(path).length() > 0L) {
              map[ayahNum] = Uri.fromFile(File(path)).toString()
            }
          }
        }
      }
    }
    return map
  }

  suspend fun getLocalAudioPathIfDownloaded(
    reciterId: String,
    surahNumber: Int,
    language: TranslationLanguage,
  ): String? =
    withContext(Dispatchers.IO) {
      getLocalQariSurahAudioPath(reciterId, surahNumber)?.let { return@withContext it }

      val exact = dao.getDownloadByKey(downloadKey(reciterId, surahNumber, language))
      val fallbackNone =
        exact ?: dao.getDownloadByKey(downloadKey(reciterId, surahNumber, TranslationLanguage.NONE))
      val entity =
        fallbackNone
          ?: dao.getDownloadByKey(downloadKey(reciterId, surahNumber, TranslationLanguage.SINDHI))
          ?: dao.getDownloadByKey(downloadKey(reciterId, surahNumber, TranslationLanguage.URDU))
      val path = entity?.localAudioPath
      if (path != null && File(path).exists() && File(path).length() > 0L) {
        return@withContext path
      }

      val autoFile =
        File(autoSurahAudioDir, "${safeToken(reciterId)}_${surahNumber.toString().padStart(3, '0')}.mp3")
      if (isValidAudioFile(autoFile)) {
        autoFile.absolutePath
      } else {
        if (autoFile.exists()) runCatching { autoFile.delete() }
        null
      }
    }

  suspend fun fetchReciters(): List<Reciter> =
    withContext(Dispatchers.IO) {
      val localCustom = getLocalCustomReciters()
      val curated = SurahCatalog.famousFallbackReciters
      try {
        val response = QuranNetworkClients.mp3QuranApi.getReciters(language = "ar")
        val remoteReciters =
          response.reciters.mapNotNull { dto ->
            val moshaf = dto.moshaf.firstOrNull { it.server.isNotBlank() } ?: return@mapNotNull null
            val surahSet =
              moshaf.surahList
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..114 }
                .toSet()
                .ifEmpty { (1..114).toSet() }
            Reciter(
              id = "mp3_${dto.id}",
              name = dto.name.trim(),
              riwayat = moshaf.name.trim().ifBlank { "حفص عن عاصم" },
              serverUrl = moshaf.server.trim(),
              availableSurahs = surahSet,
              countrySindhi = inferReciterCountry(dto.name),
            )
          }
        if (remoteReciters.isEmpty()) {
          localCustom + curated
        } else {
          val curatedNames = curated.map { it.name.take(12) }.toSet()
          val extra = remoteReciters.filter { it.name.take(12) !in curatedNames }
          localCustom + curated + extra
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        localCustom + curated
      }
    }

  private fun inferReciterCountry(name: String): String {
    val n = name.trim()
    return when {
      n.contains("العفاسي") || n.contains("العجمي") || n.contains("الكندري") -> "ڪويت"
      n.contains("السديس") || n.contains("الشريم") || n.contains("المعيقلي") ||
        n.contains("الدوسري") || n.contains("الحذيفي") || n.contains("الغامدي") ||
        n.contains("الجهني") || n.contains("المحيسني") || n.contains("اللحيدان") ||
        n.contains("القطامي") || n.contains("العسيري") || n.contains("بصفر") ||
        n.contains("أخضر") || n.contains("القحطاني") || n.contains("الشاطري") ||
        n.contains("الزهراني") || n.contains("السلطان") -> "سعودي عرب"
      n.contains("عبدالباسط") || n.contains("الحصري") || n.contains("المنشاوي") ||
        n.contains("الطبلاوي") || n.contains("البنا") || n.contains("رفعت") ||
        n.contains("شعيشع") || n.contains("مصطفى إسماعيل") || n.contains("جبريل") ||
        n.contains("العيون الكوشي") -> "مصر"
      n.contains("هزاع") || n.contains("البلوشي") -> "عمان"
      n.contains("فارس عباد") -> "يمن"
      n.contains("الزاكي") || n.contains("الكوشي") -> "مراڪش"
      n.contains("البراك") -> "بحرين"
      else -> "عالم اسلام"
    }
  }

  suspend fun fetchSurahAyahs(surahNumber: Int): Result<List<AyahItem>> =
    withContext(Dispatchers.IO) {
      surahAyahsMemoryCache[surahNumber]?.let { inMemory ->
        if (inMemory.isNotEmpty()) {
          return@withContext Result.success(inMemory)
        }
      }
      try {
        val cached = dao.getCachedAyahs(surahNumber)
        if (cached.isNotEmpty() &&
          cached.any { !it.sindhiText.isNullOrBlank() } &&
          cached.any { !it.englishText.isNullOrBlank() } &&
          cached.first().juz > 0 &&
          cached.all { WordAlignmentHelper.isCurrentWordsJson(it.wordsJson) }
        ) {
          val mapped = cached.map { it.toModel() }
          surahAyahsMemoryCache[surahNumber] = mapped
          return@withContext Result.success(mapped)
        }

        val items = coroutineScope {
          val multiDeferred = async {
            QuranNetworkClients.alQuranCloudApi.getArabicAndUrduSurah(surahNumber)
          }
          val sindhiDeferred = async { fetchSindhiVerses(surahNumber) }

          val multiResp = multiDeferred.await()
          val sindhiMap = sindhiDeferred.await()

          val arabicAyahs = multiResp.data.getOrNull(0)?.ayahs.orEmpty()
          val urduAyahs = multiResp.data.getOrNull(1)?.ayahs.orEmpty()
          val englishAyahs = multiResp.data.getOrNull(2)?.ayahs.orEmpty()
          val urduTextMap = urduAyahs.associate { it.numberInSurah to it.text }
          val englishTextMap = englishAyahs.associate { it.numberInSurah to it.text }

          arabicAyahs.map { ayah ->
            val sindhi = sindhiMap[ayah.numberInSurah]
            val urdu = urduTextMap[ayah.numberInSurah]
            val english = englishTextMap[ayah.numberInSurah]
            val wordItems =
              WordAlignmentHelper.buildAyahWords(
                arabicText = ayah.text,
                urduText = urdu,
                sindhiText = sindhi,
                remoteWords = emptyList(),
                englishText = english,
                remoteEnglishWords = emptyList(),
              )
            AyahItem(
              numberInSurah = ayah.numberInSurah,
              globalNumber = ayah.number,
              arabicText = ayah.text,
              sindhiText = sindhi,
              urduText = urdu,
              englishText = english,
              urduAudioUrl = "https://cdn.islamic.network/quran/audio/64/ur.khan/${ayah.number}.mp3",
              juz = ayah.juz,
              page = ayah.page,
              ruku = ayah.ruku,
              manzil = ayah.manzil,
              hizbQuarter = ayah.hizbQuarter,
              words = wordItems,
            )
          }
        }

        if (items.isNotEmpty()) {
          surahAyahsMemoryCache[surahNumber] = items
          dao.upsertAyahs(
            items.map { item ->
              CachedAyahEntity(
                id = "${surahNumber}_${item.numberInSurah}",
                surahNumber = surahNumber,
                numberInSurah = item.numberInSurah,
                globalNumber = item.globalNumber,
                arabicText = item.arabicText,
                sindhiText = item.sindhiText,
                urduText = item.urduText,
                englishText = item.englishText,
                urduAudioUrl = item.urduAudioUrl,
                juz = item.juz,
                page = item.page,
                ruku = item.ruku,
                manzil = item.manzil,
                hizbQuarter = item.hizbQuarter,
                wordsJson = WordAlignmentHelper.encodeWordsJson(item.words),
              )
            }
          )
        }
        Result.success(items)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val cachedFallback = dao.getCachedAyahs(surahNumber)
        if (cachedFallback.isNotEmpty()) {
          val mapped = cachedFallback.map { it.toModel() }
          surahAyahsMemoryCache[surahNumber] = mapped
          Result.success(mapped)
        } else {
          Result.failure(e)
        }
      }
    }

  suspend fun fetchSingleAyah(
    surahNumber: Int,
    ayahNumber: Int,
  ): Result<AyahItem> =
    withContext(Dispatchers.IO) {
      surahAyahsMemoryCache[surahNumber]
        ?.firstOrNull { it.numberInSurah == ayahNumber }
        ?.let { return@withContext Result.success(it) }

      val cachedRow =
        runCatching {
          dao.getCachedAyahs(surahNumber).firstOrNull { it.numberInSurah == ayahNumber }
        }.getOrNull()
      if (cachedRow != null && !cachedRow.arabicText.isBlank()) {
        return@withContext Result.success(cachedRow.toModel())
      }

      try {
        val resp =
          QuranNetworkClients.alQuranCloudApi.getSingleAyahMultiEdition(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
          )
        val arabicDto = resp.data.getOrNull(0)
        val sindhiText = resp.data.getOrNull(1)?.text?.takeIf { it.isNotBlank() }
        val urduText = resp.data.getOrNull(2)?.text?.takeIf { it.isNotBlank() }
        val englishText = resp.data.getOrNull(3)?.text?.takeIf { it.isNotBlank() }
        val globalNum =
          arabicDto?.number?.takeIf { it > 0 }
            ?: SurahCatalog.globalAyahNumber(surahNumber, ayahNumber)
        val arabicText = arabicDto?.text.orEmpty()
        val item =
          AyahItem(
            numberInSurah = ayahNumber,
            globalNumber = globalNum,
            arabicText = arabicText,
            sindhiText = sindhiText,
            urduText = urduText,
            englishText = englishText,
            urduAudioUrl = "https://cdn.islamic.network/quran/audio/64/ur.khan/$globalNum.mp3",
            juz = arabicDto?.juz ?: 0,
            page = arabicDto?.page ?: 0,
            ruku = arabicDto?.ruku ?: 0,
            manzil = arabicDto?.manzil ?: 0,
            hizbQuarter = arabicDto?.hizbQuarter ?: 0,
            words =
              WordAlignmentHelper.buildAyahWords(
                arabicText = arabicText,
                urduText = urduText,
                sindhiText = sindhiText,
                remoteWords = emptyList(),
                englishText = englishText,
              ),
          )
        Result.success(item)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        // Fallback minimal ayah with exact globalNumber so audio still plays immediately even on limited connectivity
        val globalNum = SurahCatalog.globalAyahNumber(surahNumber, ayahNumber)
        Result.success(
          AyahItem(
            numberInSurah = ayahNumber,
            globalNumber = globalNum,
            arabicText = "",
            sindhiText = null,
            urduText = null,
            englishText = null,
            urduAudioUrl = "https://cdn.islamic.network/quran/audio/64/ur.khan/$globalNum.mp3",
          )
        )
      }
    }

  suspend fun enrichSurahWordsFromQuranCom(
    surahNumber: Int,
    ayahs: List<AyahItem>,
  ): List<AyahItem>? =
    withContext(Dispatchers.IO) {
      if (ayahs.isEmpty()) return@withContext null
      val wordsUrduDeferred = async { fetchChapterWordByWord(surahNumber, "ur") }
      val wordsEnglishDeferred = async { fetchChapterWordByWord(surahNumber, "en") }
      val wordsUrduByAyah = wordsUrduDeferred.await()
      val wordsEnglishByAyah = wordsEnglishDeferred.await()
      if (wordsUrduByAyah.isEmpty() && wordsEnglishByAyah.isEmpty()) return@withContext null

      val updated =
        ayahs.map { ayah ->
          val remoteUr = wordsUrduByAyah[ayah.numberInSurah].orEmpty()
          val remoteEn = wordsEnglishByAyah[ayah.numberInSurah].orEmpty()
          if (remoteUr.isEmpty() && remoteEn.isEmpty()) {
            ayah
          } else {
            val mergedWords =
              WordAlignmentHelper.buildAyahWords(
                arabicText = ayah.arabicText,
                urduText = ayah.urduText,
                sindhiText = ayah.sindhiText,
                remoteWords = remoteUr,
                englishText = ayah.englishText,
                remoteEnglishWords = remoteEn,
              )
            ayah.copy(words = mergedWords)
          }
        }
      surahAyahsMemoryCache[surahNumber] = updated
      updated
    }

  suspend fun enrichSurahWordsWithAi(
    surahNumber: Int,
    ayahs: List<AyahItem>,
    priorityAyah: Int = 1,
    onBatchUpdated: (List<AyahItem>) -> Unit,
  ) =
    withContext(Dispatchers.IO) {
      if (ayahs.isEmpty()) return@withContext
      val cachedByNum = dao.getCachedAyahs(surahNumber).associateBy { it.numberInSurah }
      val pendingAyahs =
        ayahs.filter { ayah ->
          ayah.words.isNotEmpty() &&
            !WordAlignmentHelper.isAiVerifiedWordsJson(cachedByNum[ayah.numberInSurah]?.wordsJson)
        }
      if (pendingAyahs.isEmpty()) return@withContext

      // Prioritize Ayahs from priorityAyah onwards first, then earlier Ayahs
      val orderedPending =
        pendingAyahs.filter { it.numberInSurah >= priorityAyah } +
          pendingAyahs.filter { it.numberInSurah < priorityAyah }

      val currentMap = ayahs.associateBy { it.numberInSurah }.toMutableMap()
      var consecutiveEmpty = 0
      for (batch in orderedPending.chunked(5)) {
        val translatedMap = sindhiWordTranslator.translateBatch(surahNumber, batch)
        if (translatedMap.isEmpty()) {
          consecutiveEmpty++
          if (consecutiveEmpty >= 2) break
          continue
        }
        consecutiveEmpty = 0

        val updatedEntities = mutableListOf<CachedAyahEntity>()
        batch.forEach { ayah ->
          val wordTranslations = translatedMap[ayah.numberInSurah] ?: return@forEach
          val updatedWords =
            ayah.words.map { word ->
              val aiSindhi = wordTranslations[word.position]?.takeIf { it.isNotBlank() }
              if (aiSindhi != null) {
                word.copy(sindhiTranslation = aiSindhi)
              } else {
                word
              }
            }
          val updatedAyah = ayah.copy(words = updatedWords)
          currentMap[ayah.numberInSurah] = updatedAyah

          updatedEntities.add(
            CachedAyahEntity(
              id = "${surahNumber}_${ayah.numberInSurah}",
              surahNumber = surahNumber,
              numberInSurah = ayah.numberInSurah,
              globalNumber = ayah.globalNumber,
              arabicText = ayah.arabicText,
              sindhiText = ayah.sindhiText,
              urduText = ayah.urduText,
              englishText = ayah.englishText,
              urduAudioUrl = ayah.urduAudioUrl,
              juz = ayah.juz,
              page = ayah.page,
              ruku = ayah.ruku,
              manzil = ayah.manzil,
              hizbQuarter = ayah.hizbQuarter,
              wordsJson =
                WordAlignmentHelper.encodeWordsJson(
                  updatedWords,
                  aiVerified = true,
                ),
            )
          )
        }

        if (updatedEntities.isNotEmpty()) {
          dao.upsertAyahs(updatedEntities)
          val emittedList = ayahs.map { currentMap[it.numberInSurah] ?: it }
          surahAyahsMemoryCache[surahNumber] = emittedList
          onBatchUpdated(emittedList)
        }
      }
    }

  private fun isValidAudioFile(file: File): Boolean {
    if (!file.exists() || file.length() < 512L) return false
    return runCatching {
      val head = ByteArray(16)
      val read = file.inputStream().use { it.read(head) }
      if (read <= 0) return@runCatching false
      val prefix = String(head, 0, read, Charsets.UTF_8).trimStart().lowercase()
      !prefix.startsWith("<html") &&
        !prefix.startsWith("<!doctype") &&
        !prefix.startsWith("<?xml") &&
        !prefix.startsWith("{")
    }.getOrDefault(false)
  }

  fun invalidateAutoCachedAudio(
    reciterId: String,
    surahNumber: Int,
    ayahNumber: Int?,
  ) {
    val surahPadded = surahNumber.toString().padStart(3, '0')
    val safeReciter = safeToken(reciterId)
    if (ayahNumber != null) {
      val ayahPadded = ayahNumber.toString().padStart(3, '0')
      val ayahFile = File(autoAyahAudioDir, "${safeReciter}_${surahPadded}_${ayahPadded}.mp3")
      if (ayahFile.exists()) runCatching { ayahFile.delete() }
    } else {
      val fullFile = File(autoSurahAudioDir, "${safeReciter}_${surahPadded}.mp3")
      if (fullFile.exists()) runCatching { fullFile.delete() }
    }
  }

  fun getAutoCachedAyahFileIfExists(
    reciterId: String,
    surahNumber: Int,
    ayahNumber: Int,
  ): File? {
    val surahPadded = surahNumber.toString().padStart(3, '0')
    val ayahPadded = ayahNumber.toString().padStart(3, '0')
    val file = File(autoAyahAudioDir, "${safeToken(reciterId)}_${surahPadded}_${ayahPadded}.mp3")
    if (isValidAudioFile(file)) return file
    if (file.exists()) runCatching { file.delete() }
    return null
  }

  private fun loadCachedUrlMap(reciterId: String, surahNumber: Int): Map<Int, String> {
    val file = File(ayahUrlMapCacheDir, "${safeToken(reciterId)}_${surahNumber}.json")
    if (!file.exists() || file.length() <= 0L) return emptyMap()
    return runCatching {
      val json = JSONObject(file.readText())
      buildMap {
        val keys = json.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val ayahNum = k.toIntOrNull() ?: continue
          val url = json.optString(k).trim()
          if (url.isNotEmpty()) put(ayahNum, url)
        }
      }
    }.getOrDefault(emptyMap())
  }

  private fun persistCachedUrlMap(reciterId: String, surahNumber: Int, map: Map<Int, String>) {
    if (map.isEmpty()) return
    runCatching {
      val file = File(ayahUrlMapCacheDir, "${safeToken(reciterId)}_${surahNumber}.json")
      val json = JSONObject()
      map.forEach { (k, v) -> json.put(k.toString(), v) }
      file.writeText(json.toString())
    }
  }

  private fun resolveCachedAyahUrls(
    reciterId: String,
    surahNumber: Int,
    rawMap: Map<Int, String>,
  ): Map<Int, String> =
    rawMap.mapValues { (ayahNum, url) ->
      getAutoCachedAyahFileIfExists(reciterId, surahNumber, ayahNum)?.let { localFile ->
        Uri.fromFile(localFile).toString()
      } ?: url
    }

  fun resolveSingleAyahAudioUrl(
    surahNumber: Int,
    ayahNumber: Int,
    globalNumber: Int,
    reciter: Reciter,
  ): String? {
    if (reciter.isLocalCustom || reciter.id.startsWith("local_qari_")) {
      return getLocalQariAudioMap(reciter.id, surahNumber)[ayahNumber]
    }
    getAutoCachedAyahFileIfExists(reciter.id, surahNumber, ayahNumber)?.let { localFile ->
      return Uri.fromFile(localFile).toString()
    }
    val diskUrl = loadCachedUrlMap(reciter.id, surahNumber)[ayahNumber]
    if (!diskUrl.isNullOrBlank()) return diskUrl
    return SurahCatalog.directAyahAudioUrl(
      reciter = reciter,
      surahNumber = surahNumber,
      ayahNumber = ayahNumber,
      globalNumber = globalNumber,
    )
  }

  suspend fun fetchReciterAyahAudioMap(
    surahNumber: Int,
    reciter: Reciter,
    ayahs: List<AyahItem>,
  ): Map<Int, String> =
    withContext(Dispatchers.IO) {
      if (reciter.isLocalCustom || reciter.id.startsWith("local_qari_")) {
        return@withContext getLocalQariAudioMap(reciter.id, surahNumber)
      }

      val diskMap = loadCachedUrlMap(reciter.id, surahNumber)
      if (diskMap.isNotEmpty()) {
        return@withContext resolveCachedAyahUrls(reciter.id, surahNumber, diskMap)
      }

      // Compute ayah URLs locally in 0ms whenever reciter EveryAyah folder or edition is known
      val everyAyahFolder = SurahCatalog.resolveEveryAyahFolder(reciter)
      if (!everyAyahFolder.isNullOrBlank()) {
        val surahPadded = surahNumber.toString().padStart(3, '0')
        val generatedMap =
          ayahs.associate { ayah ->
            val ayahPadded = ayah.numberInSurah.toString().padStart(3, '0')
            ayah.numberInSurah to "https://everyayah.com/data/$everyAyahFolder/${surahPadded}${ayahPadded}.mp3"
          }
        persistCachedUrlMap(reciter.id, surahNumber, generatedMap)
        return@withContext resolveCachedAyahUrls(reciter.id, surahNumber, generatedMap)
      }

      val edition = SurahCatalog.resolveAyahEdition(reciter)
      if (!edition.isNullOrBlank()) {
        val directEditionMap =
          ayahs.associate { ayah ->
            ayah.numberInSurah to
              "https://cdn.islamic.network/quran/audio/128/$edition/${ayah.globalNumber}.mp3"
          }
        persistCachedUrlMap(reciter.id, surahNumber, directEditionMap)
        return@withContext resolveCachedAyahUrls(reciter.id, surahNumber, directEditionMap)
      }

      if (reciter.id == "afs" || reciter.serverUrl.isBlank()) {
        val fallbackMap =
          ayahs.associate { ayah ->
            ayah.numberInSurah to
              "https://cdn.islamic.network/quran/audio/128/ar.alafasy/${ayah.globalNumber}.mp3"
          }
        persistCachedUrlMap(reciter.id, surahNumber, fallbackMap)
        resolveCachedAyahUrls(reciter.id, surahNumber, fallbackMap)
      } else {
        emptyMap()
      }
    }

  suspend fun precacheSingleAyahAudio(
    reciter: Reciter,
    surahNumber: Int,
    ayahNumber: Int,
    audioUrl: String,
  ) =
    withContext(Dispatchers.IO) {
      if (reciter.isLocalCustom || reciter.id.startsWith("local_qari_")) return@withContext
      if (audioUrl.isBlank() || audioUrl.startsWith("file://")) return@withContext
      delay(800L)
      val surahPadded = surahNumber.toString().padStart(3, '0')
      val ayahPadded = ayahNumber.toString().padStart(3, '0')
      val destAyah = File(autoAyahAudioDir, "${safeToken(reciter.id)}_${surahPadded}_${ayahPadded}.mp3")
      if (!isValidAudioFile(destAyah)) {
        if (destAyah.exists()) runCatching { destAyah.delete() }
        downloadUrlToFileSilently(audioUrl, destAyah)
      }
    }

  suspend fun precachePlayedSurahAudio(
    reciter: Reciter,
    surah: SurahInfo,
    ayahs: List<AyahItem>,
    arabicAyahAudioMap: Map<Int, String>,
    startAyahNumber: Int = 1,
  ) =
    withContext(Dispatchers.IO) {
      if (reciter.isLocalCustom || reciter.id.startsWith("local_qari_")) return@withContext
      // Let ExoPlayer establish the active ayah stream first before background caching
      delay(1500L)
      val surahPadded = surah.number.toString().padStart(3, '0')
      val safeReciter = safeToken(reciter.id)

      // 1. Pre-cache Ayah-by-Ayah MP3 files starting from startAyahNumber outward
      val orderedAyahs =
        ayahs.filter { it.numberInSurah >= startAyahNumber } +
          ayahs.filter { it.numberInSurah < startAyahNumber }
      for (ayah in orderedAyahs) {
        val rawUrl = arabicAyahAudioMap[ayah.numberInSurah].orEmpty()
        if (rawUrl.isBlank() || rawUrl.startsWith("file://")) continue
        val ayahPadded = ayah.numberInSurah.toString().padStart(3, '0')
        val destAyah = File(autoAyahAudioDir, "${safeReciter}_${surahPadded}_${ayahPadded}.mp3")
        if (!isValidAudioFile(destAyah)) {
          if (destAyah.exists()) runCatching { destAyah.delete() }
          downloadUrlToFileSilently(rawUrl, destAyah)
          delay(120L)
        }
      }

      // 2. Pre-cache full-surah MP3 afterward if reciter provides a serverUrl
      val fullSurahUrl = reciter.surahAudioUrl(surah.number)
      if (fullSurahUrl.isNotBlank()) {
        val destFull = File(autoSurahAudioDir, "${safeReciter}_${surahPadded}.mp3")
        if (!isValidAudioFile(destFull)) {
          if (destFull.exists()) runCatching { destFull.delete() }
          downloadUrlToFileSilently(fullSurahUrl, destFull)
        }
      }
    }

  private fun downloadUrlToFileSilently(url: String, destFile: File) {
    val partFile = File(destFile.parentFile, "${destFile.name}.part")
    runCatching {
      val request =
        Request.Builder()
          .url(url)
          .header("User-Agent", "QuranVision/1.0 (Android)")
          .build()
      QuranNetworkClients.okHttpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return
        val contentType = response.header("Content-Type")?.lowercase().orEmpty()
        if (contentType.startsWith("text/") ||
          contentType.contains("html") ||
          contentType.contains("json") ||
          contentType.contains("xml")
        ) {
          return
        }
        val body = response.body ?: return
        if (partFile.exists()) partFile.delete()
        body.byteStream().use { input ->
          FileOutputStream(partFile).use { output ->
            input.copyTo(output)
            output.flush()
          }
        }
      }
      if (isValidAudioFile(partFile)) {
        if (destFile.exists()) destFile.delete()
        if (!partFile.renameTo(destFile)) {
          partFile.copyTo(destFile, overwrite = true)
          partFile.delete()
        }
      } else {
        partFile.delete()
      }
    }.onFailure { err ->
      runCatching { partFile.delete() }
      if (err is CancellationException) throw err
    }
  }

  private fun CachedAyahEntity.toModel(): AyahItem {
    val decodedWords: List<AyahWordItem> =
      WordAlignmentHelper.decodeWordsJson(wordsJson, sindhiTextFallback = sindhiText).ifEmpty {
        WordAlignmentHelper.buildAyahWords(
          arabicText = arabicText,
          urduText = urduText,
          sindhiText = sindhiText,
          remoteWords = emptyList(),
          englishText = englishText,
        )
      }
    return AyahItem(
      numberInSurah = numberInSurah,
      globalNumber = globalNumber,
      arabicText = arabicText,
      sindhiText = sindhiText,
      urduText = urduText,
      englishText = englishText,
      urduAudioUrl = urduAudioUrl,
      juz = juz,
      page = page,
      ruku = ruku,
      manzil = manzil,
      hizbQuarter = hizbQuarter,
      words = decodedWords,
    )
  }

  private suspend fun fetchChapterWordByWord(
    surahNumber: Int,
    languageCode: String,
  ): Map<Int, List<QuranComWordDto>> {
    return try {
      val firstPage =
        QuranNetworkClients.quranComV4Api.getChapterWords(
          chapterNumber = surahNumber,
          language = languageCode,
          page = 1,
        )
      val allVerses = firstPage.verses.toMutableList()
      val totalPages = firstPage.pagination?.totalPages ?: 1
      if (totalPages > 1) {
        coroutineScope {
          val extraPages =
            (2..totalPages).map { pageNum ->
              async {
                QuranNetworkClients.quranComV4Api.getChapterWords(
                  chapterNumber = surahNumber,
                  language = languageCode,
                  page = pageNum,
                )
              }
            }.awaitAll()
          extraPages.forEach { resp -> allVerses.addAll(resp.verses) }
        }
      }
      buildMap {
        allVerses.forEach { verse ->
          val ayahNum =
            if (verse.verseNumber > 0) {
              verse.verseNumber
            } else {
              verse.verseKey.substringAfter(':', "").toIntOrNull() ?: 0
            }
          if (ayahNum > 0 && verse.words.isNotEmpty()) {
            put(ayahNum, verse.words)
          }
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private suspend fun fetchSindhiVerses(surahNumber: Int): Map<Int, String> {
    try {
      val primary = QuranNetworkClients.alQuranCloudApi.getSindhiSurah(surahNumber)
      val ayahs = primary.data?.ayahs.orEmpty()
      if (ayahs.isNotEmpty()) {
        return ayahs.associate { it.numberInSurah to it.text }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Fallback to fawazahmed0/quran-api Sindhi Taj Mehmood Amroti dataset
    }

    return try {
      val fallback = QuranNetworkClients.fawazQuranApi.getSindhiSurahFallback(surahNumber)
      fallback.chapter.associate { it.verse to it.text }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      emptyMap()
    }
  }

  suspend fun downloadSurahOffline(
    reciter: Reciter,
    surah: SurahInfo,
    language: TranslationLanguage,
    onProgress: (Float) -> Unit,
  ): Result<DownloadedSurahEntity> =
    withContext(Dispatchers.IO) {
      try {
        // Also ensure Surah text + Sindhi/Urdu translations are cached for offline reading
        fetchSurahAyahs(surah.number)

        val safeReciter = reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val fileName = "${safeReciter}_${surah.number.toString().padStart(3, '0')}.mp3"
        val destFile = File(downloadsDir, fileName)
        val tempFile = File(downloadsDir, "$fileName.part")

        val url = reciter.surahAudioUrl(surah.number)
        val request = Request.Builder().url(url).build()
        QuranNetworkClients.okHttpClient.newCall(request).execute().use { response ->
          if (!response.isSuccessful) {
            error("HTTP ${response.code}: ڊائون لوڊ ناڪام ٿيو")
          }
          val body = response.body ?: error("آڊيو فائل خالي آهي")
          val totalBytes = body.contentLength()
          var downloadedBytes = 0L
          val buffer = ByteArray(16 * 1024)

          body.byteStream().use { input ->
            FileOutputStream(tempFile).use { output ->
              while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                output.write(buffer, 0, read)
                downloadedBytes += read
                if (totalBytes > 0L) {
                  onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                } else {
                  onProgress(0.5f)
                }
              }
              output.flush()
            }
          }
        }

        if (destFile.exists()) destFile.delete()
        if (!tempFile.renameTo(destFile)) {
          tempFile.copyTo(destFile, overwrite = true)
          tempFile.delete()
        }

        val entity =
          DownloadedSurahEntity(
            compositeKey = downloadKey(reciter.id, surah.number, language),
            reciterId = reciter.id,
            reciterName = reciter.name,
            surahNumber = surah.number,
            surahName = surah.nameArabic,
            translationLanguage = language.code,
            localAudioPath = destFile.absolutePath,
            fileSizeBytes = destFile.length(),
            downloadedAt = System.currentTimeMillis(),
          )
        dao.upsertDownload(entity)
        onProgress(1f)
        Result.success(entity)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  suspend fun deleteOfflineDownload(entity: DownloadedSurahEntity) =
    withContext(Dispatchers.IO) {
      runCatching { File(entity.localAudioPath).delete() }
      dao.deleteDownload(entity.compositeKey)
    }

  fun favoriteDocId(
    reciterId: String,
    surahNumber: Int,
    language: TranslationLanguage,
  ): String {
    val safeReciterId = reciterId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
    return "${safeReciterId}_${surahNumber}_${language.code}"
  }

  fun ayahBookmarkDocId(surahNumber: Int, ayahNumber: Int): String =
    "ayah_${surahNumber}_$ayahNumber"

  fun observeLocalFavorites(): Flow<List<FavoriteRecitation>> = localFavoritesState.asStateFlow()

  fun observeLocalBookmarks(): Flow<List<RecitationBookmark>> = localBookmarksState.asStateFlow()

  fun observePinnedFavoriteSurahs(): Flow<List<Int>> = pinnedFavoriteSurahsState.asStateFlow()

  fun togglePinnedFavoriteSurah(surahNumber: Int): Boolean {
    val cleanNum = surahNumber.coerceIn(1, 114)
    val current = pinnedFavoriteSurahsState.value
    val added = cleanNum !in current
    val updated =
      if (added) {
        listOf(cleanNum) + current.filterNot { it == cleanNum }
      } else {
        current.filterNot { it == cleanNum }
      }
    pinnedFavoriteSurahsState.value = updated
    persistPinnedFavoriteSurahsToPrefs(updated)
    return added
  }

  fun setPinnedFavoriteSurah(surahNumber: Int, pinned: Boolean) {
    val cleanNum = surahNumber.coerceIn(1, 114)
    val current = pinnedFavoriteSurahsState.value
    val updated =
      if (pinned) {
        if (cleanNum in current) current else listOf(cleanNum) + current
      } else {
        current.filterNot { it == cleanNum }
      }
    pinnedFavoriteSurahsState.value = updated
    persistPinnedFavoriteSurahsToPrefs(updated)
  }

  private fun loadPinnedFavoriteSurahsFromPrefs(): List<Int> {
    val isCustomized = prefs.getBoolean("pinned_favorite_surahs_customized_v1", false)
    val raw = prefs.getString("pinned_favorite_surahs_v1", null)
    if (raw == null && !isCustomized) {
      return listOf(1, 18, 36, 55, 67, 112)
    }
    return raw.orEmpty()
      .split(",")
      .mapNotNull { it.trim().toIntOrNull() }
      .filter { it in 1..114 }
      .distinct()
  }

  private fun persistPinnedFavoriteSurahsToPrefs(numbers: List<Int>) {
    prefs.edit()
      .putBoolean("pinned_favorite_surahs_customized_v1", true)
      .putString("pinned_favorite_surahs_v1", numbers.joinToString(","))
      .apply()
  }

  fun observePinnedFavoriteAyahs(): Flow<List<Pair<Int, Int>>> =
    pinnedFavoriteAyahsState.asStateFlow()

  fun togglePinnedFavoriteAyah(surahNumber: Int, ayahNumber: Int): Boolean {
    val surah = SurahCatalog.findSurah(surahNumber)
    val cleanSurah = surah.number
    val cleanAyah = ayahNumber.coerceIn(1, surah.ayahCount)
    val key = cleanSurah to cleanAyah
    val current = pinnedFavoriteAyahsState.value
    val added = key !in current
    val updated =
      if (added) {
        listOf(key) + current.filterNot { it == key }
      } else {
        current.filterNot { it == key }
      }
    pinnedFavoriteAyahsState.value = updated
    persistPinnedFavoriteAyahsToPrefs(updated)
    return added
  }

  fun starterFavoriteAyahPreset(surahNumber: Int, ayahNumber: Int): FavoriteAyahQuickItem? =
    STARTER_FAVORITE_AYAHS[surahNumber to ayahNumber]

  suspend fun resolveFavoriteAyahSnippet(
    surahNumber: Int,
    ayahNumber: Int,
  ): FavoriteAyahQuickItem? =
    withContext(Dispatchers.IO) {
      val surah = SurahCatalog.findSurah(surahNumber)
      val cleanAyah = ayahNumber.coerceIn(1, surah.ayahCount)
      val cached = dao.getCachedAyahs(surah.number).firstOrNull { it.numberInSurah == cleanAyah }
      if (cached != null) {
        return@withContext FavoriteAyahQuickItem(
          surahNumber = surah.number,
          ayahNumber = cleanAyah,
          arabicSnippet = cached.arabicText,
          sindhiSnippet = cached.sindhiText,
          urduSnippet = cached.urduText,
          englishSnippet = cached.englishText,
        )
      }
      val fetched = fetchSurahAyahs(surah.number).getOrNull()?.firstOrNull { it.numberInSurah == cleanAyah }
      if (fetched != null) {
        return@withContext FavoriteAyahQuickItem(
          surahNumber = surah.number,
          ayahNumber = cleanAyah,
          arabicSnippet = fetched.arabicText,
          sindhiSnippet = fetched.sindhiText,
          urduSnippet = fetched.urduText,
          englishSnippet = fetched.englishText,
        )
      }
      STARTER_FAVORITE_AYAHS[surah.number to cleanAyah]
    }

  private fun loadPinnedFavoriteAyahsFromPrefs(): List<Pair<Int, Int>> {
    val isCustomized = prefs.getBoolean("pinned_favorite_ayahs_customized_v1", false)
    val raw = prefs.getString("pinned_favorite_ayahs_v1", null)
    if (raw == null && !isCustomized) {
      return DEFAULT_PINNED_FAVORITE_AYAHS
    }
    return raw.orEmpty()
      .split(",")
      .mapNotNull { token ->
        val parts = token.trim().split(":")
        if (parts.size != 2) return@mapNotNull null
        val sNum = parts[0].toIntOrNull()?.takeIf { it in 1..114 } ?: return@mapNotNull null
        val maxAyah = SurahCatalog.findSurah(sNum).ayahCount
        val aNum = parts[1].toIntOrNull()?.coerceIn(1, maxAyah) ?: return@mapNotNull null
        sNum to aNum
      }
      .distinct()
  }

  private fun persistPinnedFavoriteAyahsToPrefs(items: List<Pair<Int, Int>>) {
    prefs.edit()
      .putBoolean("pinned_favorite_ayahs_customized_v1", true)
      .putString("pinned_favorite_ayahs_v1", items.joinToString(",") { "${it.first}:${it.second}" })
      .apply()
  }

  companion object {
    private val DEFAULT_PINNED_FAVORITE_AYAHS =
      listOf(
        2 to 255,
        1 to 1,
        2 to 286,
        55 to 13,
        94 to 5,
        112 to 1,
      )

    private val STARTER_FAVORITE_AYAHS: Map<Pair<Int, Int>, FavoriteAyahQuickItem> =
      listOf(
        FavoriteAyahQuickItem(
          surahNumber = 2,
          ayahNumber = 255,
          arabicSnippet = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ",
          sindhiSnippet = "آية الكرسي • الله کانسواءِ ڪو معبود ناهي، هو هميشه زنده ۽ قائم رکندڙ آهي",
          urduSnippet = "آیۃ الکرسی • اللہ کے سوا کوئی معبود نہیں، وہ ہمیشہ زندہ اور قائم رہنے والا ہے",
          englishSnippet = "Ayat al-Kursi • Allah - there is no deity except Him, the Ever-Living",
        ),
        FavoriteAyahQuickItem(
          surahNumber = 1,
          ayahNumber = 1,
          arabicSnippet = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
          sindhiSnippet = "الله جي نالي سان جيڪو نهايت مهربان ۽ رحم ڪندڙ آهي",
          urduSnippet = "اللہ کے نام سے شروع جو نہایت مہربان رحم والا ہے",
          englishSnippet = "In the name of Allah, the Entirely Merciful, the Especially Merciful",
        ),
        FavoriteAyahQuickItem(
          surahNumber = 2,
          ayahNumber = 286,
          arabicSnippet = "لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا",
          sindhiSnippet = "الله ڪنهن به جان تي ان جي طاقت کان وڌيڪ بار نٿو وجهي",
          urduSnippet = "اللہ کسی جان پر اس کی طاقت سے زیادہ بوجھ نہیں ڈالتا",
          englishSnippet = "Allah does not charge a soul except with that within its capacity",
        ),
        FavoriteAyahQuickItem(
          surahNumber = 55,
          ayahNumber = 13,
          arabicSnippet = "فَبِأَيِّ آلَاءِ رَبِّكُمَا تُكَذِّبَانِ",
          sindhiSnippet = "پوءِ اوهان پنهنجي رب جون ڪهڙيون ڪهڙيون نعمتون ڪوڙيون سمجهندا",
          urduSnippet = "پھر تم اپنے رب کی کون کون سی نعمتوں کو جھٹلاؤ گے",
          englishSnippet = "So which of the favors of your Lord would you deny?",
        ),
        FavoriteAyahQuickItem(
          surahNumber = 94,
          ayahNumber = 5,
          arabicSnippet = "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا",
          sindhiSnippet = "پوءِ بيشڪ ڏکيائيءَ سان گڏ آساني آهي",
          urduSnippet = "پس بے شک ہر مشکل کے ساتھ آسانی ہے",
          englishSnippet = "For indeed, with hardship will be ease",
        ),
        FavoriteAyahQuickItem(
          surahNumber = 112,
          ayahNumber = 1,
          arabicSnippet = "قُلْ هُوَ اللَّهُ أَحَدٌ",
          sindhiSnippet = "چئو ته هو الله هڪ آهي",
          urduSnippet = "کہو کہ وہ اللہ ایک ہے",
          englishSnippet = "Say, He is Allah, Who is One",
        ),
      ).associateBy { it.surahNumber to it.ayahNumber }
  }

  fun getLocalResumeBookmark(): RecitationBookmark? =
    localBookmarksState.value.firstOrNull {
      it.id == RecitationBookmark.RESUME_DOC_ID ||
        it.bookmarkType == RecitationBookmark.TYPE_RESUME
    } ?: localBookmarksState.value.firstOrNull()

  fun setLocalFavoriteState(
    reciter: Reciter,
    surah: SurahInfo,
    language: TranslationLanguage,
    isFavorite: Boolean,
  ) {
    val docId = favoriteDocId(reciter.id, surah.number, language)
    val safeReciterId =
      reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "qari" }
    val updated =
      if (isFavorite) {
        val nowSeconds = System.currentTimeMillis() / 1000L
        val item =
          FavoriteRecitation(
            id = docId,
            userId = "local",
            reciterId = safeReciterId,
            reciterName = reciter.name.trim().take(120).ifBlank { "قاري" },
            surahNumber = surah.number.toLong(),
            surahName = surah.nameArabic.trim().take(120).ifBlank { "سورة ${surah.number}" },
            translationLanguage = language.code,
            audioUrl = reciter.surahAudioUrl(surah.number).take(500),
            createdAt = Timestamp(nowSeconds, 0),
          )
        (listOf(item) + localFavoritesState.value.filterNot { it.id == docId })
          .sortedByDescending { it.createdAt?.seconds ?: 0L }
      } else {
        localFavoritesState.value.filterNot { it.id == docId }
      }
    localFavoritesState.value = updated
    persistLocalFavoritesToPrefs(updated)
  }

  fun removeLocalFavorite(favoriteId: String) {
    val updated = localFavoritesState.value.filterNot { it.id == favoriteId }
    localFavoritesState.value = updated
    persistLocalFavoritesToPrefs(updated)
  }

  fun setLocalAyahBookmarkState(
    surah: SurahInfo,
    ayahNumber: Int,
    ayahSnippet: String,
    reciter: Reciter,
    language: TranslationLanguage,
    isBookmarked: Boolean,
  ) {
    val boundedAyah = ayahNumber.coerceIn(1, surah.ayahCount.coerceIn(1, 286))
    val docId = ayahBookmarkDocId(surah.number, boundedAyah)
    val updated =
      if (isBookmarked) {
        val nowSeconds = System.currentTimeMillis() / 1000L
        val safeSurahName = surah.nameArabic.trim().take(120).ifBlank { "سورة ${surah.number}" }
        val safeSnippet = ayahSnippet.trim().take(280).ifBlank { "$safeSurahName • آيت $boundedAyah" }
        val safeReciterId =
          reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "qari" }
        val safeReciterName = reciter.name.trim().take(120).ifBlank { "قاري" }
        val existingCreated =
          localBookmarksState.value.firstOrNull { it.id == docId }?.createdAt
            ?: Timestamp(nowSeconds, 0)
        val item =
          RecitationBookmark(
            id = docId,
            userId = "local",
            surahNumber = surah.number.toLong(),
            surahName = safeSurahName,
            ayahNumber = boundedAyah.toLong(),
            ayahSnippet = safeSnippet,
            reciterId = safeReciterId,
            reciterName = safeReciterName,
            translationLanguage = language.code,
            bookmarkType = RecitationBookmark.TYPE_SAVED,
            createdAt = existingCreated,
            updatedAt = Timestamp(nowSeconds, 0),
          )
        (listOf(item) + localBookmarksState.value.filterNot { it.id == docId })
          .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
      } else {
        localBookmarksState.value.filterNot { it.id == docId }
      }
    localBookmarksState.value = updated
    persistLocalBookmarksToPrefs(updated)
  }

  fun saveLocalResumeBookmark(
    surah: SurahInfo,
    ayahNumber: Int,
    ayahSnippet: String,
    reciter: Reciter,
    language: TranslationLanguage,
  ) {
    val boundedAyah = ayahNumber.coerceIn(1, surah.ayahCount.coerceIn(1, 286))
    val docId = RecitationBookmark.RESUME_DOC_ID
    val nowSeconds = System.currentTimeMillis() / 1000L
    val safeSurahName = surah.nameArabic.trim().take(120).ifBlank { "سورة ${surah.number}" }
    val safeSnippet = ayahSnippet.trim().take(280).ifBlank { "$safeSurahName • آيت $boundedAyah" }
    val safeReciterId =
      reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "qari" }
    val safeReciterName = reciter.name.trim().take(120).ifBlank { "قاري" }
    val existingCreated =
      localBookmarksState.value.firstOrNull { it.id == docId }?.createdAt
        ?: Timestamp(nowSeconds, 0)
    val item =
      RecitationBookmark(
        id = docId,
        userId = "local",
        surahNumber = surah.number.toLong(),
        surahName = safeSurahName,
        ayahNumber = boundedAyah.toLong(),
        ayahSnippet = safeSnippet,
        reciterId = safeReciterId,
        reciterName = safeReciterName,
        translationLanguage = language.code,
        bookmarkType = RecitationBookmark.TYPE_RESUME,
        createdAt = existingCreated,
        updatedAt = Timestamp(nowSeconds, 0),
      )
    val updated =
      (listOf(item) + localBookmarksState.value.filterNot { it.id == docId })
        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
    localBookmarksState.value = updated
    persistLocalBookmarksToPrefs(updated)
  }

  fun removeLocalBookmark(bookmarkId: String) {
    val updated = localBookmarksState.value.filterNot { it.id == bookmarkId }
    localBookmarksState.value = updated
    persistLocalBookmarksToPrefs(updated)
  }

  private fun loadLocalFavoritesFromPrefs(): List<FavoriteRecitation> {
    val raw = prefs.getString("local_favorites_v1", null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id").trim()
          if (id.isBlank()) continue
          val sec = obj.optLong("createdAtSec", 0L)
          add(
            FavoriteRecitation(
              id = id,
              userId = obj.optString("userId", "local"),
              reciterId = obj.optString("reciterId"),
              reciterName = obj.optString("reciterName"),
              surahNumber = obj.optLong("surahNumber", 1L),
              surahName = obj.optString("surahName"),
              translationLanguage =
                obj.optString("translationLanguage", TranslationLanguage.SINDHI.code),
              audioUrl = obj.optString("audioUrl"),
              createdAt = if (sec > 0L) Timestamp(sec, 0) else null,
            )
          )
        }
      }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }.getOrDefault(emptyList())
  }

  private fun persistLocalFavoritesToPrefs(items: List<FavoriteRecitation>) {
    val arr = JSONArray()
    items.forEach { fav ->
      arr.put(
        JSONObject().apply {
          put("id", fav.id)
          put("userId", fav.userId)
          put("reciterId", fav.reciterId)
          put("reciterName", fav.reciterName)
          put("surahNumber", fav.surahNumber)
          put("surahName", fav.surahName)
          put("translationLanguage", fav.translationLanguage)
          put("audioUrl", fav.audioUrl)
          put("createdAtSec", fav.createdAt?.seconds ?: 0L)
        }
      )
    }
    prefs.edit().putString("local_favorites_v1", arr.toString()).apply()
  }

  private fun loadLocalBookmarksFromPrefs(): List<RecitationBookmark> {
    val raw = prefs.getString("local_bookmarks_v1", null) ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id").trim()
          if (id.isBlank()) continue
          val createdSec = obj.optLong("createdAtSec", 0L)
          val updatedSec = obj.optLong("updatedAtSec", createdSec)
          add(
            RecitationBookmark(
              id = id,
              userId = obj.optString("userId", "local"),
              surahNumber = obj.optLong("surahNumber", 1L),
              surahName = obj.optString("surahName"),
              ayahNumber = obj.optLong("ayahNumber", 1L),
              ayahSnippet = obj.optString("ayahSnippet"),
              reciterId = obj.optString("reciterId"),
              reciterName = obj.optString("reciterName"),
              translationLanguage =
                obj.optString("translationLanguage", TranslationLanguage.SINDHI.code),
              bookmarkType = obj.optString("bookmarkType", RecitationBookmark.TYPE_SAVED),
              note = obj.optString("note").takeIf { it.isNotBlank() },
              createdAt = if (createdSec > 0L) Timestamp(createdSec, 0) else null,
              updatedAt = if (updatedSec > 0L) Timestamp(updatedSec, 0) else null,
            )
          )
        }
      }.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
    }.getOrDefault(emptyList())
  }

  private fun persistLocalBookmarksToPrefs(items: List<RecitationBookmark>) {
    val arr = JSONArray()
    items.forEach { bm ->
      arr.put(
        JSONObject().apply {
          put("id", bm.id)
          put("userId", bm.userId)
          put("surahNumber", bm.surahNumber)
          put("surahName", bm.surahName)
          put("ayahNumber", bm.ayahNumber)
          put("ayahSnippet", bm.ayahSnippet)
          put("reciterId", bm.reciterId)
          put("reciterName", bm.reciterName)
          put("translationLanguage", bm.translationLanguage)
          put("bookmarkType", bm.bookmarkType)
          put("note", bm.note.orEmpty())
          put("createdAtSec", bm.createdAt?.seconds ?: 0L)
          put("updatedAtSec", bm.updatedAt?.seconds ?: 0L)
        }
      )
    }
    prefs.edit().putString("local_bookmarks_v1", arr.toString()).apply()
  }
}
