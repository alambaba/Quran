package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** One recited word. A repeated word appears again, with its own later time. */
data class WordSegment(val word: Int, val startMs: Long, val endMs: Long)

/**
 * Real word timings from assets/timings/<everyayah folder>.json (QUL ayah-by-ayah JSON).
 * A missing file or ayah gives an empty list, so the reader keeps its old estimate.
 */
object WordTimings {
  private val cache = HashMap<String, Map<String, List<WordSegment>>>()

  @Synchronized
  fun forAyah(context: Context, folder: String, surah: Int, ayah: Int): List<WordSegment> =
    cache.getOrPut(folder) {
      runCatching {
        context.assets.open("timings/$folder.json").bufferedReader().use { parse(it.readText()) }
      }.getOrDefault(emptyMap())
    }["$surah:$ayah"].orEmpty()

  /** Accepts an array of ayah objects, or an object keyed "surah:ayah". */
  fun parse(json: String): Map<String, List<WordSegment>> {
    val rows =
      if (json.trimStart().startsWith("[")) {
        val array = JSONArray(json)
        (0 until array.length()).map { array.getJSONObject(it) }
      } else {
        val root = JSONObject(json)
        root.keys().asSequence().map { root.getJSONObject(it) }.toList()
      }
    return rows.associate { row ->
      val surah = row.optInt("surah_number", row.optInt("surah"))
      val ayah = row.optInt("ayah_number", row.optInt("ayah"))
      val raw = row.optJSONArray("segments") ?: JSONArray()
      val segments =
        (0 until raw.length())
          .mapNotNull { i ->
            val s = raw.optJSONArray(i)
            if (s == null || s.length() != 3) null
            else WordSegment(s.getInt(0), s.getLong(1), s.getLong(2))
          }
          .sortedBy { it.startMs }
      "$surah:$ayah" to segments
    }
  }

  /** The word being recited at this time. Goes backward when the qari repeats. */
  fun wordAt(segments: List<WordSegment>, positionMs: Long): Int? =
    segments.lastOrNull { positionMs >= it.startMs }?.word

  private val notAWord = Regex("^[\\u06D6-\\u06ED۞۩﴿﴾0-9٠-٩]+$")
  private val harakat = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

  /**
   * Turns a timing word number (from 1) into an index in [tokens], skipping pause
   * marks and the Bismillah that some texts put at the start of ayah 1.
   */
  fun tokenIndex(tokens: List<String>, surah: Int, ayah: Int, word: Int): Int? {
    val words = tokens.indices.filter { !notAWord.matches(tokens[it]) }
    val hasBismillah =
      ayah == 1 && surah != 1 && surah != 9 && words.size > 4 &&
        tokens[words[0]].replace(harakat, "").removePrefix("\uFEFF") == "بسم"
    return words.getOrNull(word - 1 + if (hasBismillah) 4 else 0)
  }
}
