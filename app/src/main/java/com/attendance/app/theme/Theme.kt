package com.attendance.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class MonoAppPalette(
    val isDark: Boolean,
    val bgDeep: Color,
    val bg: Color,
    val bgMid: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val borderTop: Color,
    val borderMid: Color,
    val borderBottom: Color,
    val hairlineBorder: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val positive: Color,
    val critical: Color
) {
    val bgGradient: List<Color>
        get() = listOf(bgDeep, bg, bgMid)
}

val LocalAccentColor = staticCompositionLocalOf { Color(0xFFE4E4E7) }

val LocalAppPalette = staticCompositionLocalOf {
    MonoAppPalette(
        isDark = true,
        bgDeep = MonoDarkBgDeep,
        bg = MonoDarkBg,
        bgMid = MonoDarkBgMid,
        surface = MonoDarkSurface,
        surfaceVariant = MonoDarkSurfaceVariant,
        borderTop = MonoDarkBorderTop,
        borderMid = MonoDarkBorderMid,
        borderBottom = MonoDarkBorderBottom,
        hairlineBorder = Color.White.copy(alpha = 0.08f),
        pillBg = MonoDarkPillBg,
        pillBorder = MonoDarkPillBorder,
        textPrimary = Color(0xFFFAFAFA),
        textSecondary = Color(0xFFA1A1AA),
        textMuted = Color(0xFF71717A),
        accent = Color(0xFFE4E4E7),
        onAccent = Color(0xFF09090B),
        positive = Color(0xFFE4E4E7),
        critical = MonoCriticalDark
    )
}

private val DarkMonoColorScheme = darkColorScheme(
    primary = Color(0xFFE4E4E7),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF27272A),
    onPrimaryContainer = Color(0xFFFAFAFA),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF09090B),
    tertiary = Color(0xFF71717A),
    onTertiary = Color(0xFFFAFAFA),
    background = MonoDarkBg,
    onBackground = Color(0xFFFAFAFA),
    surface = MonoDarkSurface,
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = MonoDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF27272A),
    error = MonoCriticalDark,
    onError = Color.White,
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFCA5A5)
)

private val LightMonoColorScheme = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E4E7),
    onPrimaryContainer = Color(0xFF09090B),
    secondary = Color(0xFF52525B),
    onSecondary = Color.White,
    tertiary = Color(0xFF71717A),
    onTertiary = Color.White,
    background = MonoLightBg,
    onBackground = Color(0xFF09090B),
    surface = MonoLightSurface,
    onSurface = Color(0xFF09090B),
    surfaceVariant = MonoLightSurfaceVariant,
    onSurfaceVariant = Color(0xFF52525B),
    outline = Color(0xFFE4E4E7),
    error = MonoCriticalLight,
    onError = Color.White,
    errorContainer = Color(0xFFFEF2F2),
    onErrorContainer = Color(0xFF991B1B)
)

@Composable
fun AttendanceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val defaultAccent = if (darkTheme) Color(0xFF3B82F6) else Color(0xFF2563EB)
    val rawAccent = accentColor ?: defaultAccent

    // Ensure high contrast in light mode if Pure Silver (#E4E4E7) is selected
    val effectiveAccent = if (!darkTheme && rawAccent == Color(0xFFE4E4E7)) {
        Color(0xFF18181B)
    } else {
        rawAccent
    }
    val onAccent = accentContentColor(effectiveAccent)
    val criticalColor = if (darkTheme) MonoCriticalDark else MonoCriticalLight
    val positiveColor = if (effectiveAccent.isReddishAccent()) {
        if (darkTheme) Color(0xFF10B981) else Color(0xFF059669)
    } else {
        effectiveAccent
    }

    val palette = if (darkTheme) {
        MonoAppPalette(
            isDark = true,
            bgDeep = MonoDarkBgDeep,
            bg = MonoDarkBg,
            bgMid = MonoDarkBgMid,
            surface = MonoDarkSurface,
            surfaceVariant = MonoDarkSurfaceVariant,
            borderTop = MonoDarkBorderTop,
            borderMid = MonoDarkBorderMid,
            borderBottom = MonoDarkBorderBottom,
            hairlineBorder = Color.White.copy(alpha = 0.08f),
            pillBg = MonoDarkPillBg,
            pillBorder = MonoDarkPillBorder,
            textPrimary = Color(0xFFFAFAFA),
            textSecondary = Color(0xFFA1A1AA),
            textMuted = Color(0xFF71717A),
            accent = effectiveAccent,
            onAccent = onAccent,
            positive = positiveColor,
            critical = criticalColor
        )
    } else {
        MonoAppPalette(
            isDark = false,
            bgDeep = MonoLightBgDeep,
            bg = MonoLightBg,
            bgMid = MonoLightBgMid,
            surface = MonoLightSurface,
            surfaceVariant = MonoLightSurfaceVariant,
            borderTop = MonoLightBorderTop,
            borderMid = MonoLightBorderMid,
            borderBottom = MonoLightBorderBottom,
            hairlineBorder = Color(0xFF09090B).copy(alpha = 0.08f),
            pillBg = MonoLightPillBg,
            pillBorder = MonoLightPillBorder,
            textPrimary = Color(0xFF09090B),
            textSecondary = Color(0xFF52525B),
            textMuted = Color(0xFF71717A),
            accent = effectiveAccent,
            onAccent = onAccent,
            positive = positiveColor,
            critical = criticalColor
        )
    }

    val baseScheme = if (darkTheme) DarkMonoColorScheme else LightMonoColorScheme
    val dynamicColorScheme = baseScheme.copy(
        primary = effectiveAccent,
        onPrimary = onAccent,
        primaryContainer = effectiveAccent.copy(alpha = if (darkTheme) 0.20f else 0.12f),
        onPrimaryContainer = effectiveAccent
    )

    CompositionLocalProvider(
        LocalAccentColor provides effectiveAccent,
        LocalAppPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = dynamicColorScheme,
            typography = Typography,
            content = content
        )
    }
}
