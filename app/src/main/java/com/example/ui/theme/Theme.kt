package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NexoraDarkColorScheme = darkColorScheme(
    primary = NexoraCyan,
    onPrimary = NexoraSpaceBg,
    primaryContainer = NexoraBlueDeep,
    onPrimaryContainer = NexoraCyanSoft,
    secondary = NexoraBlue,
    onSecondary = NexoraTextPrimary,
    secondaryContainer = NexoraSurfaceElevated,
    onSecondaryContainer = NexoraTextPrimary,
    tertiary = NexoraOnlineGreen,
    background = NexoraSpaceBg,
    onBackground = NexoraTextPrimary,
    surface = NexoraSurface,
    onSurface = NexoraTextPrimary,
    surfaceVariant = NexoraSurfaceElevated,
    onSurfaceVariant = NexoraTextSecondary,
    outline = NexoraSurfaceBorder,
    error = NexoraAlertRed,
    onError = NexoraTextPrimary
)

private val NexoraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun NexoraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NexoraDarkColorScheme,
        typography = NexoraTypography,
        shapes = NexoraShapes,
        content = content
    )
}
