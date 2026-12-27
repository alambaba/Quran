package com.example.data

import android.content.Context
import com.example.R
import org.json.JSONArray

/**
 * Sindhi translation by Maulana Taj Mehmood Amroti, bundled unchanged with the app
 * (from github.com/fawazahmed0/quran-api, edition snd-tajmehmoodamrot).
 * Do not edit this text for pronunciation; speech corrections belong in the speech path.
 */
object SindhiTranslation {
  @Volatile private var surahs: JSONArray? = null

  private fun load(context: Context): JSONArray? =
    surahs
      ?: runCatching {
          context.resources.openRawResource(R.raw.sindhi_amroti).bufferedReader(Charsets.UTF_8).use {
            JSONArray(it.readText())
          }
        }
        .getOrNull()
        ?.also { surahs = it }

  fun verse(context: Context, surah: Int, ayah: Int): String? =
    load(context)?.optJSONArray(surah - 1)?.optString(ayah - 1)?.takeIf { it.isNotBlank() }

  fun surah(context: Context, surah: Int): Map<Int, String> {
    val verses = load(context)?.optJSONArray(surah - 1) ?: return emptyMap()
    return (0 until verses.length()).associate { it + 1 to verses.getString(it) }
  }
}
