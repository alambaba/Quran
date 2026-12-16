package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import org.json.JSONObject

data class DictionaryEntry(
  val gloss: String,
  val fullDefinition: String,
)

object ArabicSindhiDictionary {

  private const val TAG = "ArabicSindhiDictionary"

  private val diacriticsRegex =
    Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
  private val punctuationRegex = Regex("[،؛۔؟!\"'()\\[\\]{}«»﴿﴾*.:/\\\\\\-|]")

  @Volatile private var entries: Map<String, DictionaryEntry>? = null
  private val loadLock = Any()

  fun init(context: Context) {
    ensureLoaded(context)
  }

  private fun ensureLoaded(context: Context? = null): Map<String, DictionaryEntry> {
    entries?.let { return it }
    if (context == null) return emptyMap()
    synchronized(loadLock) {
      entries?.let { return it }
      val loaded =
        runCatching {
          context.resources.openRawResource(R.raw.arabic_sindhi_dict).bufferedReader().use { reader ->
            val root = JSONObject(reader.readText())
            val map = HashMap<String, DictionaryEntry>(root.length() + 64)
            val keys = root.keys()
            while (keys.hasNext()) {
              val key = keys.next()
              val obj = root.optJSONObject(key) ?: continue
              val gloss = obj.optString("g").trim()
              val fullDef = obj.optString("d").trim()
              if (gloss.isNotEmpty()) {
                map[key] = DictionaryEntry(gloss = gloss, fullDefinition = fullDef.ifEmpty { gloss })
              }
            }
            map
          }
        }.onFailure { err ->
          Log.e(TAG, "Failed to load bundled Arabic-Sindhi dictionary", err)
        }.getOrDefault(emptyMap())
      entries = loaded
      return loaded
    }
  }

  fun lookup(arabicWord: String, context: Context? = null): DictionaryEntry? {
    val dict = ensureLoaded(context)
    if (dict.isEmpty()) return null
    val bare = normalizeArabicKey(arabicWord)
    if (bare.isEmpty()) return null

    directLookup(dict, bare)?.let { return it }

    // 1. Definite article "ال"
    if (bare.startsWith("ال") && bare.length > 4) {
      directLookup(dict, bare.removePrefix("ال"))?.let { return it }
    }

    // 2. Prefix + definite article combinations
    val prefixAlRules =
      listOf(
        "وال" to { g: String -> "۽ $g" },
        "فال" to { g: String -> "پوءِ $g" },
        "بال" to { g: String -> "$g سان" },
        "كال" to { g: String -> "$g وانگر" },
        "لل" to { g: String -> "$g لاءِ" },
      )
    for ((prefix, formatter) in prefixAlRules) {
      if (bare.startsWith(prefix) && bare.length > prefix.length + 2) {
        val stem = bare.removePrefix(prefix)
        directLookup(dict, stem)?.let { entry ->
          return DictionaryEntry(
            gloss = formatter(entry.gloss),
            fullDefinition = entry.fullDefinition,
          )
        }
      }
    }

    // 3. Single attached conjunction/preposition prefixes only on longer stems (>= 6 bare chars)
    // to avoid corrupting root radicals (e.g., كتاب != ك + تاب, كبير != ك + بير).
    if (bare.length >= 6) {
      val singlePrefixRules =
        listOf(
          "و" to { g: String -> "۽ $g" },
          "ف" to { g: String -> "پوءِ $g" },
          "ب" to { g: String -> "$g سان" },
          "ل" to { g: String -> "$g لاءِ" },
          "ك" to { g: String -> "$g وانگر" },
        )
      for ((prefix, formatter) in singlePrefixRules) {
        if (bare.startsWith(prefix)) {
          val stem = bare.removePrefix(prefix)
          directLookup(dict, stem)?.let { entry ->
            return DictionaryEntry(
              gloss = formatter(entry.gloss),
              fullDefinition = entry.fullDefinition,
            )
          }
          // Try stripping possessive suffix on prefixed stem
          lookupWithPronounSuffix(dict, stem)?.let { suffixEntry ->
            return DictionaryEntry(
              gloss = formatter(suffixEntry.gloss),
              fullDefinition = suffixEntry.fullDefinition,
            )
          }
        }
      }
    }

    // 4. Attached pronoun suffixes on unprefixed stem
    lookupWithPronounSuffix(dict, bare)?.let { return it }

    return null
  }

  fun lookupFullDefinition(arabicWord: String, context: Context? = null): String? =
    lookup(arabicWord, context)?.fullDefinition

  private fun lookupWithPronounSuffix(
    dict: Map<String, DictionaryEntry>,
    bare: String,
  ): DictionaryEntry? {
    val suffixRules =
      listOf(
        "هم" to { g: String -> "انهن جو $g" },
        "كم" to { g: String -> "توهان جو $g" },
        "نا" to { g: String -> "اسان جو $g" },
        "ها" to { g: String -> "ان جو $g" },
        "ه" to { g: String -> "سندس $g" },
        "ك" to { g: String -> "تنهنجو $g" },
      )
    for ((suffix, formatter) in suffixRules) {
      if (bare.endsWith(suffix) && bare.length >= suffix.length + 3) {
        var stem = bare.removeSuffix(suffix)
        if (stem.endsWith("ت")) {
          // e.g. رحمته -> رحمة / رحمت
          directLookup(dict, stem)?.let { entry ->
            return DictionaryEntry(
              gloss = formatter(entry.gloss),
              fullDefinition = entry.fullDefinition,
            )
          }
          stem = stem.dropLast(1) + "ة"
        }
        directLookup(dict, stem)?.let { entry ->
          return DictionaryEntry(
            gloss = formatter(entry.gloss),
            fullDefinition = entry.fullDefinition,
          )
        }
      }
    }
    return null
  }

  private fun directLookup(
    dict: Map<String, DictionaryEntry>,
    bare: String,
  ): DictionaryEntry? {
    dict[bare]?.let { return it }
    if (bare.endsWith("ة")) {
      dict[bare.dropLast(1) + "ت"]?.let { return it }
    } else if (bare.endsWith("ت")) {
      dict[bare.dropLast(1) + "ة"]?.let { return it }
    }
    // Tanween accusative trailing alif (e.g. صراطا -> صراط)
    if (bare.endsWith("ا") && bare.length >= 4) {
      dict[bare.dropLast(1)]?.let { return it }
    }
    return null
  }

  fun normalizeArabicKey(input: String): String {
    val clean = diacriticsRegex.replace(input.replace(punctuationRegex, " "), "").trim()
    val sb = StringBuilder(clean.length)
    for (ch in clean) {
      when (ch) {
        'ٱ', 'ٲ', 'أ', 'إ', 'آ' -> sb.append('ا')
        'ى', 'ي', 'ی', 'ئ' -> sb.append('ي')
        'ك', 'ک', 'ڪ' -> sb.append('ك')
        'ه', 'ہ', 'ھ' -> sb.append('ه')
        'ة', 'ۃ' -> sb.append('ة')
        ' ', '\t', '\n', '\r', '\u200C', '\u200D' -> Unit
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }
}
