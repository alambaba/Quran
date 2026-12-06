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

    // High-frequency Quranic Urdu -> Sindhi glossary alias
  private val urduToSindhiGlossary: Map<String, List<String>>
    get() = SindhiQuranLexicon.urduTokenToSindhi.mapValues { listOf(it.value) }

  private const val WORDS_JSON_VERSION = 2

  fun isCurrentWordsJson(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    val trimmed = raw.trimStart()
    if (!trimmed.startsWith("{")) return false
    return runCatching { JSONObject(trimmed).optInt("v", 1) >= WORDS_JSON_VERSION }.getOrDefault(false)
  }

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

    val claimedUnitIndices = BooleanArray(sindhiUnits.size)
    val result = MutableList(total) { idx ->
      val directArabic = SindhiQuranLexicon.lookupArabicWord(arabicWords[idx])
      directArabic ?: SindhiQuranLexicon.translateUrduPhraseToSindhi(urduWords[idx])
    }

    // Refine with high-confidence phrase matches from authentic Sindhi Ayah translation only when very clear
    if (sindhiUnits.isNotEmpty()) {
      for (i in 0 until total) {
        if (SindhiQuranLexicon.lookupArabicWord(arabicWords[i]) != null) continue
        val arWord = arabicWords[i]
        val urPhrase = urduWords[i]
        val expectedIdx = (i.toFloat() / total.coerceAtLeast(1)) * sindhiUnits.size
        var bestIdx = -1
        var bestScore = 0.0

        for (j in sindhiUnits.indices) {
          if (claimedUnitIndices[j]) continue
          val candidate = sindhiUnits[j]
          // Skip overly long idioms that swallow multiple words
          if (candidate.split(' ').size > 3) continue
          val score =
            scoreMatch(
              arabicWord = arWord,
              urduPhrase = urPhrase,
              sindhiPhrase = candidate,
              distancePenalty = abs(j - expectedIdx) * 0.05,
            )
          if (score > bestScore) {
            bestScore = score
            bestIdx = j
          }
        }

        if (bestIdx >= 0 && bestScore >= 0.72) {
          claimedUnitIndices[bestIdx] = true
          result[i] = sindhiUnits[bestIdx]
        }
      }
    }

    return result.mapIndexed { idx, value ->
      value.takeIf { it.isNotBlank() }
        ?: SindhiQuranLexicon.translateUrduPhraseToSindhi(urduWords[idx])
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
          best = maxOf(best, 0.80)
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

      if (normUr.length >= 3) {
        for (sdTok in normSindhiTokens) {
          if (sdTok == normUr) {
            best = maxOf(best, 0.90)
          } else {
            val sim = diceSimilarity(normUr, sdTok)
            if (sim >= 0.72) best = maxOf(best, sim * 0.88)
          }
        }
      }
    }

    return (best - distancePenalty).coerceAtLeast(0.0)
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
          'ٹ', 'ٽ' -> 'ت'
          'ڈ', 'ڏ', 'ڊ' -> 'د'
          'ڑ', 'ڙ' -> 'ر'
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
    return JSONObject().put("v", WORDS_JSON_VERSION).put("words", arr).toString()
  }

  fun decodeWordsJson(
    raw: String?,
    sindhiTextFallback: String? = null,
  ): List<AyahWordItem> {
    if (raw.isNullOrBlank()) return emptyList()
    val trimmed = raw.trimStart()
    if (trimmed.startsWith("{")) {
      return runCatching {
        val root = JSONObject(trimmed)
        val version = root.optInt("v", 1)
        val arr = root.optJSONArray("words") ?: return emptyList()
        val parsed = parseWordArray(arr)
        if (version >= WORDS_JSON_VERSION) {
          parsed
        } else {
          recomputeSindhiMeanings(parsed, sindhiTextFallback)
        }
      }.getOrDefault(emptyList())
    }
    // Legacy v1 JSON array: keep authentic Arabic/Urdu/English glosses and recompute accurate Sindhi
    return runCatching {
      val arr = JSONArray(trimmed)
      recomputeSindhiMeanings(parseWordArray(arr), sindhiTextFallback)
    }.getOrDefault(emptyList())
  }

  private fun parseWordArray(arr: JSONArray): List<AyahWordItem> =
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

  private fun recomputeSindhiMeanings(
    words: List<AyahWordItem>,
    sindhiTextFallback: String?,
  ): List<AyahWordItem> {
    if (words.isEmpty()) return emptyList()
    val recomputed =
      alignSindhiMeanings(
        arabicWords = words.map { it.arabicWord },
        urduWords = words.map { it.urduTranslation.orEmpty() },
        sindhiText = sindhiTextFallback,
      )
    return words.mapIndexed { idx, item ->
      item.copy(sindhiTranslation = recomputed.getOrNull(idx) ?: item.sindhiTranslation)
    }
  }
}
