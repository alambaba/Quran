package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PlaybackUiState
import com.example.ui.theme.DeepSepiaInk
import com.example.ui.theme.LightGoldenBorder
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.PlayButtonGreen
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.SoftGoldButtonBg
import com.example.ui.theme.SoftMintButtonBg
import com.example.ui.theme.SoftMintButtonInk
import com.example.ui.theme.SoftRoseButtonBg
import com.example.ui.theme.SoftRoseButtonInk
import com.example.ui.theme.SoftSilverButtonBg
import com.example.ui.theme.StopButtonRed
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BottomAudioPlayerBar(
  playback: PlaybackUiState,
  onTogglePlayPause: () -> Unit,
  onStop: () -> Unit,
  onSpeedSlow: () -> Unit,
  onSpeedFast: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleExpand: () -> Unit,
  onClose: () -> Unit,
  onOpenFullScreenReader: () -> Unit,
) {
  AnimatedVisibility(
    visible = playback.isVisible,
    enter =
      expandVertically(
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
      ) + fadeIn(),
    exit = shrinkVertically() + fadeOut(),
  ) {
    Card(
      shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        // Header row: Surah + Qari + Expand/Collapse + Close
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = playback.surah?.nameArabic ?: "تلاوت",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Surface(
                color =
                  if (playback.isOfflineSource) {
                    MaterialTheme.colorScheme.primaryContainer
                  } else {
                    MaterialTheme.colorScheme.secondaryContainer
                  },
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text =
                    buildString {
                      if (playback.currentAyahNumber != null) {
                        append("آيت ${playback.currentAyahNumber} • ")
                      }
                      append(
                        when {
                          playback.isOfflineSource -> "آف لائن"
                          else -> playback.currentPhase.sindhiLabel
                        }
                      )
                    },
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            val elevenLabsSuffix =
              if (playback.useElevenLabsForSindhi && !playback.activeVoiceName.isNullOrBlank()) {
                " • ElevenLabs: ${playback.activeVoiceName}"
              } else {
                ""
              }
            Text(
              text =
                if (playback.audioMode.code != "ARABIC_ONLY") {
                  "${playback.reciter?.name ?: ""} • ${playback.audioMode.shortLabel}$elevenLabsSuffix"
                } else {
                  playback.reciter?.name ?: ""
                },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = onOpenFullScreenReader,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("player_fullscreen_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Fullscreen,
                contentDescription = "پوري اسڪرين تي پڙهو",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = onToggleExpand,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("player_expand_button"),
            ) {
              Icon(
                imageVector =
                  if (playback.isExpanded) Icons.Rounded.KeyboardArrowDown
                  else Icons.Rounded.KeyboardArrowUp,
                contentDescription = "پليئر وڌايو يا گهٽايو",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(
              onClick = onClose,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("player_close_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "بند ڪريو",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }

        if (playback.isBuffering) {
          LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.secondary,
          )
        }

        if (playback.errorMessage != null) {
          Text(
            text = playback.errorMessage,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error,
          )
        }

        // Seek bar when expanded and duration known
        if (playback.isExpanded && playback.durationMs > 0L) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Slider(
              value = playback.positionMs.toFloat().coerceIn(0f, playback.durationMs.toFloat()),
              onValueChange = { onSeekTo(it.toLong()) },
              valueRange = 0f..playback.durationMs.toFloat(),
              colors =
                SliderDefaults.colors(
                  thumbColor = MaterialTheme.colorScheme.primary,
                  activeTrackColor = MaterialTheme.colorScheme.primary,
                  inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = formatTime(playback.positionMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = formatTime(playback.durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Required player controls: Play/Pause, Stop, Speed Slow, Speed Badge, Speed Fast, Close
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onTogglePlayPause,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = PlayButtonGreen,
                contentColor = Color.White,
              ),
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("player_play_pause_button"),
          ) {
            Icon(
              imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = if (playback.isPlaying) "روڪيو" else "پلي",
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (playback.isPlaying) "روڪيو" else "پلي",
              style = MaterialTheme.typography.labelLarge,
            )
          }

          Button(
            onClick = onStop,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = StopButtonRed,
                contentColor = Color.White,
              ),
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("player_stop_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Stop,
              contentDescription = "اسٽاپ",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "اسٽاپ", style = MaterialTheme.typography.labelLarge)
          }

          FilledTonalButton(
            onClick = onSpeedSlow,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("player_speed_slow_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.FastRewind,
              contentDescription = "اسپيڊ سلو",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "سست", style = MaterialTheme.typography.labelLarge)
          }

          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.align(Alignment.CenterVertically),
          ) {
            Text(
              text = String.format(Locale.US, "%.2gx", playback.playbackSpeed),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            )
          }

          FilledTonalButton(
            onClick = onSpeedFast,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("player_speed_fast_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.FastForward,
              contentDescription = "اسپيڊ تيز",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "تيز", style = MaterialTheme.typography.labelLarge)
          }

          FilledTonalButton(
            onClick = onClose,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            colors =
              ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
              ),
            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("player_close_text_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "بند ڪريو",
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "بند", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

@Composable
fun SimpleMainFooterBar(
  isPlaying: Boolean,
  isFullScreenActive: Boolean,
  onPlayPause: () -> Unit,
  onStop: () -> Unit,
  onReverse: () -> Unit,
  onForward: () -> Unit,
  onToggleScreenSize: () -> Unit,
  onOpenOptions: () -> Unit,
  onOpenElevenLabsMore: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, LightGoldenBorder.copy(alpha = 0.75f)),
    shadowElevation = 6.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FooterBigButton(
          icon = Icons.Rounded.RecordVoiceOver,
          label = "11L•آپشن",
          containerColor = SoftGoldButtonBg,
          contentColor = OnGoldContainer,
          borderColor = LightGoldenBorder,
          testTag = "footer_options_button",
          iconSize = 17.dp,
          modifier = Modifier.weight(0.95f),
          onClick = onOpenElevenLabsMore ?: onOpenOptions,
        )
        FooterBigButton(
          icon = Icons.Rounded.FastRewind,
          label = "پوئتي",
          containerColor = SoftSilverButtonBg,
          contentColor = DeepSepiaInk,
          borderColor = SilverBorder,
          testTag = "footer_reverse_button",
          iconSize = 18.dp,
          modifier = Modifier.weight(0.92f),
          onClick = onReverse,
        )
        FooterBigButton(
          icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          label = if (isPlaying) "روڪيو" else "پلي",
          containerColor = SoftMintButtonBg,
          contentColor = SoftMintButtonInk,
          borderColor = LightGoldenBorder,
          testTag = "footer_play_button",
          iconSize = 20.dp,
          modifier = Modifier.weight(1.1f),
          onClick = onPlayPause,
        )
        FooterBigButton(
          icon = Icons.Rounded.Stop,
          label = "اسٽاپ",
          containerColor = SoftRoseButtonBg,
          contentColor = SoftRoseButtonInk,
          borderColor = SilverBorder,
          testTag = "footer_stop_button",
          iconSize = 18.dp,
          modifier = Modifier.weight(0.95f),
          onClick = onStop,
        )
        FooterBigButton(
          icon = Icons.Rounded.FastForward,
          label = "اڳتي",
          containerColor = SoftSilverButtonBg,
          contentColor = DeepSepiaInk,
          borderColor = SilverBorder,
          testTag = "footer_forward_button",
          iconSize = 18.dp,
          modifier = Modifier.weight(0.92f),
          onClick = onForward,
        )
        FooterBigButton(
          icon = if (isFullScreenActive) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
          label = if (isFullScreenActive) "نارمل" else "فل",
          containerColor = SoftGoldButtonBg,
          contentColor = OnGoldContainer,
          borderColor = LightGoldenBorder,
          testTag = "footer_screen_size_button",
          iconSize = 18.dp,
          modifier = Modifier.weight(0.9f),
          onClick = onToggleScreenSize,
        )
      }
    }
  }
}

@Composable
private fun FooterBigButton(
  icon: ImageVector,
  label: String,
  containerColor: Color,
  contentColor: Color,
  borderColor: Color,
  testTag: String,
  modifier: Modifier = Modifier,
  iconSize: Dp = 18.dp,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    contentColor = contentColor,
    border = BorderStroke(1.25.dp, borderColor),
    shadowElevation = 1.dp,
    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        modifier = Modifier.size(iconSize),
      )
      Text(
        text = label,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private fun formatTime(ms: Long): String {
  val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.US, "%02d:%02d", minutes, seconds)
  }
}
