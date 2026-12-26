package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.TranslationLanguage
import com.example.ui.theme.LightGoldenBorder
import com.example.ui.theme.SoftGoldButtonBg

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
  selectedLanguage: TranslationLanguage = TranslationLanguage.ENGLISH,
  modifier: Modifier = Modifier,
) {
  val optionsLabel = when (selectedLanguage) {
    TranslationLanguage.ENGLISH -> "Options"
    TranslationLanguage.URDU -> "آپشنز"
    else -> "آپشن"
  }
  val prevLabel = when (selectedLanguage) {
    TranslationLanguage.ENGLISH -> "Prev"
    TranslationLanguage.URDU -> "پیچھے"
    else -> "پوئتي"
  }
  val playLabel = if (isPlaying) {
    when (selectedLanguage) {
      TranslationLanguage.ENGLISH -> "Pause"
      TranslationLanguage.URDU -> "روکیں"
      else -> "روڪيو"
    }
  } else {
    when (selectedLanguage) {
      TranslationLanguage.ENGLISH -> "Play"
      TranslationLanguage.URDU -> "پلے"
      else -> "پلي"
    }
  }
  val stopLabel = when (selectedLanguage) {
    TranslationLanguage.ENGLISH -> "Stop"
    TranslationLanguage.URDU -> "اسٹاپ"
    else -> "اسٽاپ"
  }
  val nextLabel = when (selectedLanguage) {
    TranslationLanguage.ENGLISH -> "Next"
    TranslationLanguage.URDU -> "آگے"
    else -> "اڳتي"
  }
  val fullLabel = if (isFullScreenActive) {
    when (selectedLanguage) {
      TranslationLanguage.ENGLISH -> "Exit"
      TranslationLanguage.URDU -> "عام"
      else -> "نارمل"
    }
  } else {
    when (selectedLanguage) {
      TranslationLanguage.ENGLISH -> "Full"
      TranslationLanguage.URDU -> "فل"
      else -> "فل"
    }
  }

  // Unified single color scheme for all bottom buttons
  val unifiedContainerColor = SoftGoldButtonBg
  val unifiedContentColor = Color(0xFF0F5B4A)
  val unifiedBorderColor = LightGoldenBorder.copy(alpha = 0.85f)

  Surface(
    color = Color(0xFFFBF6EA),
    border = BorderStroke(1.dp, LightGoldenBorder.copy(alpha = 0.75f)),
    shadowElevation = 4.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FooterIconButton(
          icon = Icons.Rounded.RecordVoiceOver,
          contentDescription = optionsLabel,
          containerColor = unifiedContainerColor,
          contentColor = unifiedContentColor,
          borderColor = unifiedBorderColor,
          testTag = "footer_options_button",
          iconSize = 20.dp,
          modifier = Modifier.weight(1f),
          onClick = onOpenElevenLabsMore ?: onOpenOptions,
        )
        FooterIconButton(
          icon = Icons.Rounded.FastRewind,
          contentDescription = prevLabel,
          containerColor = unifiedContainerColor,
          contentColor = unifiedContentColor,
          borderColor = unifiedBorderColor,
          testTag = "footer_reverse_button",
          iconSize = 20.dp,
          modifier = Modifier.weight(1f),
          onClick = onReverse,
        )
        FooterIconButton(
          icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = playLabel,
          containerColor = unifiedContainerColor,
          contentColor = unifiedContentColor,
          borderColor = unifiedBorderColor,
          testTag = "footer_play_button",
          iconSize = 34.dp,
          modifier = Modifier.weight(1.6f).height(68.dp),
          onClick = onPlayPause,
        )
        FooterIconButton(
          icon = Icons.Rounded.Stop,
          contentDescription = stopLabel,
          containerColor = unifiedContainerColor,
          contentColor = unifiedContentColor,
          borderColor = unifiedBorderColor,
          testTag = "footer_stop_button",
          iconSize = 20.dp,
          modifier = Modifier.weight(1f),
          onClick = onStop,
        )
        FooterIconButton(
          icon = Icons.Rounded.FastForward,
          contentDescription = nextLabel,
          containerColor = unifiedContainerColor,
          contentColor = unifiedContentColor,
          borderColor = unifiedBorderColor,
          testTag = "footer_forward_button",
          iconSize = 20.dp,
          modifier = Modifier.weight(1f),
          onClick = onForward,
        )
        FooterIconButton(
          icon = if (isFullScreenActive) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
          contentDescription = fullLabel,
          containerColor = unifiedContainerColor,
          contentColor = unifiedContentColor,
          borderColor = unifiedBorderColor,
          testTag = "footer_screen_size_button",
          iconSize = 20.dp,
          modifier = Modifier.weight(1f),
          onClick = onToggleScreenSize,
        )
      }
    }
  }
}

@Composable
private fun FooterIconButton(
  icon: ImageVector,
  contentDescription: String,
  containerColor: Color,
  contentColor: Color,
  borderColor: Color,
  testTag: String,
  modifier: Modifier = Modifier,
  iconSize: Dp = 20.dp,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = containerColor,
    contentColor = contentColor,
    border = BorderStroke(1.2.dp, borderColor),
    shadowElevation = 1.dp,
    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag(testTag),
  ) {
    Box(
      modifier = Modifier.padding(vertical = 10.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        modifier = Modifier.size(iconSize),
      )
    }
  }
}
