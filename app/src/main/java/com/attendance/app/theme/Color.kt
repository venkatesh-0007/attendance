package com.attendance.app.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Pure Monochrome Dark (Obsidian / Zinc)
val MonoDarkBgDeep = Color(0xFF050507)
val MonoDarkBg = Color(0xFF09090B)
val MonoDarkBgMid = Color(0xFF101013)
val MonoDarkSurface = Color(0xFF141418)
val MonoDarkSurfaceVariant = Color(0xFF1C1C22)
val MonoDarkBorderTop = Color(0x2EFFFFFF)
val MonoDarkBorderMid = Color(0x14FFFFFF)
val MonoDarkBorderBottom = Color(0x08FFFFFF)
val MonoDarkPillBg = Color(0x16FFFFFF)
val MonoDarkPillBorder = Color(0x24FFFFFF)

// Pure Monochrome Light (Alabaster / Zinc)
val MonoLightBgDeep = Color(0xFFF3F3F6)
val MonoLightBg = Color(0xFFFAFAFC)
val MonoLightBgMid = Color(0xFFFFFFFF)
val MonoLightSurface = Color(0xFFFFFFFF)
val MonoLightSurfaceVariant = Color(0xFFEBEBF0)
val MonoLightBorderTop = Color(0x1F09090B)
val MonoLightBorderMid = Color(0x1209090B)
val MonoLightBorderBottom = Color(0x0A09090B)
val MonoLightPillBg = Color(0x0D09090B)
val MonoLightPillBorder = Color(0x1A09090B)

// Semantic Critical (Reserved for Below-Target / Absents)
val MonoCriticalDark = Color(0xFFEF4444)
val MonoCriticalLight = Color(0xFFDC2626)

// Legacy aliases kept mapped to monochrome tokens for compatibility
val SpaceNavyDeep = MonoDarkBgDeep
val SpaceNavyDark = MonoDarkBg
val SpaceNavyMid = MonoDarkBgMid
val GlassCardBg = MonoDarkSurface
val GlassCardBorderTop = MonoDarkBorderTop
val GlassCardBorderMid = MonoDarkBorderMid
val GlassCardBorderBottom = MonoDarkBorderBottom
val MacCritical = MonoCriticalDark
val MacBlue = Color(0xFF3B82F6)

fun accentContentColor(accent: Color): Color {
    return if (accent.luminance() > 0.45f) Color(0xFF09090B) else Color.White
}

fun Color.isReddishAccent(): Boolean {
    return red > 0.72f && green < 0.35f && blue < 0.45f
}

data class AppAccentColor(
    val id: String,
    val name: String,
    val hex: String,
    val color: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val glowColor: Color
)

val AppAccentPresets = listOf(
    AppAccentColor(
        id = "monochrome",
        name = "Pure Silver",
        hex = "#E4E4E7",
        color = Color(0xFFE4E4E7),
        gradientStart = Color(0xFFFFFFFF),
        gradientEnd = Color(0xFFA1A1AA),
        glowColor = Color(0x40E4E4E7)
    ),
    AppAccentColor(
        id = "blue",
        name = "Electric Blue",
        hex = "#3B82F6",
        color = Color(0xFF3B82F6),
        gradientStart = Color(0xFF60A5FA),
        gradientEnd = Color(0xFF2563EB),
        glowColor = Color(0x503B82F6)
    ),
    AppAccentColor(
        id = "emerald",
        name = "Emerald Green",
        hex = "#10B981",
        color = Color(0xFF10B981),
        gradientStart = Color(0xFF34D399),
        gradientEnd = Color(0xFF059669),
        glowColor = Color(0x5010B981)
    ),
    AppAccentColor(
        id = "purple",
        name = "Cyber Purple",
        hex = "#8B5CF6",
        color = Color(0xFF8B5CF6),
        gradientStart = Color(0xFFA78BFA),
        gradientEnd = Color(0xFF7C3AED),
        glowColor = Color(0x508B5CF6)
    ),
    AppAccentColor(
        id = "cyan",
        name = "Neon Cyan",
        hex = "#06B6D4",
        color = Color(0xFF06B6D4),
        gradientStart = Color(0xFF22D3EE),
        gradientEnd = Color(0xFF0891B2),
        glowColor = Color(0x5006B6D4)
    ),
    AppAccentColor(
        id = "amber",
        name = "Sunset Amber",
        hex = "#F59E0B",
        color = Color(0xFFF59E0B),
        gradientStart = Color(0xFFFBBF24),
        gradientEnd = Color(0xFFD97706),
        glowColor = Color(0x50F59E0B)
    ),
    AppAccentColor(
        id = "rose",
        name = "Coral Rose",
        hex = "#F43F5E",
        color = Color(0xFFF43F5E),
        gradientStart = Color(0xFFFB7185),
        gradientEnd = Color(0xFFE11D48),
        glowColor = Color(0x50F43F5E)
    ),
    AppAccentColor(
        id = "slate",
        name = "Obsidian Slate",
        hex = "#94A3B8",
        color = Color(0xFF94A3B8),
        gradientStart = Color(0xFFCBD5E1),
        gradientEnd = Color(0xFF64748B),
        glowColor = Color(0x4094A3B8)
    )
)
