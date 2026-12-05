package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OsCanvas
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

private data class WaveKeyframe(
    val a1: Float, val b1: Float, val c1: Float, val freq1: Float, val amp1: Float,
    val a2: Float, val b2: Float, val c2: Float, val freq2: Float, val amp2: Float,
    val width1: Float, val width2: Float,
    val orangeBiasX: Float, val orangeBiasY: Float
)

private val waveKeyframes = listOf(
    WaveKeyframe(
        a1 = 0.22f, b1 = 0.28f, c1 = -0.10f, freq1 = 3.2f, amp1 = 0.14f,
        a2 = 0.74f, b2 = -0.35f, c2 = 0.16f, freq2 = 3.8f, amp2 = 0.18f,
        width1 = 0.085f, width2 = 0.095f,
        orangeBiasX = 0.72f, orangeBiasY = 0.42f
    ),
    WaveKeyframe(
        a1 = 0.12f, b1 = 0.48f, c1 = 0.12f, freq1 = 2.6f, amp1 = 0.10f,
        a2 = 0.85f, b2 = 0.38f, c2 = -0.18f, freq2 = 2.8f, amp2 = 0.12f,
        width1 = 0.080f, width2 = 0.090f,
        orangeBiasX = 0.65f, orangeBiasY = 0.28f
    ),
    WaveKeyframe(
        a1 = 0.08f, b1 = 0.25f, c1 = 0.05f, freq1 = 3.6f, amp1 = 0.16f,
        a2 = 0.56f, b2 = 0.12f, c2 = -0.22f, freq2 = 4.2f, amp2 = 0.20f,
        width1 = 0.085f, width2 = 0.088f,
        orangeBiasX = 0.85f, orangeBiasY = 0.50f
    ),
    WaveKeyframe(
        a1 = 0.46f, b1 = -0.44f, c1 = 0.18f, freq1 = 3.4f, amp1 = 0.17f,
        a2 = 0.92f, b2 = -0.52f, c2 = 0.10f, freq2 = 2.5f, amp2 = 0.09f,
        width1 = 0.085f, width2 = 0.080f,
        orangeBiasX = 0.80f, orangeBiasY = 0.20f
    ),
    WaveKeyframe(
        a1 = 0.28f, b1 = -0.18f, c1 = 0.20f, freq1 = 3.0f, amp1 = 0.15f,
        a2 = 0.68f, b2 = 0.24f, c2 = -0.16f, freq2 = 3.5f, amp2 = 0.15f,
        width1 = 0.082f, width2 = 0.088f,
        orangeBiasX = 0.25f, orangeBiasY = 0.65f
    ),
    WaveKeyframe(
        a1 = 0.18f, b1 = 0.14f, c1 = -0.06f, freq1 = 4.0f, amp1 = 0.11f,
        a2 = 0.78f, b2 = -0.14f, c2 = 0.08f, freq2 = 4.0f, amp2 = 0.12f,
        width1 = 0.080f, width2 = 0.085f,
        orangeBiasX = 0.55f, orangeBiasY = 0.45f
    ),
    WaveKeyframe(
        a1 = 0.62f, b1 = -0.58f, c1 = 0.08f, freq1 = 2.9f, amp1 = 0.13f,
        a2 = 0.30f, b2 = 0.42f, c2 = -0.14f, freq2 = 3.3f, amp2 = 0.14f,
        width1 = 0.090f, width2 = 0.082f,
        orangeBiasX = 0.78f, orangeBiasY = 0.35f
    )
)

private class HalftoneBucketCache(bucketCount: Int) {
    val buckets: Array<ArrayList<Offset>> = Array(bucketCount) { ArrayList(384) }
    var lastStep: Float = Float.NaN
    var lastWidth: Float = -1f
    var lastHeight: Float = -1f
    var lastPitch: Float = -1f
}

private fun lerpFloat(start: Float, stop: Float, t: Float): Float = start + (stop - start) * t

/**
 * Pure GPU vector halftone dot-matrix gradient backdrop on OLED black (#030407).
 * Morphs strictly when [morphStep] changes (tabs or user progress) and caches point batches
 * when settled so idle, typing, and scrolling incur zero background CPU math.
 */
@Composable
fun DarkHalftoneMorphBackground(
    morphStep: Int,
    modifier: Modifier = Modifier
) {
    val animatedStep by animateFloatAsState(
        targetValue = morphStep.toFloat(),
        animationSpec = tween(durationMillis = 680, easing = SaasEaseOutExpo),
        label = "halftoneMorphStep"
    )

    val bucketCount = 10
    val cache = remember { HalftoneBucketCache(bucketCount) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(OsCanvas)
    ) {
        val pitchPx = 9.2.dp.toPx().coerceAtLeast(11f)
        val stepUnchanged = !cache.lastStep.isNaN() && abs(cache.lastStep - animatedStep) < 0.0005f
        val sizeUnchanged = cache.lastWidth == size.width && cache.lastHeight == size.height && cache.lastPitch == pitchPx

        if (!stepUnchanged || !sizeUnchanged) {
            cache.lastStep = animatedStep
            cache.lastWidth = size.width
            cache.lastHeight = size.height
            cache.lastPitch = pitchPx

            val count = waveKeyframes.size
            val baseIdx = floor(animatedStep.toDouble()).toInt()
            val frac = animatedStep - baseIdx
            val k0 = waveKeyframes[((baseIdx % count) + count) % count]
            val k1 = waveKeyframes[(((baseIdx + 1) % count) + count) % count]

            val a1 = lerpFloat(k0.a1, k1.a1, frac)
            val b1 = lerpFloat(k0.b1, k1.b1, frac)
            val c1 = lerpFloat(k0.c1, k1.c1, frac)
            val freq1 = lerpFloat(k0.freq1, k1.freq1, frac)
            val amp1 = lerpFloat(k0.amp1, k1.amp1, frac)

            val a2 = lerpFloat(k0.a2, k1.a2, frac)
            val b2 = lerpFloat(k0.b2, k1.b2, frac)
            val c2 = lerpFloat(k0.c2, k1.c2, frac)
            val freq2 = lerpFloat(k0.freq2, k1.freq2, frac)
            val amp2 = lerpFloat(k0.amp2, k1.amp2, frac)

            val w1 = lerpFloat(k0.width1, k1.width1, frac)
            val w2 = lerpFloat(k0.width2, k1.width2, frac)
            val orangeBiasX = lerpFloat(k0.orangeBiasX, k1.orangeBiasX, frac)
            val orangeBiasY = lerpFloat(k0.orangeBiasY, k1.orangeBiasY, frac)

            val cols = (size.width / pitchPx).toInt() + 1
            val rows = (size.height / pitchPx).toInt() + 1

            for (b in 0 until bucketCount) {
                cache.buckets[b].clear()
            }

            val invW = 1f / size.width.coerceAtLeast(1f)
            val invH = 1f / size.height.coerceAtLeast(1f)

            for (r in 0..rows) {
                val py = r * pitchPx
                val ny = py * invH
                for (c in 0..cols) {
                    val px = c * pitchPx
                    val nx = px * invW

                    val yCurve1 = a1 + b1 * nx + c1 * nx * nx + amp1 * sin(nx * freq1)
                    val dy1 = (ny - yCurve1) / w1
                    val glow1 = exp(-(dy1 * dy1) * 1.45f)

                    val yCurve2 = a2 + b2 * nx + c2 * nx * nx + amp2 * cos(nx * freq2)
                    val dy2 = (ny - yCurve2) / w2
                    val glow2 = exp(-(dy2 * dy2) * 1.35f)

                    val peak = min(1f, glow1 * 0.92f + glow2 * 0.88f)
                    if (peak < 0.045f) continue

                    val distOrangeX = nx - orangeBiasX
                    val distOrangeY = ny - orangeBiasY
                    val orangeAura = exp(-(distOrangeX * distOrangeX + distOrangeY * distOrangeY) * 3.8f)

                    val bucketIdx = if (peak in 0.12f..0.62f && orangeAura > 0.32f) {
                        (7 + ((peak - 0.12f) / 0.50f * 2.99f).toInt()).coerceIn(7, 9)
                    } else {
                        (peak * 6.99f).toInt().coerceIn(0, 6)
                    }
                    cache.buckets[bucketIdx].add(Offset(px, py))
                }
            }
        }

        for (b in 0..6) {
            val pts = cache.buckets[b]
            if (pts.isEmpty()) continue
            val t = (b + 1) / 7f
            val dotColor = lerp(Color(0xFF2B1D16), Color(0xFFFAF6EE), t * t)
            val dotWidth = lerpFloat(1.7.dp.toPx(), 4.2.dp.toPx(), t)
            drawPoints(
                points = pts,
                pointMode = PointMode.Points,
                color = dotColor.copy(alpha = lerpFloat(0.22f, 0.92f, t)),
                strokeWidth = dotWidth,
                cap = StrokeCap.Round
            )
        }

        for (b in 7..9) {
            val pts = cache.buckets[b]
            if (pts.isEmpty()) continue
            val t = (b - 6) / 3f
            val orangeColor = lerp(Color(0xFF9A3412), Color(0xFFFF7A38), t)
            val dotWidth = lerpFloat(2.3.dp.toPx(), 3.6.dp.toPx(), t)
            drawPoints(
                points = pts,
                pointMode = PointMode.Points,
                color = orangeColor.copy(alpha = lerpFloat(0.45f, 0.82f, t)),
                strokeWidth = dotWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
