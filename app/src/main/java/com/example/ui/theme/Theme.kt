package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val IkarusLightColorScheme = lightColorScheme(
    primary = IkarusOrange,
    onPrimary = Color.White,
    primaryContainer = IkarusOrangeSoft,
    onPrimaryContainer = IkarusOrangePressed,
    secondary = IkarusNavy,
    onSecondary = Color.White,
    secondaryContainer = IkarusSegmentedBg,
    onSecondaryContainer = IkarusInk,
    tertiary = IkarusOrangeWarm,
    onTertiary = Color.White,
    background = IkarusCream,
    onBackground = IkarusInk,
    surface = IkarusCardWhite,
    onSurface = IkarusInk,
    surfaceVariant = IkarusWarmTint,
    onSurfaceVariant = IkarusSlate,
    outline = IkarusBorder,
    outlineVariant = IkarusSegmentedBg,
    error = IkarusDanger,
    onError = Color.White,
    errorContainer = IkarusDangerSoft,
    onErrorContainer = IkarusDanger
)

val IkarusShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun IkarusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IkarusLightColorScheme,
        typography = IkarusTypography,
        shapes = IkarusShapes,
        content = content
    )
}
