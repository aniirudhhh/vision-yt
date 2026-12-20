package com.nuvioyt.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvioyt.app.ui.nuvio.theme.JetBrainsSans

/**
 * Crisp vector VISI∞™ wordmark matching the user's generated brand logo,
 * with zero background grain for pure OLED black rendering.
 */
@Composable
fun VisionWordmark(
    fontSize: TextUnit = 21.sp,
    color: Color = Color.White,
    showTm: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val loopHeight: Dp = (fontSize.value * 0.72f).dp
    val loopWidth: Dp = (fontSize.value * 1.48f).dp
    val strokeDp: Dp = (fontSize.value * 0.145f).dp
    val tmSize: TextUnit = (fontSize.value * 0.34f).sp

    val infinityBrush = Brush.horizontalGradient(
        colors = listOf(
            color,
            color.copy(alpha = 0.92f),
            color.copy(alpha = 0.76f),
        ),
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "VISI",
            fontFamily = JetBrainsSans,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            color = color,
        )
        Spacer(Modifier.width((fontSize.value * 0.06f).dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.offset(y = (-1.5).dp),
        ) {
            Canvas(
                modifier = Modifier
                    .width(loopWidth)
                    .height(loopHeight),
            ) {
                val w = size.width
                val h = size.height
                val s = strokeDp.toPx()
                val cy = h / 2f

                val path = Path().apply {
                    val midX = w / 2f
                    val halfS = s / 2f
                    val topY = halfS + h * 0.04f
                    val botY = h - halfS - h * 0.04f
                    val pinch = h * 0.24f
                    // Sleek non-crossing pinched-bridge infinity loop (exact match to VISION logo!)
                    moveTo(midX, cy - pinch)
                    cubicTo(w * 0.64f, cy - pinch, w * 0.68f, topY, w * 0.78f, topY)
                    cubicTo(w - halfS, topY, w - halfS, botY, w * 0.78f, botY)
                    cubicTo(w * 0.68f, botY, w * 0.64f, cy + pinch, midX, cy + pinch)
                    cubicTo(w * 0.36f, cy + pinch, w * 0.32f, botY, w * 0.22f, botY)
                    cubicTo(halfS, botY, halfS, topY, w * 0.22f, topY)
                    cubicTo(w * 0.32f, topY, w * 0.36f, cy - pinch, midX, cy - pinch)
                    close()
                }
                drawPath(
                    path = path,
                    brush = infinityBrush,
                    style = Stroke(width = s, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            if (showTm) {
                Text(
                    text = "TM",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsSans,
                        fontSize = tmSize,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = color.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (fontSize.value * 0.28f).dp, y = (-(fontSize.value * 0.28f)).dp),
                )
            }
        }
    }
}
