package com.desiigna.statement.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desiigna.statement.R

private val Ink = Color(0xFF141311)
private val Paper = Color(0xFFF6F2E9)
private val Ember = Color(0xFFFF4D1C)
private val Slate600 = Color(0xFF5B6470)
private val Slate300 = Color(0xFFC9D1DE)
private val Slate100 = Color(0xFFEEF2F6)
private val Danger = Color(0xFFB3261E)
private val Success = Color(0xFF2E7D32)

val StatementColorScheme = androidx.compose.material3.ColorScheme(
    background = Paper,
    surface = Paper,
    onBackground = Ink,
    onSurface = Ink,
    primary = Ember,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Ember,
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Slate600,
    onSecondary = Color(0xFFFFFFFF),
    error = Danger,
    onError = Color(0xFFFFFFFF),
)

@Composable
fun StatementTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        dynamicDarkColorScheme(androidx.compose.ui.platform.LocalContext.current)
    } else {
        dynamicLightColorScheme(androidx.compose.ui.platform.LocalContext.current)
    }.copy(
        background = Paper,
        surface = Paper,
        onBackground = Ink,
        onSurface = Ink,
        primary = Ember,
        onPrimary = Color(0xFFFFFFFF),
        error = Danger,
        onError = Color(0xFFFFFFFF),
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
        LocalContentColor provides Ink,
        content = {
            androidx.compose.foundation.layout.Box(
                modifier = modifier.then(androidx.compose.foundation.background(Paper)),
                content = { content() },
            )
        },
    )
}

private val StatementTypography = androidx.compose.material3.Typography(
    labelSmall = androidx.compose.material3.TextStyle(
        fontSize = 11.sp, fontWeight = androidx.compose.ui.text.font.FontWeight(500),
        letterSpacing = 0.5.sp, color = Slate600,
    ),
    bodyLarge = androidx.compose.material3.TextStyle(
        fontSize = 15.sp, fontWeight = androidx.compose.ui.text.font.FontWeight(400),
        color = Ink,
    ),
    titleLarge = androidx.compose.material3.TextStyle(
        fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight(500),
        color = Ink, letterSpacing = -0.2.sp,
    ),
    displayLarge = androidx.compose.material3.TextStyle(
        fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight(700),
        color = Ink, letterSpacing = -1.sp,
    ),
    labelLarge = androidx.compose.material3.TextStyle(
        fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight(500),
        color = Ink,
    ),
)

private val StatementShapes = androidx.compose.material3.Shapes(
    small = androidx.compose.ui.graphics.shape.RoundedCornerShape(8.dp),
    medium = androidx.compose.ui.graphics.shape.RoundedCornerShape(12.dp),
    large = androidx.compose.ui.graphics.shape.RoundedCornerShape(16.dp),
)

fun Color.pressOverlay(): Color = when {
    this == Ember -> Color(0xFFFF4D1C).copy(alpha = 0.9f)
    else -> this
}

val SectionSpacing = 24.dp
val BlockSpacing = 16.dp
val TightSpacing = 8.dp
val MaxCardWidthDp = 600.dp
val TopBarHeight = 56.dp
