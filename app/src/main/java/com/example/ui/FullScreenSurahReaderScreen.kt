package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SurahCatalog
import com.example.model.AudioTranslationMode
import com.example.model.AyahItem
import com.example.model.CombinedLanguageMenuOption
import com.example.model.PlaybackPhase
import com.example.model.PlaybackUiState
import com.example.model.ReaderDisplayMode
import com.example.model.RecitationBookmark
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.model.UiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LightGoldenBorder
import com.example.ui.theme.SoftMintButtonBg
import com.example.ui.theme.SoftMintButtonInk
import com.example.ui.theme.SoftRoseButtonBg
import com.example.ui.theme.SoftRoseButtonInk
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FullScreenSurahReaderScreen(
  surah: SurahInfo,
  selectedReciter: Reciter,
  ayahsState: UiState<List<AyahItem>>,
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  displayMode: ReaderDisplayMode,
  wordByWordEnabled: Boolean,
  autoFitFontEnabled: Boolean,
  isImmersiveFullScreen: Boolean,
  autoPhaseFullScreenEnabled: Boolean,
  autoScrollEnabled: Boolean,
  offScreenPlayEnabled: Boolean,
  isAudioMuted: Boolean = false,
  fontSizeSp: Int,
  playback: PlaybackUiState,
  bookmarks: List<RecitationBookmark>,
  isFavoriteSurah: Boolean = false,
  resumeBookmark: RecitationBookmark?,
  pendingTargetAyah: Int?,
  onSetPendingTargetAyah: (Int?) -> Unit,
  onConsumePendingTargetAyah: () -> Unit,
  onToggleBookmark: (AyahItem) -> Unit,
  onToggleFavoriteSelection: () -> Unit = {},
  onSaveResumePositionNow: (AyahItem) -> Unit,
  onUpdateReadingPosition: (AyahItem) -> Unit,
  onBack: () -> Unit,
  onNavigateHome: () -> Unit = onBack,
  onToggleAudioMute: () -> Unit = {},
  onSelectQuickLanguage: (TranslationLanguage) -> Unit = {},
  onCombinedModeClick: (ReaderDisplayMode, TranslationLanguage, AudioTranslationMode) -> Unit = { _, lang, _ ->
    onSelectQuickLanguage(lang)
  },
  onSelectSurah: (SurahInfo) -> Unit,
  onOpenArabicQariPicker: () -> Unit,
  onOpenVoiceSettings: () -> Unit,
  onOpenElevenLabsMore: (() -> Unit)? = null,
  onAskGeminiAboutAyah: (AyahItem) -> Unit,
  onSetWordByWordEnabled: (Boolean) -> Unit,
  onSetAutoFitFontEnabled: (Boolean) -> Unit,
  onSetImmersiveFullScreen: (Boolean) -> Unit,
  onSetAutoPhaseFullScreen: (Boolean) -> Unit,
  onOpenOptions: () -> Unit,
  onIncreaseFont: () -> Unit,
  onDecreaseFont: () -> Unit,
  onPlayFromAyah: (Int) -> Unit,
  onPausePlayback: () -> Unit,
  onResumePlayback: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onTogglePlayPauseAndReportStarted: () -> Boolean,
  onStopPlayback: () -> Unit,
  onReversePlayback: () -> Unit,
  onForwardPlayback: () -> Unit,
  onRetryLoad: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val clipboardManager = LocalClipboardManager.current
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var inspectedAyah by remember { mutableStateOf<AyahItem?>(null) }
  var isControlsMenuExpanded by remember { mutableStateOf(false) }
  var isTopLanguageMenuOpen by remember { mutableStateOf(false) }
  var isImmersiveLanguageMenuOpen by remember { mutableStateOf(false) }
  var isRtlMushafPaging by remember { mutableStateOf(true) }
  val activeCombinedOption =
    remember(displayMode, selectedLanguage, audioMode) {
      CombinedLanguageMenuOption.resolveActive(displayMode, selectedLanguage, audioMode)
    }

  val isThisSurahPlaying = playback.isVisible && playback.surah?.number == surah.number
  val activeAyahNum = if (isThisSurahPlaying) playback.currentAyahNumber else null
  val isAutoPhaseActive =
    autoPhaseFullScreenEnabled &&
      isThisSurahPlaying &&
      (playback.isPlaying || playback.isBuffering || playback.currentAyahNumber != null)
  val baseTranslationLang =
    if (selectedLanguage == TranslationLanguage.NONE) TranslationLanguage.SINDHI
    else selectedLanguage
  val effectiveTranslationLang =
    if (isAutoPhaseActive && playback.currentPhase == PlaybackPhase.TRANSLATION) {
      when (playback.audioMode) {
        AudioTranslationMode.ARABIC_THEN_SINDHI,
        AudioTranslationMode.SINDHI_ONLY -> TranslationLanguage.SINDHI
        AudioTranslationMode.ARABIC_THEN_URDU,
        AudioTranslationMode.URDU_ONLY -> TranslationLanguage.URDU
        AudioTranslationMode.ARABIC_THEN_ENGLISH,
        AudioTranslationMode.ENGLISH_ONLY -> TranslationLanguage.ENGLISH
        AudioTranslationMode.ARABIC_ONLY ->
          if (playback.translationLanguage != TranslationLanguage.NONE) {
            playback.translationLanguage
          } else {
            baseTranslationLang
          }
      }
    } else {
      baseTranslationLang
    }
  val effectiveDisplayMode =
    if (isAutoPhaseActive) {
      when (playback.currentPhase) {
        PlaybackPhase.ARABIC -> ReaderDisplayMode.ARABIC_ONLY
        PlaybackPhase.TRANSLATION -> ReaderDisplayMode.TRANSLATION_ONLY
      }
    } else {
      displayMode
    }
  val rawAyahsList = (ayahsState as? UiState.Success)?.data.orEmpty()
  val expectedFirstGlobal = SurahCatalog.globalAyahNumber(surah.number, 1)
  val isSurahDataMatching =
    rawAyahsList.size == surah.ayahCount &&
      rawAyahsList.firstOrNull()?.globalNumber == expectedFirstGlobal
  val ayahsList = if (isSurahDataMatching) rawAyahsList else emptyList()

  LaunchedEffect(surah.number, ayahsState) {
    if (ayahsState is UiState.Success && !isSurahDataMatching) {
      onRetryLoad()
    }
  }

  val savedBookmarkKeys =
    remember(bookmarks) {
      bookmarks
        .filter { it.bookmarkType == RecitationBookmark.TYPE_SAVED }
        .map { "${it.surahNumber}_${it.ayahNumber}" }
        .toSet()
    }

  LaunchedEffect(Unit) {
    if (wordByWordEnabled) {
      onSetWordByWordEnabled(false)
    }
  }

  LaunchedEffect(surah.number) {
    if (wordByWordEnabled) {
      onSetWordByWordEnabled(false)
    }
  }

  LaunchedEffect(playback.errorMessage) {
    val err = playback.errorMessage
    if (!err.isNullOrBlank()) {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(err)
    }
  }

  fun copyAyahWithTranslation(ayah: AyahItem) {
    val effectiveLang =
      if (selectedLanguage == TranslationLanguage.NONE) TranslationLanguage.SINDHI
      else selectedLanguage
    val translation =
      when (effectiveLang) {
        TranslationLanguage.URDU ->
          ayah.urduText?.takeIf { it.isNotBlank() } ?: ayah.sindhiText.orEmpty()
        TranslationLanguage.ENGLISH ->
          ayah.englishText?.takeIf { it.isNotBlank() } ?: ayah.sindhiText.orEmpty()
        TranslationLanguage.SINDHI,
        TranslationLanguage.NONE ->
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

  // Luminous golden illumination bloom when expanding or entering full-screen reading
  val lightGlowAlpha = remember { Animatable(0f) }
  val lightGlowSpread = remember { Animatable(0.45f) }
  LaunchedEffect(isImmersiveFullScreen) {
    if (isImmersiveFullScreen) {
      lightGlowAlpha.snapTo(0.08f)
      lightGlowSpread.snapTo(0.35f)
      launch {
        lightGlowSpread.animateTo(
          targetValue = 1.20f,
          animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        )
      }
      lightGlowAlpha.animateTo(
        targetValue = 0.72f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
      )
      lightGlowAlpha.animateTo(
        targetValue = 0.22f,
        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
      )
    } else {
      lightGlowAlpha.animateTo(
        targetValue = 0.05f,
        animationSpec = tween(durationMillis = 350),
      )
    }
  }

  key(surah.number, isSurahDataMatching) {
    val initialTargetAyah =
      when {
        isThisSurahPlaying && activeAyahNum != null && (playback.isPlaying || playback.isBuffering) ->
          activeAyahNum
        pendingTargetAyah != null -> pendingTargetAyah
        activeAyahNum != null -> activeAyahNum
        resumeBookmark != null && resumeBookmark.surahNumber.toInt() == surah.number ->
          resumeBookmark.ayahNumber.toInt()
        else -> 1
      }
    val initialPageIndex =
      if (ayahsList.isNotEmpty()) {
        ayahsList.indexOfFirst { it.numberInSurah == initialTargetAyah }.coerceAtLeast(0)
      } else {
        0
      }
    val pagerState =
      rememberPagerState(
        initialPage = initialPageIndex,
        pageCount = { ayahsList.size.coerceAtLeast(1) },
      )
    var pendingPagerUserDrag by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState) {
      pagerState.interactionSource.interactions.collect { interaction ->
        if (interaction is DragInteraction.Start) {
          pendingPagerUserDrag = true
        }
      }
    }

    fun handleExitReader() {
      ayahsList.getOrNull(pagerState.currentPage)?.let(onSaveResumePositionNow)
      onBack()
    }

    fun returnToCurrentPositionFullScreen() {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
      val activePlaybackSurah = playback.surah
      val activePlaybackAyah = playback.currentAyahNumber
      if (playback.isVisible && activePlaybackSurah != null && activePlaybackAyah != null) {
        if (activePlaybackSurah.number != surah.number) {
          onSetPendingTargetAyah(activePlaybackAyah)
          onSelectSurah(activePlaybackSurah)
        } else {
          val idx = ayahsList.indexOfFirst { it.numberInSurah == activePlaybackAyah }
          if (idx in 0 until pagerState.pageCount) {
            scope.launch {
              runCatching { pagerState.animateScrollToPage(idx) }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            }
          }
        }
      } else if (resumeBookmark != null) {
        val savedSurahNum = resumeBookmark.surahNumber.toInt().coerceIn(1, 114)
        val savedAyahNum = resumeBookmark.ayahNumber.toInt().coerceAtLeast(1)
        if (savedSurahNum != surah.number) {
          onSetPendingTargetAyah(savedAyahNum)
          onSelectSurah(SurahCatalog.findSurah(savedSurahNum))
        } else {
          val idx = ayahsList.indexOfFirst { it.numberInSurah == savedAyahNum }
          if (idx in 0 until pagerState.pageCount) {
            scope.launch {
              runCatching { pagerState.animateScrollToPage(idx) }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            }
          }
        }
      }
      onSetImmersiveFullScreen(true)
    }

    BackHandler {
      if (isImmersiveFullScreen) {
        onSetImmersiveFullScreen(false)
      } else {
        handleExitReader()
      }
    }

    LaunchedEffect(
      isThisSurahPlaying,
      playback.isPlaying,
      playback.isBuffering,
      activeAyahNum,
      pendingTargetAyah,
    ) {
      if (
        isThisSurahPlaying &&
          (playback.isPlaying || playback.isBuffering) &&
          activeAyahNum != null &&
          pendingTargetAyah != null
      ) {
        onConsumePendingTargetAyah()
      }
    }

    LaunchedEffect(
      pendingTargetAyah,
      surah.number,
      ayahsList.size,
      isThisSurahPlaying,
      playback.isPlaying,
      activeAyahNum,
    ) {
      val target = pendingTargetAyah
      if (
        target != null &&
          ayahsList.isNotEmpty() &&
          !(isThisSurahPlaying && playback.isPlaying && activeAyahNum != null)
      ) {
        val idx = ayahsList.indexOfFirst { it.numberInSurah == target }
        if (idx in 0 until pagerState.pageCount) {
          if (pagerState.currentPage != idx) {
            runCatching { pagerState.scrollToPage(idx) }
              .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
          }
          onConsumePendingTargetAyah()
        }
      }
    }

    LaunchedEffect(
      activeAyahNum,
      playback.isPlaying,
      playback.isBuffering,
      playback.currentPhase,
      surah.number,
      ayahsList.size,
      ayahsList.firstOrNull()?.globalNumber,
      autoScrollEnabled,
      autoPhaseFullScreenEnabled,
      pagerState.isScrollInProgress,
      pendingPagerUserDrag,
    ) {
      if (!autoScrollEnabled ||
        activeAyahNum == null ||
        ayahsList.isEmpty() ||
        pagerState.pageCount <= 0 ||
        pagerState.isScrollInProgress ||
        pendingPagerUserDrag
      ) {
        return@LaunchedEffect
      }
      val ayahIdx = ayahsList.indexOfFirst { it.numberInSurah == activeAyahNum }
      if (ayahIdx in 0 until pagerState.pageCount && ayahIdx != pagerState.currentPage) {
        val distance = kotlin.math.abs(ayahIdx - pagerState.currentPage)
        runCatching {
          if (distance > 2) {
            pagerState.scrollToPage(ayahIdx)
          } else {
            pagerState.animateScrollToPage(
              page = ayahIdx,
              animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            )
          }
        }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
      }
    }

    LaunchedEffect(
      pagerState.settledPage,
      pagerState.isScrollInProgress,
      surah.number,
      ayahsList.size,
      pendingTargetAyah,
      isThisSurahPlaying,
      playback.isPlaying,
      activeAyahNum,
    ) {
      if (pagerState.isScrollInProgress || pendingTargetAyah != null) return@LaunchedEffect
      val settledAyah = ayahsList.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
      val wasUserDrag = pendingPagerUserDrag
      if (wasUserDrag) {
        pendingPagerUserDrag = false
      }
      if (
        isThisSurahPlaying &&
          playback.isPlaying &&
          activeAyahNum != null &&
          settledAyah.numberInSurah != activeAyahNum
      ) {
        if (wasUserDrag) {
          onPlayFromAyah(settledAyah.numberInSurah)
        }
        return@LaunchedEffect
      }
      onUpdateReadingPosition(settledAyah)
    }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .drawBehind {
          val alpha = lightGlowAlpha.value.coerceIn(0f, 1f)
          if (alpha > 0.01f) {
            val radius = size.maxDimension * 0.78f * lightGlowSpread.value.coerceAtLeast(0.3f)
            drawRect(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      Color(0xFFFFFBE6).copy(alpha = alpha),
                      Color(0xFFFFECB3).copy(alpha = alpha * 0.55f),
                      LightGoldenBorder.copy(alpha = alpha * 0.22f),
                      Color.Transparent,
                    ),
                  center = Offset(size.width * 0.5f, size.height * 0.38f),
                  radius = radius,
                )
            )
          }
        }
        .testTag("fullscreen_reader_screen"),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Clean High-Contrast Top Bar (hidden in Full-Screen mode)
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              IconButton(
                onClick = {
                  ayahsList.getOrNull(pagerState.currentPage)?.let(onSaveResumePositionNow)
                  onNavigateHome()
                },
                modifier = Modifier.size(48.dp).testTag("reader_home_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Home,
                  contentDescription = "هوم پيج",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }

              SurahSelectionDropdownButton(
                selectedSurah = surah,
                onSelectSurah = onSelectSurah,
                modifier = Modifier.weight(1f),
                testTag = "reader_surah_dropdown_button",
              )

              Surface(
                onClick = onToggleAudioMute,
                shape = RoundedCornerShape(12.dp),
                color = if (isAudioMuted) SoftRoseButtonBg else SoftMintButtonBg,
                border =
                  BorderStroke(
                    width = 1.dp,
                    color =
                      if (isAudioMuted) SoftRoseButtonInk.copy(alpha = 0.55f)
                      else SoftMintButtonInk.copy(alpha = 0.55f),
                  ),
                modifier = Modifier.size(48.dp).testTag("reader_speaker_toggle_button"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector =
                      if (isAudioMuted) Icons.AutoMirrored.Rounded.VolumeOff
                      else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription =
                      if (isAudioMuted) "اسپيڪر آف (خاموش مطالعو)" else "اسپيڪر آن",
                    tint = if (isAudioMuted) SoftRoseButtonInk else SoftMintButtonInk,
                    modifier = Modifier.size(23.dp),
                  )
                }
              }

              Box {
                IconButton(
                  onClick = { isTopLanguageMenuOpen = true },
                  modifier = Modifier.size(48.dp).testTag("reader_language_globe_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = "زبان چونڊيو",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(25.dp),
                  )
                }

                DropdownMenu(
                  expanded = isTopLanguageMenuOpen,
                  onDismissRequest = { isTopLanguageMenuOpen = false },
                ) {
                  CombinedLanguageMenuOption.allOptions.forEach { opt ->
                    val isSelected = opt.id == activeCombinedOption.id
                    DropdownMenuItem(
                      modifier = Modifier.testTag("reader_globe_lang_option_${opt.id}"),
                      text = {
                        Text(
                          text = opt.label,
                          fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                      },
                      leadingIcon = {
                        if (isSelected) {
                          Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        }
                      },
                      onClick = {
                        isTopLanguageMenuOpen = false
                        onCombinedModeClick(opt.displayMode, opt.language, opt.audioMode)
                      },
                    )
                  }
                }
              }

              // Corner Menu Button in matching light color — clicking opens all reader control buttons underneath
              Surface(
                onClick = { isControlsMenuExpanded = !isControlsMenuExpanded },
                shape = RoundedCornerShape(12.dp),
                color =
                  if (isControlsMenuExpanded) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.dp, LightGoldenBorder),
                modifier = Modifier.size(48.dp).testTag("reader_controls_menu_button"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector =
                      if (isControlsMenuExpanded) Icons.Rounded.MenuOpen
                      else Icons.Rounded.Menu,
                    contentDescription = "مينيو بٽن",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                  )
                }
              }
            }

            AnimatedVisibility(
              visible = isControlsMenuExpanded,
              enter = expandVertically() + fadeIn(),
              exit = shrinkVertically() + fadeOut(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().testTag("reader_controls_expanded_panel"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                // Row 1: Word-by-Word/Plain toggle + Font -/Auto/+ + Options button (same light colors & sizes)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Surface(
                    onClick = { onSetWordByWordEnabled(!wordByWordEnabled) },
                    shape = RoundedCornerShape(12.dp),
                    color =
                      if (wordByWordEnabled) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor =
                      if (wordByWordEnabled) MaterialTheme.colorScheme.onPrimary
                      else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier =
                      Modifier.weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("reader_word_mode_toggle"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Tag,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Spacer(Modifier.width(4.dp))
                      Text(
                        text = if (wordByWordEnabled) "لفظ بہ لفظ" else "سادو ترجمو",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  FilledTonalIconButton(
                    onClick = {
                      onSetAutoFitFontEnabled(false)
                      onDecreaseFont()
                    },
                    enabled = fontSizeSp > 20,
                    modifier = Modifier.size(48.dp).testTag("font_decrease_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Remove,
                      contentDescription = "اکر ننڍا ڪريو",
                    )
                  }

                  Surface(
                    onClick = { onSetAutoFitFontEnabled(!autoFitFontEnabled) },
                    color =
                      if (autoFitFontEnabled) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier =
                      Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 48.dp)
                        .testTag("auto_fit_font_badge"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.FormatSize,
                        contentDescription = null,
                        tint =
                          if (autoFitFontEnabled) MaterialTheme.colorScheme.onPrimary
                          else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(15.dp),
                      )
                      Spacer(Modifier.width(3.dp))
                      Text(
                        text = if (autoFitFontEnabled) "آٽو" else "$fontSizeSp",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        color =
                          if (autoFitFontEnabled) MaterialTheme.colorScheme.onPrimary
                          else MaterialTheme.colorScheme.onSurface,
                      )
                    }
                  }

                  FilledTonalIconButton(
                    onClick = {
                      onSetAutoFitFontEnabled(false)
                      onIncreaseFont()
                    },
                    enabled = fontSizeSp < 48,
                    modifier = Modifier.size(48.dp).testTag("font_increase_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = "اکر وڏا ڪريو",
                    )
                  }

                  Surface(
                    onClick = onOpenOptions,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier =
                      Modifier.defaultMinSize(minWidth = 68.dp, minHeight = 48.dp)
                        .testTag("reader_top_options_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.Center,
                    ) {
                      Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(4.dp))
                      Text(
                        text = "آپشن",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    }
                  }
                }

                // Row 2: Quick Arabic Qari Voices + ElevenLabs Voice ID (same light colors & sizes)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Surface(
                    onClick = onOpenArabicQariPicker,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier =
                      Modifier.weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("reader_arabic_qari_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                      Text(
                        text = "عربي قاري: ${selectedReciter.name}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  Surface(
                    onClick = onOpenVoiceSettings,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier =
                      Modifier.defaultMinSize(minHeight = 48.dp)
                        .testTag("reader_elevenlabs_voice_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Text(
                        text = "ElevenLabs ID",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    }
                  }
                }

                // Row 3: Status line + Auto Arabic/Translation Fullscreen + Fullscreen button
                val voiceIndicator =
                  if (playback.useElevenLabsForSindhi && !playback.activeVoiceName.isNullOrBlank()) {
                    " • ElevenLabs: ${playback.activeVoiceName}"
                  } else {
                    ""
                  }
                val screenLabel =
                  if (effectiveDisplayMode == ReaderDisplayMode.TRANSLATION_ONLY) {
                    "صرف ${effectiveTranslationLang.sindhiLabel}"
                  } else {
                    effectiveDisplayMode.sindhiLabel
                  }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text =
                      "اسڪرين: $screenLabel • آڊيو: ${audioMode.shortLabel}$voiceIndicator • آيت ${(pagerState.currentPage + 1).coerceAtMost(surah.ayahCount)}/${surah.ayahCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )

                  Surface(
                    onClick = { isRtlMushafPaging = !isRtlMushafPaging },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, LightGoldenBorder),
                    modifier =
                      Modifier.defaultMinSize(minHeight = 48.dp)
                        .testTag("reader_paging_direction_toggle"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = "پنو تبديل رخ",
                        modifier = Modifier.size(15.dp),
                      )
                      Text(
                        text = if (isRtlMushafPaging) "ساڄو (RTL)" else "کاٻو (LTR)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    }
                  }

                  Surface(
                    onClick = { onSetAutoPhaseFullScreen(!autoPhaseFullScreenEnabled) },
                    shape = RoundedCornerShape(12.dp),
                    color =
                      if (autoPhaseFullScreenEnabled) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor =
                      if (autoPhaseFullScreenEnabled) MaterialTheme.colorScheme.onPrimary
                      else MaterialTheme.colorScheme.onSurface,
                    border =
                      BorderStroke(
                        width = if (autoPhaseFullScreenEnabled) 1.5.dp else 1.dp,
                        color =
                          if (autoPhaseFullScreenEnabled) MaterialTheme.colorScheme.secondary
                          else MaterialTheme.colorScheme.outline,
                      ),
                    modifier =
                      Modifier.defaultMinSize(minHeight = 48.dp)
                        .testTag("auto_phase_fullscreen_toggle"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "عربي ۽ ترجمو خودڪار فل اسڪرين",
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text = "عربي ⇄ ترجمو",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }

                  FilledTonalIconButton(
                    onClick = { onSetImmersiveFullScreen(true) },
                    modifier = Modifier.size(48.dp).testTag("toggle_immersive_fullscreen_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Fullscreen,
                      contentDescription = "فل اسڪرين",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(26.dp),
                    )
                  }
                }
              }
            }

            val otherPlayingSurah = playback.surah
            if (
              playback.isVisible &&
                !playback.isStopped &&
                otherPlayingSurah != null &&
                otherPlayingSurah.number != surah.number
            ) {
              Surface(
                onClick = ::returnToCurrentPositionFullScreen,
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LightGoldenBorder),
                modifier = Modifier.fillMaxWidth().testTag("reader_other_surah_playing_banner"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text =
                      "تلاوت: ${otherPlayingSurah.nameArabic} (آيت ${playback.currentAyahNumber ?: 1}) ھلي پئي",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "کوليو",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
              }
            }

            var isPlaybackErrorDismissed by remember(playback.errorMessage) { mutableStateOf(false) }
            if (!playback.errorMessage.isNullOrBlank() && !isPlaybackErrorDismissed) {
              Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("reader_playback_error_banner"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = playback.errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(
                    onClick = { isPlaybackErrorDismissed = true },
                    modifier = Modifier.size(28.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = "بند ڪريو",
                      tint = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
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
        when {
          ayahsState is UiState.Loading || (ayahsState is UiState.Success && !isSurahDataMatching) -> {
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

          ayahsState is UiState.Error -> {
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

          ayahsState is UiState.Success -> {
            val pagerDirection =
              if (isRtlMushafPaging) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides pagerDirection) {
              HorizontalPager(
                state = pagerState,
                key = { pageIndex ->
                  val item = ayahsList.getOrNull(pageIndex)
                  "${surah.number}_${item?.numberInSurah ?: pageIndex}"
                },
                modifier = Modifier.fillMaxSize().testTag("single_ayah_full_pager"),
              ) { pageIndex ->
                val ayah = ayahsList.getOrNull(pageIndex) ?: return@HorizontalPager
                val isCurrentAyah = activeAyahNum == ayah.numberInSurah
                val pageScrollState = rememberScrollState()
                LaunchedEffect(ayah.numberInSurah, effectiveDisplayMode, effectiveTranslationLang) {
                  if (pageScrollState.value != 0) {
                    pageScrollState.scrollTo(0)
                  }
                }

                Box(
                  modifier =
                    Modifier.fillMaxSize()
                      .mushafPageTurn(pagerState, pageIndex, isRtl = isRtlMushafPaging)
                      .padding(
                        start = 8.dp,
                        end = 8.dp,
                        top = if (isImmersiveFullScreen) 52.dp else 6.dp,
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
                          onClick = {
                            if (isImmersiveFullScreen) {
                              onSetImmersiveFullScreen(false)
                            } else {
                              onPlayFromAyah(ayah.numberInSurah)
                              onSetImmersiveFullScreen(true)
                            }
                          },
                          onLongClick = { returnToCurrentPositionFullScreen() },
                        )
                        .testTag("ayah_card_${ayah.numberInSurah}"),
                  ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                      // Subtle Mushaf spine shadow along the bound edge (Right edge in RTL, Left edge in LTR)
                      Box(
                        modifier =
                          Modifier.align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(7.dp)
                            .background(
                              Brush.horizontalGradient(
                                colors =
                                  listOf(
                                    LightGoldenBorder.copy(alpha = 0.34f),
                                    Color.Transparent,
                                  )
                              )
                            )
                      )

                      Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                      ) {
                        // Top Header Line stays RTL for Sindhi labels & action icons
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                          val isAyahBookmarked =
                            "${surah.number}_${ayah.numberInSurah}" in savedBookmarkKeys
                          Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                          ) {
                            Row(
                              modifier = Modifier.weight(1f),
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                              Text(
                                text = "سورة ${surah.number}",
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.testTag("surah_number_badge_${ayah.numberInSurah}"),
                              )

                              Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, LightGoldenBorder),
                                modifier = Modifier.testTag("ayah_number_badge_${ayah.numberInSurah}"),
                              ) {
                                Text(
                                  text = "آيت ${ayah.numberInSurah}/${ayahsList.size}",
                                  style = MaterialTheme.typography.labelLarge,
                                  fontSize = 13.5.sp,
                                  fontWeight = FontWeight.ExtraBold,
                                  color = MaterialTheme.colorScheme.primary,
                                  maxLines = 1,
                                  softWrap = false,
                                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                              }
                            }

                            Row(
                              verticalAlignment = Alignment.CenterVertically,
                            ) {
                              IconButton(
                                onClick = onToggleFavoriteSelection,
                                modifier =
                                  Modifier.size(48.dp)
                                    .testTag("favorite_ayah_button_${ayah.numberInSurah}"),
                              ) {
                                Icon(
                                  imageVector =
                                    if (isFavoriteSurah) Icons.Rounded.Favorite
                                    else Icons.Outlined.FavoriteBorder,
                                  contentDescription = "پسنديده",
                                  tint =
                                    if (isFavoriteSurah) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                                  modifier = Modifier.size(22.dp),
                                )
                              }

                              IconButton(
                                onClick = { copyAyahWithTranslation(ayah) },
                                modifier =
                                  Modifier.size(48.dp)
                                    .testTag("copy_ayah_button_${ayah.numberInSurah}"),
                              ) {
                                Icon(
                                  imageVector = Icons.Rounded.ContentCopy,
                                  contentDescription = "عربي ۽ ترجمو ڪاپي ڪريو",
                                  tint = MaterialTheme.colorScheme.primary,
                                  modifier = Modifier.size(22.dp),
                                )
                              }

                              IconButton(
                                onClick = { onToggleBookmark(ayah) },
                                modifier =
                                  Modifier.size(48.dp)
                                    .testTag("bookmark_ayah_button_${ayah.numberInSurah}"),
                              ) {
                                Icon(
                                  imageVector =
                                    if (isAyahBookmarked) Icons.Rounded.Bookmark
                                    else Icons.Outlined.BookmarkBorder,
                                  contentDescription = "آيت نشاني طور محفوظ ڪريو",
                                  tint =
                                    if (isAyahBookmarked) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary,
                                  modifier = Modifier.size(22.dp),
                                )
                              }
                            }
                          }
                        }

                    // Main Full-Page Single Ayah Body: plain or live-matched word-by-word with Auto-Fit
                    SingleAyahWordBody(
                      ayah = ayah,
                      surahNumber = surah.number,
                      isFirstPage = pageIndex == 0,
                      displayMode = effectiveDisplayMode,
                      effectiveTranslationLang = effectiveTranslationLang,
                      autoFitFontEnabled = autoFitFontEnabled,
                      underlineWordsEnabled = wordByWordEnabled,
                      wordNumberingEnabled = wordByWordEnabled,
                      manualFontSizeSp = fontSizeSp,
                      pageScrollState = pageScrollState,
                      isCurrentAyahPlaying =
                        isCurrentAyah && playback.isPlaying && !playback.isBuffering,
                      playbackPositionMs =
                        if (wordByWordEnabled && isCurrentAyah) playback.positionMs else 0L,
                      playbackDurationMs =
                        if (wordByWordEnabled && isCurrentAyah) playback.durationMs else 0L,
                      playbackPhase = playback.currentPhase,
                      isImmersiveFullScreen = isImmersiveFullScreen,
                      onFullScreenTouch = { onSetImmersiveFullScreen(false) },
                      onLongPressReturnCurrent = ::returnToCurrentPositionFullScreen,
                      onQuietWordByWord = { onSetWordByWordEnabled(false) },
                      onEnableWordByWord = { onSetWordByWordEnabled(true) },
                      modifier = Modifier.weight(1f),
                    )

                    // Bottom hint strip on each page: tap center for full Ayah details + quick prev/next page buttons
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      FilledTonalIconButton(
                        onClick = {
                          if (pageIndex > 0 && pageIndex - 1 < pagerState.pageCount) {
                            val prevAyah = ayahsList.getOrNull(pageIndex - 1)
                            scope.launch {
                              runCatching { pagerState.animateScrollToPage(pageIndex - 1) }
                                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                            }
                            if (isThisSurahPlaying && playback.isPlaying && prevAyah != null) {
                              onPlayFromAyah(prevAyah.numberInSurah)
                            }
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

                      Surface(
                        onClick = {
                          onPausePlayback()
                          inspectedAyah = ayah
                        },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        modifier =
                          Modifier.weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 4.dp)
                            .testTag("ayah_details_button_${ayah.numberInSurah}"),
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                          modifier = Modifier.padding(horizontal = 6.dp),
                        ) {
                          Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = "آيت جو تفصيل",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                          )
                          Text(
                            text =
                              if (wordByWordEnabled) "لفظ بہ لفظ تفصيل • ٽيپ: هتان هلايو"
                              else "آيت جو تفصيل • ٽيپ: هتان هلايو",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                          )
                        }
                      }

                      FilledTonalIconButton(
                        onClick = {
                          if (pageIndex < ayahsList.lastIndex && pageIndex + 1 < pagerState.pageCount) {
                            val nextAyah = ayahsList.getOrNull(pageIndex + 1)
                            scope.launch {
                              runCatching { pagerState.animateScrollToPage(pageIndex + 1) }
                                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                            }
                            if (isThisSurahPlaying && playback.isPlaying && nextAyah != null) {
                              onPlayFromAyah(nextAyah.numberInSurah)
                            }
                          }
                        },
                        enabled = pageIndex < ayahsList.lastIndex,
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
      }
      }

      // Unified Simple 5-Button Footer in Normal Reader Mode (hidden in Full-Screen mode)
      AnimatedVisibility(
        visible = !isImmersiveFullScreen,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        SimpleMainFooterBar(
          isPlaying = playback.isPlaying && isThisSurahPlaying && playback.reciter?.id == selectedReciter.id,
          isFullScreenActive = isImmersiveFullScreen,
          onPlayPause = {
            val visibleAyah = ayahsList.getOrNull(pagerState.currentPage)?.numberInSurah ?: 1
            val sameQariAndSurah =
              isThisSurahPlaying &&
                playback.reciter?.id == selectedReciter.id &&
                playback.audioMode == audioMode
            if (playback.isPlaying && sameQariAndSurah) {
              onPausePlayback()
            } else if (
              sameQariAndSurah &&
              !playback.isStopped &&
              playback.currentAyahNumber == visibleAyah
            ) {
              onResumePlayback()
              onSetImmersiveFullScreen(true)
            } else {
              onPlayFromAyah(visibleAyah)
              onSetImmersiveFullScreen(true)
            }
          },
          onStop = onStopPlayback,
          onReverse = {
            if (isThisSurahPlaying && playback.reciter?.id == selectedReciter.id) {
              onReversePlayback()
            } else {
              val prevPage = (pagerState.currentPage - 1).coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
              if (prevPage < pagerState.pageCount) {
                scope.launch {
                  runCatching { pagerState.animateScrollToPage(prevPage) }
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                }
              }
              val prevAyah = ayahsList.getOrNull(prevPage)?.numberInSurah ?: 1
              onPlayFromAyah(prevAyah)
            }
          },
          onForward = {
            if (isThisSurahPlaying && playback.reciter?.id == selectedReciter.id) {
              onForwardPlayback()
            } else {
              val nextPage =
                (pagerState.currentPage + 1).coerceIn(0, (ayahsList.lastIndex).coerceAtLeast(0))
              if (nextPage < pagerState.pageCount) {
                scope.launch {
                  runCatching { pagerState.animateScrollToPage(nextPage) }
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
                }
              }
              val nextAyah = ayahsList.getOrNull(nextPage)?.numberInSurah ?: 1
              onPlayFromAyah(nextAyah)
            }
          },
          onToggleScreenSize = { onSetImmersiveFullScreen(!isImmersiveFullScreen) },
          onOpenOptions = onOpenOptions,
          onOpenElevenLabsMore = onOpenElevenLabsMore,
        )
      }
    }

    // Corner Controls visible in Full-Screen mode: TopStart (Home + Globe Language) & TopEnd (Exit Fullscreen)
    if (isImmersiveFullScreen) {
      Row(
        modifier =
          Modifier.align(Alignment.TopStart)
            .statusBarsPadding()
            .padding(top = 4.dp, start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            ayahsList.getOrNull(pagerState.currentPage)?.let(onSaveResumePositionNow)
            onNavigateHome()
          },
          modifier = Modifier.size(48.dp).testTag("immersive_home_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Home,
            contentDescription = "هوم پيج",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp),
          )
        }

        IconButton(
          onClick = onToggleAudioMute,
          modifier = Modifier.size(48.dp).testTag("immersive_speaker_toggle_button"),
        ) {
          Icon(
            imageVector =
              if (isAudioMuted) Icons.AutoMirrored.Rounded.VolumeOff
              else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = if (isAudioMuted) "اسپيڪر آف" else "اسپيڪر آن",
            tint = if (isAudioMuted) SoftRoseButtonInk else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
          )
        }

        Box {
          IconButton(
            onClick = { isImmersiveLanguageMenuOpen = true },
            modifier = Modifier.size(48.dp).testTag("immersive_language_globe_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Public,
              contentDescription = "زبان چونڊيو",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(25.dp),
            )
          }

          DropdownMenu(
            expanded = isImmersiveLanguageMenuOpen,
            onDismissRequest = { isImmersiveLanguageMenuOpen = false },
          ) {
            CombinedLanguageMenuOption.allOptions.forEach { opt ->
              val isSelected = opt.id == activeCombinedOption.id
              DropdownMenuItem(
                modifier = Modifier.testTag("immersive_globe_lang_option_${opt.id}"),
                text = {
                  Text(
                    text = opt.label,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  )
                },
                leadingIcon = {
                  if (isSelected) {
                    Icon(
                      imageVector = Icons.Rounded.Check,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                },
                onClick = {
                  isImmersiveLanguageMenuOpen = false
                  onCombinedModeClick(opt.displayMode, opt.language, opt.audioMode)
                },
              )
            }
          }
        }
      }

      IconButton(
        onClick = { onSetImmersiveFullScreen(false) },
        modifier =
          Modifier.align(Alignment.TopEnd)
            .statusBarsPadding()
            .padding(top = 4.dp, end = 8.dp)
            .size(48.dp)
            .testTag("exit_immersive_fullscreen_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.FullscreenExit,
          contentDescription = "نارمل اسڪرين",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(28.dp),
        )
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = if (isImmersiveFullScreen) 16.dp else 82.dp),
    )
  }
  }

  // Full Ayah Details Bottom Sheet opened when holding finger on an Ayah
  val currentInspected = inspectedAyah
  if (currentInspected != null) {
    AyahDetailsBottomSheet(
      surah = surah,
      ayah = currentInspected,
      underlineWordsEnabled = wordByWordEnabled,
      onCopyAyah = ::copyAyahWithTranslation,
      onPlayFromAyah = onPlayFromAyah,
      onResumePlayback = onResumePlayback,
      onAskGeminiAboutAyah = onAskGeminiAboutAyah,
      onDismiss = { inspectedAyah = null },
    )
  }
}

