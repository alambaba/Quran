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
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.ui.theme.NotoSindhiFontFamily
import com.example.ui.theme.NotoUrduFontFamily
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
  fontSizeSp: Int,
  playback: PlaybackUiState,
  onBack: () -> Unit,
  onSelectLanguage: (TranslationLanguage) -> Unit,
  onSelectAudioMode: (AudioTranslationMode) -> Unit,
  onSelectDisplayMode: (ReaderDisplayMode) -> Unit,
  onToggleAutoScroll: (Boolean) -> Unit,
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

  BackHandler {
    if (isImmersiveFullScreen) {
      isImmersiveFullScreen = false
    } else {
      onBack()
    }
  }

  val listState = rememberLazyListState()
  val haptic = LocalHapticFeedback.current
  val clipboardManager = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var inspectedAyah by remember { mutableStateOf<AyahItem?>(null) }

  val isThisSurahPlaying = playback.isVisible && playback.surah?.number == surah.number
  val activeAyahNum = if (isThisSurahPlaying) playback.currentAyahNumber else null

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

  LaunchedEffect(activeAyahNum, surah.number, ayahsState, autoScrollEnabled) {
    val ayahs = (ayahsState as? UiState.Success)?.data ?: return@LaunchedEffect
    if (!autoScrollEnabled || activeAyahNum == null) return@LaunchedEffect
    val ayahIdx = ayahs.indexOfFirst { it.numberInSurah == activeAyahNum }
    if (ayahIdx >= 0) {
      val headerCount =
        if (surah.number != 9 && displayMode != ReaderDisplayMode.TRANSLATION_ONLY) 2 else 1
      listState.animateScrollToItem((ayahIdx + headerCount).coerceAtLeast(0))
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
                    text = "${surah.revelationPlaceSindhi} • ${surah.ayahCount} آيتون",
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
                  onClick = onDecreaseFont,
                  enabled = fontSizeSp > 20,
                  modifier = Modifier.size(44.dp).testTag("font_decrease_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "فونٽ ننڍو ڪريو",
                  )
                }
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer,
                  shape = RoundedCornerShape(10.dp),
                ) {
                  Text(
                    text = "${fontSizeSp}sp",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                  )
                }
                FilledTonalIconButton(
                  onClick = onIncreaseFont,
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

            // Font Size Slider + Auto-Scroll Toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "فونٽ",
                style = topButtonTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Slider(
                value = fontSizeSp.toFloat(),
                onValueChange = { onSetFontSize(it.toInt()) },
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
                label = { Text("آٽو اسڪرول", style = topButtonTextStyle) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  ),
                modifier = Modifier.testTag("auto_scroll_chip"),
              )
            }

            // Screen Display Mode Selector: Arabic Only / Translation Only / Both
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "اسڪرين:",
                style = topButtonTextStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

      // Large Readable Mushaf Content Area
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

            LazyColumn(
              state = listState,
              modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
              contentPadding =
                PaddingValues(
                  start = 16.dp,
                  end = 16.dp,
                  top = if (isImmersiveFullScreen) 58.dp else 14.dp,
                  bottom = 20.dp,
                ),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              item(key = "touch_hold_hint") {
                Surface(
                  color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Info,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "ڪنهن به آيت تي آڱر دٻائي رکڻ سان تلاوت بيهي ويندي ۽ ان جي پوري تفصيل کلندي",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                  }
                }
              }

              if (surah.number != 9 && displayMode != ReaderDisplayMode.TRANSLATION_ONLY) {
                item(key = "bismillah") {
                  Card(
                    shape = RoundedCornerShape(20.dp),
                    colors =
                      CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                      ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                      fontFamily = AmiriFontFamily,
                      fontSize = (fontSizeSp.coerceAtLeast(24)).sp,
                      lineHeight = (fontSizeSp.coerceAtLeast(24) * 1.55f).sp,
                      color = MaterialTheme.colorScheme.primary,
                      textAlign = TextAlign.Center,
                      modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 12.dp),
                    )
                  }
                }
              }

              items(ayahsState.data, key = { it.numberInSurah }) { ayah ->
                val isCurrentAyah = activeAyahNum == ayah.numberInSurah
                Card(
                  shape = RoundedCornerShape(20.dp),
                  colors =
                    CardDefaults.cardColors(
                      containerColor =
                        if (isCurrentAyah) {
                          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                          MaterialTheme.colorScheme.surface
                        }
                    ),
                  border =
                    BorderStroke(
                      width = if (isCurrentAyah) 2.dp else 1.dp,
                      color =
                        if (isCurrentAyah) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                    ),
                  modifier =
                    Modifier.fillMaxWidth()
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    // Top Ayah Corner Strip: Ayah/Phase Badge + Copy Button at corner
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Surface(
                        color =
                          if (isCurrentAyah) MaterialTheme.colorScheme.primary
                          else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                      ) {
                        Text(
                          text =
                            if (isCurrentAyah) {
                              "آيت ${ayah.numberInSurah} • ${playback.currentPhase.sindhiLabel}"
                            } else {
                              "آيت ${ayah.numberInSurah}"
                            },
                          style = MaterialTheme.typography.labelLarge,
                          fontWeight = FontWeight.Bold,
                          color =
                            if (isCurrentAyah) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSecondaryContainer,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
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
                          modifier = Modifier.size(20.dp),
                        )
                      }
                    }

                    if (displayMode != ReaderDisplayMode.TRANSLATION_ONLY) {
                      Text(
                        text = "${ayah.arabicText}  ﴿${ayah.numberInSurah}﴾",
                        fontFamily = AmiriFontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.65f).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }

                    if (displayMode != ReaderDisplayMode.ARABIC_ONLY) {
                      if (displayMode == ReaderDisplayMode.BOTH) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                      }
                      if (effectiveTranslationLang == TranslationLanguage.URDU) {
                        val urduSize =
                          if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY) {
                            (fontSizeSp * 0.78f).coerceIn(18f, 34f)
                          } else {
                            (fontSizeSp * 0.58f).coerceIn(15f, 26f)
                          }
                        Text(
                          text = ayah.urduText?.takeIf { it.isNotBlank() }
                            ?: "اردو ترجمہ دستیاب نہیں",
                          fontFamily = NotoUrduFontFamily,
                          fontSize = urduSize.sp,
                          lineHeight = (urduSize * 1.85f).sp,
                          color = MaterialTheme.colorScheme.primary,
                          textAlign = TextAlign.Start,
                          modifier = Modifier.fillMaxWidth(),
                        )
                      } else {
                        val sindhiSize =
                          if (displayMode == ReaderDisplayMode.TRANSLATION_ONLY) {
                            (fontSizeSp * 0.80f).coerceIn(18f, 34f)
                          } else {
                            (fontSizeSp * 0.60f).coerceIn(15f, 28f)
                          }
                        Text(
                          text = ayah.sindhiText?.takeIf { it.isNotBlank() }
                            ?: "سنڌي ترجمو دستياب نه ٿي سگهيو",
                          fontFamily = NotoSindhiFontFamily,
                          fontSize = sindhiSize.sp,
                          lineHeight = (sindhiSize * 1.55f).sp,
                          color = MaterialTheme.colorScheme.primary,
                          textAlign = TextAlign.Start,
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
                  onPlayCurrent()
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { inspectedAyah = null },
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
              text = "${surah.nameArabic} — آيت نمبر ${currentInspected.numberInSurah}",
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
              onClick = { copyAyahWithTranslation(currentInspected) },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = "ڪاپي ڪريو",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(onClick = { inspectedAyah = null }) {
              Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
            }
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (currentInspected.juz > 0) {
            DetailMetaChip("پارو: ${currentInspected.juz}")
          }
          if (currentInspected.page > 0) {
            DetailMetaChip("صفحو: ${currentInspected.page}")
          }
          if (currentInspected.ruku > 0) {
            DetailMetaChip("رڪوع: ${currentInspected.ruku}")
          }
          if (currentInspected.manzil > 0) {
            DetailMetaChip("منزل: ${currentInspected.manzil}")
          }
          DetailMetaChip("مجموعي آيت: ${currentInspected.globalNumber}")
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
              text = "${currentInspected.arabicText} ﴿${currentInspected.numberInSurah}﴾",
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
              text = currentInspected.sindhiText?.takeIf { it.isNotBlank() }
                ?: "سنڌي ترجمو دستياب ناهي",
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
              text = currentInspected.urduText?.takeIf { it.isNotBlank() }
                ?: "اردو ترجمہ دستیاب نہیں",
              fontFamily = NotoUrduFontFamily,
              fontSize = 18.sp,
              lineHeight = 32.sp,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = {
              val ayahNum = currentInspected.numberInSurah
              inspectedAyah = null
              onPlayFromAyah(ayahNum)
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
              inspectedAyah = null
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
