package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AyahItem
import com.example.model.PlaybackUiState
import com.example.model.SurahInfo
import com.example.model.TranslationLanguage
import com.example.model.UiState
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.NotoSindhiFontFamily
import com.example.ui.theme.NotoUrduFontFamily
import java.util.Locale

@Composable
fun FullScreenSurahReaderScreen(
  surah: SurahInfo,
  ayahsState: UiState<List<AyahItem>>,
  selectedLanguage: TranslationLanguage,
  fontSizeSp: Int,
  playback: PlaybackUiState,
  onBack: () -> Unit,
  onSelectLanguage: (TranslationLanguage) -> Unit,
  onIncreaseFont: () -> Unit,
  onDecreaseFont: () -> Unit,
  onSetFontSize: (Int) -> Unit,
  onPlayCurrent: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onStopPlayback: () -> Unit,
  onSpeedSlow: () -> Unit,
  onSpeedFast: () -> Unit,
  onRetryLoad: () -> Unit,
) {
  BackHandler(onBack = onBack)

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .testTag("fullscreen_reader_screen"),
  ) {
    // Top Full-Screen Reader Controls: Back + Surah Title + Font Size Stepper (A- / A+) + Slider
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shadowElevation = 4.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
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
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          // Font Size Controls: A- [size] A+
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilledTonalIconButton(
              onClick = onDecreaseFont,
              enabled = fontSizeSp > 20,
              modifier = Modifier.size(48.dp).testTag("font_decrease_button"),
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
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
              )
            }
            FilledTonalIconButton(
              onClick = onIncreaseFont,
              enabled = fontSizeSp < 48,
              modifier = Modifier.size(48.dp).testTag("font_increase_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "فونٽ وڏو ڪريو",
              )
            }
          }
        }

        // Smooth Font Size Slider + Language Selector Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "فونٽ",
            style = MaterialTheme.typography.labelMedium,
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
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TranslationLanguage.entries.forEach { lang ->
            val selected = lang == selectedLanguage
            FilterChip(
              selected = selected,
              onClick = { onSelectLanguage(lang) },
              label = {
                Text(
                  text =
                    when (lang) {
                      TranslationLanguage.NONE -> "صرف عربي"
                      TranslationLanguage.SINDHI -> "سنڌي ترجمو"
                      TranslationLanguage.URDU -> "اردو ترجمو"
                    },
                  style = MaterialTheme.typography.labelMedium,
                )
              },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primary,
                  selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
          }
        }
      }
    }

    // Large Readable Mushaf Content Area
    Box(
      modifier = Modifier.weight(1f).fillMaxWidth(),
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
          LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            if (surah.number != 9) {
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
              Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = "${ayah.arabicText}  ﴿${ayah.numberInSurah}﴾",
                    fontFamily = AmiriFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.65f).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth(),
                  )

                  if (selectedLanguage == TranslationLanguage.SINDHI) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text(
                      text = ayah.sindhiText?.takeIf { it.isNotBlank() }
                        ?: "سنڌي ترجمو دستياب نه ٿي سگهيو",
                      fontFamily = NotoSindhiFontFamily,
                      fontSize = (fontSizeSp * 0.60f).coerceIn(15f, 28f).sp,
                      lineHeight = ((fontSizeSp * 0.60f).coerceIn(15f, 28f) * 1.55f).sp,
                      color = MaterialTheme.colorScheme.primary,
                      textAlign = TextAlign.Start,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  } else if (selectedLanguage == TranslationLanguage.URDU) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Text(
                      text = ayah.urduText?.takeIf { it.isNotBlank() }
                        ?: "اردو ترجمہ دستیاب نہیں",
                      fontFamily = NotoUrduFontFamily,
                      fontSize = (fontSizeSp * 0.58f).coerceIn(15f, 26f).sp,
                      lineHeight = ((fontSizeSp * 0.58f).coerceIn(15f, 26f) * 1.85f).sp,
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

    // Bottom Audio Control Strip inside Full-Screen Reader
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
            if (playback.isVisible && playback.surah?.number == surah.number) {
              onTogglePlayPause()
            } else {
              onPlayCurrent()
            }
          },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier = Modifier.testTag("reader_play_button"),
        ) {
          Icon(
            imageVector =
              if (playback.isPlaying && playback.surah?.number == surah.number) Icons.Rounded.Pause
              else Icons.Rounded.PlayArrow,
            contentDescription = "تلاوت هلايو",
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text =
              if (playback.isPlaying && playback.surah?.number == surah.number) "روڪيو"
              else "پلي",
            style = MaterialTheme.typography.labelLarge,
          )
        }

        FilledTonalButton(
          onClick = onStopPlayback,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.testTag("reader_stop_button"),
        ) {
          Icon(imageVector = Icons.Rounded.Stop, contentDescription = "اسٽاپ", modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("اسٽاپ", style = MaterialTheme.typography.labelLarge)
        }

        FilledTonalIconButton(
          onClick = onSpeedSlow,
          modifier = Modifier.size(44.dp).testTag("reader_speed_slow_button"),
        ) {
          Icon(imageVector = Icons.Rounded.FastRewind, contentDescription = "سست")
        }

        Text(
          text = String.format(Locale.US, "%.2gx", playback.playbackSpeed),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )

        FilledTonalIconButton(
          onClick = onSpeedFast,
          modifier = Modifier.size(44.dp).testTag("reader_speed_fast_button"),
        ) {
          Icon(imageVector = Icons.Rounded.FastForward, contentDescription = "تيز")
        }
      }
    }
  }
}
