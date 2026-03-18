package daw.cloudns.be.zhome.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = GreenPrimary,
    onPrimary = Color.White,
    primaryContainer = GreenSecondary,
    onPrimaryContainer = Color.Black,
    secondary = GreenAccent,
    onSecondary = Color.Black,
    secondaryContainer = GreenSecondary,
    onSecondaryContainer = Color.Black,
    tertiary = DarkBlueAccent,
    onTertiary = Color.White,
    tertiaryContainer = DarkBlueSecondary,
    onTertiaryContainer = Color.White,
    error = Color(0xFFCF6679),
    onError = Color.Black,
    errorContainer = Color(0xFFB00020),
    onErrorContainer = Color.White,
    background = DarkBluePrimary,
    onBackground = Color.White,
    surface = DarkBlueSecondary,
    onSurface = Color.White,
    surfaceVariant = DarkBlueAccent,
    onSurfaceVariant = Color.White,
    outline = GreenAccent
)

private val LightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = Color.White,
    primaryContainer = GreenAccent,
    onPrimaryContainer = Color.Black,
    secondary = GreenSecondary,
    onSecondary = Color.White,
    secondaryContainer = GreenAccent,
    onSecondaryContainer = Color.Black,
    tertiary = DarkBlueSecondary,
    onTertiary = Color.White,
    tertiaryContainer = DarkBlueAccent,
    onTertiaryContainer = Color.Black,
    error = Color(0xFFB00020),
    onError = Color.White,
    errorContainer = Color(0xFFCF6679),
    onErrorContainer = Color.Black,
    background = Color(0xFFE3F2FD),
    onBackground = DarkBluePrimary,
    surface = Color(0xFFBBDEFB),
    onSurface = DarkBluePrimary,
    surfaceVariant = Color(0xFF90CAF9),
    onSurfaceVariant = DarkBlueSecondary,
    outline = GreenPrimary
)

@Composable
fun ZhomeTheme(
    darkTheme: Boolean = true, // Default to dark theme for polished look
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // Disable dynamic color to use custom scheme
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}