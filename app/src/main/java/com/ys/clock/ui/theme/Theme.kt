package com.ys.clock.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/** The eight accents offered in Appearance, all tuned for One UI surfaces. */
data class AccentOption(val label: String, val color: Color)

val Accents = listOf(
    AccentOption("Blue", Color(0xFF3D7EFF)),
    AccentOption("Violet", Color(0xFF8B5CF6)),
    AccentOption("Purple", Color(0xFFB15BFF)),
    AccentOption("Rose", Color(0xFFFF5C8A)),
    AccentOption("Red", Color(0xFFFF5A52)),
    AccentOption("Orange", Color(0xFFFF8A3D)),
    AccentOption("Amber", Color(0xFFF5B32B)),
    AccentOption("Green", Color(0xFF22C55E)),
    AccentOption("Teal", Color(0xFF12C2C8)),
)

@Immutable
data class YsTokens(
    val card: Color,
    val cardHigh: Color,
    val chip: Color,
    val trackOff: Color,
    val hairline: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val dialTrack: Color,
    val warning: Color,
)

private val LightTokens = YsTokens(
    card = Color(0xFFFFFFFF),
    cardHigh = Color(0xFFFFFFFF),
    chip = Color(0xFFECEDF2),
    trackOff = Color(0xFFD5D8DF),
    hairline = Color(0xFFE3E4EA),
    accent = Accents[0].color,
    accentSoft = Accents[0].color.copy(alpha = 0.13f),
    onAccent = Color.White,
    dialTrack = Color(0xFFE6E8EE),
    warning = Color(0xFFFF5A52),
)

private val DarkTokens = YsTokens(
    card = Color(0xFF17181C),
    cardHigh = Color(0xFF1E2025),
    chip = Color(0xFF26282E),
    trackOff = Color(0xFF3C3F47),
    hairline = Color(0xFF2A2C32),
    accent = Accents[0].color,
    accentSoft = Accents[0].color.copy(alpha = 0.20f),
    onAccent = Color.White,
    dialTrack = Color(0xFF2B2D33),
    warning = Color(0xFFFF6B63),
)

val LocalYsTokens = staticCompositionLocalOf { LightTokens }

val LocalDarkTheme = staticCompositionLocalOf { false }

private val baseTypography = Typography()

private fun TextStyle.tight() = copy(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

val YsTypography = Typography(
    displayLarge = baseTypography.displayLarge.tight().copy(
        fontSize = 76.sp, lineHeight = 82.sp, fontWeight = FontWeight.Light, letterSpacing = (-2).sp,
    ),
    displayMedium = baseTypography.displayMedium.tight().copy(
        fontSize = 58.sp, lineHeight = 64.sp, fontWeight = FontWeight.Light, letterSpacing = (-1.5).sp,
    ),
    displaySmall = baseTypography.displaySmall.tight().copy(
        fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.Normal, letterSpacing = (-1).sp,
    ),
    headlineLarge = baseTypography.headlineLarge.tight().copy(
        fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp,
    ),
    headlineMedium = baseTypography.headlineMedium.tight().copy(
        fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp,
    ),
    headlineSmall = baseTypography.headlineSmall.tight().copy(
        fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp,
    ),
    titleLarge = baseTypography.titleLarge.tight().copy(
        fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = baseTypography.titleMedium.tight().copy(
        fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium,
    ),
    titleSmall = baseTypography.titleSmall.tight().copy(
        fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium,
    ),
    bodyLarge = baseTypography.bodyLarge.tight().copy(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = baseTypography.bodyMedium.tight().copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = baseTypography.bodySmall.tight().copy(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = baseTypography.labelLarge.tight().copy(
        fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp,
    ),
    labelMedium = baseTypography.labelMedium.tight().copy(
        fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp,
    ),
    labelSmall = baseTypography.labelSmall.tight().copy(
        fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp,
    ),
)

/** Big clock digits: tabular so the layout never jitters while ticking. */
val ClockDigits = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Light,
    fontSize = 76.sp,
    letterSpacing = (-2).sp,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    fontFeatureSettings = "tnum",
)

fun YsThemeColors(dark: Boolean, accentIndex: Int): Pair<androidx.compose.material3.ColorScheme, YsTokens> {
    val accent = Accents.getOrElse(accentIndex) { Accents[0] }.color
    val onAccent = if (accent.luminance() > 0.62f) Color(0xFF12131A) else Color.White
    val scheme = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = accent,
            secondary = accent,
            onSecondary = onAccent,
            background = Color(0xFF0A0B0D),
            onBackground = Color(0xFFF2F3F5),
            surface = Color(0xFF17181C),
            onSurface = Color(0xFFF2F3F5),
            surfaceVariant = Color(0xFF26282E),
            onSurfaceVariant = Color(0xFF9BA0A9),
            surfaceContainer = Color(0xFF17181C),
            surfaceContainerHigh = Color(0xFF1E2025),
            surfaceContainerHighest = Color(0xFF26282E),
            surfaceContainerLow = Color(0xFF121317),
            surfaceContainerLowest = Color(0xFF0A0B0D),
            outline = Color(0xFF3C3F47),
            outlineVariant = Color(0xFF2A2C32),
            error = Color(0xFFFF6B63),
            onError = Color(0xFF2A0B09),
            inverseSurface = Color(0xFFF2F3F5),
            inverseOnSurface = Color(0xFF17181C),
            scrim = Color.Black,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = accent,
            secondary = accent,
            onSecondary = onAccent,
            background = Color(0xFFF1F2F5),
            onBackground = Color(0xFF101114),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF101114),
            surfaceVariant = Color(0xFFECEDF2),
            onSurfaceVariant = Color(0xFF63666E),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFFFFFFF),
            surfaceContainerHighest = Color(0xFFF6F7FA),
            surfaceContainerLow = Color(0xFFF8F9FB),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            outline = Color(0xFFD5D8DF),
            outlineVariant = Color(0xFFE3E4EA),
            error = Color(0xFFE23D33),
            onError = Color.White,
            inverseSurface = Color(0xFF1B1C20),
            inverseOnSurface = Color(0xFFF2F3F5),
            scrim = Color.Black,
        )
    }
    val tokens = (if (dark) DarkTokens else LightTokens).copy(
        accent = accent,
        accentSoft = accent.copy(alpha = if (dark) 0.20f else 0.13f),
        onAccent = onAccent,
    )
    return scheme to tokens
}

private fun Color.luminance(): Float {
    fun channel(c: Float): Float = if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    return 0.2126f * channel(red) + 0.7152f * channel(green) + 0.0722f * channel(blue)
}

/**
 * Same token vocabulary, but sourced from a Material You palette so the cards,
 * hairlines and accent all follow the wallpaper.
 */
private fun monetTokens(scheme: ColorScheme, dark: Boolean) = YsTokens(
    card = if (dark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest,
    cardHigh = scheme.surfaceContainerHigh,
    chip = scheme.surfaceContainerHighest,
    trackOff = scheme.surfaceVariant,
    hairline = scheme.outlineVariant,
    accent = scheme.primary,
    accentSoft = scheme.primary.copy(alpha = if (dark) 0.24f else 0.14f),
    onAccent = scheme.onPrimary,
    dialTrack = scheme.surfaceVariant,
    warning = scheme.error,
)

@Composable
fun YsClockTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentIndex: Int = 0,
    monet: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val dynamic = monet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val (scheme, tokens) = if (dynamic) {
        val s = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        s to monetTokens(s, darkTheme)
    } else {
        YsThemeColors(darkTheme, accentIndex)
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalYsTokens provides tokens, LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = scheme,
            typography = YsTypography,
            shapes = androidx.compose.material3.Shapes(
                extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                small = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                large = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
                extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
            ),
            content = content,
        )
    }
}
