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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DownloadForOffline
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
import com.example.model.DownloadState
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

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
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
  isSurahDownloaded: Boolean = false,
  downloadState: DownloadState? = null,
  resumeBookmark: RecitationBookmark?,
  pendingTargetAyah: Int?,
  onSetPendingTargetAyah: (Int?) -> Unit,
  onConsumePendingTargetAyah: () -> Unit,
  onToggleBookmark: (AyahItem) -> Unit,
  onToggleFavoriteSelection: () -> Unit = {},
  onDownloadSurah: () -> Unit = {},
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
  onFixPronunciation: (Int) -> Unit = {},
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
  var copyDialogAyahNumber by remember { mutableStateOf<Int?>(null) }
  val appContext = androidx.compose.ui.platform.LocalContext.current
  var isTopLanguageMenuOpen by remember { mutableStateOf(false) }
  var isImmersiveLanguageMenuOpen by remember { mutableStateOf(false) }
  val activeCombinedOption =
    remember(displayMode, selectedLanguage, audioMode) {
      CombinedLanguageMenuOption.resolveActive(displayMode, selectedLanguage, audioMode)
    }

  var isRtlMushafPaging by remember { mutableStateOf(true) }
  var manualSeparatePhase by remember { mutableStateOf(PlaybackPhase.ARABIC) }

  val isThisSurahPlaying = playback.isVisible && playback.surah?.number == surah.number
  val activeAyahNum = if (isThisSurahPlaying) playback.currentAyahNumber else null
  val isAutoPhaseActive =
    autoPhaseFullScreenEnabled &&
      isThisSurahPlaying &&
      (playback.isPlaying || playback.isBuffering || playback.currentAyahNumber != null)

  LaunchedEffect(isThisSurahPlaying, playback.isPlaying, playback.currentPhase) {
    if (isThisSurahPlaying && playback.isPlaying) {
      manualSeparatePhase = playback.currentPhase
    }
  }

  val baseTranslationLang =
    if (selectedLanguage == TranslationLanguage.NONE) TranslationLanguage.SINDHI
    else selectedLanguage
  val effectiveTranslationLang =
    if (isThisSurahPlaying && playback.currentPhase == PlaybackPhase.TRANSLATION) {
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
    when {
      isAutoPhaseActive ->
        when (playback.currentPhase) {
          PlaybackPhase.ARABIC -> ReaderDisplayMode.ARABIC_ONLY
          PlaybackPhase.TRANSLATION -> ReaderDisplayMode.TRANSLATION_ONLY
        }
      autoPhaseFullScreenEnabled && displayMode == ReaderDisplayMode.BOTH ->
        when (manualSeparatePhase) {
          PlaybackPhase.ARABIC -> ReaderDisplayMode.ARABIC_ONLY
          PlaybackPhase.TRANSLATION -> ReaderDisplayMode.TRANSLATION_ONLY
        }
      else -> displayMode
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
    val initialAyahIndex =
      if (ayahsList.isNotEmpty()) {
        ayahsList.indexOfFirst { it.numberInSurah == initialTargetAyah }.coerceAtLeast(0)
      } else {
        0
      }
    val pagerState =
      rememberPagerState(
        initialPage = initialAyahIndex,
        pageCount = { ayahsList.size.coerceAtLeast(1) },
      )

    fun currentVisibleAyah(): AyahItem? = ayahsList.getOrNull(pagerState.currentPage)

    fun handleExitReader() {
      currentVisibleAyah()?.let(onSaveResumePositionNow)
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
          if (idx >= 0) {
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
          if (idx >= 0) {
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

    // Snap immediately to pending target Ayah when loaded
    LaunchedEffect(pendingTargetAyah, ayahsList.size) {
      val target = pendingTargetAyah
      if (target != null && ayahsList.isNotEmpty()) {
        val idx = ayahsList.indexOfFirst { it.numberInSurah == target }
        if (idx >= 0) {
          runCatching { pagerState.scrollToPage(idx) }
          onConsumePendingTargetAyah()
        }
      }
    }

    // Auto-flip cleanly (flat, no 3D flapping) along with audio recitation
    LaunchedEffect(
      activeAyahNum,
      playback.isPlaying,
      playback.isBuffering,
      autoScrollEnabled,
      ayahsList.size,
    ) {
      if (!autoScrollEnabled || activeAyahNum == null || ayahsList.isEmpty()) {
        return@LaunchedEffect
      }
      val ayahIdx = ayahsList.indexOfFirst { it.numberInSurah == activeAyahNum }
      if (ayahIdx >= 0 && pagerState.currentPage != ayahIdx) {
        runCatching {
          pagerState.animateScrollToPage(ayahIdx)
        }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
      }
    }

    // Update reading position on page change
    LaunchedEffect(pagerState, ayahsList) {
      snapshotFlow { pagerState.currentPage }
        .collect { pageIdx ->
          ayahsList.getOrNull(pageIdx)?.let(onUpdateReadingPosition)
        }
    }

    // If user manually drags pager while playing, sync recitation to the newly selected page
    var hasUserDragged by remember { mutableStateOf(false) }
    LaunchedEffect(pagerState.interactionSource) {
      pagerState.interactionSource.interactions.collect { interaction ->
        when (interaction) {
          is DragInteraction.Start -> hasUserDragged = true
          is DragInteraction.Cancel -> hasUserDragged = false
          else -> Unit
        }
      }
    }
    LaunchedEffect(pagerState, ayahsList, isThisSurahPlaying, playback.isPlaying) {
      snapshotFlow { pagerState.settledPage }
        .collect { settled ->
          if (hasUserDragged) {
            hasUserDragged = false
            val targetAyah = ayahsList.getOrNull(settled)?.numberInSurah
            if (
              targetAyah != null &&
                isThisSurahPlaying &&
                playback.isPlaying &&
                targetAyah != playback.currentAyahNumber
            ) {
              onPlayFromAyah(targetAyah)
            }
          }
        }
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
                  currentVisibleAyah()?.let(onSaveResumePositionNow)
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
                  val langList = listOf(
                    Triple(TranslationLanguage.ENGLISH, "English (Default)", "English translation & UI"),
                    Triple(TranslationLanguage.SINDHI, "سنڌي (Sindhi)", "سنڌي ترجمو ۽ ايپ جي ٻولي"),
                    Triple(TranslationLanguage.URDU, "اردو (Urdu)", "اردو ترجمہ اور ایپ کی زبان"),
                  )
                  langList.forEach { (lang, label, subtitle) ->
                    val isSelected = selectedLanguage == lang
                    DropdownMenuItem(
                      modifier = Modifier.testTag("reader_globe_lang_${lang.code}"),
                      text = {
                        Column {
                          Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color =
                              if (isSelected) MaterialTheme.colorScheme.primary
                              else MaterialTheme.colorScheme.onSurface,
                          )
                          Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      },
                      leadingIcon = {
                        if (isSelected) {
                          Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                          )
                        } else {
                          Spacer(Modifier.size(24.dp))
                        }
                      },
                      onClick = {
                        isTopLanguageMenuOpen = false
                        onSelectQuickLanguage(lang)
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
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFE0F2FE),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                    modifier =
                      Modifier.defaultMinSize(minHeight = 48.dp)
                        .testTag("reader_highlighter_legend"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Box(
                        modifier =
                          Modifier.size(11.dp)
                            .background(Color(0xFF38BDF8), CircleShape)
                      )
                      Box(
                        modifier =
                          Modifier.size(11.dp)
                            .background(Color(0xFFFACC15), CircleShape)
                      )
                      Text(
                        text = when (selectedLanguage) {
                          TranslationLanguage.ENGLISH -> "Sky / Yellow"
                          TranslationLanguage.URDU -> "عربی نیلا / ییلو"
                          TranslationLanguage.SINDHI, TranslationLanguage.NONE -> "عربي نيرو / ييلو"
                        },
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0C4A6E),
                        maxLines = 1,
                      )
                    }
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

                // Row 2b: Quick Favorite & Offline Download Actions
                val isDownloadedSurah = isSurahDownloaded || downloadState is DownloadState.Downloaded
                val isDownloadingSurah = downloadState is DownloadState.Downloading
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Surface(
                    onClick = onToggleFavoriteSelection,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isFavoriteSurah) SoftRoseButtonBg else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (isFavoriteSurah) SoftRoseButtonInk else MaterialTheme.colorScheme.onSecondaryContainer,
                    border = BorderStroke(1.dp, if (isFavoriteSurah) SoftRoseButtonInk.copy(alpha = 0.5f) else LightGoldenBorder),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("reader_top_fav_toggle_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = if (isFavoriteSurah) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavoriteSurah) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                      )
                      Text(
                        text = if (isFavoriteSurah) "پسنديده (محفوظ)" else "پسنديده لڳايو",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    }
                  }

                  Surface(
                    onClick = onDownloadSurah,
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDownloadedSurah) SoftMintButtonBg else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (isDownloadedSurah) SoftMintButtonInk else MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(1.dp, if (isDownloadedSurah) SoftMintButtonInk.copy(alpha = 0.5f) else LightGoldenBorder),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("reader_top_download_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      if (isDownloadingSurah) {
                        CircularProgressIndicator(
                          progress = { (downloadState as DownloadState.Downloading).progress },
                          modifier = Modifier.size(16.dp),
                          strokeWidth = 2.dp,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      } else {
                        Icon(
                          imageVector = if (isDownloadedSurah) Icons.Rounded.CheckCircle else Icons.Rounded.DownloadForOffline,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      Text(
                        text = when {
                          isDownloadingSurah -> "ڊائون لوڊ ٿي رهيو آهي..."
                          isDownloadedSurah -> "آف لائن تيار آهي"
                          else -> "آف لائن ڊائون لوڊ"
                        },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    }
                  }
                }

                // Row 3: Status line + Separate Arabic/Translation Toggle + Fullscreen button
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
                      "اسڪرين: $screenLabel • آڊيو: ${audioMode.shortLabel}$voiceIndicator • پيج ${(pagerState.currentPage + 1).coerceAtMost(ayahsList.size.coerceAtLeast(1))}/${surah.ayahCount}",
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )

                  Surface(
                    onClick = { onSetAutoPhaseFullScreen(!autoPhaseFullScreenEnabled) },
                    shape = RoundedCornerShape(12.dp),
                    color =
                      if (autoPhaseFullScreenEnabled) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor =
                      if (autoPhaseFullScreenEnabled) MaterialTheme.colorScheme.onPrimary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    border = BorderStroke(1.dp, LightGoldenBorder),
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
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                      Text(
                        text =
                          when (selectedLanguage) {
                            TranslationLanguage.ENGLISH -> "Separate"
                            TranslationLanguage.URDU -> "عربی ⇄ ترجمہ"
                            TranslationLanguage.SINDHI,
                            TranslationLanguage.NONE -> "عربي ⇄ ترجمو"
                          },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                      )
                    }
                  }

                  Surface(
                    onClick = {
                      scope.launch { pagerState.animateScrollToPage(0) }
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, LightGoldenBorder),
                    modifier =
                      Modifier.defaultMinSize(minHeight = 48.dp)
                        .testTag("reader_scroll_to_top_button"),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = "شروع",
                        modifier = Modifier.size(15.dp),
                      )
                      Text(
                        text = "شروع",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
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
            val pagingLayoutDir =
              if (isRtlMushafPaging) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides pagingLayoutDir) {
              HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize().testTag("ayah_horizontal_pager"),
              ) { pageIndex ->
                val ayah = ayahsList.getOrNull(pageIndex) ?: return@HorizontalPager
                val isCurrentAyah = (isThisSurahPlaying && activeAyahNum == ayah.numberInSurah)
                val isCurrentAyahPlaying =
                  isCurrentAyah && playback.isPlaying && !playback.isBuffering
                val isAyahBookmarked = "${surah.number}_${ayah.numberInSurah}" in savedBookmarkKeys
                val activeDisplayPhase =
                  if (isCurrentAyah && !playback.isStopped) {
                    playback.currentPhase
                  } else {
                    manualSeparatePhase
                  }
                val isArabicBorder =
                  when {
                    isCurrentAyah -> activeDisplayPhase == PlaybackPhase.ARABIC
                    effectiveDisplayMode == ReaderDisplayMode.ARABIC_ONLY -> true
                    else -> false
                  }
                val isTranslationBorder =
                  when {
                    isCurrentAyah -> activeDisplayPhase == PlaybackPhase.TRANSLATION
                    effectiveDisplayMode == ReaderDisplayMode.TRANSLATION_ONLY -> true
                    else -> false
                  }
                val cardBorderColor =
                  when {
                    isArabicBorder -> Color(0xFFC9A24D) // Golden Arabic page border
                    isTranslationBorder -> Color(0xFFC9A24D) // Golden Translation page border
                    else -> Color(0xFFC9A24D).copy(alpha = 0.75f)
                  }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                  Box(
                    modifier =
                      Modifier.fillMaxSize()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Box(
                      modifier =
                        Modifier.fillMaxSize()
                          .widthIn(max = 760.dp)
                          .border(
                            BorderStroke(1.5.dp, Color(0xFFE3CB8F)),
                            RoundedCornerShape(26.dp),
                          )
                          .padding(4.dp),
                    ) {
                    Card(
                      shape = RoundedCornerShape(22.dp),
                      colors =
                        CardDefaults.cardColors(
                          containerColor = MaterialTheme.colorScheme.surface,
                        ),
                      border =
                        BorderStroke(
                          width = if (isCurrentAyah) 2.5.dp else 2.dp,
                          color = cardBorderColor,
                        ),
                      elevation =
                        CardDefaults.cardElevation(
                          defaultElevation = if (isCurrentAyah) 5.dp else 2.dp,
                        ),
                      modifier =
                        Modifier.fillMaxSize()
                          .widthIn(max = 760.dp)
                          .combinedClickable(
                            onClick = {
                              // Tapping anywhere on the page toggles between clean full page and normal mode!
                              onSetImmersiveFullScreen(!isImmersiveFullScreen)
                            },
                          )
                          .testTag("ayah_page_card_${ayah.numberInSurah}"),
                    ) {
                      Column(
                        modifier =
                          Modifier.fillMaxSize()
                            .padding(
                              horizontal = 10.dp,
                              vertical = if (isImmersiveFullScreen) 14.dp else 6.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        // Top Compact Header Inside Card (Hidden in Full Page mode for 100% clean reading)
                        AnimatedVisibility(
                          visible = !isImmersiveFullScreen,
                          enter = expandVertically() + fadeIn(),
                          exit = shrinkVertically() + fadeOut(),
                        ) {
                          Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                          ) {
                            Row(
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                              IconButton(
                                onClick = { onToggleBookmark(ayah) },
                                modifier =
                                  Modifier.size(48.dp)
                                    .testTag("bookmark_btn_${ayah.numberInSurah}"),
                              ) {
                                Icon(
                                  imageVector =
                                    if (isAyahBookmarked) Icons.Rounded.Bookmark
                                    else Icons.Outlined.BookmarkBorder,
                                  contentDescription = "بڪ مارڪ",
                                  tint =
                                    if (isAyahBookmarked) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary,
                                  modifier = Modifier.size(22.dp),
                                )
                              }

                              IconButton(
                                onClick = { copyDialogAyahNumber = ayah.numberInSurah },
                                modifier =
                                  Modifier.size(48.dp).testTag("copy_btn_${ayah.numberInSurah}"),
                              ) {
                                Icon(
                                  imageVector = Icons.Rounded.ContentCopy,
                                  contentDescription = "ڪاپي ڪريو",
                                  tint = MaterialTheme.colorScheme.primary,
                                  modifier = Modifier.size(21.dp),
                                )
                              }

                              IconButton(
                                onClick = onToggleFavoriteSelection,
                                modifier =
                                  Modifier.size(48.dp).testTag("fav_btn_${ayah.numberInSurah}"),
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

                              // Offline Download Button
                              val isDownloaded = isSurahDownloaded || downloadState is DownloadState.Downloaded
                              val isDownloading = downloadState is DownloadState.Downloading
                              IconButton(
                                onClick = onDownloadSurah,
                                modifier =
                                  Modifier.size(48.dp).testTag("download_btn_${ayah.numberInSurah}"),
                              ) {
                                if (isDownloading) {
                                  CircularProgressIndicator(
                                    progress = { (downloadState as DownloadState.Downloading).progress },
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                  )
                                } else {
                                  Icon(
                                    imageVector =
                                      if (isDownloaded) Icons.Rounded.CheckCircle
                                      else Icons.Rounded.DownloadForOffline,
                                    contentDescription =
                                      if (isDownloaded) "آف لائن تيار آهي" else "آف لائن ڊائون لوڊ ڪريو",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                  )
                                }
                              }
                            }

                            Row(
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                              if (
                                displayMode == ReaderDisplayMode.BOTH &&
                                  autoPhaseFullScreenEnabled &&
                                  !isAutoPhaseActive
                              ) {
                                val isShowingArabicPage = manualSeparatePhase == PlaybackPhase.ARABIC
                                Surface(
                                  onClick = {
                                    manualSeparatePhase =
                                      if (isShowingArabicPage) PlaybackPhase.TRANSLATION
                                      else PlaybackPhase.ARABIC
                                  },
                                  shape = RoundedCornerShape(10.dp),
                                  color =
                                    if (isShowingArabicPage) Color(0xFFE0F2FE)
                                    else Color(0xFFFEF9C3),
                                  border =
                                    BorderStroke(
                                      1.dp,
                                      if (isShowingArabicPage) Color(0xFF38BDF8)
                                      else Color(0xFFEAB308),
                                    ),
                                  modifier =
                                    Modifier.defaultMinSize(minHeight = 48.dp)
                                      .testTag("page_phase_switch_${ayah.numberInSurah}"),
                                ) {
                                  Row(
                                    modifier =
                                      Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                  ) {
                                    Icon(
                                      imageVector = Icons.Rounded.SwapHoriz,
                                      contentDescription = "عربي يا ترجمو پيج تبديل ڪريو",
                                      tint =
                                        if (isShowingArabicPage) Color(0xFF0C4A6E)
                                        else Color(0xFF713F12),
                                      modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                      text =
                                        if (isShowingArabicPage) {
                                          when (selectedLanguage) {
                                            TranslationLanguage.ENGLISH -> "Arabic"
                                            TranslationLanguage.URDU -> "عربی"
                                            TranslationLanguage.SINDHI,
                                            TranslationLanguage.NONE -> "عربي"
                                          }
                                        } else {
                                          when (selectedLanguage) {
                                            TranslationLanguage.ENGLISH -> "Trans."
                                            TranslationLanguage.URDU -> "ترجمہ"
                                            TranslationLanguage.SINDHI,
                                            TranslationLanguage.NONE -> "ترجمو"
                                          }
                                        },
                                      fontSize = 12.sp,
                                      fontWeight = FontWeight.Bold,
                                      color =
                                        if (isShowingArabicPage) Color(0xFF0C4A6E)
                                        else Color(0xFF713F12),
                                      maxLines = 1,
                                    )
                                  }
                                }
                              }

                              Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, LightGoldenBorder),
                              ) {
                                Text(
                                  text =
                                    when (selectedLanguage) {
                                      TranslationLanguage.ENGLISH ->
                                        "Ayah ${ayah.numberInSurah}/${ayahsList.size}"
                                      TranslationLanguage.URDU ->
                                        "آیت ${ayah.numberInSurah}/${ayahsList.size}"
                                      TranslationLanguage.SINDHI,
                                      TranslationLanguage.NONE ->
                                        "آيت ${ayah.numberInSurah}/${ayahsList.size}"
                                    },
                                  style = MaterialTheme.typography.labelLarge,
                                  fontSize = 13.sp,
                                  fontWeight = FontWeight.ExtraBold,
                                  color = MaterialTheme.colorScheme.primary,
                                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                              }

                              Text(
                                text =
                                  when (selectedLanguage) {
                                    TranslationLanguage.ENGLISH -> "Surah ${surah.number}"
                                    TranslationLanguage.URDU -> "سورة ${surah.number}"
                                    TranslationLanguage.SINDHI,
                                    TranslationLanguage.NONE -> "سورة ${surah.number}"
                                  },
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                              )
                            }
                          }
                        }

                        // Simple Single-Ayah Body (Arabic and Translation read separately, SkyBlue & Yellow highlights)
                        val pageScrollState = rememberScrollState(0)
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
                          isCurrentAyahPlaying = isCurrentAyahPlaying,
                          isCurrentAyahActive = isCurrentAyah,
                          playbackPositionMs = if (isCurrentAyah) playback.positionMs else 0L,
                          playbackDurationMs = if (isCurrentAyah) playback.durationMs else 0L,
                          playbackPhase = activeDisplayPhase,
                          playbackSpeed = playback.playbackSpeed,
                          isImmersiveFullScreen = isImmersiveFullScreen,
                          onFullScreenTouch = null,
                          onLongPressReturnCurrent = null,
                          onQuietWordByWord = { onSetWordByWordEnabled(false) },
                          onEnableWordByWord = null,
                          modifier = Modifier.weight(1f).fillMaxWidth(),
                        )

                        // Bottom Page Navigation & Ayah Details Strip (Hidden in Full Page mode)
                        AnimatedVisibility(
                          visible = !isImmersiveFullScreen,
                          enter = expandVertically() + fadeIn(),
                          exit = shrinkVertically() + fadeOut(),
                        ) {
                          Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                          ) {
                            FilledTonalIconButton(
                              onClick = {
                                val prev = (pageIndex - 1).coerceAtLeast(0)
                                scope.launch {
                                  runCatching { pagerState.animateScrollToPage(prev) }
                                    .onFailure {
                                      if (it is kotlinx.coroutines.CancellationException) throw it
                                    }
                                }
                              },
                              enabled = pageIndex > 0,
                              modifier = Modifier.size(48.dp).testTag("prev_ayah_page_button"),
                            ) {
                              Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                                contentDescription = "پويون پيج",
                                tint = MaterialTheme.colorScheme.primary,
                              )
                            }

                            Surface(
                              color = Color.Transparent,
                              shape = RoundedCornerShape(10.dp),
                              modifier =
                                Modifier.weight(1f)
                                  .defaultMinSize(minHeight = 48.dp)
                                  .combinedClickable(
                                    onClick = {
                                      onPausePlayback()
                                      inspectedAyah = ayah
                                    },
                                    onLongClick = {
                                      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                      onPlayFromAyah(ayah.numberInSurah)
                                    },
                                  )
                                  .testTag("ayah_details_button_${ayah.numberInSurah}"),
                            ) {
                              Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                              ) {
                                Icon(
                                  imageVector = Icons.Rounded.Info,
                                  contentDescription = "آيت جو تفصيل",
                                  tint = MaterialTheme.colorScheme.primary,
                                  modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                  text =
                                    when (selectedLanguage) {
                                      TranslationLanguage.ENGLISH -> "Ayah details • Hold: Play here"
                                      TranslationLanguage.URDU -> "آیت کی تفصیل • دبائے رکھیں: تلاوت"
                                      TranslationLanguage.SINDHI,
                                      TranslationLanguage.NONE -> "آيت جو تفصيل • دٻايو: هتان هلايو"
                                    },
                                  style = MaterialTheme.typography.labelMedium,
                                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                                  maxLines = 1,
                                  overflow = TextOverflow.Ellipsis,
                                )
                              }
                            }

                            FilledTonalIconButton(
                              onClick = {
                                val next = (pageIndex + 1).coerceAtMost(ayahsList.lastIndex)
                                scope.launch {
                                  runCatching { pagerState.animateScrollToPage(next) }
                                    .onFailure {
                                      if (it is kotlinx.coroutines.CancellationException) throw it
                                    }
                                }
                              },
                              enabled = pageIndex < ayahsList.lastIndex,
                              modifier = Modifier.size(48.dp).testTag("next_ayah_page_button"),
                            ) {
                              Icon(
                                imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                                contentDescription = "اڳيون پيج",
                                tint = MaterialTheme.colorScheme.primary,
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
            val visibleAyah = currentVisibleAyah()?.numberInSurah ?: 1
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
            } else {
              onPlayFromAyah(visibleAyah)
            }
          },
          onStop = onStopPlayback,
          onReverse = {
            if (isThisSurahPlaying && playback.reciter?.id == selectedReciter.id) {
              onReversePlayback()
            } else {
              val prevIdx = (pagerState.currentPage - 1).coerceAtLeast(0)
              scope.launch {
                runCatching { pagerState.animateScrollToPage(prevIdx) }
                  .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
              }
              val prevAyah = ayahsList.getOrNull(prevIdx)?.numberInSurah ?: 1
              onPlayFromAyah(prevAyah)
            }
          },
          onForward = {
            if (isThisSurahPlaying && playback.reciter?.id == selectedReciter.id) {
              onForwardPlayback()
            } else {
              val nextIdx =
                (pagerState.currentPage + 1).coerceAtMost(ayahsList.lastIndex.coerceAtLeast(0))
              scope.launch {
                runCatching { pagerState.animateScrollToPage(nextIdx) }
                  .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
              }
              val nextAyah = ayahsList.getOrNull(nextIdx)?.numberInSurah ?: 1
              onPlayFromAyah(nextAyah)
            }
          },
          onToggleScreenSize = { onSetImmersiveFullScreen(!isImmersiveFullScreen) },
          onOpenOptions = onOpenOptions,
          onOpenElevenLabsMore = onOpenElevenLabsMore,
          selectedLanguage = selectedLanguage,
        )
      }
    }



    if (selectedLanguage == TranslationLanguage.SINDHI && ayahsList.isNotEmpty()) {
      androidx.compose.material3.FilledTonalIconButton(
        onClick = {
          val target =
            activeAyahNum
              ?: ayahsList.getOrNull(pagerState.currentPage)?.numberInSurah
              ?: 1
          if (isThisSurahPlaying) onPausePlayback()
          onFixPronunciation(target)
        },
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .navigationBarsPadding()
            .padding(end = 6.dp)
            .size(44.dp)
            .testTag("fix_pronunciation_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.RecordVoiceOver,
          contentDescription = "اُچار درست ڪريو",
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

  copyDialogAyahNumber?.let { startNo ->
    CopyAyahsDialog(
      surah = surah,
      ayahs = ayahsList,
      startAyahNumber = startNo,
      defaultLanguage = selectedLanguage,
      onCopy = { text, count ->
        clipboardManager.setText(AnnotatedString(text))
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar("$count آيت ڪاپي ٿي وئي")
        }
      },
      onShare = { text ->
        val send =
          android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_TEXT, text)
          }
        runCatching {
          appContext.startActivity(
            android.content.Intent.createChooser(send, "شيئر ڪريو")
              .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
          )
        }
      },
      onDismiss = { copyDialogAyahNumber = null },
    )
  }

  // Full Ayah Details Bottom Sheet opened when holding finger on an Ayah
  val currentInspected = inspectedAyah
  if (currentInspected != null) {
    AyahDetailsBottomSheet(
      surah = surah,
      ayah = currentInspected,
      underlineWordsEnabled = wordByWordEnabled,
      onCopyAyah = { copyDialogAyahNumber = it.numberInSurah },
      onPlayFromAyah = onPlayFromAyah,
      onResumePlayback = onResumePlayback,
      onAskGeminiAboutAyah = onAskGeminiAboutAyah,
      onDismiss = { inspectedAyah = null },
    )
  }
}
