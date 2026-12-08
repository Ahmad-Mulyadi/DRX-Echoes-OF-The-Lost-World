package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val EchoesColorScheme =
  darkColorScheme(
    primary = RunicCyan,
    onPrimary = ObsidianNight,
    primaryContainer = TimberPanel,
    onPrimaryContainer = ParchmentText,
    secondary = EmberGold,
    onSecondary = ObsidianNight,
    secondaryContainer = DeepSlate,
    onSecondaryContainer = EmberGold,
    tertiary = VioletMagic,
    onTertiary = ObsidianNight,
    background = ObsidianNight,
    onBackground = ParchmentText,
    surface = DeepSlate,
    onSurface = ParchmentText,
    surfaceVariant = TimberPanel,
    onSurfaceVariant = MutedStoneText,
    outline = PanelBorderLight,
    error = CrimsonHealth,
    onError = ParchmentText,
  )

private val EchoesShapes =
  Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
  )

@Composable
fun EchoesTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = EchoesColorScheme,
    typography = AppTypography,
    shapes = EchoesShapes,
    content = content,
  )
}
