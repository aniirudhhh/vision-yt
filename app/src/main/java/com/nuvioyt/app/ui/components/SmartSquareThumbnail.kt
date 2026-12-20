package com.nuvioyt.app.ui.components

import android.graphics.Bitmap
import android.media.FaceDetector
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/** Result of inspecting a thumbnail for square/hero smart framing. */
sealed class SmartCropResult {
    /** Image is already near-square (e.g. YouTube Music / - Topic cover art). */
    data object NativeSquare : SmartCropResult()

    /** Wide 16:9 image with detected face(s) — bias [-1f..1f] keeps faces centered! */
    data class FaceCrop(val biasX: Float, val biasY: Float = -0.18f) : SmartCropResult()

    /** Wide 16:9 image with no detected faces (e.g. lyrics/text/poster) — show uncropped over blur. */
    data object BlurredContain : SmartCropResult()
}

object SmartThumbnailAnalyzer {
    private val cache = ConcurrentHashMap<String, SmartCropResult>()

    fun cached(key: String): SmartCropResult? = cache[key]

    /**
     * Zero-bloat hybrid analyzer using Android's built-in FaceDetector on a tiny 160px RGB_565 copy:
     * 1. Native square (|w-h|/max <= 0.15) -> NativeSquare
     * 2. Face(s) found -> FaceCrop(weighted horizontal bias, slight upward head bias)
     * 3. No face found -> BlurredContain (never cuts off wide lyrical/text posters)
     */
    suspend fun analyze(
        context: android.content.Context,
        key: String,
        url: String,
    ): SmartCropResult {
        cache[key]?.let { return it }

        // Fast URL hint: YouTube Music / Topic cover art on googleusercontent is almost always 1:1
        if (url.contains("lh3.googleusercontent.com") && url.contains("=w")) {
            val res = SmartCropResult.NativeSquare
            cache[key] = res
            return res
        }

        val result = withContext(Dispatchers.Default) {
            runCatching {
                val loader = SingletonImageLoader.get(context)
                val req = ImageRequest.Builder(context)
                    .data(url)
                    .size(320, 320)
                    .allowHardware(false) // Required for RGB_565 copy + FaceDetector
                    .build()
                val drawable = loader.execute(req).image ?: return@runCatching SmartCropResult.BlurredContain
                val src = drawable.toBitmap()
                val w = src.width
                val h = src.height
                if (w <= 0 || h <= 0) return@runCatching SmartCropResult.BlurredContain

                val ratioDiff = abs(w - h).toFloat() / maxOf(w, h).toFloat()
                if (ratioDiff <= 0.15f) {
                    return@runCatching SmartCropResult.NativeSquare
                }

                // Scale down to even width for Android's FaceDetector (requires even width + RGB_565)
                val targetW = (if (w > 320) 320 else w).let { if (it % 2 == 0) it else it - 1 }.coerceAtLeast(2)
                val targetH = ((h.toFloat() / w.toFloat()) * targetW).toInt().coerceAtLeast(2)
                val scaled = Bitmap.createScaledBitmap(src, targetW, targetH, true)
                val rgb565 = scaled.copy(Bitmap.Config.RGB_565, false)

                val faces = arrayOfNulls<FaceDetector.Face>(3)
                val detector = FaceDetector(rgb565.width, rgb565.height, faces.size)
                val found = detector.findFaces(rgb565, faces)

                if (scaled !== src) scaled.recycle()
                rgb565.recycle()

                if (found > 0) {
                    var sumX = 0f
                    var sumY = 0f
                    var totalWeight = 0f
                    val pt = android.graphics.PointF()
                    for (i in 0 until found) {
                        val f = faces[i] ?: continue
                        val conf = f.confidence().coerceAtLeast(0.1f)
                        val eyeRatio = f.eyesDistance() / targetW.toFloat()
                        if (conf < 0.35f || eyeRatio < 0.06f) continue
                        f.getMidPoint(pt)
                        val eyeWeight = conf * f.eyesDistance().coerceAtLeast(1f)
                        sumX += (pt.x / targetW) * eyeWeight
                        sumY += (pt.y / targetH) * eyeWeight
                        totalWeight += eyeWeight
                    }
                    if (totalWeight > 0f) {
                        val normX = (sumX / totalWeight).coerceIn(0f, 1f)
                        val normY = (sumY / totalWeight).coerceIn(0f, 1f)
                        // Convert [0..1] -> Compose BiasAlignment [-1..1]
                        val biasX = (normX * 2f - 1f).coerceIn(-0.85f, 0.85f)
                        val biasY = ((normY * 2f - 1f) - 0.15f).coerceIn(-0.85f, 0.5f)
                        SmartCropResult.FaceCrop(biasX, biasY)
                    } else {
                        SmartCropResult.BlurredContain
                    }
                } else {
                    SmartCropResult.BlurredContain
                }
            }.getOrDefault(SmartCropResult.BlurredContain)
        }

        cache[key] = result
        return result
    }
}

/**
 * Smart 1:1 square thumbnail combining:
 * - Option 2 (Hybrid): native 1:1 album art when available, or sharp 16:9 over soft blurred backdrop
 * - Option 3 (Face-aware): Android built-in FaceDetector centers singers/actors when faces exist
 */
@Composable
fun SmartSquareThumbnail(
    videoId: String,
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = MaterialTheme.nuvioPalette
    // Prefer crisp bar-free 16:9 maxresdefault when available; keep googleusercontent 1:1 untouched
    val isGoogleSquareHint = url.contains("lh3.googleusercontent.com") && url.contains("=w")
    val preferredUrl = remember(videoId, url, isGoogleSquareHint) {
        if (!isGoogleSquareHint && videoId.length == 11 && url.contains("ytimg.com")) {
            "https://i.ytimg.com/vi/$videoId/maxresdefault.jpg"
        } else {
            url
        }
    }
    var displayUrl by remember(preferredUrl, url) { mutableStateOf(preferredUrl) }
    var cropResult by remember(videoId, displayUrl) {
        mutableStateOf(SmartThumbnailAnalyzer.cached(videoId))
    }

    LaunchedEffect(videoId, displayUrl) {
        if (cropResult == null) {
            cropResult = SmartThumbnailAnalyzer.analyze(context, videoId, displayUrl)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(palette.surfaceCard),
        contentAlignment = Alignment.Center,
    ) {
        when (val res = cropResult) {
            is SmartCropResult.NativeSquare -> {
                AsyncImage(
                    model = displayUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    onError = { if (displayUrl != url) displayUrl = url },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            is SmartCropResult.FaceCrop -> {
                AsyncImage(
                    model = displayUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(res.biasX, res.biasY),
                    onError = { if (displayUrl != url) displayUrl = url },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            is SmartCropResult.BlurredContain -> {
                // Soft blurred ambient backdrop (zoomed to hide any baked-in hqdefault letterbox bars)
                // + razor-sharp uncropped 16:9 foreground
                AsyncImage(
                    model = displayUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onError = { if (displayUrl != url) displayUrl = url },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.48f
                            scaleY = 1.48f
                        }
                        .then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(22.dp) else Modifier),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (Build.VERSION.SDK_INT >= 31) 0.22f else 0.58f)),
                )
                AsyncImage(
                    model = displayUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    onError = { if (displayUrl != url) displayUrl = url },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            null -> {
                // Clean instant frame while FaceDetector analyzes on background thread
                AsyncImage(
                    model = displayUrl,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    onError = { if (displayUrl != url) displayUrl = url },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
