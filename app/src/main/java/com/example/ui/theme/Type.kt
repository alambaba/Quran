package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val AmiriFontFamily = FontFamily(Font(R.font.amiri, FontWeight.Normal))

val NotoSindhiFontFamily = FontFamily(Font(R.font.noto_sans_arabic, FontWeight.Normal))

val NotoUrduFontFamily = FontFamily(Font(R.font.noto_nastaliq_urdu, FontWeight.Normal))

/** Fonts the user can pick for each script in Settings. */
enum class AppFontChoice(val key: String, val label: String) {
  AMIRI("amiri", "امیري (نسخ)"),
  NASKH("naskh", "نوتو نسخ"),
  NASTALIQ("nastaliq", "نستعليق"),
  SYSTEM("system", "سسٽم فونٽ");

  fun family(): FontFamily =
    when (this) {
      AMIRI -> AmiriFontFamily
      NASKH -> NotoSindhiFontFamily
      NASTALIQ -> NotoUrduFontFamily
      SYSTEM -> FontFamily.Default
    }

  companion object {
    fun fromKey(key: String?, default: AppFontChoice): AppFontChoice =
      entries.firstOrNull { it.key == key } ?: default
  }
}

enum class FontScript { ARABIC, URDU, SINDHI }

/** Global snapshot-state holder so every reader recomposes when a font choice changes. */
object ReaderFontPrefs {
  var arabic by mutableStateOf(AppFontChoice.AMIRI)
  var urdu by mutableStateOf(AppFontChoice.NASTALIQ)
  var sindhi by mutableStateOf(AppFontChoice.NASKH)

  fun get(script: FontScript): AppFontChoice =
    when (script) {
      FontScript.ARABIC -> arabic
      FontScript.URDU -> urdu
      FontScript.SINDHI -> sindhi
    }

  fun set(script: FontScript, choice: AppFontChoice) {
    when (script) {
      FontScript.ARABIC -> arabic = choice
      FontScript.URDU -> urdu = choice
      FontScript.SINDHI -> sindhi = choice
    }
  }
}

val Typography =
  Typography(
    displaySmall =
      TextStyle(
        fontFamily = AmiriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 46.sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = AmiriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 38.sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = NotoSindhiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 30.sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = NotoSindhiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 26.sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = NotoSindhiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 26.sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = NotoSindhiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = NotoSindhiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
      ),
    labelMedium =
      TextStyle(
        fontFamily = NotoSindhiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 18.sp,
      ),
  )
