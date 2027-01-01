package com.example.data

import com.example.model.Reciter
import com.example.model.SurahInfo

object SurahCatalog {
  // Surahs 2, 4, 5, 6, 7 and 9 are split into two files at the source, so they are left out.
  private val obaidFiles: Map<Int, String> =
    mapOf(
      1 to "001%20Surah%20Fatiha.mp4",
      3 to "003%20Surah%20Al-Imran.mp4",
      8 to "008%20AL-ANFAL.mp4",
      10 to "010%20AL-YOUNAS.mp4",
      11 to "011%20SURA%20HUD.mp4",
      12 to "012%20SURA%20YUSUF.mp4",
      13 to "013%20AL-RAAD.mp4",
      14 to "014%20IBRAHIM.mp4",
      15 to "015%20AL-HIJR.mp4",
      16 to "016%20AN-NAHL.mp4",
      17 to "017%20BANI-ISRAEEL.mp4",
      18 to "018%20AL-KAHF.mp4",
      19 to "019%20AL-MARYAM.mp4",
      20 to "020%20AL-TAHA.mp4",
      21 to "021%20AL-AMBIA.mp4",
      22 to "022%20AL-HAJ.mp4",
      23 to "023%20AL-MOMINOON.mp4",
      24 to "024%20AL-NOOR.mp4",
      25 to "025%20AL-FORQAN.mp4",
      26 to "026%20AL-SHUARA.mp4",
      27 to "027%20AL-NAMAL.mp4",
      28 to "028%20AL-QASAS.mp4",
      29 to "029%20AL-ANKBOOT.mp4",
      30 to "030%20AL-ROOM.mp4",
      31 to "031%20AL-LUQMAN.mp4",
      32 to "032%20AS-SAJDA.mp4",
      33 to "033%20AL-AHZAB.mp4",
      34 to "034%20AL-SABA.mp4",
      35 to "035%20AL-FATIR.mp4",
      36 to "036%20AL-YASIN.mp4",
      37 to "037%20AS-SAFAT.mp4",
      38 to "038%20AS-SUAD.mp4",
      39 to "039%20AZ-ZUMAR.mp4",
      40 to "040%20AL-GHAFIR.mp4",
      41 to "041%20HAMIM%20SAJDAH.mp4",
      42 to "042%20ASH-SHURA.mp4",
      43 to "043%20AZ-ZUKHRUF.mp4",
      44 to "044%20AD-DUKHAN.mp4",
      45 to "045%20AL-JASIA.mp4",
      46 to "046%20AL-AHQAF.mp4",
      47 to "047%20%20MUHAMMAD.mp4",
      48 to "048%20%20AL-FATH.mp4",
      49 to "049%20AL-HUJRAT.mp4",
      50 to "050%20%20QAAF.mp4",
      51 to "051%20AZ-ZARIYAT.mp4",
      52 to "052%20AT-TOOR.mp4",
      53 to "053%20AN-NAJAM.mp4",
      54 to "054Al-qamar.mp4",
      55 to "055Al-rahman.mp4",
      56 to "056Al-waqia.mp4",
      57 to "057Al-hadeed.mp4",
      58 to "058Al-mujadila.mp4",
      59 to "059Al-hashr.mp4",
      60 to "060Al-mumtahina.mp4",
      61 to "061As-saf.mp4",
      62 to "062Al-juma.mp4",
      63 to "063Al-munafiqun.mp4",
      64 to "064At-tagabun.mp4",
      65 to "065At-talaq.mp4",
      66 to "066At-tahrim.mp4",
      67 to "067Al-mulk.mp4",
      68 to "068Al-qalam.mp4",
      69 to "069Al-haqa.mp4",
      70 to "070Al-maarij.mp4",
      71 to "071Nooh.mp4",
      72 to "072Al-jin.mp4",
      73 to "073Al-muzzammil.mp4",
      74 to "074Al-muddasar.mp4",
      75 to "075Al-qiyama.mp4",
      76 to "076Al-dahar.mp4",
      77 to "077Al-mursalat.mp4",
      78 to "078An-naba.mp4",
      79 to "079An-naziat.mp4",
      80 to "080Al-abasa.mp4",
      81 to "081At-takwir.mp4",
      82 to "082Al-infitar.mp4",
      83 to "083Al-mutaffifin.mp4",
      84 to "084Inshiqaq.mp4",
      85 to "085Al-buruj.mp4",
      86 to "086At-tariq.mp4",
      87 to "087Al-aala.mp4",
      88 to "088Al-ghashia.mp4",
      89 to "089Al-fajr.mp4",
      90 to "090Al-balad.mp4",
      91 to "091Ash-shams.mp4",
      92 to "092Al-lail.mp4",
      93 to "093Al-duha.mp4",
      94 to "094%20ASH-SHARH.mp4",
      95 to "095%20AT-TIN.mp4",
      96 to "096%20AL-ALAQ.mp4",
      97 to "097%20AL-QADR.mp4",
      98 to "098%20AL-BAIYINA.mp4",
      99 to "099%20AZ-ZILZILALAL.mp4",
      100 to "100-AL%20AADIYAT.mp4",
      101 to "101%20AL-QARIA.mp4",
      102 to "102%20AT-TAKATHUR.mp4",
      103 to "103%20AL-ASR.mp4",
      104 to "104%20AL-HUMAZA.mp4",
      105 to "105%20AL-FIL.mp4",
      106 to "106%20AL-QURAISH.mp4",
      107 to "107%20AL-MAUN.mp4",
      108 to "108%20AL-KAUTHAR.mp4",
      109 to "109%20AL-KAFIRUN.mp4",
      110 to "110%20AN-NASR.mp4",
      111 to "111%20AL-LAHAB.mp4",
      112 to "112%20AL-IKHLAS.mp4",
      113 to "113%20AL-FALAQ.mp4",
      114 to "114%20AN-NAS.mp4",
    )

  val famousFallbackReciters: List<Reciter> = listOf(
    Reciter(
      id = "afs",
      name = "مشاري راشد العفاسي",
      riwayat = "حفص عن عاصم — مرتل",
      serverUrl = "https://server8.mp3quran.net/afs/",
      ayahEditionId = "ar.alafasy",
      countrySindhi = "ڪويت",
      moshafId = 123,
    ),
    Reciter(
      id = "basit",
      name = "عبدالباسط عبدالصمد",
      riwayat = "حفص عن عاصم — مرتل",
      serverUrl = "https://server7.mp3quran.net/basit/",
      ayahEditionId = "ar.abdulbasitmurattal",
      countrySindhi = "مصر",
      moshafId = 53,
    ),
    Reciter(
      id = "sds",
      name = "عبدالرحمان السديس",
      riwayat = "حفص عن عاصم — مرتل",
      serverUrl = "https://server11.mp3quran.net/sds/",
      ayahEditionId = "ar.abdurrahmaansudais",
      countrySindhi = "سعودي عرب",
      moshafId = 54,
    ),
    Reciter(
      id = "husr",
      name = "محمود خليل الحصري",
      riwayat = "حفص عن عاصم — مرتل",
      serverUrl = "https://server13.mp3quran.net/husr/",
      ayahEditionId = "ar.husary",
      countrySindhi = "مصر",
      moshafId = 118,
    ),
    Reciter(
      id = "minsh",
      name = "محمد صديق المنشاوي",
      riwayat = "حفص عن عاصم — مرتل",
      serverUrl = "https://server10.mp3quran.net/minsh/",
      ayahEditionId = "ar.minshawi",
      countrySindhi = "مصر",
      moshafId = 112,
    ),
    Reciter(
      id = "maher",
      name = "ماهر المعيقلي",
      riwayat = "حفص عن عاصم — مرتل",
      serverUrl = "https://server12.mp3quran.net/maher/",
      ayahEditionId = "ar.mahermuaiqly",
      countrySindhi = "سعودي عرب",
      moshafId = 102,
    ),
    Reciter(
      id = "yasser",
      name = "ياسر الدوسري",
      riwayat = "حفص عن عاصم — مرتل",
      serverUrl = "https://server11.mp3quran.net/yasser/",
      ayahEditionId = null,
      countrySindhi = "سعودي عرب",
      moshafId = 92,
    ),
    Reciter(
      id = "shur",
      name = "سعود الشريم",
      riwayat = "حفص عن عاصم — مرتل",
      serverUrl = "https://server7.mp3quran.net/shur/",
      ayahEditionId = "ar.saoodshuraym",
      countrySindhi = "سعودي عرب",
      moshafId = 31,
    ),
    Reciter(
      id = "obaid",
      name = "قاري عبيد الرحمان (اردو ترجمي سان)",
      riwayat = "حفص عن عاصم — اردو ترجمو",
      serverUrl = "https://archive.org/download/QARIOBAID/",
      availableSurahs = obaidFiles.keys,
      isUrduAudioEdition = true,
      countrySindhi = "پاڪستان",
      surahFileNames = obaidFiles,
    ),
  )

  val allSurahs: List<SurahInfo> = listOf(
    SurahInfo(1, "سورة الفاتحة", "Al-Fatihah", 7, "مڪي"),
    SurahInfo(2, "سورة البقرة", "Al-Baqarah", 286, "مدني"),
    SurahInfo(3, "سورة آل عمران", "Ali 'Imran", 200, "مدني"),
    SurahInfo(4, "سورة النساء", "An-Nisa", 176, "مدني"),
    SurahInfo(5, "سورة المائدة", "Al-Ma'idah", 120, "مدني"),
    SurahInfo(6, "سورة الأنعام", "Al-An'am", 165, "مڪي"),
    SurahInfo(7, "سورة الأعراف", "Al-A'raf", 206, "مڪي"),
    SurahInfo(8, "سورة الأنفال", "Al-Anfal", 75, "مدني"),
    SurahInfo(9, "سورة التوبة", "At-Tawbah", 129, "مدني"),
    SurahInfo(10, "سورة يونس", "Yunus", 109, "مڪي"),
    SurahInfo(11, "سورة هود", "Hud", 123, "مڪي"),
    SurahInfo(12, "سورة يوسف", "Yusuf", 111, "مڪي"),
    SurahInfo(13, "سورة الرعد", "Ar-Ra'd", 43, "مدني"),
    SurahInfo(14, "سورة إبراهيم", "Ibrahim", 52, "مڪي"),
    SurahInfo(15, "سورة الحجر", "Al-Hijr", 99, "مڪي"),
    SurahInfo(16, "سورة النحل", "An-Nahl", 128, "مڪي"),
    SurahInfo(17, "سورة الإسراء", "Al-Isra", 111, "مڪي"),
    SurahInfo(18, "سورة الكهف", "Al-Kahf", 110, "مڪي"),
    SurahInfo(19, "سورة مريم", "Maryam", 98, "مڪي"),
    SurahInfo(20, "سورة طه", "Taha", 135, "مڪي"),
    SurahInfo(21, "سورة الأنبياء", "Al-Anbya", 112, "مڪي"),
    SurahInfo(22, "سورة الحج", "Al-Hajj", 78, "مدني"),
    SurahInfo(23, "سورة المؤمنون", "Al-Mu'minun", 118, "مڪي"),
    SurahInfo(24, "سورة النور", "An-Nur", 64, "مدني"),
    SurahInfo(25, "سورة الفرقان", "Al-Furqan", 77, "مڪي"),
    SurahInfo(26, "سورة الشعراء", "Ash-Shu'ara", 227, "مڪي"),
    SurahInfo(27, "سورة النمل", "An-Naml", 93, "مڪي"),
    SurahInfo(28, "سورة القصص", "Al-Qasas", 88, "مڪي"),
    SurahInfo(29, "سورة العنكبوت", "Al-'Ankabut", 69, "مڪي"),
    SurahInfo(30, "سورة الروم", "Ar-Rum", 60, "مڪي"),
    SurahInfo(31, "سورة لقمان", "Luqman", 34, "مڪي"),
    SurahInfo(32, "سورة السجدة", "As-Sajdah", 30, "مڪي"),
    SurahInfo(33, "سورة الأحزاب", "Al-Ahzab", 73, "مدني"),
    SurahInfo(34, "سورة سبأ", "Saba", 54, "مڪي"),
    SurahInfo(35, "سورة فاطر", "Fatir", 45, "مڪي"),
    SurahInfo(36, "سورة يس", "Ya-Sin", 83, "مڪي"),
    SurahInfo(37, "سورة الصافات", "As-Saffat", 182, "مڪي"),
    SurahInfo(38, "سورة ص", "Sad", 88, "مڪي"),
    SurahInfo(39, "سورة الزمر", "Az-Zumar", 75, "مڪي"),
    SurahInfo(40, "سورة غافر", "Ghafir", 85, "مڪي"),
    SurahInfo(41, "سورة فصلت", "Fussilat", 54, "مڪي"),
    SurahInfo(42, "سورة الشورى", "Ash-Shuraa", 53, "مڪي"),
    SurahInfo(43, "سورة الزخرف", "Az-Zukhruf", 89, "مڪي"),
    SurahInfo(44, "سورة الدخان", "Ad-Dukhan", 59, "مڪي"),
    SurahInfo(45, "سورة الجاثية", "Al-Jathiyah", 37, "مڪي"),
    SurahInfo(46, "سورة الأحقاف", "Al-Ahqaf", 35, "مڪي"),
    SurahInfo(47, "سورة محمد", "Muhammad", 38, "مدني"),
    SurahInfo(48, "سورة الفتح", "Al-Fath", 29, "مدني"),
    SurahInfo(49, "سورة الحجرات", "Al-Hujurat", 18, "مدني"),
    SurahInfo(50, "سورة ق", "Qaf", 45, "مڪي"),
    SurahInfo(51, "سورة الذاريات", "Adh-Dhariyat", 60, "مڪي"),
    SurahInfo(52, "سورة الطور", "At-Tur", 49, "مڪي"),
    SurahInfo(53, "سورة النجم", "An-Najm", 62, "مڪي"),
    SurahInfo(54, "سورة القمر", "Al-Qamar", 55, "مڪي"),
    SurahInfo(55, "سورة الرحمن", "Ar-Rahman", 78, "مدني"),
    SurahInfo(56, "سورة الواقعة", "Al-Waqi'ah", 96, "مڪي"),
    SurahInfo(57, "سورة الحديد", "Al-Hadid", 29, "مدني"),
    SurahInfo(58, "سورة المجادلة", "Al-Mujadila", 22, "مدني"),
    SurahInfo(59, "سورة الحشر", "Al-Hashr", 24, "مدني"),
    SurahInfo(60, "سورة الممتحنة", "Al-Mumtahanah", 13, "مدني"),
    SurahInfo(61, "سورة الصف", "As-Saf", 14, "مدني"),
    SurahInfo(62, "سورة الجمعة", "Al-Jumu'ah", 11, "مدني"),
    SurahInfo(63, "سورة المنافقون", "Al-Munafiqun", 11, "مدني"),
    SurahInfo(64, "سورة التغابن", "At-Taghabun", 18, "مدني"),
    SurahInfo(65, "سورة الطلاق", "At-Talaq", 12, "مدني"),
    SurahInfo(66, "سورة التحريم", "At-Tahrim", 12, "مدني"),
    SurahInfo(67, "سورة الملك", "Al-Mulk", 30, "مڪي"),
    SurahInfo(68, "سورة القلم", "Al-Qalam", 52, "مڪي"),
    SurahInfo(69, "سورة الحاقة", "Al-Haqqah", 52, "مڪي"),
    SurahInfo(70, "سورة المعارج", "Al-Ma'arij", 44, "مڪي"),
    SurahInfo(71, "سورة نوح", "Nuh", 28, "مڪي"),
    SurahInfo(72, "سورة الجن", "Al-Jinn", 28, "مڪي"),
    SurahInfo(73, "سورة المزمل", "Al-Muzzammil", 20, "مڪي"),
    SurahInfo(74, "سورة المدثر", "Al-Muddaththir", 56, "مڪي"),
    SurahInfo(75, "سورة القيامة", "Al-Qiyamah", 40, "مڪي"),
    SurahInfo(76, "سورة الإنسان", "Al-Insan", 31, "مدني"),
    SurahInfo(77, "سورة المرسلات", "Al-Mursalat", 50, "مڪي"),
    SurahInfo(78, "سورة النبأ", "An-Naba", 40, "مڪي"),
    SurahInfo(79, "سورة النازعات", "An-Nazi'at", 46, "مڪي"),
    SurahInfo(80, "سورة عبس", "'Abasa", 42, "مڪي"),
    SurahInfo(81, "سورة التكوير", "At-Takwir", 29, "مڪي"),
    SurahInfo(82, "سورة الانفطار", "Al-Infitar", 19, "مڪي"),
    SurahInfo(83, "سورة المطففين", "Al-Mutaffifin", 36, "مڪي"),
    SurahInfo(84, "سورة الانشقاق", "Al-Inshiqaq", 25, "مڪي"),
    SurahInfo(85, "سورة البروج", "Al-Buruj", 22, "مڪي"),
    SurahInfo(86, "سورة الطارق", "At-Tariq", 17, "مڪي"),
    SurahInfo(87, "سورة الأعلى", "Al-A'la", 19, "مڪي"),
    SurahInfo(88, "سورة الغاشية", "Al-Ghashiyah", 26, "مڪي"),
    SurahInfo(89, "سورة الفجر", "Al-Fajr", 30, "مڪي"),
    SurahInfo(90, "سورة البلد", "Al-Balad", 20, "مڪي"),
    SurahInfo(91, "سورة الشمس", "Ash-Shams", 15, "مڪي"),
    SurahInfo(92, "سورة الليل", "Al-Layl", 21, "مڪي"),
    SurahInfo(93, "سورة الضحى", "Ad-Duhaa", 11, "مڪي"),
    SurahInfo(94, "سورة الشرح", "Ash-Sharh", 8, "مڪي"),
    SurahInfo(95, "سورة التين", "At-Tin", 8, "مڪي"),
    SurahInfo(96, "سورة العلق", "Al-'Alaq", 19, "مڪي"),
    SurahInfo(97, "سورة القدر", "Al-Qadr", 5, "مڪي"),
    SurahInfo(98, "سورة البينة", "Al-Bayyinah", 8, "مدني"),
    SurahInfo(99, "سورة الزلزلة", "Az-Zalzalah", 8, "مدني"),
    SurahInfo(100, "سورة العاديات", "Al-'Adiyat", 11, "مڪي"),
    SurahInfo(101, "سورة القارعة", "Al-Qari'ah", 11, "مڪي"),
    SurahInfo(102, "سورة التكاثر", "At-Takathur", 8, "مڪي"),
    SurahInfo(103, "سورة العصر", "Al-'Asr", 3, "مڪي"),
    SurahInfo(104, "سورة الهمزة", "Al-Humazah", 9, "مڪي"),
    SurahInfo(105, "سورة الفيل", "Al-Fil", 5, "مڪي"),
    SurahInfo(106, "سورة قريش", "Quraysh", 4, "مڪي"),
    SurahInfo(107, "سورة الماعون", "Al-Ma'un", 7, "مڪي"),
    SurahInfo(108, "سورة الكوثر", "Al-Kawthar", 3, "مڪي"),
    SurahInfo(109, "سورة الكافرون", "Al-Kafirun", 6, "مڪي"),
    SurahInfo(110, "سورة النصر", "An-Nasr", 3, "مدني"),
    SurahInfo(111, "سورة المسد", "Al-Masad", 5, "مڪي"),
    SurahInfo(112, "سورة الإخلاص", "Al-Ikhlas", 4, "مڪي"),
    SurahInfo(113, "سورة الفلق", "Al-Falaq", 5, "مڪي"),
    SurahInfo(114, "سورة الناس", "An-Nas", 6, "مڪي"),
  )

  fun findSurah(number: Int): SurahInfo =
    allSurahs.firstOrNull { it.number == number } ?: allSurahs.first()

  private fun normalizeArabicReciterName(raw: String): String =
    raw.trim()
      .replace("أ", "ا")
      .replace("إ", "ا")
      .replace("آ", "ا")
      .replace("عبد الرحمن", "عبدالرحمن")
      .replace("عبد الرحمان", "عبدالرحمان")
      .replace("عبد الباسط", "عبدالباسط")
      .replace("عبد الله", "عبدالله")
      .replace(Regex("\\s+"), " ")

  private fun matchesFullName(normalized: String, target: String): Boolean =
    normalized == target ||
      normalized.startsWith("$target ") ||
      (normalized.contains(target) && !normalized.contains("بن $target") && !normalized.contains("ابن $target"))

  private val famousNames =
    listOf(
      "علي بن عبدالرحمن الحذيفي", "علي الحذيفي", "ابو بكر الشاطري", "احمد بن علي العجمي", "احمد العجمي",
      "ناصر القطامي", "فارس عباد", "محمد ايوب", "محمد جبريل", "هاني الرفاعي", "سعد الغامدي", "عبدالله بصفر",
    )

  /** Well-known Qaris first, so they show in the quick picker. */
  fun famousFirst(reciters: List<Reciter>): List<Reciter> =
    reciters.sortedBy { reciter ->
      val name = normalizeArabicReciterName(reciter.name)
      val rank = famousNames.indexOfFirst { matchesFullName(name, normalizeArabicReciterName(it)) }
      if (rank < 0) famousNames.size else rank
    }

  fun isAlafasyReciter(reciter: Reciter): Boolean {
    val norm = normalizeArabicReciterName(reciter.name)
    return reciter.id == "afs" ||
      reciter.ayahEditionId == "ar.alafasy" ||
      norm.contains("العفاسي")
  }

  fun resolveAyahEdition(reciter: Reciter): String? {
    reciter.ayahEditionId?.let { return it }
    val name = normalizeArabicReciterName(reciter.name)
    return when {
      name.contains("العفاسي") -> "ar.alafasy"
      name.contains("عبدالباسط") -> "ar.abdulbasitmurattal"
      name.contains("عبدالرحمن السديس") || name.contains("عبدالرحمان السديس") -> "ar.abdurrahmaansudais"
      name.contains("محمود خليل الحصري") -> "ar.husary"
      name.contains("المنشاوي") -> "ar.minshawi"
      name.contains("ماهر المعيقلي") -> "ar.mahermuaiqly"
      matchesFullName(name, "سعود الشريم") -> "ar.saoodshuraym"
      matchesFullName(name, "علي بن عبدالرحمن الحذيفي") || matchesFullName(name, "علي الحذيفي") -> "ar.hudhaify"
      matchesFullName(name, "ابو بكر الشاطري") -> "ar.shaatree"
      matchesFullName(name, "عبدالله بصفر") -> "ar.abdullahbasfar"
      matchesFullName(name, "احمد بن علي العجمي") || matchesFullName(name, "احمد العجمي") -> "ar.ahmedajamy"
      matchesFullName(name, "محمد ايوب") -> "ar.muhammadayyoub"
      matchesFullName(name, "هاني الرفاعي") -> "ar.hanirifai"
      matchesFullName(name, "محمد جبريل") -> "ar.muhammadjibreel"
      else -> null
    }
  }

  fun resolveEveryAyahFolder(reciter: Reciter): String? {
    val name = normalizeArabicReciterName(reciter.name)
    val id = reciter.id
    return when {
      id == "afs" || name.contains("العفاسي") -> "Alafasy_128kbps"
      id == "basit" || name.contains("عبدالباسط") -> "Abdul_Basit_Murattal_192kbps"
      id == "sds" || name.contains("عبدالرحمن السديس") || name.contains("عبدالرحمان السديس") ->
        "Abdurrahmaan_As-Sudais_192kbps"
      id == "husr" || name.contains("محمود خليل الحصري") -> "Husary_128kbps"
      id == "minsh" || name.contains("المنشاوي") -> "Minshawy_Murattal_128kbps"
      id == "maher" || name.contains("ماهر المعيقلي") -> "MaherAlMuaiqly128kbps"
      id == "yasser" || matchesFullName(name, "ياسر الدوسري") -> "Yasser_Ad-Dussary_128kbps"
      id == "shur" || matchesFullName(name, "سعود الشريم") -> "Saood_ash-Shuraym_128kbps"
      matchesFullName(name, "علي بن عبدالرحمن الحذيفي") || matchesFullName(name, "علي الحذيفي") -> "Hudhaify_128kbps"
      matchesFullName(name, "ابو بكر الشاطري") -> "Abu_Bakr_Ash-Shaatree_128kbps"
      matchesFullName(name, "احمد بن علي العجمي") || matchesFullName(name, "احمد العجمي") ->
        "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net"
      matchesFullName(name, "عبدالله بصفر") -> "Abdullah_Basfar_192kbps"
      matchesFullName(name, "فارس عباد") -> "Fares_Abbad_64kbps"
      matchesFullName(name, "ناصر القطامي") -> "Nasser_Alqatami_128kbps"
      matchesFullName(name, "هاني الرفاعي") -> "Hani_Rifai_192kbps"
      matchesFullName(name, "محمد جبريل") -> "Muhammad_Jibreel_128kbps"
      matchesFullName(name, "محمد ايوب") -> "Muhammad_Ayyoub_128kbps"
      else -> null
    }
  }

  fun globalAyahNumber(surahNumber: Int, ayahNumber: Int): Int {
    val priorAyahs =
      allSurahs
        .asSequence()
        .filter { it.number < surahNumber }
        .sumOf { it.ayahCount }
    return (priorAyahs + ayahNumber).coerceIn(1, 6236)
  }

  fun directAyahAudioUrl(
    reciter: Reciter,
    surahNumber: Int,
    ayahNumber: Int,
    globalNumber: Int = globalAyahNumber(surahNumber, ayahNumber),
  ): String? {
    val everyAyahFolder = resolveEveryAyahFolder(reciter)
    if (!everyAyahFolder.isNullOrBlank()) {
      val surahPadded = surahNumber.toString().padStart(3, '0')
      val ayahPadded = ayahNumber.toString().padStart(3, '0')
      return "https://everyayah.com/data/$everyAyahFolder/${surahPadded}${ayahPadded}.mp3"
    }
    val edition = resolveAyahEdition(reciter)
    if (!edition.isNullOrBlank()) {
      return "https://cdn.islamic.network/quran/audio/128/$edition/$globalNumber.mp3"
    }
    return if (isAlafasyReciter(reciter)) {
      "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$globalNumber.mp3"
    } else {
      null
    }
  }
}
