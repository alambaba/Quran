package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.BuildConfig
import com.example.ai.QuranSindhiWordTranslator
import com.example.data.local.CachedAyahEntity
import com.example.data.local.DownloadedSurahEntity
import com.example.data.local.LocalBookmarkEntity
import com.example.data.local.LocalFavoriteAyahEntity
import com.example.data.local.LocalFavoriteEntity
import com.example.data.local.LocalFavoriteSurahEntity
import com.example.data.local.QuranDao
import com.example.data.local.QuranDatabase
import com.example.data.remote.ElevenLabsTtsRequest
import com.example.data.remote.ElevenLabsVoiceSettings
import com.example.data.remote.Mp3QuranAyahTimingDto
import com.example.data.remote.Mp3QuranTimingReadDto
import com.example.data.remote.QuranComWordDto
import com.example.data.remote.QuranNetworkClients
import com.example.model.AudioTranslationMode
import com.example.model.AyahItem
import com.example.model.AyahWordItem
import com.example.model.ElevenLabsDefaults
import com.example.model.ElevenLabsModelOption
import com.example.model.ElevenLabsVoice
import com.example.model.FavoriteAyahQuickItem
import com.example.model.FavoriteRecitation
import com.example.model.ReaderDisplayMode
import com.example.model.RecitationBookmark
import com.example.model.Reciter
import com.example.model.ReciterAudioSegment
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.model.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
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

  private val repoIoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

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

  private val recitersCacheFile: File by lazy {
    File(context.applicationContext.filesDir, "cached_reciters_v2.json")
  }

  private val timingReadsCacheFile: File by lazy {
    File(context.applicationContext.filesDir, "cached_ayat_timing_reads_v1.json")
  }

  private val timingReadsMutex = Mutex()
  @Volatile
  private var timingReadsMemoryCache: List<Mp3QuranTimingReadDto>? = null

  private val surahDurationMemoryCache = ConcurrentHashMap<String, Long>()

  private val surahAyahsMemoryCache = ConcurrentHashMap<Int, List<AyahItem>>()

  private val elevenLabsCacheDir: File by lazy {
    File(context.applicationContext.filesDir, "elevenlabs_tts").apply { mkdirs() }
  }

  private val legacyElevenLabsCacheDir: File by lazy {
    File(context.applicationContext.cacheDir, "elevenlabs_tts")
  }

  @Volatile
  private var cachedResumeBookmark: RecitationBookmark? = null

  private val sindhiWordTranslator by lazy {
    QuranSindhiWordTranslator(context.applicationContext)
  }

  private val roomSeedJob: Job

  init {
    roomSeedJob =
      repoIoScope.launch {
        runCatching { ArabicSindhiDictionary.init(context.applicationContext) }
        runCatching { QuranWbwLexicon.init(context.applicationContext) }
        runCatching { SindhiQuranLexicon.init(context.applicationContext) }
        runCatching { migrateLegacyPrefsToRoomIfNeeded() }
        runCatching {
          cachedResumeBookmark = dao.getResumeBookmark()?.toModel()
        }
      }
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
    if (cleaned.startsWith("ELEVENLABS_API_KEY=", ignoreCase = true)) {
      cleaned = cleaned.substringAfter('=').trim()
    }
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

  private fun resolveElevenLabsApiKeyCandidates(): List<String> =
    listOf(
      getUserElevenLabsApiKey(),
      sanitizeApiKey(BuildConfig.ELEVENLABS_API_KEY),
      sanitizeApiKey(BuildConfig.ENV_ELEVENLABS_API_KEY),
    )
      .filter { it.isNotEmpty() && it != "MY_ELEVENLABS_API_KEY" }
      .distinct()

  private fun resolveElevenLabsApiKey(): String =
    resolveElevenLabsApiKeyCandidates().firstOrNull().orEmpty()

  fun hasElevenLabsApiKey(): Boolean = resolveElevenLabsApiKeyCandidates().isNotEmpty()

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
    prefs.getBoolean("auto_phase_fullscreen_enabled", true)

  fun setAutoPhaseFullScreenEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("auto_phase_fullscreen_enabled", enabled).apply()
  }

  fun getAudioMode(): AudioTranslationMode {
    val saved = prefs.getString("audio_translation_mode", null)
    if (!saved.isNullOrBlank()) {
      return AudioTranslationMode.fromCode(saved)
    }
    return when (getPreferredLanguage()) {
      TranslationLanguage.URDU -> AudioTranslationMode.ARABIC_THEN_URDU
      TranslationLanguage.ENGLISH -> AudioTranslationMode.ARABIC_THEN_ENGLISH
      TranslationLanguage.SINDHI -> AudioTranslationMode.ARABIC_THEN_SINDHI
      TranslationLanguage.NONE -> AudioTranslationMode.ARABIC_ONLY
    }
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

  fun getFontChoiceKey(script: String): String? = prefs.getString("font_choice_$script", null)

  fun setFontChoiceKey(script: String, key: String) {
    prefs.edit().putString("font_choice_$script", key).apply()
  }

  fun getSindhiSpeechMode(): Int = prefs.getInt("sindhi_speech_mode", 0)

  fun setSindhiSpeechMode(mode: Int) {
    prefs.edit().putInt("sindhi_speech_mode", mode).apply()
  }

  fun getSindhiSpeechOverrides(): String = prefs.getString("sindhi_speech_overrides", "").orEmpty()

  fun setSindhiSpeechOverrides(raw: String) {
    prefs.edit().putString("sindhi_speech_overrides", raw).apply()
  }

  private val urduAudioDir: File by lazy {
    File(context.applicationContext.filesDir, "urdu_audio_cache").apply { mkdirs() }
  }

  /** Returns a local file:// URI for the Urdu translation audio when downloaded, else [remoteUrl]. */
  fun resolveUrduAudioSource(remoteUrl: String, globalNumber: Int): String {
    val f = File(urduAudioDir, "ur_khan_$globalNumber.mp3")
    return if (isValidAudioFile(f)) Uri.fromFile(f).toString() else remoteUrl
  }

  private suspend fun downloadUrduTranslationAudio(
    ayahs: List<AyahItem>,
    surahNumber: Int,
    onProgress: (Float) -> Unit,
  ) {
    var failed = 0
    ayahs.forEachIndexed { index, ayah ->
      val gNum =
        if (ayah.globalNumber > 0) ayah.globalNumber
        else SurahCatalog.globalAyahNumber(surahNumber, ayah.numberInSurah)
      val dest = File(urduAudioDir, "ur_khan_$gNum.mp3")
      if (!isValidAudioFile(dest)) {
        if (dest.exists()) runCatching { dest.delete() }
        val url = "https://cdn.islamic.network/quran/audio/64/ur.khan/$gNum.mp3"
        repeat(2) { attempt ->
          if (!isValidAudioFile(dest)) {
            downloadUrlToFileSilently(url, dest)
            if (!isValidAudioFile(dest) && attempt == 0) delay(400L)
          }
        }
      }
      if (!isValidAudioFile(dest)) failed++
      onProgress((index + 1).toFloat() / ayahs.size)
    }
    if (failed > 0) error("اردو ترجمي جا $failed آواز ڊائون لوڊ نه ٿي سگهيا")
  }

  fun getSindhiAyahSpeechOverride(surahNumber: Int, ayahNumber: Int): String? =
    prefs.getString("sindhi_ayah_speech_${surahNumber}_$ayahNumber", null)?.takeIf { it.isNotBlank() }

  fun setSindhiAyahSpeechOverride(surahNumber: Int, ayahNumber: Int, text: String?) {
    val key = "sindhi_ayah_speech_${surahNumber}_$ayahNumber"
    prefs.edit().apply { if (text.isNullOrBlank()) remove(key) else putString(key, text) }.apply()
  }

  private val harakatDir: File by lazy {
    File(context.applicationContext.filesDir, "sindhi_harakat").apply { mkdirs() }
  }

  fun isSindhiHarakatEnabled(): Boolean = prefs.getBoolean("sindhi_harakat_enabled", true)

  fun setSindhiHarakatEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("sindhi_harakat_enabled", enabled).apply()
  }

  fun loadSindhiHarakat(surahNumber: Int): Map<Int, String> =
    runCatching {
        val f = File(harakatDir, "$surahNumber.json")
        if (!f.exists()) return emptyMap()
        val obj = JSONObject(f.readText(Charsets.UTF_8))
        obj.keys().asSequence().associate { it.toInt() to obj.getString(it) }
      }
      .getOrDefault(emptyMap())

  fun saveSindhiHarakat(surahNumber: Int, map: Map<Int, String>) {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k.toString(), v) }
    File(harakatDir, "$surahNumber.json").writeText(obj.toString(), Charsets.UTF_8)
  }

  /** Replaces the displayed Sindhi translation with the stored i'rab version, where available. */
  fun applyStoredHarakat(surahNumber: Int, ayahs: List<AyahItem>): List<AyahItem> {
    if (!isSindhiHarakatEnabled()) return ayahs
    val stored = loadSindhiHarakat(surahNumber)
    if (stored.isEmpty()) return ayahs
    return ayahs.map { a -> stored[a.numberInSurah]?.let { a.copy(sindhiText = it) } ?: a }
  }

  fun getReverbMode(): Int = prefs.getInt("reverb_mode", 0)

  fun setReverbMode(mode: Int) {
    prefs.edit().putInt("reverb_mode", mode).apply()
  }

  fun isAudioMuted(): Boolean = prefs.getBoolean("audio_muted", false)

  fun setAudioMuted(muted: Boolean) {
    prefs.edit().putBoolean("audio_muted", muted).apply()
  }

  fun getReaderFontSizeSp(): Int = prefs.getInt("reader_font_size_sp", 30).coerceIn(20, 48)

  fun setReaderFontSizeSp(sp: Int) {
    prefs.edit().putInt("reader_font_size_sp", sp.coerceIn(20, 48)).apply()
  }

  fun getPreferredLanguage(): TranslationLanguage =
    TranslationLanguage.fromCode(prefs.getString("preferred_language", null))

  fun setPreferredLanguage(language: TranslationLanguage) {
    prefs.edit().putString("preferred_language", language.code).apply()
  }

  fun getLastReciterId(): String? =
    prefs.getString("last_reciter_id", null)?.takeIf { it.isNotBlank() }

  fun setLastReciterId(reciterId: String) {
    prefs.edit().putString("last_reciter_id", reciterId.trim()).apply()
  }

  fun getLastSurahNumber(): Int? =
    prefs.getInt("last_surah_number", 0).takeIf { it in 1..114 }

  fun setLastSurahNumber(surahNumber: Int) {
    prefs.edit().putInt("last_surah_number", surahNumber.coerceIn(1, 114)).apply()
  }

  fun isUseElevenLabsForSindhi(): Boolean {
    val explicitlyDisabled = prefs.getBoolean("use_elevenlabs_explicit_off", false)
    if (explicitlyDisabled) return false
    val saved = prefs.getBoolean("use_elevenlabs_sindhi", false)
    if (saved) return true
    return hasElevenLabsApiKey() && getSelectedElevenLabsVoiceId().isNotBlank()
  }

  fun setUseElevenLabsForSindhi(enabled: Boolean) {
    prefs.edit()
      .putBoolean("use_elevenlabs_sindhi", enabled)
      .putBoolean("use_elevenlabs_explicit_off", !enabled)
      .apply()
  }

  fun getSelectedElevenLabsVoiceId(): String {
    val custom = getCustomElevenLabsVoices()
    val allVoices = (custom + ElevenLabsDefaults.builtInVoices).distinctBy { it.voiceId }
    val saved = prefs.getString("elevenlabs_voice_id", null)?.trim().orEmpty()
    if (saved.isNotEmpty() && allVoices.any { it.voiceId == saved }) {
      return saved
    }
    return custom.firstOrNull()?.voiceId
      ?: if (hasElevenLabsApiKey()) ElevenLabsDefaults.builtInVoices.firstOrNull()?.voiceId.orEmpty()
      else ""
  }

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

  private fun sha256ShortHex(text: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }.take(24)
  }

  private fun findLegacyCachedElevenLabsFile(safeVoice: String, safeModel: String, safeKey: String): File? {
    val dirs = listOf(elevenLabsCacheDir, legacyElevenLabsCacheDir).filter { it.exists() }
    for (dir in dirs) {
      val exact = File(dir, "${safeVoice}_${safeModel}_${safeKey}.mp3")
      if (exact.exists() && exact.length() > 0L) return exact
      val prefix = "${safeVoice}_"
      val suffix = "_${safeKey}.mp3"
      val anyModelMatch =
        dir.listFiles()?.firstOrNull { file ->
          file.name.startsWith(prefix) && file.name.endsWith(suffix) && file.length() > 0L
        }
      if (anyModelMatch != null) return anyModelMatch
    }
    return null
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
        val cleanVoiceId = voiceId.trim()
        val normalizedRawText = text.replace(Regex("\\s+"), " ").trim()
        val isSindhiSpeech =
          cacheKey.endsWith("_sd") ||
            cacheKey.endsWith("_none") ||
            normalizedRawText.any { it in "\u067B\u067D\u0680\u0683\u0684\u0686\u0687\u068A\u068C\u068D\u068F\u0699\u06A6\u06AA\u06AF\u06B3\u06B1\u06BB\u06BE" }
        val cleanText =
          if (isSindhiSpeech) {
            SindhiDiacriticHelper.enrichSindhiWithDiacritics(normalizedRawText, forSpeech = true)
          } else {
            normalizedRawText
          }
        if (cleanVoiceId.isEmpty() || cleanText.isEmpty()) {
          return@withContext Result.failure(IllegalArgumentException("آواز ID يا متن خالي آهي"))
        }

        val safeVoice = cleanVoiceId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeModel = modelId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeKey = cacheKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val textHash = sha256ShortHex(cleanText)

        // Content-hashed filename in permanent filesDir: identical verses/phrases & model changes never re-pay credits
        val destFile = File(elevenLabsCacheDir, "${safeVoice}_${textHash}.mp3")
        if (!forceRefresh) {
          if (destFile.exists() && destFile.length() > 0L) {
            return@withContext Result.success(destFile)
          }
          val legacyHit = findLegacyCachedElevenLabsFile(safeVoice, safeModel, safeKey)
          if (legacyHit != null) {
            runCatching {
              legacyHit.copyTo(destFile, overwrite = true)
              if (legacyHit.parentFile == legacyElevenLabsCacheDir) {
                legacyHit.delete()
              }
            }
            if (destFile.exists() && destFile.length() > 0L) {
              return@withContext Result.success(destFile)
            }
            return@withContext Result.success(legacyHit)
          }
        }

        val apiKeys = resolveElevenLabsApiKeyCandidates()
        if (apiKeys.isEmpty()) {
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
              add(ElevenLabsModelOption.MULTILINGUAL_V2.modelId to null)
            }
          }

        var lastError: Exception? = null
        val tempFile = File(elevenLabsCacheDir, "${safeVoice}_${textHash}.part")

        for (apiKey in apiKeys) {
          var retryNextKey = false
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
              if (code == 401 || code == 403) {
                retryNextKey = true
                break
              }
              // Only retry on parameter/model compatibility errors (400/404/422) when voice exists
              val isModelOrSettingsIssue =
                (code == 400 || code == 404 || code == 422) &&
                  !detail.contains("voice_not_found", ignoreCase = true) &&
                  !detail.contains("voice does not exist", ignoreCase = true)
              if (!isModelOrSettingsIssue) {
                break
              }
            } catch (e: Exception) {
              lastError = e
              break
            }
          }
          if (!retryNextKey) {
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

  private fun normalizeServerUrl(url: String): String =
    url.trim().trimEnd('/').lowercase()

  private suspend fun fetchOrLoadTimingReads(): List<Mp3QuranTimingReadDto> =
    withContext(Dispatchers.IO) {
      timingReadsMemoryCache?.let { return@withContext it }
      timingReadsMutex.withLock {
        timingReadsMemoryCache?.let { return@withLock it }
        val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
        val diskReads = loadTimingReadsFromDisk()
        val cacheAgeMs = System.currentTimeMillis() - timingReadsCacheFile.lastModified()
        if (diskReads.isNotEmpty() && cacheAgeMs in 0L..sevenDaysMs) {
          timingReadsMemoryCache = diskReads
          return@withLock diskReads
        }
        val fetched =
          try {
            QuranNetworkClients.mp3QuranApi.getAyatTimingReads()
              .filter { it.id > 0 && it.folderUrl.isNotBlank() }
          } catch (e: CancellationException) {
            throw e
          } catch (_: Exception) {
            emptyList()
          }
        if (fetched.isNotEmpty()) {
          saveTimingReadsToDisk(fetched)
          timingReadsMemoryCache = fetched
          fetched
        } else {
          if (diskReads.isNotEmpty()) {
            timingReadsMemoryCache = diskReads
          }
          diskReads
        }
      }
    }

  private fun loadTimingReadsFromDisk(): List<Mp3QuranTimingReadDto> {
    if (!timingReadsCacheFile.exists() || timingReadsCacheFile.length() <= 0L) return emptyList()
    return runCatching {
      val arr = JSONArray(timingReadsCacheFile.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optInt("id", 0)
          val folderUrl = obj.optString("folderUrl").trim()
          if (id > 0 && folderUrl.isNotBlank()) {
            add(
              Mp3QuranTimingReadDto(
                id = id,
                name = obj.optString("name"),
                rewaya = obj.optString("rewaya"),
                folderUrl = folderUrl,
              )
            )
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveTimingReadsToDisk(reads: List<Mp3QuranTimingReadDto>) {
    if (reads.isEmpty()) return
    runCatching {
      val arr = JSONArray()
      reads.forEach { read ->
        arr.put(
          JSONObject().apply {
            put("id", read.id)
            put("name", read.name)
            put("rewaya", read.rewaya)
            put("folderUrl", read.folderUrl)
          }
        )
      }
      timingReadsCacheFile.writeText(arr.toString())
    }
  }

  private fun loadCachedRemoteReciters(): List<Reciter> {
    if (!recitersCacheFile.exists() || recitersCacheFile.length() <= 0L) return emptyList()
    return runCatching {
      val arr = JSONArray(recitersCacheFile.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id").trim()
          val name = obj.optString("name").trim()
          val serverUrl = obj.optString("serverUrl").trim()
          if (id.isBlank() || name.isBlank() || serverUrl.isBlank()) continue
          val surahsArr = obj.optJSONArray("availableSurahs")
          val surahSet =
            buildSet {
              if (surahsArr != null) {
                for (j in 0 until surahsArr.length()) {
                  val num = surahsArr.optInt(j, 0)
                  if (num in 1..114) add(num)
                }
              }
            }.ifEmpty { (1..114).toSet() }
          val moshafId = obj.optInt("moshafId", 0).takeIf { it > 0 }
          add(
            Reciter(
              id = id,
              name = name,
              riwayat = obj.optString("riwayat").ifBlank { "حفص عن عاصم" },
              serverUrl = serverUrl,
              availableSurahs = surahSet,
              countrySindhi = obj.optString("countrySindhi").ifBlank { "عالم اسلام" },
              moshafId = moshafId,
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }

  private fun saveCachedRemoteReciters(extraReciters: List<Reciter>) {
    if (extraReciters.isEmpty()) return
    runCatching {
      val arr = JSONArray()
      extraReciters.forEach { reciter ->
        arr.put(
          JSONObject().apply {
            put("id", reciter.id)
            put("name", reciter.name)
            put("riwayat", reciter.riwayat)
            put("serverUrl", reciter.serverUrl)
            put("countrySindhi", reciter.countrySindhi)
            put("availableSurahs", JSONArray(reciter.availableSurahs.sorted()))
            reciter.moshafId?.let { put("moshafId", it) }
          }
        )
      }
      recitersCacheFile.writeText(arr.toString())
    }
  }

  suspend fun fetchReciters(): List<Reciter> =
    withContext(Dispatchers.IO) {
      val localCustom = getLocalCustomReciters()
      val curated = SurahCatalog.famousFallbackReciters
      val cachedExtra = loadCachedRemoteReciters()
      val cacheAgeMs = System.currentTimeMillis() - recitersCacheFile.lastModified()
      val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
      if (cachedExtra.isNotEmpty() && cacheAgeMs in 0L..sevenDaysMs) {
        return@withContext localCustom + curated + SurahCatalog.famousFirst(cachedExtra)
      }

      try {
        val (response, timingReads) = coroutineScope {
          val recitersDef = async { QuranNetworkClients.mp3QuranApi.getReciters(language = "ar") }
          val readsDef = async { fetchOrLoadTimingReads() }
          recitersDef.await() to readsDef.await()
        }
        val timingReadIds = timingReads.map { it.id }.toSet()
        val folderUrlToReadId = timingReads.associate { normalizeServerUrl(it.folderUrl) to it.id }

        val remoteReciters =
          response.reciters.mapNotNull { dto ->
            val validMoshafs = dto.moshaf.filter { it.server.isNotBlank() }
            val moshaf =
              validMoshafs.maxByOrNull { candidate ->
                val surahCount =
                  candidate.surahList.split(",").count { it.trim().toIntOrNull() != null }
                val hasTiming =
                  candidate.id in timingReadIds ||
                    normalizeServerUrl(candidate.server) in folderUrlToReadId
                val isHafs = candidate.name.contains("حفص")
                val isMurattal = candidate.name.contains("مرتل")
                (if (hasTiming) 10_000 else 0) +
                  (if (isHafs) 1_000 else 0) +
                  (if (isMurattal) 500 else 0) +
                  surahCount
              } ?: return@mapNotNull null

            val surahSet =
              moshaf.surahList
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..114 }
                .toSet()
                .ifEmpty { (1..114).toSet() }
            val resolvedMoshafId =
              folderUrlToReadId[normalizeServerUrl(moshaf.server)]
                ?: moshaf.id.takeIf { it > 0 }
            Reciter(
              id = "mp3_${dto.id}",
              name = dto.name.trim(),
              riwayat = moshaf.name.trim().ifBlank { "حفص عن عاصم" },
              serverUrl = moshaf.server.trim(),
              availableSurahs = surahSet,
              countrySindhi = inferReciterCountry(dto.name),
              moshafId = resolvedMoshafId,
            )
          }
        if (remoteReciters.isEmpty()) {
          localCustom + curated + SurahCatalog.famousFirst(cachedExtra)
        } else {
          val curatedNames = curated.map { it.name.take(12) }.toSet()
          val extra = remoteReciters.filter { it.name.take(12) !in curatedNames }
          saveCachedRemoteReciters(extra)
          localCustom + curated + SurahCatalog.famousFirst(extra)
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        localCustom + curated + SurahCatalog.famousFirst(cachedExtra)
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
      val expectedCount = SurahCatalog.findSurah(surahNumber).ayahCount
      val expectedFirstGlobal = SurahCatalog.globalAyahNumber(surahNumber, 1)
      surahAyahsMemoryCache[surahNumber]?.let { inMemory ->
        if (
          inMemory.size == expectedCount &&
          inMemory.firstOrNull()?.globalNumber == expectedFirstGlobal
        ) {
          return@withContext Result.success(inMemory)
        }
      }
      try {
        val cached = dao.getCachedAyahs(surahNumber)
        if (
          cached.size == expectedCount &&
          cached.firstOrNull()?.globalNumber == expectedFirstGlobal &&
          cached.any { !it.sindhiText.isNullOrBlank() } &&
          cached.any { !it.englishText.isNullOrBlank() } &&
          cached.first().juz > 0 &&
          cached.all { WordAlignmentHelper.isCurrentWordsJson(it.wordsJson) }
        ) {
          val mapped = cached.sortedBy { it.numberInSurah }.map { it.toModel() }
          surahAyahsMemoryCache[surahNumber] = mapped
          return@withContext Result.success(mapped)
        }

        QuranWbwLexicon.init(context.applicationContext)
        SindhiQuranLexicon.init(context.applicationContext)
        val (items, hasRemoteWbw) = coroutineScope {
          val multiDeferred = async {
            QuranNetworkClients.alQuranCloudApi.getArabicAndUrduSurah(surahNumber)
          }
          val sindhiDeferred = async { fetchSindhiVerses(surahNumber) }
          // Word-by-word data from Quran.com is NOT awaited here any more: it was the slowest
          // call and delayed the whole surah. QuranViewModel.launchWordEnrichmentForSurah()
          // fetches it in the background and updates the page when ready.
          val wbwUrMap = emptyMap<Int, List<QuranComWordDto>>()
          val wbwEnMap = emptyMap<Int, List<QuranComWordDto>>()

          val multiResp = multiDeferred.await()
          val sindhiMap = sindhiDeferred.await()
          val remoteAvailable = false

          val arabicAyahs = multiResp.data.getOrNull(0)?.ayahs.orEmpty().sortedBy { it.numberInSurah }
          val urduAyahs = multiResp.data.getOrNull(1)?.ayahs.orEmpty()
          val englishAyahs = multiResp.data.getOrNull(2)?.ayahs.orEmpty()
          val urduTextMap = urduAyahs.associate { it.numberInSurah to it.text }
          val englishTextMap = englishAyahs.associate { it.numberInSurah to it.text }

          val builtItems =
            arabicAyahs.map { ayah ->
              val sindhi =
                sindhiMap[ayah.numberInSurah]
              val urdu = urduTextMap[ayah.numberInSurah]
              val english = englishTextMap[ayah.numberInSurah]
              val remoteUrWords = wbwUrMap[ayah.numberInSurah].orEmpty()
              val remoteEnWords = wbwEnMap[ayah.numberInSurah].orEmpty()
              val wordItems =
                WordAlignmentHelper.buildAyahWords(
                  arabicText = ayah.text,
                  urduText = urdu,
                  sindhiText = sindhi,
                  remoteWords = remoteUrWords,
                  englishText = english,
                  remoteEnglishWords = remoteEnWords,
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
          builtItems to remoteAvailable
        }

        val isCompleteSurah =
          items.size == expectedCount &&
            items.firstOrNull()?.globalNumber == expectedFirstGlobal
        if (isCompleteSurah) {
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
                wordsJson = WordAlignmentHelper.encodeWordsJson(item.words, remoteWbw = hasRemoteWbw),
              )
            }
          )
        }
        if (isCompleteSurah || items.isNotEmpty()) {
          Result.success(items)
        } else {
          Result.failure(IllegalStateException("سورة $surahNumber جا آيتون خالي آيون"))
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val cachedFallback = dao.getCachedAyahs(surahNumber)
        if (
          cachedFallback.size == expectedCount &&
          cachedFallback.firstOrNull()?.globalNumber == expectedFirstGlobal
        ) {
          val mapped = cachedFallback.sortedBy { it.numberInSurah }.map { it.toModel() }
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
      val expectedGlobal = SurahCatalog.globalAyahNumber(surahNumber, ayahNumber)
      surahAyahsMemoryCache[surahNumber]
        ?.firstOrNull { it.numberInSurah == ayahNumber && it.globalNumber == expectedGlobal }
        ?.let { return@withContext Result.success(it) }

      val cachedRow =
        runCatching { dao.getCachedAyah(surahNumber, ayahNumber) }.getOrNull()
      if (
        cachedRow != null &&
        !cachedRow.arabicText.isBlank() &&
        cachedRow.globalNumber == expectedGlobal &&
        WordAlignmentHelper.isCurrentWordsJson(cachedRow.wordsJson)
      ) {
        return@withContext Result.success(cachedRow.toModel())
      }

      QuranWbwLexicon.init(context.applicationContext)
      SindhiQuranLexicon.init(context.applicationContext)
      try {
        val (resp, remoteUrWords, remoteEnWords) = coroutineScope {
          val multiDef = async {
            QuranNetworkClients.alQuranCloudApi.getSingleAyahMultiEdition(
              surahNumber = surahNumber,
              ayahNumber = ayahNumber,
            )
          }
          val wbwUrDef = async { fetchVerseWordByWord(surahNumber, ayahNumber, "ur") }
          val wbwEnDef = async { fetchVerseWordByWord(surahNumber, ayahNumber, "en") }
          Triple(multiDef.await(), wbwUrDef.await(), wbwEnDef.await())
        }
        val arabicDto = resp.data.getOrNull(0)
        val sindhiFromApi = resp.data.getOrNull(1)?.text?.takeIf { it.isNotBlank() }
        val sindhiText =
          SindhiTranslation.verse(context, surahNumber, ayahNumber) ?: sindhiFromApi
        val urduText = resp.data.getOrNull(2)?.text?.takeIf { it.isNotBlank() }
        val englishText = resp.data.getOrNull(3)?.text?.takeIf { it.isNotBlank() }
        val globalNum =
          arabicDto?.number?.takeIf { it == expectedGlobal }
            ?: expectedGlobal
        val arabicText = arabicDto?.text.orEmpty()
        val hasRemoteWbw = remoteUrWords.isNotEmpty() || remoteEnWords.isNotEmpty()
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
                remoteWords = remoteUrWords,
                englishText = englishText,
                remoteEnglishWords = remoteEnWords,
              ),
          )
        if (arabicText.isNotBlank()) {
          runCatching {
            dao.upsertAyah(
              CachedAyahEntity(
                id = "${surahNumber}_${ayahNumber}",
                surahNumber = surahNumber,
                numberInSurah = ayahNumber,
                globalNumber = globalNum,
                arabicText = arabicText,
                sindhiText = sindhiText,
                urduText = urduText,
                englishText = englishText,
                urduAudioUrl = item.urduAudioUrl,
                juz = item.juz,
                page = item.page,
                ruku = item.ruku,
                manzil = item.manzil,
                hizbQuarter = item.hizbQuarter,
                wordsJson = WordAlignmentHelper.encodeWordsJson(item.words, remoteWbw = hasRemoteWbw),
              )
            )
          }
        }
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
      QuranWbwLexicon.init(context.applicationContext)
      SindhiQuranLexicon.init(context.applicationContext)

      val updatedEntities = mutableListOf<CachedAyahEntity>()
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
            val updatedAyah = ayah.copy(words = mergedWords)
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
                wordsJson = WordAlignmentHelper.encodeWordsJson(mergedWords, remoteWbw = true, aiVerified = false),
              )
            )
            updatedAyah
          }
        }
      if (updatedEntities.isNotEmpty()) {
        runCatching { dao.upsertAyahs(updatedEntities) }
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

  private fun loadCachedUrlMap(reciter: Reciter, surahNumber: Int): Map<Int, String> {
    val file = File(ayahUrlMapCacheDir, "${safeToken(reciter.id)}_${surahNumber}.json")
    if (!file.exists() || file.length() <= 0L) return emptyMap()
    val loaded =
      runCatching {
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
    // Purge stale cache entries that accidentally stored Alafasy URLs for a different reciter
    if (loaded.isNotEmpty() &&
      !SurahCatalog.isAlafasyReciter(reciter) &&
      loaded.values.any { it.contains("ar.alafasy", ignoreCase = true) || it.contains("Alafasy_", ignoreCase = true) }
    ) {
      runCatching { file.delete() }
      return emptyMap()
    }
    return loaded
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

  fun getAutoCachedSurahFileIfExists(
    reciterId: String,
    surahNumber: Int,
  ): File? {
    val surahPadded = surahNumber.toString().padStart(3, '0')
    val autoFile = File(autoSurahAudioDir, "${safeToken(reciterId)}_${surahPadded}.mp3")
    if (isValidAudioFile(autoFile)) return autoFile
    if (autoFile.exists()) runCatching { autoFile.delete() }
    return null
  }

  private suspend fun resolveTimingReadId(reciter: Reciter): Int? {
    reciter.moshafId?.takeIf { it > 0 }?.let { return it }
    val reads = fetchOrLoadTimingReads()
    if (reciter.serverUrl.isNotBlank()) {
      val norm = normalizeServerUrl(reciter.serverUrl)
      reads.firstOrNull { normalizeServerUrl(it.folderUrl) == norm }?.let { return it.id }
    }
    val numericId = reciter.id.removePrefix("mp3_").toIntOrNull()
    if (numericId != null && numericId > 0) {
      reads.firstOrNull { it.id == numericId }?.let { return it.id }
    }
    return null
  }

  private fun timingCacheFile(readId: Int, surahNumber: Int): File =
    File(ayahUrlMapCacheDir, "timing_${readId}_${surahNumber}_v1.json")

  private fun loadCachedAyatTimings(readId: Int, surahNumber: Int): List<Mp3QuranAyahTimingDto> {
    val file = timingCacheFile(readId, surahNumber)
    if (!file.exists() || file.length() <= 0L) return emptyList()
    return runCatching {
      val arr = JSONArray(file.readText())
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val ayah = obj.optInt("ayah", 0)
          val start =
            if (obj.has("start")) obj.optLong("start", -1L)
            else obj.optLong("start_time", -1L)
          val end =
            if (obj.has("end")) obj.optLong("end", -1L)
            else obj.optLong("end_time", -1L)
          if (ayah >= 1 && start >= 0L && end > start) {
            add(Mp3QuranAyahTimingDto(ayah = ayah, startTime = start, endTime = end))
          }
        }
      }.sortedBy { it.ayah }
    }.getOrDefault(emptyList())
  }

  private fun saveCachedAyatTimings(
    readId: Int,
    surahNumber: Int,
    timings: List<Mp3QuranAyahTimingDto>,
  ) {
    if (timings.isEmpty()) return
    runCatching {
      val arr = JSONArray()
      timings.forEach { dto ->
        arr.put(
          JSONObject().apply {
            put("ayah", dto.ayah)
            put("start", dto.startTime)
            put("end", dto.endTime)
          }
        )
      }
      timingCacheFile(readId, surahNumber).writeText(arr.toString())
    }
  }

  private suspend fun loadOrFetchAyatTimings(
    surahNumber: Int,
    readId: Int,
  ): List<Mp3QuranAyahTimingDto> =
    withContext(Dispatchers.IO) {
      val cached = loadCachedAyatTimings(readId, surahNumber)
      if (cached.isNotEmpty()) return@withContext cached
      try {
        val fetched =
          QuranNetworkClients.mp3QuranApi.getAyatTimings(surahNumber, readId)
            .filter { it.ayah >= 1 && it.endTime > it.startTime }
            .sortedBy { it.ayah }
        if (fetched.isNotEmpty()) {
          saveCachedAyatTimings(readId, surahNumber, fetched)
        }
        fetched
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        emptyList()
      }
    }

  private fun timingsToSegmentMap(
    timings: List<Mp3QuranAyahTimingDto>,
    sourceUrl: String,
    surahNumber: Int,
    ayahs: List<AyahItem>,
  ): Map<Int, ReciterAudioSegment> {
    if (timings.isEmpty() || sourceUrl.isBlank()) return emptyMap()
    val byAyah = timings.associateBy { it.ayah }
    val targetAyahNums =
      if (ayahs.isNotEmpty()) ayahs.map { it.numberInSurah }
      else (1..SurahCatalog.findSurah(surahNumber).ayahCount).toList()

    val result = mutableMapOf<Int, ReciterAudioSegment>()
    targetAyahNums.forEach { ayahNum ->
      val exact = byAyah[ayahNum]
      if (exact != null && exact.endTime > exact.startTime) {
        result[ayahNum] =
          ReciterAudioSegment(
            url = sourceUrl,
            clipStartMs = exact.startTime.coerceAtLeast(0L),
            clipEndMs = exact.endTime,
          )
      }
    }
    // Fill any gap ayahs by interpolating between neighboring known timings
    if (result.size in 1 until targetAyahNums.size) {
      targetAyahNums.forEach { ayahNum ->
        if (ayahNum !in result) {
          val prev = timings.lastOrNull { it.ayah < ayahNum }
          val next = timings.firstOrNull { it.ayah > ayahNum }
          val start = prev?.endTime ?: 0L
          val end = next?.startTime ?: (start + 4000L)
          if (end > start) {
            result[ayahNum] =
              ReciterAudioSegment(
                url = sourceUrl,
                clipStartMs = start.coerceAtLeast(0L),
                clipEndMs = end,
              )
          }
        }
      }
    }
    return result
  }

  private suspend fun probeAudioDurationMs(
    reciterId: String,
    surahNumber: Int,
    sourceUrl: String,
  ): Long =
    withContext(Dispatchers.IO) {
      if (sourceUrl.isBlank()) return@withContext 0L
      val cacheKey = "${safeToken(reciterId)}_${surahNumber}"
      surahDurationMemoryCache[cacheKey]?.let { if (it > 0L) return@withContext it }
      val durFile = File(ayahUrlMapCacheDir, "${cacheKey}_dur_v1.txt")
      if (durFile.exists()) {
        val saved = runCatching { durFile.readText().trim().toLong() }.getOrDefault(0L)
        if (saved > 0L) {
          surahDurationMemoryCache[cacheKey] = saved
          return@withContext saved
        }
      }

      val retriever = MediaMetadataRetriever()
      val measuredMs =
        runCatching {
          when {
            sourceUrl.startsWith("file://") -> {
              val path = Uri.parse(sourceUrl).path.orEmpty()
              if (path.isNotBlank()) retriever.setDataSource(path)
            }
            File(sourceUrl).exists() -> retriever.setDataSource(sourceUrl)
            else -> retriever.setDataSource(sourceUrl, hashMapOf("User-Agent" to "QuranVision/1.0 (Android)"))
          }
          retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull()
            ?.coerceAtLeast(0L)
            ?: 0L
        }.getOrDefault(0L)
      runCatching { retriever.release() }

      if (measuredMs > 0L) {
        surahDurationMemoryCache[cacheKey] = measuredMs
        runCatching { durFile.writeText(measuredMs.toString()) }
      }
      measuredMs
    }

  fun buildWeightedSegmentsFromDuration(
    sourceUrl: String,
    surahNumber: Int,
    durationMs: Long,
    ayahs: List<AyahItem>,
  ): Map<Int, ReciterAudioSegment> {
    if (sourceUrl.isBlank() || durationMs <= 0L || ayahs.isEmpty()) return emptyMap()
    val ordered = ayahs.sortedBy { it.numberInSurah }
    val weights = DoubleArray(ordered.size)
    var totalWeight = 0.0
    ordered.forEachIndexed { idx, ayah ->
      var letterWeight = 0.0
      for (ch in ayah.arabicText) {
        when {
          ch.isWhitespace() -> letterWeight += 0.35
          ch == '\u0651' || ch == '\u0653' || ch == '\u0670' -> letterWeight += 1.6
          ch == '\u0627' || ch == '\u0648' || ch == '\u064A' || ch == '\u0649' -> letterWeight += 1.25
          ch in '\u0621'..'\u064A' -> letterWeight += 1.0
        }
      }
      letterWeight = letterWeight.coerceAtLeast(4.0)
      val openingWeight =
        when {
          idx == 0 && surahNumber == 1 -> 16.0
          idx == 0 && surahNumber != 9 -> 34.0
          else -> 0.0
        }
      val w = (letterWeight + 12.0 + openingWeight).coerceAtLeast(14.0)
      weights[idx] = w
      totalWeight += w
    }
    if (totalWeight <= 0.0) return emptyMap()

    val result = mutableMapOf<Int, ReciterAudioSegment>()
    var running = 0.0
    ordered.forEachIndexed { idx, ayah ->
      val startMs = ((running / totalWeight) * durationMs).toLong().coerceIn(0L, durationMs)
      running += weights[idx]
      val endMs =
        if (idx == ordered.lastIndex) durationMs
        else ((running / totalWeight) * durationMs).toLong().coerceIn(startMs + 250L, durationMs)
      if (endMs > startMs) {
        result[ayah.numberInSurah] =
          ReciterAudioSegment(
            url = sourceUrl,
            clipStartMs = startMs,
            clipEndMs = endMs,
          )
      }
    }
    return result
  }

  private fun resolveSurahSourceUri(
    reciter: Reciter,
    surahNumber: Int,
    localAudioPath: String? = null,
  ): String {
    val validLocal =
      localAudioPath?.takeIf { it.isNotBlank() && isValidAudioFile(File(it)) }
        ?: getLocalQariSurahAudioPath(reciter.id, surahNumber)?.takeIf { isValidAudioFile(File(it)) }
        ?: getAutoCachedSurahFileIfExists(reciter.id, surahNumber)?.absolutePath
    return if (validLocal != null) {
      Uri.fromFile(File(validLocal)).toString()
    } else {
      reciter.surahAudioUrl(surahNumber)
    }
  }

  suspend fun resolveSingleAyahAudioSegment(
    surahNumber: Int,
    ayahNumber: Int,
    globalNumber: Int,
    reciter: Reciter,
    localAudioPath: String? = null,
  ): ReciterAudioSegment? =
    withContext(Dispatchers.IO) {
      if (reciter.isLocalCustom || reciter.id.startsWith("local_qari_")) {
        getLocalQariAudioMap(reciter.id, surahNumber)[ayahNumber]?.let {
          return@withContext ReciterAudioSegment(url = it)
        }
        val localSurah =
          localAudioPath?.takeIf { isValidAudioFile(File(it)) }
            ?: getLocalQariSurahAudioPath(reciter.id, surahNumber)?.takeIf { isValidAudioFile(File(it)) }
        if (localSurah != null) {
          val ayahs = fetchSurahAyahs(surahNumber).getOrNull().orEmpty()
          val dur = probeAudioDurationMs(reciter.id, surahNumber, localSurah)
          if (dur > 0L && ayahs.isNotEmpty()) {
            return@withContext buildWeightedSegmentsFromDuration(
              sourceUrl = Uri.fromFile(File(localSurah)).toString(),
              surahNumber = surahNumber,
              durationMs = dur,
              ayahs = ayahs,
            )[ayahNumber]
          }
        }
        return@withContext null
      }

      getAutoCachedAyahFileIfExists(reciter.id, surahNumber, ayahNumber)?.let { localFile ->
        return@withContext ReciterAudioSegment(url = Uri.fromFile(localFile).toString())
      }

      val diskUrl = loadCachedUrlMap(reciter, surahNumber)[ayahNumber]
      if (!diskUrl.isNullOrBlank()) {
        return@withContext ReciterAudioSegment(url = diskUrl)
      }

      SurahCatalog.directAyahAudioUrl(
        reciter = reciter,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        globalNumber = globalNumber,
      )?.let { directUrl ->
        return@withContext ReciterAudioSegment(url = directUrl)
      }

      val sourceUri = resolveSurahSourceUri(reciter, surahNumber, localAudioPath)
      val readId = resolveTimingReadId(reciter)
      if (readId != null && sourceUri.isNotBlank()) {
        val timings = loadOrFetchAyatTimings(surahNumber, readId)
        val exact = timings.firstOrNull { it.ayah == ayahNumber && it.endTime > it.startTime }
        if (exact != null) {
          return@withContext ReciterAudioSegment(
            url = sourceUri,
            clipStartMs = exact.startTime.coerceAtLeast(0L),
            clipEndMs = exact.endTime,
          )
        }
      }

      if (sourceUri.isNotBlank()) {
        val dur = probeAudioDurationMs(reciter.id, surahNumber, sourceUri)
        if (dur > 0L) {
          val ayahs = fetchSurahAyahs(surahNumber).getOrNull().orEmpty()
          if (ayahs.isNotEmpty()) {
            buildWeightedSegmentsFromDuration(sourceUri, surahNumber, dur, ayahs)[ayahNumber]?.let {
              return@withContext it
            }
          }
        }
      }
      null
    }

  suspend fun fetchReciterAyahAudioSegments(
    surahNumber: Int,
    reciter: Reciter,
    ayahs: List<AyahItem>,
    localAudioPath: String? = null,
  ): Map<Int, ReciterAudioSegment> =
    withContext(Dispatchers.IO) {
      if (reciter.isLocalCustom || reciter.id.startsWith("local_qari_")) {
        val perAyah = getLocalQariAudioMap(reciter.id, surahNumber)
        val localSurah =
          localAudioPath?.takeIf { isValidAudioFile(File(it)) }
            ?: getLocalQariSurahAudioPath(reciter.id, surahNumber)?.takeIf { isValidAudioFile(File(it)) }
        if (perAyah.isNotEmpty() && (localSurah == null || ayahs.all { it.numberInSurah in perAyah })) {
          return@withContext perAyah.mapValues { (_, u) -> ReciterAudioSegment(url = u) }
        }
        val weighted =
          if (localSurah != null && ayahs.isNotEmpty()) {
            val dur = probeAudioDurationMs(reciter.id, surahNumber, localSurah)
            buildWeightedSegmentsFromDuration(
              sourceUrl = Uri.fromFile(File(localSurah)).toString(),
              surahNumber = surahNumber,
              durationMs = dur,
              ayahs = ayahs,
            )
          } else {
            emptyMap()
          }
        return@withContext weighted + perAyah.mapValues { (_, u) -> ReciterAudioSegment(url = u) }
      }

      // 1. Auto-cached / direct per-ayah URLs (EveryAyah or verified AlQuranCloud edition)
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
          .mapValues { (_, u) -> ReciterAudioSegment(url = u) }
      }

      val edition = SurahCatalog.resolveAyahEdition(reciter)
      if (!edition.isNullOrBlank()) {
        val directEditionMap =
          ayahs.associate { ayah ->
            val gNum =
              if (ayah.globalNumber > 0) ayah.globalNumber
              else SurahCatalog.globalAyahNumber(surahNumber, ayah.numberInSurah)
            ayah.numberInSurah to "https://cdn.islamic.network/quran/audio/128/$edition/$gNum.mp3"
          }
        persistCachedUrlMap(reciter.id, surahNumber, directEditionMap)
        return@withContext resolveCachedAyahUrls(reciter.id, surahNumber, directEditionMap)
          .mapValues { (_, u) -> ReciterAudioSegment(url = u) }
      }

      val diskMap = loadCachedUrlMap(reciter, surahNumber)
      if (
        diskMap.isNotEmpty() &&
        ayahs.isNotEmpty() &&
        ayahs.all { !diskMap[it.numberInSurah].isNullOrBlank() }
      ) {
        return@withContext resolveCachedAyahUrls(reciter.id, surahNumber, diskMap)
          .mapValues { (_, u) -> ReciterAudioSegment(url = u) }
      }

      // 2. Official mp3quran ayat_timing API (exact per-ayah timestamps on the Qari's own MP3)
      val sourceUri = resolveSurahSourceUri(reciter, surahNumber, localAudioPath)
      val readId = resolveTimingReadId(reciter)
      if (readId != null && sourceUri.isNotBlank()) {
        val timings = loadOrFetchAyatTimings(surahNumber, readId)
        val timingSegments = timingsToSegmentMap(timings, sourceUri, surahNumber, ayahs)
        if (timingSegments.isNotEmpty()) {
          return@withContext timingSegments
        }
      }

      // 3. Weighted full-surah clipping fallback on the Qari's own MP3 / downloaded local file
      if (sourceUri.isNotBlank() && ayahs.isNotEmpty()) {
        val dur = probeAudioDurationMs(reciter.id, surahNumber, sourceUri)
        val weighted = buildWeightedSegmentsFromDuration(sourceUri, surahNumber, dur, ayahs)
        if (weighted.isNotEmpty()) {
          return@withContext weighted
        }
      }

      // 4. Genuine Alafasy fallback ONLY for Alafasy reciter
      if (SurahCatalog.isAlafasyReciter(reciter)) {
        val fallbackMap =
          ayahs.associate { ayah ->
            val gNum =
              if (ayah.globalNumber > 0) ayah.globalNumber
              else SurahCatalog.globalAyahNumber(surahNumber, ayah.numberInSurah)
            ayah.numberInSurah to "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$gNum.mp3"
          }
        persistCachedUrlMap(reciter.id, surahNumber, fallbackMap)
        resolveCachedAyahUrls(reciter.id, surahNumber, fallbackMap)
          .mapValues { (_, u) -> ReciterAudioSegment(url = u) }
      } else {
        emptyMap()
      }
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
    val diskUrl = loadCachedUrlMap(reciter, surahNumber)[ayahNumber]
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
    fetchReciterAyahAudioSegments(surahNumber, reciter, ayahs)
      .filterValues { !it.isClipped }
      .mapValues { (_, seg) -> seg.url }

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
    arabicAyahSegments: Map<Int, ReciterAudioSegment>,
    startAyahNumber: Int = 1,
  ) =
    withContext(Dispatchers.IO) {
      if (reciter.isLocalCustom || reciter.id.startsWith("local_qari_")) return@withContext
      // Let ExoPlayer establish the active ayah stream first before background caching
      delay(1500L)
      val surahPadded = surah.number.toString().padStart(3, '0')
      val safeReciter = safeToken(reciter.id)

      // 1. Pre-cache genuine unclipped per-ayah MP3 files starting from startAyahNumber outward
      val orderedAyahs =
        ayahs.filter { it.numberInSurah >= startAyahNumber } +
          ayahs.filter { it.numberInSurah < startAyahNumber }
      for (ayah in orderedAyahs) {
        if (!currentCoroutineContext().isActive) return@withContext
        val seg = arabicAyahSegments[ayah.numberInSurah] ?: continue
        if (seg.isClipped || seg.url.isBlank() || seg.url.startsWith("file://")) continue
        val ayahPadded = ayah.numberInSurah.toString().padStart(3, '0')
        val destAyah = File(autoAyahAudioDir, "${safeReciter}_${surahPadded}_${ayahPadded}.mp3")
        if (!isValidAudioFile(destAyah)) {
          if (destAyah.exists()) runCatching { destAyah.delete() }
          downloadUrlToFileSilently(seg.url, destAyah)
          delay(180L)
        }
      }

      if (!currentCoroutineContext().isActive) return@withContext
      // 2. Pre-cache full-surah MP3 (makes clipped ayat_timing reciters instant offline for all remaining ayahs!)
      val fullSurahUrl = reciter.surahAudioUrl(surah.number)
      if (fullSurahUrl.isNotBlank()) {
        val destFull = File(autoSurahAudioDir, "${safeReciter}_${surahPadded}.mp3")
        if (!isValidAudioFile(destFull)) {
          if (destFull.exists()) runCatching { destFull.delete() }
          downloadUrlToFileSilently(fullSurahUrl, destFull)
        }
      }
    }

  private suspend fun downloadUrlToFileSilently(url: String, destFile: File) {
    val partFile = File(destFile.parentFile, "${destFile.name}.part")
    val request =
      Request.Builder()
        .url(url)
        .header("User-Agent", "QuranVision/1.0 (Android)")
        .build()
    val call = QuranNetworkClients.okHttpClient.newCall(request)
    try {
      call.execute().use { response ->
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
        val buffer = ByteArray(16 * 1024)
        body.byteStream().use { input ->
          FileOutputStream(partFile).use { output ->
            while (true) {
              if (!currentCoroutineContext().isActive) {
                call.cancel()
                throw CancellationException("Audio pre-cache cancelled")
              }
              val read = input.read(buffer)
              if (read == -1) break
              output.write(buffer, 0, read)
            }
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
    } catch (err: CancellationException) {
      runCatching { call.cancel() }
      runCatching { partFile.delete() }
      throw err
    } catch (_: Throwable) {
      runCatching { partFile.delete() }
    }
  }

  private fun CachedAyahEntity.toModel(): AyahItem {
    QuranWbwLexicon.init(context.applicationContext)
    SindhiQuranLexicon.init(context.applicationContext)
    // Older installs cached an altered copy, so the bundled text always wins.
    val enrichedSindhi =
      SindhiTranslation.verse(context, surahNumber, numberInSurah) ?: sindhiText
    val decodedWords: List<AyahWordItem> =
      WordAlignmentHelper.decodeWordsJson(wordsJson, sindhiTextFallback = enrichedSindhi).ifEmpty {
        WordAlignmentHelper.buildAyahWords(
          arabicText = arabicText,
          urduText = urduText,
          sindhiText = enrichedSindhi,
          remoteWords = emptyList(),
          englishText = englishText,
        )
      }
    return AyahItem(
      numberInSurah = numberInSurah,
      globalNumber = globalNumber,
      arabicText = arabicText,
      sindhiText = enrichedSindhi,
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

  suspend fun surahHasRemoteWbwCached(surahNumber: Int): Boolean =
    withContext(Dispatchers.IO) {
      val cached = runCatching { dao.getCachedAyahs(surahNumber) }.getOrDefault(emptyList())
      cached.isNotEmpty() && cached.all { WordAlignmentHelper.isRemoteWbwWordsJson(it.wordsJson) }
    }

  private suspend fun fetchVerseWordByWord(
    surahNumber: Int,
    ayahNumber: Int,
    languageCode: String,
  ): List<QuranComWordDto> {
    return try {
      QuranNetworkClients.quranComV4Api.getVerseWords(
        verseKey = "$surahNumber:$ayahNumber",
        language = languageCode,
      ).verse?.words.orEmpty()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      emptyList()
    }
  }

  private suspend fun fetchChapterWordByWord(
    surahNumber: Int,
    languageCode: String,
  ): Map<Int, List<QuranComWordDto>> {
    for (attempt in 0..1) {
      try {
        val firstPage =
          QuranNetworkClients.quranComV4Api.getChapterWords(
            chapterNumber = surahNumber,
            language = languageCode,
            perPage = 300,
            page = 1,
          )
        val allVerses = firstPage.verses.toMutableList()
        val totalPages = firstPage.pagination?.totalPages ?: 1
        if (totalPages > 1) {
          for (pageNum in 2..totalPages) {
            val extra =
              QuranNetworkClients.quranComV4Api.getChapterWords(
                chapterNumber = surahNumber,
                language = languageCode,
                perPage = 300,
                page = pageNum,
              )
            allVerses.addAll(extra.verses)
          }
        }
        return buildMap {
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
        if (attempt == 0) delay(350L)
      }
    }
    return emptyMap()
  }

  private suspend fun fetchSindhiVerses(surahNumber: Int): Map<Int, String> {
    val bundled = SindhiTranslation.surah(context, surahNumber)
    if (bundled.isNotEmpty()) return bundled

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
        val surahAyahsForDownload = fetchSurahAyahs(surah.number).getOrThrow()
        if (language == TranslationLanguage.URDU) {
          downloadUrduTranslationAudio(surahAyahsForDownload, surah.number) { p -> onProgress(p * 0.2f) }
        }

        val safeReciter = reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val fileName = "${safeReciter}_${surah.number.toString().padStart(3, '0')}.mp3"
        val destFile = File(downloadsDir, fileName)
        val tempFile = File(downloadsDir, "$fileName.part")

        val localQariFile =
          getLocalQariSurahAudioPath(reciter.id, surah.number)?.let(::File)?.takeIf { isValidAudioFile(it) }
        val autoCachedSurahFile =
          File(autoSurahAudioDir, "${safeToken(reciter.id)}_${surah.number.toString().padStart(3, '0')}.mp3")
            .takeIf { isValidAudioFile(it) }
        val existingLocalSource = localQariFile ?: autoCachedSurahFile

        if (existingLocalSource != null) {
          existingLocalSource.copyTo(destFile, overwrite = true)
          onProgress(1f)
        } else {
          val url = reciter.surahAudioUrl(surah.number)
          if (url.isBlank()) {
            error("هن قاريءَ جي پوري سورة جي ڊائون لوڊ لنڪ دستياب ناهي")
          }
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

  fun observeLocalFavorites(): Flow<List<FavoriteRecitation>> =
    dao.observeLocalFavorites().map { entities -> entities.map { it.toModel() } }

  fun observeLocalBookmarks(): Flow<List<RecitationBookmark>> =
    dao.observeLocalBookmarks()
      .map { entities -> entities.map { it.toModel() } }
      .onEach { list ->
        cachedResumeBookmark =
          list.firstOrNull {
            it.id == RecitationBookmark.RESUME_DOC_ID ||
              it.bookmarkType == RecitationBookmark.TYPE_RESUME
          } ?: list.firstOrNull()
      }

  fun observePinnedFavoriteSurahs(): Flow<List<Int>> =
    dao.observeLocalFavoriteSurahs().map { list -> list.map { it.surahNumber } }

  suspend fun togglePinnedFavoriteSurah(surahNumber: Int): Boolean =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      val cleanNum = surahNumber.coerceIn(1, 114)
      val current = dao.getLocalFavoriteSurahsOnce()
      val added = current.none { it.surahNumber == cleanNum }
      if (added) {
        val minOrder = (current.minOfOrNull { it.pinnedOrder } ?: 0) - 1
        dao.upsertFavoriteSurah(
          LocalFavoriteSurahEntity(
            surahNumber = cleanNum,
            pinnedOrder = minOrder,
            createdAtMs = System.currentTimeMillis(),
          )
        )
      } else {
        dao.deleteFavoriteSurah(cleanNum)
      }
      added
    }

  suspend fun setPinnedFavoriteSurah(surahNumber: Int, pinned: Boolean) =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      val cleanNum = surahNumber.coerceIn(1, 114)
      if (pinned) {
        val current = dao.getLocalFavoriteSurahsOnce()
        if (current.none { it.surahNumber == cleanNum }) {
          val minOrder = (current.minOfOrNull { it.pinnedOrder } ?: 0) - 1
          dao.upsertFavoriteSurah(
            LocalFavoriteSurahEntity(
              surahNumber = cleanNum,
              pinnedOrder = minOrder,
              createdAtMs = System.currentTimeMillis(),
            )
          )
        }
      } else {
        dao.deleteFavoriteSurah(cleanNum)
      }
    }

  fun observeLocalFavoriteAyahItems(): Flow<List<FavoriteAyahQuickItem>> =
    dao.observeLocalFavoriteAyahs().map { entities ->
      entities.map { entity ->
        FavoriteAyahQuickItem(
          surahNumber = entity.surahNumber,
          ayahNumber = entity.ayahNumber,
          arabicSnippet = entity.arabicSnippet,
          sindhiSnippet = entity.sindhiSnippet,
          urduSnippet = entity.urduSnippet,
          englishSnippet = entity.englishSnippet,
          isFromBookmark = false,
        )
      }
    }

  fun observePinnedFavoriteAyahs(): Flow<List<Pair<Int, Int>>> =
    dao.observeLocalFavoriteAyahs().map { entities ->
      entities.map { it.surahNumber to it.ayahNumber }
    }

  suspend fun togglePinnedFavoriteAyah(surahNumber: Int, ayahNumber: Int): Boolean =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      val surah = SurahCatalog.findSurah(surahNumber)
      val cleanSurah = surah.number
      val cleanAyah = ayahNumber.coerceIn(1, surah.ayahCount)
      val existing = dao.getFavoriteAyah(cleanSurah, cleanAyah)
      if (existing != null) {
        dao.deleteFavoriteAyah(cleanSurah, cleanAyah)
        false
      } else {
        val cached = dao.getCachedAyah(cleanSurah, cleanAyah)
        val starter = STARTER_FAVORITE_AYAHS[cleanSurah to cleanAyah]
        val nowMs = System.currentTimeMillis()
        dao.upsertFavoriteAyah(
          LocalFavoriteAyahEntity(
            keyId = "${cleanSurah}_${cleanAyah}",
            surahNumber = cleanSurah,
            ayahNumber = cleanAyah,
            arabicSnippet =
              cached?.arabicText?.takeIf { it.isNotBlank() }
                ?: starter?.arabicSnippet
                ?: "${surah.nameArabic} • آيت $cleanAyah",
            sindhiSnippet = cached?.sindhiText ?: starter?.sindhiSnippet,
            urduSnippet = cached?.urduText ?: starter?.urduSnippet,
            englishSnippet = cached?.englishText ?: starter?.englishSnippet,
            pinnedOrder = -((nowMs / 1000L).toInt()),
            createdAtMs = nowMs,
          )
        )
        true
      }
    }

  fun starterFavoriteAyahPreset(surahNumber: Int, ayahNumber: Int): FavoriteAyahQuickItem? =
    STARTER_FAVORITE_AYAHS[surahNumber to ayahNumber]

  suspend fun resolveFavoriteAyahSnippet(
    surahNumber: Int,
    ayahNumber: Int,
  ): FavoriteAyahQuickItem? =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      val surah = SurahCatalog.findSurah(surahNumber)
      val cleanAyah = ayahNumber.coerceIn(1, surah.ayahCount)

      val savedFav = dao.getFavoriteAyah(surah.number, cleanAyah)
      if (savedFav != null &&
        !savedFav.sindhiSnippet.isNullOrBlank() &&
        !savedFav.urduSnippet.isNullOrBlank() &&
        !savedFav.englishSnippet.isNullOrBlank()
      ) {
        return@withContext FavoriteAyahQuickItem(
          surahNumber = surah.number,
          ayahNumber = cleanAyah,
          arabicSnippet = savedFav.arabicSnippet,
          sindhiSnippet = savedFav.sindhiSnippet,
          urduSnippet = savedFav.urduSnippet,
          englishSnippet = savedFav.englishSnippet,
        )
      }

      val cached = dao.getCachedAyah(surah.number, cleanAyah)
      val resolved: FavoriteAyahQuickItem? =
        if (cached != null && !cached.arabicText.isBlank()) {
          FavoriteAyahQuickItem(
            surahNumber = surah.number,
            ayahNumber = cleanAyah,
            arabicSnippet = cached.arabicText,
            sindhiSnippet = cached.sindhiText,
            urduSnippet = cached.urduText,
            englishSnippet = cached.englishText,
          )
        } else {
          val single = fetchSingleAyah(surah.number, cleanAyah).getOrNull()
          if (single != null && single.arabicText.isNotBlank()) {
            FavoriteAyahQuickItem(
              surahNumber = surah.number,
              ayahNumber = cleanAyah,
              arabicSnippet = single.arabicText,
              sindhiSnippet = single.sindhiText,
              urduSnippet = single.urduText,
              englishSnippet = single.englishText,
            )
          } else {
            STARTER_FAVORITE_AYAHS[surah.number to cleanAyah]
          }
        }

      // Persist resolved snippets locally in Room so they never need to be re-fetched
      if (resolved != null && savedFav != null) {
        dao.upsertFavoriteAyah(
          savedFav.copy(
            arabicSnippet = resolved.arabicSnippet,
            sindhiSnippet = resolved.sindhiSnippet ?: savedFav.sindhiSnippet,
            urduSnippet = resolved.urduSnippet ?: savedFav.urduSnippet,
            englishSnippet = resolved.englishSnippet ?: savedFav.englishSnippet,
          )
        )
      }
      resolved
    }

  private suspend fun migrateLegacyPrefsToRoomIfNeeded() {
    if (prefs.getBoolean("room_local_migrated_v1", false)) return

    val legacyBookmarks = loadLocalBookmarksFromPrefs()
    if (legacyBookmarks.isNotEmpty()) {
      dao.insertBookmarksIfAbsent(
        legacyBookmarks.map { bm ->
          LocalBookmarkEntity(
            id = bm.id,
            surahNumber = bm.surahNumber.toInt().coerceIn(1, 114),
            surahName = bm.surahName,
            ayahNumber = bm.ayahNumber.toInt().coerceAtLeast(1),
            ayahSnippet = bm.ayahSnippet,
            reciterId = bm.reciterId,
            reciterName = bm.reciterName,
            translationLanguage = bm.translationLanguage,
            bookmarkType = bm.bookmarkType,
            note = bm.note,
            createdAtSec = bm.createdAt?.seconds ?: 0L,
            updatedAtSec = bm.updatedAt?.seconds ?: 0L,
          )
        }
      )
    }

    val legacyFavorites = loadLocalFavoritesFromPrefs()
    if (legacyFavorites.isNotEmpty()) {
      dao.insertFavoritesIfAbsent(
        legacyFavorites.map { fav ->
          LocalFavoriteEntity(
            id = fav.id,
            reciterId = fav.reciterId,
            reciterName = fav.reciterName,
            surahNumber = fav.surahNumber.toInt().coerceIn(1, 114),
            surahName = fav.surahName,
            translationLanguage = fav.translationLanguage,
            audioUrl = fav.audioUrl,
            createdAtSec = fav.createdAt?.seconds ?: 0L,
          )
        }
      )
    }

    val pinnedSurahs = loadPinnedFavoriteSurahsFromPrefs()
    if (pinnedSurahs.isNotEmpty()) {
      val nowMs = System.currentTimeMillis()
      dao.insertFavoriteSurahsIfAbsent(
        pinnedSurahs.mapIndexed { idx, surahNum ->
          LocalFavoriteSurahEntity(
            surahNumber = surahNum,
            pinnedOrder = idx,
            createdAtMs = nowMs - idx,
          )
        }
      )
    }

    val pinnedAyahs = loadPinnedFavoriteAyahsFromPrefs()
    if (pinnedAyahs.isNotEmpty()) {
      val nowMs = System.currentTimeMillis()
      dao.insertFavoriteAyahsIfAbsent(
        pinnedAyahs.mapIndexed { idx, (sNum, aNum) ->
          val starter = STARTER_FAVORITE_AYAHS[sNum to aNum]
          val surah = SurahCatalog.findSurah(sNum)
          LocalFavoriteAyahEntity(
            keyId = "${sNum}_${aNum}",
            surahNumber = sNum,
            ayahNumber = aNum,
            arabicSnippet = starter?.arabicSnippet ?: "${surah.nameArabic} • آيت $aNum",
            sindhiSnippet = starter?.sindhiSnippet,
            urduSnippet = starter?.urduSnippet,
            englishSnippet = starter?.englishSnippet,
            pinnedOrder = idx,
            createdAtMs = nowMs - idx,
          )
        }
      )
    }

    prefs.edit().putBoolean("room_local_migrated_v1", true).apply()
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

  fun getLocalResumeBookmark(): RecitationBookmark? = cachedResumeBookmark

  suspend fun getLocalResumeBookmarkAsync(): RecitationBookmark? =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      dao.getResumeBookmark()?.toModel()?.also { cachedResumeBookmark = it }
    }

  suspend fun setLocalFavoriteState(
    reciter: Reciter,
    surah: SurahInfo,
    language: TranslationLanguage,
    isFavorite: Boolean,
  ) =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      val docId = favoriteDocId(reciter.id, surah.number, language)
      val safeReciterId =
        reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40).ifBlank { "qari" }
      if (isFavorite) {
        val nowSeconds = System.currentTimeMillis() / 1000L
        dao.upsertFavorite(
          LocalFavoriteEntity(
            id = docId,
            reciterId = safeReciterId,
            reciterName = reciter.name.trim().take(120).ifBlank { "قاري" },
            surahNumber = surah.number,
            surahName = surah.nameArabic.trim().take(120).ifBlank { "سورة ${surah.number}" },
            translationLanguage = language.code,
            audioUrl = reciter.surahAudioUrl(surah.number).take(500),
            createdAtSec = nowSeconds,
          )
        )
      } else {
        dao.deleteFavorite(docId)
      }
    }

  suspend fun removeLocalFavorite(favoriteId: String) =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      dao.deleteFavorite(favoriteId)
    }

  suspend fun setLocalAyahBookmarkState(
    surah: SurahInfo,
    ayahNumber: Int,
    ayahSnippet: String,
    reciter: Reciter,
    language: TranslationLanguage,
    isBookmarked: Boolean,
  ) =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      val boundedAyah = ayahNumber.coerceIn(1, surah.ayahCount.coerceIn(1, 286))
      val docId = ayahBookmarkDocId(surah.number, boundedAyah)
      if (isBookmarked) {
        val nowSeconds = System.currentTimeMillis() / 1000L
        val safeSurahName = surah.nameArabic.trim().take(120).ifBlank { "سورة ${surah.number}" }
        val safeSnippet = ayahSnippet.trim().take(280).ifBlank { "$safeSurahName • آيت $boundedAyah" }
        val safeReciterId =
          reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "qari" }
        val safeReciterName = reciter.name.trim().take(120).ifBlank { "قاري" }
        val existingCreated = dao.getBookmarkById(docId)?.createdAtSec ?: nowSeconds
        dao.upsertBookmark(
          LocalBookmarkEntity(
            id = docId,
            surahNumber = surah.number,
            surahName = safeSurahName,
            ayahNumber = boundedAyah,
            ayahSnippet = safeSnippet,
            reciterId = safeReciterId,
            reciterName = safeReciterName,
            translationLanguage = language.code,
            bookmarkType = RecitationBookmark.TYPE_SAVED,
            createdAtSec = existingCreated,
            updatedAtSec = nowSeconds,
          )
        )
      } else {
        dao.deleteBookmark(docId)
      }
    }

  suspend fun saveLocalResumeBookmark(
    surah: SurahInfo,
    ayahNumber: Int,
    ayahSnippet: String,
    reciter: Reciter,
    language: TranslationLanguage,
  ) =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      val boundedAyah = ayahNumber.coerceIn(1, surah.ayahCount.coerceIn(1, 286))
      val docId = RecitationBookmark.RESUME_DOC_ID
      val nowSeconds = System.currentTimeMillis() / 1000L
      val safeSurahName = surah.nameArabic.trim().take(120).ifBlank { "سورة ${surah.number}" }
      val safeSnippet = ayahSnippet.trim().take(280).ifBlank { "$safeSurahName • آيت $boundedAyah" }
      val safeReciterId =
        reciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "qari" }
      val safeReciterName = reciter.name.trim().take(120).ifBlank { "قاري" }
      val existingCreated = dao.getBookmarkById(docId)?.createdAtSec ?: nowSeconds
      val entity =
        LocalBookmarkEntity(
          id = docId,
          surahNumber = surah.number,
          surahName = safeSurahName,
          ayahNumber = boundedAyah,
          ayahSnippet = safeSnippet,
          reciterId = safeReciterId,
          reciterName = safeReciterName,
          translationLanguage = language.code,
          bookmarkType = RecitationBookmark.TYPE_RESUME,
          createdAtSec = existingCreated,
          updatedAtSec = nowSeconds,
        )
      dao.upsertBookmark(entity)
      cachedResumeBookmark = entity.toModel()
    }

  suspend fun removeLocalBookmark(bookmarkId: String) =
    withContext(Dispatchers.IO) {
      roomSeedJob.join()
      dao.deleteBookmark(bookmarkId)
    }

  private fun LocalFavoriteEntity.toModel(): FavoriteRecitation =
    FavoriteRecitation(
      id = id,
      userId = "local",
      reciterId = reciterId,
      reciterName = reciterName,
      surahNumber = surahNumber.toLong(),
      surahName = surahName,
      translationLanguage = translationLanguage,
      audioUrl = audioUrl,
      createdAt = if (createdAtSec > 0L) Timestamp(createdAtSec, 0) else null,
    )

  private fun LocalBookmarkEntity.toModel(): RecitationBookmark =
    RecitationBookmark(
      id = id,
      userId = "local",
      surahNumber = surahNumber.toLong(),
      surahName = surahName,
      ayahNumber = ayahNumber.toLong(),
      ayahSnippet = ayahSnippet,
      reciterId = reciterId,
      reciterName = reciterName,
      translationLanguage = translationLanguage,
      bookmarkType = bookmarkType,
      note = note,
      createdAt = if (createdAtSec > 0L) Timestamp(createdAtSec, 0) else null,
      updatedAt = if (updatedAtSec > 0L) Timestamp(updatedAtSec, 0) else null,
    )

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
              userId = "local",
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
}
