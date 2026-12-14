package com.example.launcherapp_a4.journal

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/** Paper-and-ink colours for the journal. */
object JournalPalette {
  val Paper = Color(0xFFF6F0E4)
  val Page = Color(0xFFFFFBF3)
  val Ink = Color(0xFF2B2A33)
  val InkBlue = Color(0xFF2F4B7C)
  val Stamp = Color(0xFFB5473A)
  val Muted = Color(0xFF6E6556)
  val Rule = Color(0xFFE2D7C3)
}

@Composable
fun JournalTheme(content: @Composable () -> Unit) {
  val base = Typography()
  val serif = FontFamily.Serif
  MaterialTheme(
    colorScheme = lightColorScheme(
      primary = JournalPalette.InkBlue,
      onPrimary = Color.White,
      secondary = JournalPalette.Stamp,
      background = JournalPalette.Paper,
      onBackground = JournalPalette.Ink,
      surface = JournalPalette.Page,
      onSurface = JournalPalette.Ink,
      onSurfaceVariant = JournalPalette.Muted,
      outline = JournalPalette.Rule,
    ),
    typography = base.copy(
      headlineLarge = base.headlineLarge.copy(fontFamily = serif),
      headlineSmall = base.headlineSmall.copy(fontFamily = serif),
      titleLarge = base.titleLarge.copy(fontFamily = serif),
      titleMedium = base.titleMedium.copy(fontFamily = serif),
    ),
    content = content,
  )
}
