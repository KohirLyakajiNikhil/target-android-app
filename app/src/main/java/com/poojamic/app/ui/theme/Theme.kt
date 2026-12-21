package com.poojamic.app.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.poojamic.app.data.ThemePreference

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val Saffron = Color(0xFFFFB15C)
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val DeepSaffron = Color(0xFFB84A12)
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val TempleGold = Color(0xFFF6D790)
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val NightBackground = Color(0xFF140E17)
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val NightSurface = Color(0xFF140E17)
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val NightSurfaceRaised = Color(0xFF2D202C)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val DarkColors = darkColorScheme(
    primary = Saffron,
    onPrimary = Color(0xFF3A1B05),
    primaryContainer = Color(0xFF603118),
    onPrimaryContainer = Color(0xFFFFE2C3),
    secondary = TempleGold,
    onSecondary = Color(0xFF3D2D0D),
    secondaryContainer = Color(0xFF514324),
    onSecondaryContainer = Color(0xFFFFEFC2),
    tertiary = Color(0xFFF2A3A9),
    onTertiary = Color(0xFF48151C),
    background = NightBackground,
    onBackground = Color(0xFFF7EDF2),
    surface = NightSurface,
    onSurface = Color(0xFFF7EDF2),
    surfaceVariant = NightSurfaceRaised,
    onSurfaceVariant = Color(0xFFCDBBC7),
    outline = Color(0xFF806C79),
    outlineVariant = Color(0xFF493944),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    inverseSurface = Color(0xFFF7EDF2),
    inverseOnSurface = Color(0xFF140E17),
    inversePrimary = DeepSaffron,
    scrim = Color.Black
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val LightColors = lightColorScheme(
    primary = DeepSaffron,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDFC8),
    onPrimaryContainer = Color(0xFF4B1D00),
    secondary = Color(0xFF765B16),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEBB9),
    onSecondaryContainer = Color(0xFF3D2D00),
    tertiary = Color(0xFF9B3E4B),
    onTertiary = Color.White,
    background = Color(0xFFFFF9F3),
    onBackground = Color(0xFF251A21),
    surface = Color(0xFFFFFCFA),
    onSurface = Color(0xFF251A21),
    surfaceVariant = Color(0xFFF4E7ED),
    onSurfaceVariant = Color(0xFF6E5C66),
    outline = Color(0xFF8E7A84),
    outlineVariant = Color(0xFFDCCDD5),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    inverseSurface = Color(0xFF140E17),
    inverseOnSurface = Color(0xFFF7EDF2),
    inversePrimary = Saffron,
    scrim = Color.Black
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
private val PoojaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = -0.25.sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

/**
 * Get the appropriate color scheme for the app, with dynamic color fallback on Android 12+
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun appColorScheme(context: Context, preference: ThemePreference): androidx.compose.material3.ColorScheme {
    val dark = when (preference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    // Try dynamic colors first on Android 12+ (API 31+)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return try {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } catch (e: Exception) {
            if (dark) DarkColors else LightColors
        }
    } else {
        return if (dark) DarkColors else LightColors
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PoojaMicTheme(
    context: Context,
    preference: ThemePreference,
    content: @Composable () -> Unit
) {
    val colorScheme = appColorScheme(context, preference)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PoojaTypography,
        content = content
    )
}