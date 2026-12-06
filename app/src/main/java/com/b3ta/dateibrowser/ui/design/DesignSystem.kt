package com.b3ta.dateibrowser.ui.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.b3ta.dateibrowser.BuildConfig

enum class DesignStyle { NEBULA, BLOCKPOST, PHOSPHOR }

/**
 * Every visual decision that differs between the three builds lives here.
 * Screens and components read the tokens through [LocalDesign], so the whole
 * app changes look without a single `if (flavor == ...)` in the UI code.
 */
data class DesignTokens(
    val style: DesignStyle,
    val label: String,
    val dark: Boolean,
    val background: Color,
    val backgroundGradient: List<Color>,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceStrong: Color,
    val accent: Color,
    val accentAlt: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onAccent: Color,
    val outline: Color,
    val outlineWidth: Dp,
    val corner: Dp,
    val cornerSmall: Dp,
    val focusScale: Float,
    val glass: Boolean,
    val hardShadow: Boolean,
    val shadowColor: Color,
    val scanlines: Boolean,
    val fontFamily: FontFamily,
    val titleWeight: FontWeight,
    val bodySize: Int,
    val titleSize: Int,
    val rowHeight: Dp,
    val tvRowHeight: Dp,
    val gridCell: Dp
)

val NebulaDesign = DesignTokens(
    style = DesignStyle.NEBULA,
    label = "Nebula",
    dark = true,
    background = Color(0xFF0B1020),
    backgroundGradient = listOf(Color(0xFF0B1020), Color(0xFF1A1040), Color(0xFF07222E)),
    surface = Color(0x1AFFFFFF),
    surfaceAlt = Color(0x0DFFFFFF),
    surfaceStrong = Color(0x26FFFFFF),
    accent = Color(0xFF7C4DFF),
    accentAlt = Color(0xFF22D3EE),
    onBackground = Color(0xFFEDEBFF),
    onSurface = Color(0xFFF4F1FF),
    onAccent = Color(0xFFFFFFFF),
    outline = Color(0x33FFFFFF),
    outlineWidth = 1.dp,
    corner = 20.dp,
    cornerSmall = 12.dp,
    focusScale = 1.05f,
    glass = true,
    hardShadow = false,
    shadowColor = Color(0x667C4DFF),
    scanlines = false,
    fontFamily = FontFamily.SansSerif,
    titleWeight = FontWeight.SemiBold,
    bodySize = 15,
    titleSize = 24,
    rowHeight = 64.dp,
    tvRowHeight = 84.dp,
    gridCell = 116.dp
)

val BlockpostDesign = DesignTokens(
    style = DesignStyle.BLOCKPOST,
    label = "Blockpost",
    dark = false,
    background = Color(0xFFFFD400),
    backgroundGradient = listOf(Color(0xFFFFD400), Color(0xFFFFC400)),
    surface = Color(0xFFFFFDF5),
    surfaceAlt = Color(0xFFFFF3C4),
    surfaceStrong = Color(0xFFFFFFFF),
    accent = Color(0xFFFF5A5F),
    accentAlt = Color(0xFF111111),
    onBackground = Color(0xFF111111),
    onSurface = Color(0xFF111111),
    onAccent = Color(0xFFFFFFFF),
    outline = Color(0xFF111111),
    outlineWidth = 3.dp,
    corner = 10.dp,
    cornerSmall = 6.dp,
    focusScale = 1.06f,
    glass = false,
    hardShadow = true,
    shadowColor = Color(0xFF111111),
    scanlines = false,
    fontFamily = FontFamily.SansSerif,
    titleWeight = FontWeight.Black,
    bodySize = 15,
    titleSize = 26,
    rowHeight = 68.dp,
    tvRowHeight = 88.dp,
    gridCell = 120.dp
)

val PhosphorDesign = DesignTokens(
    style = DesignStyle.PHOSPHOR,
    label = "Phosphor",
    dark = true,
    background = Color(0xFF000000),
    backgroundGradient = listOf(Color(0xFF000000), Color(0xFF04140A)),
    surface = Color(0xFF06140B),
    surfaceAlt = Color(0xFF0A1F10),
    surfaceStrong = Color(0xFF0D2A16),
    accent = Color(0xFF39FF14),
    accentAlt = Color(0xFFFFB000),
    onBackground = Color(0xFFB8FFB0),
    onSurface = Color(0xFFC8FFC0),
    onAccent = Color(0xFF001400),
    outline = Color(0x6639FF14),
    outlineWidth = 1.dp,
    corner = 0.dp,
    cornerSmall = 0.dp,
    focusScale = 1.03f,
    glass = false,
    hardShadow = false,
    shadowColor = Color(0x5539FF14),
    scanlines = true,
    fontFamily = FontFamily.Monospace,
    titleWeight = FontWeight.Bold,
    bodySize = 14,
    titleSize = 22,
    rowHeight = 58.dp,
    tvRowHeight = 76.dp,
    gridCell = 112.dp
)

val LocalDesign = staticCompositionLocalOf { NebulaDesign }

/** The design is baked in per build flavor, so the three APKs really differ. */
fun activeDesign(): DesignTokens = when (BuildConfig.FLAVOR) {
    "nebula" -> NebulaDesign
    "phosphor" -> PhosphorDesign
    // Blockpost is the chosen main design and the fallback.
    else -> BlockpostDesign
}

/** Runtime override from the settings – makes one APK universal. */
fun designByKey(key: String?): DesignTokens = when (key) {
    "nebula" -> NebulaDesign
    "phosphor" -> PhosphorDesign
    "blockpost" -> BlockpostDesign
    else -> activeDesign()
}

@Composable
fun DateiBrowserTheme(
    design: DesignTokens = activeDesign(),
    content: @Composable () -> Unit
) {
    val scheme = if (design.dark) {
        darkColorScheme(
            primary = design.accent,
            secondary = design.accentAlt,
            background = design.background,
            surface = design.surface,
            onPrimary = design.onAccent,
            onBackground = design.onBackground,
            onSurface = design.onSurface,
            outline = design.outline
        )
    } else {
        lightColorScheme(
            primary = design.accent,
            secondary = design.accentAlt,
            background = design.background,
            surface = design.surface,
            onPrimary = design.onAccent,
            onBackground = design.onBackground,
            onSurface = design.onSurface,
            outline = design.outline
        )
    }

    val typography = Typography(
        titleLarge = TextStyle(
            fontFamily = design.fontFamily,
            fontWeight = design.titleWeight,
            fontSize = design.titleSize.sp
        ),
        titleMedium = TextStyle(
            fontFamily = design.fontFamily,
            fontWeight = design.titleWeight,
            fontSize = (design.titleSize - 4).coerceAtLeast(14).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = design.fontFamily,
            fontSize = design.bodySize.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = design.fontFamily,
            fontSize = (design.bodySize - 1).sp
        ),
        labelLarge = TextStyle(
            fontFamily = design.fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        )
    )

    CompositionLocalProvider(LocalDesign provides design) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
