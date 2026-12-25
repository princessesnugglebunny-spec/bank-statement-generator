package com.desiigna.statement.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Pirax design tokens — single source for UI cohesion. */
object PiraxColors {
    val Ink = Color(0xFF141311)
    val Paper = Color(0xFFF6F2E9)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceAlt = Color(0xFFEEF2F6)
    val SurfaceMuted = Color(0xFFF2EEE6)
    val SurfaceMutedInner = Color(0xFFFBF8F2)
    val Line = Color(0xFFC9D1DE)
    val Muted = Color(0xFF5B6470)
    val Accent = Color(0xFFC7380F)
    val AccentPressed = Color(0xFFA92F0C)
    val Success = Color(0xFF007D44)
    val CautionBg = Color(0xFFFFF8EE)
    val CautionText = Color(0xFF8A3A00)
    val Danger = Color(0xFFB3261E)
    val PreviewBg = Color(0xFFF2F2F2)
    val OnAccent = Color(0xFFFFFFFF)
}

@Composable
fun StatementTheme(
    // Light-only: Pirax is a document workbench with fixed paper/ink identity.
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = lightColorScheme(
        primary = PiraxColors.Accent,
        onPrimary = PiraxColors.OnAccent,
        secondary = PiraxColors.Ink,
        onSecondary = PiraxColors.OnAccent,
        background = PiraxColors.Paper,
        onBackground = PiraxColors.Ink,
        surface = PiraxColors.Surface,
        onSurface = PiraxColors.Ink,
        surfaceVariant = PiraxColors.SurfaceAlt,
        onSurfaceVariant = PiraxColors.Muted,
        outline = PiraxColors.Line,
        error = PiraxColors.Danger,
        onError = PiraxColors.OnAccent,
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = StatementTypography,
        shapes = StatementShapes,
        content = content,
    )
}

@Composable
fun StatementSurface(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalContentColor provides PiraxColors.Ink,
        content = {
            Box(
                modifier = modifier.then(Modifier.background(PiraxColors.Paper)),
                contentAlignment = Alignment.TopStart,
            ) { content() }
        },
    )
}

private val StatementTypography = Typography(
    displaySmall = TextStyle(fontSize = 28.sp, fontWeight = FontWeight(700), color = PiraxColors.Ink, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight(700), color = PiraxColors.Ink, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight(600), color = PiraxColors.Ink),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight(600), color = PiraxColors.Ink),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight(400), color = PiraxColors.Ink),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight(400), color = PiraxColors.Ink),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight(400), color = PiraxColors.Muted),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight(600), color = PiraxColors.Ink),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight(500), color = PiraxColors.Muted),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight(500), color = PiraxColors.Muted, letterSpacing = 0.3.sp),
)

private val StatementShapes = androidx.compose.material3.Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

val SectionSpacing = 24.dp
val BlockSpacing = 16.dp
val TightSpacing = 8.dp
val MaxCardWidthDp = 600.dp
val TopBarHeight = 56.dp
