package be.profy.emom.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColors =
    darkColorScheme(
        primary = EmomPrimaryLight,
        onPrimary = EmomOnPrimary,
        secondary = EmomSecondary,
        onSecondary = EmomOnPrimary,
        tertiary = EmomSpecial,
        onTertiary = EmomOnSpecial,
        background = EmomBackground,
        surface = EmomSurface,
    )

@Composable
fun EmomTimerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = Typography,
        content = content,
    )
}
