package id.dinzid.hutaorunner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import id.dinzid.hutaorunner.R
import id.dinzid.hutaorunner.data.ThemePreference

val SfProFontFamily = FontFamily(
    Font(R.font.sf_pro_regular, FontWeight.Normal),
    Font(R.font.sf_pro_medium, FontWeight.Medium),
    Font(R.font.sf_pro_semibold, FontWeight.SemiBold),
    Font(R.font.sf_pro_bold, FontWeight.Bold),
    Font(R.font.sf_pro_bold, FontWeight.ExtraBold),
    Font(R.font.sf_pro_bold, FontWeight.Black)
)

val SfProTypography = Typography(
    displayLarge = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp),
    headlineLarge = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp),
    headlineMedium = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleLarge = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 19.sp),
    titleMedium = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = SfProFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
)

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
    val tabBarBg: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassModalBg: Color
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
    tabBarBg = Color(0xDEFFFFFF),
    glassFillTop = Color(0xE8FFFFFF),
    glassFillBottom = Color(0xCCF0F2F8),
    glassModalBg = Color(0xF2F9F9FC)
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
    tabBarBg = Color(0xD91E1E22),
    glassFillTop = Color(0xCC303036),
    glassFillBottom = Color(0xBF1A1A1E),
    glassModalBg = Color(0xEB1E1E22)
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
            typography = SfProTypography,
            content = content
        )
    }
}
