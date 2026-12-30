package com.nuvioyt.app.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.nuvioyt.app.R

private val VisionEditorialSerif = FontFamily(
    Font(R.font.caudex_bold, weight = FontWeight.Bold),
)

/**
 * Editorial flared-serif Vision wordmark rendered natively from Caudex Bold (SIL OFL)
 * for razor-sharp rendering on AMOLED black and tinted surfaces.
 */
@Composable
fun VisionWordmark(
    fontSize: TextUnit = 21.sp,
    color: Color = Color.White,
    @Suppress("UNUSED_PARAMETER") showTm: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "Vision",
        fontFamily = VisionEditorialSerif,
        fontSize = (fontSize.value * 1.38f).sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.85).sp,
        color = color,
        modifier = modifier,
    )
}
