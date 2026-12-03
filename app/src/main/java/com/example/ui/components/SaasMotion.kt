package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurface
import com.example.ui.theme.OsTextMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * Signature SaaS motion curve (smooth Ease-Out Expo feel like Stripe/Linear/Vercel demos).
 */
val SaasEaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Geometric control parameters for each step's halftone dotted light wave on deep black.
 * Inspired by the 4 luminous silver & cool-blue dotted ribbon keyframes.
 */
private data class WaveKeyframe(
    val a1: Float, val b1: Float, val c1: Float, val freq1: Float, val amp1: Float,
    val a2: Float, val b2: Float, val c2: Float, val freq2: Float, val amp2: Float,
    val width1: Float, val width2: Float,
    val orangeBiasX: Float, val orangeBiasY: Float
)

private val waveKeyframes = listOf(
    // Keyframe 0 (Discover): Sweeping twin diagonal wave + lower C-curve ribbon
    WaveKeyframe(
        a1 = 0.22f, b1 = 0.28f, c1 = -0.10f, freq1 = 3.2f, amp1 = 0.14f,
        a2 = 0.74f, b2 = -0.35f, c2 = 0.16f, freq2 = 3.8f, amp2 = 0.18f,
        width1 = 0.085f, width2 = 0.095f,
        orangeBiasX = 0.72f, orangeBiasY = 0.42f
    ),
    // Keyframe 1 (Roadmap): Bold sweeping upper-right & bottom-left crescent arcs
    WaveKeyframe(
        a1 = 0.12f, b1 = 0.48f, c1 = 0.12f, freq1 = 2.6f, amp1 = 0.10f,
        a2 = 0.85f, b2 = 0.38f, c2 = -0.18f, freq2 = 2.8f, amp2 = 0.12f,
        width1 = 0.080f, width2 = 0.090f,
        orangeBiasX = 0.65f, orangeBiasY = 0.28f
    ),
    // Keyframe 2 (Learn): Prominent mid-left silver C-ribbon + rising top-right beam
    WaveKeyframe(
        a1 = 0.08f, b1 = 0.25f, c1 = 0.05f, freq1 = 3.6f, amp1 = 0.16f,
        a2 = 0.56f, b2 = 0.12f, c2 = -0.22f, freq2 = 4.2f, amp2 = 0.20f,
        width1 = 0.085f, width2 = 0.088f,
        orangeBiasX = 0.85f, orangeBiasY = 0.50f
    ),
    // Keyframe 3 (Build): Dramatic S-hook sweeping left + ascending lower silver beam
    WaveKeyframe(
        a1 = 0.46f, b1 = -0.44f, c1 = 0.18f, freq1 = 3.4f, amp1 = 0.17f,
        a2 = 0.92f, b2 = -0.52f, c2 = 0.10f, freq2 = 2.5f, amp2 = 0.09f,
        width1 = 0.085f, width2 = 0.080f,
        orangeBiasX = 0.80f, orangeBiasY = 0.20f
    ),
    // Keyframe 4 (Opportunities): Converging twin silver crescents
    WaveKeyframe(
        a1 = 0.28f, b1 = -0.18f, c1 = 0.20f, freq1 = 3.0f, amp1 = 0.15f,
        a2 = 0.68f, b2 = 0.24f, c2 = -0.16f, freq2 = 3.5f, amp2 = 0.15f,
        width1 = 0.082f, width2 = 0.088f,
        orangeBiasX = 0.25f, orangeBiasY = 0.65f
    ),
    // Keyframe 5 (Identity): Sleek architectural dual-wave horizon
    WaveKeyframe(
        a1 = 0.18f, b1 = 0.14f, c1 = -0.06f, freq1 = 4.0f, amp1 = 0.11f,
        a2 = 0.78f, b2 = -0.14f, c2 = 0.08f, freq2 = 4.0f, amp2 = 0.12f,
        width1 = 0.080f, width2 = 0.085f,
        orangeBiasX = 0.55f, orangeBiasY = 0.45f
    ),
    // Keyframe 6 (Internships): Ascending launch wave curving skyward
    WaveKeyframe(
        a1 = 0.62f, b1 = -0.58f, c1 = 0.08f, freq1 = 2.9f, amp1 = 0.13f,
        a2 = 0.30f, b2 = 0.42f, c2 = -0.14f, freq2 = 3.3f, amp2 = 0.14f,
        width1 = 0.090f, width2 = 0.082f,
        orangeBiasX = 0.78f, orangeBiasY = 0.35f
    )
)

private fun lerpFloat(start: Float, stop: Float, t: Float): Float = start + (stop - start) * t

/**
 * Pure GPU vector halftone dot-matrix gradient backdrop on OLED black (#030407).
 * Morphs its luminous silver-white & cool-ice-blue wave curves smoothly on every single step.
 * Uses batched PointMode.Points draw calls for crisp native-DPI resolution at 60/120fps.
 */
@Composable
fun DarkHalftoneMorphBackground(
    morphStep: Int,
    modifier: Modifier = Modifier
) {
    val animatedStep by animateFloatAsState(
        targetValue = morphStep.toFloat(),
        animationSpec = tween(durationMillis = 900, easing = SaasEaseOutExpo),
        label = "halftoneMorphStep"
    )

    val ambientTransition = rememberInfiniteTransition(label = "halftoneReverseMorph")
    val reverseProgress by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 8500,
                easing = CubicBezierEasing(0.45f, 0.05f, 0.55f, 0.95f)
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reverseMorphProgress"
    )

    // Pre-allocate 10 intensity buckets for ultra-fast batched GPU drawing
    val bucketCount = 10
    val buckets = remember { Array(bucketCount) { ArrayList<Offset>(512) } }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(OsCanvas)
    ) {
        val count = waveKeyframes.size
        // Combine discrete step morph with continuous reverse-loop morph so waves glide forward then smoothly reverse back to start
        val effectiveStep = animatedStep + reverseProgress * 0.65f
        val baseIdx = kotlin.math.floor(effectiveStep.toDouble()).toInt()
        val frac = effectiveStep - baseIdx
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

        val pitchPx = 8.2.dp.toPx().coerceAtLeast(10f)
        val cols = (size.width / pitchPx).toInt() + 1
        val rows = (size.height / pitchPx).toInt() + 1

        for (b in 0 until bucketCount) {
            buckets[b].clear()
        }

        val invW = 1f / size.width.coerceAtLeast(1f)
        val invH = 1f / size.height.coerceAtLeast(1f)
        val reverseShift = (reverseProgress - 0.5f) * 0.025f
        val phaseDrift = reverseProgress * 0.9f

        for (r in 0..rows) {
            val py = r * pitchPx
            val ny = py * invH
            for (c in 0..cols) {
                val px = c * pitchPx
                val nx = px * invW

                // Compute smooth signed distance to both morphing wave ribbons
                val yCurve1 = a1 + b1 * nx + c1 * nx * nx + amp1 * sin(nx * freq1 + phaseDrift) + reverseShift
                val dy1 = (ny - yCurve1) / w1
                val glow1 = exp(-(dy1 * dy1) * 1.45f)

                val yCurve2 = a2 + b2 * nx + c2 * nx * nx + amp2 * cos(nx * freq2 - phaseDrift * 0.8f) - reverseShift
                val dy2 = (ny - yCurve2) / w2
                val glow2 = exp(-(dy2 * dy2) * 1.35f)

                val peak = min(1f, glow1 * 0.92f + glow2 * 0.88f)
                if (peak < 0.045f) continue

                // Decide if dot sits near the warm-orange aura rim or crisp silver highlight core
                val distOrangeX = nx - orangeBiasX
                val distOrangeY = ny - orangeBiasY
                val orangeAura = exp(-(distOrangeX * distOrangeX + distOrangeY * distOrangeY) * 3.8f)

                // Buckets 0..6: silver-white intensity gradient, Buckets 7..9: warm start-key orange midtones
                val bucketIdx = if (peak in 0.12f..0.62f && orangeAura > 0.32f) {
                    (7 + ((peak - 0.12f) / 0.50f * 2.99f).toInt()).coerceIn(7, 9)
                } else {
                    (peak * 6.99f).toInt().coerceIn(0, 6)
                }
                buckets[bucketIdx].add(Offset(px, py))
            }
        }

        // Render each dot bucket in crisp native pixel resolution (diameter grows in bright wave crests)
        for (b in 0..6) {
            val pts = buckets[b]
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
            val pts = buckets[b]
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

/**
 * Tactile spring press-scale that always settles cleanly back at exact 1.0f for 1:1 pixel sharpness.
 */
fun Modifier.saasPressScale(
    interactionSource: MutableInteractionSource? = null,
    pressedScale: Float = 0.965f
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Reusable Liquid Glass container modifier applying translucent smoky gradient fill
 * and iridescent specular rim (white top-left light -> ice-blue -> soft silver).
 */
@Composable
fun LiquidGlassCardBox(
    isActive: Boolean = false,
    isCompleted: Boolean = false,
    cornerRadius: Dp = 20.dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val animatedCorner by animateDpAsState(
        targetValue = cornerRadius,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "glassCorner"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isActive) 1.5.dp else 1.15.dp,
        animationSpec = tween(260),
        label = "glassBorderWidth"
    )

    val topTint by animateColorAsState(
        targetValue = when {
            isActive -> Color(0xBA331A0E)
            isCompleted -> Color(0xB30E241E)
            else -> Color(0xAD211611)
        },
        animationSpec = tween(300),
        label = "glassTop"
    )
    val bottomTint by animateColorAsState(
        targetValue = when {
            isActive -> Color(0x9E190D07)
            isCompleted -> Color(0x9907120E)
            else -> Color(0x94110B09)
        },
        animationSpec = tween(300),
        label = "glassBottom"
    )
    val rimColor1 by animateColorAsState(
        targetValue = when {
            isActive -> Color(0xEBFFFFFF)
            isCompleted -> Color(0xCC6EE7B7)
            else -> Color(0x99FFFFFF)
        },
        animationSpec = tween(280),
        label = "rim1"
    )
    val rimColor2 by animateColorAsState(
        targetValue = when {
            isActive -> Color(0xAAFB923C)
            isCompleted -> Color(0x6634D399)
            else -> Color(0x47A8A29E)
        },
        animationSpec = tween(280),
        label = "rim2"
    )
    val rimColor3 by animateColorAsState(
        targetValue = when {
            isActive -> Color(0x77FDBA74)
            isCompleted -> Color(0x66A7F3D0)
            else -> Color(0x55D6D3D1)
        },
        animationSpec = tween(280),
        label = "rim3"
    )

    val shape = RoundedCornerShape(animatedCorner)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(topTint, bottomTint)))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isActive) 0.11f else 0.06f),
                        Color.Transparent,
                        Color(0xFFF85F1B).copy(alpha = if (isActive) 0.10f else 0.03f)
                    )
                )
            )
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(
                width = borderWidth,
                brush = Brush.linearGradient(listOf(rimColor1, rimColor2, rimColor3, rimColor1.copy(alpha = 0.7f)))
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                content = content
            )
        }
    }
}

/**
 * Morphing Liquid Glass card whose corner radius, specular iridescence, and glow smoothly morph
 * whenever a step becomes active, completed, or idle.
 */
@Composable
fun MorphStepCard(
    isActive: Boolean = false,
    isCompleted: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val cornerRadius by animateDpAsState(
        targetValue = when {
            isActive -> 24.dp
            isCompleted -> 20.dp
            else -> 18.dp
        },
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "cardCornerMorph"
    )
    LiquidGlassCardBox(
        isActive = isActive,
        isCompleted = isCompleted,
        cornerRadius = cornerRadius,
        modifier = modifier,
        content = content
    )
}

/**
 * Morphing Liquid Glass Stepper Strip: Shows preceding/current/upcoming steps across all 7 modules.
 * Active pill morphs into a luminous iridescent silver-glass capsule; others morph into frosted dashes.
 */
@Composable
fun MorphStepIndicatorStrip(
    totalSteps: Int,
    currentStepIndex: Int,
    labels: List<String>,
    onSelectStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until totalSteps) {
            val isCurrent = i == currentStepIndex
            val isPreceding = i < currentStepIndex
            val weight by animateFloatAsState(
                targetValue = if (isCurrent) 2.7f else 1f,
                animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
                label = "stepWeight_$i"
            )
            val corner by animateDpAsState(
                targetValue = if (isCurrent) 16.dp else 999.dp,
                animationSpec = tween(320, easing = SaasEaseOutExpo),
                label = "stepCorner_$i"
            )
            val pillHeight by animateDpAsState(
                targetValue = if (isCurrent) 30.dp else 7.dp,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                label = "stepHeight_$i"
            )

            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(weight)
                    .height(30.dp)
                    .saasPressScale(interaction)
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) { onSelectStep(i) },
                contentAlignment = Alignment.Center
            ) {
                if (isCurrent) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(pillHeight),
                        shape = RoundedCornerShape(corner),
                        color = Color.Transparent,
                        border = BorderStroke(
                            1.3.dp,
                            Brush.linearGradient(
                                listOf(Color.White, Color(0xFFFB923C), Color(0xFFFDBA74), Color.White)
                            )
                        )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFAFFFFFF),
                                            Color(0xE8FFEDD5),
                                            Color(0xD9FED7AA)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${i + 1}. ${labels.getOrElse(i) { "" }}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = OsCanvas,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    val dashBg by animateColorAsState(
                        targetValue = if (isPreceding) Color(0x9934D399) else Color(0x6636261D),
                        animationSpec = tween(260),
                        label = "dashBg_$i"
                    )
                    val dashRim = if (isPreceding) Color(0xAA6EE7B7) else Color(0x45FFFFFF)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(pillHeight),
                        shape = RoundedCornerShape(corner),
                        color = dashBg,
                        border = BorderStroke(0.8.dp, dashRim)
                    ) {}
                }
            }
        }
    }
}

/**
 * Zero-layout-jump smooth SaaS stagger entrance using Animatable in graphicsLayer.
 */
@Composable
fun SaasStaggeredItem(
    index: Int,
    modifier: Modifier = Modifier,
    staggerMs: Int = 45,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val initialOffsetPx = with(density) { 18.dp.toPx() }

    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(initialOffsetPx) }
    val scale = remember { Animatable(0.97f) }

    LaunchedEffect(Unit) {
        val delayMs = (index.coerceAtMost(6) * staggerMs).toLong()
        if (delayMs > 0) delay(delayMs)
        launch {
            alpha.animateTo(1f, tween(durationMillis = 260, easing = SaasEaseOutExpo))
        }
        launch {
            offsetY.animateTo(0f, tween(durationMillis = 360, easing = SaasEaseOutExpo))
        }
        launch {
            scale.animateTo(1f, tween(durationMillis = 360, easing = SaasEaseOutExpo))
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
            this.scaleX = scale.value
            this.scaleY = scale.value
        }
    ) {
        content()
    }
}

/**
 * Smooth rolling odometer number counter for Readiness % and Job Match %.
 */
@Composable
fun AnimatedCounterText(
    targetValue: Int,
    suffix: String = "%",
    color: Color,
    style: TextStyle = LocalTextStyle.current,
    modifier: Modifier = Modifier
) {
    val animatedValue by animateIntAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 600, easing = SaasEaseOutExpo),
        label = "animatedCounter"
    )
    Text(
        text = "$animatedValue$suffix",
        color = color,
        style = style,
        modifier = modifier
    )
}

/**
 * High-DPI vector circular readiness gauge drawn in pure Canvas (infinite vector sharpness).
 */
@Composable
fun SaasVectorProgressRing(
    progress: Float,
    ringColor: Color,
    trackColor: Color,
    size: Dp = 28.dp,
    strokeWidth: Dp = 3.2.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = SaasEaseOutExpo),
        label = "ringSweep"
    )

    Canvas(modifier = modifier.size(size)) {
        val strokePx = strokeWidth.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
        drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
        drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * animatedProgress,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

/**
 * Crisp animated progress bar with silky EaseOutExpo fill and subtle highlight sweep.
 */
@Composable
fun SaasAnimatedProgressBar(
    progress: Float,
    barColor: Color,
    trackColor: Color,
    height: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 620, easing = SaasEaseOutExpo),
        label = "saasProgressWidth"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "barSweep")
    val sweepOffset by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweepX"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            barColor,
                            Color.White.copy(alpha = 0.6f),
                            barColor
                        ),
                        start = Offset(sweepOffset * 420f - 80f, 0f),
                        end = Offset(sweepOffset * 420f + 80f, 0f)
                    )
                )
        )
    }
}

/**
 * SaaS explainer cycling status ticker for AI generation states.
 */
@Composable
fun SaasPipelineTicker(
    steps: List<String>,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(steps) {
        stepIndex = 0
        while (true) {
            delay(1200L)
            stepIndex = (stepIndex + 1) % steps.size
        }
    }

    AnimatedContent(
        targetState = steps[stepIndex],
        transitionSpec = {
            (slideInVertically(tween(240, easing = SaasEaseOutExpo)) { it / 2 } + fadeIn(tween(220))) togetherWith
                (slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(160)))
        },
        modifier = modifier,
        label = "pipelineTicker"
    ) { label ->
        Text(
            text = label,
            color = color,
            style = style
        )
    }
}

/**
 * Smooth 3-dot bouncing SaaS wave loader for AI Agent typing indicator.
 */
@Composable
fun SaasBouncingDots(
    dotColor: Color = OsCyan,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "bouncingDots")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..2) {
            val offset by transition.animateFloat(
                initialValue = 0f,
                targetValue = -5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 420,
                        delayMillis = i * 110,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$i"
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .graphicsLayer { translationY = offset }
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

/**
 * Animated 4-step SaaS chain reaction visualizer shown inside OS Sync notifications.
 */
@Composable
fun SaasChainReactionRow(
    eventId: Long,
    modifier: Modifier = Modifier
) {
    val steps = remember { listOf("Skill", "Roadmap", "Resume", "Jobs") }
    var activeStep by remember(eventId) { mutableIntStateOf(-1) }

    LaunchedEffect(eventId) {
        activeStep = -1
        for (i in steps.indices) {
            delay(110L)
            activeStep = i
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, label ->
            val lit = idx <= activeStep
            val scale = remember { Animatable(0.92f) }
            LaunchedEffect(lit) {
                if (lit) {
                    scale.animateTo(1.06f, tween(140, easing = SaasEaseOutExpo))
                    scale.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium))
                }
            }
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (lit) OsEmeraldDim else Color(0xFF261B15))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (lit) "✓ $label" else label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (lit) OsEmerald else OsTextMuted
                )
            }
            if (idx < steps.lastIndex) {
                Text(
                    text = "→",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (lit) OsEmerald else OsTextMuted
                )
            }
        }
        Spacer(modifier = Modifier.width(2.dp))
    }
}
