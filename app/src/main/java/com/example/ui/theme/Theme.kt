package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorTokenHighest = androidx.compose.ui.graphics.Color(0xFF18315F)
private val ColorTokenOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF13274B)

private val JarvisDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = JarvisObsidian,
    primaryContainer = ElectricBlueDeep,
    onPrimaryContainer = JarvisTextPrimary,
    secondary = LuminousCyan,
    onSecondary = JarvisObsidian,
    secondaryContainer = JarvisNavyElevated,
    onSecondaryContainer = SoftCyanGlow,
    tertiary = PulseBlue,
    onTertiary = JarvisObsidian,
    tertiaryContainer = JarvisNavyPanel,
    onTertiaryContainer = JarvisTextPrimary,
    background = JarvisObsidian,
    onBackground = JarvisTextPrimary,
    surface = JarvisDeepNavy,
    onSurface = JarvisTextPrimary,
    surfaceVariant = JarvisNavyPanel,
    onSurfaceVariant = JarvisTextSecondary,
    surfaceContainerLowest = JarvisObsidian,
    surfaceContainerLow = JarvisDeepNavy,
    surfaceContainer = JarvisNavyPanel,
    surfaceContainerHigh = JarvisNavyElevated,
    surfaceContainerHighest = ColorTokenHighest,
    outline = JarvisSurfaceBorder,
    outlineVariant = ColorTokenOutlineSubtle,
    error = JarvisError,
    onError = JarvisObsidian,
    errorContainer = JarvisErrorContainer,
    onErrorContainer = JarvisError
)

val JarvisShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun JarvisAiTheme(
    highContrastGlow: Boolean = true,
    content: @Composable () -> Unit
) {
    val scheme = if (highContrastGlow) {
        JarvisDarkColorScheme
    } else {
        JarvisDarkColorScheme.copy(
            background = JarvisDeepNavy,
            surface = JarvisNavyPanel
        )
    }

    MaterialTheme(
        colorScheme = scheme,
        typography = JarvisTypography,
        shapes = JarvisShapes,
        content = content
    )
}
