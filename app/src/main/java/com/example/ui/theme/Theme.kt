package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import com.example.model.ThemeMode

val LocalActiveFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

@Composable
fun TabDeckTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  primaryColor: Color = CyanAccent,
  fontFamily: FontFamily = PlusJakartaFontFamily,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val onPrimaryColor = if (
    (primaryColor.red * 0.299f + primaryColor.green * 0.587f + primaryColor.blue * 0.114f) > 0.6f
  ) {
    Color(0xFF0F172A)
  } else {
    Color.White
  }

  val colorScheme = if (isDark) {
    darkColorScheme(
      primary = primaryColor,
      onPrimary = onPrimaryColor,
      primaryContainer = lerp(primaryColor, Color(0xFF09121F), 0.72f),
      onPrimaryContainer = lerp(primaryColor, Color.White, 0.78f),
      secondary = TealSecondary,
      onSecondary = Color(0xFF042F2E),
      background = SlateBackdropTop,
      onBackground = Color(0xFFF8FAFC),
      surface = SlateSurface,
      onSurface = Color(0xFFF1F5F9),
      surfaceVariant = SlateSurfaceElevated,
      onSurfaceVariant = Color(0xFFCBD5E1),
      error = CoralDanger,
      onError = Color(0xFF450A0A),
      outline = GlassStroke,
    )
  } else {
    lightColorScheme(
      primary = primaryColor,
      onPrimary = onPrimaryColor,
      primaryContainer = lerp(primaryColor, Color.White, 0.82f),
      onPrimaryContainer = lerp(primaryColor, Color(0xFF0F172A), 0.72f),
      secondary = Color(0xFF0D9488),
      onSecondary = Color.White,
      background = LightBackground,
      onBackground = LightOnSurface,
      surface = LightSurface,
      onSurface = LightOnSurface,
      surfaceVariant = LightSurfaceVariant,
      onSurfaceVariant = Color(0xFF475569),
      error = Color(0xFFDC2626),
      onError = Color.White,
      outline = Color(0x260F172A),
    )
  }

  CompositionLocalProvider(LocalActiveFontFamily provides fontFamily) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = launcherTypography(fontFamily),
      content = content,
    )
  }
}
