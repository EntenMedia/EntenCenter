package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt

fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        Color(hex.trim().toColorInt())
    } catch (_: Exception) {
        fallback
    }
}

val Design4AccentPresets = listOf(
    Design5ColorPreset("d4-blue", "Nachtviolett Blau", Color(0xFF7DA2FF)),
    Design5ColorPreset("d4-lavender", "Flieder-Violett", Color(0xFFA78BFA)),
    Design5ColorPreset("d4-cyan", "Polar-Cyan", Color(0xFF38BDF8)),
    Design5ColorPreset("d4-emerald", "Smaragd-Grün", Color(0xFF34D399)),
    Design5ColorPreset("d4-amber", "Bernstein-Gold", Color(0xFFFBBF24)),
    Design5ColorPreset("d4-coral", "Koralle-Rot", Color(0xFFFB7185)),
    Design5ColorPreset("d4-teal", "Lagunen-Türkis", Color(0xFF2DD4BF)),
    Design5ColorPreset("d4-silver", "Eis-Silber", Color(0xFFCBD5E1)),
)

val Design4BasePresets = listOf(
    Design5ColorPreset("d4-base-nv", "Nachtviolett", Color(0xFF0E0B1A)),
    Design5ColorPreset("d4-base-ind", "Tief-Indigo", Color(0xFF0A0D1F)),
    Design5ColorPreset("d4-base-mid", "Mitternachtsblau", Color(0xFF09111E)),
    Design5ColorPreset("d4-base-plum", "Dunkel-Pflaume", Color(0xFF140B1C)),
    Design5ColorPreset("d4-base-slate", "Schiefer-Violett", Color(0xFF131222)),
    Design5ColorPreset("d4-base-obs", "Obsidian-Nacht", Color(0xFF09090E)),
)

val Design5TilePresets = listOf(
    Design5ColorPreset("d5-cobalt", "Kobaltblau", Color(0xFF1D4ED8)),
    Design5ColorPreset("d5-royal-violet", "Königsviolett", Color(0xFF5B21B6)),
    Design5ColorPreset("d5-amethyst", "Amethyst", Color(0xFF6D28D9)),
    Design5ColorPreset("d5-indigo", "Tief-Indigo", Color(0xFF3730A3)),
    Design5ColorPreset("d5-navy", "Ozean-Navy", Color(0xFF1E3A8A)),
    Design5ColorPreset("d5-plum", "Pflaume", Color(0xFF701A75)),
    Design5ColorPreset("d5-iris", "Iris-Violett", Color(0xFF4338CA)),
    Design5ColorPreset("d5-sapphire", "Saphirblau", Color(0xFF0369A1)),
    Design5ColorPreset("d5-orchid", "Orchidee", Color(0xFF86198F)),
    Design5ColorPreset("d5-nightshade", "Nachtschatten", Color(0xFF312E81)),
    Design5ColorPreset("d5-slate-violet", "Dunkelviolett", Color(0xFF4C1D95)),
    Design5ColorPreset("d5-teal", "Lagunen-Petrol", Color(0xFF0F766E)),
    Design5ColorPreset("d5-emerald", "Smaragd-Wald", Color(0xFF047857)),
    Design5ColorPreset("d5-crimson", "Kino-Bordeaux", Color(0xFF9F1239)),
    Design5ColorPreset("d5-amber-dark", "Kastanien-Gold", Color(0xFF92400E)),
    Design5ColorPreset("d5-steel", "Stahl-Anthrazit", Color(0xFF334155)),
)

val Design5AccentPresets = listOf(
    Design5ColorPreset("acc-default", "Eisblau", Color(0xFF93C5FD)),
    Design5ColorPreset("acc-lavender", "Flieder", Color(0xFFC4B5FD)),
    Design5ColorPreset("acc-cyan", "Polar-Cyan", Color(0xFF67E8F9)),
    Design5ColorPreset("acc-emerald", "Smaragd", Color(0xFF6EE7B7)),
    Design5ColorPreset("acc-amber", "Bernstein", Color(0xFFFCD34D)),
    Design5ColorPreset("acc-coral", "Koralle", Color(0xFFFDA4AF)),
    Design5ColorPreset("acc-teal", "Türkis", Color(0xFF5EEAD4)),
    Design5ColorPreset("acc-silver", "Silberweiß", Color(0xFFE2E8F0)),
)

val Design3CategoryColorsDefault: Map<String, Color> = mapOf(
    "continue" to Color(0xFFF59E0B),
    "movie" to Color(0xFF38BDF8),
    "series" to Color(0xFFA78BFA),
    "music" to Color(0xFF34D399),
    "image" to Color(0xFFFB7185),
    "watchlist" to Color(0xFFFBBF24),
    "recent" to Color(0xFF2DD4BF),
    "recently_added" to Color(0xFF818CF8),
    "video" to Color(0xFFF97316),
    "other" to Color(0xFF94A3B8)
)

fun paletteFor(
    presetId: ThemePresetId,
    design4Colors: Design4ColorSelection = Design4ColorSelection(),
    design5Accent: Color = Color(0xFF93C5FD),
    design5Base: Color = Color(0xFF0A0D18),
): EntenPalette = when (presetId) {
    ThemePresetId.CINEMA_AMBER -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFF0B0E14),
        sidebar = Color(0xFF0F141E),
        surface = Color(0xFF121722),
        surfaceElevated = Color(0xFF161B26),
        border = Color(0xFF1F2736),
        borderStrong = Color(0xFF2D394F),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        accent200 = Color(0xFFFDE68A),
        accent300 = Color(0xFFFCD34D),
        accent400 = Color(0xFFFBBF24),
        accent500 = Color(0xFFF59E0B),
        onAccent = Color(0xFF0B0E14),
        statusOnline = Color(0xFF10B981),
        statusError = Color(0xFFFCA5A5),
        statusErrorBg = Color(0xFF2D1219),
        focusRing = Color(0xFFFBBF24),
        isDark = true
    )

    ThemePresetId.NORDIC_CYAN -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFF060D18),
        sidebar = Color(0xFF0A1424),
        surface = Color(0xFF0F1B2E),
        surfaceElevated = Color(0xFF15243B),
        border = Color(0xFF1D3252),
        borderStrong = Color(0xFF2A4A78),
        textPrimary = Color(0xFFF0F9FF),
        textSecondary = Color(0xFFBAE6FD),
        textMuted = Color(0xFF7DD3FC),
        accent200 = Color(0xFFBAE6FD),
        accent300 = Color(0xFF7DD3FC),
        accent400 = Color(0xFF38BDF8),
        accent500 = Color(0xFF0EA5E9),
        onAccent = Color(0xFF060D18),
        statusOnline = Color(0xFF34D399),
        statusError = Color(0xFFFCA5A5),
        statusErrorBg = Color(0xFF2A121B),
        focusRing = Color(0xFF38BDF8),
        isDark = true
    )

    ThemePresetId.EMERALD_VAULT -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFF06100D),
        sidebar = Color(0xFF0A1914),
        surface = Color(0xFF0E221B),
        surfaceElevated = Color(0xFF142C23),
        border = Color(0xFF1C3F33),
        borderStrong = Color(0xFF285C4A),
        textPrimary = Color(0xFFECFDF5),
        textSecondary = Color(0xFFA7F3D0),
        textMuted = Color(0xFF6EE7B7),
        accent200 = Color(0xFFA7F3D0),
        accent300 = Color(0xFF6EE7B7),
        accent400 = Color(0xFF34D399),
        accent500 = Color(0xFF10B981),
        onAccent = Color(0xFF06100D),
        statusOnline = Color(0xFF34D399),
        statusError = Color(0xFFFCA5A5),
        statusErrorBg = Color(0xFF2A1218),
        focusRing = Color(0xFF34D399),
        isDark = true
    )

    ThemePresetId.CRIMSON_PREMIERE -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFF11090D),
        sidebar = Color(0xFF190E14),
        surface = Color(0xFF21131A),
        surfaceElevated = Color(0xFF2A1922),
        border = Color(0xFF3E2431),
        borderStrong = Color(0xFF5A3346),
        textPrimary = Color(0xFFFFF1F2),
        textSecondary = Color(0xFFFECDD3),
        textMuted = Color(0xFFFDA4AF),
        accent200 = Color(0xFFFECDD3),
        accent300 = Color(0xFFFDA4AF),
        accent400 = Color(0xFFFB7185),
        accent500 = Color(0xFFF43F5E),
        onAccent = Color(0xFF11090D),
        statusOnline = Color(0xFF34D399),
        statusError = Color(0xFFFECDD3),
        statusErrorBg = Color(0xFF3A101B),
        focusRing = Color(0xFFFB7185),
        isDark = true
    )

    ThemePresetId.AMETHYST_STUDIO -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFF0B0914),
        sidebar = Color(0xFF110E1F),
        surface = Color(0xFF171329),
        surfaceElevated = Color(0xFF1E1935),
        border = Color(0xFF2D2650),
        borderStrong = Color(0xFF423775),
        textPrimary = Color(0xFFF5F3FF),
        textSecondary = Color(0xFFDDD6FE),
        textMuted = Color(0xFFC4B5FD),
        accent200 = Color(0xFFDDD6FE),
        accent300 = Color(0xFFC4B5FD),
        accent400 = Color(0xFFA78BFA),
        accent500 = Color(0xFF8B5CF6),
        onAccent = Color(0xFF0B0914),
        statusOnline = Color(0xFF34D399),
        statusError = Color(0xFFFCA5A5),
        statusErrorBg = Color(0xFF2D1220),
        focusRing = Color(0xFFA78BFA),
        isDark = true
    )

    ThemePresetId.SILVER_GLASS -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFF1E2229),
        sidebar = Color(0xFF282E38),
        surface = Color(0xFF313844),
        surfaceElevated = Color(0xFF3D4554),
        border = Color(0xFF525C6E),
        borderStrong = Color(0xFF6B778D),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFE2E8F0),
        textMuted = Color(0xFFCBD5E1),
        accent200 = Color(0xFFF8FAFC),
        accent300 = Color(0xFFE2E8F0),
        accent400 = Color(0xFFCBD5E1),
        accent500 = Color(0xFF94A3B8),
        onAccent = Color(0xFF0F172A),
        statusOnline = Color(0xFF34D399),
        statusError = Color(0xFFFCA5A5),
        statusErrorBg = Color(0xFF3B1B22),
        focusRing = Color(0xFFF8FAFC),
        isDark = true
    )

    ThemePresetId.OBSIDIAN_GOLD -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFF07090E),
        sidebar = Color(0xFF0B0E16),
        surface = Color(0xFF131722),
        surfaceElevated = Color(0xFF1A2030),
        border = Color(0xFF262E44),
        borderStrong = Color(0xFF3A4666),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF94A3B8),
        accent200 = Color(0xFFFDE68A),
        accent300 = Color(0xFFFCD34D),
        accent400 = Color(0xFFF59E0B),
        accent500 = Color(0xFFD97706),
        onAccent = Color(0xFF07090E),
        statusOnline = Color(0xFF10B981),
        statusError = Color(0xFFFCA5A5),
        statusErrorBg = Color(0xFF2B1117),
        focusRing = Color(0xFFF59E0B),
        isDark = true
    )

    ThemePresetId.NACHTVIOLETT -> {
        val base = parseHexColor(design4Colors.baseHex, Color(0xFF0E0B1A))
        val accent = parseHexColor(design4Colors.accentHex, Color(0xFF7DA2FF))
        EntenPalette(
            presetId = presetId,
            bg = base,
            sidebar = blend(base, Color.White, 0.04f),
            surface = blend(base, Color.White, 0.07f),
            surfaceElevated = blend(base, Color.White, 0.11f),
            border = blend(base, accent, 0.25f),
            borderStrong = blend(base, accent, 0.50f),
            textPrimary = Color(0xFFF4F6FF),
            textSecondary = Color(0xFFCBD5F5),
            textMuted = Color(0xFF94A3D8),
            accent200 = blend(accent, Color.White, 0.45f),
            accent300 = blend(accent, Color.White, 0.22f),
            accent400 = accent,
            accent500 = blend(accent, Color.Black, 0.15f),
            onAccent = Color(0xFF090B14),
            statusOnline = Color(0xFF34D399),
            statusError = Color(0xFFFCA5A5),
            statusErrorBg = Color(0xFF2C1322),
            focusRing = accent,
            isDark = true
        )
    }

    ThemePresetId.DESIGN5 -> EntenPalette(
        presetId = presetId,
        bg = design5Base,
        sidebar = blend(design5Base, Color.White, 0.05f),
        surface = blend(design5Base, Color.White, 0.08f),
        surfaceElevated = blend(design5Base, Color.White, 0.13f),
        border = blend(design5Base, design5Accent, 0.28f),
        borderStrong = blend(design5Base, design5Accent, 0.55f),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFDBEAFE),
        textMuted = Color(0xFF93C5FD),
        accent200 = blend(design5Accent, Color.White, 0.40f),
        accent300 = blend(design5Accent, Color.White, 0.18f),
        accent400 = design5Accent,
        accent500 = blend(design5Accent, Color.Black, 0.18f),
        onAccent = Color(0xFF0A0D18),
        statusOnline = Color(0xFF34D399),
        statusError = Color(0xFFFCA5A5),
        statusErrorBg = Color(0xFF2C121D),
        focusRing = design5Accent,
        isDark = true
    )

    ThemePresetId.LIGHT -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFFF1F5F9),
        sidebar = Color(0xFFFFFFFF),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFF8FAFC),
        border = Color(0xFFCBD5E1),
        borderStrong = Color(0xFF94A3B8),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF334155),
        textMuted = Color(0xFF64748B),
        accent200 = Color(0xFFFDE68A),
        accent300 = Color(0xFFFCD34D),
        accent400 = Color(0xFFF59E0B),
        accent500 = Color(0xFFD97706),
        onAccent = Color(0xFF0B0E14),
        statusOnline = Color(0xFF059669),
        statusError = Color(0xFFB91C1C),
        statusErrorBg = Color(0xFFFEE2E2),
        focusRing = Color(0xFFD97706),
        isDark = false
    )

    ThemePresetId.HIGH_CONTRAST -> EntenPalette(
        presetId = presetId,
        bg = Color(0xFF000000),
        sidebar = Color(0xFF050505),
        surface = Color(0xFF0A0A0A),
        surfaceElevated = Color(0xFF141414),
        border = Color(0xFF64748B),
        borderStrong = Color(0xFFFACC15),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFF8FAFC),
        textMuted = Color(0xFFE2E8F0),
        accent200 = Color(0xFFFEF08A),
        accent300 = Color(0xFFFDE047),
        accent400 = Color(0xFFFACC15),
        accent500 = Color(0xFFEAB308),
        onAccent = Color(0xFF000000),
        statusOnline = Color(0xFF4ADE80),
        statusError = Color(0xFFFCA5A5),
        statusErrorBg = Color(0xFF3B0707),
        focusRing = Color(0xFFFACC15),
        isDark = true
    )
}

private fun blend(a: Color, b: Color, ratio: Float): Color {
    val inv = 1f - ratio
    return Color(
        red = a.red * inv + b.red * ratio,
        green = a.green * inv + b.green * ratio,
        blue = a.blue * inv + b.blue * ratio,
        alpha = 1f
    )
}
