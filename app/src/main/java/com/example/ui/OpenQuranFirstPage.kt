package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.data.SurahCatalog
import com.example.model.AudioTranslationMode
import com.example.model.AyahItem
import com.example.model.FavoriteRecitation
import com.example.model.PlaybackPhase
import com.example.model.PlaybackUiState
import com.example.model.ReaderDisplayMode
import com.example.model.RecitationBookmark
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.model.UiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DeepForestEmerald
import com.example.ui.theme.DeepSepiaInk
import com.example.ui.theme.LightGoldenBorder
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.QariCardTint
import com.example.ui.theme.QariSelectedCardTint
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.SoftGoldButtonBg
import com.example.ui.theme.SoftMintButtonBg
import com.example.ui.theme.SoftMintButtonInk
import com.example.ui.theme.SoftRoseButtonBg
import com.example.ui.theme.SoftRoseButtonInk
import com.example.viewmodel.HomeTab
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

fun Modifier.mushafPageTurn(
  pagerState: PagerState,
  pageIndex: Int,
): Modifier =
  graphicsLayer {
    val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
    val clamped = pageOffset.coerceIn(-1f, 1f)
    cameraDistance = 14f * density
    transformOrigin =
      if (clamped < 0f) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)
    rotationY = clamped * -48f
    val scale = 1f - (clamped.absoluteValue * 0.08f)
    scaleX = scale
    scaleY = scale
    alpha = (1f - clamped.absoluteValue * 0.45f).coerceIn(0.35f, 1f)
  }

private data class CombinedModeOption(
  val label: String,
  val displayMode: ReaderDisplayMode,
  val language: TranslationLanguage,
  val audioMode: AudioTranslationMode,
)

private val COMBINED_MODE_OPTIONS =
  listOf(
    CombinedModeOption(
      label = "عربي + سنڌي",
      displayMode = ReaderDisplayMode.BOTH,
      language = TranslationLanguage.SINDHI,
      audioMode = AudioTranslationMode.ARABIC_THEN_SINDHI,
    ),
    CombinedModeOption(
      label = "عربي + اردو",
      displayMode = ReaderDisplayMode.BOTH,
      language = TranslationLanguage.URDU,
      audioMode = AudioTranslationMode.ARABIC_THEN_URDU,
    ),
    CombinedModeOption(
      label = "عربي + انگلش",
      displayMode = ReaderDisplayMode.BOTH,
      language = TranslationLanguage.ENGLISH,
      audioMode = AudioTranslationMode.ARABIC_THEN_ENGLISH,
    ),
    CombinedModeOption(
      label = "خالي عربي",
      displayMode = ReaderDisplayMode.ARABIC_ONLY,
      language = TranslationLanguage.NONE,
      audioMode = AudioTranslationMode.ARABIC_ONLY,
    ),
    CombinedModeOption(
      label = "خالي سنڌي",
      displayMode = ReaderDisplayMode.TRANSLATION_ONLY,
      language = TranslationLanguage.SINDHI,
      audioMode = AudioTranslationMode.SINDHI_ONLY,
    ),
    CombinedModeOption(
      label = "خالي اردو",
      displayMode = ReaderDisplayMode.TRANSLATION_ONLY,
      language = TranslationLanguage.URDU,
      audioMode = AudioTranslationMode.URDU_ONLY,
    ),
    CombinedModeOption(
      label = "خالي انگلش",
      displayMode = ReaderDisplayMode.TRANSLATION_ONLY,
      language = TranslationLanguage.ENGLISH,
      audioMode = AudioTranslationMode.ENGLISH_ONLY,
    ),
  )

@Composable
fun OpenQuranFirstPageContent(
  reciters: List<Reciter>,
  selectedReciter: Reciter,
  selectedSurah: SurahInfo,
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  displayMode: ReaderDisplayMode,
  wordByWordEnabled: Boolean,
  autoFitFontEnabled: Boolean,
  autoPhaseFullScreenEnabled: Boolean,
  isAudioMuted: Boolean,
  fontSizeSp: Int,
  ayahsState: UiState<List<AyahItem>>,
  playback: PlaybackUiState,
  bookmarks: List<RecitationBookmark>,
  favorites: List<FavoriteRecitation>,
  pendingTargetAyah: Int?,
  onConsumePendingTargetAyah: () -> Unit,
  onSelectReciter: (Reciter) -> Unit,
  onSelectSurah: (SurahInfo) -> Unit,
  onCombinedModeClick: (ReaderDisplayMode, TranslationLanguage, AudioTranslationMode) -> Unit,
  onToggleAudioMute: () -> Unit,
  onToggleAyahBookmark: (AyahItem) -> Unit,
  onToggleFavoriteSelection: () -> Unit,
  onOpenFullScreenAtAyah: (Int) -> Unit,
  onPlayFromAyah: (Int) -> Unit,
  onPausePlayback: () -> Unit,
  onResumePlayback: () -> Unit,
  onAskGeminiAboutAyah: (AyahItem) -> Unit,
  onUpdateReadingPosition: (AyahItem) -> Unit,
  onRetryLoad: () -> Unit,
  onShowStatusMessage: (String) -> Unit,
  onVisibleAyahChanged: (Int) -> Unit,
) {
  Column(
    modifier =
      Modifier.fillMaxSize()
        .padding(horizontal = 8.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(7.dp),
  ) {
    // 1. Top Primary Area: Open Quran Pak Single-Ayah Reader with 3D Page-Turn Animation
    OpenQuranMushafCard(
      surah = selectedSurah,
      selectedReciter = selectedReciter,
      selectedLanguage = selectedLanguage,
      audioMode = audioMode,
      displayMode = displayMode,
      wordByWordEnabled = wordByWordEnabled,
      autoFitFontEnabled = autoFitFontEnabled,
      autoPhaseFullScreenEnabled = autoPhaseFullScreenEnabled,
      fontSizeSp = fontSizeSp,
      ayahsState = ayahsState,
      playback = playback,
      bookmarks = bookmarks,
      favorites = favorites,
      pendingTargetAyah = pendingTargetAyah,
      onConsumePendingTargetAyah = onConsumePendingTargetAyah,
      onToggleAyahBookmark = onToggleAyahBookmark,
      onToggleFavoriteSelection = onToggleFavoriteSelection,
      onOpenFullScreenAtAyah = onOpenFullScreenAtAyah,
      onPlayFromAyah = onPlayFromAyah,
      onPausePlayback = onPausePlayback,
      onResumePlayback = onResumePlayback,
      onAskGeminiAboutAyah = onAskGeminiAboutAyah,
      onUpdateReadingPosition = onUpdateReadingPosition,
      onRetryLoad = onRetryLoad,
      onShowStatusMessage = onShowStatusMessage,
      onVisibleAyahChanged = onVisibleAyahChanged,
      modifier = Modifier.fillMaxWidth().weight(1f).heightIn(min = 215.dp),
    )

    // 2. Surah Cards Horizontal Left/Right Carousel
    SurahCardsHorizontalStrip(
      selectedSurah = selectedSurah,
      onSelectSurah = onSelectSurah,
    )

    // 3. Famous Qaris Horizontal Left/Right Carousel (Same size, lighter tint, shows country)
    QariCardsHorizontalStrip(
      reciters = reciters,
      selectedReciter = selectedReciter,
      onSelectReciter = onSelectReciter,
    )

    // 4. Middle / Open Space Big Card: Multi-tick 1-Click Audio+Text Modes & Mute Toggle
    UnifiedModeAndMuteCard(
      selectedLanguage = selectedLanguage,
      displayMode = displayMode,
      audioMode = audioMode,
      isAudioMuted = isAudioMuted,
      onCombinedModeClick = onCombinedModeClick,
      onToggleAudioMute = onToggleAudioMute,
    )
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun OpenQuranMushafCard(
  surah: SurahInfo,
  selectedReciter: Reciter,
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  displayMode: ReaderDisplayMode,
  wordByWordEnabled: Boolean,
  autoFitFontEnabled: Boolean,
  autoPhaseFullScreenEnabled: Boolean,
  fontSizeSp: Int,
  ayahsState: UiState<List<AyahItem>>,
  playback: PlaybackUiState,
  bookmarks: List<RecitationBookmark>,
  favorites: List<FavoriteRecitation>,
  pendingTargetAyah: Int?,
  onConsumePendingTargetAyah: () -> Unit,
  onToggleAyahBookmark: (AyahItem) -> Unit,
  onToggleFavoriteSelection: () -> Unit,
  onOpenFullScreenAtAyah: (Int) -> Unit,
  onPlayFromAyah: (Int) -> Unit,
  onPausePlayback: () -> Unit,
  onResumePlayback: () -> Unit,
  onAskGeminiAboutAyah: (AyahItem) -> Unit,
  onUpdateReadingPosition: (AyahItem) -> Unit,
  onRetryLoad: () -> Unit,
  onShowStatusMessage: (String) -> Unit,
  onVisibleAyahChanged: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  val haptic = LocalHapticFeedback.current
  val clipboardManager = LocalClipboardManager.current
  var inspectedAyah by remember { mutableStateOf<AyahItem?>(null) }

  val ayahsList = (ayahsState as? UiState.Success)?.data.orEmpty()
  val isThisSurahPlaying = playback.isVisible && playback.surah?.number == surah.number
  val activeAyahNum = if (isThisSurahPlaying) playback.currentAyahNumber else null
  val savedBookmarkKeys =
    remember(bookmarks) {
      bookmarks
        .filter { it.bookmarkType == RecitationBookmark.TYPE_SAVED }
        .map { "${it.surahNumber}_${it.ayahNumber}" }
        .toSet()
    }
  val currentFavKey =
    remember(selectedReciter.id, surah.number, selectedLanguage.code) {
      "${selectedReciter.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)}_${surah.number}_${selectedLanguage.code}"
    }
  val isSurahFavorite = remember(favorites, currentFavKey) { favorites.any { it.id == currentFavKey } }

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

  val pagerState =
    rememberPagerState(
      initialPage =
        (pendingTargetAyah ?: activeAyahNum)?.let { target ->
          ayahsList.indexOfFirst { it.numberInSurah == target }.coerceAtLeast(0)
        } ?: 0,
      pageCount = { ayahsList.size.coerceAtLeast(1) },
    )

  LaunchedEffect(pendingTargetAyah, surah.number, ayahsList.size) {
    val target = pendingTargetAyah
    if (target != null && ayahsList.isNotEmpty()) {
      val idx = ayahsList.indexOfFirst { it.numberInSurah == target }
      if (idx >= 0) {
        if (pagerState.currentPage != idx) {
          pagerState.scrollToPage(idx)
        }
        onConsumePendingTargetAyah()
      }
    }
  }

  LaunchedEffect(surah.number, ayahsList.size) {
    if (
      ayahsList.isNotEmpty() &&
        activeAyahNum == null &&
        pendingTargetAyah == null &&
        pagerState.currentPage != 0
    ) {
      pagerState.scrollToPage(0)
    }
  }

  // Smooth Page-Turn Animation when an Ayah + Translation completes during playback
  LaunchedEffect(activeAyahNum, surah.number, ayahsList.size) {
    if (activeAyahNum == null || ayahsList.isEmpty()) return@LaunchedEffect
    val ayahIdx = ayahsList.indexOfFirst { it.numberInSurah == activeAyahNum }
    if (ayahIdx >= 0 && ayahIdx != pagerState.currentPage) {
      pagerState.animateScrollToPage(
        page = ayahIdx,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
      )
    }
  }

  LaunchedEffect(pagerState.settledPage, surah.number, ayahsList.size) {
    val settledAyah = ayahsList.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
    onVisibleAyahChanged(settledAyah.numberInSurah)
    onUpdateReadingPosition(settledAyah)
  }

  fun copyAyah(ayah: AyahItem) {
    val translation =
      when (baseTranslationLang) {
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
    onShowStatusMessage("آيت ${ayah.numberInSurah} عربي ۽ ترجمي سميت ڪاپي ٿي وئي")
  }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.5.dp, LightGoldenBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    modifier = modifier.testTag("open_quran_mushaf_card"),
  ) {
    when (ayahsState) {
      UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Text(
              text = "${surah.nameArabic} لوڊ ٿي رهي آهي...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = ayahsState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.error,
              textAlign = TextAlign.Center,
            )
            Button(onClick = onRetryLoad) {
              Text("ٻيهر ڪوشش ڪريو")
            }
          }
        }
      }

      is UiState.Success -> {
        HorizontalPager(
          state = pagerState,
          modifier = Modifier.fillMaxSize().testTag("home_open_quran_pager"),
        ) { pageIndex ->
          val ayah = ayahsState.data.getOrNull(pageIndex) ?: return@HorizontalPager
          val isCurrentAyah = activeAyahNum == ayah.numberInSurah
          val isAyahBookmarked = "${surah.number}_${ayah.numberInSurah}" in savedBookmarkKeys
          val pageScrollState = rememberScrollState()

          LaunchedEffect(ayah.numberInSurah, effectiveDisplayMode, effectiveTranslationLang) {
            if (pageScrollState.value != 0) {
              pageScrollState.scrollTo(0)
            }
          }

          Column(
            modifier =
              Modifier.fillMaxSize()
                .mushafPageTurn(pagerState, pageIndex)
                .background(
                  if (isCurrentAyah) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                  } else {
                    MaterialTheme.colorScheme.surface
                  }
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            // Top Ayah Bar: Surah + Ayah info, Favorite, Copy, Bookmark, and Corner Fullscreen Toggle
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Text(
                text = "${surah.nameArabic} • آيت ${ayah.numberInSurah}/${ayahsState.data.size}",
                fontFamily = AmiriFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )

              IconButton(
                onClick = { onToggleFavoriteSelection() },
                modifier = Modifier.size(40.dp).testTag("home_ayah_favorite_button_${ayah.numberInSurah}"),
              ) {
                Icon(
                  imageVector =
                    if (isSurahFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                  contentDescription = "پسنديده",
                  tint =
                    if (isSurahFavorite) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }

              IconButton(
                onClick = { copyAyah(ayah) },
                modifier = Modifier.size(40.dp).testTag("home_ayah_copy_button_${ayah.numberInSurah}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentCopy,
                  contentDescription = "ڪاپي",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(19.dp),
                )
              }

              IconButton(
                onClick = { onToggleAyahBookmark(ayah) },
                modifier = Modifier.size(40.dp).testTag("home_ayah_bookmark_button_${ayah.numberInSurah}"),
              ) {
                Icon(
                  imageVector =
                    if (isAyahBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                  contentDescription = "بڪ مارڪ",
                  tint =
                    if (isAyahBookmarked) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }

              // Corner Full-Screen Button
              Surface(
                onClick = { onOpenFullScreenAtAyah(ayah.numberInSurah) },
                shape = RoundedCornerShape(10.dp),
                color = SoftGoldButtonBg,
                border = BorderStroke(1.dp, LightGoldenBorder),
                modifier =
                  Modifier.defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                    .testTag("home_corner_fullscreen_button"),
              ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(6.dp)) {
                  Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = "فل اسڪرين",
                    tint = OnGoldContainer,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }

            HorizontalDivider(color = LightGoldenBorder.copy(alpha = 0.45f))

            // Main Word-by-Word + Auto-Fit Body (tapping any Arabic word shows selected language meaning)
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
              isCurrentAyahPlaying = isCurrentAyah && playback.isPlaying && !playback.isBuffering,
              playbackPositionMs = playback.positionMs,
              playbackDurationMs = playback.durationMs,
              playbackPhase = playback.currentPhase,
              isImmersiveFullScreen = false,
              onLongPressReturnCurrent = {
                onPausePlayback()
                inspectedAyah = ayah
              },
              modifier = Modifier.weight(1f),
            )

            // Bottom Compact Navigation + Details inside Open Quran Card
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(
                onClick = {
                  if (pageIndex > 0) {
                    scope.launch {
                      pagerState.animateScrollToPage(
                        pageIndex - 1,
                        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                      )
                    }
                  }
                },
                enabled = pageIndex > 0,
                modifier = Modifier.size(36.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                  contentDescription = "پويون صفحو",
                  tint =
                    if (pageIndex > 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  onClick = { onPlayFromAyah(ayah.numberInSurah) },
                  shape = RoundedCornerShape(10.dp),
                  color = SoftMintButtonBg,
                  border = BorderStroke(1.dp, LightGoldenBorder),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.PlayArrow,
                      contentDescription = "هتان پلي ڪريو",
                      tint = SoftMintButtonInk,
                      modifier = Modifier.size(14.dp),
                    )
                    Text(
                      text = "هتان هلايو",
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold,
                      color = SoftMintButtonInk,
                    )
                  }
                }

                IconButton(
                  onClick = {
                    onPausePlayback()
                    inspectedAyah = ayah
                  },
                  modifier = Modifier.size(34.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "آيت جو تفصيل",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                  )
                }
              }

              IconButton(
                onClick = {
                  if (pageIndex < ayahsState.data.lastIndex) {
                    scope.launch {
                      pagerState.animateScrollToPage(
                        pageIndex + 1,
                        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                      )
                    }
                  }
                },
                enabled = pageIndex < ayahsState.data.lastIndex,
                modifier = Modifier.size(36.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                  contentDescription = "اڳيون صفحو",
                  tint =
                    if (pageIndex < ayahsState.data.lastIndex) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                )
              }
            }
          }
        }
      }
    }
  }

  val currentInspected = inspectedAyah
  if (currentInspected != null) {
    AyahDetailsBottomSheet(
      surah = surah,
      ayah = currentInspected,
      underlineWordsEnabled = wordByWordEnabled,
      onCopyAyah = { copyAyah(it) },
      onPlayFromAyah = onPlayFromAyah,
      onResumePlayback = onResumePlayback,
      onAskGeminiAboutAyah = onAskGeminiAboutAyah,
      onDismiss = { inspectedAyah = null },
    )
  }
}

@Composable
private fun SurahCardsHorizontalStrip(
  selectedSurah: SurahInfo,
  onSelectSurah: (SurahInfo) -> Unit,
) {
  val surahs = SurahCatalog.allSurahs
  val rowState = rememberLazyListState()

  LaunchedEffect(selectedSurah.number) {
    val targetIdx = (selectedSurah.number - 1).coerceIn(0, surahs.lastIndex)
    rowState.animateScrollToItem(targetIdx)
  }

  LazyRow(
    state = rowState,
    flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.fillMaxWidth().testTag("surah_horizontal_slide_row"),
  ) {
    itemsIndexed(surahs, key = { _, item -> item.number }) { _, surah ->
      val isSelected = surah.number == selectedSurah.number
      Card(
        onClick = { onSelectSurah(surah) },
        shape = RoundedCornerShape(14.dp),
        colors =
          CardDefaults.cardColors(
            containerColor =
              if (isSelected) DeepForestEmerald else MaterialTheme.colorScheme.surface,
          ),
        border =
          BorderStroke(
            width = if (isSelected) 1.75.dp else 1.dp,
            color =
              if (isSelected) LightGoldenBorder else MaterialTheme.colorScheme.outline,
          ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
        modifier =
          Modifier.width(184.dp)
            .height(78.dp)
            .testTag("surah_slide_card_${surah.number}"),
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 7.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Surface(
              color =
                if (isSelected) LightGoldenBorder else MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "${surah.number}",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isSelected) DeepForestEmerald else OnGoldContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }

            Surface(
              color =
                if (isSelected) Color.White.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = surah.revelationPlaceSindhi,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color(0xFFF6E9C9) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }

          Text(
            text = surah.nameArabic,
            fontFamily = AmiriFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) Color.White else DeepSepiaInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Text(
            text = "آيتون ${surah.ayahCount} • ${surah.revelationPlaceSindhi}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color =
              if (isSelected) Color(0xFFF6E9C9)
              else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun QariCardsHorizontalStrip(
  reciters: List<Reciter>,
  selectedReciter: Reciter,
  onSelectReciter: (Reciter) -> Unit,
) {
  val list = remember(reciters) { reciters.take(24) }
  val rowState = rememberLazyListState()

  LaunchedEffect(selectedReciter.id, list.size) {
    val idx = list.indexOfFirst { it.id == selectedReciter.id }
    if (idx >= 0) {
      rowState.animateScrollToItem(idx)
    }
  }

  LazyRow(
    state = rowState,
    flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    modifier = Modifier.fillMaxWidth().testTag("qari_horizontal_slide_row"),
  ) {
    items(list, key = { it.id }) { reciter ->
      val isSelected = reciter.id == selectedReciter.id
      Card(
        onClick = { onSelectReciter(reciter) },
        shape = RoundedCornerShape(14.dp),
        colors =
          CardDefaults.cardColors(
            containerColor = if (isSelected) QariSelectedCardTint else QariCardTint,
          ),
        border =
          BorderStroke(
            width = if (isSelected) 1.75.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.secondary else LightGoldenBorder.copy(alpha = 0.7f),
          ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp),
        // Same exact width & height as Surah cards with a lighter warm gold/cream tint
        modifier =
          Modifier.width(184.dp)
            .height(78.dp)
            .testTag("qari_slide_card_${reciter.id}"),
      ) {
        Column(
          modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 7.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(20.dp)
                    .clip(CircleShape)
                    .background(
                      if (isSelected) MaterialTheme.colorScheme.secondary
                      else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Person,
                  contentDescription = null,
                  tint = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(13.dp),
                )
              }
              Text(
                text = "قاري",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = OnGoldContainer,
              )
            }

            Surface(
              color =
                if (isSelected) MaterialTheme.colorScheme.primary
                else Color.White.copy(alpha = 0.78f),
              shape = RoundedCornerShape(6.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Public,
                  contentDescription = null,
                  tint = if (isSelected) Color.White else OnGoldContainer,
                  modifier = Modifier.size(10.dp),
                )
                Text(
                  text = reciter.countrySindhi,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isSelected) Color.White else OnGoldContainer,
                  maxLines = 1,
                )
              }
            }
          }

          Text(
            text = reciter.name,
            fontFamily = AmiriFontFamily,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = DeepSepiaInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Text(
            text = "ملڪ: ${reciter.countrySindhi}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UnifiedModeAndMuteCard(
  selectedLanguage: TranslationLanguage,
  displayMode: ReaderDisplayMode,
  audioMode: AudioTranslationMode,
  isAudioMuted: Boolean,
  onCombinedModeClick: (ReaderDisplayMode, TranslationLanguage, AudioTranslationMode) -> Unit,
  onToggleAudioMute: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.25.dp, LightGoldenBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth().testTag("unified_mode_mute_card"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "هڪ ڪلڪ سان آڊيو ۽ اسڪرين چونڊيو",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )

        Surface(
          onClick = onToggleAudioMute,
          shape = RoundedCornerShape(10.dp),
          color = if (isAudioMuted) SoftRoseButtonBg else SoftMintButtonBg,
          border =
            BorderStroke(
              1.2.dp,
              if (isAudioMuted) SilverBorder else LightGoldenBorder,
            ),
          modifier =
            Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
              .testTag("mute_audio_toggle_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector =
                if (isAudioMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
              contentDescription = if (isAudioMuted) "آواز بند آهي" else "آواز چالو آهي",
              tint = if (isAudioMuted) SoftRoseButtonInk else SoftMintButtonInk,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (isAudioMuted) "ميوٽ (صرف پڙهو)" else "آواز چالو",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = if (isAudioMuted) SoftRoseButtonInk else SoftMintButtonInk,
              maxLines = 1,
            )
          }
        }
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        COMBINED_MODE_OPTIONS.forEach { option ->
          val isSelected =
            displayMode == option.displayMode &&
              selectedLanguage == option.language &&
              audioMode == option.audioMode
          Surface(
            onClick = {
              onCombinedModeClick(option.displayMode, option.language, option.audioMode)
            },
            shape = RoundedCornerShape(10.dp),
            color =
              if (isSelected) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.background,
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else SilverBorder,
              ),
            modifier =
              Modifier.defaultMinSize(minHeight = 36.dp)
                .testTag("mode_chip_${option.audioMode.code.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector =
                  if (isSelected) Icons.Rounded.CheckCircle
                  else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = option.label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color =
                  if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                  else DeepSepiaInk,
                maxLines = 1,
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreOptionsAndElevenLabsSheet(
  useElevenLabsForSindhi: Boolean,
  activeVoiceLabel: String,
  onOpenElevenLabsSettings: () -> Unit,
  onOpenFullOptionsSheet: () -> Unit,
  onOpenArabicQariPicker: () -> Unit,
  onOpenGeminiAssistant: () -> Unit,
  onNavigateTab: (HomeTab) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "ElevenLabs ۽ وڌيڪ آپشن",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )

      // 1. ElevenLabs Voice ID settings
      Button(
        onClick = {
          onDismiss()
          onOpenElevenLabsSettings()
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
      ) {
        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text(
          text =
            if (useElevenLabsForSindhi) "ElevenLabs آواز فعال: $activeVoiceLabel"
            else "ElevenLabs آواز سيٽنگ (اختياري)",
          fontWeight = FontWeight.Bold,
        )
      }

      // 2. Full Options Sheet (Auto-Phase Fullscreen, Font, Word-by-Word, Screen-off play, Speed)
      FilledTonalButton(
        onClick = {
          onDismiss()
          onOpenFullOptionsSheet()
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp),
      ) {
        Icon(Icons.Rounded.Tune, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("سڀ پڙهڻ ۽ آواز جا آپشن (فونٽ، اسڪرين، رفتار)", fontWeight = FontWeight.Bold)
      }

      // 3. Qari Directory & Gemini AI
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = {
            onDismiss()
            onOpenArabicQariPicker()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp),
        ) {
          Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("سڀ عربي قاري", maxLines = 1)
        }
        FilledTonalButton(
          onClick = {
            onDismiss()
            onOpenGeminiAssistant()
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 50.dp),
        ) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("AI تفسير", maxLines = 1)
        }
      }

      HorizontalDivider(color = LightGoldenBorder.copy(alpha = 0.5f))

      Text(
        text = "ايپ جا ٻيا حصا",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = {
            onDismiss()
            onNavigateTab(HomeTab.SEARCH)
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(4.dp))
          Text("ڳولا", maxLines = 1)
        }
        FilledTonalButton(
          onClick = {
            onDismiss()
            onNavigateTab(HomeTab.FAVORITES)
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(4.dp))
          Text("پسنديده", maxLines = 1)
        }
        FilledTonalButton(
          onClick = {
            onDismiss()
            onNavigateTab(HomeTab.DOWNLOADS)
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.DownloadForOffline, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(4.dp))
          Text("آف لائن", maxLines = 1)
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}
