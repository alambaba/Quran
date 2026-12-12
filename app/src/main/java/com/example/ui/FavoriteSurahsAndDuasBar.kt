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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.model.QuranDuaCatalog
import com.example.model.QuranDuaItem
import com.example.model.SurahInfo
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.DeepForestEmerald
import com.example.ui.theme.DeepSepiaInk
import com.example.ui.theme.HeroLightBadgeText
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
import com.example.ui.theme.SoftGoldButtonBg
import com.example.ui.theme.SoftGoldContainer
import com.example.ui.theme.WarmParchmentBg

private data class QuickSlidePalette(
  val surface: Color,
  val border: Color,
  val ink: Color,
)

private val QUICK_SLIDE_PALETTES =
  listOf(
    QuickSlidePalette(ModernCardTealSurface, ModernCardTealBorder, ModernCardTealInk),
    QuickSlidePalette(ModernCardChampagneSurface, ModernCardChampagneBorder, ModernCardChampagneInk),
    QuickSlidePalette(ModernCardSkySurface, ModernCardSkyBorder, ModernCardSkyInk),
    QuickSlidePalette(ModernCardLavenderSurface, ModernCardLavenderBorder, ModernCardLavenderInk),
  )

@Composable
fun FavoriteSurahsAndDuasBar(
  favoriteSurahs: List<SurahInfo>,
  playback: PlaybackUiState,
  onPlaySurah: (SurahInfo) -> Unit,
  onPlayDua: (QuranDuaItem) -> Unit,
  onOpenPickFavoriteSurahs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isFavoriteSurahPlaying =
    playback.isVisible &&
      !playback.isStopped &&
      playback.isPlaying &&
      favoriteSurahs.any { it.number == playback.surah?.number }

  Surface(
    color = IvoryCardSurface,
    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    border = BorderStroke(1.25.dp, LightGoldenBorder),
    shadowElevation = 6.dp,
    modifier = modifier.fillMaxWidth().testTag("favorite_surahs_and_duas_bar"),
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.verticalGradient(
              listOf(
                WarmParchmentBg.copy(alpha = 0.72f),
                IvoryCardSurface,
              )
            )
          )
          .padding(top = 6.dp, bottom = 6.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      // Section 1: Favorite Surahs Quick-Play Slide Strip
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier.size(20.dp)
                .clip(CircleShape)
                .background(SoftGoldContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Favorite,
              contentDescription = null,
              tint = DeepForestEmerald,
              modifier = Modifier.size(12.dp),
            )
          }
          Text(
            text = "پسنديده سورتون",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = DeepSepiaInk,
          )
          if (isFavoriteSurahPlaying) {
            Surface(
              color = DeepForestEmerald,
              shape = RoundedCornerShape(999.dp),
            ) {
              Text(
                text = "هلي رهي آهي",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = HeroLightBadgeText,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
              )
            }
          }
        }

        Surface(
          onClick = onOpenPickFavoriteSurahs,
          shape = RoundedCornerShape(999.dp),
          color = SoftGoldButtonBg,
          border = BorderStroke(1.dp, LightGoldenBorder),
          modifier =
            Modifier.defaultMinSize(minHeight = 32.dp)
              .testTag("edit_favorite_surahs_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "پسنديده سورتون چونڊيو",
              tint = OnGoldContainer,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "چونڊيو +",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = OnGoldContainer,
            )
          }
        }
      }

      LazyRow(
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().testTag("favorite_surahs_quick_play_row"),
      ) {
        itemsIndexed(favoriteSurahs, key = { _, surah -> surah.number }) { index, surah ->
          val palette = QUICK_SLIDE_PALETTES[index % QUICK_SLIDE_PALETTES.size]
          val isCurrentSurah =
            playback.isVisible &&
              !playback.isStopped &&
              playback.surah?.number == surah.number
          val isPlayingThis = isCurrentSurah && playback.isPlaying

          Card(
            onClick = { onPlaySurah(surah) },
            shape = RoundedCornerShape(14.dp),
            border =
              BorderStroke(
                width = if (isCurrentSurah) 1.75.dp else 1.dp,
                color = if (isCurrentSurah) LightGoldenBorder else palette.border,
              ),
            elevation =
              CardDefaults.cardElevation(defaultElevation = if (isCurrentSurah) 4.dp else 1.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = if (isCurrentSurah) DeepForestEmerald else palette.surface,
              ),
            modifier =
              Modifier.width(148.dp)
                .height(58.dp)
                .testTag("favorite_quick_surah_card_${surah.number}"),
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .then(
                    if (isCurrentSurah) {
                      Modifier.background(
                        Brush.horizontalGradient(
                          listOf(DeepForestEmerald, ModernEmeraldGradientEnd)
                        )
                      )
                    } else {
                      Modifier
                    }
                  )
                  .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "سورة ${surah.number} • ${surah.ayahCount} آيتون",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCurrentSurah) HeroLightBadgeText else MutedUmberInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(4.dp))
                  Box(
                    modifier =
                      Modifier.size(22.dp)
                        .clip(CircleShape)
                        .background(
                          if (isCurrentSurah) LightGoldenBorder else palette.ink.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                      contentDescription = if (isPlayingThis) "روڪيو" else "هلايو",
                      tint = if (isCurrentSurah) DeepForestEmerald else palette.ink,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }

                Text(
                  text = surah.nameArabic,
                  fontFamily = AmiriFontFamily,
                  fontSize = 15.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isCurrentSurah) Color.White else palette.ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        item(key = "add_more_favorite_surah_card") {
          Card(
            onClick = onOpenPickFavoriteSurahs,
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = SoftGoldButtonBg),
            border = BorderStroke(1.dp, LightGoldenBorder),
            modifier =
              Modifier.width(86.dp)
                .height(58.dp)
                .testTag("favorite_surahs_add_more_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxSize().padding(6.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "وڌيڪ سورتون چونڊيو",
                tint = OnGoldContainer,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "وڌيڪ +",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = OnGoldContainer,
                maxLines = 1,
              )
            }
          }
        }
      }

      HorizontalDivider(
        color = ParchmentBorder.copy(alpha = 0.65f),
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 12.dp),
      )

      // Section 2: Holy Quran Duas Quick-Play Slide Strip
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier =
              Modifier.size(20.dp)
                .clip(CircleShape)
                .background(SoftGoldContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = OnGoldContainer,
              modifier = Modifier.size(12.dp),
            )
          }
          Text(
            text = "قرآن پاڪ جون دعائون",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = DeepSepiaInk,
          )
        }

        Surface(
          color = SoftGoldContainer.copy(alpha = 0.72f),
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(
            text = "ٽڪ ڪري ٻڌو",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = OnGoldContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
      }

      LazyRow(
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().testTag("quran_duas_quick_slide_row"),
      ) {
        itemsIndexed(QuranDuaCatalog.allDuas, key = { _, dua -> dua.id }) { index, dua ->
          val palette = QUICK_SLIDE_PALETTES[(index + 1) % QUICK_SLIDE_PALETTES.size]
          val isCurrentDua =
            playback.isVisible &&
              !playback.isStopped &&
              playback.surah?.number == dua.surahNumber &&
              playback.currentAyahNumber == dua.ayahNumber
          val isPlayingDua = isCurrentDua && playback.isPlaying

          Card(
            onClick = { onPlayDua(dua) },
            shape = RoundedCornerShape(15.dp),
            border =
              BorderStroke(
                width = if (isCurrentDua) 1.75.dp else 1.dp,
                color = if (isCurrentDua) LightGoldenBorder else palette.border,
              ),
            elevation =
              CardDefaults.cardElevation(defaultElevation = if (isCurrentDua) 4.dp else 1.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = if (isCurrentDua) DeepForestEmerald else palette.surface,
              ),
            modifier =
              Modifier.width(214.dp)
                .height(64.dp)
                .testTag("quran_dua_card_${dua.id}"),
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .then(
                    if (isCurrentDua) {
                      Modifier.background(
                        Brush.horizontalGradient(
                          listOf(DeepForestEmerald, ModernEmeraldGradientEnd)
                        )
                      )
                    } else {
                      Modifier
                    }
                  )
                  .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
              Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${dua.titleSindhi} • ${dua.surahNumber}:${dua.ayahNumber}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentDua) HeroLightBadgeText else palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(4.dp))
                  Box(
                    modifier =
                      Modifier.size(22.dp)
                        .clip(CircleShape)
                        .background(
                          if (isCurrentDua) LightGoldenBorder else palette.ink.copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = if (isPlayingDua) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                      contentDescription = if (isPlayingDua) "دعا روڪيو" else "دعا هلايو",
                      tint = if (isCurrentDua) DeepForestEmerald else palette.ink,
                      modifier = Modifier.size(14.dp),
                    )
                  }
                }

                Text(
                  text = dua.arabicText,
                  fontFamily = AmiriFontFamily,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isCurrentDua) Color.White else DeepSepiaInk,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickFavoriteSurahsSheet(
  favoriteSurahs: List<SurahInfo>,
  onToggleFavoriteSurah: (SurahInfo) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }
  val favoriteNumbers = remember(favoriteSurahs) { favoriteSurahs.map { it.number }.toSet() }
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
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
            text = "منتخب ٿيل (${favoriteNumbers.size}) • هوم اسڪرين تي تڪڙي هلائڻ لاءِ",
            fontSize = 12.sp,
            color = MutedUmberInk,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = "بند ڪريو")
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("سورة جو نالو يا نمبر لکو...") },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier.fillMaxWidth()
            .testTag("pick_favorite_surahs_search_input"),
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(340.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(filteredSurahs, key = { it.number }) { surah ->
          val isSelected = surah.number in favoriteNumbers
          Card(
            onClick = { onToggleFavoriteSurah(surah) },
            shape = RoundedCornerShape(14.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = if (isSelected) ModernCardTealSurface else WarmParchmentBg,
              ),
            border =
              BorderStroke(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) DeepForestEmerald else ParchmentBorder,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .testTag("pick_favorite_surah_row_${surah.number}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
              ) {
                Surface(
                  color = if (isSelected) DeepForestEmerald else SoftGoldContainer,
                  shape = CircleShape,
                  modifier = Modifier.size(34.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(
                      text = surah.number.toString(),
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Bold,
                      color = if (isSelected) Color.White else OnGoldContainer,
                    )
                  }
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
                    text = "${surah.englishName} • ${surah.ayahCount} آيتون • ${surah.revelationPlaceSindhi}",
                    fontSize = 11.5.sp,
                    color = MutedUmberInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }

              Icon(
                imageVector =
                  if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.FavoriteBorder,
                contentDescription = if (isSelected) "منتخب ٿيل" else "شامل ڪريو",
                tint = if (isSelected) DeepForestEmerald else MutedUmberInk,
                modifier = Modifier.size(24.dp),
              )
            }
          }
        }
      }

      Button(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = DeepForestEmerald),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
      ) {
        Text("مڪمل", fontWeight = FontWeight.Bold)
      }
    }
  }
}
