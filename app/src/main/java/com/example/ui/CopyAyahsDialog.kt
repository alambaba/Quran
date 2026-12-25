package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SindhiDiacriticHelper
import com.example.model.AyahItem
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage

private enum class CopyScope { ONE, RANGE, SURAH }

private enum class CopyContent { BOTH, TRANSLATION, ARABIC }

private fun translationOf(ayah: AyahItem, lang: TranslationLanguage): String =
  when (lang) {
    TranslationLanguage.URDU -> ayah.urduText.orEmpty()
    TranslationLanguage.ENGLISH -> ayah.englishText.orEmpty()
    else ->
      ayah.sindhiText
        ?.takeIf { it.isNotBlank() }
        ?.let { SindhiDiacriticHelper.enrichSindhiWithDiacritics(it, forSpeech = false) }
        .orEmpty()
  }.trim()

private fun buildCopyText(
  surah: SurahInfo,
  ayahs: List<AyahItem>,
  content: CopyContent,
  lang: TranslationLanguage,
): String {
  if (ayahs.isEmpty()) return ""
  val first = ayahs.first().numberInSurah
  val last = ayahs.last().numberInSurah
  return buildString {
    if (ayahs.size > 1) append("سورة ${surah.nameArabic}\n\n")
    ayahs.forEach { ayah ->
      if (content != CopyContent.TRANSLATION) append("${ayah.arabicText} ﴿${ayah.numberInSurah}﴾\n")
      if (content != CopyContent.ARABIC) {
        val t = translationOf(ayah, lang)
        if (t.isNotBlank()) {
          if (content == CopyContent.TRANSLATION && ayahs.size > 1) append("${ayah.numberInSurah}. ")
          append(t).append('\n')
        }
      }
      append('\n')
    }
    append(
      if (first == last) "(${surah.nameArabic} : $first)"
      else "(${surah.nameArabic} : $first–$last)"
    )
  }.trim()
}

/** Copy / share one ayah, a range of ayahs or the whole surah, with Arabic and/or translation. */
@Composable
fun CopyAyahsDialog(
  surah: SurahInfo,
  ayahs: List<AyahItem>,
  startAyahNumber: Int,
  defaultLanguage: TranslationLanguage,
  onCopy: (String, Int) -> Unit,
  onShare: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var scope by remember { mutableStateOf(CopyScope.ONE) }
  var content by remember { mutableStateOf(CopyContent.BOTH) }
  var lang by remember {
    mutableStateOf(
      if (defaultLanguage == TranslationLanguage.URDU || defaultLanguage == TranslationLanguage.ENGLISH)
        defaultLanguage
      else TranslationLanguage.SINDHI
    )
  }
  var fromText by remember { mutableStateOf(startAyahNumber.toString()) }
  var toText by remember { mutableStateOf(startAyahNumber.toString()) }

  fun selected(): List<AyahItem> {
    val max = ayahs.maxOfOrNull { it.numberInSurah } ?: 1
    return when (scope) {
      CopyScope.ONE -> ayahs.filter { it.numberInSurah == startAyahNumber }
      CopyScope.SURAH -> ayahs
      CopyScope.RANGE -> {
        val a = (fromText.toIntOrNull() ?: 1).coerceIn(1, max)
        val b = (toText.toIntOrNull() ?: a).coerceIn(1, max)
        val lo = minOf(a, b)
        val hi = maxOf(a, b)
        ayahs.filter { it.numberInSurah in lo..hi }
      }
    }
  }

  @Composable
  fun Choice(label: String, isSelected: Boolean, tag: String, onClick: () -> Unit) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag(tag),
    ) {
      RadioButton(selected = isSelected, onClick = onClick)
      Text(label, fontSize = 15.sp)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ڪاپي / شيئر ڪريو", fontSize = 18.sp) },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text("ڪيترو", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Choice("هي آيت ($startAyahNumber)", scope == CopyScope.ONE, "copy_scope_one") { scope = CopyScope.ONE }
        Choice("آيتن جو سلسلو", scope == CopyScope.RANGE, "copy_scope_range") { scope = CopyScope.RANGE }
        if (scope == CopyScope.RANGE) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = fromText,
              onValueChange = { fromText = it.filter(Char::isDigit).take(3) },
              label = { Text("کان") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("copy_from"),
            )
            OutlinedTextField(
              value = toText,
              onValueChange = { toText = it.filter(Char::isDigit).take(3) },
              label = { Text("تائين") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("copy_to"),
            )
          }
        }
        Choice("پوري سورة (${ayahs.size} آيتون)", scope == CopyScope.SURAH, "copy_scope_surah") { scope = CopyScope.SURAH }

        Text("ڇا ڇا", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
        Choice("عربي + ترجمو", content == CopyContent.BOTH, "copy_content_both") { content = CopyContent.BOTH }
        Choice("رڳو ترجمو", content == CopyContent.TRANSLATION, "copy_content_tr") { content = CopyContent.TRANSLATION }
        Choice("رڳو عربي", content == CopyContent.ARABIC, "copy_content_ar") { content = CopyContent.ARABIC }

        if (content != CopyContent.ARABIC) {
          Text("ترجمي جي ٻولي", fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
          Choice("سنڌي", lang == TranslationLanguage.SINDHI, "copy_lang_sd") { lang = TranslationLanguage.SINDHI }
          Choice("اردو", lang == TranslationLanguage.URDU, "copy_lang_ur") { lang = TranslationLanguage.URDU }
          Choice("English", lang == TranslationLanguage.ENGLISH, "copy_lang_en") { lang = TranslationLanguage.ENGLISH }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val list = selected()
          onCopy(buildCopyText(surah, list, content, lang), list.size)
          onDismiss()
        },
        modifier = Modifier.testTag("copy_confirm"),
      ) {
        Text("ڪاپي")
      }
    },
    dismissButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(
          onClick = {
            onShare(buildCopyText(surah, selected(), content, lang))
            onDismiss()
          },
          modifier = Modifier.testTag("copy_share"),
        ) {
          Text("شيئر")
        }
        TextButton(onClick = onDismiss) { Text("بند") }
      }
    },
  )
}
