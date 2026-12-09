package com.example.data

import com.example.data.remote.QuranComWordDto
import com.example.model.AyahWordItem
import org.json.JSONArray
import org.json.JSONObject

object WordAlignmentHelper {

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

  private const val WORDS_JSON_VERSION = 4

  fun isCurrentWordsJson(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    val trimmed = raw.trimStart()
    if (!trimmed.startsWith("{")) return false
    return runCatching { JSONObject(trimmed).optInt("v", 1) >= WORDS_JSON_VERSION }.getOrDefault(false)
  }

  fun isAiVerifiedWordsJson(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    val trimmed = raw.trimStart()
    if (!trimmed.startsWith("{")) return false
    return runCatching {
      val root = JSONObject(trimmed)
      root.optInt("v", 1) >= WORDS_JSON_VERSION && root.optBoolean("ai", false)
    }.getOrDefault(false)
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

    val sindhiUnits =
      sindhiText
        ?.takeIf { it.isNotBlank() }
        ?.let { groupSouthAsianPhrases(it, sindhiPostpositions) }
        .orEmpty()

    val englishFallbackTokens =
      if (!englishText.isNullOrBlank()) {
        englishText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
      } else {
        emptyList()
      }

    return baseArabicWords.mapIndexed { idx, (arabicWord, _) ->
      val dictEntry = ArabicSindhiDictionary.lookup(arabicWord)
      val directArabic = SindhiQuranLexicon.lookupArabicWord(arabicWord)
      val urduPhraseConverted =
        SindhiQuranLexicon.translateUrduPhraseToSindhi(resolvedUrdu[idx])
          .takeIf { it.isNotBlank() }
      val resolvedSindhi =
        directArabic
          ?: urduPhraseConverted
          ?: pickProportionalUnit(sindhiUnits, idx, baseArabicWords.size)
          ?: arabicWord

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
        sindhiTranslation = resolvedSindhi,
        englishTranslation = resolvedEn,
        dictionaryMeaning = dictEntry?.fullDefinition,
      )
    }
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

  private fun isAyahMarker(token: String): Boolean {
    val stripped = token.replace(Regex("[﴿﴾()\\[\\]\\s]"), "")
    return stripped.isEmpty() || stripped.all { it.isDigit() || it in '٠'..'٩' || it in '۰'..'۹' }
  }

  fun encodeWordsJson(
    words: List<AyahWordItem>,
    aiVerified: Boolean = false,
  ): String {
    val arr = JSONArray()
    words.forEach { w ->
      arr.put(
        JSONObject()
          .put("p", w.position)
          .put("ar", w.arabicWord)
          .put("ur", w.urduTranslation.orEmpty())
          .put("sd", w.sindhiTranslation.orEmpty())
          .put("en", w.englishTranslation.orEmpty())
          .put("dict", w.dictionaryMeaning.orEmpty())
      )
    }
    return JSONObject()
      .put("v", WORDS_JSON_VERSION)
      .put("ai", aiVerified)
      .put("words", arr)
      .toString()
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
          parsed.map { item ->
            if (item.dictionaryMeaning.isNullOrBlank()) {
              item.copy(dictionaryMeaning = ArabicSindhiDictionary.lookupFullDefinition(item.arabicWord))
            } else {
              item
            }
          }
        } else {
          recomputeSindhiMeanings(parsed, sindhiTextFallback)
        }
      }.getOrDefault(emptyList())
    }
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
            dictionaryMeaning = obj.optString("dict").takeIf { it.isNotBlank() },
          )
        )
      }
    }

  private fun recomputeSindhiMeanings(
    words: List<AyahWordItem>,
    sindhiTextFallback: String?,
  ): List<AyahWordItem> {
    if (words.isEmpty()) return emptyList()
    return words.map { item ->
      val dictEntry = ArabicSindhiDictionary.lookup(item.arabicWord)
      val directArabic = SindhiQuranLexicon.lookupArabicWord(item.arabicWord)
      val urduConverted =
        item.urduTranslation
          ?.takeIf { it.isNotBlank() }
          ?.let { SindhiQuranLexicon.translateUrduPhraseToSindhi(it) }
          ?.takeIf { it.isNotBlank() }
      val resolvedSindhi =
        directArabic
          ?: urduConverted
          ?: item.sindhiTranslation
          ?: sindhiTextFallback
      item.copy(
        sindhiTranslation = resolvedSindhi,
        dictionaryMeaning = dictEntry?.fullDefinition ?: item.dictionaryMeaning,
      )
    }
  }
}
