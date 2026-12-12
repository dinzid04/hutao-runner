package id.dinzid.hutaorunner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import id.dinzid.hutaorunner.data.ThemePreference

data class IosColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val hairline: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val statusGreen: Color,
    val statusGreenBg: Color,
    val segmentTrack: Color,
    val segmentActive: Color,
    val secondaryBtnBg: Color,
    val errorBg: Color,
    val errorBorder: Color,
    val errorBtnBg: Color,
    val tabBarBg: Color
)

val LightIosColors = IosColors(
    isDark = false,
    canvas = Color(0xFFF2F2F7),
    surface = Color(0xFFFFFFFF),
    hairline = Color(0xFFD1D1D6),
    divider = Color(0xFFE5E5EA),
    textPrimary = Color(0xFF111113),
    textSecondary = Color(0xFF57575F),
    accent = Color(0xFFC4252B),
    accentSoft = Color(0xFFFDECEC),
    onAccent = Color(0xFFFFFFFF),
    statusGreen = Color(0xFF157347),
    statusGreenBg = Color(0xFFE6F4EC),
    segmentTrack = Color(0xFFE5E5EA),
    segmentActive = Color(0xFFFFFFFF),
    secondaryBtnBg = Color(0xFFF2F2F7),
    errorBg = Color(0xFFFFF5F5),
    errorBorder = Color(0xFFE5B4B6),
    errorBtnBg = Color(0xFFFDECEC),
    tabBarBg = Color(0xEBFFFFFF)
)

val DarkIosColors = IosColors(
    isDark = true,
    canvas = Color(0xFF000000),
    surface = Color(0xFF1C1C1E),
    hairline = Color(0xFF38383A),
    divider = Color(0xFF2C2C2E),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFFA1A1AA),
    accent = Color(0xFFFF6B6E),
    accentSoft = Color(0xFF3A1A1C),
    onAccent = Color(0xFFFFFFFF),
    statusGreen = Color(0xFF34D399),
    statusGreenBg = Color(0xFF123026),
    segmentTrack = Color(0xFF2C2C2E),
    segmentActive = Color(0xFF3A3A3C),
    secondaryBtnBg = Color(0xFF2C2C2E),
    errorBg = Color(0xFF2A1617),
    errorBorder = Color(0xFF6E2C30),
    errorBtnBg = Color(0xFF3B1D1F),
    tabBarBg = Color(0xEB1C1C1E)
)

val LocalIosColors = staticCompositionLocalOf { LightIosColors }

@Composable
fun HuTaoRunnerTheme(
    preference: ThemePreference,
    content: @Composable () -> Unit
) {
    val useDark = when (preference) {
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val iosColors = if (useDark) DarkIosColors else LightIosColors
    val m3Scheme = if (useDark) {
        darkColorScheme(
            primary = Color(0xFFC4252B),
            background = iosColors.canvas,
            surface = iosColors.surface,
            onBackground = iosColors.textPrimary,
            onSurface = iosColors.textPrimary
        )
    } else {
        lightColorScheme(
            primary = iosColors.accent,
            background = iosColors.canvas,
            surface = iosColors.surface,
            onBackground = iosColors.textPrimary,
            onSurface = iosColors.textPrimary
        )
    }

    CompositionLocalProvider(LocalIosColors provides iosColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content
        )
    }
}
