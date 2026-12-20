package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ApexDarkColorScheme =
  darkColorScheme(
    primary = ApexOrange,
    onPrimary = ObsidianNight,
    primaryContainer = CarbonPanel,
    onPrimaryContainer = ApexOrangeGlow,
    secondary = NitroCyan,
    onSecondary = ObsidianNight,
    secondaryContainer = ElevatedCarbon,
    onSecondaryContainer = NitroCyan,
    tertiary = CoinGold,
    onTertiary = ObsidianNight,
    background = ObsidianNight,
    onBackground = TextPrimary,
    surface = TwilightSlate,
    onSurface = TextPrimary,
    surfaceVariant = CarbonPanel,
    onSurfaceVariant = TextSecondary,
    error = StuntCrimson,
    onError = TextPrimary,
    outline = BorderSubtle,
  )

val ApexShapes =
  Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
  )

@Composable
fun ApexMotoTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ApexDarkColorScheme,
    typography = ApexTypography,
    shapes = ApexShapes,
    content = content,
  )
}
