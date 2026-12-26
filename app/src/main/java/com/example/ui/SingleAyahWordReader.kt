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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SindhiDiacriticHelper
import com.example.data.WordAlignmentHelper
import com.example.data.WordSegment
import com.example.data.WordTimings
import com.example.model.AyahItem
import com.example.model.AyahWordItem
import com.example.model.PlaybackPhase
import com.example.model.ReaderDisplayMode
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.ui.theme.ReaderFontPrefs
import com.example.ui.theme.wordHighlighterForPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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

private object SinglePageHighlightPalette {
  val ArabicBlockBg = Color(0xFFFFFFFF)
  val ArabicBlockBorder = Color(0xFFC9A24D)
  val ArabicWordBg = Color(0xFFEBD39A)
  val ArabicWordInk = Color(0xFF0F5B4A)

  val TranslationBlockBg = Color(0xFFFFFFFF)
  val TranslationBlockBorder = Color(0xFFC9A24D)
  val TranslationWordBg = Color(0xFFEBD39A)
  val TranslationWordInk = Color(0xFF0F5B4A)
}

private val SinglePageTokenRegex = Regex("\\S+")

private fun computePhaseTokenFractions(
  text: String,
  ranges: List<IntRange>,
  isArabic: Boolean,
): DoubleArray {
  if (ranges.isEmpty()) return DoubleArray(0)
  val weights = DoubleArray(ranges.size)
  var total = 0.0
  ranges.forEachIndexed { idx, range ->
    var charWeight = 0.0
    for (i in range.first..range.last) {
      val ch = text[i]
      charWeight +=
        if (isArabic) {
          when {
            ch.isWhitespace() -> 0.25
            ch == '\u0651' || ch == '\u0653' || ch == '\u0670' -> 1.5
            ch == '\u0627' || ch == '\u0648' || ch == '\u064A' || ch == '\u0649' -> 1.2
            else -> 1.0
          }
        } else {
          if (ch.isLetterOrDigit()) 1.0 else 0.6
        }
    }
    val itemWeight = (charWeight + 2.0).coerceAtLeast(3.0)
    weights[idx] = itemWeight
    total += itemWeight
  }
  val cumulative = DoubleArray(ranges.size)
  var running = 0.0
  for (i in weights.indices) {
    running += weights[i]
    cumulative[i] = (running / total.coerceAtLeast(1.0)).coerceIn(0.0, 1.0)
  }
  cumulative[cumulative.lastIndex] = 1.0
  return cumulative
}

private fun resolvePhaseActiveTokenIndex(
  isPlayingPhase: Boolean,
  tokenCount: Int,
  fractions: DoubleArray,
  playbackPositionMs: Long,
  playbackDurationMs: Long,
  fallbackTickIndex: Int,
): Int? {
  if (!isPlayingPhase || tokenCount <= 0) return null
  return if (playbackDurationMs > 0L && fractions.size == tokenCount) {
    val rawRatio = (playbackPositionMs.toDouble() / playbackDurationMs.toDouble()).coerceIn(0.0, 1.0)
    val speechProgress = ((rawRatio - 0.02) / (0.95 - 0.02)).coerceIn(0.0, 0.9999)
    var matchedIdx = tokenCount - 1
    for (i in fractions.indices) {
      if (speechProgress < fractions[i]) {
        matchedIdx = i
        break
      }
    }
    matchedIdx
  } else {
    fallbackTickIndex.takeIf { it in 0 until tokenCount }
  }
}

private fun buildHighlightedParagraph(
  fullText: String,
  ranges: List<IntRange>,
  activeIndex: Int?,
  highlightBg: Color,
  highlightInk: Color,
  underlineWords: Boolean,
): AnnotatedString {
  if (!underlineWords && (activeIndex == null || activeIndex !in ranges.indices)) {
    return AnnotatedString(fullText)
  }
  return buildAnnotatedString {
    append(fullText)
    if (underlineWords) {
      SinglePageTokenRegex.findAll(fullText).forEach { match ->
        addStyle(
          style = SpanStyle(textDecoration = TextDecoration.Underline),
          start = match.range.first,
          end = match.range.last + 1,
        )
      }
    }
    if (activeIndex != null && activeIndex in ranges.indices) {
      val range = ranges[activeIndex]
      addStyle(
        style = SpanStyle(background = highlightBg, color = highlightInk),
        start = range.first,
        end = range.last + 1,
      )
    }
  }
}

private data class FittedWordTypography(
  val arabicSp: Float,
  val translationSp: Float,
  val bismillahSp: Float,
  val sentenceSp: Float,
)

@Composable
fun AuthenticWordByWordCard(
  word: AyahWordItem,
  isSelected: Boolean = false,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val swatch = wordHighlighterForPosition(word.position)
  val containerColor = if (isSelected) swatch.activeContainer else swatch.idleContainer
  val borderStroke =
    if (isSelected) {
      BorderStroke(2.dp, swatch.borderColor)
    } else {
      BorderStroke(1.2.dp, swatch.borderColor.copy(alpha = 0.55f))
    }

  Surface(
    color = containerColor,
    shape = RoundedCornerShape(14.dp),
    border = borderStroke,
    shadowElevation = if (isSelected) 3.dp else 1.dp,
    modifier =
      modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
      Row(
        modifier =
          Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // RIGHT SIDE: Big Arabic Word + Serial Number
        Column(
          modifier = Modifier.widthIn(min = 96.dp, max = 145.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          // Serial number badge
          Surface(
            color = swatch.borderColor.copy(alpha = 0.18f),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, swatch.borderColor.copy(alpha = 0.45f)),
            modifier = Modifier.padding(bottom = 4.dp),
          ) {
            Text(
              text = "#${word.position}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = swatch.accentInk,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }

          Text(
            text = word.arabicWord,
            style = TextStyle(textDirection = TextDirection.Rtl),
            fontFamily = ReaderFontPrefs.arabic.family(),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = swatch.accentInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        // Vertical divider
        Box(
          modifier =
            Modifier.width(1.5.dp)
              .height(72.dp)
              .background(swatch.borderColor.copy(alpha = 0.35f)),
        )

        // OPPOSITE (LEFT) SIDE: English, Sindhi, and Urdu translations with clear labels
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          // Sindhi Translation
          val sindhi = word.sindhiTranslation?.takeIf { it.isNotBlank() } ?: "—"
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "سنڌي",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Text(
              text = sindhi,
              style = TextStyle(textDirection = TextDirection.Rtl),
              fontFamily = ReaderFontPrefs.sindhi.family(),
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
              color = swatch.accentInk,
              modifier = Modifier.weight(1f),
            )
          }

          // Urdu Translation
          val urdu = word.urduTranslation?.takeIf { it.isNotBlank() } ?: "—"
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "اردو",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            Text(
              text = urdu,
              style = TextStyle(textDirection = TextDirection.Rtl),
              fontFamily = ReaderFontPrefs.urdu.family(),
              fontSize = 15.sp,
              lineHeight = 22.sp,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
          }

          // English Translation
          val english = word.englishTranslation?.takeIf { it.isNotBlank() } ?: "—"
          CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = "EN",
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
              Text(
                text = english,
                style = TextStyle(textDirection = TextDirection.Ltr),
                fontFamily = FontFamily.SansSerif,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}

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
  isCurrentAyahActive: Boolean = isCurrentAyahPlaying,
  playbackPositionMs: Long = 0L,
  playbackDurationMs: Long = 0L,
  playbackPhase: PlaybackPhase = PlaybackPhase.ARABIC,
  playbackSpeed: Float = 1f,
  timingFolder: String? = null,
  isImmersiveFullScreen: Boolean = false,
  onFullScreenTouch: (() -> Unit)? = null,
  onLongPressReturnCurrent: (() -> Unit)? = null,
  onQuietWordByWord: (() -> Unit)? = null,
  onEnableWordByWord: (() -> Unit)? = null,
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
    playbackSpeed,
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
        delay((650L / playbackSpeed.coerceIn(0.5f, 3f)).toLong())
        step++
      }
    } else {
      ttsTickWordPosition = 0
    }
  }

  val context = LocalContext.current
  val wordSegments by
    produceState(emptyList<WordSegment>(), timingFolder, surahNumber, ayah.numberInSurah) {
      value = emptyList()
      value =
        withContext(Dispatchers.IO) {
          timingFolder?.let { WordTimings.forAyah(context, it, surahNumber, ayah.numberInSurah) }.orEmpty()
        }
    }
  val timedWord = WordTimings.wordAt(wordSegments, playbackPositionMs)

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
      if (wordSegments.isNotEmpty() && playbackPhase == PlaybackPhase.ARABIC) {
        timedWord
          ?.let { WordTimings.tokenIndex(wordPairs.map { p -> p.arabicWord }, surahNumber, ayah.numberInSurah, it) }
          ?.plus(1)
      } else if (playbackDurationMs > 0L && weightedWordEndFractions.size == wordPairs.size) {
        val rawRatio = (playbackPositionMs.toDouble() / playbackDurationMs.toDouble()).coerceIn(0.0, 1.0)
        val speechProgress = ((rawRatio - 0.02) / (0.95 - 0.02)).coerceIn(0.0, 0.9999)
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
      TranslationLanguage.URDU -> ReaderFontPrefs.urdu.family()
      TranslationLanguage.ENGLISH -> FontFamily.SansSerif
      TranslationLanguage.SINDHI,
      TranslationLanguage.NONE -> ReaderFontPrefs.sindhi.family()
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

  val arabicDisplayText = remember(ayah.arabicText, ayah.numberInSurah) {
    "${ayah.arabicText}  ﴿${ayah.numberInSurah}﴾"
  }
  val arabicHighlightRanges = remember(ayah.arabicText) {
    SinglePageTokenRegex.findAll(ayah.arabicText).map { it.range }.toList()
  }
  val arabicTokenFractions = remember(ayah.arabicText, arabicHighlightRanges) {
    computePhaseTokenFractions(ayah.arabicText, arabicHighlightRanges, isArabic = true)
  }

  val translationHighlightRanges = remember(translationString) {
    SinglePageTokenRegex.findAll(translationString).map { it.range }.toList()
  }
  val translationTokenFractions = remember(translationString, translationHighlightRanges) {
    computePhaseTokenFractions(translationString, translationHighlightRanges, isArabic = false)
  }

  val isArabicPhaseActive = isCurrentAyahActive && playbackPhase == PlaybackPhase.ARABIC
  val isTranslationPhaseActive = isCurrentAyahActive && playbackPhase == PlaybackPhase.TRANSLATION
  val isArabicPlaying = isCurrentAyahPlaying && playbackPhase == PlaybackPhase.ARABIC
  val isTranslationPlaying = isCurrentAyahPlaying && playbackPhase == PlaybackPhase.TRANSLATION

  var arabicPhaseTickIdx by remember(ayah.numberInSurah, surahNumber) { mutableIntStateOf(-1) }
  var translationPhaseTickIdx by remember(ayah.numberInSurah, surahNumber) { mutableIntStateOf(-1) }

  LaunchedEffect(ayah.numberInSurah, surahNumber, isArabicPlaying, playbackDurationMs, playbackSpeed, arabicHighlightRanges.size) {
    if (!isArabicPlaying || arabicHighlightRanges.isEmpty() || playbackDurationMs > 0L) {
      arabicPhaseTickIdx = -1
      return@LaunchedEffect
    }
    for (idx in arabicHighlightRanges.indices) {
      arabicPhaseTickIdx = idx
      delay((550L / playbackSpeed.coerceIn(0.5f, 3f)).toLong())
    }
  }

  LaunchedEffect(ayah.numberInSurah, surahNumber, isTranslationPlaying, playbackDurationMs, playbackSpeed, translationHighlightRanges.size) {
    if (!isTranslationPlaying || translationHighlightRanges.isEmpty() || playbackDurationMs > 0L) {
      translationPhaseTickIdx = -1
      return@LaunchedEffect
    }
    for (idx in translationHighlightRanges.indices) {
      translationPhaseTickIdx = idx
      delay((480L / playbackSpeed.coerceIn(0.5f, 3f)).toLong())
    }
  }

  val activeArabicTokenIdx =
    if (wordSegments.isNotEmpty() && isArabicPlaying) {
      timedWord?.let { word ->
        val tokens = arabicHighlightRanges.map { ayah.arabicText.substring(it) }
        WordTimings.tokenIndex(tokens, surahNumber, ayah.numberInSurah, word)
      }
    } else resolvePhaseActiveTokenIndex(
      isPlayingPhase = isArabicPlaying,
      tokenCount = arabicHighlightRanges.size,
      fractions = arabicTokenFractions,
      playbackPositionMs = playbackPositionMs,
      playbackDurationMs = playbackDurationMs,
      fallbackTickIndex = arabicPhaseTickIdx,
    )

  val activeTranslationTokenIdx =
    resolvePhaseActiveTokenIndex(
      isPlayingPhase = isTranslationPlaying,
      tokenCount = translationHighlightRanges.size,
      fractions = translationTokenFractions,
      playbackPositionMs = playbackPositionMs,
      playbackDurationMs = playbackDurationMs,
      fallbackTickIndex = translationPhaseTickIdx,
    )

  val styledArabicParagraph =
    remember(
      arabicDisplayText,
      arabicHighlightRanges,
      activeArabicTokenIdx,
      underlineWordsEnabled,
      wordNumberingEnabled,
    ) {
      buildHighlightedParagraph(
        fullText = arabicDisplayText,
        ranges = arabicHighlightRanges,
        activeIndex = activeArabicTokenIdx,
        highlightBg = SinglePageHighlightPalette.ArabicWordBg,
        highlightInk = SinglePageHighlightPalette.ArabicWordInk,
        underlineWords = underlineWordsEnabled && wordNumberingEnabled,
      )
    }
  val styledTranslationParagraph =
    remember(
      translationString,
      translationHighlightRanges,
      activeTranslationTokenIdx,
      underlineWordsEnabled,
      wordNumberingEnabled,
    ) {
      buildHighlightedParagraph(
        fullText = translationString,
        ranges = translationHighlightRanges,
        activeIndex = activeTranslationTokenIdx,
        highlightBg = SinglePageHighlightPalette.TranslationWordBg,
        highlightInk = SinglePageHighlightPalette.TranslationWordInk,
        underlineWords = underlineWordsEnabled && wordNumberingEnabled,
      )
    }

  BoxWithConstraints(
    modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    val density = LocalDensity.current
    val horizontalReservePx = with(density) { 40.dp.roundToPx() }
    val availWidthPx = (constraints.maxWidth - horizontalReservePx).coerceAtLeast(100)
    val availHeightPx = constraints.maxHeight.coerceAtLeast(100)

    val fitted =
      remember(
        surahNumber,
        ayah.numberInSurah,
        ayah.globalNumber,
        wordPairs,
        arabicDisplayText,
        translationString,
        displayMode,
        effectiveTranslationLang,
        showBismillah,
        wordNumberingEnabled,
        availWidthPx,
        availHeightPx,
        manualFontSizeSp,
        autoFitFontEnabled,
        showArabic,
        showTranslation,
        translationFamily,
        translationLineHeightFactor,
        density.density,
        density.fontScale,
        ReaderFontPrefs.arabic,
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
          styledArabicParagraph = AnnotatedString(arabicDisplayText),
          styledTranslationParagraph = AnnotatedString(translationString),
        )
      }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = maxHeight)
          .verticalScroll(pageScrollState)
          .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalArrangement =
        if (wordNumberingEnabled && wordPairs.isNotEmpty()) Arrangement.spacedBy(10.dp)
        else Arrangement.SpaceEvenly,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (showBismillah) {
        Text(
          text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
          fontFamily = ReaderFontPrefs.arabic.family(),
          fontSize = fitted.bismillahSp.sp,
          lineHeight = (fitted.bismillahSp * 1.40f).sp,
          color = MaterialTheme.colorScheme.secondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        )
      }

      if (wordNumberingEnabled && wordPairs.isNotEmpty()) {
        // Top Header Strip: Title + "سادو ڏيک (Quiet)" action button
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer,
              shape = CircleShape,
              modifier = Modifier.size(28.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "﴿${ayah.numberInSurah}﴾",
                  fontFamily = ReaderFontPrefs.arabic.family(),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
            Text(
              text = "لفظ به لفظ معنيٰ",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          if (onQuietWordByWord != null) {
            FilledTonalButton(
              onClick = onQuietWordByWord,
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
              modifier =
                Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                  .testTag("quiet_word_by_word_header_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text("سادو ڏيک (Quiet)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }
        }

        // Complete Continuous Ayah Arabic Text Card
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(
            containerColor =
              if (isArabicPhaseActive) SinglePageHighlightPalette.ArabicBlockBg
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          ),
          border = BorderStroke(
            width = if (isArabicPhaseActive) 1.5.dp else 1.dp,
            color =
              if (isArabicPhaseActive) SinglePageHighlightPalette.ArabicBlockBorder
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
          ),
          modifier = Modifier.fillMaxWidth().testTag("ayah_arabic_full_card"),
        ) {
          Text(
            text = styledArabicParagraph,
            style = TextStyle(textDirection = TextDirection.Rtl),
            fontFamily = ReaderFontPrefs.arabic.family(),
            fontSize = fitted.arabicSp.sp,
            lineHeight = (fitted.arabicSp * 1.48f).sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(14.dp),
          )
        }

        // Authentic Word-by-Word Cards Column:
        // Right: Big Arabic Word + Serial Number (#1, #2)
        // Opposite (Left): English, Sindhi, and Urdu translations
        Column(
          modifier = Modifier.fillMaxWidth().testTag("authentic_word_cards_column"),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          wordPairs.forEach { word ->
            val isSelected = activeWordPosition == word.position
            AuthenticWordByWordCard(
              word = word,
              isSelected = isSelected,
              onClick = {
                selectedWordPosition =
                  if (selectedWordPosition == word.position) null else word.position
              },
              modifier = Modifier.testTag("word_card_${ayah.numberInSurah}_${word.position}"),
            )
          }
        }

        // Full flowing Ayah translation card below word cards
        Surface(
          color =
            if (isTranslationPhaseActive) SinglePageHighlightPalette.TranslationBlockBg
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(
            width = if (isTranslationPhaseActive) 1.5.dp else 1.dp,
            color =
              if (isTranslationPhaseActive) SinglePageHighlightPalette.TranslationBlockBorder
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
          ),
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("ayah_full_translation_card"),
        ) {
          CompositionLocalProvider(LocalLayoutDirection provides translationLayoutDirection) {
            Text(
              text = styledTranslationParagraph,
              style = TextStyle(textDirection = translationDirection),
              fontFamily = translationFamily,
              fontSize = fitted.sentenceSp.sp,
              lineHeight = (fitted.sentenceSp * translationLineHeightFactor).sp,
              color =
                if (isTranslationPhaseActive) SinglePageHighlightPalette.TranslationWordInk
                else MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            )
          }
        }

        // Bottom Quiet button so the user can easily exit back to clean simple text
        if (onQuietWordByWord != null) {
          OutlinedButton(
            onClick = onQuietWordByWord,
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("quiet_word_by_word_bottom_button"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              "سادو ڏيک ۾ پڙهو • Quiet Word-by-Word",
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      } else {
        // Normal clean single-page reading view (SkyBlue highlighter on Arabic, Yellow highlighter on Translation)
        if (showArabic) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isArabicPhaseActive) SinglePageHighlightPalette.ArabicBlockBg else Color.Transparent,
            border =
              if (isArabicPhaseActive) BorderStroke(1.5.dp, SinglePageHighlightPalette.ArabicBlockBorder)
              else null,
            modifier = Modifier.fillMaxWidth().testTag("single_page_arabic_block_${ayah.numberInSurah}"),
          ) {
            Text(
              text = styledArabicParagraph,
              style = TextStyle(textDirection = TextDirection.Rtl),
              fontFamily = ReaderFontPrefs.arabic.family(),
              fontSize = fitted.arabicSp.sp,
              lineHeight = (fitted.arabicSp * 1.48f).sp,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            )
          }
        }

        if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY && showTranslation) {
          // Decorative header: ayah-number medallion + ornamental divider
          Surface(
            shape = CircleShape,
            color = SinglePageHighlightPalette.TranslationBlockBg,
            border = BorderStroke(1.5.dp, SinglePageHighlightPalette.TranslationBlockBorder),
            modifier = Modifier.size(52.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "${ayah.numberInSurah}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SinglePageHighlightPalette.TranslationWordInk,
              )
            }
          }
          Text(
            text = "──────  ❖  ──────",
            fontSize = 14.sp,
            color = SinglePageHighlightPalette.TranslationBlockBorder,
            textAlign = TextAlign.Center,
          )
        }

        if (showTranslation) {
          if (displayMode == ReaderDisplayMode.BOTH) {
            HorizontalDivider(
              color = MaterialTheme.colorScheme.outline,
              modifier = Modifier.padding(vertical = 6.dp),
            )
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isTranslationPhaseActive) SinglePageHighlightPalette.TranslationBlockBg else Color.Transparent,
            border =
              if (isTranslationPhaseActive) BorderStroke(1.5.dp, SinglePageHighlightPalette.TranslationBlockBorder)
              else null,
            modifier = Modifier.fillMaxWidth().testTag("single_page_translation_block_${ayah.numberInSurah}"),
          ) {
            CompositionLocalProvider(LocalLayoutDirection provides translationLayoutDirection) {
              Text(
                text = styledTranslationParagraph,
                style = TextStyle(textDirection = translationDirection),
                fontFamily = translationFamily,
                fontSize = fitted.translationSp.sp,
                lineHeight = (fitted.translationSp * translationLineHeightFactor).sp,
                color =
                  if (isTranslationPhaseActive) SinglePageHighlightPalette.TranslationWordInk
                  else MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
              )
            }
          }
        }

        if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY && showTranslation) {
          Text(
            text = "──────  ❖  ──────",
            fontSize = 14.sp,
            color = SinglePageHighlightPalette.TranslationBlockBorder,
            textAlign = TextAlign.Center,
          )
          Text(
            text = arabicDisplayText,
            style = TextStyle(textDirection = TextDirection.Rtl),
            fontFamily = ReaderFontPrefs.arabic.family(),
            fontSize = 19.sp,
            lineHeight = 30.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
          )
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
        manualAr.coerceIn(28f, 48f)
      } else {
        (manualAr * 0.70f).coerceIn(22f, 40f)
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
      (12 + 8 +
          (if (showArabic) 16 else 0) +
          (if (showTranslation) 16 else 0) +
          (if (displayMode == ReaderDisplayMode.BOTH) 14 else 0) +
          (if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY) 230 else 0)).dp.roundToPx() +
        (if (showBismillah) 12.dp.roundToPx() else 0) +
        (if (wordNumberingEnabled && showTranslation) 22.dp.roundToPx() else 0)
    }
  val chipHorizPadPx = with(density) { 22.dp.roundToPx() }
  val chipVertPadPx = with(density) { 18.dp.roundToPx() }
  val chipGapPx = with(density) { 8.dp.roundToPx() }
  val targetMaxHeightPx = (availHeightPx * 0.97f).toInt()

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
      val bisSp = (candSp * 0.62f).coerceIn(11f, 34f)
      val bisLayout =
        textMeasurer.measure(
          text = AnnotatedString("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"),
          style =
            TextStyle(
              fontFamily = ReaderFontPrefs.arabic.family(),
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
            fontFamily = ReaderFontPrefs.arabic.family(),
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
                fontFamily = ReaderFontPrefs.arabic.family(),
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
          candSp.coerceIn(9f, 48f)
        } else {
          (candSp * 0.62f).coerceIn(28f, 40f)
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

  var low = 9f
  var high = if (wordNumberingEnabled) 64f else 84f
  var best = 9f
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

  // Large text design: long ayahs scroll instead of shrinking the Arabic
  val finalAr = best.coerceIn(44f, 72f)
  val finalTr =
    if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY) {
      best.coerceIn(9f, 48f)
    } else {
      (finalAr * 0.62f).coerceIn(28f, 40f)
    }
  val finalBis = (finalAr * 0.62f).coerceIn(11f, 34f)
  val finalSentence = (finalTr * 0.90f).coerceIn(9f, 32f)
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
            fontFamily = ReaderFontPrefs.arabic.family(),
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
                fontFamily = ReaderFontPrefs.arabic.family(),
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
                fontFamily = ReaderFontPrefs.sindhi.family(),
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
                fontFamily = ReaderFontPrefs.urdu.family(),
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
            AuthenticWordByWordCard(
              word = word,
              isSelected = false,
              onClick = null,
              modifier = Modifier.fillMaxWidth().testTag("sheet_word_card_${ayah.numberInSurah}_${word.position}"),
            )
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
