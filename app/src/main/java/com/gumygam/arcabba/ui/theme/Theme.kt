package com.gumygam.arcabba.ui.theme

import com.gumygam.arcabba.R
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The 10 official ARC colours. Kept exact in both themes: colour carries meaning. */
val ArcPalette = listOf(
    Color(0xFF000000), // 0 black
    Color(0xFF0074D9), // 1 blue
    Color(0xFFFF4136), // 2 red
    Color(0xFF2ECC40), // 3 green
    Color(0xFFFFDC00), // 4 yellow
    Color(0xFFAAAAAA), // 5 grey
    Color(0xFFF012BE), // 6 magenta
    Color(0xFFFF851B), // 7 orange
    Color(0xFF7FDBFF), // 8 sky
    Color(0xFF870C25), // 9 maroon
)


enum class ThemeMode { SYSTEM, DARK, LIGHT }

@Immutable
data class ArcExtras(
    val gridLine: Color,
    val gridFrame: Color,
    val success: Color,
    val danger: Color,
    val star: Color,
    val locked: Color,
)

val LocalArcExtras = staticCompositionLocalOf {
    ArcExtras(Color.DarkGray, Color.Gray, Color.Green, Color.Red, Color.Yellow, Color.Gray)
}

private val Dark = darkColorScheme(
    primary = Color(0xFFFFDC00),
    onPrimary = Color(0xFF14130A),
    secondary = Color(0xFF7FDBFF),
    onSecondary = Color(0xFF06222C),
    secondaryContainer = Color(0xFF3B3514),
    onSecondaryContainer = Color(0xFFFFDC00),
    background = Color(0xFF0E0F13),
    onBackground = Color(0xFFECEEF3),
    surface = Color(0xFF16181F),
    onSurface = Color(0xFFECEEF3),
    surfaceVariant = Color(0xFF1F222B),
    onSurfaceVariant = Color(0xFF9EA3B0),
    outline = Color(0xFF353946),
    outlineVariant = Color(0xFF262932),
    error = Color(0xFFFF4136),
)

private val Light = lightColorScheme(
    primary = Color(0xFF1F2430),
    onPrimary = Color(0xFFFFDC00),
    secondary = Color(0xFF0074D9),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEC8A),
    onSecondaryContainer = Color(0xFF1F2430),
    background = Color(0xFFF5F3EE),
    onBackground = Color(0xFF16181F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16181F),
    surfaceVariant = Color(0xFFEAE7E0),
    onSurfaceVariant = Color(0xFF5B5F6B),
    outline = Color(0xFFCFCBC2),
    outlineVariant = Color(0xFFE2DED6),
    error = Color(0xFFD7261B),
)

/** Rubik (SIL OFL 1.1): one variable font with Latin and Hebrew, so both languages share a look. */
val Rubik = FontFamily(
    Font(R.font.rubik, FontWeight.Normal), Font(R.font.rubik, FontWeight.Medium),
    Font(R.font.rubik, FontWeight.SemiBold), Font(R.font.rubik, FontWeight.Bold),
)

private val ArcTypography: Typography = Typography().let { t ->
    fun TextStyle.r(weight: FontWeight? = null) = copy(fontFamily = Rubik, fontWeight = weight ?: fontWeight)
    Typography(
        displayLarge = t.displayLarge.r(), displayMedium = t.displayMedium.r(),
        displaySmall = t.displaySmall.r(FontWeight.Bold).copy(fontSize = 32.sp),
        headlineLarge = t.headlineLarge.r(), headlineMedium = t.headlineMedium.r(),
        headlineSmall = t.headlineSmall.r(FontWeight.Bold).copy(fontSize = 22.sp),
        titleLarge = t.titleLarge.r(FontWeight.SemiBold), titleMedium = t.titleMedium.r(FontWeight.SemiBold), titleSmall = t.titleSmall.r(),
        bodyLarge = t.bodyLarge.r(), bodyMedium = t.bodyMedium.r(), bodySmall = t.bodySmall.r(),
        labelLarge = t.labelLarge.r(FontWeight.Bold), labelMedium = t.labelMedium.r(), labelSmall = t.labelSmall.r(),
    )
}

@Composable
fun ArcTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val extras = if (dark) ArcExtras(
        gridLine = Color(0xFF2A2D36), gridFrame = Color(0xFF4A4F5E), success = Color(0xFF2ECC40),
        danger = Color(0xFFFF4136), star = Color(0xFFFFDC00), locked = Color(0xFF3A3E4A),
    ) else ArcExtras(
        gridLine = Color(0xFF3A3E4A), gridFrame = Color(0xFF1F2430), success = Color(0xFF1E9E30),
        danger = Color(0xFFD7261B), star = Color(0xFFE0A800), locked = Color(0xFFC9C5BC),
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalArcExtras provides extras) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = ArcTypography, content = content)
    }
}
