package com.desiigna.statement.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


@Composable
fun StatementTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) darkColorScheme(
        primary = PiraxColors.DarkAccent,
        onPrimary = PiraxColors.OnAccent,
        secondary = PiraxColors.DarkInk,
        onSecondary = PiraxColors.DarkBackground,
        background = PiraxColors.DarkBackground,
        onBackground = PiraxColors.DarkInk,
        surface = PiraxColors.DarkSurface,
        onSurface = PiraxColors.DarkInk,
        surfaceVariant = PiraxColors.DarkSurfaceAlt,
        onSurfaceVariant = PiraxColors.DarkMuted,
        outline = PiraxColors.DarkLine,
        error = PiraxColors.Danger,
        onError = PiraxColors.OnAccent,
    ) else lightColorScheme(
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
        LocalContentColor provides MaterialTheme.colorScheme.onBackground,
        content = {
            Box(
                modifier = modifier.then(
                    Modifier.background(MaterialTheme.colorScheme.background.copy(alpha = 0.9f))
                ),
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
