package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Warm Parchment Mushaf Light Palette
val WarmParchmentBg = Color(0xFFFAF5EB)
val IvoryCardSurface = Color(0xFFFFFDF8)
val WarmSandContainer = Color(0xFFF2E9D8)
val WarmSandHigh = Color(0xFFE9DEC9)

val DeepForestEmerald = Color(0xFF14452F)
val ModernEmeraldGradientEnd = Color(0xFF1E5F41)
val SoftEmeraldContainer = Color(0xFFDCEBE2)
val OnEmeraldContainer = Color(0xFF0A291B)

val AntiqueGold = Color(0xFFB8860B)
val SoftGoldContainer = Color(0xFFF6E9C9)
val LightGoldenBorder = Color(0xFFE2C275)
val LightGoldenPaddingBg = Color(0xFFFAF1DA)
val SilverBorder = Color(0xFFC5CBD4)
val SoftMintButtonBg = Color(0xFFE5F4EA)
val SoftMintButtonInk = Color(0xFF14532D)
val SoftRoseButtonBg = Color(0xFFFCE8E8)
val SoftRoseButtonInk = Color(0xFF991B1B)
val SoftSilverButtonBg = Color(0xFFF4F6F9)
val SoftGoldButtonBg = Color(0xFFFDF4DF)
val QariCardTint = Color(0xFFFBF5E7)
val QariSelectedCardTint = Color(0xFFEFE4C4)
val OnGoldContainer = Color(0xFF473200)

// Contemporary pastel card tokens for Favorite Surah Quick-Play strip
val ModernCardTealSurface = Color(0xFFE8F5EF)
val ModernCardTealBorder = Color(0xFF9ECBB4)
val ModernCardTealInk = Color(0xFF0F3F2B)
val ModernCardChampagneSurface = Color(0xFFFCF3DF)
val ModernCardChampagneBorder = Color(0xFFE5C478)
val ModernCardChampagneInk = Color(0xFF4D3400)
val ModernCardSkySurface = Color(0xFFEBF4FA)
val ModernCardSkyBorder = Color(0xFFA4C6DF)
val ModernCardSkyInk = Color(0xFF0F3D5E)
val ModernCardLavenderSurface = Color(0xFFF3EEFA)
val ModernCardLavenderBorder = Color(0xFFC7B2E6)
val ModernCardLavenderInk = Color(0xFF3D2266)

// Sliding Hero Card language scrims & translucent pill tokens
val HeroGlassPillBg = Color(0xCC0D2E1F)
val HeroLightBadgeText = Color(0xFFF8EBC9)
val HeroSindhiTopTint = Color(0x4DFFF7E0)
val HeroSindhiMidTint = Color(0xA60E3825)
val HeroSindhiBottomTint = Color(0xEB0A281A)
val HeroUrduTopTint = Color(0x4DE3F4EE)
val HeroUrduMidTint = Color(0xA80B3B3A)
val HeroUrduBottomTint = Color(0xEB072929)
val HeroEnglishTopTint = Color(0x4DE6F1FA)
val HeroEnglishMidTint = Color(0xAA103554)
val HeroEnglishBottomTint = Color(0xEB0A243B)
val HeroArabicTopTint = Color(0x4DF3ECFA)
val HeroArabicMidTint = Color(0xAA2E1B47)
val HeroArabicBottomTint = Color(0xEB1F1233)

val DeepSepiaInk = Color(0xFF231B12)
val MutedUmberInk = Color(0xFF6B5B4B)
val ParchmentBorder = Color(0xFFE2D5BE)

val CrimsonTerracotta = Color(0xFFB3261E)
val CrimsonContainer = Color(0xFFF9DEDC)
val PlayButtonGreen = Color(0xFF15803D)
val StopButtonRed = Color(0xFFDC2626)

data class WordHighlightSwatch(
  val idleContainer: Color,
  val activeContainer: Color,
  val borderColor: Color,
  val accentInk: Color,
)

val WordHighlighterSwatches: List<WordHighlightSwatch> =
  listOf(
    WordHighlightSwatch(
      idleContainer = Color(0xFFFEF7DC),
      activeContainer = Color(0xFFFDE68A),
      borderColor = Color(0xFFB45309),
      accentInk = Color(0xFF451A03),
    ),
    WordHighlightSwatch(
      idleContainer = Color(0xFFE3F7EC),
      activeContainer = Color(0xFFA7F3D0),
      borderColor = Color(0xFF15803D),
      accentInk = Color(0xFF064E3B),
    ),
    WordHighlightSwatch(
      idleContainer = Color(0xFFE4F2FD),
      activeContainer = Color(0xFFBAE6FD),
      borderColor = Color(0xFF0369A1),
      accentInk = Color(0xFF0C4A6E),
    ),
    WordHighlightSwatch(
      idleContainer = Color(0xFFFFECE0),
      activeContainer = Color(0xFFFED7AA),
      borderColor = Color(0xFFC2410C),
      accentInk = Color(0xFF431407),
    ),
    WordHighlightSwatch(
      idleContainer = Color(0xFFF3EBFF),
      activeContainer = Color(0xFFE9D5FF),
      borderColor = Color(0xFF7E22CE),
      accentInk = Color(0xFF3B0764),
    ),
    WordHighlightSwatch(
      idleContainer = Color(0xFFFCE8F1),
      activeContainer = Color(0xFFFBCFE8),
      borderColor = Color(0xFFBE185D),
      accentInk = Color(0xFF500724),
    ),
  )

fun wordHighlighterForPosition(position: Int): WordHighlightSwatch {
  val idx = (position - 1).coerceAtLeast(0) % WordHighlighterSwatches.size
  return WordHighlighterSwatches[idx]
}

