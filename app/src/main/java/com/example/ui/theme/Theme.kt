package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DrawerColorScheme =
  darkColorScheme(
    primary = CrimsonAccent,
    onPrimary = FocusWhite,
    secondary = CharcoalElevated,
    onSecondary = TextPrimary,
    tertiary = BrandRed,
    background = CharcoalPanel,
    onBackground = TextPrimary,
    surface = CharcoalPanel,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    outline = CharcoalEdgeDivider,
    outlineVariant = CharcoalSubtleBorder,
  )

@Composable
fun AppDrawerTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = DrawerColorScheme,
    typography = DrawerTypography,
    content = content,
  )
}
