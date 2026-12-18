package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeMode

@Immutable
data class RadarSemanticColors(
  val preListingAmber: Color,
  val preListingBg: Color,
  val pumpCriticalRed: Color,
  val pumpCriticalBg: Color,
  val listingEmerald: Color,
  val listingEmeraldBg: Color,
  val mediaCyan: Color,
  val socialViolet: Color,
  val tierGold: Color,
  val hairline: Color,
)

private val DarkRadarColors =
  RadarSemanticColors(
    preListingAmber = DarkAmber,
    preListingBg = DarkAmberContainer,
    pumpCriticalRed = DarkCrimson,
    pumpCriticalBg = DarkCrimsonContainer,
    listingEmerald = DarkEmerald,
    listingEmeraldBg = DarkEmeraldContainer,
    mediaCyan = SignalCyanDark,
    socialViolet = SignalVioletDark,
    tierGold = SignalGoldDark,
    hairline = DarkOutlineVariant,
  )

private val LightRadarColors =
  RadarSemanticColors(
    preListingAmber = LightAmber,
    preListingBg = LightAmberContainer,
    pumpCriticalRed = LightCrimson,
    pumpCriticalBg = LightCrimsonContainer,
    listingEmerald = LightEmerald,
    listingEmeraldBg = LightEmeraldContainer,
    mediaCyan = SignalCyanLight,
    socialViolet = SignalVioletLight,
    tierGold = SignalGoldLight,
    hairline = LightOutlineVariant,
  )

val LocalRadarColors = staticCompositionLocalOf { DarkRadarColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = DarkEmerald,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkAmber,
    onSecondary = DarkAmberOnSecondary,
    secondaryContainer = DarkAmberContainer,
    onSecondaryContainer = DarkAmberOnContainer,
    tertiary = DarkCrimson,
    onTertiary = DarkCrimsonOnTertiary,
    tertiaryContainer = DarkCrimsonContainer,
    onTertiaryContainer = DarkCrimsonOnContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = LightEmerald,
    onPrimary = Color.White,
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = LightEmeraldOnContainer,
    secondary = LightAmber,
    onSecondary = Color.White,
    secondaryContainer = LightAmberContainer,
    onSecondaryContainer = LightAmberOnContainer,
    tertiary = LightCrimson,
    onTertiary = Color.White,
    tertiaryContainer = LightCrimsonContainer,
    onTertiaryContainer = LightCrimsonOnContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
  )

@Composable
fun ListingRadarTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val useDarkTheme =
    when (themeMode) {
      ThemeMode.SYSTEM -> isSystemInDarkTheme()
      ThemeMode.LIGHT -> false
      ThemeMode.DARK -> true
    }

  val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
  val semanticColors = if (useDarkTheme) DarkRadarColors else LightRadarColors

  CompositionLocalProvider(LocalRadarColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = ListingRadarTypography,
    ) {
      ProvideTextStyle(value = ListingRadarTypography.bodyMedium, content = content)
    }
  }
}
