package com.example.ai

import android.content.Context
import com.example.model.AyahItem

/** F-Droid build: only the bundled word-by-word data is used. */
@Suppress("UNUSED_PARAMETER")
class QuranSindhiWordTranslator(context: Context) {
  suspend fun translateBatch(
    surahNumber: Int,
    ayahs: List<AyahItem>,
  ): Map<Int, Map<Int, String>> = emptyMap()
}
