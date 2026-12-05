package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TranslationLanguage(val sindhiLabel: String, val code: String) {
    NONE("بنا ترجمي (صرف تلاوت)", "NONE"),
    SINDHI("سنڌي ترجمو", "SINDHI"),
    URDU("اردو ترجمو", "URDU"),
    ENGLISH("English Translation", "ENGLISH");

    companion object {
        fun fromCode(raw: String?): TranslationLanguage =
            entries.firstOrNull { it.code == raw || it.name == raw } ?: SINDHI
    }
}
  

enum class ReaderDisplayMode(val sindhiLabel: String, val code: String) {
  BOTH("ٻئي", "BOTH"),
  ARABIC_ONLY("خالي عربي", "ARABIC_ONLY"),
  TRANSLATION_ONLY("خالي ترجمو", "TRANSLATION_ONLY");

  companion object {
    fun fromCode(raw: String?): ReaderDisplayMode =
      entries.firstOrNull { it.code == raw || it.name == raw } ?: BOTH
  }
}

    ARABIC_THEN_URDU(
        "عربي تلاوت کان پوءِ اردو آڊيو",
        "عربي + اردو آڊيو",
        "ARABIC_THEN_URDU"
    ),

    SINDHI_ONLY("صرف سنڌي آڊيو ترجمو", "صرف سنڌي آڊيو", "SINDHI_ONLY"),

    URDU_ONLY("صرف اردو آڊيو ترجمو", "صرف اردو آڊيو", "URDU_ONLY"),

    ARABIC_THEN_ENGLISH(
        "enum class AudioTranslationMode(
    val sindhiLabel: String,
    val shortLabel: String,
    val code: String
) {
    ARABIC_ONLY("صرف عربي تلاوت", "صرف عربي آڊيو", "ARABIC_ONLY"),

    ARABIC_THEN_SINDHI(
        "عربي تلاوت کان پوءِ سنڌي آڊيو",
        "عربي + سنڌي آڊيو",
        "ARABIC_THEN_SINDHI"
    ),

    ARABIC_THEN_URDU(
        "عربي تلاوت کان پوءِ اردو آڊيو",
        "عربي + اردو آڊيو",
        "ARABIC_THEN_URDU"
    ),

    SINDHI_ONLY("صرف سنڌي آڊيو ترجمو", "صرف سنڌي آڊيو", "SINDHI_ONLY"),

    URDU_ONLY("صرف اردو آڊيو ترجمو", "صرف اردو آڊيو", "URDU_ONLY"),

    ARABIC_THEN_ENGLISH(
        "عربي تلاوت کان پوءِ انگريزي آڊيو",
        "عربي + English آڊيو",
        "ARABIC_THEN_ENGLISH"
    ),

    ENGLISH_ONLY(
        "صرف انگريزي آڊيو ترجمو",
        "صرف English آڊيو",
        "ENGLISH_ONLY"
    );

    companion object {
        fun fromCode(raw: String?): AudioTranslationMode =
            entries.firstOrNull { it.code == raw || it.name == raw }
                ?: ARABIC_ONLY
    }
}عربي تلاوت کان پوءِ انگريزي آڊيو",
        "عربي + English آڊيو",
        "ARABIC_THEN_ENGLISH"
    ),

    ENGLISH_ONLY(
        "صرف انگريزي آڊيو ترجمو",
        "صرف English آڊيو",
        "ENGLISH_ONLY"
    );

    companion object {
        fun fromCode(raw: String?): AudioTranslationMode =
            entries.firstOrNull { it.code == raw || it.name == raw }
                ?: ARABIC_ONLY
    }
}
enum class PlaybackPhase(val sindhiLabel: String) {
  ARABIC("عربي تلاوت"),
  TRANSLATION("ترجمو"),
}

data class ElevenLabsVoice(
  val voiceId: String,
  val name: String,
  val isCustom: Boolean = false,
)

enum class ElevenLabsModelOption(val modelId: String, val sindhiLabel: String) {
  ELEVEN_V4("eleven_v4", "Eleven v4 (جديد ترين • بهترين)"),
  ELEVEN_V4_TURBO("eleven_v4_turbo", "Eleven v4 Turbo (تيز)"),
  ELEVEN_V3("eleven_v3", "Eleven v3"),
  MULTILINGUAL_V2("eleven_multilingual_v2", "Multilingual v2"),
  ;

  companion object {
    fun fromId(id: String?): ElevenLabsModelOption =
      entries.firstOrNull { it.modelId == id } ?: ELEVEN_V4
  }
}

object ElevenLabsDefaults {
  val builtInVoices =
    listOf(
      ElevenLabsVoice(voiceId = "JBFqnCBsd6RMkjVDRZzb", name = "George — باوقار مردانو آواز"),
      ElevenLabsVoice(voiceId = "pNInz6obpgDQGcFmaJgB", name = "Adam — گهرو آواز"),
      ElevenLabsVoice(voiceId = "TX3LPaxmHKxFdv7VOQHJ", name = "Liam — صاف تلاوت انداز"),
      ElevenLabsVoice(voiceId = "EXAVITQu4vr4xnSDxMaL", name = "Sarah — نرم آواز"),
      ElevenLabsVoice(voiceId = "21m00Tcm4TlvDq8ikWAM", name = "Rachel — واضح آواز"),
    )
}

data class Reciter(
  val id: String,
  val name: String,
  val riwayat: String,
  val serverUrl: String,
  val availableSurahs: Set<Int> = (1..114).toSet(),
  val isUrduAudioEdition: Boolean = false,
  val ayahEditionId: String? = null,
) {
  fun surahAudioUrl(surahNumber: Int): String {
    val padded = surahNumber.toString().padStart(3, '0')
    val base = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
    return "$base$padded.mp3"
  }
}

data class SurahInfo(
  val number: Int,
  val nameArabic: String,
  val englishName: String,
  val ayahCount: Int,
  val revelationPlaceSindhi: String,
)

data class AyahWordItem(
  val position: Int,
  val arabicWord: String,
  val urduTranslation: String? = null,
  val sindhiTranslation: String? = null,
  val englishTranslation: String? = null,
  
)



@Keep
@IgnoreExtraProperties
data class FavoriteRecitation(
  @DocumentId val id: String = "",
  val userId: String = "",
  val reciterId: String = "",
  val reciterName: String = "",
  val surahNumber: Long = 1L,
  val surahName: String = "",
  val translationLanguage: String = TranslationLanguage.SINDHI.code,
  val audioUrl: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)
data class AyahItem(
    val numberInSurah: Int,
    val globalNumber: Int,
    val arabicText: String,
    val sindhiText: String?,
    val urduText: String?,
    val urduAudioUrl: String? = null,
    val juz: Int = 0,
    val page: Int = 0,
    val ruku: Int = 0,
    val manzil: Int = 0,
    val hizbQuarter: Int = 0,
    val words: List<AyahWordItem> = emptyList(),
    val englishText: String? = null,
)

@Keep
@IgnoreExtraProperties
data class RecitationBookmark(
  @DocumentId val id: String = "",
  val userId: String = "",
  val surahNumber: Long = 1L,
  val surahName: String = "",
  val ayahNumber: Long = 1L,
  val ayahSnippet: String = "",
  val reciterId: String = "",
  val reciterName: String = "",
  val translationLanguage: String = TranslationLanguage.SINDHI.code,
  val bookmarkType: String = TYPE_SAVED,
  val note: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  companion object {
    const val TYPE_SAVED = "SAVED"
    const val TYPE_RESUME = "RESUME"
    const val RESUME_DOC_ID = "current_position"
  }
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
  val userId: String = "",
  val readerFontSizeSp: Long = 30L,
  val preferredLanguage: String = TranslationLanguage.SINDHI.code,
  val lastReciterId: String? = null,
  val lastSurahNumber: Long? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

sealed interface DownloadState {
  data object Idle : DownloadState
  data class Downloading(val progress: Float) : DownloadState
  data class Downloaded(val localPath: String, val sizeBytes: Long) : DownloadState
  data class Failed(val message: String) : DownloadState
}

data class PlaybackUiState(
  val isVisible: Boolean = false,
  val isExpanded: Boolean = false,
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val reciter: Reciter? = null,
  val surah: SurahInfo? = null,
  val translationLanguage: TranslationLanguage = TranslationLanguage.SINDHI,
  val audioMode: AudioTranslationMode = AudioTranslationMode.ARABIC_ONLY,
  val useUrduAudioTrack: Boolean = false,
  val useElevenLabsForSindhi: Boolean = false,
  val activeVoiceName: String? = null,
  val currentAyahNumber: Int? = null,
  val currentPhase: PlaybackPhase = PlaybackPhase.ARABIC,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1.0f,
  val isOfflineSource: Boolean = false,
  val errorMessage: String? = null,
)
