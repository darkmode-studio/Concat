// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Darkmode Studio

package app.concat.editor.ui.editor

import android.app.Application
import android.graphics.BitmapFactory
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.concat.editor.api.PackageInfo
import app.concat.editor.concat
import app.concat.editor.ui.icons.ConcatIcons
import java.io.File
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Grabs one real frame at [time] from the open project via `preview.frame`
 * so every Filter, Transition, and Effect tile renders a live preview of the
 * user's own clip instead of a flat colored square.
 */
@Composable
fun rememberPreviewFrame(projectPath: String, time: Double): ImageBitmap? {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    var frame by remember(projectPath) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(projectPath, (time * 2.0).toInt()) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val out = File(app.cacheDir, "catalogue_preview_frame.png")
                app.concat.api.previewFrameTo(projectPath, time.coerceAtLeast(0.0), out.absolutePath, 240, 240)
                if (out.exists() && out.length() > 0L) {
                    BitmapFactory.decodeFile(out.absolutePath)?.asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
        }
        if (loaded != null) frame = loaded
    }
    return frame
}

/** Builds a visual ColorMatrix matching a filter or color-grade package name/category. */
private fun colorMatrixFor(pkg: PackageInfo): ColorMatrix {
    val key = "${pkg.id} ${pkg.name} ${pkg.category}".lowercase()
    val matrix = ColorMatrix()

    fun setBrightnessContrast(brightness: Float, contrast: Float) {
        val t = (-0.5f * contrast + 0.5f) * 255f + brightness * 255f
        matrix.set(ColorMatrix(floatArrayOf(
            contrast, 0f, 0f, 0f, t,
            0f, contrast, 0f, 0f, t,
            0f, 0f, contrast, 0f, t,
            0f, 0f, 0f, 1f, 0f,
        )))
    }

    fun multiplyTint(r: Float, g: Float, b: Float, addR: Float = 0f, addG: Float = 0f, addB: Float = 0f) {
        val tint = ColorMatrix(floatArrayOf(
            r, 0f, 0f, 0f, addR,
            0f, g, 0f, 0f, addG,
            0f, 0f, b, 0f, addB,
            0f, 0f, 0f, 1f, 0f,
        ))
        matrix.timesAssign(tint)
    }

    when {
        "mono" in key || "black & white" in key || "b&w" in key || "noir" in key || "silver" in key -> {
            matrix.setToSaturation(0f)
            val c = if ("high-contrast" in key || "noir" in key) 1.38f else 1.12f
            val t = (-0.5f * c + 0.5f) * 255f
            matrix.timesAssign(ColorMatrix(floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )))
        }
        "cyberpunk" in key || "neon" in key -> {
            matrix.setToSaturation(1.45f)
            multiplyTint(1.12f, 0.90f, 1.24f, 10f, -8f, 20f)
        }
        "after hours" in key || "night" in key || "moody" in key -> {
            matrix.setToSaturation(0.85f)
            multiplyTint(0.88f, 0.92f, 1.12f, -14f, -10f, 8f)
        }
        "bleach" in key -> {
            matrix.setToSaturation(0.35f)
            setBrightnessContrast(0.02f, 1.32f)
            val sat = ColorMatrix().apply { setToSaturation(0.35f) }
            matrix.timesAssign(sat)
        }
        "cool blue" in key || "cool" in key || "aqua" in key || "ice" in key -> {
            matrix.setToSaturation(1.08f)
            multiplyTint(0.90f, 1.00f, 1.18f, -6f, 2f, 18f)
        }
        "warm" in key || "golden" in key || "amber" in key || "sunset" in key || "film burn" in key -> {
            matrix.setToSaturation(1.15f)
            multiplyTint(1.16f, 1.02f, 0.84f, 16f, 6f, -12f)
        }
        "indie" in key || "vintage" in key || "retro" in key || "sepia" in key || "film" in key -> {
            matrix.setToSaturation(0.76f)
            multiplyTint(1.10f, 1.02f, 0.88f, 14f, 10f, -6f)
        }
        "vibrance" in key || "vivid" in key || "pop" in key -> {
            matrix.setToSaturation(1.55f)
            val c = if ("contrast" in key || "pop" in key) 1.24f else 1.08f
            val t = (-0.5f * c + 0.5f) * 255f
            matrix.timesAssign(ColorMatrix(floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )))
        }
        "fade" in key || "matte" in key || "cloud" in key -> {
            matrix.setToSaturation(0.72f)
            setBrightnessContrast(0.08f, 0.84f)
            val sat = ColorMatrix().apply { setToSaturation(0.72f) }
            matrix.timesAssign(sat)
        }
        "window" in key || "clear" in key || "clean" in key || "bright" in key -> {
            setBrightnessContrast(0.06f, 1.08f)
        }
        else -> {
            val hueShift = ((pkg.id.hashCode() and 0xff) / 255f)
            matrix.setToSaturation(0.95f + hueShift * 0.35f)
        }
    }
    return matrix
}

/**
 * Renders a live visual preview thumbnail for any catalogue package
 * (Filters, Transitions, Video Effects, Audio Effects).
 */
@Composable
fun LivePackagePreview(
    pkg: PackageInfo,
    frame: ImageBitmap?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val alphaFactor = if (enabled) 1f else 0.45f
    val kind = pkg.kind.lowercase()
    val nameKey = "${pkg.id} ${pkg.name} ${pkg.category}".lowercase()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1E2421))
            .alpha(alphaFactor),
        contentAlignment = Alignment.Center,
    ) {
        when {
            kind == "audio" -> {
                AudioWavePreview(pkg)
            }
            kind == "transition" -> {
                TransitionLivePreview(pkg, frame, nameKey)
            }
            kind == "filter" -> {
                if (frame != null) {
                    val filter = remember(pkg.id) { ColorFilter.colorMatrix(colorMatrixFor(pkg)) }
                    Image(
                        bitmap = frame,
                        contentDescription = pkg.name,
                        contentScale = ContentScale.Crop,
                        colorFilter = filter,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    FallbackSwatch(pkg, nameKey)
                }
            }
            else -> {
                // Video effect live preview
                EffectLivePreview(pkg, frame, nameKey)
            }
        }
    }
}

@Composable
private fun TransitionLivePreview(pkg: PackageInfo, frame: ImageBitmap?, key: String) {
    val infinite = rememberInfiniteTransition(label = "tr-${pkg.id}")
    val p by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Reverse),
        label = "tr-p-${pkg.id}",
    )
    if (frame == null) {
        FallbackSwatch(pkg, key)
        return
    }
    Box(Modifier.fillMaxSize()) {
        // Underlying "next" shot subtly tinted for contrast
        Image(
            bitmap = frame,
            contentDescription = pkg.name,
            contentScale = ContentScale.Crop,
            colorFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.35f) }) },
            modifier = Modifier.fillMaxSize(),
        )
        // Animated foreground "current" shot demonstrating the transition
        val fgModifier = when {
            "zoom" in key || "scale" in key -> Modifier.fillMaxSize().graphicsLayer {
                scaleX = 1f + p * 0.45f
                scaleY = 1f + p * 0.45f
                alpha = 1f - p * 0.7f
            }
            "slide" in key || "push" in key || "wipe" in key -> Modifier.fillMaxSize().graphicsLayer {
                translationX = -p * size.width * 0.65f
            }
            "ripple" in key || "distort" in key -> Modifier.fillMaxSize().graphicsLayer {
                val wave = sin(p * Math.PI.toFloat() * 4f) * 0.08f
                scaleX = 1f + wave
                scaleY = 1f - wave
            }
            "glitch" in key -> Modifier.fillMaxSize().graphicsLayer {
                translationX = if ((p * 12).toInt() % 3 == 0) 6f else -4f
                alpha = if ((p * 10).toInt() % 4 == 0) 0.72f else 1f
            }
            "mosaic" in key || "pixel" in key -> Modifier.fillMaxSize().graphicsLayer {
                alpha = 0.55f + 0.45f * abs(p - 0.5f) * 2f
            }
            else -> Modifier.fillMaxSize().graphicsLayer {
                alpha = 1f - p * 0.75f
            }
        }
        Image(
            bitmap = frame,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = fgModifier,
        )
        // Overlay flash/fade matching Fade to Black, Fade to White, Film Burn
        when {
            "black" in key -> Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = p * 0.92f)))
            "white" in key -> Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = p * 0.92f)))
            "burn" in key || "light" in key -> Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFFFF7A18).copy(alpha = (1f - abs(p - 0.5f) * 2f) * 0.78f),
                            Color(0xFFFFD166).copy(alpha = (1f - abs(p - 0.5f) * 2f) * 0.55f),
                            Color.Transparent,
                        )
                    )
                )
            )
            "blur" in key -> Box(Modifier.fillMaxSize().background(Color(0xFFDDE7E2).copy(alpha = p * 0.42f)))
            "glitch" in key -> Box(
                Modifier.fillMaxSize().background(
                    Color(0xFF00F5D4).copy(alpha = if ((p * 12).toInt() % 3 == 0) 0.24f else 0f)
                )
            )
        }
    }
}

@Composable
private fun EffectLivePreview(pkg: PackageInfo, frame: ImageBitmap?, key: String) {
    val infinite = rememberInfiniteTransition(label = "fx-${pkg.id}")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "fx-p-${pkg.id}",
    )
    if (frame == null) {
        FallbackSwatch(pkg, key)
        return
    }
    Box(Modifier.fillMaxSize()) {
        val filter = remember(pkg.id) { ColorFilter.colorMatrix(colorMatrixFor(pkg)) }
        Image(
            bitmap = frame,
            contentDescription = pkg.name,
            contentScale = ContentScale.Crop,
            colorFilter = filter,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                when {
                    "shake" in key -> {
                        translationX = sin(pulse * Math.PI.toFloat() * 6f) * 5f
                        translationY = sin(pulse * Math.PI.toFloat() * 4f) * 3f
                    }
                    "zoom" in key || "pulse" in key -> {
                        val s = 1f + pulse * 0.14f
                        scaleX = s
                        scaleY = s
                    }
                    "mirror" in key -> {
                        scaleX = if (pulse > 0.5f) -1f else 1f
                    }
                }
            },
        )
        when {
            "vignette" in key -> Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)))
                )
            )
            "glow" in key || "bloom" in key -> Box(
                Modifier.fillMaxSize().background(Color(0xFF9EE5CE).copy(alpha = 0.12f + pulse * 0.18f))
            )
            "grain" in key || "noise" in key -> Box(
                Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.08f + pulse * 0.08f))
            )
        }
    }
}

@Composable
private fun AudioWavePreview(pkg: PackageInfo) {
    val infinite = rememberInfiniteTransition(label = "au-${pkg.id}")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "au-t-${pkg.id}",
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF283732), Color(0xFF17201D)))
        ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(34.dp),
        ) {
            repeat(6) { idx ->
                val h = (0.3f + 0.7f * abs(sin(t + idx * 0.8f)))
                Box(
                    Modifier
                        .width(4.dp)
                        .fillMaxHeight(h)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF9EE5CE))
                )
            }
        }
    }
}

@Composable
private fun FallbackSwatch(pkg: PackageInfo, key: String) {
    val hue = (pkg.id.hashCode() and 0xff) * 360f / 256f
    val c1 = Color.hsv(hue, 0.35f, 0.72f)
    val c2 = Color.hsv((hue + 28f) % 360f, 0.42f, 0.44f)
    Box(
        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(c1, c2))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = when {
                "filter" in pkg.kind -> ConcatIcons.Filter
                "transition" in pkg.kind -> ConcatIcons.Transition
                else -> ConcatIcons.Sparkle
            },
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(28.dp),
        )
    }
}
