package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SurahCatalog
import com.example.model.PlaybackUiState
import com.example.model.SurahInfo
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
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.ParchmentBorder
import com.example.ui.theme.SoftEmeraldContainer
import com.example.ui.theme.SoftGoldContainer
import com.example.ui.theme.SoftMintButtonBg
import com.example.ui.theme.SoftMintButtonInk
import com.example.ui.theme.WarmParchmentBg

private data class QuickCardPalette(
  val surface: Color,
  val border: Color,
  val ink: Color,
)

private val QuickCardPalettes =
  listOf(
    QuickCardPalette(
      surface = ModernCardTealSurface,
      border = ModernCardTealBorder,
      ink = ModernCardTealInk,
    ),
    QuickCardPalette(
      surface = ModernCardChampagneSurface,
      border = ModernCardChampagneBorder,
      ink = ModernCardChampagneInk,
    ),
    QuickCardPalette(
      surface = ModernCardSkySurface,
      border = ModernCardSkyBorder,
      ink = ModernCardSkyInk,
    ),
    QuickCardPalette(
      surface = ModernCardLavenderSurface,
      border = ModernCardLavenderBorder,
      ink = ModernCardLavenderInk,
    ),
  )

@Composable
fun FavoriteSurahsQuickPlayBar(
  favoriteSurahs: List<SurahInfo>,
  playback: PlaybackUiState,
  onPlaySurah: (SurahInfo) -> Unit,
  onOpenPickFavoriteSurahs: () -> Unit,
  modifier: Modifier = Modifier,
) {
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
              colors = listOf(WarmParchmentBg.copy(alpha = 0.55f), IvoryCardSurface)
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
              Modifier.size(28.dp)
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
              text = "پسنديده سورتون",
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
          onClick = onOpenPickFavoriteSurahs,
          shape = RoundedCornerShape(14.dp),
          color = SoftGoldContainer,
          contentColor = OnGoldContainer,
          border = BorderStroke(1.dp, LightGoldenBorder),
          modifier =
            Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("edit_favorite_surahs_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "پسنديده سورتون چونڊيو",
              modifier = Modifier.size(17.dp),
            )
            Text(
              text = "چونڊيو",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
          }
        }
      }

      if (favoriteSurahs.isEmpty()) {
        Surface(
          onClick = onOpenPickFavoriteSurahs,
          shape = RoundedCornerShape(18.dp),
          color = SoftMintButtonBg,
          border = BorderStroke(1.25.dp, ModernCardTealBorder),
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 12.dp)
              .defaultMinSize(minHeight = 64.dp)
              .testTag("empty_favorite_surahs_add_button"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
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
              text = "پنهنجون پسنديده سورتون شامل ڪريو",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = SoftMintButtonInk,
            )
          }
        }
      } else {
        LazyRow(
          modifier = Modifier.fillMaxWidth().testTag("favorite_surahs_quick_play_row"),
          contentPadding = PaddingValues(horizontal = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          itemsIndexed(
            items = favoriteSurahs,
            key = { _, surah -> surah.number },
          ) { index, surah ->
            val isActiveSurah =
              playback.isVisible &&
                !playback.isStopped &&
                playback.surah?.number == surah.number
            val isPlayingThis = isActiveSurah && playback.isPlaying
            val palette = QuickCardPalettes[index % QuickCardPalettes.size]

            FavoriteSurahQuickCard(
              surah = surah,
              isActiveSurah = isActiveSurah,
              isPlayingThis = isPlayingThis,
              activeAyahNumber = playback.currentAyahNumber ?: 1,
              palette = palette,
              onClick = { onPlaySurah(surah) },
            )
          }

          item(key = "add_more_favorite_surah_card") {
            Surface(
              onClick = onOpenPickFavoriteSurahs,
              shape = RoundedCornerShape(18.dp),
              color = WarmParchmentBg,
              border = BorderStroke(1.25.dp, LightGoldenBorder),
              modifier =
                Modifier.width(106.dp)
                  .heightIn(min = 84.dp)
                  .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                  .testTag("add_more_favorite_surahs_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Box(
                  modifier =
                    Modifier.size(28.dp)
                      .clip(CircleShape)
                      .background(SoftGoldContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "وڌيڪ سورتون شامل ڪريو",
                    tint = OnGoldContainer,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                  text = "وڌيڪ سورتون",
                  fontSize = 11.sp,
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
private fun FavoriteSurahQuickCard(
  surah: SurahInfo,
  isActiveSurah: Boolean,
  isPlayingThis: Boolean,
  activeAyahNumber: Int,
  palette: QuickCardPalette,
  onClick: () -> Unit,
) {
  val backgroundBrush =
    if (isActiveSurah) {
      Brush.linearGradient(
        colors = listOf(DeepForestEmerald, ModernEmeraldGradientEnd)
      )
    } else {
      Brush.linearGradient(
        colors = listOf(palette.surface, IvoryCardSurface)
      )
    }

  val borderStroke =
    if (isActiveSurah) {
      BorderStroke(1.75.dp, LightGoldenBorder)
    } else {
      BorderStroke(1.2.dp, palette.border)
    }

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = Color.Transparent,
    border = borderStroke,
    shadowElevation = if (isActiveSurah) 5.dp else 2.dp,
    modifier =
      Modifier.width(156.dp)
        .heightIn(min = 84.dp)
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .testTag("favorite_surah_quick_card_${surah.number}"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(backgroundBrush)
          .padding(horizontal = 11.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color =
            if (isActiveSurah) {
              SoftGoldContainer.copy(alpha = 0.22f)
            } else {
              palette.ink.copy(alpha = 0.1f)
            },
        ) {
          Text(
            text = surah.number.toString().padStart(2, '0'),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isActiveSurah) SoftGoldContainer else palette.ink,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }

        Box(
          modifier =
            Modifier.size(28.dp)
              .clip(CircleShape)
              .background(if (isActiveSurah) SoftGoldContainer else palette.ink),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector =
              if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription =
              if (isPlayingThis) "${surah.nameArabic} روڪيو" else "${surah.nameArabic} پلي ڪريو",
            tint = if (isActiveSurah) DeepForestEmerald else Color.White,
            modifier = Modifier.size(17.dp),
          )
        }
      }

      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = surah.nameArabic,
          fontFamily = AmiriFontFamily,
          fontSize = 17.sp,
          lineHeight = 20.sp,
          fontWeight = FontWeight.Bold,
          color = if (isActiveSurah) Color.White else palette.ink,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text =
            when {
              isPlayingThis -> "هلي پئي • آيت $activeAyahNumber"
              isActiveSurah -> "روڪيل • آيت $activeAyahNumber"
              else -> "آيتون ${surah.ayahCount} • ${surah.revelationPlaceSindhi}"
            },
          fontSize = 10.sp,
          fontWeight = if (isActiveSurah) FontWeight.Bold else FontWeight.Medium,
          color =
            if (isActiveSurah) SoftGoldContainer else palette.ink.copy(alpha = 0.78f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickFavoriteSurahsSheet(
  favoriteSurahNumbers: Set<Int>,
  onToggleFavoriteSurah: (SurahInfo) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }

  val filteredSurahs =
    remember(query) {
      val trimmed = query.trim()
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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "پسنديده سورتون چونڊيو",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = DeepForestEmerald,
          )
          Text(
            text = "چونڊيل سورتون هيٺ ڪارڊ بٽن طور نظر اينديون (${favoriteSurahNumbers.size})",
            style = MaterialTheme.typography.bodySmall,
            color = MutedUmberInk,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier =
            Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
              .testTag("close_pick_favorite_surahs_sheet"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "بند ڪريو",
            tint = DeepSepiaInk,
          )
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        singleLine = true,
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = DeepForestEmerald,
          )
        },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(
              onClick = { query = "" },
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
            text = "سورت جو نالو يا نمبر لکو (مثال: يس، 36)...",
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth().testTag("pick_favorite_surah_search_input"),
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(380.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(items = filteredSurahs, key = { it.number }) { surah ->
          val isPinned = surah.number in favoriteSurahNumbers
          Surface(
            onClick = { onToggleFavoriteSurah(surah) },
            shape = RoundedCornerShape(16.dp),
            color = if (isPinned) SoftEmeraldContainer else WarmParchmentBg.copy(alpha = 0.6f),
            border =
              BorderStroke(
                width = if (isPinned) 1.5.dp else 1.dp,
                color = if (isPinned) DeepForestEmerald else ParchmentBorder,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .testTag("pick_favorite_surah_row_${surah.number}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(36.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(if (isPinned) DeepForestEmerald else SoftGoldContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = surah.number.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPinned) Color.White else OnGoldContainer,
                  )
                }

                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = surah.nameArabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepSepiaInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${surah.englishName} • ${surah.revelationPlaceSindhi} • آيتون ${surah.ayahCount}",
                    fontSize = 12.sp,
                    color = MutedUmberInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Icon(
                imageVector =
                  if (isPinned) Icons.Rounded.CheckCircle else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isPinned) "چونڊيل" else "پسنديده ۾ شامل ڪريو",
                tint = if (isPinned) DeepForestEmerald else MutedUmberInk,
                modifier = Modifier.size(24.dp),
              )
            }
          }
        }
      }

      FilledTonalButton(
        onClick = onDismiss,
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.filledTonalButtonColors(
            containerColor = DeepForestEmerald,
            contentColor = Color.White,
          ),
        modifier =
          Modifier.fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("done_pick_favorite_surahs_button"),
      ) {
        Text(
          text = "مڪمل (${favoriteSurahNumbers.size})",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
