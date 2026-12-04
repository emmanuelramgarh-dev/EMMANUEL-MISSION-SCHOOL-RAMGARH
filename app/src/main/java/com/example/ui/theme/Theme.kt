package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = ScholarlyGoldBright,
    onPrimary = AcademicNavyDeep,
    primaryContainer = AcademicNavyContainer,
    onPrimaryContainer = AcademicNavyTint,
    secondary = ScholarlyGold,
    onSecondary = AcademicNavyDeep,
    secondaryContainer = ScholarlyGoldContainer,
    onSecondaryContainer = ScholarlyGoldSoft,
    background = MidnightSurface,
    onBackground = SoftIvoryText,
    surface = MidnightSurface,
    onSurface = SoftIvoryText,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = MutedIvoryText,
    outline = Color(0xFF2D466B),
    error = CrimsonErrorLight,
    onError = Color(0xFF601410),
    errorContainer = CrimsonContainerDark,
    onErrorContainer = CrimsonContainer
)

private val LightColorScheme = lightColorScheme(
    primary = AcademicNavy,
    onPrimary = Color.White,
    primaryContainer = AcademicNavyTint,
    onPrimaryContainer = AcademicNavyDeep,
    secondary = ScholarlyGold,
    onSecondary = AcademicNavyDeep,
    secondaryContainer = ScholarlyGoldSoft,
    onSecondaryContainer = ScholarlyGoldContainer,
    background = WarmIvory,
    onBackground = SlateInk,
    surface = WarmIvory,
    onSurface = SlateInk,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = MutedSlate,
    outline = SubtleRule,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF410E0B)
)

private val AcademicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun EmmanuelPortalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AcademicShapes,
        content = content
    )
}
