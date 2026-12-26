package com.nuvioyt.app.ui.nuvio.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvioyt.app.R
import com.nuvioyt.app.data.AccentPreset

/** Verbatim JetBrainsSans font family from NuvioMobile. */
val JetBrainsSans = FontFamily(
    Font(R.font.jetbrains_sans_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.jetbrains_sans_semibold, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.jetbrains_sans_bold, FontWeight.Bold, FontStyle.Normal),
)

/** Condensed display font family for player video titles (Google Fonts, SIL OFL 1.1). */
val RobotoCondensed = FontFamily(
    Font(R.font.roboto_condensed_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.roboto_condensed_semibold, FontWeight.SemiBold, FontStyle.Normal),
    Font(R.font.roboto_condensed_bold, FontWeight.Bold, FontStyle.Normal),
)

/** Verbatim directional surface edge highlight from NuvioMobile Gradients.kt. */
val NuvioSurfaceEdge = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f)),
)

/** Verbatim palette tokens from NuvioMobile Tokens.kt & ThemeColors.kt. */
@Immutable
data class NuvioPalette(
    val background: Color,
    val surface: Color,
    val surfaceCard: Color,
    val surfaceSheet: Color,
    val surfaceDialog: Color,
    val textPrimary: Color = Color(0xFFF5F7F8),
    val textSecondary: Color = Color(0xFFB8BEC5),
    val textMuted: Color = Color(0xFF969CA3),
    val textInverse: Color = Color(0xFF111111),
    val accent: Color,
    val accentStrong: Color,
    val onAccent: Color,
    val borderSubtle: Color = Color(0xFF252A2A).copy(alpha = 0.55f),
    val borderDefault: Color = Color(0xFF252A2A),
    val borderStrong: Color = Color(0xFF3A4040),
    val overlayHover: Color = Color.White.copy(alpha = 0.08f),
    val overlayPressed: Color = Color.White.copy(alpha = 0.12f),
    val overlaySelected: Color = Color.White.copy(alpha = 0.15f),
    val overlayScrim: Color = Color.Black.copy(alpha = 0.56f),
    val danger: Color = Color(0xFFE36A8A),
) {
    val borderSelected: Color get() = accent.copy(alpha = 0.75f)
}

object NuvioRadius {
    val xs = 4.dp
    val sm = 6.dp
    val md = 8.dp
    val lg = 12.dp
    val xl = 16.dp
    val xxl = 24.dp
    val sheet = 28.dp
    val dialog = 28.dp
    val full = 999.dp
}

val LocalNuvioPalette = staticCompositionLocalOf {
    buildNuvioPalette(AccentPreset.White, amoled = true)
}

val MaterialTheme.nuvioPalette: NuvioPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalNuvioPalette.current

fun buildNuvioPalette(preset: AccentPreset, amoled: Boolean): NuvioPalette = NuvioPalette(
    background = if (amoled) Color.Black else Color(preset.bgHex),
    surface = Color(preset.elevatedHex),
    surfaceCard = Color(preset.cardHex),
    surfaceSheet = Color(preset.elevatedHex),
    surfaceDialog = Color(preset.elevatedHex),
    accent = preset.color,
    accentStrong = preset.variantColor,
    onAccent = preset.onAccentColor,
)

private val NuvioTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.0).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.8).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 12.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsSans,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
    ),
)

@Composable
fun NuvioTheme(
    preset: AccentPreset,
    amoled: Boolean,
    content: @Composable () -> Unit,
) {
    val palette = buildNuvioPalette(preset, amoled)
    val colorScheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        secondary = palette.accentStrong,
        onSecondary = palette.textPrimary,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceCard,
        onSurfaceVariant = palette.textMuted,
        outline = palette.borderDefault,
        error = palette.danger,
        onError = Color(0xFFFCE5EC),
    )
    CompositionLocalProvider(LocalNuvioPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NuvioTypography,
            content = content,
        )
    }
}
