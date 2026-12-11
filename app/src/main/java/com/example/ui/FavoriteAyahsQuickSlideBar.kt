package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SurahCatalog
import com.example.model.FavoriteAyahQuickItem
import com.example.model.PlaybackUiState
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DeepForestEmerald
import com.example.ui.theme.DeepSepiaInk
import com.example.ui.theme.IvoryCardSurface
import com.example.ui.theme.LightGoldenBorder
import com.example.ui.theme.ModernCardChampagneBorder
import com.example.ui.theme.ModernCardChampagneInk
import com.example.ui.theme.ModernCardChampagneSurface
import com.example.ui.theme.ModernCardLavenderBorder
import com.example.ui.theme.ModernCardLavenderInk
import com.example.ui.theme.ModernCardLavenderSurface
import com.example.ui.theme.ModernCardSkyBorder
import com.example.ui.theme.ModernCardSkyInk
import com.example.ui.theme.ModernCardSkySurface
import com.example.ui.theme.ModernCardTealBorder
import com.example.ui.theme.ModernCardTealInk
import com.example.ui.theme.ModernCardTealSurface
import com.example.ui.theme.ModernEmeraldGradientEnd
import com.example.ui.theme.MutedUmberInk
import com.example.ui.theme.NotoSindhiFontFamily
import com.example.ui.theme.NotoUrduFontFamily
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftGoldContainer
import com.example.ui.theme.SoftMintButtonBg
import com.example.ui.theme.SoftMintButtonInk
import com.example.ui.theme.WarmParchmentBg

private data class AyahSlidePalette(
  val surface: Color,
  val border: Color,
  val ink: Color,
)

private val AyahSlidePalettes =
  listOf(
    AyahSlidePalette(
      surface = ModernCardTealSurface,
      border = ModernCardTealBorder,
      ink = ModernCardTealInk,
    ),
    AyahSlidePalette(
      surface = ModernCardChampagneSurface,
      border = ModernCardChampagneBorder,
      ink = ModernCardChampagneInk,
    ),
    AyahSlidePalette(
      surface = ModernCardSkySurface,
      border = ModernCardSkyBorder,
      ink = ModernCardSkyInk,
    ),
    AyahSlidePalette(
      surface = ModernCardLavenderSurface,
      border = ModernCardLavenderBorder,
      ink = ModernCardLavenderInk,
    ),
  )

@Composable
fun FavoriteAyahsQuickSlideBar(
  favoriteAyahs: List<FavoriteAyahQuickItem>,
  selectedLanguage: TranslationLanguage,
  playback: PlaybackUiState,
  onPlayAyah: (FavoriteAyahQuickItem) -> Unit,
  onOpenPickFavoriteAyahs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val rowState = rememberLazyListState()

  Surface(
    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
    color = IvoryCardSurface,
    border = BorderStroke(1.dp, LightGoldenBorder.copy(alpha = 0.65f)),
    shadowElevation = 6.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.verticalGradient(
              colors = listOf(WarmParchmentBg.copy(alpha = 0.6f), IvoryCardSurface)
            )
          )
          .padding(top = 8.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(30.dp)
                .clip(CircleShape)
                .background(SoftEmeraldContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Favorite,
              contentDescription = null,
              tint = DeepForestEmerald,
              modifier = Modifier.size(16.dp),
            )
          }

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "پسنديده آيات",
              fontFamily = NotoSindhiFontFamily,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = DeepSepiaInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            val playingSurah = playback.surah
            if (playback.isVisible && !playback.isStopped && playingSurah != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                if (playback.isBuffering) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(10.dp),
                    strokeWidth = 1.8.dp,
                    color = DeepForestEmerald,
                  )
                } else {
                  Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = DeepForestEmerald,
                    modifier = Modifier.size(13.dp),
                  )
                }
                Text(
                  text = "${playingSurah.nameArabic} • آيت ${playback.currentAyahNumber ?: 1}",
                  fontFamily = NotoSindhiFontFamily,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = DeepForestEmerald,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        Surface(
          onClick = onOpenPickFavoriteAyahs,
          shape = RoundedCornerShape(14.dp),
          color = SoftGoldContainer,
          contentColor = OnGoldContainer,
          border = BorderStroke(1.dp, LightGoldenBorder),
          modifier =
            Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("edit_favorite_ayahs_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "پسنديده آيت چونڊيو",
              modifier = Modifier.size(17.dp),
            )
            Text(
              text = "آيت چونڊيو",
              fontFamily = NotoSindhiFontFamily,
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }

      if (favoriteAyahs.isEmpty()) {
        Surface(
          onClick = onOpenPickFavoriteAyahs,
          shape = RoundedCornerShape(18.dp),
          color = SoftMintButtonBg,
          border = BorderStroke(1.25.dp, ModernCardTealBorder),
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 12.dp)
              .defaultMinSize(minHeight = 74.dp)
              .testTag("empty_favorite_ayahs_add_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              tint = SoftMintButtonInk,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "پنهنجي پسنديده آيت شامل ڪريو",
              fontFamily = NotoSindhiFontFamily,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = SoftMintButtonInk,
            )
          }
        }
      } else {
        LazyRow(
          state = rowState,
          flingBehavior = rememberSnapFlingBehavior(lazyListState = rowState),
          modifier = Modifier.fillMaxWidth().testTag("favorite_ayahs_quick_slide_row"),
          contentPadding = PaddingValues(horizontal = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          itemsIndexed(
            items = favoriteAyahs,
            key = { _, item -> "${item.surahNumber}_${item.ayahNumber}" },
          ) { index, item ->
            val surah = SurahCatalog.findSurah(item.surahNumber)
            val isActiveAyah =
              playback.isVisible &&
                !playback.isStopped &&
                playback.surah?.number == item.surahNumber &&
                playback.currentAyahNumber == item.ayahNumber
            val isPlayingThis = isActiveAyah && playback.isPlaying
            val palette = AyahSlidePalettes[index % AyahSlidePalettes.size]

            FavoriteAyahSlideCard(
              item = item,
              surah = surah,
              selectedLanguage = selectedLanguage,
              isActiveAyah = isActiveAyah,
              isPlayingThis = isPlayingThis,
              palette = palette,
              onClick = { onPlayAyah(item) },
            )
          }

          item(key = "add_more_favorite_ayah_card") {
            Surface(
              onClick = onOpenPickFavoriteAyahs,
              shape = RoundedCornerShape(18.dp),
              color = WarmParchmentBg,
              border = BorderStroke(1.25.dp, LightGoldenBorder),
              modifier =
                Modifier.width(114.dp)
                  .heightIn(min = 104.dp)
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("add_more_favorite_ayahs_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Box(
                  modifier =
                    Modifier.size(30.dp)
                      .clip(CircleShape)
                      .background(SoftGoldContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "وڌيڪ آيت شامل ڪريو",
                    tint = OnGoldContainer,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = "وڌيڪ آيات",
                  fontFamily = NotoSindhiFontFamily,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = OnGoldContainer,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FavoriteAyahSlideCard(
  item: FavoriteAyahQuickItem,
  surah: SurahInfo,
  selectedLanguage: TranslationLanguage,
  isActiveAyah: Boolean,
  isPlayingThis: Boolean,
  palette: AyahSlidePalette,
  onClick: () -> Unit,
) {
  val backgroundBrush =
    if (isActiveAyah) {
      Brush.linearGradient(
        colors = listOf(DeepForestEmerald, ModernEmeraldGradientEnd)
      )
    } else {
      Brush.linearGradient(
        colors = listOf(palette.surface, IvoryCardSurface)
      )
    }

  val borderStroke =
    if (isActiveAyah) {
      BorderStroke(1.75.dp, LightGoldenBorder)
    } else {
      BorderStroke(1.2.dp, palette.border)
    }

  val subtitleText: String
  val subtitleFont: FontFamily
  val subtitleLtr: Boolean
  when {
    isPlayingThis -> {
      subtitleText = "هلي پئي • ${surah.nameArabic} • آيت ${item.ayahNumber}"
      subtitleFont = NotoSindhiFontFamily
      subtitleLtr = false
    }
    isActiveAyah -> {
      subtitleText = "روڪيل • ${surah.nameArabic} • آيت ${item.ayahNumber}"
      subtitleFont = NotoSindhiFontFamily
      subtitleLtr = false
    }
    selectedLanguage == TranslationLanguage.URDU && !item.urduSnippet.isNullOrBlank() -> {
      subtitleText = item.urduSnippet
      subtitleFont = NotoUrduFontFamily
      subtitleLtr = false
    }
    selectedLanguage == TranslationLanguage.ENGLISH && !item.englishSnippet.isNullOrBlank() -> {
      subtitleText = item.englishSnippet
      subtitleFont = FontFamily.SansSerif
      subtitleLtr = true
    }
    selectedLanguage == TranslationLanguage.SINDHI && !item.sindhiSnippet.isNullOrBlank() -> {
      subtitleText = item.sindhiSnippet
      subtitleFont = NotoSindhiFontFamily
      subtitleLtr = false
    }
    else -> {
      subtitleText =
        item.sindhiSnippet
          ?: item.urduSnippet
          ?: "${surah.revelationPlaceSindhi} • سورة ${surah.number} • آيت ${item.ayahNumber}"
      subtitleFont = NotoSindhiFontFamily
      subtitleLtr = false
    }
  }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = Color.Transparent,
    border = borderStroke,
    shadowElevation = if (isActiveAyah) 5.dp else 2.dp,
    modifier =
      Modifier.width(236.dp)
        .heightIn(min = 104.dp)
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .testTag("favorite_ayah_slide_card_${item.surahNumber}_${item.ayahNumber}"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(backgroundBrush)
          .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color =
            if (isActiveAyah) {
              SoftGoldContainer.copy(alpha = 0.22f)
            } else {
              palette.ink.copy(alpha = 0.1f)
            },
          modifier = Modifier.weight(1f, fill = false),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (item.isFromBookmark) {
              Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = if (isActiveAyah) SoftGoldContainer else palette.ink,
                modifier = Modifier.size(12.dp),
              )
            }
            Text(
              text = "${surah.nameArabic} • آيت ${item.ayahNumber}",
              fontFamily = NotoSindhiFontFamily,
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = if (isActiveAyah) SoftGoldContainer else palette.ink,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
          modifier =
            Modifier.size(30.dp)
              .clip(CircleShape)
              .background(if (isActiveAyah) SoftGoldContainer else palette.ink),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector =
              if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription =
              if (isPlayingThis) "${surah.nameArabic} آيت ${item.ayahNumber} روڪيو"
              else "${surah.nameArabic} آيت ${item.ayahNumber} پلي ڪريو",
            tint = if (isActiveAyah) DeepForestEmerald else Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Text(
        text = item.arabicSnippet,
        fontFamily = AmiriFontFamily,
        fontSize = 17.5.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold,
        color = if (isActiveAyah) Color.White else palette.ink,
        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl),
        textAlign = TextAlign.Right,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
      )

      Text(
        text = subtitleText,
        fontFamily = subtitleFont,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        fontWeight = if (isActiveAyah) FontWeight.Bold else FontWeight.Medium,
        color =
          if (isActiveAyah) SoftGoldContainer else palette.ink.copy(alpha = 0.8f),
        style =
          MaterialTheme.typography.bodySmall.copy(
            textDirection = if (subtitleLtr) TextDirection.Ltr else TextDirection.Rtl
          ),
        textAlign = if (subtitleLtr) TextAlign.Left else TextAlign.Right,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickFavoriteAyahSheet(
  favoriteAyahs: List<FavoriteAyahQuickItem>,
  initialSurah: SurahInfo,
  initialAyahNumber: Int,
  onToggleFavoriteAyah: (Int, Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var searchQuery by remember { mutableStateOf("") }
  var pickedSurah by remember { mutableStateOf(initialSurah) }
  var pickedAyah by remember {
    mutableIntStateOf(initialAyahNumber.coerceIn(1, initialSurah.ayahCount))
  }
  var ayahInputText by remember {
    mutableStateOf(initialAyahNumber.coerceIn(1, initialSurah.ayahCount).toString())
  }

  val filteredSurahs =
    remember(searchQuery) {
      val trimmed = searchQuery.trim()
      if (trimmed.isEmpty()) {
        SurahCatalog.allSurahs
      } else {
        SurahCatalog.allSurahs.filter { surah ->
          surah.nameArabic.contains(trimmed, ignoreCase = true) ||
            surah.englishName.contains(trimmed, ignoreCase = true) ||
            surah.number.toString() == trimmed
        }
      }
    }

  val isCurrentPairPinned =
    remember(favoriteAyahs, pickedSurah.number, pickedAyah) {
      favoriteAyahs.any {
        it.surahNumber == pickedSurah.number && it.ayahNumber == pickedAyah
      }
    }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = IvoryCardSurface,
    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "پسنديده آيت چونڊيو",
            fontFamily = NotoSindhiFontFamily,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = DeepForestEmerald,
          )
          Text(
            text = "سورة ۽ آيت جو نمبر چونڊي پنهنجي سلائيڊ ۾ شامل ڪريو (${favoriteAyahs.size})",
            fontFamily = NotoSindhiFontFamily,
            style = MaterialTheme.typography.bodySmall,
            color = MutedUmberInk,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier =
            Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("close_pick_favorite_ayahs_sheet"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "بند ڪريو",
            tint = DeepSepiaInk,
          )
        }
      }

      // Ayah picker card for the selected Surah
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftEmeraldContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.25.dp, LightGoldenBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${pickedSurah.nameArabic} (آيتون 1-${pickedSurah.ayahCount})",
              fontFamily = AmiriFontFamily,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              color = DeepForestEmerald,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = SoftGoldContainer,
            ) {
              Text(
                text = "آيت $pickedAyah",
                fontFamily = NotoSindhiFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = OnGoldContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              onClick = {
                val next = (pickedAyah - 1).coerceIn(1, pickedSurah.ayahCount)
                pickedAyah = next
                ayahInputText = next.toString()
              },
              shape = RoundedCornerShape(12.dp),
              color = IvoryCardSurface,
              border = BorderStroke(1.dp, LightGoldenBorder),
              modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Remove,
                  contentDescription = "آيت گھٽايو",
                  tint = DeepForestEmerald,
                )
              }
            }

            OutlinedTextField(
              value = ayahInputText,
              onValueChange = { raw ->
                val digitsOnly = raw.filter { it.isDigit() }.take(3)
                ayahInputText = digitsOnly
                digitsOnly.toIntOrNull()?.let { n ->
                  pickedAyah = n.coerceIn(1, pickedSurah.ayahCount)
                }
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              label = { Text("آيت نمبر") },
              shape = RoundedCornerShape(12.dp),
              modifier =
                Modifier.weight(1f).testTag("pick_favorite_ayah_number_input"),
            )

            Surface(
              onClick = {
                val next = (pickedAyah + 1).coerceIn(1, pickedSurah.ayahCount)
                pickedAyah = next
                ayahInputText = next.toString()
              },
              shape = RoundedCornerShape(12.dp),
              color = IvoryCardSurface,
              border = BorderStroke(1.dp, LightGoldenBorder),
              modifier = Modifier.size(48.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = "آيت وڌايو",
                  tint = DeepForestEmerald,
                )
              }
            }

            FilledTonalButton(
              onClick = { onToggleFavoriteAyah(pickedSurah.number, pickedAyah) },
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.filledTonalButtonColors(
                  containerColor =
                    if (isCurrentPairPinned) SoftGoldContainer else DeepForestEmerald,
                  contentColor = if (isCurrentPairPinned) OnGoldContainer else Color.White,
                ),
              modifier =
                Modifier.defaultMinSize(minHeight = 48.dp)
                  .testTag("toggle_selected_favorite_ayah_button"),
            ) {
              Text(
                text = if (isCurrentPairPinned) "هٽايو" else "شامل ڪريو",
                fontFamily = NotoSindhiFontFamily,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      if (favoriteAyahs.isNotEmpty()) {
        Text(
          text = "موجود پسنديده آيات",
          fontFamily = NotoSindhiFontFamily,
          fontSize = 12.5.sp,
          fontWeight = FontWeight.Bold,
          color = DeepForestEmerald,
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(
            items = favoriteAyahs,
            key = { "chip_${it.surahNumber}_${it.ayahNumber}" },
          ) { item ->
            val surah = SurahCatalog.findSurah(item.surahNumber)
            Surface(
              onClick = {
                if (!item.isFromBookmark) {
                  onToggleFavoriteAyah(item.surahNumber, item.ayahNumber)
                }
              },
              shape = RoundedCornerShape(999.dp),
              color = SoftGoldContainer,
              border = BorderStroke(1.dp, LightGoldenBorder),
              modifier = Modifier.defaultMinSize(minHeight = 40.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Text(
                  text = "${surah.nameArabic} : ${item.ayahNumber}",
                  fontFamily = NotoSindhiFontFamily,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = OnGoldContainer,
                )
                if (!item.isFromBookmark) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "هٽايو",
                    tint = OnGoldContainer,
                    modifier = Modifier.size(15.dp),
                  )
                }
              }
            }
          }
        }
      }

      HorizontalDivider(color = ParchmentBorder)

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        singleLine = true,
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = DeepForestEmerald,
          )
        },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(
              onClick = { searchQuery = "" },
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "ڳولا صاف ڪريو",
                tint = MutedUmberInk,
              )
            }
          }
        },
        placeholder = {
          Text(
            text = "سورت چونڊيو (مثال: البقرة، 2، يس)...",
            fontFamily = NotoSindhiFontFamily,
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth().testTag("pick_favorite_ayah_surah_search_input"),
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(230.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(items = filteredSurahs, key = { it.number }) { surah ->
          val isSelected = surah.number == pickedSurah.number
          Surface(
            onClick = {
              pickedSurah = surah
              pickedAyah = 1
              ayahInputText = "1"
            },
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) SoftEmeraldContainer else WarmParchmentBg.copy(alpha = 0.6f),
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) DeepForestEmerald else ParchmentBorder,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .testTag("pick_favorite_ayah_surah_row_${surah.number}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(34.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(if (isSelected) DeepForestEmerald else SoftGoldContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = surah.number.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else OnGoldContainer,
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = surah.nameArabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepSepiaInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${surah.englishName} • آيتون ${surah.ayahCount}",
                    fontSize = 11.5.sp,
                    color = MutedUmberInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.CheckCircle,
                  contentDescription = "چونڊيل",
                  tint = DeepForestEmerald,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }

      FilledTonalButton(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        colors =
          ButtonDefaults.filledTonalButtonColors(
            containerColor = DeepForestEmerald,
            contentColor = Color.White,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("done_pick_favorite_ayahs_button"),
      ) {
        Text(
          text = "مڪمل (${favoriteAyahs.size})",
          fontFamily = NotoSindhiFontFamily,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
