package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.LuminousThemeId

@Immutable
data class ScalperSurfaces(
    val isDark: Boolean,
    val bgMain: Color,
    val bgCard: Color,
    val bgInput: Color,
    val bgPill: Color,
    val borderCard: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color
)

val LocalLuminousPalette = staticCompositionLocalOf { luminousPaletteFor(LuminousThemeId.SUNSET) }
val LocalScalperSurfaces = staticCompositionLocalOf {
    ScalperSurfaces(
        isDark = true,
        bgMain = DarkBgMain,
        bgCard = DarkBgCard,
        bgInput = DarkBgInput,
        bgPill = DarkBgPill,
        borderCard = DarkBorderCard,
        borderSubtle = DarkBorderSubtle,
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textMuted = DarkTextMuted
    )
}

@Composable
fun AxuUsdScalperTheme(
    darkTheme: Boolean = true,
    luminousThemeId: LuminousThemeId = LuminousThemeId.SUNSET,
    content: @Composable () -> Unit
) {
    val palette = luminousPaletteFor(luminousThemeId)
    val surfaces = if (darkTheme) {
        ScalperSurfaces(
            isDark = true,
            bgMain = DarkBgMain,
            bgCard = DarkBgCard,
            bgInput = DarkBgInput,
            bgPill = DarkBgPill,
            borderCard = DarkBorderCard,
            borderSubtle = DarkBorderSubtle,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            textMuted = DarkTextMuted
        )
    } else {
        ScalperSurfaces(
            isDark = false,
            bgMain = LightBgMain,
            bgCard = LightBgCard,
            bgInput = LightBgInput,
            bgPill = LightBgPill,
            borderCard = LightBorderCard,
            borderSubtle = LightBorderSubtle,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            textMuted = LightTextMuted
        )
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentOnCta,
            secondary = EmeraldProfit,
            background = DarkBgMain,
            surface = DarkBgCard,
            surfaceVariant = DarkBgInput,
            onBackground = DarkTextPrimary,
            onSurface = DarkTextPrimary,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkBorderCard,
            error = RoseLoss
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentOnCta,
            secondary = EmeraldDeep,
            background = LightBgMain,
            surface = LightBgCard,
            surfaceVariant = LightBgInput,
            onBackground = LightTextPrimary,
            onSurface = LightTextPrimary,
            onSurfaceVariant = LightTextSecondary,
            outline = LightBorderCard,
            error = RoseDeep
        )
    }

    CompositionLocalProvider(
        LocalLuminousPalette provides palette,
        LocalScalperSurfaces provides surfaces
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
