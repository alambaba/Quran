package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioTranslationMode
import com.example.model.AyahItem
import com.example.model.PlaybackUiState
import com.example.model.ReaderDisplayMode
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.model.UiState
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FullScreenSurahReaderScreen(
  surah: SurahInfo,
  ayahsState: UiState<List<AyahItem>>,
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  displayMode: ReaderDisplayMode,
  autoScrollEnabled: Boolean,
  offScreenPlayEnabled: Boolean,
  useElevenLabsForSindhi: Boolean,
  activeElevenLabsVoiceLabel: String,
  fontSizeSp: Int,
  playback: PlaybackUiState,
  onBack: () -> Unit,
  onSelectLanguage: (TranslationLanguage) -> Unit,
  onSelectAudioMode: (AudioTranslationMode) -> Unit,
  onSelectDisplayMode: (ReaderDisplayMode) -> Unit,
  onToggleAutoScroll: (Boolean) -> Unit,
  onToggleOffScreenPlay: (Boolean) -> Unit,
  onOpenVoiceSettings: () -> Unit,
  onIncreaseFont: () -> Unit,
  onDecreaseFont: () -> Unit,
  onSetFontSize: (Int) -> Unit,
  onPlayCurrent: () -> Unit,
  onPlayFromAyah: (Int) -> Unit,
  onPausePlayback: () -> Unit,
  onResumePlayback: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onStopPlayback: () -> Unit,
  onSpeedSlow: () -> Unit,
  onSpeedFast: () -> Unit,
  onRetryLoad: () -> Unit,
) {
  var isImmersiveFullScreen by remember { mutableStateOf(false) }
  var autoFitFontEnabled by remember { mutableStateOf(true) }
  var underlineWordsEnabled by remember { mutableStateOf(true) }
  var wordNumberingEnabled by remember { mutableStateOf(true) }

  BackHandler {
    if (isImmersiveFullScreen) {
      isImmersiveFullScreen = false
    } else {
      onBack()
    }
  }

  val haptic = LocalHapticFeedback.current
  val clipboardManager = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var inspectedAyah by remember { mutableStateOf<AyahItem?>(null) }

  val isThisSurahPlaying = playback.isVisible && playback.surah?.number == surah.number
  val activeAyahNum = if (isThisSurahPlaying) playback.currentAyahNumber else null
  val ayahsList = (ayahsState as? UiState.Success)?.data.orEmpty()

  val pagerState =
    rememberPagerState(
      initialPage =
        activeAyahNum?.let { target ->
          ayahsList.indexOfFirst { it.numberInSurah == target }.coerceAtLeast(0)
        } ?: 0,
      pageCount = { ayahsList.size.coerceAtLeast(1) },
    )

  LaunchedEffect(surah.number, ayahsList.size) {
    if (ayahsList.isNotEmpty() && activeAyahNum == null && pagerState.currentPage != 0) {
      pagerState.scrollToPage(0)
    }
  }

  LaunchedEffect(activeAyahNum, surah.number, ayahsList.size, autoScrollEnabled) {
    if (!autoScrollEnabled || activeAyahNum == null || ayahsList.isEmpty()) return@LaunchedEffect
    val ayahIdx = ayahsList.indexOfFirst { it.numberInSurah == activeAyahNum }
    if (ayahIdx >= 0 && ayahIdx != pagerState.currentPage) {
      pagerState.animateScrollToPage(ayahIdx)
    }
  }

  fun copyAyahWithTranslation(ayah: AyahItem) {
    val effectiveLang =
      if (selectedLanguage == TranslationLanguage.NONE) TranslationLanguage.SINDHI
      else selectedLanguage
    val translation =
      if (effectiveLang == TranslationLanguage.URDU) {
        ayah.urduText?.takeIf { it.isNotBlank() } ?: ayah.sindhiText.orEmpty()
      } else {
        ayah.sindhiText?.takeIf { it.isNotBlank() } ?: ayah.urduText.orEmpty()
      }
    val copiedText =
      buildString {
        append("${ayah.arabicText} ﴿${ayah.numberInSurah}﴾")
        if (translation.isNotBlank()) {
          append("\n\n")
          append(translation)
        }
        append("\n(${surah.nameArabic} : ${ayah.numberInSurah})")
      }
    clipboardManager.setText(AnnotatedString(copiedText))
    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar("آيت ${ayah.numberInSurah} عربي ۽ ترجمي سميت ڪاپي ٿي وئي")
    }
  }

  val topButtonTextStyle =
    MaterialTheme.typography.labelLarge.copy(
      fontSize = 15.sp,
      fontWeight = FontWeight.SemiBold,
    )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .testTag("fullscreen_reader_screen"),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top Settings & Controls Bar (hidden when user switches to Full-Screen reading mode)
      AnimatedVisibility(
        visible = !isImmersiveFullScreen,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shadowElevation = 4.dp,
          modifier = Modifier.fillMaxWidth().statusBarsPadding(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
              ) {
                IconButton(
                  onClick = onBack,
                  modifier = Modifier.testTag("reader_back_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "واپسي",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                Column {
                  Text(
                    text = surah.nameArabic,
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Text(
                    text = "${surah.revelationPlaceSindhi} • آيت ${(pagerState.currentPage + 1).coerceAtMost(surah.ayahCount)} / ${surah.ayahCount}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

              // Font Size Controls + Corner Full-Screen Button
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                FilledTonalIconButton(
                  onClick = {
                    autoFitFontEnabled = false
                    onDecreaseFont()
                  },
                  enabled = fontSizeSp > 20,
                  modifier = Modifier.size(44.dp).testTag("font_decrease_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "فونٽ ننڍو ڪريو",
                  )
                }
                Surface(
                  onClick = { autoFitFontEnabled = !autoFitFontEnabled },
                  color =
                    if (autoFitFontEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("auto_fit_font_badge"),
                ) {
                  Text(
                    text = if (autoFitFontEnabled) "آٽو" else "${fontSizeSp}sp",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color =
                      if (autoFitFontEnabled) MaterialTheme.colorScheme.onPrimary
                      else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  )
                }
                FilledTonalIconButton(
                  onClick = {
                    autoFitFontEnabled = false
                    onIncreaseFont()
                  },
                  enabled = fontSizeSp < 48,
                  modifier = Modifier.size(44.dp).testTag("font_increase_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "فونٽ وڏو ڪريو",
                  )
                }
                FilledTonalIconButton(
                  onClick = { isImmersiveFullScreen = true },
                  colors =
                    IconButtonDefaults.filledTonalIconButtonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier = Modifier.size(48.dp).testTag("toggle_immersive_fullscreen_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = "فل اسڪرين ڪريو",
                  )
                }
              }
            }

            // Font Size Slider + Auto-Fit Font + Auto-Scroll Toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = autoFitFontEnabled,
                onClick = { autoFitFontEnabled = !autoFitFontEnabled },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.ZoomOutMap,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                },
                label = { Text("آٽو فٽ", style = topButtonTextStyle) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.testTag("auto_fit_font_chip"),
              )
              Slider(
                value = fontSizeSp.toFloat(),
                onValueChange = {
                  autoFitFontEnabled = false
                  onSetFontSize(it.toInt())
                },
                valueRange = 20f..48f,
                modifier = Modifier.weight(1f).testTag("font_size_slider"),
                colors =
                  SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                  ),
              )
              FilterChip(
                selected = autoScrollEnabled,
                onClick = { onToggleAutoScroll(!autoScrollEnabled) },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.SwapVert,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                label = { Text("آٽو صفحو", style = topButtonTextStyle) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  ),
                modifier = Modifier.testTag("auto_scroll_chip"),
              )
            }

            // Screen Display Mode + Off-Screen/On-Screen Play + ElevenLabs Sindhi Voice ID row
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              // Off-Screen Play vs On-Screen Play Toggle Button
              FilterChip(
                selected = offScreenPlayEnabled,
                onClick = { onToggleOffScreenPlay(!offScreenPlayEnabled) },
                leadingIcon = {
                  Icon(
                    imageVector =
                      if (offScreenPlayEnabled) Icons.Rounded.Bedtime else Icons.Rounded.WbSunny,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                label = {
                  Text(
                    text =
                      if (offScreenPlayEnabled) "اسڪرين آف پلي" else "اسڪرين آن پلي",
                    style = topButtonTextStyle,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                  ),
                modifier = Modifier.testTag("off_screen_play_toggle_button"),
              )

              // ElevenLabs Sindhi Voice ID Settings Button
              FilterChip(
                selected = useElevenLabsForSindhi,
                onClick = onOpenVoiceSettings,
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                label = {
                  Text(
                    text =
                      if (useElevenLabsForSindhi) {
                        "ElevenLabs: $activeElevenLabsVoiceLabel"
                      } else {
                        "ElevenLabs آواز ID"
                      },
                    style = topButtonTextStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                  ),
                modifier = Modifier.testTag("reader_elevenlabs_voice_button"),
              )

              ReaderDisplayMode.entries.forEach { mode ->
                FilterChip(
                  selected = displayMode == mode,
                  onClick = { onSelectDisplayMode(mode) },
                  label = { Text(mode.sindhiLabel, style = topButtonTextStyle) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primary,
                      selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier = Modifier.testTag("display_mode_${mode.code}"),
                )
              }

              FilterChip(
                selected = wordNumberingEnabled,
                onClick = { wordNumberingEnabled = !wordNumberingEnabled },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.Tag,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                label = { Text("لفظ نمبر", style = topButtonTextStyle) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.testTag("word_numbering_chip"),
              )

              FilterChip(
                selected = underlineWordsEnabled,
                onClick = { underlineWordsEnabled = !underlineWordsEnabled },
                leadingIcon = {
                  Icon(
                    imageVector = Icons.Rounded.FormatUnderlined,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                },
                label = { Text("لفظ لڪير", style = topButtonTextStyle) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                  ),
                modifier = Modifier.testTag("underline_words_chip"),
              )
            }

            // Text Language & Audio Recitation + Translation Mode Chips
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (displayMode != ReaderDisplayMode.ARABIC_ONLY) {
                listOf(TranslationLanguage.SINDHI, TranslationLanguage.URDU).forEach { lang ->
                  FilterChip(
                    selected = selectedLanguage == lang,
                    onClick = { onSelectLanguage(lang) },
                    label = {
                      Text(
                        text = if (lang == TranslationLanguage.SINDHI) "سنڌي لکت" else "اردو لکت",
                        style = topButtonTextStyle,
                      )
                    },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                      ),
                  )
                }
              }

              AudioTranslationMode.entries.forEach { mode ->
                FilterChip(
                  selected = audioMode == mode,
                  onClick = { onSelectAudioMode(mode) },
                  leadingIcon = {
                    Icon(
                      imageVector = Icons.Rounded.GraphicEq,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                  },
                  label = { Text(mode.shortLabel, style = topButtonTextStyle) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                  modifier = Modifier.testTag("reader_audio_mode_${mode.code}"),
                )
              }
            }
          }
        }
      }

      // Single-Ayah Full-Page Content Area (ONLY ONE Ayah visible per full page)
      Box(
        modifier =
          Modifier.weight(1f)
            .fillMaxWidth()
            .then(
              if (isImmersiveFullScreen) {
                Modifier.statusBarsPadding().navigationBarsPadding()
              } else {
                Modifier
              }
            ),
        contentAlignment = Alignment.Center,
      ) {
        when (ayahsState) {
          UiState.Loading -> {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
              Text(
                text = "${surah.nameArabic} لوڊ ٿي رهي آهي...",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          is UiState.Error -> {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.padding(24.dp),
            ) {
              Text(
                text = ayahsState.message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
              )
              Button(onClick = onRetryLoad) {
                Text("ٻيهر ڪوشش ڪريو")
              }
            }
          }

          is UiState.Success -> {
            val effectiveTranslationLang =
              if (selectedLanguage == TranslationLanguage.NONE) TranslationLanguage.SINDHI
              else selectedLanguage

            HorizontalPager(
              state = pagerState,
              modifier = Modifier.fillMaxSize().testTag("single_ayah_full_pager"),
            ) { pageIndex ->
              val ayah = ayahsState.data.getOrNull(pageIndex) ?: return@HorizontalPager
              val isCurrentAyah = activeAyahNum == ayah.numberInSurah
              val pageScrollState = rememberScrollState()

              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .padding(
                      start = 8.dp,
                      end = 8.dp,
                      top = if (isImmersiveFullScreen) 58.dp else 6.dp,
                      bottom = 6.dp,
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Card(
                  shape = RoundedCornerShape(22.dp),
                  colors =
                    CardDefaults.cardColors(
                      containerColor =
                        if (isCurrentAyah) {
                          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)
                        } else {
                          MaterialTheme.colorScheme.surface
                        }
                    ),
                  border =
                    BorderStroke(
                      width = if (isCurrentAyah) 2.5.dp else 1.dp,
                      color =
                        if (isCurrentAyah) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                    ),
                  elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                  modifier =
                    Modifier.widthIn(max = 760.dp)
                      .fillMaxSize()
                      .combinedClickable(
                        onClick = { onPlayFromAyah(ayah.numberInSurah) },
                        onLongClick = {
                          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                          onPausePlayback()
                          inspectedAyah = ayah
                        },
                      )
                      .testTag("ayah_card_${ayah.numberInSurah}"),
                ) {
                  Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                  ) {
                    // Top Corner Strip: Ayah / Phase Badge + Off-Screen status + Corner Copy Button
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                      ) {
                        Surface(
                          color =
                            if (isCurrentAyah) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondaryContainer,
                          shape = RoundedCornerShape(12.dp),
                        ) {
                          Text(
                            text =
                              if (isCurrentAyah) {
                                "آيت ${ayah.numberInSurah} / ${ayahsState.data.size} • ${playback.currentPhase.sindhiLabel}"
                              } else {
                                "آيت ${ayah.numberInSurah} / ${ayahsState.data.size}"
                              },
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color =
                              if (isCurrentAyah) MaterialTheme.colorScheme.onPrimary
                              else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                          )
                        }

                        if (offScreenPlayEnabled) {
                          Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp),
                          ) {
                            Icon(
                              imageVector = Icons.Rounded.Bedtime,
                              contentDescription = "اسڪرين آف پلي",
                              tint = MaterialTheme.colorScheme.onSecondaryContainer,
                              modifier = Modifier.padding(6.dp).size(18.dp),
                            )
                          }
                        }
                      }

                      IconButton(
                        onClick = { copyAyahWithTranslation(ayah) },
                        modifier =
                          Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("copy_ayah_button_${ayah.numberInSurah}"),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.ContentCopy,
                          contentDescription = "عربي ۽ ترجمو ڪاپي ڪريو",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(22.dp),
                        )
                      }
                    }

                    // Main Full-Page Single Ayah Body: numbered & underlined Arabic + Sindhi/Urdu matched words with Auto-Fit
                    SingleAyahWordBody(
                      ayah = ayah,
                      surahNumber = surah.number,
                      isFirstPage = pageIndex == 0,
                      displayMode = displayMode,
                      effectiveTranslationLang = effectiveTranslationLang,
                      autoFitFontEnabled = autoFitFontEnabled,
                      underlineWordsEnabled = underlineWordsEnabled,
                      wordNumberingEnabled = wordNumberingEnabled,
                      manualFontSizeSp = fontSizeSp,
                      pageScrollState = pageScrollState,
                      modifier = Modifier.weight(1f),
                    )

                    // Bottom hint strip on each page: hold for details + quick prev/next page buttons
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      FilledTonalIconButton(
                        onClick = {
                          if (pageIndex > 0) {
                            scope.launch { pagerState.animateScrollToPage(pageIndex - 1) }
                          }
                        },
                        enabled = pageIndex > 0,
                        modifier = Modifier.size(48.dp).testTag("prev_ayah_page_button"),
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                          contentDescription = "پويون آيت",
                        )
                      }

                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Rounded.Info,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          modifier = Modifier.size(15.dp),
                        )
                        Text(
                          text = "ٽيپ: هتان هلايو • دٻائي رکو: تفصيل",
                          style = MaterialTheme.typography.labelMedium,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }

                      FilledTonalIconButton(
                        onClick = {
                          if (pageIndex < ayahsState.data.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pageIndex + 1) }
                          }
                        },
                        enabled = pageIndex < ayahsState.data.lastIndex,
                        modifier = Modifier.size(48.dp).testTag("next_ayah_page_button"),
                      ) {
                        Icon(
                          imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                          contentDescription = "اڳيون آيت",
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Bottom Audio Control Strip inside Normal Reader Mode (hidden in Full-Screen mode)
      AnimatedVisibility(
        visible = !isImmersiveFullScreen,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shadowElevation = 6.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          ) {
            Button(
              onClick = {
                if (isThisSurahPlaying) {
                  onTogglePlayPause()
                } else {
                  val currentAyah = ayahsList.getOrNull(pagerState.currentPage)?.numberInSurah ?: 1
                  onPlayFromAyah(currentAyah)
                }
              },
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("reader_play_button"),
            ) {
              Icon(
                imageVector =
                  if (playback.isPlaying && isThisSurahPlaying) Icons.Rounded.Pause
                  else Icons.Rounded.PlayArrow,
                contentDescription = "تلاوت هلايو",
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(
                text =
                  if (playback.isPlaying && isThisSurahPlaying) "روڪيو"
                  else "پلي",
                style = MaterialTheme.typography.labelLarge,
                fontSize = 15.sp,
              )
            }

            FilledTonalButton(
              onClick = onStopPlayback,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("reader_stop_button"),
            ) {
              Icon(imageVector = Icons.Rounded.Stop, contentDescription = "اسٽاپ", modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("اسٽاپ", style = MaterialTheme.typography.labelLarge, fontSize = 15.sp)
            }

            FilledTonalIconButton(
              onClick = onSpeedSlow,
              modifier = Modifier.size(48.dp).testTag("reader_speed_slow_button"),
            ) {
              Icon(imageVector = Icons.Rounded.FastRewind, contentDescription = "سست")
            }

            Text(
              text = String.format(Locale.US, "%.2gx", playback.playbackSpeed),
              style = MaterialTheme.typography.labelLarge,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )

            FilledTonalIconButton(
              onClick = onSpeedFast,
              modifier = Modifier.size(48.dp).testTag("reader_speed_fast_button"),
            ) {
              Icon(imageVector = Icons.Rounded.FastForward, contentDescription = "تيز")
            }
          }
        }
      }
    }

    // Single Corner Toggle Button visible in Full-Screen mode to return to Normal Screen
    if (isImmersiveFullScreen) {
      Surface(
        onClick = { isImmersiveFullScreen = false },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 8.dp,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
        modifier =
          Modifier.align(Alignment.TopEnd)
            .statusBarsPadding()
            .padding(top = 10.dp, end = 12.dp)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .testTag("exit_immersive_fullscreen_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.FullscreenExit,
            contentDescription = "نارمل اسڪرين",
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "نارمل اسڪرين",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = if (isImmersiveFullScreen) 16.dp else 76.dp),
    )
  }

  // Full Ayah Details Bottom Sheet opened when holding finger on an Ayah
  val currentInspected = inspectedAyah
  if (currentInspected != null) {
    AyahDetailsBottomSheet(
      surah = surah,
      ayah = currentInspected,
      underlineWordsEnabled = underlineWordsEnabled,
      onCopyAyah = ::copyAyahWithTranslation,
      onPlayFromAyah = onPlayFromAyah,
      onResumePlayback = onResumePlayback,
      onDismiss = { inspectedAyah = null },
    )
  }
}

