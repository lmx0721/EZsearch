package com.ezsearch.browser

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.ezsearch.browser.ui.theme.ThemeManager
import com.ezsearch.browser.ui.theme.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF5F6368),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8EAED),
    surface = Color.White,
    onSurface = Color(0xFF202124),
    surfaceVariant = Color(0xFFF1F3F4),
    background = Color(0xFFF8F9FA),
    onBackground = Color(0xFF202124),
    error = Color(0xFFEA4335),
    outline = Color(0xFFDADCE0)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF003D8B),
    primaryContainer = Color(0xFF004BA0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFFBDC1C6),
    onSecondary = Color(0xFF303134),
    secondaryContainer = Color(0xFF3C4043),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF303134),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE8EAED),
    error = Color(0xFFF28B82),
    outline = Color(0xFF5F6368)
)

private val OceanLightScheme = lightColorScheme(
    primary = Color(0xFF0077B6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCAF0F8),
    onPrimaryContainer = Color(0xFF001F33),
    secondary = Color(0xFF00B4D8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF90E0EF),
    surface = Color(0xFFF0F8FF),
    onSurface = Color(0xFF0D1B2A),
    surfaceVariant = Color(0xFFE0F0FF),
    background = Color(0xFFF5FAFF),
    onBackground = Color(0xFF0D1B2A),
    error = Color(0xFFE63946),
    outline = Color(0xFFA0C4D8)
)

private val OceanDarkScheme = darkColorScheme(
    primary = Color(0xFF48CAE4),
    onPrimary = Color(0xFF003049),
    primaryContainer = Color(0xFF0077B6),
    onPrimaryContainer = Color(0xFFCAF0F8),
    secondary = Color(0xFF90E0EF),
    onSecondary = Color(0xFF003049),
    secondaryContainer = Color(0xFF0077B6),
    surface = Color(0xFF0D1B2A),
    onSurface = Color(0xFFE0F0FF),
    surfaceVariant = Color(0xFF1B2838),
    background = Color(0xFF070D14),
    onBackground = Color(0xFFE0F0FF),
    error = Color(0xFFFF6B6B),
    outline = Color(0xFF2D4A62)
)

private val ForestLightScheme = lightColorScheme(
    primary = Color(0xFF2D6A4F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F3DC),
    onPrimaryContainer = Color(0xFF002010),
    secondary = Color(0xFF40916C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB7E4C7),
    surface = Color(0xFFF6FFF8),
    onSurface = Color(0xFF0D1B0A),
    surfaceVariant = Color(0xFFE4F5E8),
    background = Color(0xFFFAFFFB),
    onBackground = Color(0xFF0D1B0A),
    error = Color(0xFFD32F2F),
    outline = Color(0xFFA0C8A8)
)

private val ForestDarkScheme = darkColorScheme(
    primary = Color(0xFF52B788),
    onPrimary = Color(0xFF003820),
    primaryContainer = Color(0xFF1B4332),
    onPrimaryContainer = Color(0xFFD8F3DC),
    secondary = Color(0xFF74C69D),
    onSecondary = Color(0xFF003820),
    secondaryContainer = Color(0xFF2D6A4F),
    surface = Color(0xFF0D1B0A),
    onSurface = Color(0xFFE4F5E8),
    surfaceVariant = Color(0xFF1B3A1A),
    background = Color(0xFF060D05),
    onBackground = Color(0xFFE4F5E8),
    error = Color(0xFFFF6B6B),
    outline = Color(0xFF3A5A3A)
)

private val SunsetLightScheme = lightColorScheme(
    primary = Color(0xFFE07C24),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0C8),
    onPrimaryContainer = Color(0xFF331C00),
    secondary = Color(0xFFF4A261),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDCC8),
    surface = Color(0xFFFFFBF7),
    onSurface = Color(0xFF1A0D00),
    surfaceVariant = Color(0xFFFFF0E8),
    background = Color(0xFFFFFDFA),
    onBackground = Color(0xFF1A0D00),
    error = Color(0xFFE76F51),
    outline = Color(0xFFD4B896)
)

private val SunsetDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB067),
    onPrimary = Color(0xFF4A2800),
    primaryContainer = Color(0xFFB85D10),
    onPrimaryContainer = Color(0xFFFFE0C8),
    secondary = Color(0xFFFFB88C),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFFCC7A3C),
    surface = Color(0xFF1A0D00),
    onSurface = Color(0xFFFFF0E8),
    surfaceVariant = Color(0xFF2E1C0A),
    background = Color(0xFF0F0700),
    onBackground = Color(0xFFFFF0E8),
    error = Color(0xFFFF8A65),
    outline = Color(0xFF5A4030)
)

// Midnight Purple
private val MidnightLightScheme = lightColorScheme(
    primary = Color(0xFF6750A4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEADDFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondary = Color(0xFF625B71),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8DEF8),
    surface = Color(0xFFFFFBFE),
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFF3EDF7),
    background = Color(0xFFFDF8FF),
    onBackground = Color(0xFF1C1B1F),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFF7A757F)
)

private val MidnightDarkScheme = darkColorScheme(
    primary = Color(0xFFCFBCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = Color(0xFFCCC2DC),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    surface = Color(0xFF141218),
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = Color(0xFF49454F),
    background = Color(0xFF0E0B12),
    onBackground = Color(0xFFE6E1E5),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF938F99)
)

// Rose Gold
private val RoseLightScheme = lightColorScheme(
    primary = Color(0xFFB8405E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E2),
    onPrimaryContainer = Color(0xFF3F001C),
    secondary = Color(0xFF74565F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E2),
    surface = Color(0xFFFFFBFF),
    onSurface = Color(0xFF201A1B),
    surfaceVariant = Color(0xFFF3DDD9),
    background = Color(0xFFFFF8F7),
    onBackground = Color(0xFF201A1B),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFF857371)
)

private val RoseDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB1C5),
    onPrimary = Color(0xFF670831),
    primaryContainer = Color(0xFF902346),
    onPrimaryContainer = Color(0xFFFFD9E2),
    secondary = Color(0xFFE3BDC6),
    onSecondary = Color(0xFF422931),
    secondaryContainer = Color(0xFF5B3F47),
    surface = Color(0xFF1C1214),
    onSurface = Color(0xFFECE0E1),
    surfaceVariant = Color(0xFF524345),
    background = Color(0xFF130A0C),
    onBackground = Color(0xFFECE0E1),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFFA08C8B)
)

// Mint Green
private val MintLightScheme = lightColorScheme(
    primary = Color(0xFF006A56),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF9BF2D6),
    onPrimaryContainer = Color(0xFF002118),
    secondary = Color(0xFF4C6359),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFE9DB),
    surface = Color(0xFFF7FCF8),
    onSurface = Color(0xFF171D1A),
    surfaceVariant = Color(0xFFDBE5DF),
    background = Color(0xFFF2FBF5),
    onBackground = Color(0xFF171D1A),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFF707973)
)

private val MintDarkScheme = darkColorScheme(
    primary = Color(0xFF80D5BB),
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF00513F),
    onPrimaryContainer = Color(0xFF9BF2D6),
    secondary = Color(0xFFB3CCC0),
    onSecondary = Color(0xFF1F352D),
    secondaryContainer = Color(0xFF354B42),
    surface = Color(0xFF111513),
    onSurface = Color(0xFFDFE4E0),
    surfaceVariant = Color(0xFF404943),
    background = Color(0xFF0A0F0C),
    onBackground = Color(0xFFDFE4E0),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF89938C)
)

// Lavender
private val LavenderLightScheme = lightColorScheme(
    primary = Color(0xFF7B52AB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF2DAFF),
    onPrimaryContainer = Color(0xFF2C0056),
    secondary = Color(0xFF665A74),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECDDFC),
    surface = Color(0xFFFEF7FF),
    onSurface = Color(0xFF1D1B20),
    surfaceVariant = Color(0xFFE9DFF0),
    background = Color(0xFFFDF7FF),
    onBackground = Color(0xFF1D1B20),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFF7A757F)
)

private val LavenderDarkScheme = darkColorScheme(
    primary = Color(0xFFDDB9FF),
    onPrimary = Color(0xFF4A1D77),
    primaryContainer = Color(0xFF62398F),
    onPrimaryContainer = Color(0xFFF2DAFF),
    secondary = Color(0xFFD0C1E0),
    onSecondary = Color(0xFF372C45),
    secondaryContainer = Color(0xFF4E425C),
    surface = Color(0xFF151318),
    onSurface = Color(0xFFE7E1E8),
    surfaceVariant = Color(0xFF49454E),
    background = Color(0xFF0E0C14),
    onBackground = Color(0xFFE7E1E8),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF938F99)
)

// Sky Blue
private val SkyLightScheme = lightColorScheme(
    primary = Color(0xFF00659C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0E4FF),
    onPrimaryContainer = Color(0xFF001D33),
    secondary = Color(0xFF50606E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E5F6),
    surface = Color(0xFFF8FCFF),
    onSurface = Color(0xFF181C20),
    surfaceVariant = Color(0xFFDFE2EB),
    background = Color(0xFFF0F7FF),
    onBackground = Color(0xFF181C20),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFF73777F)
)

private val SkyDarkScheme = darkColorScheme(
    primary = Color(0xFF9ACAFF),
    onPrimary = Color(0xFF003354),
    primaryContainer = Color(0xFF004B77),
    onPrimaryContainer = Color(0xFFD0E4FF),
    secondary = Color(0xFFB7C9DA),
    onSecondary = Color(0xFF22323F),
    secondaryContainer = Color(0xFF384956),
    surface = Color(0xFF101418),
    onSurface = Color(0xFFE2E2E8),
    surfaceVariant = Color(0xFF43474E),
    background = Color(0xFF090C10),
    onBackground = Color(0xFFE2E2E8),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF8D9199)
)

// Amber Gold
private val AmberLightScheme = lightColorScheme(
    primary = Color(0xFF8D5000),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDCC3),
    onPrimaryContainer = Color(0xFF2D1500),
    secondary = Color(0xFF725539),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFED9B5),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF201B15),
    surfaceVariant = Color(0xFFF2DFD1),
    background = Color(0xFFFFFBF9),
    onBackground = Color(0xFF201B15),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFF807060)
)

private val AmberDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB86F),
    onPrimary = Color(0xFF4B2800),
    primaryContainer = Color(0xFF6C3B00),
    onPrimaryContainer = Color(0xFFFFDCC3),
    secondary = Color(0xFFE1BD9B),
    onSecondary = Color(0xFF402810),
    secondaryContainer = Color(0xFF593D24),
    surface = Color(0xFF18120D),
    onSurface = Color(0xFFEFE1D6),
    surfaceVariant = Color(0xFF51453A),
    background = Color(0xFF100A06),
    onBackground = Color(0xFFEFE1D6),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF8C7A68)
)

@Composable
fun EZsearchTheme(
    themeManager: ThemeManager,
    textZoom: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val darkTheme = isSystemInDarkTheme()
    val context = LocalContext.current

    val colorScheme = when (themeManager.themeMode) {
        ThemeMode.LIGHT -> LightColorScheme
        ThemeMode.DARK -> DarkColorScheme
        ThemeMode.SYSTEM -> if (darkTheme) DarkColorScheme else LightColorScheme
        ThemeMode.OCEAN -> if (darkTheme) OceanDarkScheme else OceanLightScheme
        ThemeMode.FOREST -> if (darkTheme) ForestDarkScheme else ForestLightScheme
        ThemeMode.SUNSET -> if (darkTheme) SunsetDarkScheme else SunsetLightScheme
        ThemeMode.MIDNIGHT -> if (darkTheme) MidnightDarkScheme else MidnightLightScheme
        ThemeMode.ROSE -> if (darkTheme) RoseDarkScheme else RoseLightScheme
        ThemeMode.MINT -> if (darkTheme) MintDarkScheme else MintLightScheme
        ThemeMode.LAVENDER -> if (darkTheme) LavenderDarkScheme else LavenderLightScheme
        ThemeMode.SKY -> if (darkTheme) SkyDarkScheme else SkyLightScheme
        ThemeMode.AMBER -> if (darkTheme) AmberDarkScheme else AmberLightScheme
        ThemeMode.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) {
                    dynamicDarkColorScheme(context)
                } else {
                    dynamicLightColorScheme(context)
                }
            } else {
                if (darkTheme) DarkColorScheme else LightColorScheme
            }
        }
    }

    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, textZoom)) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
