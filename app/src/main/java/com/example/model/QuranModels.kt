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

enum class AudioTranslationMode(
    val sindhiLabel: String,
    val shortLabel: String,
    val code: String
) {
    ARABIC_ONLY("صرف عربي تلاوت", "صرف عربي آڊيو", "ARABIC_ONLY"),
    ARABIC_THEN_SINDHI("عربي تلاوت کان پوءِ سنڌي آڊيو", "عربي + سنڌي آڊيو", "ARABIC_THEN_SINDHI"),
    ARABIC_THEN_URDU("عربي تلاوت کان پوءِ اردو آڊيو", "عربي + اردو آڊيو", "ARABIC_THEN_URDU"),
    SINDHI_ONLY("صرف سنڌي آڊيو ترجمو", "صرف سنڌي آڊيو", "SINDHI_ONLY"),
    URDU_ONLY("صرف اردو آڊيو ترجمو", "صرف اردو آڊيو", "URDU_ONLY"),
    ARABIC_THEN_ENGLISH("عربي تلاوت کان پوءِ انگريزي آڊيو", "عربي + English آڊيو", "ARABIC_THEN_ENGLISH"),
    ENGLISH_ONLY("صرف انگريزي آڊيو ترجمو", "صرف English آڊيو", "ENGLISH_ONLY");

    companion object {
        fun fromCode(raw: String?): AudioTranslationMode =
            entries.firstOrNull { it.code == raw || it.name == raw } ?: ARABIC_ONLY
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
  val builtInVoices: List<ElevenLabsVoice> = emptyList()
}

data class Reciter(
  val id: String,
  val name: String,
  val riwayat: String,
  val serverUrl: String,
  val availableSurahs: Set<Int> = (1..114).toSet(),
  val isUrduAudioEdition: Boolean = false,
  val ayahEditionId: String? = null,
  val countrySindhi: String = "عالم اسلام",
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

data class FavoriteAyahQuickItem(
  val surahNumber: Int,
  val ayahNumber: Int,
  val arabicSnippet: String,
  val sindhiSnippet: String? = null,
  val urduSnippet: String? = null,
  val englishSnippet: String? = null,
  val isFromBookmark: Boolean = false,
)

data class QuranDuaItem(
  val id: String,
  val titleSindhi: String,
  val arabicText: String,
  val sindhiMeaning: String,
  val surahNumber: Int,
  val ayahNumber: Int,
)

object QuranDuaCatalog {
  val allDuas: List<QuranDuaItem> =
    listOf(
      QuranDuaItem(
        id = "dua_1_6",
        titleSindhi = "هدايت ۽ سڌي راهه",
        arabicText = "اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
        sindhiMeaning = "اسان کي سڌي راهه تي هلاءِ",
        surahNumber = 1,
        ayahNumber = 6,
      ),
      QuranDuaItem(
        id = "dua_2_201",
        titleSindhi = "دنيا ۽ آخرت جي ڀلائي",
        arabicText = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
        sindhiMeaning = "اي اسان جا رب، اسان کي دنيا ۽ آخرت ۾ ڀلائي عطا فرماءِ",
        surahNumber = 2,
        ayahNumber = 201,
      ),
      QuranDuaItem(
        id = "dua_2_127",
        titleSindhi = "عبادت جي قبوليت",
        arabicText = "رَبَّنَا تَقَبَّلْ مِنَّا ۖ إِنَّكَ أَنتَ السَّمِيعُ الْعَلِيمُ",
        sindhiMeaning = "اي اسان جا رب، اسان کان هي عمل قبول فرماءِ",
        surahNumber = 2,
        ayahNumber = 127,
      ),
      QuranDuaItem(
        id = "dua_2_250",
        titleSindhi = "صبر ۽ ثابت قدمي",
        arabicText = "رَبَّنَا أَفْرِغْ عَلَيْنَا صَبْرًا وَثَبِّتْ أَقْدَامَنَا",
        sindhiMeaning = "اي اسان جا رب، اسان تي صبر نازل فرماءِ ۽ اسان جا قدم مضبوط رک",
        surahNumber = 2,
        ayahNumber = 250,
      ),
      QuranDuaItem(
        id = "dua_2_286",
        titleSindhi = "آساني ۽ بخشش",
        arabicText = "رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا",
        sindhiMeaning = "اي اسان جا رب، جيڪڏهن وساريون يا خطا ڪريون ته پڪڙ نه ڪجانءِ",
        surahNumber = 2,
        ayahNumber = 286,
      ),
      QuranDuaItem(
        id = "dua_3_8",
        titleSindhi = "دل جي هدايت",
        arabicText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً",
        sindhiMeaning = "اي اسان جا رب، هدايت کان پوءِ اسان جون دليون نه ڦيراءِ",
        surahNumber = 3,
        ayahNumber = 8,
      ),
      QuranDuaItem(
        id = "dua_3_147",
        titleSindhi = "گناهن جي معافي",
        arabicText = "رَبَّنَا اغْفِرْ لَنَا ذُنُوبَنَا وَإِسْرَافَنَا فِي أَمْرِنَا",
        sindhiMeaning = "اي اسان جا رب، اسان جا گناهه ۽ زيادتيون معاف فرماءِ",
        surahNumber = 3,
        ayahNumber = 147,
      ),
      QuranDuaItem(
        id = "dua_7_23",
        titleSindhi = "توبه ۽ رحم",
        arabicText = "رَبَّنَا ظَلَمْنَا أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ",
        sindhiMeaning = "اي رب، اسان پاڻ تي ظلم ڪيو، جيڪڏهن معاف نه ڪندين ته نقصان ۾ رهنداسين",
        surahNumber = 7,
        ayahNumber = 23,
      ),
      QuranDuaItem(
        id = "dua_14_40",
        titleSindhi = "نماز جي توفيق",
        arabicText = "رَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي",
        sindhiMeaning = "اي منهنجا رب، مون کي ۽ منهنجي اولاد کي نماز قائم ڪندڙ بڻاءِ",
        surahNumber = 14,
        ayahNumber = 40,
      ),
      QuranDuaItem(
        id = "dua_20_114",
        titleSindhi = "علم ۾ واڌ",
        arabicText = "رَّبِّ زِدْنِي عِلْمًا",
        sindhiMeaning = "اي منهنجا رب، منهنجي علم ۾ اضافو فرماءِ",
        surahNumber = 20,
        ayahNumber = 114,
      ),
      QuranDuaItem(
        id = "dua_21_87",
        titleSindhi = "مصيبت کان نجات",
        arabicText = "لَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ",
        sindhiMeaning = "توهان کانسواءِ ڪو معبود ناهي، تون پاڪ آهين، بيشڪ آءٌ خطاوارن مان آهيان",
        surahNumber = 21,
        ayahNumber = 87,
      ),
      QuranDuaItem(
        id = "dua_23_118",
        titleSindhi = "مغفرت ۽ رحمت",
        arabicText = "رَّبِّ اغْفِرْ وَارْحَمْ وَأَنتَ خَيْرُ الرَّاحِمِينَ",
        sindhiMeaning = "اي منهنجا رب، معاف فرماءِ ۽ رحم فرماءِ، تون بهترين رحم ڪندڙ آهين",
        surahNumber = 23,
        ayahNumber = 118,
      ),
      QuranDuaItem(
        id = "dua_25_74",
        titleSindhi = "نيڪ اولاد ۽ گهر",
        arabicText = "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ",
        sindhiMeaning = "اي اسان جا رب، اسان کي گهروارن ۽ اولاد مان اکين جي ٿڌاڻ عطا فرماءِ",
        surahNumber = 25,
        ayahNumber = 74,
      ),
      QuranDuaItem(
        id = "dua_28_24",
        titleSindhi = "رزق ۽ خير جي دعا",
        arabicText = "رَبِّ إِنِّي لِمَا أَنزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ",
        sindhiMeaning = "اي منهنجا رب، جيڪا به ڀلائي تون مون ڏانهن نازل فرمائين آءٌ ان جو محتاج آهيان",
        surahNumber = 28,
        ayahNumber = 24,
      ),
      QuranDuaItem(
        id = "dua_59_10",
        titleSindhi = "سڀني مؤمنن لاءِ دعا",
        arabicText = "رَبَّنَا اغْفِرْ لَنَا وَلِإِخْوَانِنَا الَّذِينَ سَبَقُونَا بِالْإِيمَانِ",
        sindhiMeaning = "اي اسان جا رب، اسان کي ۽ اسان کان اڳ ايمان آڻيندڙ ڀائرن کي معاف فرماءِ",
        surahNumber = 59,
        ayahNumber = 10,
      ),
    )
}

data class AyahWordItem(
  val position: Int,
  val arabicWord: String,
  val urduTranslation: String? = null,
  val sindhiTranslation: String? = null,
  val englishTranslation: String? = null,
  val dictionaryMeaning: String? = null,
)

data class AyahItem(
  val numberInSurah: Int,
  val globalNumber: Int,
  val arabicText: String,
  val sindhiText: String?,
  val urduText: String?,
  val englishText: String? = null,
  val urduAudioUrl: String? = null,
  val juz: Int = 0,
  val page: Int = 0,
  val ruku: Int = 0,
  val manzil: Int = 0,
  val hizbQuarter: Int = 0,
  val words: List<AyahWordItem> = emptyList(),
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
  val isStopped: Boolean = false,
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
  val isMuted: Boolean = false,
  val isOfflineSource: Boolean = false,
  val errorMessage: String? = null,
)
