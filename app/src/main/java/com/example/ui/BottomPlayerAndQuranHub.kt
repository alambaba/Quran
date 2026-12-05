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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.PlaybackUiState
import com.example.model.TranslationLanguage
import com.example.viewmodel.HomeTab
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
            Text(
              text =
                if (playback.audioMode.code != "ARABIC_ONLY") {
                  "${playback.reciter?.name ?: ""} • ${playback.audioMode.shortLabel}"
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
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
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

          FilledTonalButton(
            onClick = onStop,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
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
fun QuranBottomHubBar(
  activeTab: HomeTab,
  isHubExpanded: Boolean,
  selectedLanguage: TranslationLanguage,
  onSelectTab: (HomeTab) -> Unit,
  onToggleHub: () -> Unit,
  onHubPlay: () -> Unit,
  onHubSearch: () -> Unit,
  onHubTranslation: () -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    // 3 Main Action Buttons revealed when Quran Hub icon is pressed
    AnimatedVisibility(
      visible = isHubExpanded,
      enter =
        expandVertically(
          animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        ) + fadeIn(),
      exit = shrinkVertically() + fadeOut(),
    ) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "قرآن پاڪ جا مکيه آپشن",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HubActionButton(
              icon = Icons.Rounded.PlayArrow,
              label = "پلي",
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              testTag = "hub_play_button",
              modifier = Modifier.weight(1f),
              onClick = onHubPlay,
            )
            HubActionButton(
              icon = Icons.Rounded.Search,
              label = "ڳولا",
              containerColor = MaterialTheme.colorScheme.primaryContainer,
              contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              testTag = "hub_search_button",
              modifier = Modifier.weight(1f),
              onClick = onHubSearch,
            )
            HubActionButton(
              icon = Icons.Rounded.Translate,
              label =
                when (selectedLanguage) {
                  TranslationLanguage.SINDHI -> "ترجمو: سنڌي"
                  TranslationLanguage.URDU -> "ترجمو: اردو"
                  TranslationLanguage.NONE -> "ترجمو: سنڌي/اردو"
                },
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
              testTag = "hub_translation_button",
              modifier = Modifier.weight(1.35f),
              onClick = onHubTranslation,
            )
          }
        }
      }
    }

    // Bottom Navigation Strip with Centered Quran Dashboard Icon
    Surface(
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shadowElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround,
      ) {
        BottomNavDestination(
          selected = activeTab == HomeTab.DISCOVER,
          selectedIcon = Icons.Rounded.Home,
          unselectedIcon = Icons.Outlined.Home,
          label = "تلاوت",
          testTag = "nav_discover",
          onClick = { onSelectTab(HomeTab.DISCOVER) },
        )
        BottomNavDestination(
          selected = activeTab == HomeTab.SEARCH,
          selectedIcon = Icons.Rounded.Search,
          unselectedIcon = Icons.Outlined.Search,
          label = "ڳولا",
          testTag = "nav_search",
          onClick = { onSelectTab(HomeTab.SEARCH) },
        )

        // Central Quran Dashboard Button
        Surface(
          onClick = onToggleHub,
          shape = RoundedCornerShape(20.dp),
          color =
            if (isHubExpanded) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.primary,
          contentColor = Color.White,
          shadowElevation = 4.dp,
          modifier =
            Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("quran_hub_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MenuBook,
              contentDescription = "قرآن مينيوز کوليو",
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "قرآن",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        BottomNavDestination(
          selected = activeTab == HomeTab.FAVORITES,
          selectedIcon = Icons.Rounded.Favorite,
          unselectedIcon = Icons.Outlined.FavoriteBorder,
          label = "پسنديده",
          testTag = "nav_favorites",
          onClick = { onSelectTab(HomeTab.FAVORITES) },
        )
        BottomNavDestination(
          selected = activeTab == HomeTab.DOWNLOADS,
          selectedIcon = Icons.Rounded.DownloadForOffline,
          unselectedIcon = Icons.Outlined.DownloadForOffline,
          label = "آف لائن",
          testTag = "nav_downloads",
          onClick = { onSelectTab(HomeTab.DOWNLOADS) },
        )
      }
    }
  }
}

@Composable
private fun HubActionButton(
  icon: ImageVector,
  label: String,
  containerColor: Color,
  contentColor: Color,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Button(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag(testTag),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(22.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun BottomNavDestination(
  selected: Boolean,
  selectedIcon: ImageVector,
  unselectedIcon: ImageVector,
  label: String,
  testTag: String,
  onClick: () -> Unit,
) {
  val contentColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
  Column(
    modifier =
      Modifier.clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .padding(horizontal = 8.dp, vertical = 4.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Box(
      modifier =
        Modifier.clip(CircleShape)
          .background(
            if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
          )
          .padding(horizontal = 10.dp, vertical = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (selected) selectedIcon else unselectedIcon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(20.dp),
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
      color = contentColor,
      maxLines = 1,
    )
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
