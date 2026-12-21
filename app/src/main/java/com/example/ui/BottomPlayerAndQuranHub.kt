package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.theme.DeepSepiaInk
import com.example.ui.theme.LightGoldenBorder
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.SilverBorder
import com.example.ui.theme.SoftGoldButtonBg
import com.example.ui.theme.SoftMintButtonBg
import com.example.ui.theme.SoftMintButtonInk
import com.example.ui.theme.SoftRoseButtonBg
import com.example.ui.theme.SoftRoseButtonInk
import com.example.ui.theme.SoftSilverButtonBg

import com.example.model.TranslationLanguage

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

  Surface(
    color = Color(0xFFFBF6EA),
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
          label = optionsLabel,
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
          label = prevLabel,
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
          label = playLabel,
          containerColor = Color(0xFF0F5B4A),
          contentColor = Color(0xFFFBF6EA),
          borderColor = Color(0xFF0F5B4A),
          testTag = "footer_play_button",
          iconSize = 20.dp,
          modifier = Modifier.weight(1.1f),
          onClick = onPlayPause,
        )
        FooterBigButton(
          icon = Icons.Rounded.Stop,
          label = stopLabel,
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
          label = nextLabel,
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
          label = fullLabel,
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
    shape = RoundedCornerShape(16.dp),
    color = containerColor,
    contentColor = contentColor,
    border = BorderStroke(1.5.dp, borderColor),
    shadowElevation = 1.dp,
    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 62.dp).testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 2.dp, vertical = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        modifier = Modifier.size(iconSize),
      )
      Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
