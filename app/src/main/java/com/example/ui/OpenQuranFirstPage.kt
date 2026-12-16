package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import com.example.R
import com.example.data.SurahCatalog
import com.example.model.AudioTranslationMode
import com.example.model.CombinedLanguageMenuOption
import com.example.model.PlaybackUiState
import com.example.model.ReaderDisplayMode
import com.example.model.Reciter
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DeepForestEmerald
import com.example.ui.theme.DeepSepiaInk
import com.example.ui.theme.HeroGlassPillBg
import com.example.ui.theme.HeroLightBadgeText
import com.example.ui.theme.IvoryCardSurface
import com.example.ui.theme.LightGoldenBorder
import com.example.ui.theme.MutedUmberInk
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.QariCardTint
import com.example.ui.theme.QariSelectedCardTint
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.SoftGoldButtonBg
import com.example.ui.theme.SoftGoldContainer
import com.example.ui.theme.SoftMintButtonBg
import com.example.ui.theme.SoftMintButtonInk
import com.example.ui.theme.SoftRoseButtonBg
import com.example.ui.theme.SoftRoseButtonInk
import com.example.viewmodel.HomeTab
import kotlin.math.absoluteValue

fun Modifier.mushafPageTurn(
  pagerState: PagerState,
  pageIndex: Int,
  isRtl: Boolean = true,
): Modifier =
  graphicsLayer {
    val pageOffset = ((pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction)
    val clamped = pageOffset.coerceIn(-1f, 1f)
    cameraDistance = 16f * density
    if (isRtl) {
      transformOrigin =
        if (clamped < 0f) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)
      rotationY = clamped * 42f
    } else {
      transformOrigin =
        if (clamped < 0f) TransformOrigin(1f, 0.5f) else TransformOrigin(0f, 0.5f)
      rotationY = -clamped * 42f
    }
    val scale = 1f - (clamped.absoluteValue * 0.06f)
    scaleX = scale
    scaleY = scale
    alpha = (1f - clamped.absoluteValue * 0.35f).coerceIn(0.45f, 1f)
  }

@Composable
fun OpenQuranFirstPageContent(
  reciters: List<Reciter>,
  selectedReciter: Reciter,
  selectedSurah: SurahInfo,
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  displayMode: ReaderDisplayMode,
  isAudioMuted: Boolean,
  playback: PlaybackUiState,
  activeAyahPreview: Int,
  onSelectReciter: (Reciter) -> Unit,
  onSelectSurah: (SurahInfo) -> Unit,
  onSelectSurahAndAyah: (SurahInfo, Int) -> Unit,
  onOpenSurahAndAyahReader: (SurahInfo, Int) -> Unit,
  onCombinedModeClick: (ReaderDisplayMode, TranslationLanguage, AudioTranslationMode) -> Unit,
  onToggleAudioMute: () -> Unit,
  onOpenAddLocalQari: () -> Unit,
  onDeleteLocalQari: (Reciter) -> Unit,
  onOpenOpenQuranFullScreen: (Int) -> Unit,
) {
  val currentAyahNum =
    if (playback.isPlaying && playback.surah?.number == selectedSurah.number && playback.currentAyahNumber != null) {
      playback.currentAyahNumber ?: 1
    } else {
      activeAyahPreview.coerceIn(1, selectedSurah.ayahCount)
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useVerticalScroll = maxHeight < 360.dp
    val columnModifier =
      if (useVerticalScroll) {
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 8.dp, vertical = 4.dp)
      } else {
        Modifier.fillMaxSize()
          .padding(horizontal = 8.dp, vertical = 4.dp)
      }

    Column(
      modifier = columnModifier,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Hero Picture Card with 7-option Globe Language Menu & Speaker Mute Switch
      OpenQuranHeroPictureCard(
        selectedSurah = selectedSurah,
        currentAyahNumber = currentAyahNum,
        selectedLanguage = selectedLanguage,
        audioMode = audioMode,
        displayMode = displayMode,
        isAudioMuted = isAudioMuted,
        onCombinedModeClick = onCombinedModeClick,
        onToggleAudioMute = onToggleAudioMute,
        onOpenQuranReader = { onOpenOpenQuranFullScreen(currentAyahNum) },
        modifier =
          if (useVerticalScroll) {
            Modifier.fillMaxWidth().height(150.dp)
          } else {
            Modifier.fillMaxWidth().weight(1f).heightIn(min = 128.dp)
          },
      )

      // Category 1: Surah Index (Left-Right sliding cards with large clear typography)
      SurahCardsHorizontalStrip(
        selectedSurah = selectedSurah,
        selectedAyahNumber = currentAyahNum,
        onSelectSurah = onSelectSurah,
        onSelectSurahAndAyah = onSelectSurahAndAyah,
        onOpenSurahAndAyahReader = onOpenSurahAndAyahReader,
      )

      // Category 2: World Chosen Qaris + trailing '+' button to record/add a local Qari
      QariCardsHorizontalStrip(
        reciters = reciters,
        selectedReciter = selectedReciter,
        onSelectReciter = onSelectReciter,
        onOpenAddLocalQari = onOpenAddLocalQari,
        onDeleteLocalQari = onDeleteLocalQari,
      )
    }
  }
}

@Composable
private fun OpenQuranHeroPictureCard(
  selectedSurah: SurahInfo,
  currentAyahNumber: Int,
  selectedLanguage: TranslationLanguage,
  audioMode: AudioTranslationMode,
  displayMode: ReaderDisplayMode,
  isAudioMuted: Boolean,
  onCombinedModeClick: (ReaderDisplayMode, TranslationLanguage, AudioTranslationMode) -> Unit,
  onToggleAudioMute: () -> Unit,
  onOpenQuranReader: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showLanguageMenu by remember { mutableStateOf(false) }
  val activeOption =
    remember(displayMode, selectedLanguage, audioMode) {
      CombinedLanguageMenuOption.resolveActive(displayMode, selectedLanguage, audioMode)
    }

  Card(
    onClick = onOpenQuranReader,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.5.dp, LightGoldenBorder),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    modifier = modifier.testTag("open_quran_hero_picture_card"),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      Image(
        painter = painterResource(id = R.drawable.img_mushaf_hero_1796262422868),
        contentDescription = "قرآن پاڪ کليل مصحف",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )

      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                0.0f to Color.Transparent,
                0.42f to DeepForestEmerald.copy(alpha = 0.34f),
                1.0f to DeepForestEmerald.copy(alpha = 0.90f),
              )
            )
      )

      // Top 3 Equal-Size, Equal-Alignment Pills: Language Globe (7 Modes) • Quran Vision • Open Quran
      Row(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(modifier = Modifier.weight(1f)) {
          Surface(
            onClick = { showLanguageMenu = true },
            color = HeroGlassPillBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, LightGoldenBorder),
            modifier =
              Modifier.fillMaxWidth()
                .height(42.dp)
                .testTag("home_language_globe_button"),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
              Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = "زبان چونڊيو",
                tint = HeroLightBadgeText,
                modifier = Modifier.size(17.dp),
              )
              Text(
                text = activeOption.shortLabel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          DropdownMenu(
            expanded = showLanguageMenu,
            onDismissRequest = { showLanguageMenu = false },
          ) {
            CombinedLanguageMenuOption.allOptions.forEach { opt ->
              val isSelected = opt.id == activeOption.id
              DropdownMenuItem(
                text = {
                  Text(
                    text = opt.label,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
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
                  showLanguageMenu = false
                  onCombinedModeClick(opt.displayMode, opt.language, opt.audioMode)
                },
                modifier = Modifier.testTag("home_globe_lang_option_${opt.id}"),
              )
            }
          }
        }

        Surface(
          color = HeroGlassPillBg,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, LightGoldenBorder),
          modifier =
            Modifier.weight(1f)
              .height(42.dp)
              .testTag("hero_quran_vision_badge"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
          ) {
            Text(
              text = stringResource(R.string.app_name),
              fontSize = 11.sp,
              fontWeight = FontWeight.ExtraBold,
              color = HeroLightBadgeText,
              style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Image(
              painter = painterResource(id = R.drawable.img_quran_vision_logo),
              contentDescription = stringResource(R.string.app_name),
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(20.dp).clip(CircleShape),
            )
          }
        }

        Surface(
          onClick = onOpenQuranReader,
          color = HeroGlassPillBg,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, LightGoldenBorder),
          modifier =
            Modifier.weight(1f)
              .height(42.dp)
              .testTag("home_corner_fullscreen_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
          ) {
            Icon(
              imageVector = Icons.Rounded.Fullscreen,
              contentDescription = "قرآن پاڪ کوليو",
              tint = HeroLightBadgeText,
              modifier = Modifier.size(17.dp),
            )
            Text(
              text = "قرآن کوليو",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // Bottom Overlay: Active Surah & Ayah Info + Speaker On/Off + Golden Book Icon
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = selectedSurah.nameArabic,
            fontFamily = AmiriFontFamily,
            fontSize = 25.sp,
            lineHeight = 29.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              "سورة ${selectedSurah.number} • آيت $currentAyahNumber/${selectedSurah.ayahCount} • ${activeOption.label}",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = HeroLightBadgeText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Spacer(Modifier.width(8.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            onClick = onToggleAudioMute,
            color = if (isAudioMuted) SoftRoseButtonBg else SoftMintButtonBg,
            shape = CircleShape,
            border =
              BorderStroke(
                width = 1.25.dp,
                color = if (isAudioMuted) SoftRoseButtonInk else LightGoldenBorder,
              ),
            modifier = Modifier.size(44.dp).testTag("home_speaker_toggle_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector =
                  if (isAudioMuted) Icons.AutoMirrored.Rounded.VolumeOff
                  else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (isAudioMuted) "اسپيڪر آف" else "اسپيڪر آن",
                tint = if (isAudioMuted) SoftRoseButtonInk else SoftMintButtonInk,
                modifier = Modifier.size(21.dp),
              )
            }
          }

          Surface(
            color = LightGoldenBorder,
            shape = CircleShape,
            modifier = Modifier.size(40.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.MenuBook,
                contentDescription = "پڙهو",
                tint = DeepForestEmerald,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SurahCardsHorizontalStrip(
  selectedSurah: SurahInfo,
  selectedAyahNumber: Int,
  onSelectSurah: (SurahInfo) -> Unit,
  onSelectSurahAndAyah: (SurahInfo, Int) -> Unit,
  onOpenSurahAndAyahReader: (SurahInfo, Int) -> Unit,
) {
  val surahs = SurahCatalog.allSurahs
  val initialRowIdx = (selectedSurah.number - 1).coerceIn(0, surahs.lastIndex)
  val rowState = rememberLazyListState(initialFirstVisibleItemIndex = initialRowIdx)
  val latestSelectedSurah by rememberUpdatedState(selectedSurah)
  val latestOnSelectSurah by rememberUpdatedState(onSelectSurah)
  var pendingRowUserDrag by remember { mutableStateOf(false) }

  LaunchedEffect(rowState) {
    rowState.interactionSource.interactions.collect { interaction ->
      if (interaction is DragInteraction.Start) {
        pendingRowUserDrag = true
      }
    }
  }

  LaunchedEffect(rowState) {
    snapshotFlow {
      val layoutInfo = rowState.layoutInfo
      val viewportCenter =
        (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
      val centeredItem =
        layoutInfo.visibleItemsInfo.minByOrNull { item ->
          val itemCenter = item.offset + item.size / 2
          (itemCenter - viewportCenter).absoluteValue
        }
      val idx = (centeredItem?.index ?: rowState.firstVisibleItemIndex).coerceIn(0, surahs.lastIndex)
      Triple(rowState.isScrollInProgress, pendingRowUserDrag, idx)
    }
      .distinctUntilChanged()
      .filter { (scrolling, dragged, _) -> !scrolling && dragged }
      .collect { (_, _, settledIdx) ->
        pendingRowUserDrag = false
        val targetSurah = surahs[settledIdx]
        if (targetSurah.number != latestSelectedSurah.number) {
          latestOnSelectSurah(targetSurah)
        }
      }
  }

  LaunchedEffect(selectedSurah.number) {
    if (!rowState.isScrollInProgress && !pendingRowUserDrag) {
      val targetIdx = (selectedSurah.number - 1).coerceIn(0, surahs.lastIndex)
      val visibleCenter =
        rowState.layoutInfo.visibleItemsInfo.minByOrNull { item ->
          val viewportCenter =
            (rowState.layoutInfo.viewportStartOffset + rowState.layoutInfo.viewportEndOffset) / 2
          ((item.offset + item.size / 2) - viewportCenter).absoluteValue
        }?.index
      if (visibleCenter != targetIdx) {
        rowState.animateScrollToItem(targetIdx)
      }
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    // Category 1 Header
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.MenuBook,
          contentDescription = null,
          tint = DeepForestEmerald,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "سورة فھرست",
          fontSize = 14.sp,
          fontWeight = FontWeight.ExtraBold,
          color = DeepSepiaInk,
        )
      }
      Text(
        text = "کاٻي ⇄ ساڄي سلائيڊ (${selectedSurah.number}/114)",
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MutedUmberInk,
      )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val cardWidth = maxWidth
      LazyRow(
        state = rowState,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState),
        modifier = Modifier.fillMaxWidth().testTag("surah_horizontal_slide_row"),
      ) {
        itemsIndexed(surahs, key = { _, item -> item.number }) { _, surah ->
          val isSelected = surah.number == selectedSurah.number
          val cardInitialAyah =
            if (isSelected) selectedAyahNumber.coerceIn(1, surah.ayahCount) else 1
          Card(
            onClick = { onSelectSurah(surah) },
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (isSelected) DeepForestEmerald else MaterialTheme.colorScheme.surface,
              ),
            border =
              BorderStroke(
                width = if (isSelected) 2.dp else 1.25.dp,
                color =
                  if (isSelected) LightGoldenBorder else MaterialTheme.colorScheme.outline,
              ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
            modifier =
              Modifier.width(cardWidth)
                .height(98.dp)
                .testTag("surah_slide_card_${surah.number}"),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Surface(
                      color =
                        if (isSelected) LightGoldenBorder
                        else MaterialTheme.colorScheme.secondaryContainer,
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Text(
                        text = "سورة نمبر ${surah.number}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSelected) DeepForestEmerald else OnGoldContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      )
                    }

                    Surface(
                      color =
                        if (isSelected) Color.White.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                      shape = RoundedCornerShape(8.dp),
                    ) {
                      Text(
                        text = surah.revelationPlaceSindhi,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color(0xFFF6E9C9) else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      )
                    }
                  }

                  Icon(
                    imageVector = Icons.Rounded.SwipeLeft,
                    contentDescription = null,
                    tint =
                      if (isSelected) Color(0xFFF6E9C9).copy(alpha = 0.85f)
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                  )
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = surah.nameArabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else DeepSepiaInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(8.dp))
                  Text(
                    text = "آيتون ${surah.ayahCount}",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color =
                      if (isSelected) Color(0xFFF6E9C9)
                      else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                  )
                }
              }

              SurahCardAyahWheel(
                surah = surah,
                isSurahSelected = isSelected,
                externalAyahNumber = cardInitialAyah,
                onAyahSelected = { chosenAyah -> onSelectSurahAndAyah(surah, chosenAyah) },
                onOpenChosenAyah = { chosenAyah -> onOpenSurahAndAyahReader(surah, chosenAyah) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SurahCardAyahWheel(
  surah: SurahInfo,
  isSurahSelected: Boolean,
  externalAyahNumber: Int,
  onAyahSelected: (Int) -> Unit,
  onOpenChosenAyah: (Int) -> Unit,
) {
  val totalAyahs = surah.ayahCount.coerceAtLeast(1)
  val clampedExternal = externalAyahNumber.coerceIn(1, totalAyahs)
  val wheelState = rememberLazyListState(initialFirstVisibleItemIndex = clampedExternal - 1)
  val scope = rememberCoroutineScope()
  val latestExternal by rememberUpdatedState(clampedExternal)
  val latestSelected by rememberUpdatedState(isSurahSelected)
  val latestCallback by rememberUpdatedState(onAyahSelected)
  val latestOpenCallback by rememberUpdatedState(onOpenChosenAyah)
  var pendingUserDrag by remember(surah.number) { mutableStateOf(false) }

  val centeredIndex by remember(wheelState, totalAyahs) {
    derivedStateOf {
      val layoutInfo = wheelState.layoutInfo
      val viewportCenter =
        (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
      val centeredItem =
        layoutInfo.visibleItemsInfo.minByOrNull { item ->
          val itemCenter = item.offset + item.size / 2
          (itemCenter - viewportCenter).absoluteValue
        }
      (centeredItem?.index ?: wheelState.firstVisibleItemIndex).coerceIn(0, totalAyahs - 1)
    }
  }

  LaunchedEffect(wheelState) {
    wheelState.interactionSource.interactions.collect { interaction ->
      if (interaction is DragInteraction.Start) {
        pendingUserDrag = true
      }
    }
  }

  LaunchedEffect(wheelState, totalAyahs) {
    snapshotFlow {
      Triple(wheelState.isScrollInProgress, pendingUserDrag, centeredIndex + 1)
    }
      .distinctUntilChanged()
      .filter { (scrolling, userDragged, _) -> !scrolling && userDragged }
      .collect { (_, _, settledAyah) ->
        pendingUserDrag = false
        latestCallback(settledAyah.coerceIn(1, totalAyahs))
      }
  }

  LaunchedEffect(isSurahSelected, clampedExternal) {
    if (isSurahSelected && !wheelState.isScrollInProgress && !pendingUserDrag) {
      val targetIdx = (clampedExternal - 1).coerceIn(0, (totalAyahs - 1).coerceAtLeast(0))
      if (centeredIndex != targetIdx && targetIdx < totalAyahs) {
        runCatching { wheelState.animateScrollToItem(targetIdx) }
          .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
      }
    }
  }

  val activeSilverColor = Color(0xFFE5EAF2)
  val mutedSilverColor = SilverBorder.copy(alpha = 0.62f)
  val containerBg =
    if (isSurahSelected) Color(0xFF0C2E1E) else Color(0xFF1A3A2B)

  Surface(
    shape = RoundedCornerShape(12.dp),
    color = containerBg,
    border = BorderStroke(1.5.dp, LightGoldenBorder),
    modifier =
      Modifier.width(58.dp)
        .height(78.dp)
        .testTag("surah_ayah_wheel_${surah.number}"),
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      LazyColumn(
        state = wheelState,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = wheelState),
        contentPadding = PaddingValues(vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize(),
      ) {
        items(totalAyahs, key = { it + 1 }) { index ->
          val ayahNum = index + 1
          val isCenter = index == centeredIndex
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(26.dp)
                .clickable {
                  pendingUserDrag = false
                  if (isCenter && latestSelected && latestExternal == ayahNum) {
                    latestOpenCallback(ayahNum)
                  } else {
                    scope.launch { wheelState.animateScrollToItem(index) }
                    latestCallback(ayahNum)
                  }
                }
                .testTag("surah_ayah_wheel_item_${surah.number}_$ayahNum"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = ayahNum.toString(),
              fontSize = if (isCenter) 15.5.sp else 11.5.sp,
              fontWeight = if (isCenter) FontWeight.ExtraBold else FontWeight.Medium,
              color = if (isCenter) activeSilverColor else mutedSilverColor,
              style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Ltr),
              textAlign = TextAlign.Center,
              maxLines = 1,
            )
          }
        }
      }

      HorizontalDivider(
        thickness = 1.dp,
        color = LightGoldenBorder.copy(alpha = 0.72f),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 26.dp, start = 6.dp, end = 6.dp),
      )
      HorizontalDivider(
        thickness = 1.dp,
        color = LightGoldenBorder.copy(alpha = 0.72f),
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp, start = 6.dp, end = 6.dp),
      )
    }
  }
}

@Composable
private fun QariCardsHorizontalStrip(
  reciters: List<Reciter>,
  selectedReciter: Reciter,
  onSelectReciter: (Reciter) -> Unit,
  onOpenAddLocalQari: () -> Unit,
  onDeleteLocalQari: (Reciter) -> Unit,
) {
  val list =
    remember(reciters, selectedReciter.id) {
      val top = reciters.take(28)
      if (top.any { it.id == selectedReciter.id }) top else listOf(selectedReciter) + top
    }
  val initialIdx = list.indexOfFirst { it.id == selectedReciter.id }.coerceAtLeast(0)
  val rowState = rememberLazyListState(initialFirstVisibleItemIndex = initialIdx)
  val latestSelectedReciter by rememberUpdatedState(selectedReciter)
  val latestOnSelectReciter by rememberUpdatedState(onSelectReciter)
  var pendingRowUserDrag by remember { mutableStateOf(false) }

  LaunchedEffect(rowState) {
    rowState.interactionSource.interactions.collect { interaction ->
      if (interaction is DragInteraction.Start) {
        pendingRowUserDrag = true
      }
    }
  }

  LaunchedEffect(rowState, list) {
    snapshotFlow {
      val layoutInfo = rowState.layoutInfo
      val viewportCenter =
        (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
      val centeredItem =
        layoutInfo.visibleItemsInfo.minByOrNull { item ->
          val itemCenter = item.offset + item.size / 2
          (itemCenter - viewportCenter).absoluteValue
        }
      val idx = (centeredItem?.index ?: rowState.firstVisibleItemIndex).coerceAtLeast(0)
      Triple(rowState.isScrollInProgress, pendingRowUserDrag, idx)
    }
      .distinctUntilChanged()
      .filter { (scrolling, dragged, _) -> !scrolling && dragged }
      .collect { (_, _, settledIdx) ->
        pendingRowUserDrag = false
        val targetReciter = list.getOrNull(settledIdx) ?: return@collect
        if (targetReciter.id != latestSelectedReciter.id) {
          latestOnSelectReciter(targetReciter)
        }
      }
  }

  LaunchedEffect(selectedReciter.id, list.size) {
    if (!rowState.isScrollInProgress && !pendingRowUserDrag) {
      val idx = list.indexOfFirst { it.id == selectedReciter.id }
      if (idx in list.indices) {
        val visibleCenter =
          rowState.layoutInfo.visibleItemsInfo.minByOrNull { item ->
            val viewportCenter =
              (rowState.layoutInfo.viewportStartOffset + rowState.layoutInfo.viewportEndOffset) / 2
            ((item.offset + item.size / 2) - viewportCenter).absoluteValue
          }?.index
        if (visibleCenter != idx) {
          runCatching { rowState.animateScrollToItem(idx) }
            .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
        }
      }
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    // Category 2 Header: Chosen Qaris + '+' Add Local Qari pill
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.RecordVoiceOver,
          contentDescription = null,
          tint = OnGoldContainer,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "دنيا جا چونڊ قاري",
          fontSize = 14.sp,
          fontWeight = FontWeight.ExtraBold,
          color = DeepSepiaInk,
        )
      }

      Surface(
        onClick = onOpenAddLocalQari,
        shape = RoundedCornerShape(999.dp),
        color = SoftGoldButtonBg,
        border = BorderStroke(1.dp, LightGoldenBorder),
        modifier =
          Modifier.defaultMinSize(minHeight = 30.dp)
            .testTag("add_local_qari_header_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = "مقامي قاري رڪارڊ ڪريو",
            tint = DeepForestEmerald,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "مقامي قاري +",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = OnGoldContainer,
          )
        }
      }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val cardWidth = maxWidth
      LazyRow(
        state = rowState,
        flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().testTag("qari_horizontal_slide_row"),
      ) {
        itemsIndexed(list, key = { _, rec -> rec.id }) { index, reciter ->
          val isSelected = reciter.id == selectedReciter.id
          Card(
            onClick = { onSelectReciter(reciter) },
            shape = RoundedCornerShape(16.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = if (isSelected) QariSelectedCardTint else QariCardTint,
              ),
            border =
              BorderStroke(
                width = if (isSelected) 2.dp else 1.25.dp,
                color =
                  if (isSelected) MaterialTheme.colorScheme.secondary
                  else LightGoldenBorder.copy(alpha = 0.75f),
              ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp),
            modifier =
              Modifier.width(cardWidth)
                .height(88.dp)
                .testTag("qari_slide_card_${reciter.id}"),
          ) {
            Column(
              modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    color =
                      if (isSelected) LightGoldenBorder
                      else MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Text(
                      text = "قاري نمبر ${index + 1}",
                      fontSize = 11.5.sp,
                      fontWeight = FontWeight.ExtraBold,
                      color = if (isSelected) DeepForestEmerald else OnGoldContainer,
                      maxLines = 1,
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                  }
                  Box(
                    modifier =
                      Modifier.size(24.dp)
                        .clip(CircleShape)
                        .background(
                          if (isSelected) MaterialTheme.colorScheme.secondary
                          else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = if (reciter.isLocalCustom) Icons.Rounded.Mic else Icons.Rounded.Person,
                      contentDescription = null,
                      tint = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                  Text(
                    text = if (reciter.isLocalCustom) "مقامي قاري رڪارڊنگ" else "مشهور قاري",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnGoldContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    color =
                      if (isSelected) MaterialTheme.colorScheme.primary
                      else Color.White.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(8.dp),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = if (isSelected) Color.White else OnGoldContainer,
                        modifier = Modifier.size(13.dp),
                      )
                      Text(
                        text = reciter.countrySindhi,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else OnGoldContainer,
                        maxLines = 1,
                      )
                    }
                  }

                  if (reciter.isLocalCustom) {
                    Surface(
                      onClick = { onDeleteLocalQari(reciter) },
                      color = SoftRoseButtonBg,
                      shape = CircleShape,
                      modifier =
                        Modifier.size(28.dp)
                          .testTag("delete_local_qari_${reciter.id}"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Rounded.DeleteOutline,
                          contentDescription = "مقامي قاري هٽايو",
                          tint = SoftRoseButtonInk,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    }
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = reciter.name,
                  fontFamily = AmiriFontFamily,
                  fontSize = 25.sp,
                  lineHeight = 30.sp,
                  fontWeight = FontWeight.Bold,
                  color = DeepSepiaInk,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                  imageVector = Icons.Rounded.SwipeLeft,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        // Trailing '+' Card at end of Qari slide row for recording/adding a Local Qari
        item(key = "add_local_qari_card") {
          Card(
            onClick = onOpenAddLocalQari,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SoftGoldButtonBg),
            border = BorderStroke(1.5.dp, LightGoldenBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier =
              Modifier.width(cardWidth)
                .height(88.dp)
                .testTag("add_local_qari_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              Surface(
                color = DeepForestEmerald,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "مقامي قاري شامل ڪريو",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                  )
                }
              }
              Spacer(Modifier.width(12.dp))
              Column {
                Text(
                  text = "مقامي قاري جو آواز شامل ڪريو +",
                  fontSize = 16.sp,
                  fontWeight = FontWeight.ExtraBold,
                  color = DeepForestEmerald,
                )
                Text(
                  text = "رڪارڊ ڪريو يا فون مان تلاوت شامل ڪريو",
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = OnGoldContainer,
                )
              }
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
  userEmail: String?,
  useElevenLabsForSindhi: Boolean,
  activeVoiceLabel: String,
  onOpenElevenLabsSettings: () -> Unit,
  onOpenFullOptionsSheet: () -> Unit,
  onOpenArabicQariPicker: () -> Unit,
  onOpenGeminiAssistant: () -> Unit,
  onNavigateTab: (HomeTab) -> Unit,
  onSignOut: (() -> Unit)? = null,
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
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_quran_vision_logo),
          contentDescription = stringResource(R.string.app_name),
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)),
        )
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleSmall.copy(textDirection = TextDirection.Ltr),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text = "ElevenLabs ۽ وڌيڪ آپشن",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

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

      if (!userEmail.isNullOrBlank() && onSignOut != null) {
        HorizontalDivider(color = LightGoldenBorder.copy(alpha = 0.5f))
        FilledTonalButton(
          onClick = {
            onDismiss()
            onSignOut()
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("لاگ آئوٽ ($userEmail)", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}
