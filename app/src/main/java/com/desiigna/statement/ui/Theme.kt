package com.desiigna.statement.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF141311)
private val Paper = Color(0xFFF6F2E9)
private val Ember = Color(0xFFFF4D1C)
private val Slate600 = Color(0xFF5B6470)
private val Danger = Color(0xFFB3261E)

@Composable
fun StatementTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = Ember,
            onPrimary = Color.White,
            background = Paper,
            onBackground = Ink,
            surface = Paper,
            onSurface = Ink,
            error = Danger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = Ember,
            onPrimary = Color.White,
            background = Paper,
            onBackground = Ink,
            surface = Paper,
            onSurface = Ink,
            error = Danger,
            onError = Color.White,
        )
    }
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
            Box(
                modifier = modifier.then(Modifier.background(Paper)),
                contentAlignment = Alignment.TopStart,
            ) { content() }
        },
    )
}

private val StatementTypography = Typography(
    labelSmall = TextStyle(
        fontSize = 11.sp, fontWeight = FontWeight(500),
        letterSpacing = 0.5.sp, color = Slate600,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp, fontWeight = FontWeight(400),
        color = Ink,
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp, fontWeight = FontWeight(500),
        color = Ink, letterSpacing = (-0.2).sp,
    ),
    displayLarge = TextStyle(
        fontSize = 28.sp, fontWeight = FontWeight(700),
        color = Ink, letterSpacing = (-1).sp,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp, fontWeight = FontWeight(500),
        color = Ink,
    ),
)

private val StatementShapes = androidx.compose.material3.Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

val SectionSpacing = 24.dp
val BlockSpacing = 16.dp
val TightSpacing = 8.dp
val MaxCardWidthDp = 600.dp
val TopBarHeight = 56.dp
