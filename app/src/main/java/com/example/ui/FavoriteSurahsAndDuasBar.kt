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
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SurahCatalog
import com.example.model.FavoriteAyahQuickItem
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

private data class CombinedDuaOrAyahCard(
  val key: String,
  val titleSindhi: String,
  val arabicText: String,
  val surahNumber: Int,
  val ayahNumber: Int,
  val duaItem: QuranDuaItem? = null,
  val ayahItem: FavoriteAyahQuickItem? = null,
)

private data class ExtraSpecialAyahPreset(
  val surahNumber: Int,
  val ayahNumber: Int,
  val titleSindhi: String,
  val arabicSnippet: String,
)

private val EXTRA_DUAS_AND_SPECIAL_AYAH_PRESETS =
  listOf(
    ExtraSpecialAyahPreset(2, 255, "آية الكرسي (حفاظت)", "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ"),
    ExtraSpecialAyahPreset(2, 285, "سورة البقرة آخري آيتون", "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ"),
    ExtraSpecialAyahPreset(3, 173, "توڪل ۽ مدد جي دعا", "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ"),
    ExtraSpecialAyahPreset(17, 24, "والدين لاءِ رحم جي دعا", "رَّبِّ ارْحَمْهُمَا كَمَا رَبَّيَانِي صَغِيرًا"),
    ExtraSpecialAyahPreset(17, 82, "قرآن شفا ۽ رحمت", "وَنُنَزِّلُ مِنَ الْقُرْآنِ مَا هُوَ شِفَاءٌ وَرَحْمَةٌ"),
    ExtraSpecialAyahPreset(20, 25, "سينو کلڻ ۽ آسانيءَ جي دعا", "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي"),
    ExtraSpecialAyahPreset(21, 83, "صحت ۽ شفا جي دعا (ايوب عه)", "أَنِّي مَسَّنِيَ الضُّرُّ وَأَنتَ أَرْحَمُ الرَّاحِمِينَ"),
    ExtraSpecialAyahPreset(27, 19, "شڪرگذاريءَ جي دعا", "رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ"),
    ExtraSpecialAyahPreset(59, 22, "اسماء الحسنىٰ (سورة الحشر)", "هُوَ اللَّهُ الَّذِي لَا إِلَٰهَ إِلَّا هُوَ"),
    ExtraSpecialAyahPreset(71, 28, "بخشش جي دعا (نوح عه)", "رَبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِمَن دَخَلَ بَيْتِيَ مُؤْمِنًا"),
    ExtraSpecialAyahPreset(94, 5, "ڏکيائيءَ کان پوءِ آساني", "فَإِنَّ مَعَ الْعُسْرِ يُسْرًا"),
    ExtraSpecialAyahPreset(112, 1, "توحيد ۽ اخلاص", "قُلْ هُوَ اللَّهُ أَحَدٌ"),
  )

@Composable
fun FavoriteSurahsAndDuasBar(
  favoriteAyahs: List<FavoriteAyahQuickItem>,
  playback: PlaybackUiState,
  onPlayDua: (QuranDuaItem) -> Unit,
  onPlayAyah: (FavoriteAyahQuickItem) -> Unit,
  onLoopDua: (QuranDuaItem) -> Unit = {},
  onLoopAyah: (FavoriteAyahQuickItem) -> Unit = {},
  onOpenPickDuasAndAyahs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val combinedDuasAndAyahs =
    remember(favoriteAyahs) {
      val seenKeys = mutableSetOf<Pair<Int, Int>>()
      val result = mutableListOf<CombinedDuaOrAyahCard>()
      favoriteAyahs.forEach { item ->
        val pair = item.surahNumber to item.ayahNumber
        if (seenKeys.add(pair)) {
          val presetTitle =
            EXTRA_DUAS_AND_SPECIAL_AYAH_PRESETS
              .firstOrNull { it.surahNumber == item.surahNumber && it.ayahNumber == item.ayahNumber }
              ?.titleSindhi
          val surahName = SurahCatalog.findSurah(item.surahNumber).nameArabic
          result.add(
            CombinedDuaOrAyahCard(
              key = "ayah_${item.surahNumber}_${item.ayahNumber}",
              titleSindhi = presetTitle ?: "$surahName • خاص آيت",
              arabicText = item.arabicSnippet,
              surahNumber = item.surahNumber,
              ayahNumber = item.ayahNumber,
              ayahItem = item,
            )
          )
        }
      }
      QuranDuaCatalog.rabbanaDuas.forEach { dua ->
        val pair = dua.surahNumber to dua.ayahNumber
        if (seenKeys.add(pair)) {
          result.add(
            CombinedDuaOrAyahCard(
              key = "dua_${dua.id}",
              titleSindhi = dua.titleSindhi,
              arabicText = dua.arabicText,
              surahNumber = dua.surahNumber,
              ayahNumber = dua.ayahNumber,
              duaItem = dua,
            )
          )
        }
      }
      result
    }

  val uniformCardWidth = 266.dp
  val uniformCardHeight = 90.dp
  val uniformCardShape = RoundedCornerShape(16.dp)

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
          .padding(top = 7.dp, bottom = 7.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      // Category 3 Header: Selected Ayahs & Rabbana Duas + Pick More Button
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
              Modifier.size(22.dp)
                .clip(CircleShape)
                .background(SoftGoldContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = OnGoldContainer,
              modifier = Modifier.size(13.dp),
            )
          }
          Text(
            text = "چونڊ آيتون ۽ رَبَّنَا دعائون",
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = DeepSepiaInk,
          )
        }

        Surface(
          onClick = onOpenPickDuasAndAyahs,
          shape = RoundedCornerShape(999.dp),
          color = SoftGoldButtonBg,
          border = BorderStroke(1.dp, LightGoldenBorder),
          modifier =
            Modifier.defaultMinSize(minHeight = 30.dp)
              .testTag("edit_duas_and_ayahs_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = "وڌيڪ دعائون يا خاص آيتون چونڊيو",
              tint = OnGoldContainer,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "چونڊيو +",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              color = OnGoldContainer,
            )
          }
        }
      }

      LazyRow(
        contentPadding = PaddingValues(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().testTag("quran_duas_quick_slide_row"),
      ) {
        itemsIndexed(combinedDuasAndAyahs, key = { _, card -> card.key }) { _, card ->
          val isCurrentCard =
            playback.isVisible &&
              !playback.isStopped &&
              playback.surah?.number == card.surahNumber &&
              playback.currentAyahNumber == card.ayahNumber
          val isPlayingCard = isCurrentCard && playback.isPlaying

          Card(
            onClick = {
              if (card.duaItem != null) {
                onPlayDua(card.duaItem)
              } else if (card.ayahItem != null) {
                onPlayAyah(card.ayahItem)
              }
            },
            shape = uniformCardShape,
            border =
              BorderStroke(
                width = if (isCurrentCard) 2.dp else 1.25.dp,
                color = LightGoldenBorder,
              ),
            elevation =
              CardDefaults.cardElevation(defaultElevation = if (isCurrentCard) 4.dp else 1.5.dp),
            colors =
              CardDefaults.cardColors(
                containerColor = if (isCurrentCard) DeepForestEmerald else IvoryCardSurface,
              ),
            modifier =
              Modifier.width(uniformCardWidth)
                .height(uniformCardHeight)
                .testTag("quran_dua_card_${card.key}"),
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .then(
                    if (isCurrentCard) {
                      Modifier.background(
                        Brush.horizontalGradient(
                          listOf(DeepForestEmerald, ModernEmeraldGradientEnd)
                        )
                      )
                    } else {
                      Modifier.background(
                        Brush.horizontalGradient(
                          listOf(WarmParchmentBg.copy(alpha = 0.55f), IvoryCardSurface)
                        )
                      )
                    }
                  )
                  .padding(horizontal = 12.dp, vertical = 8.dp),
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
                    text = "${card.titleSindhi} • ${card.surahNumber}:${card.ayahNumber}",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCurrentCard) HeroLightBadgeText else DeepForestEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  Spacer(Modifier.width(6.dp))
                  val isLoopingThisCard = isPlayingCard && playback.isLooping
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Surface(
                      onClick = {
                        if (card.duaItem != null) {
                          onLoopDua(card.duaItem)
                        } else if (card.ayahItem != null) {
                          onLoopAyah(card.ayahItem)
                        }
                      },
                      shape = CircleShape,
                      color =
                        when {
                          isLoopingThisCard -> LightGoldenBorder
                          isCurrentCard -> Color.White.copy(alpha = 0.20f)
                          else -> SoftGoldContainer
                        },
                      border =
                        if (isLoopingThisCard) BorderStroke(1.25.dp, Color.White)
                        else BorderStroke(0.75.dp, LightGoldenBorder),
                      modifier =
                        Modifier.size(30.dp)
                          .testTag("loop_dua_ayah_button_${card.key}"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Rounded.RepeatOne,
                          contentDescription =
                            if (isLoopingThisCard) "لوپ بند ڪريو" else "آيت بار بار لوپ ڪريو",
                          tint =
                            when {
                              isLoopingThisCard -> DeepForestEmerald
                              isCurrentCard -> Color.White
                              else -> DeepForestEmerald
                            },
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    }

                    Box(
                      modifier =
                        Modifier.size(30.dp)
                          .clip(CircleShape)
                          .background(
                            if (isCurrentCard) LightGoldenBorder else SoftGoldContainer
                          ),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = if (isPlayingCard) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlayingCard) "روڪيو" else "هلايو",
                        tint = DeepForestEmerald,
                        modifier = Modifier.size(17.dp),
                      )
                    }
                  }
                }

                Text(
                  text = card.arabicText,
                  fontFamily = AmiriFontFamily,
                  fontSize = 19.5.sp,
                  lineHeight = 25.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isCurrentCard) Color.White else DeepSepiaInk,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }

        // Uniform-size trailing '+' card matching the exact same dimensions & gold-ivory aesthetic
        item(key = "add_more_dua_ayah_card") {
          Card(
            onClick = onOpenPickDuasAndAyahs,
            shape = uniformCardShape,
            colors = CardDefaults.cardColors(containerColor = IvoryCardSurface),
            border = BorderStroke(1.25.dp, LightGoldenBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
            modifier =
              Modifier.width(uniformCardWidth)
                .height(uniformCardHeight)
                .testTag("duas_and_ayahs_add_more_card"),
          ) {
            Box(
              modifier =
                Modifier.fillMaxSize()
                  .background(
                    Brush.horizontalGradient(
                      listOf(SoftGoldButtonBg, IvoryCardSurface)
                    )
                  )
                  .padding(horizontal = 14.dp, vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  color = DeepForestEmerald,
                  shape = CircleShape,
                  modifier = Modifier.size(34.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Rounded.Add,
                      contentDescription = "وڌيڪ دعائون يا آيتون شامل ڪريو",
                      tint = Color.White,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Column {
                  Text(
                    text = "وڌيڪ آيتون ۽ دعائون +",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DeepForestEmerald,
                    maxLines = 1,
                  )
                  Text(
                    text = "ڪابه سورة يا آيت سلائيڊ ۾ شامل ڪريو",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnGoldContainer,
                    maxLines = 1,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickDuasAndSpecialAyahsSheet(
  favoriteAyahs: List<FavoriteAyahQuickItem>,
  initialSurah: SurahInfo,
  initialAyahNumber: Int,
  onToggleFavoriteAyah: (Int, Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val pinnedSet = remember(favoriteAyahs) { favoriteAyahs.map { it.surahNumber to it.ayahNumber }.toSet() }
  var pickedSurah by remember(initialSurah.number) { mutableStateOf(initialSurah) }
  var pickedAyah by remember(initialSurah.number, initialAyahNumber) {
    mutableIntStateOf(initialAyahNumber.coerceIn(1, initialSurah.ayahCount))
  }
  var showSurahDropdown by remember { mutableStateOf(false) }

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
            text = "وڌيڪ دعائون ۽ خاص آيتون چونڊيو",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = DeepForestEmerald,
          )
          Text(
            text = "مشهور خاص آيتون يا ڪابه سورة ۽ آيت شامل ڪريو",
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

      // Custom Any-Surah + Any-Ayah Quick Pin Box
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = WarmParchmentBg),
        border = BorderStroke(1.dp, LightGoldenBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "پنهنجي پسند جي خاص آيت شامل ڪريو",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = DeepForestEmerald,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(modifier = Modifier.weight(1f)) {
              OutlinedButton(
                onClick = { showSurahDropdown = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
              ) {
                Text(
                  text = "${pickedSurah.number}. ${pickedSurah.nameArabic}",
                  fontFamily = AmiriFontFamily,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              DropdownMenu(
                expanded = showSurahDropdown,
                onDismissRequest = { showSurahDropdown = false },
              ) {
                SurahCatalog.allSurahs.forEach { s ->
                  DropdownMenuItem(
                    text = {
                      Text(
                        text = "${s.number}. ${s.nameArabic} (${s.ayahCount} آيتون)",
                        fontFamily = AmiriFontFamily,
                      )
                    },
                    onClick = {
                      pickedSurah = s
                      pickedAyah = pickedAyah.coerceIn(1, s.ayahCount)
                      showSurahDropdown = false
                    },
                  )
                }
              }
            }

            FilledTonalIconButton(
              onClick = { if (pickedAyah > 1) pickedAyah-- },
              enabled = pickedAyah > 1,
              modifier = Modifier.size(44.dp),
            ) {
              Icon(Icons.Rounded.Remove, contentDescription = "آيت گهٽايو")
            }

            Surface(
              color = SoftGoldContainer,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, LightGoldenBorder),
            ) {
              Text(
                text = "آيت $pickedAyah",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = OnGoldContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
              )
            }

            FilledTonalIconButton(
              onClick = { if (pickedAyah < pickedSurah.ayahCount) pickedAyah++ },
              enabled = pickedAyah < pickedSurah.ayahCount,
              modifier = Modifier.size(44.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "آيت وڌايو")
            }
          }

          val isCustomPinned = (pickedSurah.number to pickedAyah) in pinnedSet
          Button(
            onClick = { onToggleFavoriteAyah(pickedSurah.number, pickedAyah) },
            shape = RoundedCornerShape(12.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = if (isCustomPinned) MutedUmberInk else DeepForestEmerald,
              ),
            modifier =
              Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = 46.dp)
                .testTag("pin_custom_special_ayah_button"),
          ) {
            Icon(
              imageVector = if (isCustomPinned) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text =
                if (isCustomPinned) "سلائيڊ مان هٽايو (${pickedSurah.number}:$pickedAyah)"
                else "سلائيڊ ۾ شامل ڪريو + (${pickedSurah.number}:$pickedAyah)",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Text(
        text = "وڌيڪ مشهور قرآني دعائون ۽ خاص آيتون",
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = DeepSepiaInk,
      )

      LazyColumn(
        modifier = Modifier.fillMaxWidth().height(250.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(
          EXTRA_DUAS_AND_SPECIAL_AYAH_PRESETS,
          key = { "${it.surahNumber}_${it.ayahNumber}" },
        ) { preset ->
          val isSelected = (preset.surahNumber to preset.ayahNumber) in pinnedSet
          Card(
            onClick = { onToggleFavoriteAyah(preset.surahNumber, preset.ayahNumber) },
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
                .testTag("pick_special_ayah_preset_${preset.surahNumber}_${preset.ayahNumber}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${preset.titleSindhi} • ${preset.surahNumber}:${preset.ayahNumber}",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = DeepForestEmerald,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = preset.arabicSnippet,
                  fontFamily = AmiriFontFamily,
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold,
                  color = DeepSepiaInk,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(Modifier.width(8.dp))
              Icon(
                imageVector =
                  if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                contentDescription = if (isSelected) "منتخب ٿيل" else "شامل ڪريو",
                tint = if (isSelected) DeepForestEmerald else OnGoldContainer,
                modifier = Modifier.size(22.dp),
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
