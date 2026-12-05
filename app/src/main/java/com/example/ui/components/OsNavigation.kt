package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsTextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

fun moduleIcon(module: CareerModule, selected: Boolean): ImageVector = when (module) {
    CareerModule.DISCOVER -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
    CareerModule.ROADMAP -> if (selected) Icons.Filled.Route else Icons.Outlined.Route
    CareerModule.LEARN -> if (selected) Icons.Filled.School else Icons.Outlined.School
    CareerModule.BUILD -> if (selected) Icons.Filled.Build else Icons.Outlined.Build
    CareerModule.OPPORTUNITIES -> if (selected) Icons.Filled.Public else Icons.Outlined.Public
    CareerModule.IDENTITY -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
    CareerModule.INTERNSHIPS -> if (selected) Icons.Filled.Work else Icons.Outlined.WorkOutline
}

@Composable
fun OsLeftRail(
    activeModule: CareerModule,
    onSelectModule: (CareerModule) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(198.dp)
            .fillMaxHeight()
            .background(Brush.verticalGradient(listOf(Color(0xD9140E0B), Color(0xC90B0806))))
    ) {
        Surface(
            modifier = Modifier.fillMaxHeight().fillMaxWidth(),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x28FB923C))))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CareerModule.entries.forEach { module ->
                    val isSelected = module == activeModule
                    val interaction = remember { MutableInteractionSource() }
                    val corner by animateDpAsState(
                        if (isSelected) 16.dp else 12.dp,
                        tween(260, easing = SaasEaseOutExpo),
                        label = "railCorner"
                    )
                    val iconPop = remember { Animatable(1f) }
                    LaunchedEffect(isSelected) {
                        if (isSelected) {
                            iconPop.animateTo(1.16f, tween(130, easing = SaasEaseOutExpo))
                            iconPop.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .saasPressScale(interaction)
                            .clip(RoundedCornerShape(corner))
                            .semantics { selected = isSelected }
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Tab,
                                onClickLabel = "Switch to ${module.title}"
                            ) { onSelectModule(module) }
                            .testTag("nav_rail_${module.name.lowercase()}"),
                        shape = RoundedCornerShape(corner),
                        color = Color.Transparent,
                        border = if (isSelected) {
                            BorderStroke(1.2.dp, Brush.linearGradient(listOf(Color.White, Color(0xFFFB923C), Color(0xFFFDBA74))))
                        } else null
                    ) {
                        Box(
                            modifier = Modifier.background(
                                if (isSelected) {
                                    Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xE0FFEDD5), Color(0xC8FED7AA)))
                                } else {
                                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = moduleIcon(module, isSelected),
                                    contentDescription = null,
                                    tint = if (isSelected) OsCanvas else OsTextSecondary,
                                    modifier = Modifier
                                        .size(19.dp)
                                        .graphicsLayer {
                                            scaleX = iconPop.value
                                            scaleY = iconPop.value
                                        }
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "${module.ordinal + 1}. ${module.shortLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) OsCanvas else OsTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class DockTabBounds(
    val leftPx: Float,
    val widthPx: Float,
    val heightPx: Float
)

/**
 * Floating Sliding Liquid-Glass Droplet Dock across all 7 VeloCareer modules.
 */
@Composable
fun OsBottomDock(
    activeModule: CareerModule,
    onSelectModule: (CareerModule) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val tabBounds = remember { mutableStateMapOf<CareerModule, DockTabBounds>() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val viewportWidthPx = with(density) { (maxWidth - 14.dp).toPx() }
        val activeBounds = tabBounds[activeModule]

        val targetLeftPx = activeBounds?.leftPx ?: 0f
        val targetWidthPx = activeBounds?.widthPx ?: with(density) { 64.dp.toPx() }
        val targetHeightPx = activeBounds?.heightPx ?: with(density) { 48.dp.toPx() }

        val dropletLeftPx by animateFloatAsState(
            targetValue = targetLeftPx,
            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
            label = "dropletLeft"
        )
        val dropletWidthPx by animateFloatAsState(
            targetValue = targetWidthPx,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "dropletWidth"
        )

        val travelFraction = (abs(dropletLeftPx - targetLeftPx) / 96f).coerceIn(0f, 1f)
        val dropletStretchX = 1f + travelFraction * 0.14f
        val dropletSquashY = 1f - travelFraction * 0.06f

        LaunchedEffect(activeModule, activeBounds) {
            if (activeBounds != null && viewportWidthPx > 0f) {
                val centerOffset = (activeBounds.leftPx + activeBounds.widthPx / 2f - viewportWidthPx / 2f)
                    .roundToInt()
                    .coerceIn(0, scrollState.maxValue)
                scrollState.animateScrollTo(
                    value = centerOffset,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(30.dp),
            color = Color.Transparent,
            shadowElevation = 14.dp,
            border = BorderStroke(
                1.35.dp,
                Brush.linearGradient(listOf(Color(0xE6FFFFFF), Color(0x88FB923C), Color(0x66FDBA74), Color(0xCCFFFFFF)))
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xCC2E1D13), Color(0xE0140C08), Color(0xD421150E))))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                        .padding(horizontal = 7.dp, vertical = 6.dp)
                ) {
                    if (activeBounds != null) {
                        Surface(
                            modifier = Modifier
                                .offset { IntOffset(dropletLeftPx.roundToInt(), 0) }
                                .width(with(density) { dropletWidthPx.toDp() })
                                .height(with(density) { targetHeightPx.toDp() })
                                .graphicsLayer {
                                    scaleX = dropletStretchX
                                    scaleY = dropletSquashY
                                },
                            shape = RoundedCornerShape(24.dp),
                            color = Color.Transparent,
                            shadowElevation = 6.dp,
                            border = BorderStroke(
                                1.25.dp,
                                Brush.linearGradient(listOf(Color.White, Color(0xFFFB923C), Color(0xFFFDBA74), Color.White))
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xE8FFEDD5), Color(0xD4FED7AA)))
                                    )
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CareerModule.entries.forEach { module ->
                            val isSelected = module == activeModule
                            val interaction = remember { MutableInteractionSource() }
                            val iconBounce = remember { Animatable(1f) }
                            LaunchedEffect(isSelected) {
                                if (isSelected) {
                                    iconBounce.animateTo(1.18f, tween(130, easing = SaasEaseOutExpo))
                                    iconBounce.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium))
                                }
                            }

                            val fgColor by animateColorAsState(
                                targetValue = if (isSelected) OsCanvas else OsTextSecondary,
                                animationSpec = tween(180),
                                label = "dockFg_${module.name}"
                            )

                            Box(
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        val next = DockTabBounds(
                                            leftPx = coords.positionInParent().x,
                                            widthPx = coords.size.width.toFloat(),
                                            heightPx = coords.size.height.toFloat()
                                        )
                                        if (tabBounds[module] != next) {
                                            tabBounds[module] = next
                                        }
                                    }
                                    .minimumInteractiveComponentSize()
                                    .saasPressScale(interaction)
                                    .clip(RoundedCornerShape(24.dp))
                                    .semantics(mergeDescendants = true) { selected = isSelected }
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        role = Role.Tab,
                                        onClickLabel = "Switch to ${module.title}"
                                    ) { onSelectModule(module) }
                                    .testTag("nav_dock_${module.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = moduleIcon(module, isSelected),
                                        contentDescription = null,
                                        tint = fgColor,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer {
                                                scaleX = iconBounce.value
                                                scaleY = iconBounce.value
                                            }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = module.shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = fgColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
