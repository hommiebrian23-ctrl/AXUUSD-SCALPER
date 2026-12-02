package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.LuminousThemeId

// OLED Dark surface tokens
val DarkBgMain = Color(0xFF0A0D14)
val DarkBgCard = Color(0xF0131826)
val DarkBgInput = Color(0xFF0D111B)
val DarkBgPill = Color(0xEB161B26)
val DarkBorderCard = Color(0xE61E293B)
val DarkBorderSubtle = Color(0x8C334155)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkTextMuted = Color(0xFF64748B)

// Daylight Light surface tokens
val LightBgMain = Color(0xFFF3F5F9)
val LightBgCard = Color(0xF2FFFFFF)
val LightBgInput = Color(0xFFF8FAFC)
val LightBgPill = Color(0xF0FFFFFF)
val LightBorderCard = Color(0xF2CBD5E1)
val LightBorderSubtle = Color(0xCCCBD5E1)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightTextMuted = Color(0xFF64748B)

// Semantic trading status colors
val EmeraldProfit = Color(0xFF10B981)
val EmeraldDeep = Color(0xFF059669)
val EmeraldBg = Color(0x2610B981)
val RoseLoss = Color(0xFFF43F5E)
val RoseDeep = Color(0xFFE11D48)
val RoseBg = Color(0x26F43F5E)
val AmberWarn = Color(0xFFF59E0B)
val AmberBg = Color(0x26F59E0B)
val IndigoIcon = Color(0xFF818CF8)

data class LuminousPalette(
    val id: LuminousThemeId,
    val orbGradient: List<Color>,
    val ctaGradient: List<Color>,
    val accent: Color,
    val accentOnCta: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val ringPreviewColors: List<Color>
)

fun luminousPaletteFor(id: LuminousThemeId): LuminousPalette = when (id) {
    LuminousThemeId.SUNSET -> LuminousPalette(
        id = id,
        orbGradient = listOf(Color(0xFFF09433), Color(0xFFDC2743), Color(0xFFBC1888)),
        ctaGradient = listOf(Color(0xFFFF2A85), Color(0xFFFF7A00), Color(0xFFFFD000)),
        accent = Color(0xFFFF4D94),
        accentOnCta = Color(0xFFFFFFFF),
        glowPrimary = Color(0x33F97316),
        glowSecondary = Color(0x2EBC1888),
        ringPreviewColors = listOf(Color(0xFFFF2A85), Color(0xFFFF7A00), Color(0xFFFFD000))
    )

    LuminousThemeId.BERRY -> LuminousPalette(
        id = id,
        orbGradient = listOf(Color(0xFFA855F7), Color(0xFFEC4899), Color(0xFFF43F5E)),
        ctaGradient = listOf(Color(0xFFC026D3), Color(0xFFFF1E8A), Color(0xFFFB7185)),
        accent = Color(0xFFE879F9),
        accentOnCta = Color(0xFFFFFFFF),
        glowPrimary = Color(0x33C026D3),
        glowSecondary = Color(0x2EF43F5E),
        ringPreviewColors = listOf(Color(0xFFC026D3), Color(0xFFFF1E8A), Color(0xFFFB7185))
    )

    LuminousThemeId.AURORA -> LuminousPalette(
        id = id,
        orbGradient = listOf(Color(0xFF06B6D4), Color(0xFF10B981), Color(0xFF84CC16)),
        ctaGradient = listOf(Color(0xFF00F5D4), Color(0xFF00E676), Color(0xFFA3E635)),
        accent = Color(0xFF10B981),
        accentOnCta = Color(0xFF042F1E),
        glowPrimary = Color(0x3306B6D4),
        glowSecondary = Color(0x2E10B981),
        ringPreviewColors = listOf(Color(0xFF00F5D4), Color(0xFF00E676), Color(0xFFA3E635))
    )

    LuminousThemeId.GOLD -> LuminousPalette(
        id = id,
        orbGradient = listOf(Color(0xFFF59E0B), Color(0xFFEAB308), Color(0xFFFB7185)),
        ctaGradient = listOf(Color(0xFFFFD000), Color(0xFFF59E0B), Color(0xFFFF5E62)),
        accent = Color(0xFFF59E0B),
        accentOnCta = Color(0xFF1F1300),
        glowPrimary = Color(0x36F59E0B),
        glowSecondary = Color(0x2BFB7185),
        ringPreviewColors = listOf(Color(0xFFFBBF24), Color(0xFFF59E0B), Color(0xFFFF5E62))
    )

    LuminousThemeId.ELECTRIC -> LuminousPalette(
        id = id,
        orbGradient = listOf(Color(0xFF2563EB), Color(0xFF06B6D4), Color(0xFF6366F1)),
        ctaGradient = listOf(Color(0xFF3B82F6), Color(0xFF00F0FF), Color(0xFF818CF8)),
        accent = Color(0xFF38BDF8),
        accentOnCta = Color(0xFF041C2C),
        glowPrimary = Color(0x333B82F6),
        glowSecondary = Color(0x3306B6D4),
        ringPreviewColors = listOf(Color(0xFF3B82F6), Color(0xFF00F0FF), Color(0xFF818CF8))
    )
}
