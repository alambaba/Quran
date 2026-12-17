package com.example.data

import com.example.data.remote.QuranComWordDto
import com.example.model.AyahWordItem
import org.json.JSONArray
import org.json.JSONObject

object WordAlignmentHelper {

  private const val WORDS_JSON_VERSION = 6

  private val pauseMarkRegex = Regex("^[\\u06D6-\\u06ED۞۩\\s]+$")
  private val leadingPunctuationCleanup = Regex("^[،؛۔؟!\"'()\\[\\]{}«»﴿﴾*.:/\\\\\\-]+$")

  private data class MutableWordEntry(
    val position: Int,
    val arabicWord: String,
    val imlaeiWord: String?,
    var ur: String,
    var en: String,
  )

  fun cleanEnglishGloss(raw: String): String {
    var s = raw.trim()
    if (s.isEmpty()) return ""
    // Remove leading brackets like "(of) ", "(the) ", "(will) ", "(to) ", "(in) ", "(is) "
    s = s.replace(Regex("^\\((?:of|the|to|will|in|is|for|from|with|and)\\)\\s*", RegexOption.IGNORE_CASE), "")
    // Remove surrounding parentheses if present e.g. "(All praises)" -> "All praises"
    if (s.startsWith("(") && s.endsWith(")") && s.count { it == '(' } == 1) {
      s = s.substring(1, s.length - 1).trim()
    }
    // Clean remaining internal bracketed particles if isolated e.g. "(will) we believe" -> "We believe"
    s = s.replace(Regex("\\((?:will|to|of|the|is|are|a|an)\\)\\s*", RegexOption.IGNORE_CASE), "")
    s = s.replace(Regex("\\s+"), " ").trim()
    if (s.isEmpty()) return ""
    return s.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
  }

  fun cleanUrduGloss(raw: String): String {
    var s = raw.trim()
    if (s.isEmpty()) return ""
    s = s.replace("لئے", "لیے")
    s = s.replace(Regex("^[،؛۔؟!\"'()\\[\\]{}«»*.:/\\\\\\-\\s]+"), "")
    s = s.replace(Regex("[،؛۔؟!\"'()\\[\\]{}«»*.:/\\\\\\-\\s]+$"), "")
    s = s.replace(Regex("\\s+"), " ").trim()
    return s
  }

  fun isCurrentWordsJson(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    val trimmed = raw.trimStart()
    if (!trimmed.startsWith("{")) return false
    return runCatching { JSONObject(trimmed).optInt("v", 1) >= WORDS_JSON_VERSION }.getOrDefault(false)
  }

  fun isRemoteWbwWordsJson(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    val trimmed = raw.trimStart()
    if (!trimmed.startsWith("{")) return false
    return runCatching {
      val root = JSONObject(trimmed)
      root.optInt("v", 1) >= WORDS_JSON_VERSION && root.optBoolean("wbw", false)
    }.getOrDefault(false)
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
    val enByPosition = cleanRemoteEn.associateBy { it.position }

    val entries: MutableList<MutableWordEntry> =
      if (cleanRemote.isNotEmpty()) {
        cleanRemote.mapIndexed { idx, dto ->
          val ar = (dto.textUthmani ?: dto.text).orEmpty().trim()
          val imlaei = dto.textImlaei?.trim()?.takeIf { it.isNotBlank() }
          val enDto = if (dto.position > 0) enByPosition[dto.position] ?: cleanRemoteEn.getOrNull(idx) else cleanRemoteEn.getOrNull(idx)
          val remoteEn = enDto?.translation?.text?.trim()?.takeIf { it.isNotBlank() }
          val fallbackLex = QuranWbwLexicon.lookup(imlaei ?: ar, remoteEn)
          val resolvedEn = remoteEn ?: fallbackLex?.english.orEmpty()
          val rawRemoteUr = dto.translation?.text?.trim()?.takeIf { it.isNotBlank() }
          val cleanedRemoteUr = rawRemoteUr?.let { SindhiQuranLexicon.cleanUrduClause(it) }?.takeIf { it.isNotBlank() }
          val resolvedUr =
            cleanedRemoteUr
              ?: QuranWbwLexicon.resolveMissingUrdu(imlaei ?: ar, resolvedEn)
              ?: fallbackLex?.urdu
              ?: ""
          MutableWordEntry(
            position = if (dto.position > 0) dto.position else idx + 1,
            arabicWord = ar,
            imlaeiWord = imlaei,
            ur = resolvedUr,
            en = resolvedEn,
          )
        }.toMutableList()
      } else {
        val tokens = splitFallbackArabicTokens(arabicText)
        tokens.mapIndexed { idx, arToken ->
          val enDto = cleanRemoteEn.getOrNull(idx)
          val remoteEn = enDto?.translation?.text?.trim()?.takeIf { it.isNotBlank() }
          val lex = QuranWbwLexicon.lookup(arToken, remoteEn)
          val resolvedEn = remoteEn ?: lex?.english.orEmpty()
          val resolvedUr =
            lex?.urdu?.let { SindhiQuranLexicon.cleanUrduClause(it) }
              ?: QuranWbwLexicon.resolveMissingUrdu(arToken, resolvedEn)
              ?: ""
          MutableWordEntry(
            position = idx + 1,
            arabicWord = arToken,
            imlaeiWord = null,
            ur = resolvedUr,
            en = resolvedEn,
          )
        }.toMutableList()
      }

    if (entries.isEmpty()) return emptyList()

    applyLinguisticPostProcessing(entries)

    return entries.mapIndexed { idx, entry ->
      val lookupAr = entry.imlaeiWord ?: entry.arabicWord
      val dictEntry = ArabicSindhiDictionary.lookup(lookupAr)
      val resolvedSindhi =
        SindhiQuranLexicon.resolveSindhiMeaning(
          arabicWord = lookupAr,
          urduPhrase = entry.ur,
          englishHint = entry.en,
        )
          ?: entry.ur.takeIf { it.isNotBlank() }?.let {
            SindhiQuranLexicon.translateUrduPhraseToSindhi(it, entry.en, lookupAr)
          }?.takeIf { it.isNotBlank() }
          ?: entry.en.takeIf { it.isNotBlank() }
          ?: entry.arabicWord

      AyahWordItem(
        position = idx + 1,
        arabicWord = entry.arabicWord,
        urduTranslation = entry.ur.takeIf { it.isNotBlank() },
        sindhiTranslation = resolvedSindhi,
        englishTranslation = entry.en.takeIf { it.isNotBlank() },
        dictionaryMeaning = dictEntry?.fullDefinition,
      )
    }
  }

  /**
   * Normalizes authentic WBW edge cases across Quran.com v4 Urdu/English glosses without
   * changing any Arabic letters:
   * - Fixes misplaced fronted subjects on لَنْ/وَلَنْ/فَلَنْ (e.g., 6:124, 17:90 "ہم ہرگز نہ" + "ایمان لائیں گے")
   * - Fixes Arabic past tense وَقَالُوا۟ where English gloss drifted to present tense ("And they say" -> "And they said")
   * - Fixes contextual نُؤْمِنَ لَكَ ("تیرے لئے" -> "تم پر") and تَفْجُرَ ("تو جاری کرے" -> "تم جاری کرو")
   */
  private fun applyLinguisticPostProcessing(entries: MutableList<MutableWordEntry>) {
    for (i in entries.indices) {
      val cur = entries[i]
      val bare = QuranWbwLexicon.bareArabicKey(cur.imlaeiWord ?: cur.arabicWord)

      cur.en = cleanEnglishGloss(cur.en)
      cur.ur = cleanUrduGloss(cur.ur)

      // 1. Disentangle split subject pronoun on لَنْ + following imperfect verb
      if ((bare == "لن" || bare == "ولن" || bare == "فلن") && i + 1 < entries.size) {
        val nxt = entries[i + 1]
        val frontedPrefix =
          when {
            cur.ur.startsWith("ہم ہرگز") || cur.ur.startsWith("ہم") -> "ہم"
            cur.ur.startsWith("وہ ہرگز") || cur.ur.startsWith("وہ") -> "وہ"
            cur.ur.startsWith("تم ہرگز") || cur.ur.startsWith("تم") -> "تم"
            else -> null
          }
        cur.ur =
          when (bare) {
            "ولن" -> "اور ہرگز نہیں"
            "فلن" -> "تو ہرگز نہیں"
            else -> "ہرگز نہیں"
          }
        if (cur.en.isBlank() || cur.en.equals("Never", ignoreCase = true)) {
          cur.en = "Never / Will not"
        }
        if (frontedPrefix != null && !nxt.ur.startsWith(frontedPrefix)) {
          val cleanedNext =
            if (nxt.ur.endsWith(" گے") && frontedPrefix == "ہم") {
              nxt.ur.removeSuffix(" گے").trim()
            } else {
              nxt.ur
            }
          nxt.ur = "$frontedPrefix $cleanedNext".trim()
        }
        if (nxt.en.startsWith("we believe", ignoreCase = true) || nxt.en.equals("we will believe", ignoreCase = true)) {
          nxt.en = "We believe"
        }
      }

      // 2. Faithful past-tense alignment on وَقَالُوا۟ / قَالُوا۟ ("اور انہوں نے کہا" / "And they said")
      if (bare == "وقالوا") {
        if (cur.ur.isBlank() || cur.ur == "اور کہتے ہیں") cur.ur = "اور انہوں نے کہا"
        cur.en = "And they said"
      } else if (bare == "قالوا") {
        if (cur.ur.isBlank() || cur.ur == "کہتے ہیں") cur.ur = "انہوں نے کہا"
        cur.en = "They said"
      } else if (bare == "وقال") {
        if (cur.ur.isBlank() || cur.ur == "اور کہتا ہے") cur.ur = "اور اس نے کہا"
        cur.en = "And he said"
      } else if (bare == "قال") {
        if (cur.ur.isBlank() || cur.ur == "کہتا ہے") cur.ur = "اس نے کہا"
        cur.en = "He said"
      }

      // 3. Contextual لَكَ / لَكُمْ with ایمان/believe ("in you" -> "تم پر" / "توتي")
      val prev = if (i > 0) entries[i - 1] else null
      val precededByBelieve =
        prev != null &&
          (prev.en.contains("believe", ignoreCase = true) || prev.ur.contains("ایمان"))
      if (bare == "لك" && (cur.en.contains("in you", ignoreCase = true) || precededByBelieve)) {
        cur.ur = "تم پر"
        cur.en = "In you"
      } else if (bare == "لكم" && (cur.en.contains("in you", ignoreCase = true) || precededByBelieve)) {
        cur.ur = "تم پر"
        cur.en = "In you"
      }

      // 4. Clean second-person singular subjunctive تَفْجُرَ / تُفَجِّرَ
      if (bare == "تفجر" || bare == "تفجرا") {
        cur.ur = "تم جاری کرو"
        cur.en = "You cause to gush forth"
      }

      // 5. Clean singular spring noun يَنْبُوعًا
      if (bare == "ينبوعا" || bare == "ينبوع") {
        cur.ur = "چشمہ"
        cur.en = "A spring"
      }

      // 6. Preposition لَنَا
      if (bare == "لنا") {
        cur.ur = "ہمارے لیے"
        cur.en = "For us"
      }

      // 7. Earth الْأَرْضِ / ٱلْأَرْضِ
      if (bare == "الارض" || bare == "ارض") {
        cur.ur = "زمین"
        cur.en = "The earth"
      }

      // 8. Preposition مِنْ / مِنَ
      if (bare == "من" && (cur.en.equals("from", ignoreCase = true) || cur.ur == "سے")) {
        cur.ur = "سے"
        cur.en = "From"
      }
    }
  }

  private fun splitFallbackArabicTokens(arabicText: String): List<String> {
    val rawTokens =
      arabicText
        .trim()
        .split(Regex("\\s+"))
        .map { it.trim() }
        .filter { it.isNotEmpty() && !isAyahMarker(it) && !leadingPunctuationCleanup.matches(it) }
    if (rawTokens.isEmpty()) return emptyList()

    // Merge trailing Quranic pause/waqf signs onto preceding Arabic word token
    val merged = ArrayList<String>(rawTokens.size)
    for (tok in rawTokens) {
      if (pauseMarkRegex.matches(tok)) {
        if (merged.isNotEmpty()) {
          merged[merged.lastIndex] = "${merged.last()} $tok"
        }
      } else {
        merged.add(tok)
      }
    }

    // AlQuranCloud prepends Bismillah (4 words) onto Ayah 1 of Surahs 2..114; skip that header ONLY
    // in the WBW word list when Ayah body words follow, matching Quran.com WBW alignment.
    if (merged.size > 4) {
      val firstFourBare = merged.take(4).map { QuranWbwLexicon.bareArabicKey(it) }
      if (firstFourBare == listOf("بسم", "الله", "الرحمن", "الرحيم")) {
        return merged.drop(4)
      }
    }
    return merged
  }

  private fun isAyahMarker(token: String): Boolean {
    val stripped = token.replace(Regex("[﴿﴾()\\[\\]\\s]"), "")
    return stripped.isEmpty() || stripped.all { it.isDigit() || it in '٠'..'٩' || it in '۰'..'۹' }
  }

  fun encodeWordsJson(
    words: List<AyahWordItem>,
    remoteWbw: Boolean = false,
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
      .put("wbw", remoteWbw)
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
          // Version < 5 had corrupted proportional slicing or bare-key collisions: rebuild from authentic WBW lexicon
          recomputeWordsFromLexicon(parsed, sindhiTextFallback)
        }
      }.getOrDefault(emptyList())
    }
    return runCatching {
      val arr = JSONArray(trimmed)
      recomputeWordsFromLexicon(parseWordArray(arr), sindhiTextFallback)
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

  private fun recomputeWordsFromLexicon(
    words: List<AyahWordItem>,
    sindhiTextFallback: String?,
  ): List<AyahWordItem> {
    if (words.isEmpty()) return emptyList()
    val entries =
      words.mapIndexed { idx, item ->
        val lex = QuranWbwLexicon.lookup(item.arabicWord, item.englishTranslation)
        val en = lex?.english?.takeIf { it.isNotBlank() } ?: item.englishTranslation.orEmpty()
        val ur = lex?.urdu?.takeIf { it.isNotBlank() }
          ?: item.urduTranslation?.let { SindhiQuranLexicon.cleanUrduClause(it) }
          ?: QuranWbwLexicon.resolveMissingUrdu(item.arabicWord, en)
          ?: ""
        MutableWordEntry(
          position = item.position.takeIf { it > 0 } ?: (idx + 1),
          arabicWord = item.arabicWord,
          imlaeiWord = null,
          ur = ur,
          en = en,
        )
      }.toMutableList()
    applyLinguisticPostProcessing(entries)
    return entries.mapIndexed { idx, entry ->
      val orig = words[idx]
      val dictEntry = ArabicSindhiDictionary.lookup(entry.arabicWord)
      val resolvedSindhi =
        SindhiQuranLexicon.resolveSindhiMeaning(
          arabicWord = entry.arabicWord,
          urduPhrase = entry.ur,
          englishHint = entry.en,
        )
          ?: orig.sindhiTranslation?.takeIf { it.isNotBlank() }
          ?: sindhiTextFallback
      AyahWordItem(
        position = entry.position,
        arabicWord = entry.arabicWord,
        urduTranslation = entry.ur.takeIf { it.isNotBlank() } ?: orig.urduTranslation,
        sindhiTranslation = resolvedSindhi,
        englishTranslation = entry.en.takeIf { it.isNotBlank() } ?: orig.englishTranslation,
        dictionaryMeaning = dictEntry?.fullDefinition ?: orig.dictionaryMeaning,
      )
    }
  }
}
