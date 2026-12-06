package com.example.data

import com.example.data.remote.QuranComWordDto
import com.example.model.AyahWordItem
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

object WordAlignmentHelper {

  private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
  private val punctuationRegex = Regex("[،؛۔؟!\"'()\\[\\]{}«»﴿﴾*.:/\\\\-]")

  private val sindhiPostpositions =
    setOf(
      "جي",
      "جو",
      "جا",
      "جون",
      "کي",
      "سان",
      "۾",
      "تي",
      "کان",
      "لاءِ",
      "لاء",
      "وٽ",
      "تائين",
      "وارو",
      "واري",
      "وارا",
      "وارن",
      "آهي",
      "آهن",
      "هئا",
      "هئي",
      "هو",
      "ٿيو",
      "ٿيا",
      "ٿين",
      "ڪيو",
      "ڪيا",
      "ڪري",
      "ڪن",
      "ڪندو",
      "ڪندا",
      "رهيو",
      "رهيا",
    )

  private val urduStopWords =
    setOf("کا", "کے", "کی", "کو", "سے", "میں", "پر", "لیے", "لئے", "ساتھ", "اور", "جو", "وہ", "یہ", "ہے", "ہیں", "تھا", "تھے")

  // High-frequency Quranic Urdu -> Sindhi word/phrase equivalents
  private val urduToSindhiGlossary: Map<String, List<String>> =
    mapOf(
      "شروع" to listOf("شروع"),
      "نام" to listOf("نالي", "نالو", "نالن"),
      "اللہ" to listOf("الله", "اللہ"),
      "الله" to listOf("الله"),
      "بڑا" to listOf("وڏو", "نهايت"),
      "نہایت" to listOf("نهايت", "وڏو", "تمام"),
      "بہت" to listOf("تمام", "گهڻو", "نهايت", "وڏو"),
      "مہربان" to listOf("مهربان", "مھربان"),
      "رحم" to listOf("رحم"),
      "والا" to listOf("وارو", "ڪرڻ وارو"),
      "تعریف" to listOf("ساراهه", "حمد", "ساراھ"),
      "سب" to listOf("سڀ", "سمورا", "سموري"),
      "پالنے" to listOf("پالڻهار", "پاليندڙ", "پروردگار"),
      "رب" to listOf("رب", "پالڻهار"),
      "جہانوں" to listOf("جهانن", "عالمن"),
      "جہان" to listOf("جهان", "عالم"),
      "مالک" to listOf("مالڪ", "صاحب"),
      "بدلے" to listOf("بدلي", "جزا"),
      "دن" to listOf("ڏينهن", "ڏينھن"),
      "تیری" to listOf("تنهنجي", "تو"),
      "تیرے" to listOf("تنهنجي", "تنهنجا", "تو"),
      "تیرا" to listOf("تنهنجو", "تو"),
      "تجھ" to listOf("تو", "تنهنجي"),
      "ہم" to listOf("اسين", "اسان"),
      "ہمیں" to listOf("اسان کي", "اسان"),
      "ہمارا" to listOf("اسان جو"),
      "ہماری" to listOf("اسان جي"),
      "عبادت" to listOf("عبادت", "بندگي"),
      "بندگی" to listOf("بندگي", "عبادت"),
      "مدد" to listOf("مدد", "سهائتا"),
      "دکھا" to listOf("ڏيکار", "هلاءِ"),
      "چلا" to listOf("هلاءِ", "چلاءِ"),
      "سیدھا" to listOf("سڌو", "سڌي"),
      "راستہ" to listOf("رستو", "واٽ", "راهه"),
      "ان" to listOf("انهن", "اُنهن"),
      "لوگ" to listOf("ماڻهو"),
      "لوگوں" to listOf("ماڻهن"),
      "انعام" to listOf("انعام", "فضل"),
      "کیا" to listOf("ڪيو", "ڇا"),
      "نہیں" to listOf("نه", "ناهين"),
      "غضب" to listOf("غضب", "ڪاوڙ"),
      "گمراہ" to listOf("گمراهه", "ڀٽڪيل"),
      "اور" to listOf("۽"),
      "بے شک" to listOf("بيشڪ", "حقيقت ۾"),
      "یقینا" to listOf("يقيناً", "بيشڪ"),
      "جب" to listOf("جڏهن"),
      "پھر" to listOf("پوءِ"),
      "مگر" to listOf("پر", "سواءِ"),
      "لیکن" to listOf("پر"),
      "کہ" to listOf("ته"),
      "تاکہ" to listOf("ته جيئن"),
      "کیونکہ" to listOf("ڇاڪاڻ ته"),
      "اگر" to listOf("جيڪڏهن"),
      "جو" to listOf("جيڪو", "جنهن", "جيڪي"),
      "وہ" to listOf("هو", "اهو", "اهي"),
      "یہ" to listOf("هي", "اها"),
      "تم" to listOf("توهان", "اوهين"),
      "تمہیں" to listOf("توهان کي"),
      "تمہارا" to listOf("توهان جو"),
      "تمہاری" to listOf("توهان جي"),
      "ایمان" to listOf("ايمان"),
      "مومن" to listOf("مؤمن", "مومن"),
      "کافر" to listOf("ڪافر"),
      "کافروں" to listOf("ڪافرن"),
      "کفر" to listOf("ڪفر", "انڪار"),
      "منافق" to listOf("منافق"),
      "کتاب" to listOf("ڪتاب"),
      "رسول" to listOf("رسول", "پيغمبر"),
      "نبی" to listOf("نبي"),
      "آسمان" to listOf("آسمان"),
      "آسمانوں" to listOf("آسمانن"),
      "زمین" to listOf("زمين"),
      "پانی" to listOf("پاڻي"),
      "آگ" to listOf("باهه", "آتش"),
      "دوزخ" to listOf("دوزخ", "جهنم"),
      "جنت" to listOf("بهشت", "جنت"),
      "باغ" to listOf("باغ"),
      "عذاب" to listOf("عذاب", "سزا"),
      "دل" to listOf("دل", "دليون"),
      "دلوں" to listOf("دلين"),
      "کان" to listOf("ڪن"),
      "آنکھوں" to listOf("اکين"),
      "آنکھیں" to listOf("اکيون"),
      "نماز" to listOf("نماز"),
      "زکوٰۃ" to listOf("زڪوات"),
      "زکوۃ" to listOf("زڪوات"),
      "خرچ" to listOf("خرچ"),
      "آخرت" to listOf("آخرت"),
      "دنیا" to listOf("دنيا"),
      "حق" to listOf("حق", "سچ"),
      "باطل" to listOf("باطل", "ڪوڙ"),
      "جھوٹ" to listOf("ڪوڙ"),
      "علم" to listOf("علم", "ڄاڻ"),
      "جاننے" to listOf("ڄاڻندڙ"),
      "دیکھنے" to listOf("ڏسندڙ"),
      "سننے" to listOf("ٻڌندڙ"),
      "پاک" to listOf("پاڪ"),
      "معاف" to listOf("معاف", "بخشش"),
      "بخشنے" to listOf("بخشيندڙ"),
      "پیدا" to listOf("پيدا"),
      "اتارا" to listOf("نازل", "لاٿو"),
      "بھیجا" to listOf("موڪليو"),
      "کہا" to listOf("چيو"),
      "کہو" to listOf("چؤ", "چئو"),
      "دیا" to listOf("ڏنو"),
      "لیا" to listOf("ورتو"),
      "کرتے" to listOf("ڪندڙ", "ڪن ٿا"),
      "کرتا" to listOf("ڪري ٿو", "ڪندڙ"),
      "لاتے" to listOf("آڻيندڙ", "آڻين ٿا"),
      "ڈر" to listOf("ڊڄ", "خوف"),
      "ڈرتے" to listOf("ڊڄندڙ", "ڊڄن ٿا"),
      "پرہیزگار" to listOf("پرھيزگار", "تقوى وارا", "متقي"),
      "متقین" to listOf("متقين", "پرھيزگارن"),
      "ہدایت" to listOf("هدايت", "سڌو رستو"),
      "غیب" to listOf("غيب", "ڳجهه"),
      "موت" to listOf("موت"),
      "زندہ" to listOf("جيئرو"),
      "رزق" to listOf("رزق", "روزي"),
      "گھر" to listOf("گهر"),
      "قوم" to listOf("قوم"),
      "ظلم" to listOf("ظلم"),
      "ظالم" to listOf("ظالم"),
      "صبر" to listOf("صبر"),
      "شکر" to listOf("شڪر"),
      "پہاڑ" to listOf("جبل"),
      "چاند" to listOf("چنڊ"),
      "سورج" to listOf("سج"),
      "رات" to listOf("رات"),
      "سے" to listOf("کان", "سان"),
      "میں" to listOf("۾"),
      "پر" to listOf("تي"),
      "کو" to listOf("کي"),
      "کا" to listOf("جو"),
      "کے" to listOf("جي", "جا"),
      "کی" to listOf("جي"),
      "لیے" to listOf("لاءِ"),
      "ساتھ" to listOf("سان"),
      "تک" to listOf("تائين"),
      "پاس" to listOf("وٽ"),
      "آگے" to listOf("اڳيان"),
      "پیچھے" to listOf("پويان"),
      "اوپر" to listOf("مٿان"),
      "نیچے" to listOf("هيٺان"),
      "بغیر" to listOf("بنا", "سواءِ"),
      "سوا" to listOf("سواءِ"),
      "ایک" to listOf("هڪ"),
      "دو" to listOf("ٻه"),
      "کچھ" to listOf("ڪجهه"),
      "ہر" to listOf("هر"),
    )

  fun buildAyahWords(
    arabicText: String,
    urduText: String?,
    sindhiText: String?,
    remoteWords: List<QuranComWordDto>,
    englishText: String? = null,
    remoteEnglishWords: List<QuranComWordDto> = emptyList(),
  ): List<AyahWordItem> {
    val cleanRemote =
      remoteWords.filter { dto ->
        val wordText = (dto.textUthmani ?: dto.text).orEmpty().trim()
        wordText.isNotEmpty() &&
          (dto.charTypeName == "word" || (dto.charTypeName.isBlank() && !isAyahMarker(wordText)))
      }

    val cleanRemoteEn =
      remoteEnglishWords.filter { dto ->
        val wordText = (dto.textUthmani ?: dto.text).orEmpty().trim()
        wordText.isNotEmpty() &&
          (dto.charTypeName == "word" || (dto.charTypeName.isBlank() && !isAyahMarker(wordText)))
      }

    val baseArabicWords: List<Pair<String, String?>> =
      if (cleanRemote.isNotEmpty()) {
        cleanRemote.map { dto ->
          val ar = (dto.textUthmani ?: dto.text).orEmpty().trim()
          val ur = dto.translation?.text?.trim()?.takeIf { it.isNotBlank() }
          ar to ur
        }
      } else {
        arabicText
          .trim()
          .split(Regex("\\s+"))
          .map { it.trim() }
          .filter { it.isNotEmpty() && !isAyahMarker(it) }
          .map { it to null }
      }

    if (baseArabicWords.isEmpty()) return emptyList()

    val urduFallbackUnits =
      if (baseArabicWords.any { it.second.isNullOrBlank() } && !urduText.isNullOrBlank()) {
        groupSouthAsianPhrases(urduText, urduStopWords)
      } else {
        emptyList()
      }

    val resolvedUrdu =
      baseArabicWords.mapIndexed { idx, (arabicWord, remoteUr) ->
        if (!remoteUr.isNullOrBlank()) {
          remoteUr
        } else {
          pickProportionalUnit(urduFallbackUnits, idx, baseArabicWords.size) ?: arabicWord
        }
      }

    val sindhiAlignments =
      alignSindhiMeanings(
        arabicWords = baseArabicWords.map { it.first },
        urduWords = resolvedUrdu,
        sindhiText = sindhiText,
      )

    val englishFallbackTokens =
      if (!englishText.isNullOrBlank()) {
        englishText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
      } else {
        emptyList()
      }

    return baseArabicWords.mapIndexed { idx, (arabicWord, _) ->
      val remoteEn =
        cleanRemoteEn.getOrNull(idx)?.translation?.text?.trim()?.takeIf { it.isNotBlank() }
      val resolvedEn =
        remoteEn
          ?: pickProportionalUnit(englishFallbackTokens, idx, baseArabicWords.size)
          ?: englishText?.trim()?.takeIf { it.isNotBlank() }
      AyahWordItem(
        position = idx + 1,
        arabicWord = arabicWord,
        urduTranslation = resolvedUrdu[idx],
        sindhiTranslation = sindhiAlignments[idx],
        englishTranslation = resolvedEn,
      )
    }
  }

  private fun alignSindhiMeanings(
    arabicWords: List<String>,
    urduWords: List<String>,
    sindhiText: String?,
  ): List<String> {
    val total = arabicWords.size
    if (total == 0) return emptyList()
    val sindhiUnits =
      sindhiText
        ?.takeIf { it.isNotBlank() }
        ?.let { groupSouthAsianPhrases(it, sindhiPostpositions) }
        .orEmpty()

    if (sindhiUnits.isEmpty()) {
      return urduWords.map { translateUrduPhraseToSindhi(it) }
    }

    val claimedUnitIndices = BooleanArray(sindhiUnits.size)
    val result = MutableList<String?>(total) { null }

    // Pass 1: high-confidence cognate & glossary matches against actual Sindhi translation phrases
    for (i in 0 until total) {
      val arWord = arabicWords[i]
      val urPhrase = urduWords[i]
      val expectedIdx = (i.toFloat() / total.coerceAtLeast(1)) * sindhiUnits.size
      var bestIdx = -1
      var bestScore = 0.0

      for (j in sindhiUnits.indices) {
        if (claimedUnitIndices[j]) continue
        val score =
          scoreMatch(
            arabicWord = arWord,
            urduPhrase = urPhrase,
            sindhiPhrase = sindhiUnits[j],
            distancePenalty = abs(j - expectedIdx) * 0.06,
          )
        if (score > bestScore) {
          bestScore = score
          bestIdx = j
        }
      }

      if (bestIdx >= 0 && bestScore >= 0.42) {
        claimedUnitIndices[bestIdx] = true
        result[i] = sindhiUnits[bestIdx]
      }
    }

    // Pass 2: for unmatched positions, either pair remaining ordered Sindhi phrases when counts are close,
    // or use clean Urdu-to-Sindhi lexical conversion so every Arabic word #k has a clear Sindhi meaning.
    val remainingSindhiIndices = sindhiUnits.indices.filter { !claimedUnitIndices[it] }
    var remainingCursor = 0
    val unmatchedIndices = (0 until total).filter { result[it] == null }

    val canMapSequentially =
      remainingSindhiIndices.isNotEmpty() &&
        unmatchedIndices.isNotEmpty() &&
        remainingSindhiIndices.size <= unmatchedIndices.size * 2

    for (idx in unmatchedIndices) {
      val glossFromUrdu = translateUrduPhraseToSindhi(urduWords[idx])
      if (canMapSequentially && remainingCursor < remainingSindhiIndices.size) {
        val candidate = sindhiUnits[remainingSindhiIndices[remainingCursor]]
        val urScore = scoreMatch(arabicWords[idx], urduWords[idx], candidate, 0.0)
        if (urScore >= 0.22 || unmatchedIndices.size == remainingSindhiIndices.size) {
          claimedUnitIndices[remainingSindhiIndices[remainingCursor]] = true
          remainingCursor++
          result[idx] = candidate
          continue
        }
      }
      result[idx] = glossFromUrdu
    }

    return result.mapIndexed { idx, value ->
      value?.takeIf { it.isNotBlank() } ?: translateUrduPhraseToSindhi(urduWords[idx])
    }
  }

  private fun scoreMatch(
    arabicWord: String,
    urduPhrase: String,
    sindhiPhrase: String,
    distancePenalty: Double,
  ): Double {
    val normAr = normalizeSkeleton(arabicWord)
    val normSindhiTokens = tokenizeCleanWords(sindhiPhrase).map { normalizeSkeleton(it) }.filter { it.isNotEmpty() }
    val normUrduTokens = tokenizeCleanWords(urduPhrase).filter { it.isNotEmpty() }

    if (normSindhiTokens.isEmpty()) return 0.0

    var best = 0.0

    // 1. Direct Arabic loanword / cognate overlap inside Sindhi phrase
    if (normAr.length >= 2) {
      val arRoot = stripArabicPrefixes(normAr)
      for (sdTok in normSindhiTokens) {
        if (sdTok == normAr || (arRoot.length >= 2 && sdTok == arRoot)) {
          best = maxOf(best, 0.96)
        } else if (arRoot.length >= 3 && (sdTok.contains(arRoot) || arRoot.contains(sdTok))) {
          best = maxOf(best, 0.78)
        } else if (normAr.length >= 3) {
          val sim = diceSimilarity(arRoot, sdTok)
          if (sim >= 0.58) best = maxOf(best, sim * 0.85)
        }
      }
    }

    // 2. Urdu gloss -> Sindhi cognate & glossary overlap
    for (urTok in normUrduTokens) {
      if (urTok in urduStopWords) continue
      val normUr = normalizeSkeleton(urTok)
      val glossaryTargets =
        urduToSindhiGlossary[urTok].orEmpty() +
          urduToSindhiGlossary[normUr].orEmpty()

      for (target in glossaryTargets) {
        val normTarget = normalizeSkeleton(target)
        for (sdTok in normSindhiTokens) {
          if (sdTok == normTarget || sdTok.contains(normTarget) || normTarget.contains(sdTok)) {
            best = maxOf(best, 0.92)
          }
        }
      }

      if (normUr.length >= 2) {
        for (sdTok in normSindhiTokens) {
          if (sdTok == normUr) {
            best = maxOf(best, 0.90)
          } else {
            val sim = diceSimilarity(normUr, sdTok)
            if (sim >= 0.62) best = maxOf(best, sim * 0.84)
          }
        }
      }
    }

    // Also handle multi-word Urdu phrases like "بے شک" or single stop words when phrase is short
    val trimmedUr = urduPhrase.trim()
    urduToSindhiGlossary[trimmedUr]?.forEach { target ->
      val normTarget = normalizeSkeleton(target)
      if (normSindhiTokens.any { it == normTarget || it.contains(normTarget) }) {
        best = maxOf(best, 0.88)
      }
    }

    return (best - distancePenalty).coerceAtLeast(0.0)
  }

  private fun translateUrduPhraseToSindhi(urduPhrase: String): String {
    val clean = urduPhrase.trim()
    if (clean.isEmpty()) return ""
    urduToSindhiGlossary[clean]?.firstOrNull()?.let { return it }

    val tokens = tokenizeCleanWords(clean)
    if (tokens.isEmpty()) return clean
    val mapped =
      tokens.map { tok ->
        urduToSindhiGlossary[tok]?.firstOrNull()
          ?: urduToSindhiGlossary[normalizeSkeleton(tok)]?.firstOrNull()
          ?: tok
            .replace('ی', 'ي')
            .replace('ے', 'ي')
            .replace('ک', 'ڪ')
            .replace('ہ', 'ه')
            .replace("وں", "ن")
      }
    return mapped.joinToString(" ")
  }

  private fun groupSouthAsianPhrases(text: String, postpositions: Set<String>): List<String> {
    val rawTokens =
      text
        .trim()
        .split(Regex("\\s+"))
        .map { it.replace(punctuationRegex, "").trim() }
        .filter { it.isNotEmpty() && !isAyahMarker(it) }
    if (rawTokens.isEmpty()) return emptyList()

    val grouped = mutableListOf<String>()
    for (tok in rawTokens) {
      if (grouped.isNotEmpty() && (tok in postpositions || tok.length <= 2)) {
        val last = grouped.removeAt(grouped.lastIndex)
        grouped.add("$last $tok")
      } else {
        grouped.add(tok)
      }
    }
    return grouped
  }

  private fun pickProportionalUnit(units: List<String>, index: Int, total: Int): String? {
    if (units.isEmpty() || total <= 0) return null
    val start = (index * units.size) / total
    val end = (((index + 1) * units.size) / total).coerceAtLeast(start + 1).coerceAtMost(units.size)
    return units.subList(start.coerceAtMost(units.lastIndex), end).joinToString(" ").ifBlank { null }
  }

  private fun tokenizeCleanWords(text: String): List<String> =
    text
      .trim()
      .split(Regex("\\s+"))
      .map { it.replace(punctuationRegex, "").trim() }
      .filter { it.isNotEmpty() }

  private fun isAyahMarker(token: String): Boolean {
    val stripped = token.replace(Regex("[﴿﴾()\\[\\]\\s]"), "")
    return stripped.isEmpty() || stripped.all { it.isDigit() || it in '٠'..'٩' || it in '۰'..'۹' }
  }

  private fun stripArabicPrefixes(word: String): String {
    var w = word
    if (w.startsWith("وال") && w.length > 4) w = w.removePrefix("وال")
    else if (w.startsWith("بال") && w.length > 4) w = w.removePrefix("بال")
    else if (w.startsWith("ال") && w.length > 3) w = w.removePrefix("ال")
    else if ((w.startsWith("و") || w.startsWith("ف") || w.startsWith("ب") || w.startsWith("ل")) && w.length > 3) {
      w = w.drop(1)
    }
    return w
  }

  private fun normalizeSkeleton(input: String): String {
    val noMarks = diacriticsRegex.replace(input.replace(punctuationRegex, ""), "")
    val sb = StringBuilder(noMarks.length)
    for (ch in noMarks) {
      val mapped =
        when (ch) {
          'آ', 'أ', 'إ', 'ٱ', 'ٲ' -> 'ا'
          'ى', 'ي', 'ی', 'ئ', 'ے' -> 'ي'
          'ك', 'ک', 'ڪ' -> 'ك'
          'ه', 'ھ', 'ہ', 'ة', 'ۃ' -> 'ه'
          'ؤ' -> 'و'
          'ٹ' -> 'ت'
          'ڈ', 'ڏ' -> 'د'
          'ڑ' -> 'ر'
          'ڳ', 'ڱ', 'گ' -> 'گ'
          'ڄ', 'ڃ' -> 'ج'
          'ٻ' -> 'ب'
          'ڻ' -> 'ن'
          'ص', 'ث' -> 'س'
          'ذ', 'ض', 'ظ' -> 'ز'
          ' ', '\u200C', '\u200D' -> continue
          else -> ch
        }
      sb.append(mapped)
    }
    return sb.toString()
  }

  private fun diceSimilarity(a: String, b: String): Double {
    if (a.isEmpty() || b.isEmpty()) return 0.0
    if (a == b) return 1.0
    if (a.length < 2 || b.length < 2) return if (a[0] == b[0]) 0.5 else 0.0
    val bigramsA = (0 until a.length - 1).map { a.substring(it, it + 2) }.toSet()
    val bigramsB = (0 until b.length - 1).map { b.substring(it, it + 2) }.toSet()
    val intersection = bigramsA.intersect(bigramsB).size
    return (2.0 * intersection) / (bigramsA.size + bigramsB.size)
  }

  fun encodeWordsJson(words: List<AyahWordItem>): String {
    val arr = JSONArray()
    words.forEach { w ->
      arr.put(
        JSONObject()
          .put("p", w.position)
          .put("ar", w.arabicWord)
          .put("ur", w.urduTranslation.orEmpty())
          .put("sd", w.sindhiTranslation.orEmpty())
          .put("en", w.englishTranslation.orEmpty())
      )
    }
    return arr.toString()
  }

  fun decodeWordsJson(raw: String?): List<AyahWordItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val ar = obj.optString("ar").trim()
          if (ar.isEmpty()) continue
          add(
            AyahWordItem(
              position = obj.optInt("p", i + 1),
              arabicWord = ar,
              urduTranslation = obj.optString("ur").takeIf { it.isNotBlank() },
              sindhiTranslation = obj.optString("sd").takeIf { it.isNotBlank() },
              englishTranslation = obj.optString("en").takeIf { it.isNotBlank() },
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}
