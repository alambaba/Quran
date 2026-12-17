package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.QuranRepository
import com.example.data.SurahCatalog
import com.example.model.AudioTranslationMode
import com.example.model.AyahItem
import com.example.model.Reciter
import com.example.model.TranslationLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QariAndTranslationAudioTest {

  private lateinit var context: Context
  private lateinit var repository: QuranRepository

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("quran_reader_prefs", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
    File(context.filesDir, "quran_url_cache").deleteRecursively()
    File(context.filesDir, "cached_ayat_timing_reads_v1.json").delete()
    repository = QuranRepository(context)
  }

  @Test
  fun `non Alafasy reciters never resolve to ar alafasy`() {
    val testReciters =
      listOf(
        Reciter(
          id = "nasser_qatami",
          name = "ناصر القطامي",
          riwayat = "حفص عن عاصم",
          serverUrl = "https://server6.mp3quran.net/qtm/",
          moshafId = 86,
        ),
        Reciter(
          id = "khalid_jaleel",
          name = "خالد الجليل",
          riwayat = "حفص عن عاصم",
          serverUrl = "https://server10.mp3quran.net/jleel/",
          moshafId = 54,
        ),
        Reciter(
          id = "bandar_balilah",
          name = "بندر بليلة",
          riwayat = "حفص عن عاصم",
          serverUrl = "https://server6.mp3quran.net/balilah/",
          moshafId = 19,
        ),
        Reciter(
          id = "ibrahim_akhdar",
          name = "إبراهيم الأخضر",
          riwayat = "حفص عن عاصم",
          serverUrl = "https://server6.mp3quran.net/akdr/",
          moshafId = 4,
        ),
        Reciter(
          id = "ayman_sowaid",
          name = "أيمن سويد",
          riwayat = "حفص عن عاصم",
          serverUrl = "https://server8.mp3quran.net/aymn/",
          moshafId = 120,
        ),
        Reciter(
          id = "parhizgar",
          name = "شهريار پرهيزگار",
          riwayat = "حفص عن عاصم",
          serverUrl = "https://server6.mp3quran.net/prh/",
        ),
      )

    for (reciter in testReciters) {
      assertFalse(
        "Non-Alafasy reciter ${reciter.name} flagged as Alafasy",
        SurahCatalog.isAlafasyReciter(reciter),
      )
      val directUrl = SurahCatalog.directAyahAudioUrl(reciter, surahNumber = 1, ayahNumber = 1, globalNumber = 1)
      if (directUrl != null) {
        assertFalse(
          "Reciter ${reciter.name} resolved to ar.alafasy: $directUrl",
          directUrl.contains("ar.alafasy", ignoreCase = true) ||
            directUrl.contains("Alafasy", ignoreCase = true),
        )
      }
      assertNull(
        "403/unmapped IslamicNetwork edition should be null for ${reciter.name}",
        SurahCatalog.resolveAyahEdition(reciter),
      )
    }

    val alafasy =
      SurahCatalog.famousFallbackReciters.first { it.name.contains("العفاسي") }
    assertTrue(SurahCatalog.isAlafasyReciter(alafasy))
    val alafasyUrl = SurahCatalog.directAyahAudioUrl(alafasy, surahNumber = 1, ayahNumber = 1, globalNumber = 1)
    assertNotNull(alafasyUrl)
    assertTrue(alafasyUrl!!.contains("Alafasy", ignoreCase = true) || alafasyUrl.contains("ar.alafasy"))
  }

  @Test
  fun `surname collisions do not map unrelated reciters to famous Qari folders`() {
    val unrelatedDosari = Reciter(id = "ibrahim_dosari", name = "إبراهيم الدوسري", riwayat = "ورش", serverUrl = "https://server10.mp3quran.net/ibrahim_dosri/")
    val unrelatedSami = Reciter(id = "sami_dosari", name = "سامي الدوسري", riwayat = "حفص", serverUrl = "https://server8.mp3quran.net/sami_dosr/")
    val unrelatedHudhaify = Reciter(id = "ahmed_hudhaify", name = "أحمد بن علي الحذيفي", riwayat = "حفص", serverUrl = "https://server8.mp3quran.net/ahmad_huth/")
    val unrelatedRifai = Reciter(id = "nabil_rifai", name = "نبيل الرفاعي", riwayat = "حفص", serverUrl = "https://server9.mp3quran.net/nabil/")

    assertNull(SurahCatalog.resolveEveryAyahFolder(unrelatedDosari))
    assertNull(SurahCatalog.resolveEveryAyahFolder(unrelatedSami))
    assertNull(SurahCatalog.resolveEveryAyahFolder(unrelatedHudhaify))
    assertNull(SurahCatalog.resolveEveryAyahFolder(unrelatedRifai))

    val genuineYasser = Reciter(id = "92", name = "ياسر الدوسري", riwayat = "حفص عن عاصم", serverUrl = "https://server11.mp3quran.net/yasser/")
    val genuineHudhaify = Reciter(id = "51", name = "علي الحذيفي", riwayat = "حفص عن عاصم", serverUrl = "https://server9.mp3quran.net/hthfi/")
    val genuineHani = Reciter(id = "118", name = "هاني الرفاعي", riwayat = "حفص عن عاصم", serverUrl = "https://server8.mp3quran.net/hani/")

    assertEquals("Yasser_Ad-Dussary_128kbps", SurahCatalog.resolveEveryAyahFolder(genuineYasser))
    assertEquals("Hudhaify_128kbps", SurahCatalog.resolveEveryAyahFolder(genuineHudhaify))
    assertEquals("Hani_Rifai_192kbps", SurahCatalog.resolveEveryAyahFolder(genuineHani))
  }

  @Test
  fun `cached ayat timings produce exact clipped segments using reciters own serverUrl`() = runBlocking {
    val reciter =
      Reciter(
        id = "mp3_999",
        name = "وديع اليمني",
        riwayat = "حفص عن عاصم",
        serverUrl = "https://server6.mp3quran.net/wdee3/",
        moshafId = 201,
      )
    val urlCacheDir = File(context.filesDir, "quran_url_cache").apply { mkdirs() }
    File(urlCacheDir, "timing_201_1_v1.json").writeText(
      """
      [
        {"ayah": 1, "start_time": 0, "end_time": 4100},
        {"ayah": 2, "start_time": 4100, "end_time": 8200},
        {"ayah": 3, "start_time": 8200, "end_time": 11500}
      ]
      """.trimIndent()
    )
    val ayahs =
      listOf(
        AyahItem(1, 1, "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", "شروع الله جي نالي سان", null, "In the name of Allah"),
        AyahItem(2, 2, "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ", "سڀ ساراھون الله لاءِ", null, "Praise be to Allah"),
        AyahItem(3, 3, "الرَّحْمَٰنِ الرَّحِيمِ", "نهايت رحم وارو", null, "The Most Gracious"),
      )

    val segments = repository.fetchReciterAyahAudioSegments(1, reciter, ayahs)
    assertEquals(3, segments.size)
    assertEquals("https://server6.mp3quran.net/wdee3/001.mp3", segments[1]?.url)
    assertEquals(0L, segments[1]?.clipStartMs)
    assertEquals(4100L, segments[1]?.clipEndMs)
    assertEquals(8200L, segments[3]?.clipStartMs)
    assertEquals(11500L, segments[3]?.clipEndMs)
    assertTrue(segments[2]?.isClipped == true)
  }

  @Test
  fun `poisoned alafasy url cache is purged and weighted duration segments use own url`() = runBlocking {
    val reciter =
      Reciter(
        id = "mp3_888",
        name = "أحمد السويلم",
        riwayat = "حفص عن عاصم",
        serverUrl = "https://server14.mp3quran.net/swilm/",
      )
    val urlCacheDir = File(context.filesDir, "quran_url_cache").apply { mkdirs() }
    // Poisoned cache file from previous bug pointing to ar.alafasy
    File(urlCacheDir, "mp3_888_112.json").writeText(
      """{"1":"https://cdn.islamic.network/quran/audio/128/ar.alafasy/6222.mp3"}"""
    )
    // Cached probed duration for surah 112 (e.g. 24 seconds)
    File(urlCacheDir, "mp3_888_112_dur_v1.txt").writeText("24000")
    // Provide empty timing reads cache so API isn't hit in offline unit test
    File(context.filesDir, "cached_ayat_timing_reads_v1.json").writeText("[]")

    val ayahs =
      listOf(
        AyahItem(1, 6222, "قُلْ هُوَ اللَّهُ أَحَدٌ", "چئو ته هو الله هڪ آهي", null, "Say, He is Allah, One"),
        AyahItem(2, 6223, "اللَّهُ الصَّمَدُ", "الله بي نياز آهي", null, "Allah, the Eternal Refuge"),
        AyahItem(3, 6224, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "نه هن ڪنهن کي ڄڻيو", null, "He neither begets nor is born"),
        AyahItem(4, 6225, "وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ", "۽ نه ڪو هن جو مٽ آهي", null, "Nor is there to Him any equivalent"),
      )

    val segments = repository.fetchReciterAyahAudioSegments(112, reciter, ayahs)
    assertEquals(4, segments.size)
    segments.values.forEach { seg ->
      assertEquals("https://server14.mp3quran.net/swilm/112.mp3", seg.url)
      assertFalse(seg.url.contains("alafasy", ignoreCase = true))
      assertTrue(seg.isClipped)
    }
    assertEquals(0L, segments[1]?.clipStartMs)
    assertEquals(24000L, segments[4]?.clipEndMs)
    assertTrue((segments[1]?.clipEndMs ?: 0L) <= (segments[2]?.clipStartMs ?: -1L))
    assertFalse(File(urlCacheDir, "mp3_888_112.json").exists())
  }

  @Test
  fun `default audio translation mode follows preferred language unless explicitly overridden`() {
    repository.setPreferredLanguage(TranslationLanguage.SINDHI)
    assertEquals(AudioTranslationMode.ARABIC_THEN_SINDHI, repository.getAudioMode())

    repository.setPreferredLanguage(TranslationLanguage.URDU)
    assertEquals(AudioTranslationMode.ARABIC_THEN_URDU, repository.getAudioMode())

    repository.setPreferredLanguage(TranslationLanguage.ENGLISH)
    assertEquals(AudioTranslationMode.ARABIC_THEN_ENGLISH, repository.getAudioMode())

    repository.setAudioMode(AudioTranslationMode.ARABIC_ONLY)
    assertEquals(AudioTranslationMode.ARABIC_ONLY, repository.getAudioMode())
  }
}
