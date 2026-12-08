package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GeoShiftSemanticColors(
    val idleDot: Color,
    val idleContainer: Color,
    val idleOnContainer: Color,
    val teleportedDot: Color,
    val teleportedContainer: Color,
    val teleportedOnContainer: Color,
    val lockedDot: Color,
    val lockedContainer: Color,
    val lockedOnContainer: Color,
    val warningAccent: Color,
    val warningContainer: Color,
    val warningOnContainer: Color,
    val stopAccent: Color,
    val stopContainer: Color,
    val stopOnContainer: Color,
)

private val DarkSemanticColors = GeoShiftSemanticColors(
    idleDot = SlateIdle,
    idleContainer = SlateIdleContainerDark,
    idleOnContainer = SlateIdleOnContainerDark,
    teleportedDot = EmeraldSignal,
    teleportedContainer = EmeraldContainerDark,
    teleportedOnContainer = EmeraldOnContainerDark,
    lockedDot = CobaltBright,
    lockedContainer = CobaltContainerDark,
    lockedOnContainer = CobaltOnContainerDark,
    warningAccent = AmberWarning,
    warningContainer = AmberContainerDark,
    warningOnContainer = AmberOnContainerDark,
    stopAccent = CrimsonStop,
    stopContainer = CrimsonContainerDark,
    stopOnContainer = CrimsonOnContainerDark,
)

private val LightSemanticColors = GeoShiftSemanticColors(
    idleDot = SlateIdle,
    idleContainer = SlateIdleContainerLight,
    idleOnContainer = SlateIdleOnContainerLight,
    teleportedDot = EmeraldDeep,
    teleportedContainer = EmeraldContainerLight,
    teleportedOnContainer = EmeraldOnContainerLight,
    lockedDot = CobaltLock,
    lockedContainer = CobaltContainerLight,
    lockedOnContainer = CobaltOnContainerLight,
    warningAccent = AmberWarning,
    warningContainer = AmberContainerLight,
    warningOnContainer = AmberOnContainerLight,
    stopAccent = CrimsonStop,
    stopContainer = CrimsonContainerLight,
    stopOnContainer = CrimsonOnContainerLight,
)

val LocalGeoShiftColors = staticCompositionLocalOf { DarkSemanticColors }

private val GeoShiftDarkColorScheme = darkColorScheme(
    primary = EmeraldSignal,
    onPrimary = Color(0xFF022C22),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldOnContainerDark,
    secondary = CobaltBright,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = CobaltContainerDark,
    onSecondaryContainer = CobaltOnContainerDark,
    tertiary = AmberWarning,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1F2D3B),
    error = CrimsonStop,
    onError = Color(0xFFFFFFFF),
    errorContainer = CrimsonContainerDark,
    onErrorContainer = CrimsonOnContainerDark,
)

private val GeoShiftLightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldOnContainerLight,
    secondary = CobaltLock,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = CobaltContainerLight,
    onSecondaryContainer = CobaltOnContainerLight,
    tertiary = AmberWarning,
    background = AlabasterBg,
    onBackground = AlabasterTextPrimary,
    surface = AlabasterSurface,
    onSurface = AlabasterTextPrimary,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = AlabasterTextSecondary,
    surfaceContainerLowest = AlabasterSurface,
    surfaceContainerLow = AlabasterBg,
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceHighest,
    outline = AlabasterOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = CrimsonStop,
    onError = Color(0xFFFFFFFF),
    errorContainer = CrimsonContainerLight,
    onErrorContainer = CrimsonOnContainerLight,
)

@Composable
fun GeoShiftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) GeoShiftDarkColorScheme else GeoShiftLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalGeoShiftColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
