package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ArabicSindhiDictionary
import com.example.data.QuranWbwLexicon
import com.example.data.SindhiQuranLexicon
import com.example.data.WordAlignmentHelper
import com.example.data.remote.QuranComWordDto
import com.example.data.remote.QuranComWordTranslationDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WordByWordTranslationTest {

  private lateinit var context: Context

  private val urduOnlyChars = setOf('ہ', 'ے', 'ں', 'ٹ', 'ڈ', 'ڑ', 'ۓ')
  private val leakedUrduWordRegex =
    Regex("(?:^|\\s)(?:کو|کا|کی|کے|ہے|ہیں|لئے|لیے|گے|گا|گی|کرسکتے|دیجئے|دیجیے|پکڑتی|تھکاتی|نوجوانوں|چشمہ)(?:\\s|$)")

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    ArabicSindhiDictionary.init(context)
    QuranWbwLexicon.init(context)
    SindhiQuranLexicon.init(context)
  }

  private fun dto(
    pos: Int,
    uthmani: String,
    imlaei: String,
    translation: String?,
  ): QuranComWordDto =
    QuranComWordDto(
      id = pos,
      position = pos,
      charTypeName = "word",
      textUthmani = uthmani,
      textImlaei = imlaei,
      text = uthmani,
      translation = translation?.let { QuranComWordTranslationDto(text = it) },
    )

  private fun assertCleanSindhi(wordLabel: String, sd: String?) {
    assertNotNull("Sindhi missing for $wordLabel", sd)
    val value = sd!!.trim()
    assertTrue("Sindhi blank for $wordLabel", value.isNotEmpty())
    val badChar = value.firstOrNull { it in urduOnlyChars }
    assertTrue(
      "Urdu-only char '$badChar' leaked into Sindhi '$value' for $wordLabel",
      badChar == null,
    )
    assertFalse(
      "Urdu postposition/verb leaked into Sindhi '$value' for $wordLabel",
      leakedUrduWordRegex.containsMatchIn(value),
    )
  }

  @Test
  fun `surah isra 17_90 matches exact sindhi urdu and english online and offline`() {
    val arabicAyah = "وَقَالُوا۟ لَن نُّؤْمِنَ لَكَ حَتَّىٰ تَفْجُرَ لَنَا مِنَ ٱلْأَرْضِ يَنۢبُوعًا"
    val remoteUr =
      listOf(
        dto(1, "وَقَالُوا۟", "وَقَالُوا", "اور انہوں نے کہا"),
        dto(2, "لَن", "لَن", "ہم ہرگز نہ"),
        dto(3, "نُّؤْمِنَ", "نُّؤْمِنَ", "ایمان لائیں گے"),
        dto(4, "لَكَ", "لَكَ", "تیرے لئے"),
        dto(5, "حَتَّىٰ", "حَتَّىٰ", "یہاں تک کہ"),
        dto(6, "تَفْجُرَ", "تَفْجُرَ", "تو جاری کرے"),
        dto(7, "لَنَا", "لَنَا", "ہمارے لئے"),
        dto(8, "مِنَ", "مِنَ", "سے"),
        dto(9, "ٱلْأَرْضِ", "الْأَرْضِ", "زمین"),
        dto(10, "يَنۢبُوعًا", "يَنبُوعًا", "ایک چشمہ"),
      )
    val remoteEn =
      listOf(
        dto(1, "وَقَالُوا۟", "وَقَالُوا", "And they say"),
        dto(2, "لَن", "لَن", "Never"),
        dto(3, "نُّؤْمِنَ", "نُّؤْمِنَ", "we will believe"),
        dto(4, "لَكَ", "لَكَ", "in you"),
        dto(5, "حَتَّىٰ", "حَتَّىٰ", "until"),
        dto(6, "تَفْجُرَ", "تَفْجُرَ", "you cause to gush forth"),
        dto(7, "لَنَا", "لَنَا", "for us"),
        dto(8, "مِنَ", "مِنَ", "from"),
        dto(9, "ٱلْأَرْضِ", "الْأَرْضِ", "the earth"),
        dto(10, "يَنۢبُوعًا", "يَنبُوعًا", "a spring"),
      )

    val onlineWords =
      WordAlignmentHelper.buildAyahWords(
        arabicText = arabicAyah,
        urduText = "اور کہنے لگے کہ ہم تم پر ایمان نہیں لائیں گے جب تک کہ ہمارے لئے زمین سے چشمہ جاری کردو",
        sindhiText = "۽ چوندا آھن ته اسين توکي ھرگز نه مڃينداسون جيستائين زمين مان اسان لاءِ ڪو چشمو وھائين",
        remoteWords = remoteUr,
        englishText = "And they say, We will not believe you until you break open for us from the ground a spring.",
        remoteEnglishWords = remoteEn,
      )

    assertEquals(10, onlineWords.size)
    val expectedSd =
      listOf(
        "۽ انهن چيو",
        "هرگز نه",
        "اسين ايمان آڻيون",
        "توتي",
        "جيستائين",
        "تون جاري ڪرين",
        "اسان لاءِ",
        "مان",
        "زمين",
        "چشمو",
      )
    val expectedUr =
      listOf(
        "اور انہوں نے کہا",
        "ہرگز نہیں",
        "ہم ایمان لائیں",
        "تم پر",
        "یہاں تک کہ",
        "تم جاری کرو",
        "ہمارے لئے",
        "سے",
        "زمین",
        "چشمہ",
      )
    val expectedEn =
      listOf(
        "And they said",
        "Never",
        "we will believe",
        "In you",
        "until",
        "You cause to gush forth",
        "for us",
        "from",
        "the earth",
        "A spring",
      )

    onlineWords.forEachIndexed { idx, w ->
      assertEquals(idx + 1, w.position)
      assertEquals("SD mismatch at pos ${idx + 1} (${w.arabicWord})", expectedSd[idx], w.sindhiTranslation)
      assertEquals("UR mismatch at pos ${idx + 1} (${w.arabicWord})", expectedUr[idx], w.urduTranslation)
      assertEquals("EN mismatch at pos ${idx + 1} (${w.arabicWord})", expectedEn[idx], w.englishTranslation)
      assertCleanSindhi("17:90#${idx + 1}", w.sindhiTranslation)
    }

    // Offline / fallback without remote DTOs must STILL map word-by-word accurately (NO proportional slicing!)
    val offlineWords =
      WordAlignmentHelper.buildAyahWords(
        arabicText = arabicAyah,
        urduText = "اور کہنے لگے کہ ہم تم پر ایمان نہیں لائیں گے جب تک کہ ہمارے لئے زمین سے چشمہ جاری کردو",
        sindhiText = "۽ چوندا آھن ته اسين توکي ھرگز نه مڃينداسون جيستائين زمين مان اسان لاءِ ڪو چشمو وھائين",
        remoteWords = emptyList(),
        englishText = "And they say, We will not believe you until you break open for us from the ground a spring.",
        remoteEnglishWords = emptyList(),
      )
    assertEquals(10, offlineWords.size)
    offlineWords.forEachIndexed { idx, w ->
      assertEquals("Offline SD mismatch at ${w.arabicWord}", expectedSd[idx], w.sindhiTranslation)
      assertNotNull(w.urduTranslation)
      assertNotNull(w.englishTranslation)
      assertCleanSindhi("17:90-offline#${idx + 1}", w.sindhiTranslation)
    }
  }

  @Test
  fun `diacritics distinguish jannah vs jinn man vs min and ana vs inna`() {
    val testWords =
      WordAlignmentHelper.buildAyahWords(
        arabicText = "ٱلْجَنَّةِ ٱلْجِنَّةِ مَنْ مِنْ أَنَا إِنَّا مَالِكِ مَلِكِ",
        urduText = null,
        sindhiText = null,
        remoteWords = emptyList(),
        englishText = null,
      )
    assertEquals(8, testWords.size)
    assertEquals("بهشت", testWords[0].sindhiTranslation)
    assertEquals("جنن مان", testWords[1].sindhiTranslation)
    assertEquals("جيڪو / ڪير", testWords[2].sindhiTranslation)
    assertEquals("مان / کان", testWords[3].sindhiTranslation)
    assertEquals("مان", testWords[4].sindhiTranslation)
    assertEquals("بيشڪ اسين", testWords[5].sindhiTranslation)
    assertEquals("مالڪ", testWords[6].sindhiTranslation)
    assertEquals("بادشاهه", testWords[7].sindhiTranslation)
  }

  @Test
  fun `ayat ul kursi 2_255 preserves complete al_hayy and cleans all tokens`() {
    val words =
      WordAlignmentHelper.buildAyahWords(
        arabicText = "ٱللَّهُ لَآ إِلَٰهَ إِلَّا هُوَ ٱلْحَىُّ ٱلْقَيُّومُ ۚ لَا تَأْخُذُهُۥ سِنَةٌۭ وَلَا نَوْمٌۭ",
        urduText = null,
        sindhiText = null,
        remoteWords =
          listOf(
            dto(1, "ٱللَّهُ", "اللَّهُ", "اللہ تعالیٰ وہ ہے"),
            dto(2, "لَآ", "لَا", "نہیں"),
            dto(3, "إِلَٰهَ", "إِلَٰهَ", "کوئی الہ"),
            dto(4, "إِلَّا", "إِلَّا", "مگر"),
            dto(5, "هُوَ", "هُوَ", "وہی"),
            dto(6, "ٱلْحَىُّ", "الْحَيُّ", "جو ہمیشہ سے۔ زندہ ہے"),
            dto(7, "ٱلْقَيُّومُ ۚ", "الْقَيُّومُ ۚ", "جو ہمیشہ سے قائم ہے"),
            dto(8, "لَا", "لَا", "نہیں"),
            dto(9, "تَأْخُذُهُۥ", "تَأْخُذُهُ", "پکڑتی اس کو"),
            dto(10, "سِنَةٌۭ", "سِنَةٌ", "اونگھ"),
            dto(11, "وَلَا", "وَلَا", "اورنہ"),
            dto(12, "نَوْمٌۭ", "نَوْمٌ", "نیند"),
          ),
        remoteEnglishWords =
          listOf(
            dto(1, "ٱللَّهُ", "اللَّهُ", "Allah"),
            dto(2, "لَآ", "لَا", "(there is) no"),
            dto(3, "إِلَٰهَ", "إِلَٰهَ", "God"),
            dto(4, "إِلَّا", "إِلَّا", "except"),
            dto(5, "هُوَ", "هُوَ", "Him"),
            dto(6, "ٱلْحَىُّ", "الْحَيُّ", "the Ever-Living"),
            dto(7, "ٱلْقَيُّومُ ۚ", "الْقَيُّومُ ۚ", "the Sustainer of all that exists"),
            dto(8, "لَا", "لَا", "Not"),
            dto(9, "تَأْخُذُهُۥ", "تَأْخُذُهُ", "overtakes Him"),
            dto(10, "سِنَةٌۭ", "سِنَةٌ", "slumber"),
            dto(11, "وَلَا", "وَلَا", "[and] not"),
            dto(12, "نَوْمٌۭ", "نَوْمٌ", "sleep"),
          ),
      )

    assertEquals(12, words.size)
    // Must not truncate "جو ہمیشہ سے۔ زندہ ہے" to "جو ہمیشہ سے"
    assertEquals("جو ہمیشہ سے زندہ ہے", words[5].urduTranslation)
    assertEquals("هميشه جيئرو", words[5].sindhiTranslation)
    assertEquals("سڀني جو سنڀاليندڙ", words[6].sindhiTranslation)
    assertEquals("ان کي پڪڙي ٿي", words[8].sindhiTranslation)
    words.forEach { w ->
      assertCleanSindhi("2:255#${w.position}", w.sindhiTranslation)
      assertNotNull(w.urduTranslation)
      assertNotNull(w.englishTranslation)
    }
  }

  @Test
  fun `multiple surahs offline lookup aligns every word cleanly without proportional slicing`() {
    val samples =
      listOf(
        "1:1" to "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
        "1:2" to "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَالَمِينَ",
        "1:5" to "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ",
        "2:2" to "ذَٰلِكَ ٱلْكِتَابُ لَا رَيْبَ ۛ فِيهِ ۛ هُدًۭى لِّلْمُتَّقِينَ",
        "18:10" to "إِذْ أَوَى ٱلْفِتْيَةُ إِلَى ٱلْكَهْفِ فَقَالُوا۟ رَبَّنَآ ءَاتِنَا مِن لَّدُنكَ رَحْمَةًۭ وَهَيِّئْ لَنَا مِنْ أَمْرِنَا رَشَدًۭا",
        "36:1" to "يسٓ",
        "55:13" to "فَبِأَىِّ ءَالَآءِ رَبِّكُمَا تُكَذِّبَانِ",
        "67:1" to "تَبَارَكَ ٱلَّذِى بِيَدِهِ ٱلْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَىْءٍۢ قَدِيرٌ",
        "112:1" to "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ قُلْ هُوَ ٱللَّهُ أَحَدٌ",
        "114:6" to "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ",
      )

    for ((ref, arabic) in samples) {
      val words =
        WordAlignmentHelper.buildAyahWords(
          arabicText = arabic,
          urduText = "placeholder wrong order text",
          sindhiText = "غلط ترتيب سنڌي جملو",
          remoteWords = emptyList(),
          englishText = "placeholder",
        )
      assertTrue("Words should be non-empty for $ref", words.isNotEmpty())
      words.forEach { w ->
        assertNotNull("Missing UR for $ref ${w.arabicWord}", w.urduTranslation)
        assertNotNull("Missing EN for $ref ${w.arabicWord}", w.englishTranslation)
        assertCleanSindhi("$ref:${w.arabicWord}", w.sindhiTranslation)
      }
      if (ref == "1:2") {
        assertEquals("الله لاءِ", words[1].sindhiTranslation)
      }
    }
  }

  @Test
  fun `missing ur slots repair deterministically and english aligns by position`() {
    // Out-of-order English DTO list + blank Urdu slot on مِن (position 2)
    val remoteUr =
      listOf(
        dto(1, "قَالَ", "قَالَ", "اس نے کہا"),
        dto(2, "مِن", "مِن", ""),
        dto(3, "قَبْلُ", "قَبْلُ", "پہلے"),
      )
    val remoteEnShuffled =
      listOf(
        dto(3, "قَبْلُ", "قَبْلُ", "before"),
        dto(1, "قَالَ", "قَالَ", "He said"),
        dto(2, "مِن", "مِن", "from"),
      )
    val words =
      WordAlignmentHelper.buildAyahWords(
        arabicText = "قَالَ مِن قَبْلُ",
        urduText = "کچھ اور ترجمہ",
        sindhiText = "کجهه ٻيو جملو",
        remoteWords = remoteUr,
        remoteEnglishWords = remoteEnShuffled,
      )

    assertEquals(3, words.size)
    assertEquals("He said", words[0].englishTranslation)
    assertEquals("from", words[1].englishTranslation)
    assertEquals("before", words[2].englishTranslation)
    assertEquals("سے", words[1].urduTranslation)
    assertCleanSindhi("repaired_min", words[1].sindhiTranslation)
  }

  @Test
  fun `legacy v4 cache is invalidated and decoded meanings recompute cleanly`() {
    val legacyJson =
      """{"v":4,"ai":true,"words":[{"p":1,"ar":"ٱلْجَنَّةِ","ur":"جنت","sd":"جن","en":"Paradise"}]}"""
    assertFalse(WordAlignmentHelper.isCurrentWordsJson(legacyJson))
    assertFalse(WordAlignmentHelper.isRemoteWbwWordsJson(legacyJson))

    val decoded = WordAlignmentHelper.decodeWordsJson(legacyJson)
    assertEquals(1, decoded.size)
    assertEquals("بهشت", decoded[0].sindhiTranslation)
  }
}
