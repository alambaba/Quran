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
            entries.firstOrNull { it.code == raw || it.name == raw } ?: ENGLISH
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

data class CombinedLanguageMenuOption(
  val id: String,
  val label: String,
  val shortLabel: String,
  val displayMode: ReaderDisplayMode,
  val language: TranslationLanguage,
  val audioMode: AudioTranslationMode,
) {
  companion object {
    val allOptions: List<CombinedLanguageMenuOption> =
      listOf(
        CombinedLanguageMenuOption(
          id = "ar_sd",
          label = "عربي+سنڌي",
          shortLabel = "عربي+سنڌي",
          displayMode = ReaderDisplayMode.BOTH,
          language = TranslationLanguage.SINDHI,
          audioMode = AudioTranslationMode.ARABIC_THEN_SINDHI,
        ),
        CombinedLanguageMenuOption(
          id = "ar_ur",
          label = "عربي+اردو",
          shortLabel = "عربي+اردو",
          displayMode = ReaderDisplayMode.BOTH,
          language = TranslationLanguage.URDU,
          audioMode = AudioTranslationMode.ARABIC_THEN_URDU,
        ),
        CombinedLanguageMenuOption(
          id = "ar_en",
          label = "Arabic + English",
          shortLabel = "Arabic+En",
          displayMode = ReaderDisplayMode.BOTH,
          language = TranslationLanguage.ENGLISH,
          audioMode = AudioTranslationMode.ARABIC_THEN_ENGLISH,
        ),
        CombinedLanguageMenuOption(
          id = "ar_only",
          label = "عربي",
          shortLabel = "عربي",
          displayMode = ReaderDisplayMode.ARABIC_ONLY,
          language = TranslationLanguage.NONE,
          audioMode = AudioTranslationMode.ARABIC_ONLY,
        ),
        CombinedLanguageMenuOption(
          id = "sd_only",
          label = "سنڌي",
          shortLabel = "سنڌي",
          displayMode = ReaderDisplayMode.TRANSLATION_ONLY,
          language = TranslationLanguage.SINDHI,
          audioMode = AudioTranslationMode.SINDHI_ONLY,
        ),
        CombinedLanguageMenuOption(
          id = "ur_only",
          label = "اردو",
          shortLabel = "اردو",
          displayMode = ReaderDisplayMode.TRANSLATION_ONLY,
          language = TranslationLanguage.URDU,
          audioMode = AudioTranslationMode.URDU_ONLY,
        ),
        CombinedLanguageMenuOption(
          id = "en_only",
          label = "English",
          shortLabel = "English",
          displayMode = ReaderDisplayMode.TRANSLATION_ONLY,
          language = TranslationLanguage.ENGLISH,
          audioMode = AudioTranslationMode.ENGLISH_ONLY,
        ),
      )

    fun resolveActive(
      displayMode: ReaderDisplayMode,
      language: TranslationLanguage,
      audioMode: AudioTranslationMode,
    ): CombinedLanguageMenuOption {
      val exact =
        allOptions.firstOrNull { opt ->
          opt.displayMode == displayMode &&
            (opt.language == language || (opt.language == TranslationLanguage.NONE && language == TranslationLanguage.NONE)) &&
            opt.audioMode == audioMode
        }
      if (exact != null) return exact
      return allOptions.firstOrNull { it.displayMode == displayMode && it.language == language }
        ?: allOptions.firstOrNull { it.audioMode == audioMode }
        ?: allOptions.first()
    }
  }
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
  val builtInVoices: List<ElevenLabsVoice> =
    listOf(
      ElevenLabsVoice(
        voiceId = "pNInz6obpgDQGcFmaJgB",
        name = "آدم (معياري قدرتي آواز)",
        isCustom = false,
      )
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
  val countrySindhi: String = "عالم اسلام",
  val isLocalCustom: Boolean = false,
  val moshafId: Int? = null,
) {
  fun surahAudioUrl(surahNumber: Int): String {
    if (serverUrl.isBlank()) return ""
    val padded = surahNumber.toString().padStart(3, '0')
    val base = if (serverUrl.endsWith("/")) serverUrl else "$serverUrl/"
    return "$base$padded.mp3"
  }
}

data class ReciterAudioSegment(
  val url: String,
  val clipStartMs: Long? = null,
  val clipEndMs: Long? = null,
) {
  val isClipped: Boolean
    get() = clipStartMs != null && clipEndMs != null && clipEndMs > clipStartMs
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
  val rabbanaDuas: List<QuranDuaItem> =
    listOf(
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
        id = "dua_2_128",
        titleSindhi = "فرمانبرداري ۽ توبه",
        arabicText = "رَبَّنَا وَاجْعَلْنَا مُسْلِمَيْنِ لَكَ وَمِن ذُرِّيَّتِنَا أُمَّةً مُّسْلِمَةً لَّكَ",
        sindhiMeaning = "اي اسان جا رب، اسان کي پنهنجو فرمانبردار بڻاءِ",
        surahNumber = 2,
        ayahNumber = 128,
      ),
      QuranDuaItem(
        id = "dua_2_250",
        titleSindhi = "صبر ۽ ثابت قدمي",
        arabicText = "رَبَّنَا أَفْرِغْ عَلَيْنَا صَبْرًا وَثَبِّتْ أَقْدَامَنَا وَانصُرْنَا",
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
        titleSindhi = "دل جي هدايت ۽ رحمت",
        arabicText = "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِن لَّدُنكَ رَحْمَةً",
        sindhiMeaning = "اي اسان جا رب، هدايت کان پوءِ اسان جون دليون نه ڦيراءِ",
        surahNumber = 3,
        ayahNumber = 8,
      ),
      QuranDuaItem(
        id = "dua_3_16",
        titleSindhi = "ايمان ۽ گناهن جي بخشش",
        arabicText = "رَبَّنَا إِنَّنَا آمَنَّا فَاغْفِرْ لَنَا ذُنُوبَنَا وَقِنَا عَذَابَ النَّارِ",
        sindhiMeaning = "اي اسان جا رب، اسان ايمان آندو، اسان جا گناهه معاف فرماءِ",
        surahNumber = 3,
        ayahNumber = 16,
      ),
      QuranDuaItem(
        id = "dua_3_147",
        titleSindhi = "گناهن جي معافي",
        arabicText = "رَبَّنَا اغْفِرْ لَنَا ذُنُوبَنَا وَإِسْرَافَنَا فِي أَمْرِنَا وَثَبِّتْ أَقْدَامَنَا",
        sindhiMeaning = "اي اسان جا رب، اسان جا گناهه ۽ زيادتيون معاف فرماءِ",
        surahNumber = 3,
        ayahNumber = 147,
      ),
      QuranDuaItem(
        id = "dua_3_191",
        titleSindhi = "باطل کان پناهه",
        arabicText = "رَبَّنَا مَا خَلَقْتَ هَٰذَا بَاطِلًا سُبْحَانَكَ فَقِنَا عَذَابَ النَّارِ",
        sindhiMeaning = "اي اسان جا رب، تو هي سڀ بي مقصد ناهي بڻايو، اسان کي دوزخ کان بچاءِ",
        surahNumber = 3,
        ayahNumber = 191,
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
        id = "dua_7_47",
        titleSindhi = "ظالمن کان بچاءُ",
        arabicText = "رَبَّنَا لَا تَجْعَلْنَا مَعَ الْقَوْمِ الظَّالِمِينَ",
        sindhiMeaning = "اي اسان جا رب، اسان کي ظالمن سان گڏ نه ڪر",
        surahNumber = 7,
        ayahNumber = 47,
      ),
      QuranDuaItem(
        id = "dua_7_126",
        titleSindhi = "صبر ۽ ايمان تي خاتمو",
        arabicText = "رَبَّنَا أَفْرِغْ عَلَيْنَا صَبْرًا وَتَوَفَّنَا مُسْلِمِينَ",
        sindhiMeaning = "اي اسان جا رب، اسان تي صبر عطا فرماءِ ۽ مسلمان حالت ۾ وفات ڏي",
        surahNumber = 7,
        ayahNumber = 126,
      ),
      QuranDuaItem(
        id = "dua_14_41",
        titleSindhi = "پاڻ ۽ والدين لاءِ بخشش",
        arabicText = "رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ",
        sindhiMeaning = "اي اسان جا رب، مون کي، منهنجي والدين ۽ سڀني مؤمنن کي معاف فرماءِ",
        surahNumber = 14,
        ayahNumber = 41,
      ),
      QuranDuaItem(
        id = "dua_18_10",
        titleSindhi = "خاص رحمت ۽ سڌو رستو",
        arabicText = "رَبَّنَا آتِنَا مِن لَّدُنكَ رَحْمَةً وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًا",
        sindhiMeaning = "اي اسان جا رب، اسان کي پنهنجي پاران رحمت ۽ ڪم ۾ هدايت عطا فرماءِ",
        surahNumber = 18,
        ayahNumber = 10,
      ),
      QuranDuaItem(
        id = "dua_23_109",
        titleSindhi = "مغفرت ۽ رحمت جي دعا",
        arabicText = "رَبَّنَا آمَنَّا فَاغْفِرْ لَنَا وَارْحَمْنَا وَأَنتَ خَيْرُ الرَّاحِمِينَ",
        sindhiMeaning = "اي اسان جا رب، اسان ايمان آندو، معاف فرماءِ ۽ رحم فرماءِ",
        surahNumber = 23,
        ayahNumber = 109,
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
        id = "dua_59_10",
        titleSindhi = "سڀني مؤمنن لاءِ دعا",
        arabicText = "رَبَّنَا اغْفِرْ لَنَا وَلِإِخْوَانِنَا الَّذِينَ سَبَقُونَا بِالْإِيمَانِ",
        sindhiMeaning = "اي اسان جا رب، اسان کي ۽ اسان کان اڳ ايمان آڻيندڙ ڀائرن کي معاف فرماءِ",
        surahNumber = 59,
        ayahNumber = 10,
      ),
      QuranDuaItem(
        id = "dua_60_4",
        titleSindhi = "الله تي ڀروسو",
        arabicText = "رَبَّنَا عَلَيْكَ تَوَكَّلْنَا وَإِلَيْكَ أَنَبْنَا وَإِلَيْكَ الْمَصِيرُ",
        sindhiMeaning = "اي اسان جا رب، اسان تو تي ڀروسو ڪيو ۽ تنهنجي ئي طرف موٽڻو آهي",
        surahNumber = 60,
        ayahNumber = 4,
      ),
      QuranDuaItem(
        id = "dua_66_8",
        titleSindhi = "مڪمل نور ۽ مغفرت",
        arabicText = "رَبَّنَا أَتْمِمْ لَنَا نُورَنَا وَاغْفِرْ لَنَا ۖ إِنَّكَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ",
        sindhiMeaning = "اي اسان جا رب، اسان جو نور مڪمل فرماءِ ۽ اسان کي معاف فرماءِ",
        surahNumber = 66,
        ayahNumber = 8,
      ),
    )

  val allDuas: List<QuranDuaItem> = rabbanaDuas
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
  val translationLanguage: TranslationLanguage = TranslationLanguage.ENGLISH,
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
  val isLooping: Boolean = false,
  val isOfflineSource: Boolean = false,
  val errorMessage: String? = null,
)
