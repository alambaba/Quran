package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WordAlignmentHelper
import com.example.model.AyahItem
import com.example.model.AyahWordItem
import com.example.model.PlaybackPhase
import com.example.model.ReaderDisplayMode
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.NotoSindhiFontFamily
import com.example.ui.theme.NotoUrduFontFamily
import kotlinx.coroutines.delay

internal fun buildUnderlinedWordsText(text: String, enabled: Boolean): AnnotatedString {
  if (!enabled) return AnnotatedString(text)
  return buildAnnotatedString {
    var index = 0
    while (index < text.length) {
      if (text[index].isWhitespace()) {
        val start = index
        while (index < text.length && text[index].isWhitespace()) index++
        append(text.substring(start, index))
      } else {
        val start = index
        while (index < text.length && !text[index].isWhitespace()) index++
        withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
          append(text.substring(start, index))
        }
      }
    }
  }
}

private data class FittedWordTypography(
  val arabicSp: Float,
  val translationSp: Float,
  val bismillahSp: Float,
  val sentenceSp: Float,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SingleAyahWordBody(
  ayah: AyahItem,
  surahNumber: Int,
  isFirstPage: Boolean,
  displayMode: ReaderDisplayMode,
  effectiveTranslationLang: TranslationLanguage,
  autoFitFontEnabled: Boolean,
  underlineWordsEnabled: Boolean,
  wordNumberingEnabled: Boolean,
  manualFontSizeSp: Int,
  pageScrollState: ScrollState,
  isCurrentAyahPlaying: Boolean = false,
  playbackPositionMs: Long = 0L,
  playbackDurationMs: Long = 0L,
  playbackPhase: PlaybackPhase = PlaybackPhase.ARABIC,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()
  var selectedWordPosition by remember(ayah.numberInSurah, surahNumber) { mutableStateOf<Int?>(null) }
  var ttsTickWordPosition by remember(ayah.numberInSurah, surahNumber) { mutableIntStateOf(0) }

  val wordPairs =
    remember(
      ayah.numberInSurah,
      ayah.arabicText,
      ayah.sindhiText,
      ayah.urduText,
      ayah.englishText,
      ayah.words,
    ) {
      ayah.words.ifEmpty {
        WordAlignmentHelper.buildAyahWords(
          arabicText = ayah.arabicText,
          urduText = ayah.urduText,
          sindhiText = ayah.sindhiText,
          remoteWords = emptyList(),
          englishText = ayah.englishText,
        )
      }
    }

  LaunchedEffect(ayah.numberInSurah, surahNumber, isCurrentAyahPlaying, playbackPhase, wordNumberingEnabled, wordPairs.size) {
    if (!wordNumberingEnabled || !isCurrentAyahPlaying || wordPairs.isEmpty()) {
      ttsTickWordPosition = 0
      return@LaunchedEffect
    }
    if (playbackDurationMs <= 0L) {
      var step = 1
      while (step <= wordPairs.size) {
        ttsTickWordPosition = step
        delay(650L)
        step++
      }
    }
  }

  val liveWordPosition: Int? =
    if (wordNumberingEnabled && isCurrentAyahPlaying && wordPairs.isNotEmpty()) {
      if (playbackDurationMs > 0L) {
        val ratio = (playbackPositionMs.toDouble() / playbackDurationMs.toDouble()).coerceIn(0.0, 0.9999)
        (ratio * wordPairs.size).toInt().coerceIn(0, wordPairs.lastIndex) + 1
      } else {
        ttsTickWordPosition.takeIf { it in 1..wordPairs.size }
      }
    } else {
      null
    }

  val activeWordPosition: Int? = selectedWordPosition ?: liveWordPosition

  val translationString =
    when (effectiveTranslationLang) {
      TranslationLanguage.URDU ->
        ayah.urduText?.takeIf { it.isNotBlank() } ?: "اردو ترجمہ دستیاب نہیں"
      TranslationLanguage.ENGLISH ->
        ayah.englishText?.takeIf { it.isNotBlank() } ?: "English translation not available"
      TranslationLanguage.SINDHI,
      TranslationLanguage.NONE ->
        ayah.sindhiText?.takeIf { it.isNotBlank() } ?: "سنڌي ترجمو دستياب نه ٿي سگهيو"
    }

  val translationFamily =
    when (effectiveTranslationLang) {
      TranslationLanguage.URDU -> NotoUrduFontFamily
      TranslationLanguage.ENGLISH -> FontFamily.SansSerif
      TranslationLanguage.SINDHI,
      TranslationLanguage.NONE -> NotoSindhiFontFamily
    }
  val translationLineHeightFactor =
    when (effectiveTranslationLang) {
      TranslationLanguage.URDU -> 1.50f
      TranslationLanguage.ENGLISH -> 1.38f
      TranslationLanguage.SINDHI,
      TranslationLanguage.NONE -> 1.38f
    }
  val translationDirection =
    if (effectiveTranslationLang == TranslationLanguage.ENGLISH) TextDirection.Ltr
    else TextDirection.Rtl

  val showBismillah =
    isFirstPage && surahNumber != 9 && displayMode != ReaderDisplayMode.TRANSLATION_ONLY
  val showArabic = displayMode != ReaderDisplayMode.TRANSLATION_ONLY
  val showTranslation = displayMode != ReaderDisplayMode.ARABIC_ONLY

  val styledArabicParagraph =
    remember(ayah.arabicText, ayah.numberInSurah, underlineWordsEnabled, wordNumberingEnabled) {
      buildUnderlinedWordsText(
        "${ayah.arabicText}  ﴿${ayah.numberInSurah}﴾",
        underlineWordsEnabled && wordNumberingEnabled,
      )
    }
  val styledTranslationParagraph =
    remember(translationString, underlineWordsEnabled, wordNumberingEnabled) {
      buildUnderlinedWordsText(
        translationString,
        underlineWordsEnabled && wordNumberingEnabled,
      )
    }

  BoxWithConstraints(
    modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    val density = LocalDensity.current
    val availWidthPx = constraints.maxWidth.coerceAtLeast(100)
    val availHeightPx = constraints.maxHeight.coerceAtLeast(100)

    val fitted =
      remember(
        ayah.numberInSurah,
        wordPairs,
        styledArabicParagraph,
        styledTranslationParagraph,
        displayMode,
        effectiveTranslationLang,
        showBismillah,
        wordNumberingEnabled,
        availWidthPx,
        availHeightPx,
        manualFontSizeSp,
        autoFitFontEnabled,
      ) {
        computeFittedTypography(
          textMeasurer = textMeasurer,
          density = density,
          availWidthPx = availWidthPx,
          availHeightPx = availHeightPx,
          autoFitFontEnabled = autoFitFontEnabled,
          manualFontSizeSp = manualFontSizeSp,
          wordNumberingEnabled = wordNumberingEnabled,
          showBismillah = showBismillah,
          showArabic = showArabic,
          showTranslation = showTranslation,
          displayMode = displayMode,
          effectiveTranslationLang = effectiveTranslationLang,
          translationFamily = translationFamily,
          translationLineHeightFactor = translationLineHeightFactor,
          wordPairs = wordPairs,
          styledArabicParagraph = styledArabicParagraph,
          styledTranslationParagraph = styledTranslationParagraph,
        )
      }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = maxHeight)
          .verticalScroll(pageScrollState),
      verticalArrangement = Arrangement.SpaceEvenly,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (showBismillah) {
        Text(
          text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
          fontFamily = AmiriFontFamily,
          fontSize = fitted.bismillahSp.sp,
          lineHeight = (fitted.bismillahSp * 1.40f).sp,
          color = MaterialTheme.colorScheme.secondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        )
      }

      if (showArabic) {
        if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
          FlowRow(
            modifier = Modifier.fillMaxWidth().testTag("numbered_arabic_words_flow"),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            wordPairs.forEach { word ->
              val isSelected = activeWordPosition == word.position
              NumberedWordToken(
                position = word.position,
                wordText = word.arabicWord,
                fontFamily = AmiriFontFamily,
                fontSizeSp = fitted.arabicSp,
                lineHeightFactor = 1.38f,
                underlined = underlineWordsEnabled,
                isSelected = isSelected,
                isArabic = true,
                onClick = {
                  selectedWordPosition =
                    if (selectedWordPosition == word.position) null else word.position
                },
                modifier = Modifier.testTag("arabic_word_${ayah.numberInSurah}_${word.position}"),
              )
            }
            // End-of-Ayah Ornament Marker
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = CircleShape,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
              modifier = Modifier.align(Alignment.CenterVertically),
            ) {
              Text(
                text = "﴿${ayah.numberInSurah}﴾",
                fontFamily = AmiriFontFamily,
                fontSize = (fitted.arabicSp * 0.72f).coerceIn(14f, 26f).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
              )
            }
          }
        } else {
          Text(
            text = styledArabicParagraph,
            fontFamily = AmiriFontFamily,
            fontSize = fitted.arabicSp.sp,
            lineHeight = (fitted.arabicSp * 1.48f).sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      // Interactive & Live Tilawat Matched Word Pair Spotlight
      val highlightedWord =
        if (wordNumberingEnabled) {
          wordPairs.firstOrNull { it.position == activeWordPosition }
        } else {
          null
        }
      AnimatedVisibility(
        visible = highlightedWord != null,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        if (highlightedWord != null) {
          val selectedMeaning =
            wordMeaningForLanguage(highlightedWord, effectiveTranslationLang)
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
            modifier =
              Modifier.fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("selected_word_spotlight"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
              ) {
                Text(
                  text = highlightedWord.position.toString(),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
              Spacer(Modifier.width(8.dp))
              Text(
                text = highlightedWord.arabicWord,
                fontFamily = AmiriFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "  =  ",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
              )
              Text(
                text = selectedMeaning,
                fontFamily = translationFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

      if (showTranslation) {
        if (displayMode == ReaderDisplayMode.BOTH) {
          HorizontalDivider(
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(vertical = 6.dp),
          )
        }

        if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
          FlowRow(
            modifier = Modifier.fillMaxWidth().testTag("numbered_translation_words_flow"),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            wordPairs.forEach { word ->
              val isSelected = activeWordPosition == word.position
              val meaning = wordMeaningForLanguage(word, effectiveTranslationLang)
              NumberedWordToken(
                position = word.position,
                wordText = meaning,
                fontFamily = translationFamily,
                fontSizeSp = fitted.translationSp,
                lineHeightFactor = translationLineHeightFactor,
                underlined = underlineWordsEnabled,
                isSelected = isSelected,
                isArabic = false,
                onClick = {
                  selectedWordPosition =
                    if (selectedWordPosition == word.position) null else word.position
                },
                modifier =
                  Modifier.testTag("translation_word_${ayah.numberInSurah}_${word.position}"),
              )
            }
          }

          // Full flowing Ayah translation below the numbered word pairs for smooth sentence context
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
          ) {
            Text(
              text = styledTranslationParagraph,
              style = TextStyle(textDirection = translationDirection),
              fontFamily = translationFamily,
              fontSize = fitted.sentenceSp.sp,
              lineHeight = (fitted.sentenceSp * translationLineHeightFactor).sp,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            )
          }
        } else {
          Text(
            text = styledTranslationParagraph,
            style = TextStyle(textDirection = translationDirection),
            fontFamily = translationFamily,
            fontSize = fitted.translationSp.sp,
            lineHeight = (fitted.translationSp * translationLineHeightFactor).sp,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
private fun NumberedWordToken(
  position: Int,
  wordText: String,
  fontFamily: FontFamily,
  fontSizeSp: Float,
  lineHeightFactor: Float,
  underlined: Boolean,
  isSelected: Boolean,
  isArabic: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerColor =
    when {
      isSelected -> MaterialTheme.colorScheme.secondaryContainer
      isArabic -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
      else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
    }
  val borderStroke =
    if (isSelected) {
      BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
      BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    }

  Surface(
    color = containerColor,
    shape = RoundedCornerShape(12.dp),
    border = borderStroke,
    modifier =
      modifier
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
      if (isArabic) {
        Text(
          text = wordText,
          fontFamily = fontFamily,
          fontSize = fontSizeSp.sp,
          lineHeight = (fontSizeSp * lineHeightFactor).sp,
          textDecoration = if (underlined) TextDecoration.Underline else TextDecoration.None,
          color =
            if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Center,
        )
        NumberBadgePill(position = position, isSelected = isSelected)
      } else {
        NumberBadgePill(position = position, isSelected = isSelected)
        Text(
          text = wordText,
          fontFamily = fontFamily,
          fontSize = fontSizeSp.sp,
          lineHeight = (fontSizeSp * lineHeightFactor).sp,
          textDecoration = if (underlined) TextDecoration.Underline else TextDecoration.None,
          color =
            if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.primary,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun NumberBadgePill(position: Int, isSelected: Boolean) {
  Surface(
    color =
      if (isSelected) MaterialTheme.colorScheme.primary
      else MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
    shape = RoundedCornerShape(8.dp),
  ) {
    Text(
      text = position.toString(),
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      color =
        if (isSelected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSecondaryContainer,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
    )
  }
}

private fun wordMeaningForLanguage(
  word: AyahWordItem,
  language: TranslationLanguage,
): String {
  return when (language) {
    TranslationLanguage.URDU ->
      word.urduTranslation?.takeIf { it.isNotBlank() }
        ?: word.sindhiTranslation?.takeIf { it.isNotBlank() }
        ?: word.englishTranslation?.takeIf { it.isNotBlank() }
        ?: word.arabicWord
    TranslationLanguage.ENGLISH ->
      word.englishTranslation?.takeIf { it.isNotBlank() }
        ?: word.urduTranslation?.takeIf { it.isNotBlank() }
        ?: word.sindhiTranslation?.takeIf { it.isNotBlank() }
        ?: word.arabicWord
    TranslationLanguage.SINDHI,
    TranslationLanguage.NONE ->
      word.sindhiTranslation?.takeIf { it.isNotBlank() }
        ?: word.urduTranslation?.takeIf { it.isNotBlank() }
        ?: word.englishTranslation?.takeIf { it.isNotBlank() }
        ?: word.arabicWord
  }
}

private fun computeFittedTypography(
  textMeasurer: TextMeasurer,
  density: androidx.compose.ui.unit.Density,
  availWidthPx: Int,
  availHeightPx: Int,
  autoFitFontEnabled: Boolean,
  manualFontSizeSp: Int,
  wordNumberingEnabled: Boolean,
  showBismillah: Boolean,
  showArabic: Boolean,
  showTranslation: Boolean,
  displayMode: ReaderDisplayMode,
  effectiveTranslationLang: TranslationLanguage,
  translationFamily: FontFamily,
  translationLineHeightFactor: Float,
  wordPairs: List<AyahWordItem>,
  styledArabicParagraph: AnnotatedString,
  styledTranslationParagraph: AnnotatedString,
): FittedWordTypography {
  if (!autoFitFontEnabled) {
    val manualAr = manualFontSizeSp.toFloat()
    val manualTr =
      if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY) {
        (manualAr * 0.80f).coerceIn(16f, 38f)
      } else {
        (manualAr * 0.56f).coerceIn(14f, 26f)
      }
    val manualBis = (manualAr.coerceAtLeast(22f) * 0.78f)
    val manualSentence = (manualTr * 0.90f).coerceIn(14f, 24f)
    return FittedWordTypography(
      arabicSp = manualAr,
      translationSp = manualTr,
      bismillahSp = manualBis,
      sentenceSp = manualSentence,
    )
  }

  val extraGapPx =
    with(density) {
      (if (displayMode == ReaderDisplayMode.BOTH) 28.dp.roundToPx() else 10.dp.roundToPx()) +
        (if (showBismillah) 10.dp.roundToPx() else 0) +
        (if (wordNumberingEnabled && showTranslation) 22.dp.roundToPx() else 0)
    }
  val chipHorizPadPx = with(density) { 18.dp.roundToPx() }
  val chipVertPadPx = with(density) { 26.dp.roundToPx() }
  val chipGapPx = with(density) { 8.dp.roundToPx() }
  val targetMaxHeightPx = (availHeightPx * 0.94f).toInt()

  fun estimateFlowHeightPx(
    texts: List<String>,
    fontFamily: FontFamily,
    fontSp: Float,
    lineHeightFactor: Float,
  ): Pair<Int, Boolean> {
    if (texts.isEmpty()) return 0 to false
    var currentLineW = 0
    var currentLineH = 0
    var totalH = 0
    var overflowW = false

    val style =
      TextStyle(
        fontFamily = fontFamily,
        fontSize = fontSp.sp,
        lineHeight = (fontSp * lineHeightFactor).sp,
      )
    texts.forEach { txt ->
      val measured =
        textMeasurer.measure(
          text = AnnotatedString(txt),
          style = style,
          constraints = Constraints(maxWidth = (availWidthPx - chipHorizPadPx).coerceAtLeast(40)),
        )
      if (measured.didOverflowWidth) overflowW = true
      val itemW = (measured.size.width + chipHorizPadPx).coerceAtMost(availWidthPx)
      val itemH = measured.size.height + chipVertPadPx
      if (currentLineW == 0) {
        currentLineW = itemW
        currentLineH = itemH
      } else if (currentLineW + chipGapPx + itemW <= availWidthPx) {
        currentLineW += chipGapPx + itemW
        currentLineH = maxOf(currentLineH, itemH)
      } else {
        totalH += currentLineH + chipGapPx
        currentLineW = itemW
        currentLineH = itemH
      }
    }
    totalH += currentLineH
    return totalH to overflowW
  }

  fun measureTotalHeight(candSp: Float): Pair<Int, Boolean> {
    var totalH = extraGapPx
    var overflowW = false

    if (showBismillah) {
      val bisSp = (candSp * 0.62f).coerceIn(16f, 34f)
      val bisLayout =
        textMeasurer.measure(
          text = AnnotatedString("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"),
          style =
            TextStyle(
              fontFamily = AmiriFontFamily,
              fontSize = bisSp.sp,
              lineHeight = (bisSp * 1.40f).sp,
              textAlign = TextAlign.Center,
            ),
          constraints = Constraints(maxWidth = availWidthPx),
        )
      totalH += bisLayout.size.height
      if (bisLayout.didOverflowWidth) overflowW = true
    }

    if (showArabic) {
      if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
        val (arH, arOver) =
          estimateFlowHeightPx(
            texts = wordPairs.map { it.arabicWord },
            fontFamily = AmiriFontFamily,
            fontSp = candSp,
            lineHeightFactor = 1.38f,
          )
        totalH += arH
        if (arOver) overflowW = true
      } else {
        val arLayout =
          textMeasurer.measure(
            text = styledArabicParagraph,
            style =
              TextStyle(
                fontFamily = AmiriFontFamily,
                fontSize = candSp.sp,
                lineHeight = (candSp * 1.48f).sp,
                textAlign = TextAlign.Center,
              ),
            constraints = Constraints(maxWidth = availWidthPx),
          )
        totalH += arLayout.size.height
        if (arLayout.didOverflowWidth) overflowW = true
      }
    }

    if (showTranslation) {
      val trSp =
        if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY) {
          candSp.coerceAtMost(36f)
        } else {
          (candSp * 0.56f).coerceIn(13f, 26f)
        }
      if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
        val (trH, trOver) =
          estimateFlowHeightPx(
            texts = wordPairs.map { wordMeaningForLanguage(it, effectiveTranslationLang) },
            fontFamily = translationFamily,
            fontSp = trSp,
            lineHeightFactor = translationLineHeightFactor,
          )
        totalH += trH
        if (trOver) overflowW = true

        val sentenceSp = (trSp * 0.90f).coerceIn(13f, 22f)
        val sentenceLayout =
          textMeasurer.measure(
            text = styledTranslationParagraph,
            style =
              TextStyle(
                fontFamily = translationFamily,
                fontSize = sentenceSp.sp,
                lineHeight = (sentenceSp * translationLineHeightFactor).sp,
                textAlign = TextAlign.Center,
              ),
            constraints = Constraints(maxWidth = (availWidthPx - chipHorizPadPx).coerceAtLeast(60)),
          )
        totalH += sentenceLayout.size.height
      } else {
        val trLayout =
          textMeasurer.measure(
            text = styledTranslationParagraph,
            style =
              TextStyle(
                fontFamily = translationFamily,
                fontSize = trSp.sp,
                lineHeight = (trSp * translationLineHeightFactor).sp,
                textAlign = TextAlign.Center,
              ),
            constraints = Constraints(maxWidth = availWidthPx),
          )
        totalH += trLayout.size.height
        if (trLayout.didOverflowWidth) overflowW = true
      }
    }

    return totalH to overflowW
  }

  var low = 14f
  var high = if (wordNumberingEnabled) 64f else 84f
  var best = 14f
  repeat(11) {
    val mid = (low + high) / 2f
    val (h, overflowW) = measureTotalHeight(mid)
    if (!overflowW && h <= targetMaxHeightPx) {
      best = mid
      low = mid
    } else {
      high = mid
    }
  }

  val finalAr = best.coerceIn(14f, 68f)
  val finalTr =
    if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY) {
      finalAr.coerceIn(14f, 36f)
    } else {
      (finalAr * 0.56f).coerceIn(13f, 26f)
    }
  val finalBis = (finalAr * 0.62f).coerceIn(16f, 34f)
  val finalSentence = (finalTr * 0.90f).coerceIn(13f, 22f)
  return FittedWordTypography(
    arabicSp = finalAr,
    translationSp = finalTr,
    bismillahSp = finalBis,
    sentenceSp = finalSentence,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AyahDetailsBottomSheet(
  surah: SurahInfo,
  ayah: AyahItem,
  underlineWordsEnabled: Boolean,
  onCopyAyah: (AyahItem) -> Unit,
  onPlayFromAyah: (Int) -> Unit,
  onResumePlayback: () -> Unit,
  onAskGeminiAboutAyah: (AyahItem) -> Unit = {},
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val wordPairs =
    remember(
      ayah.numberInSurah,
      ayah.arabicText,
      ayah.sindhiText,
      ayah.urduText,
      ayah.englishText,
      ayah.words,
    ) {
      ayah.words.ifEmpty {
        WordAlignmentHelper.buildAyahWords(
          arabicText = ayah.arabicText,
          urduText = ayah.urduText,
          sindhiText = ayah.sindhiText,
          remoteWords = emptyList(),
          englishText = ayah.englishText,
        )
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${surah.nameArabic} — آيت نمبر ${ayah.numberInSurah}",
            fontFamily = AmiriFontFamily,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "${surah.revelationPlaceSindhi} • تلاوت روڪيل آهي",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = { onCopyAyah(ayah) },
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = "ڪاپي ڪريو",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
          }
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (ayah.juz > 0) DetailMetaChip("پارو: ${ayah.juz}")
        if (ayah.page > 0) DetailMetaChip("صفحو: ${ayah.page}")
        if (ayah.ruku > 0) DetailMetaChip("رڪوع: ${ayah.ruku}")
        if (ayah.manzil > 0) DetailMetaChip("منزل: ${ayah.manzil}")
        DetailMetaChip("مجموعي آيت: ${ayah.globalNumber}")
      }

      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "عربي متن",
            style = MaterialTheme.typography.labelLarge,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text =
              buildUnderlinedWordsText(
                "${ayah.arabicText} ﴿${ayah.numberInSurah}﴾",
                underlineWordsEnabled,
              ),
            fontFamily = AmiriFontFamily,
            fontSize = 26.sp,
            lineHeight = 42.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          Text(
            text = "سنڌي ترجمو",
            style = MaterialTheme.typography.labelLarge,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text =
              buildUnderlinedWordsText(
                ayah.sindhiText?.takeIf { it.isNotBlank() } ?: "سنڌي ترجمو دستياب ناهي",
                underlineWordsEnabled,
              ),
            fontFamily = NotoSindhiFontFamily,
            fontSize = 18.sp,
            lineHeight = 28.sp,
            color = MaterialTheme.colorScheme.primary,
          )

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)
          Text(
            text = "اردو ترجمہ",
            style = MaterialTheme.typography.labelLarge,
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text =
              buildUnderlinedWordsText(
                ayah.urduText?.takeIf { it.isNotBlank() } ?: "اردو ترجمہ دستیاب نہیں",
                underlineWordsEnabled,
              ),
            fontFamily = NotoUrduFontFamily,
            fontSize = 18.sp,
            lineHeight = 32.sp,
            color = MaterialTheme.colorScheme.onSurface,
          )

          if (!ayah.englishText.isNullOrBlank()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Text(
              text = "English Translation",
              style = MaterialTheme.typography.labelLarge,
              fontSize = 15.sp,
              color = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text = ayah.englishText,
              style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
              fontSize = 16.sp,
              lineHeight = 24.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      if (wordPairs.isNotEmpty()) {
        Text(
          text = "لفظ به لفظ نمبر (عربي • سنڌي • اردو • English)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          wordPairs.forEach { word ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                NumberBadgePill(position = word.position, isSelected = true)
                Text(
                  text = word.arabicWord,
                  fontFamily = AmiriFontFamily,
                  fontSize = 20.sp,
                  textDecoration =
                    if (underlineWordsEnabled) TextDecoration.Underline else TextDecoration.None,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Column(modifier = Modifier.weight(1f)) {
                  word.sindhiTranslation?.takeIf { it.isNotBlank() }?.let { sd ->
                    Text(
                      text = "سنڌي: $sd",
                      fontFamily = NotoSindhiFontFamily,
                      fontSize = 14.sp,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  word.urduTranslation?.takeIf { it.isNotBlank() }?.let { ur ->
                    Text(
                      text = "اردو: $ur",
                      fontFamily = NotoUrduFontFamily,
                      fontSize = 14.sp,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  word.englishTranslation?.takeIf { it.isNotBlank() }?.let { en ->
                    Text(
                      text = "EN: $en",
                      style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                      color = MaterialTheme.colorScheme.secondary,
                    )
                  }
                }
              }
            }
          }
        }
      }

      FilledTonalButton(
        onClick = {
          onDismiss()
          onAskGeminiAboutAyah(ayah)
        },
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minWidth = 48.dp, minHeight = 50.dp)
            .testTag("ayah_details_ask_gemini_button"),
      ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text("Gemini AI کان آيت جو تفسير پڇو", fontSize = 15.sp, fontWeight = FontWeight.Bold)
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = {
            onDismiss()
            onPlayFromAyah(ayah.numberInSurah)
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("هتان تلاوت هلايو", fontSize = 15.sp)
        }
        FilledTonalButton(
          onClick = {
            onDismiss()
            onResumePlayback()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
          Text("جاري رکو", fontSize = 15.sp)
        }
      }
    }
  }
}

@Composable
private fun DetailMetaChip(label: String) {
  AssistChip(
    onClick = {},
    enabled = false,
    label = {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    },
    colors =
      AssistChipDefaults.assistChipColors(
        disabledContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        disabledLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  )
}
