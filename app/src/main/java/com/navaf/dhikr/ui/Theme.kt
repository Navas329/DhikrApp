package com.navaf.dhikr.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.navaf.dhikr.R

val Emerald = Color(0xFF0F4C3A)
val EmeraldBright = Color(0xFF2E8B6A)
val Gold = Color(0xFFC9A227)

/** Colours that change between light and dark mode. */
data class Palette(
    val bg: Color,
    val card: Color,
    val soft: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val header: Color,
)

val LightPalette = Palette(
    bg = Color(0xFFFBF8F1), card = Color.White, soft = Color(0xFFE3F0EA),
    text = Color(0xFF1E2A26), muted = Color(0xFF66736E), accent = Emerald, header = Emerald,
)
val DarkPalette = Palette(
    bg = Color(0xFF0E1513), card = Color(0xFF17211E), soft = Color(0xFF1F2E29),
    text = Color(0xFFE8EFEC), muted = Color(0xFF9AA8A2), accent = Color(0xFF6FCBA6), header = Color(0xFF0B3328),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

/** Amiri Quran (SIL Open Font License) — bundled for proper Arabic rendering. */
val ArabicFont = FontFamily(Font(R.font.amiri_quran))

@Composable
fun DhikrTheme(themeMode: Int, content: @Composable () -> Unit) {
    val dark = when (themeMode) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    val pal = if (dark) DarkPalette else LightPalette
    val scheme = if (dark) darkColorScheme(
        primary = pal.accent, onPrimary = Color(0xFF00281C), secondary = Gold,
        background = pal.bg, surface = pal.card, onSurface = pal.text, onBackground = pal.text,
        surfaceVariant = pal.soft, primaryContainer = pal.soft, onPrimaryContainer = pal.accent,
    ) else lightColorScheme(
        primary = Emerald, onPrimary = Color.White, secondary = Gold,
        background = pal.bg, surface = pal.card, onSurface = pal.text, onBackground = pal.text,
        surfaceVariant = Color(0xFFF1EEE5), primaryContainer = pal.soft, onPrimaryContainer = Emerald,
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalPalette provides pal) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
