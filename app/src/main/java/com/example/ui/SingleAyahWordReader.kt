package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalLayoutDirection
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SindhiDiacriticHelper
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
import com.example.ui.theme.wordHighlighterForPosition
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
  isImmersiveFullScreen: Boolean = false,
  onFullScreenTouch: (() -> Unit)? = null,
  onLongPressReturnCurrent: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val textMeasurer = rememberTextMeasurer()
  var selectedWordPosition by remember(ayah.numberInSurah, surahNumber) { mutableStateOf<Int?>(null) }
  var ttsTickWordPosition by remember(ayah.numberInSurah, surahNumber) { mutableIntStateOf(0) }

  val wordPairs =
    remember(
      surahNumber,
      ayah.numberInSurah,
      ayah.globalNumber,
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

  LaunchedEffect(
    ayah.numberInSurah,
    surahNumber,
    isCurrentAyahPlaying,
    playbackPhase,
    playbackDurationMs,
    wordNumberingEnabled,
    wordPairs.size,
  ) {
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
    } else {
      ttsTickWordPosition = 0
    }
  }

  val weightedWordEndFractions =
    remember(wordPairs, playbackPhase, effectiveTranslationLang) {
      if (wordPairs.isEmpty()) {
        DoubleArray(0)
      } else {
        val weights = DoubleArray(wordPairs.size)
        var total = 0.0
        wordPairs.forEachIndexed { idx, w ->
          val text =
            if (playbackPhase == PlaybackPhase.TRANSLATION) {
              when (effectiveTranslationLang) {
                TranslationLanguage.URDU -> w.urduTranslation
                TranslationLanguage.ENGLISH -> w.englishTranslation
                TranslationLanguage.SINDHI,
                TranslationLanguage.NONE -> w.sindhiTranslation
              }?.takeIf { it.isNotBlank() } ?: w.arabicWord
            } else {
              w.arabicWord
            }
          var charWeight = 0.0
          for (ch in text) {
            charWeight +=
              when {
                ch.isWhitespace() -> 0.25
                ch == '\u0651' || ch == '\u0653' || ch == '\u0670' -> 1.5
                ch == '\u0627' || ch == '\u0648' || ch == '\u064A' || ch == '\u0649' -> 1.2
                else -> 1.0
              }
          }
          val itemWeight = (charWeight + 2.0).coerceAtLeast(3.0)
          weights[idx] = itemWeight
          total += itemWeight
        }
        val cumulative = DoubleArray(wordPairs.size)
        var running = 0.0
        for (i in weights.indices) {
          running += weights[i]
          cumulative[i] = (running / total.coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
        }
        cumulative[cumulative.lastIndex] = 1.0
        cumulative
      }
    }

  val liveWordPosition: Int? =
    if (wordNumberingEnabled && isCurrentAyahPlaying && wordPairs.isNotEmpty()) {
      if (playbackDurationMs > 0L && weightedWordEndFractions.size == wordPairs.size) {
        val rawRatio = (playbackPositionMs.toDouble() / playbackDurationMs.toDouble()).coerceIn(0.0, 1.0)
        val speechProgress = ((rawRatio - 0.04) / (0.95 - 0.04)).coerceIn(0.0, 0.9999)
        var matchedIdx = wordPairs.lastIndex
        for (i in weightedWordEndFractions.indices) {
          if (speechProgress < weightedWordEndFractions[i]) {
            matchedIdx = i
            break
          }
        }
        matchedIdx + 1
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
        remember(ayah.sindhiText) {
          ayah.sindhiText
            ?.takeIf { it.isNotBlank() }
            ?.let { SindhiDiacriticHelper.enrichSindhiWithDiacritics(it, forSpeech = false) }
            ?: "سنڌي ترجمو دستياب نه ٿي سگهيو"
        }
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
      TranslationLanguage.URDU -> 1.65f
      TranslationLanguage.ENGLISH -> 1.38f
      TranslationLanguage.SINDHI,
      TranslationLanguage.NONE -> 1.62f
    }
  val translationDirection =
    if (effectiveTranslationLang == TranslationLanguage.ENGLISH) TextDirection.Ltr
    else TextDirection.Rtl
  val translationLayoutDirection =
    if (effectiveTranslationLang == TranslationLanguage.ENGLISH) LayoutDirection.Ltr
    else LayoutDirection.Rtl

  val showBismillah =
    isFirstPage && surahNumber != 1 && surahNumber != 9 && displayMode != ReaderDisplayMode.TRANSLATION_ONLY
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
        surahNumber,
        ayah.numberInSurah,
        ayah.globalNumber,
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
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
              modifier = Modifier.fillMaxWidth().testTag("numbered_arabic_words_flow"),
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              wordPairs.forEach { word ->
                val isSelected = activeWordPosition == word.position
                HighlightedWordToken(
                  position = word.position,
                  wordText = word.arabicWord,
                  fontFamily = AmiriFontFamily,
                  fontSizeSp = fitted.arabicSp,
                  lineHeightFactor = 1.38f,
                  textDirection = TextDirection.Rtl,
                  underlined = underlineWordsEnabled,
                  isSelected = isSelected,
                  onClick = {
                    selectedWordPosition =
                      if (selectedWordPosition == word.position) null else word.position
                  },
                  onLongClick = onLongPressReturnCurrent,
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
          }
        } else {
          Text(
            text = styledArabicParagraph,
            style = TextStyle(textDirection = TextDirection.Rtl),
            fontFamily = AmiriFontFamily,
            fontSize = fitted.arabicSp.sp,
            lineHeight = (fitted.arabicSp * 1.48f).sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      // Interactive & Live Tilawat Highlighted Word Pair Meaning Spotlight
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
          val spotlightSwatch = wordHighlighterForPosition(highlightedWord.position)
          Surface(
            color = spotlightSwatch.activeContainer,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(2.dp, spotlightSwatch.borderColor),
            shadowElevation = 2.dp,
            modifier =
              Modifier.fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("selected_word_spotlight"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = highlightedWord.arabicWord,
                style = TextStyle(textDirection = TextDirection.Rtl),
                fontFamily = AmiriFontFamily,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = spotlightSwatch.accentInk,
              )
              Text(
                text = "=",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = spotlightSwatch.borderColor,
              )
              CompositionLocalProvider(LocalLayoutDirection provides translationLayoutDirection) {
                Column(
                  modifier = Modifier.weight(1f),
                  horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                  Text(
                    text = selectedMeaning,
                    style = TextStyle(textDirection = translationDirection),
                    fontFamily = translationFamily,
                    fontSize = 17.sp,
                    lineHeight = (17f * translationLineHeightFactor).sp,
                    fontWeight = FontWeight.Bold,
                    color = spotlightSwatch.accentInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  val dictDef = highlightedWord.dictionaryMeaning?.takeIf {
                    it.isNotBlank() &&
                      it != selectedMeaning &&
                      (effectiveTranslationLang == TranslationLanguage.SINDHI ||
                        effectiveTranslationLang == TranslationLanguage.NONE)
                  }
                  if (dictDef != null) {
                    Text(
                      text = "لغت: $dictDef",
                      style = TextStyle(textDirection = TextDirection.Rtl),
                      fontFamily = NotoSindhiFontFamily,
                      fontSize = 12.sp,
                      lineHeight = 17.sp,
                      color = spotlightSwatch.accentInk.copy(alpha = 0.85f),
                      textAlign = TextAlign.Center,
                      modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    )
                  }
                }
              }
              if (selectedWordPosition != null) {
                IconButton(
                  onClick = { selectedWordPosition = null },
                  modifier = Modifier.size(36.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "بند ڪريو",
                    tint = spotlightSwatch.accentInk,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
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
          CompositionLocalProvider(LocalLayoutDirection provides translationLayoutDirection) {
            FlowRow(
              modifier = Modifier.fillMaxWidth().testTag("numbered_translation_words_flow"),
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              wordPairs.forEach { word ->
                val isSelected = activeWordPosition == word.position
                val meaning = wordMeaningForLanguage(word, effectiveTranslationLang)
                HighlightedWordToken(
                  position = word.position,
                  wordText = meaning,
                  fontFamily = translationFamily,
                  fontSizeSp = fitted.translationSp,
                  lineHeightFactor = translationLineHeightFactor,
                  textDirection = translationDirection,
                  underlined = underlineWordsEnabled,
                  isSelected = isSelected,
                  onClick = {
                    selectedWordPosition =
                      if (selectedWordPosition == word.position) null else word.position
                  },
                  onLongClick = onLongPressReturnCurrent,
                  modifier =
                    Modifier.testTag("translation_word_${ayah.numberInSurah}_${word.position}"),
                )
              }
            }
          }

          // Full flowing Ayah translation below the highlighted word pairs for smooth sentence context
          CompositionLocalProvider(LocalLayoutDirection provides translationLayoutDirection) {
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
          }
        } else {
          CompositionLocalProvider(LocalLayoutDirection provides translationLayoutDirection) {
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HighlightedWordToken(
  position: Int,
  wordText: String,
  fontFamily: FontFamily,
  fontSizeSp: Float,
  lineHeightFactor: Float,
  textDirection: TextDirection,
  underlined: Boolean,
  isSelected: Boolean,
  onClick: () -> Unit,
  onLongClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val swatch = wordHighlighterForPosition(position)
  val containerColor = if (isSelected) swatch.activeContainer else swatch.idleContainer
  val borderStroke =
    if (isSelected) {
      BorderStroke(2.dp, swatch.borderColor)
    } else {
      BorderStroke(1.dp, swatch.borderColor.copy(alpha = 0.45f))
    }

  Surface(
    color = containerColor,
    shape = RoundedCornerShape(12.dp),
    border = borderStroke,
    shadowElevation = if (isSelected) 3.dp else 0.dp,
    modifier =
      modifier
        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
        .clip(RoundedCornerShape(12.dp))
        .combinedClickable(
          onClick = onClick,
          onLongClick = onLongClick,
        ),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      Text(
        text = wordText,
        style = TextStyle(textDirection = textDirection),
        fontFamily = fontFamily,
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * lineHeightFactor).sp,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
        textDecoration = if (underlined) TextDecoration.Underline else TextDecoration.None,
        color = swatch.accentInk,
        textAlign = TextAlign.Center,
      )
    }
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
  val chipHorizPadPx = with(density) { 22.dp.roundToPx() }
  val chipVertPadPx = with(density) { 18.dp.roundToPx() }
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

  val useWordChipMeasurement = wordNumberingEnabled && wordPairs.isNotEmpty() && wordPairs.size <= 65
  val arabicWordStrings =
    if (useWordChipMeasurement) wordPairs.map { it.arabicWord } else emptyList()
  val translationWordStrings =
    if (useWordChipMeasurement && showTranslation) {
      wordPairs.map { wordMeaningForLanguage(it, effectiveTranslationLang) }
    } else {
      emptyList()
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
      if (useWordChipMeasurement) {
        val (arH, arOver) =
          estimateFlowHeightPx(
            texts = arabicWordStrings,
            fontFamily = AmiriFontFamily,
            fontSp = candSp,
            lineHeightFactor = 1.38f,
          )
        totalH += arH
        if (arOver) overflowW = true
      } else {
        val effectiveW =
          if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
            (availWidthPx * 0.82f).toInt().coerceAtLeast(80)
          } else {
            availWidthPx
          }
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
            constraints = Constraints(maxWidth = effectiveW),
          )
        val extraChipVerticalPx =
          if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
            arLayout.lineCount * (chipVertPadPx + chipGapPx)
          } else {
            0
          }
        totalH += arLayout.size.height + extraChipVerticalPx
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
      if (useWordChipMeasurement) {
        val (trH, trOver) =
          estimateFlowHeightPx(
            texts = translationWordStrings,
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
        val effectiveW =
          if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
            (availWidthPx * 0.82f).toInt().coerceAtLeast(80)
          } else {
            availWidthPx
          }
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
            constraints = Constraints(maxWidth = effectiveW),
          )
        val extraChipVerticalPx =
          if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
            trLayout.lineCount * (chipVertPadPx + chipGapPx) + trLayout.size.height
          } else {
            0
          }
        totalH += trLayout.size.height + extraChipVerticalPx
        if (trLayout.didOverflowWidth) overflowW = true
      }
    }

    return totalH to overflowW
  }

  var low = 11f
  var high = if (wordNumberingEnabled) 64f else 84f
  var best = 11f
  val searchSteps =
    when {
      wordNumberingEnabled && wordPairs.size > 65 -> 6
      wordNumberingEnabled && wordPairs.size > 35 -> 7
      else -> 10
    }
  repeat(searchSteps) {
    val mid = (low + high) / 2f
    val (h, overflowW) = measureTotalHeight(mid)
    if (!overflowW && h <= targetMaxHeightPx) {
      best = mid
      low = mid
    } else {
      high = mid
    }
  }

  val finalAr = best.coerceIn(11f, 68f)
  val finalTr =
    if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY) {
      finalAr.coerceIn(11f, 36f)
    } else {
      (finalAr * 0.56f).coerceIn(11f, 26f)
    }
  val finalBis = (finalAr * 0.62f).coerceIn(14f, 34f)
  val finalSentence = (finalTr * 0.90f).coerceIn(11f, 22f)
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
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                style = TextStyle(textDirection = TextDirection.Rtl),
                fontFamily = AmiriFontFamily,
                fontSize = 26.sp,
                lineHeight = 42.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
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
                    ayah.sindhiText
                      ?.takeIf { it.isNotBlank() }
                      ?.let { SindhiDiacriticHelper.enrichSindhiWithDiacritics(it, forSpeech = false) }
                      ?: "سنڌي ترجمو دستياب ناهي",
                    underlineWordsEnabled,
                  ),
                style = TextStyle(textDirection = TextDirection.Rtl),
                fontFamily = NotoSindhiFontFamily,
                fontSize = 18.sp,
                lineHeight = 32.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth(),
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
                style = TextStyle(textDirection = TextDirection.Rtl),
                fontFamily = NotoUrduFontFamily,
                fontSize = 18.sp,
                lineHeight = 34.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }

          if (!ayah.englishText.isNullOrBlank()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
              Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "English Translation",
                  style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
                  fontSize = 15.sp,
                  color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                  text = ayah.englishText,
                  style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Ltr),
                  fontSize = 16.sp,
                  lineHeight = 24.sp,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.fillMaxWidth(),
                )
              }
            }
          }
        }
      }

      if (wordPairs.isNotEmpty()) {
        Text(
          text = "لفظ به لفظ معنيٰ (عربي • سنڌي • اردو • English)",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          wordPairs.forEach { word ->
            val swatch = wordHighlighterForPosition(word.position)
            Surface(
              color = swatch.idleContainer,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.2.dp, swatch.borderColor.copy(alpha = 0.65f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.width(5.dp)
                      .height(42.dp)
                      .clip(RoundedCornerShape(4.dp))
                      .background(swatch.borderColor),
                )
                Text(
                  text = word.arabicWord,
                  style = TextStyle(textDirection = TextDirection.Rtl),
                  fontFamily = AmiriFontFamily,
                  fontSize = 21.sp,
                  fontWeight = FontWeight.Bold,
                  textDecoration =
                    if (underlineWordsEnabled) TextDecoration.Underline else TextDecoration.None,
                  color = swatch.accentInk,
                )
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  word.sindhiTranslation?.takeIf { it.isNotBlank() }?.let { sd ->
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                      Text(
                        text = "سنڌي: $sd",
                        style = TextStyle(textDirection = TextDirection.Rtl),
                        fontFamily = NotoSindhiFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = swatch.accentInk,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }
                  word.dictionaryMeaning?.takeIf {
                    it.isNotBlank() && it != word.sindhiTranslation
                  }?.let { dict ->
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                      Text(
                        text = "عربي-سنڌي لغت: $dict",
                        style = TextStyle(textDirection = TextDirection.Rtl),
                        fontFamily = NotoSindhiFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = swatch.accentInk.copy(alpha = 0.8f),
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }
                  word.urduTranslation?.takeIf { it.isNotBlank() }?.let { ur ->
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                      Text(
                        text = "اردو: $ur",
                        style = TextStyle(textDirection = TextDirection.Rtl),
                        fontFamily = NotoUrduFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }
                  word.englishTranslation?.takeIf { it.isNotBlank() }?.let { en ->
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                      Text(
                        text = "EN: $en",
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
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
