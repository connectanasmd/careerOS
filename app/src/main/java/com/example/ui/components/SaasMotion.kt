package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsTextMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val SaasEaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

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
        animationSpec = tween(durationMillis = 520, easing = SaasEaseOutExpo),
        label = "saasProgressWidth"
    )
    val barBrush = remember(barColor) {
        Brush.horizontalGradient(
            colors = listOf(
                barColor.copy(alpha = 0.88f),
                barColor,
                Color.White.copy(alpha = 0.72f)
            )
        )
    }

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
                .background(barBrush)
        )
    }
}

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
