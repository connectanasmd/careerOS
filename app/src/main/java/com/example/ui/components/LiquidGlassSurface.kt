package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.OsCanvas

/**
 * Reusable Liquid Glass container applying translucent smoky gradient fill
 * and iridescent specular rim (white highlight -> warm orange -> soft bronze).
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
 * Morphing Liquid Glass Stepper Strip: Shows preceding/current/upcoming steps across all 7 modules
 * while preserving a 48dp accessible touch height per step.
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
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until totalSteps) {
            val isCurrent = i == currentStepIndex
            val isPreceding = i < currentStepIndex
            val stepLabel = labels.getOrElse(i) { "" }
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
                    .height(48.dp)
                    .saasPressScale(interaction)
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Step ${i + 1}: $stepLabel"
                        selected = isCurrent
                    }
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClickLabel = "Open $stepLabel"
                    ) { onSelectStep(i) }
                    .testTag("stepper_step_${i + 1}"),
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
                                text = "${i + 1}. $stepLabel",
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
