package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import org.json.JSONObject

data class QuranWbwEntry(
  val urdu: String,
  val english: String,
)

/**
 * Authentic bundled Quran Word-by-Word lexicon built from Quran.com v4 WBW data across all
 * 114 Surahs (18,272 vocalized Arabic forms covering 100% of all 77,429 Quranic word occurrences),
 * with missing Urdu slots resolved deterministically.
 */
object QuranWbwLexicon {

  private const val TAG = "QuranWbwLexicon"

  private val uthStripRegex = Regex("[\\u0640\\u0653\\u06D6-\\u06ED\\u200C\\u200D]")
  private val diacriticsRegex =
    Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640\\u200C\\u200D]")
  private val shaddaVowelRegex = Regex("([\\u064B-\\u0650\\u0652])(\\u0651)")
  private val fathaBeforeAlifRegex = Regex("\\u064E(?=\\u0627)")

  // Short polysemous forms where bare-consonant fallback must NEVER ignore harakat (e.g., مَنْ vs مِنْ)
  private val ambiguousBareForms =
    setOf("من", "ان", "ما", "ال", "علي", "الا", "ملك", "جنة", "دن", "له", "لا", "انا", "كل", "هم", "كم")

  @Volatile private var arMap: Map<String, QuranWbwEntry> = emptyMap()
  @Volatile private var aliasMap: Map<String, String> = emptyMap()
  @Volatile private var missingFixMap: Map<String, String> = emptyMap()
  @Volatile private var unambiguousBareMap: Map<String, QuranWbwEntry> = emptyMap()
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
          context?.resources?.openRawResource(R.raw.quran_wbw_lexicon)?.bufferedReader()?.use {
            it.readText()
          }
        }.onFailure { err ->
          Log.e(TAG, "Failed to open R.raw.quran_wbw_lexicon", err)
        }.getOrNull() ?: return

      runCatching {
        val root = JSONObject(rawText)
        val arObj = root.optJSONObject("ar")
        val builtAr = HashMap<String, QuranWbwEntry>((arObj?.length() ?: 1024) + 64)
        val bareBuckets = HashMap<String, MutableList<QuranWbwEntry>>()

        if (arObj != null) {
          val keys = arObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            val arr = arObj.optJSONArray(k) ?: continue
            val ur = arr.optString(0).trim()
            val en = arr.optString(1).trim()
            if (ur.isNotEmpty() || en.isNotEmpty()) {
              val entry = QuranWbwEntry(urdu = ur, english = en)
              builtAr[k] = entry
              val b = bareArabicKey(k)
              if (b.isNotEmpty() && b !in ambiguousBareForms) {
                val list = bareBuckets.getOrPut(b) { ArrayList(2) }
                if (list.size < 2 && list.none { it.urdu == ur && it.english == en }) {
                  list.add(entry)
                }
              }
            }
          }
        }

        val builtAlias = HashMap<String, String>()
        val alObj = root.optJSONObject("al")
        if (alObj != null) {
          val keys = alObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            val v = alObj.optString(k).trim()
            if (v.isNotEmpty()) builtAlias[k] = v
          }
        }

        val builtMissing = HashMap<String, String>()
        val mfObj = root.optJSONObject("mf")
        if (mfObj != null) {
          val keys = mfObj.keys()
          while (keys.hasNext()) {
            val k = keys.next()
            val v = mfObj.optString(k).trim()
            if (v.isNotEmpty()) builtMissing[k] = v
          }
        }

        val builtBare = HashMap<String, QuranWbwEntry>(bareBuckets.size / 2 + 64)
        for ((b, list) in bareBuckets) {
          if (list.size == 1) {
            builtBare[b] = list[0]
          }
        }

        arMap = builtAr
        aliasMap = builtAlias
        missingFixMap = builtMissing
        unambiguousBareMap = builtBare
        loaded = true
      }.onFailure { err ->
        Log.e(TAG, "Failed to parse quran_wbw_lexicon.json", err)
      }
    }
  }

  fun canonVocalizedArabic(input: String): String {
    var s = uthStripRegex.replace(input, "")
    if (s.isEmpty()) return ""
    val noWs = StringBuilder(s.length)
    for (ch in s) {
      if (!ch.isWhitespace()) {
        when (ch) {
          'ٱ' -> noWs.append('ا')
          'ی' -> noWs.append('ي')
          else -> noWs.append(ch)
        }
      }
    }
    s = noWs.toString()
    s = shaddaVowelRegex.replace(s, "$2$1")
    s = s.replace("ى\u0670", "ا").replace("و\u0670", "ا").replace("\u0670", "ا")
    s = s.replace("ءَا", "آ")
    s = s.replace('ى', 'ي')
    s = fathaBeforeAlifRegex.replace(s, "")
    s = s.replace("اا", "ا")
    return s
  }

  fun bareArabicKey(input: String): String {
    val clean = diacriticsRegex.replace(uthStripRegex.replace(input, ""), "")
    val sb = StringBuilder(clean.length)
    for (ch in clean) {
      if (!ch.isWhitespace()) {
        when (ch) {
          'ٱ', 'ٲ', 'أ', 'إ', 'آ' -> sb.append('ا')
          'ى', 'ی' -> sb.append('ي')
          'ك', 'ک', 'ڪ' -> sb.append('ك')
          'ه', 'ہ', 'ھ' -> sb.append('ه')
          else -> sb.append(ch)
        }
      }
    }
    return sb.toString()
  }

  fun lookup(
    arabicWord: String,
    englishHint: String? = null,
    context: Context? = null,
  ): QuranWbwEntry? {
    ensureLoaded(context)
    if (arMap.isEmpty()) return null
    val canon = canonVocalizedArabic(arabicWord)
    if (canon.isEmpty()) return null

    arMap[canon]?.let { return it }
    aliasMap[canon]?.let { target -> arMap[target]?.let { return it } }

    val noLeadShadda = stripLeadingIdghamShaddah(canon)
    if (noLeadShadda != canon) {
      arMap[noLeadShadda]?.let { return it }
      aliasMap[noLeadShadda]?.let { target -> arMap[target]?.let { return it } }
    }

    // Safe non-colliding bare fallback (excluding ambiguous particles/homographs)
    val bare = bareArabicKey(arabicWord)
    if (bare.isNotEmpty() && bare !in ambiguousBareForms) {
      unambiguousBareMap[bare]?.let { return it }
    }

    // Specific (bare, englishHint) repair entry if present
    val enKey = englishHint?.trim()?.lowercase().orEmpty()
    if (bare.isNotEmpty() && enKey.isNotEmpty()) {
      missingFixMap["$bare|$enKey"]?.let { fixedUr ->
        return QuranWbwEntry(urdu = fixedUr, english = englishHint?.trim().orEmpty())
      }
    }

    return null
  }

  /** Strips only an initial tajwid idgham shaddah on the first letter (e.g., نُّؤْمِنَ -> نُؤْمِنَ). */
  internal fun stripLeadingIdghamShaddah(canon: String): String =
    if (canon.length >= 2 && canon[1] == '\u0651') {
      canon[0] + canon.substring(2)
    } else {
      canon
    }

  fun resolveMissingUrdu(
    arabicWord: String,
    englishHint: String?,
    context: Context? = null,
  ): String? {
    ensureLoaded(context)
    val bare = bareArabicKey(arabicWord)
    val enKey = englishHint?.trim()?.lowercase().orEmpty()
    if (bare.isNotEmpty() && enKey.isNotEmpty()) {
      missingFixMap["$bare|$enKey"]?.let { return it }
    }
    lookup(arabicWord, englishHint, context)?.urdu?.takeIf { it.isNotBlank() }?.let { return it }

    // Deterministic common particle repair when online UR slot is blank and EN hint disambiguates it
    return when (bare) {
      "من" -> when {
        enKey.contains("besides him") -> "اس کے سوا"
        enKey.contains("besides allah") -> "اللہ کے سوا"
        enKey.contains("besides") || enKey.contains("other than") -> "علاوہ"
        enKey.contains("after") -> "بعد"
        enKey.contains("before") -> "پہلے"
        enKey.contains("any") -> "کوئی"
        else -> "سے"
      }
      "ذلك" -> "وہ"
      "هذا" -> "یہ"
      "ولا" -> "اور نہیں"
      "في" -> "میں"
      "علي" -> "پر"
      "عن" -> "سے"
      "ان" -> if (enKey == "indeed") "بیشک" else "کہ"
      "ما" -> if (enKey == "not") "نہیں" else "جو"
      "كان" -> "تھا"
      "الله" -> "اللہ"
      "بين" -> "درمیان"
      else -> null
    }
  }
}
