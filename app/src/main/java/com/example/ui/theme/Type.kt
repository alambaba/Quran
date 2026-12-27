package com.example.ui.theme

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.material3.Typography
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import java.io.File

val AmiriFontFamily = FontFamily(Font(R.font.amiri, FontWeight.Normal))

val NotoSindhiFontFamily = FontFamily(Font(R.font.noto_sans_arabic, FontWeight.Normal))

val NotoUrduFontFamily = FontFamily(Font(R.font.noto_nastaliq_urdu, FontWeight.Normal))

/** Fonts the user can pick for each script in Settings. */
enum class AppFontChoice(val key: String, val label: String) {
  AMIRI("amiri", "امیري (نسخ)"),
  NASKH("naskh", "نوتو نسخ"),
  NASTALIQ("nastaliq", "نستعليق"),
  SYSTEM("system", "سسٽم فونٽ"),
  CUSTOM_ARABIC("custom_arabic", "اپلوڊ ٿيل (عربي)"),
  CUSTOM_URDU("custom_urdu", "اپلوڊ ٿيل (اردو)"),
  CUSTOM_SINDHI("custom_sindhi", "اپلوڊ ٿيل (سنڌي)"),
  CUSTOM_ENGLISH("custom_english", "اپلوڊ ٿيل (English)");

  /** False for an upload slot that has no font file yet. */
  val isAvailable: Boolean
    get() = !key.startsWith("custom_") || this in ReaderFontPrefs.customFamilies

  fun family(): FontFamily =
    when (this) {
      AMIRI -> AmiriFontFamily
      NASKH -> NotoSindhiFontFamily
      NASTALIQ -> NotoUrduFontFamily
      SYSTEM -> FontFamily.Default
      CUSTOM_ARABIC, CUSTOM_URDU, CUSTOM_SINDHI, CUSTOM_ENGLISH ->
        ReaderFontPrefs.customFamilies[this] ?: FontFamily.Default
    }

  companion object {
    fun fromKey(key: String?, default: AppFontChoice): AppFontChoice =
      entries.firstOrNull { it.key == key } ?: default
  }
}

enum class FontScript { ARABIC, URDU, SINDHI, ENGLISH;
  val customChoice: AppFontChoice
    get() =
      when (this) {
        ARABIC -> AppFontChoice.CUSTOM_ARABIC
        URDU -> AppFontChoice.CUSTOM_URDU
        SINDHI -> AppFontChoice.CUSTOM_SINDHI
        ENGLISH -> AppFontChoice.CUSTOM_ENGLISH
      }

  /** Fonts offered for this script. */
  fun choices(): List<AppFontChoice> {
    val builtIn =
      if (this == ENGLISH) listOf(AppFontChoice.SYSTEM, AppFontChoice.AMIRI)
      else listOf(AppFontChoice.AMIRI, AppFontChoice.NASKH, AppFontChoice.NASTALIQ, AppFontChoice.SYSTEM)
    return if (customChoice.isAvailable) builtIn + customChoice else builtIn
  }
}

/** Global snapshot-state holder so every reader recomposes when a font choice changes. */
object ReaderFontPrefs {
  var arabic by mutableStateOf(AppFontChoice.AMIRI)
  var urdu by mutableStateOf(AppFontChoice.NASTALIQ)
  var sindhi by mutableStateOf(AppFontChoice.NASKH)
  var english by mutableStateOf(AppFontChoice.SYSTEM)

  val customFamilies = mutableStateMapOf<AppFontChoice, FontFamily>()

  private fun fontDir(context: Context) = File(context.filesDir, "fonts").apply { mkdirs() }

  /** Loads fonts uploaded earlier. */
  fun loadCustom(context: Context) {
    FontScript.entries.forEach { script ->
      fontDir(context)
        .listFiles { f -> f.name.startsWith("${script.name}_") && f.name.endsWith(".font") }
        ?.maxByOrNull { it.name }
        ?.let { file ->
          runCatching { customFamilies[script.customChoice] = FontFamily(Font(file)) }
        }
    }
  }

  /** Copies a TTF/OTF file picked by the user into the app. Returns false if it is not a font. */
  fun importFont(context: Context, script: FontScript, uri: Uri): Boolean =
    runCatching {
        val dir = fontDir(context)
        val temp = File(dir, "import.tmp")
        context.contentResolver.openInputStream(uri)!!.use { input ->
          temp.outputStream().use { input.copyTo(it) }
        }
        val header = ByteArray(4)
        temp.inputStream().use { it.read(header) }
        val isFontHeader =
          header.contentEquals(byteArrayOf(0, 1, 0, 0)) ||
            String(header, Charsets.US_ASCII) in listOf("OTTO", "true")
        // Android gives back the default typeface (or throws) for a damaged file.
        if (!isFontHeader || Typeface.createFromFile(temp) == Typeface.DEFAULT) {
          temp.delete()
          return false
        }
        // A new name every time, so Compose does not reuse the previously cached font.
        val target = File(dir, "${script.name}_${System.currentTimeMillis()}.font")
        check(temp.renameTo(target))
        dir.listFiles { f -> f.name.startsWith("${script.name}_") && f != target }?.forEach { it.delete() }
        customFamilies[script.customChoice] = FontFamily(Font(target))
        true
      }
      .getOrDefault(false)

  fun get(script: FontScript): AppFontChoice =
    when (script) {
      FontScript.ARABIC -> arabic
      FontScript.URDU -> urdu
      FontScript.SINDHI -> sindhi
      FontScript.ENGLISH -> english
    }

  fun set(script: FontScript, choice: AppFontChoice) {
    when (script) {
      FontScript.ARABIC -> arabic = choice
      FontScript.URDU -> urdu = choice
      FontScript.SINDHI -> sindhi = choice
      FontScript.ENGLISH -> english = choice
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
