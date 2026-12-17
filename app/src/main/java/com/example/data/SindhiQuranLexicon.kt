package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import org.json.JSONObject

/**
 * Resolves verified Sindhi word-by-word Quranic meanings using:
 * 1. Contextual grammatical disambiguation (arabicWord + englishHint + urduPhrase),
 * 2. Exact vocalized Arabic-to-Sindhi Quranic forms (preserving harakat/shaddah/hamza),
 * 3. Longest-first Urdu WBW -> Sindhi grammatical phrase & token lexicon loaded from R.raw.urdu_sindhi_wbw.
 *
 * Deliberately never delegates WBW meanings to general-purpose noun dictionaries or AI guessing.
 */
internal object SindhiQuranLexicon {

  private const val TAG = "SindhiQuranLexicon"

  private val punctuationRegex = Regex("[،؛۔؟!\"'()\\[\\]{}«»﴿﴾*.:/\\\\-]")
  private val hangingUrduEndings =
    listOf(" سے", " کے", " کی", " کا", " میں", " پر", " کو", " اور", " نہ", " جو")
  private val questionEnglishRegex =
    Regex("^(?:what|is|are|was|were|did|do|does|why|have|has|will|would|could|can|how)\\b", RegexOption.IGNORE_CASE)
  private val youEnglishRegex = Regex("\\byou(?:r|rs|rself)?\\b|\\bthou\\b", RegexOption.IGNORE_CASE)
  private val thenEnglishRegex = Regex("^(?:\\[?(?:then|so|and)\\b)", RegexOption.IGNORE_CASE)

  // Compact always-available core vocalized fallbacks (if init() hasn't run in a pure JVM call)
  private val coreVocalizedArabic: Map<String, String> =
    mapOf(
      "بِسْمِ" to "نالي سان",
      "اللَّهِ" to "الله",
      "اللَّهُ" to "الله",
      "لِلَّهِ" to "الله لاءِ",
      "الرَّحْمَنِ" to "نهايت مهربان",
      "الرَّحِيمِ" to "وڏو رحم وارو",
      "الْحَمْدُ" to "سڀ ساراهه",
      "رَبِّ" to "پالڻهار",
      "الْعَالَمِينَ" to "سڀني جهانن جو",
      "مَالِكِ" to "مالڪ",
      "مَلِكِ" to "بادشاهه",
      "يَوْمِ" to "ڏينهن",
      "الدِّينِ" to "بدلي / دين",
      "إِيَّاكَ" to "صرف تنهنجي",
      "نَعْبُدُ" to "اسين عبادت ڪريون ٿا",
      "نَسْتَعِينُ" to "اسين مدد گهرون ٿا",
      "اهْدِنَا" to "اسان کي هلاءِ",
      "الصِّرَاطَ" to "رستو",
      "الْمُسْتَقِيمَ" to "سڌو",
      "الَّذِينَ" to "اهي جن",
      "أَنْعَمْتَ" to "تو انعام ڪيو",
      "عَلَيْهِمْ" to "انهن تي",
      "غَيْرِ" to "کان سواءِ",
      "الْمَغْضُوبِ" to "جن تي غضب ٿيو",
      "وَلَا" to "۽ نه",
      "الضَّالِّينَ" to "گمراهه ٿيل",
      "وَقَالُوا" to "۽ انهن چيو",
      "وَقَالُوا۟" to "۽ انهن چيو",
      "قَالُوا" to "انهن چيو",
      "قَالُوا۟" to "انهن چيو",
      "وَقَالَ" to "۽ هن چيو",
      "قَالَ" to "هن چيو",
      "لَنْ" to "هرگز نه",
      "لَن" to "هرگز نه",
      "نُؤْمِنَ" to "اسين ايمان آڻيون",
      "نُّؤْمِنَ" to "اسين ايمان آڻيون",
      "حَتَّىٰ" to "جيستائين",
      "حَتَّى" to "جيستائين",
      "حَتّي" to "جيستائين",
      "تَفْجُرَ" to "تون جاري ڪرين",
      "تُفَجِّرَ" to "تون جاري ڪرين",
      "لَنَا" to "اسان لاءِ",
      "مِنَ" to "مان",
      "الْأَرْضِ" to "زمين",
      "ٱلْأَرْضِ" to "زمين",
      "يَنبُوعًا" to "چشمو",
      "يَنۢبُوعًا" to "چشمو",
      "يَنْبُوعًا" to "چشمو",
      "الْجَنَّةِ" to "بهشت",
      "الْجِنَّةِ" to "جنن مان",
      "مَنْ" to "جيڪو / ڪير",
      "مِنْ" to "مان / کان",
      "أَنَا" to "مان",
      "إِنَّا" to "بيشڪ اسين",
      "الْحَيُّ" to "هميشه جيئرو",
      "الْقَيُّومُ" to "سڀني جو سنڀاليندڙ",
      "الْعَلِيُّ" to "سڀ کان مٿاهون",
      "قُلْ" to "چؤ",
      "هُوَ" to "هو",
      "أَحَدٌ" to "هڪڙو",
    )

  private val coreUrduTokens: Map<String, String> =
    mapOf(
      "اور" to "۽",
      "پھر" to "پوءِ",
      "پس" to "پوءِ",
      "اگر" to "جيڪڏهن",
      "جب" to "جڏهن",
      "کہ" to "ته",
      "جو" to "جيڪو",
      "جس" to "جنهن",
      "جن" to "جن",
      "وہ" to "هو / اهي",
      "یہ" to "هي",
      "اس" to "ان",
      "ان" to "انهن",
      "ہم" to "اسين",
      "تم" to "توهان",
      "میں" to "۾",
      "کا" to "جو",
      "کے" to "جي",
      "کی" to "جي",
      "کو" to "کي",
      "نے" to "",
      "سے" to "کان",
      "پر" to "تي",
      "تک" to "تائين",
      "لیے" to "لاءِ",
      "لئے" to "لاءِ",
      "ساتھ" to "سان",
      "نہیں" to "نه",
      "نہ" to "نه",
      "ہے" to "آهي",
      "ہیں" to "آهن",
      "تھا" to "هو",
      "تھے" to "هئا",
      "اللہ" to "الله",
      "زمین" to "زمين",
      "چشمہ" to "چشمو",
      "جاری" to "جاري",
      "ایمان" to "ايمان",
      "ہرگز" to "هرگز",
      "کہا" to "چيو",
      "ایک" to "هڪ",
    )

  private val coreVocalizedCanon: Map<String, String> by lazy {
    coreVocalizedArabic.entries.associate { (k, v) ->
      QuranWbwLexicon.canonVocalizedArabic(k) to v
    }
  }

  @Volatile private var phrases: List<Pair<String, String>> = emptyList()
  @Volatile private var tokens: Map<String, String> = coreUrduTokens
  @Volatile private var vocalizedArabic: Map<String, String>? = null
  @Volatile private var loaded = false
  private val loadLock = Any()

  fun init(context: Context) {
    ensureLoaded(context)
  }

  private fun ensureLoaded(context: Context? = null) {
    if (loaded) return
    synchronized(loadLock) {
      if (loaded) return
      val rawText =
        runCatching {
          context?.resources?.openRawResource(R.raw.urdu_sindhi_wbw)?.bufferedReader()?.use {
            it.readText()
          }
        }.onFailure { err ->
          Log.e(TAG, "Failed to open R.raw.urdu_sindhi_wbw", err)
        }.getOrNull() ?: return

      runCatching {
        val root = JSONObject(rawText)

        val phraseList = ArrayList<Pair<String, String>>(300)
        val pArr = root.optJSONArray("phrases")
        if (pArr != null) {
          for (i in 0 until pArr.length()) {
            val pair = pArr.optJSONArray(i) ?: continue
            val ur = pair.optString(0).trim()
            val sd = pair.optString(1).trim()
            if (ur.isNotEmpty() && sd.isNotEmpty()) {
              phraseList.add(ur to sd)
            }
          }
        }
        phraseList.sortByDescending { it.first.length }

        val tokMap = HashMap<String, String>(1600)
        tokMap.putAll(coreUrduTokens)
        val tObj = root.optJSONObject("tokens")
        if (tObj != null) {
          val keys = tObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            tokMap[k] = tObj.optString(k)
          }
        }

        val vocMap = HashMap<String, String>(256)
        vocMap.putAll(coreVocalizedCanon)
        val vObj = root.optJSONObject("vocalized")
        if (vObj != null) {
          val keys = vObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            val v = vObj.optString(k).trim()
            val ck = QuranWbwLexicon.canonVocalizedArabic(k)
            if (ck.isNotEmpty() && v.isNotEmpty()) vocMap[ck] = v
          }
        }

        phrases = phraseList
        tokens = tokMap
        vocalizedArabic = vocMap
        loaded = true
      }.onFailure { err ->
        Log.e(TAG, "Failed to parse urdu_sindhi_wbw.json", err)
      }
    }
  }

  fun cleanUrduClause(urduPhrase: String): String {
    val rawTrimmed = urduPhrase.trim()
    if (rawTrimmed.isEmpty()) return ""
    val trimmed =
      if (rawTrimmed.contains(" / ")) rawTrimmed.substringBefore(" / ").trim() else rawTrimmed
    if (!trimmed.contains("۔")) return trimmed
    val parts = trimmed.split("۔").map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.isEmpty()) return ""
    if (parts.size == 1) return parts[0]
    val first = parts[0]
    if (parts.all { it.length <= 5 }) {
      return parts.joinToString(" ")
    }
    if (hangingUrduEndings.any { first.endsWith(it) } || first == "جو ہمیشہ سے") {
      return "$first ${parts[1]}".trim()
    }
    return first
  }

  fun lookupArabicWord(
    arabicWord: String,
    englishHint: String? = null,
    context: Context? = null,
  ): String? {
    ensureLoaded(context)
    val bare = QuranWbwLexicon.bareArabicKey(arabicWord)
    val enLower = englishHint?.trim()?.lowercase().orEmpty()

    // Contextual prepositions/pronouns verified by English gloss
    if (bare == "لك") {
      return when {
        enLower.contains("in you") || enLower.contains("believe") -> "توتي"
        enLower.contains("upon you") -> "تو تي"
        else -> "تنهنجي لاءِ"
      }
    }
    if (bare == "لكم") {
      return if (enLower.contains("in you") || enLower.contains("believe")) "توهان تي" else "توهان لاءِ"
    }
    if (bare == "لنا") {
      return "اسان لاءِ"
    }
    if (bare == "تفجر" || bare == "تفجرا") {
      return "تون جاري ڪرين"
    }
    if (bare == "ينبوعا" || bare == "ينبوع") {
      return "چشمو"
    }
    if (bare == "الارض") {
      return "زمين"
    }
    if (bare == "حتي") {
      return "جيستائين"
    }
    if (bare == "عليه" && enLower.contains("against")) {
      return "ان جي خلاف"
    }
    if (bare == "عليكم" && enLower.contains("against")) {
      return "توهان جي خلاف"
    }

    val vocMap = vocalizedArabic ?: coreVocalizedCanon
    val canon = QuranWbwLexicon.canonVocalizedArabic(arabicWord)
    if (canon.isNotEmpty()) {
      vocMap[canon]?.let { return it }
      val noLeadShadda = QuranWbwLexicon.stripLeadingIdghamShaddah(canon)
      if (noLeadShadda != canon) {
        vocMap[noLeadShadda]?.let { return it }
      }
    }
    return null
  }

  fun resolveSindhiMeaning(
    arabicWord: String,
    urduPhrase: String?,
    englishHint: String? = null,
    context: Context? = null,
  ): String? {
    ensureLoaded(context)
    lookupArabicWord(arabicWord, englishHint, context)?.let { return it }

    val ur = urduPhrase?.takeIf { it.isNotBlank() }
    if (ur != null) {
      val converted =
        translateUrduPhraseToSindhi(
          urduPhrase = ur,
          englishHint = englishHint,
          arabicWord = arabicWord,
          context = context,
        )
      if (converted.isNotBlank()) return converted
    }
    return null
  }

  fun translateUrduPhraseToSindhi(
    urduPhrase: String,
    englishHint: String? = null,
    arabicWord: String? = null,
    context: Context? = null,
  ): String {
    ensureLoaded(context)
    val primaryClause = cleanUrduClause(urduPhrase)
    val working =
      primaryClause.replace(punctuationRegex, " ").replace(Regex("\\s+"), " ").trim()
    if (working.isEmpty()) return ""

    val enLower = englishHint?.trim()?.lowercase().orEmpty()
    val arBare = arabicWord?.let { QuranWbwLexicon.bareArabicKey(it) }.orEmpty()

    // Exact single-token disambiguation before phrase substitution
    if (!working.contains(" ")) {
      when (working) {
        "کیا" -> return if (questionEnglishRegex.containsMatchIn(enLower)) "ڇا" else "ڪيو"
        "دو" -> return if (enLower.contains("two")) "ٻه" else "ڏيو"
        "تو" -> return if (youEnglishRegex.containsMatchIn(enLower) && !thenEnglishRegex.containsMatchIn(enLower)) "تون" else "ته"
        "میں" -> return if (enLower == "i" || enLower.startsWith("i ") || arBare == "انا" || arBare == "اني") "مان" else "۾"
        "لیے" -> return if (enLower.contains("took") || enLower.contains("take") || enLower.contains("receiv")) "ورتا" else "لاءِ"
      }
      tokens[working]?.let { return it }
    }

    val replacedTokens = mutableListOf<String>()
    var remaining = working
    for ((urduSeg, sindhiSeg) in phrases) {
      val regex = Regex("(?<!\\S)${Regex.escape(urduSeg)}(?!\\S)")
      if (regex.containsMatchIn(remaining)) {
        remaining = regex.replace(remaining, " __SD_${replacedTokens.size}__ ")
        replacedTokens.add(sindhiSeg)
      }
    }

    val rawParts = remaining.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val converted = mutableListOf<String>()
    var i = 0
    while (i < rawParts.size) {
      val part = rawParts[i]
      if (part.startsWith("__SD_") && part.endsWith("__")) {
        val idx = part.removePrefix("__SD_").removeSuffix("__").toIntOrNull()
        if (idx != null && idx in replacedTokens.indices) {
          converted.add(replacedTokens[idx])
        }
        i++
        continue
      }

      val next = rawParts.getOrNull(i + 1)
      // Disambiguate contextual "تو" (you vs then/so) inside multi-word Urdu phrases
      if (part == "تو") {
        val isYouSubject =
          (youEnglishRegex.containsMatchIn(enLower) && !thenEnglishRegex.containsMatchIn(enLower)) ||
            (arBare.startsWith("ت") && !arBare.startsWith("ف"))
        if (isYouSubject && next == "نے") {
          converted.add("تو")
          i += 2
          continue
        }
        converted.add(if (isYouSubject) "تون" else "پوءِ")
        i++
        continue
      }

      if (part == "کیا") {
        val isQuestion =
          i == 0 && (questionEnglishRegex.containsMatchIn(enLower) || arBare.startsWith("ا") || arBare == "هل" || arBare == "ماذا")
        converted.add(if (isQuestion) "ڇا" else "ڪيو")
        i++
        continue
      }

      if (part == "دو" && i == 0 && enLower.contains("two")) {
        converted.add("ٻه")
        i++
        continue
      }

      if (part == "میں") {
        val isPronounI =
          next == "ہوں" || next == "نے" || arBare == "انا" || arBare == "اني" ||
            enLower == "i" || enLower.startsWith("i ")
        converted.add(if (isPronounI) "مان" else "۾")
        i++
        continue
      }

      if (part == "لیے") {
        val isTookVerb =
          next == "گئے" || next == "جاتے" || next == "رہو" || next == "رہیں" ||
            enLower.contains("took") || enLower.contains("take") || enLower.contains("receiv")
        converted.add(if (isTookVerb) "ورتا" else "لاءِ")
        i++
        continue
      }

      if (part == "ہو" && (arBare.startsWith("ت") || youEnglishRegex.containsMatchIn(enLower))) {
        val prevTok = rawParts.getOrNull(i - 1)
        if (prevTok == "تم" || next == "تم") {
          converted.add("آهيو")
          i++
          continue
        }
      }

      // Dynamic Urdu future tense helper ("<participle/subjunctive> گا/گے/گی")
      if (next == "گا" || next == "گے" || next == "گی" || next == "گیں") {
        val futureSindhi = translateUrduFutureVerb(part, next)
        if (futureSindhi != null) {
          converted.add(futureSindhi)
          i += 2
          continue
        }
      }

      val single = convertSingleUrduTokenToSindhi(part)
      if (single.isNotBlank()) converted.add(single)
      i++
    }

    return converted
      .joinToString(" ")
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  private fun translateUrduFutureVerb(stemTok: String, aux: String): String? {
    val plural = aux == "گے" || aux == "گیں"
    val feminine = aux == "گی"
    val suffix = when {
      plural -> "ندا"
      feminine -> "ندي"
      else -> "ندو"
    }
    return when {
      stemTok.endsWith("یں") && stemTok.length >= 4 -> {
        val base = tokens[stemTok] ?: adaptSharedLoanStem(stemTok.removeSuffix("یں"))
        "${base.trimEnd('ن', 'ي')}$suffix"
      }
      stemTok.endsWith("ے") && stemTok.length >= 3 -> {
        val base = tokens[stemTok] ?: adaptSharedLoanStem(stemTok.removeSuffix("ے"))
        "${base.trimEnd('ي')}$suffix"
      }
      else -> {
        val base = tokens[stemTok]
        if (base != null) "$base ${if (plural) "ٿيندا" else if (feminine) "ٿيندي" else "ٿيندو"}" else null
      }
    }
  }

  private fun convertSingleUrduTokenToSindhi(tok: String): String {
    tokens[tok]?.let { return it }
    val cleanTok = tok.trim()
    if (cleanTok.isEmpty()) return ""

    if (cleanTok.endsWith("وں") && cleanTok.length >= 4) {
      val stem = cleanTok.removeSuffix("وں")
      tokens[stem]?.let { mapped ->
        return if (mapped.endsWith("ن")) mapped else "${mapped}ن"
      }
    }
    if (cleanTok.endsWith("یں") && cleanTok.length >= 4) {
      val stem = cleanTok.removeSuffix("یں")
      tokens[stem]?.let { mapped ->
        return if (mapped.endsWith("ون")) mapped else "${mapped}ون"
      }
    }

    // Shared Perso-Arabic loanwords/proper nouns only (never transliterate uniquely Urdu grammar/verb forms)
    val hasUrduOnlyChars = cleanTok.any { it in charArrayOf('ہ', 'ے', 'ں', 'ٹ', 'ڈ', 'ڑ', 'ۓ') }
    val hasUrduVerbEnding =
      cleanTok.endsWith("تی") || cleanTok.endsWith("تے") || cleanTok.endsWith("تا") ||
        cleanTok.endsWith("گے") || cleanTok.endsWith("گی") || cleanTok.endsWith("گا") ||
        cleanTok.endsWith("ئیے") || cleanTok.endsWith("یے")
    if (!hasUrduOnlyChars && !hasUrduVerbEnding) {
      return adaptSharedLoanStem(cleanTok)
    }

    // Known noun endings like -ہ (Arabic ta-marbuta loan nouns rendered in Urdu with ہ) -> Sindhi و/ه
    if (cleanTok.endsWith("ہ") && !hasUrduVerbEnding && cleanTok.length >= 3) {
      val stem = cleanTok.dropLast(1)
      tokens["${stem}ت"]?.let { return it }
      if (!stem.any { it in charArrayOf('ہ', 'ے', 'ں', 'ٹ', 'ڈ', 'ڑ') }) {
        return adaptSharedLoanStem(stem) + "ه"
      }
    }

    return ""
  }

  private fun adaptSharedLoanStem(tok: String): String =
    tok
      .replace('ی', 'ي')
      .replace('ک', 'ڪ')
      .replace('ۃ', 'ة')
}
