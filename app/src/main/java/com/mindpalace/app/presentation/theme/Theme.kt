package com.mindpalace.app.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Light theme colors
private val LightColors = lightColorScheme(
    primary = Color(0xFF2C2C2C),        // Primary - Dark Gray
    secondary = Color(0xFF655560),      // Secondary - Muted Purple
    background = Color(0xFFFCF7FF),     // Background - Soft White
    surface = Color(0xFFF5F5F5),        // Surface - Very Light Gray
    onPrimary = Color(0xFFFCF7FF),      // Text on primary
    onSecondary = Color(0xFFF2EFF2),    // Text on secondary
    tertiary = Color(0xFFA4969B),       // Accent - Soft Purple
    outline = Color(0xFFD3D3D3),        // borders - Muted Gray
    outlineVariant = Color(0xFFC4CAD0), // disabled - Faded Gray
    // Text. Softer text still has to be readable on background and surface.
    onBackground = Color(0xFF2C2C2C),
    onSurface = Color(0xFF2C2C2C),
    onSurfaceVariant = Color(0xFF574F56),
    onTertiary = Color(0xFF2C2C2C),
    // Tinted areas, such as chips and floating buttons
    primaryContainer = Color(0xFFE9DFE7),
    onPrimaryContainer = Color(0xFF2C2C2C),
    secondaryContainer = Color(0xFFE9DFE7),
    onSecondaryContainer = Color(0xFF2C2C2C),
    tertiaryContainer = Color(0xFFEFE7EC),
    onTertiaryContainer = Color(0xFF2C2C2C),
    // Panels, from flat to raised: cards, menus, sheets and dialogs
    surfaceVariant = Color(0xFFEDE7EB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F5F9),
    surfaceContainer = Color(0xFFF5F1F5),
    surfaceContainerHigh = Color(0xFFF1ECF0),
    surfaceContainerHighest = Color(0xFFEDE7EB),
    surfaceBright = Color(0xFFFCF7FF),
    surfaceDim = Color(0xFFDDD6DB),
    // Messages over the app, in the plum of the ground of Home in both themes
    inverseSurface = Color(0xFF4C3F48),
    inverseOnSurface = Color(0xFFFCF7FF),
    inversePrimary = Color(0xFFF0D9E6),
    // Errors
    error = Color(0xFFA8323A),
    onError = Color(0xFFFCF7FF),
    errorContainer = Color(0xFFF6DEDF),
    onErrorContainer = Color(0xFF5C151B),
)

// Dark theme colors
private val DarkColors = darkColorScheme(
    primary = Color(0xFFFCF7FF),        // Light Text for buttons (inverse of Light Primary)
    secondary = Color(0xFFD1C6CE),      // Muted Lavender-ish for secondary actions
    background = Color(0xFF1A1A1A),     // Very dark background for app
    surface = Color(0xFF2C2C2C),        // Cards & panels (Dark Gray)
    onPrimary = Color(0xFF2C2C2C),
    onSecondary = Color(0xFF3A3A3A),    // Dark text on lighter secondary buttons
    tertiary = Color(0xFFB9A9B0),       // Softer version of accent for dark mode
    outline = Color(0xFF4D4D4D),        // Dark muted gray for borders
    outlineVariant = Color(0xFF5E5E5E), // Slightly brighter for disabled state
    onBackground = Color(0xFFFCF7FF),
    onSurface = Color(0xFFFCF7FF),
    onSurfaceVariant = Color(0xFFCBC1C8),
    onTertiary = Color(0xFF2C2C2C),
    primaryContainer = Color(0xFF40383E),
    onPrimaryContainer = Color(0xFFFCF7FF),
    secondaryContainer = Color(0xFF40383E),
    onSecondaryContainer = Color(0xFFFCF7FF),
    tertiaryContainer = Color(0xFF383137),
    onTertiaryContainer = Color(0xFFFCF7FF),
    surfaceVariant = Color(0xFF383337),
    surfaceContainerLowest = Color(0xFF141414),
    surfaceContainerLow = Color(0xFF222022),
    surfaceContainer = Color(0xFF282528),
    surfaceContainerHigh = Color(0xFF302C2F),
    surfaceContainerHighest = Color(0xFF383337),
    surfaceBright = Color(0xFF423C41),
    surfaceDim = Color(0xFF1A1A1A),
    inverseSurface = Color(0xFF564A53),
    inverseOnSurface = Color(0xFFFCF7FF),
    inversePrimary = Color(0xFFF0D9E6),
    error = Color(0xFFF2A7AC),
    onError = Color(0xFF4A1015),
    errorContainer = Color(0xFF6B2429),
    onErrorContainer = Color(0xFFF9DCDE),
)

/**
 * The plum top of Search, Blogs and Profile, the hill at the end of it, and shelves on the page. Text on
 * the ground is [OnGround].
 */
class Ground(val color: Color, val hill: Color, val shelf: Color)

private val LightGround = Ground(color = Color(0xFF4C3F48), hill = Color(0xFF5D4F59), shelf = Color(0xFF4C3F48))
private val DarkGround = Ground(color = Color(0xFF443841), hill = Color(0xFF574A53), shelf = Color(0xFF574A53))

val ColorScheme.ground: Ground
    get() = if (background.luminance() > 0.5f) LightGround else DarkGround

/** The page and ground of the light or dark theme, to show one while the other is in use. */
fun themeSample(dark: Boolean): Pair<Color, Ground> =
    if (dark) DarkColors.background to DarkGround else LightColors.background to LightGround

// The fragment page is dark in both themes. In the light theme it has the colour of the ground of
// Home at night.
private val PageColors = DarkColors.copy(
    background = Color(0xFF2B2429),
    surface = Color(0xFF372F35),
    surfaceVariant = Color(0xFF453B42),
    surfaceContainerLowest = Color(0xFF231D21),
    surfaceContainerLow = Color(0xFF322A30),
    surfaceContainer = Color(0xFF382F35),
    surfaceContainerHigh = Color(0xFF40363D),
    surfaceContainerHighest = Color(0xFF493F46),
    surfaceBright = Color(0xFF52474F),
    surfaceDim = Color(0xFF2B2429),
    outline = Color(0xFF62565E),
    outlineVariant = Color(0xFF71646D),
)

/** For writing a fragment: a dark page, whatever the theme of the phone. */
@Composable
fun FragmentPageTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else PageColors,
        typography = Typography,
        content = content
    )
}

@Composable
fun MindPalaceTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (useDarkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        content = content
    )
}
