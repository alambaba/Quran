package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val WarmParchmentColorScheme =
  lightColorScheme(
    primary = DeepForestEmerald,
    onPrimary = Color.White,
    primaryContainer = SoftEmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = AntiqueGold,
    onSecondary = Color.White,
    secondaryContainer = SoftGoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = AntiqueGold,
    onTertiary = Color.White,
    background = WarmParchmentBg,
    onBackground = DeepSepiaInk,
    surface = IvoryCardSurface,
    onSurface = DeepSepiaInk,
    surfaceVariant = WarmSandContainer,
    onSurfaceVariant = MutedUmberInk,
    surfaceContainerLowest = IvoryCardSurface,
    surfaceContainerLow = WarmParchmentBg,
    surfaceContainer = WarmSandContainer,
    surfaceContainerHigh = WarmSandHigh,
    outline = ParchmentBorder,
    outlineVariant = ParchmentBorder,
    error = CrimsonTerracotta,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonTerracotta,
  )

private val MushafShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun QuranTilawatTheme(
  forceRtl: Boolean = true,
  content: @Composable () -> Unit,
) {
  val layoutDirection = if (forceRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    MaterialTheme(
      colorScheme = WarmParchmentColorScheme,
      typography = Typography,
      shapes = MushafShapes,
      content = content,
    )
  }
}

@Composable
fun GoldenAppFrame(
  content: @Composable () -> Unit,
) {
  val frameShape = RoundedCornerShape(20.dp)
  val innerShape = RoundedCornerShape(18.dp)
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(LightGoldenPaddingBg)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(6.dp)
        .clip(frameShape)
        .border(BorderStroke(2.dp, LightGoldenBorder), frameShape)
        .padding(3.dp)
        .clip(innerShape)
        .border(BorderStroke(0.75.dp, LightGoldenBorder.copy(alpha = 0.65f)), innerShape)
        .background(MaterialTheme.colorScheme.background),
  ) {
    content()
  }
}
