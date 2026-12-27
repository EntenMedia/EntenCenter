package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import java.util.Calendar

val LocalEntenPalette = staticCompositionLocalOf { paletteFor(ThemePresetId.CINEMA_AMBER) }

fun resolveEffectiveTheme(
    selectedPreset: ThemePresetId,
    autoConfig: AutoThemeConfig
): ThemePresetId {
    if (autoConfig.mode == AutoThemeMode.OFF) return selectedPreset
    val now = Calendar.getInstance()
    val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val startMin = parseHhmmMinutes(autoConfig.dayStartTime, 7 * 60)
    val endMin = parseHhmmMinutes(autoConfig.nightStartTime, 19 * 60)
    val isDay = if (startMin < endMin) {
        nowMinutes in startMin until endMin
    } else {
        nowMinutes >= startMin || nowMinutes < endMin
    }
    return if (isDay) {
        when (autoConfig.dayTarget) {
            AutoThemeDayTarget.LIGHT -> ThemePresetId.LIGHT
            AutoThemeDayTarget.HIGH_CONTRAST -> ThemePresetId.HIGH_CONTRAST
        }
    } else {
        autoConfig.nightTarget
    }
}

private fun parseHhmmMinutes(raw: String, fallback: Int): Int {
    val parts = raw.split(":")
    if (parts.size != 2) return fallback
    val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return fallback
    val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return fallback
    return h * 60 + m
}

@Composable
fun EntenCenterTheme(
    presetId: ThemePresetId = ThemePresetId.CINEMA_AMBER,
    design4Colors: Design4ColorSelection = Design4ColorSelection(),
    design5Accent: Color = Color(0xFF93C5FD),
    design5Base: Color = Color(0xFF0A0D18),
    content: @Composable () -> Unit
) {
    val palette = paletteFor(presetId, design4Colors, design5Accent, design5Base)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent400,
            onPrimary = palette.onAccent,
            primaryContainer = palette.surfaceElevated,
            onPrimaryContainer = palette.accent200,
            secondary = palette.accent300,
            onSecondary = palette.onAccent,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.borderStrong,
            error = palette.statusError,
            errorContainer = palette.statusErrorBg
        )
    } else {
        lightColorScheme(
            primary = palette.accent500,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accent200,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accent400,
            onSecondary = palette.onAccent,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.borderStrong,
            error = palette.statusError,
            errorContainer = palette.statusErrorBg
        )
    }

    CompositionLocalProvider(LocalEntenPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EntenTypography,
            content = content
        )
    }
}
