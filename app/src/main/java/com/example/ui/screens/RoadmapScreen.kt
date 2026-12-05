package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.data.CareerState
import com.example.data.RoadmapNode
import com.example.data.RoadmapStatus
import com.example.ui.components.MorphStepCard
import com.example.ui.components.OsPillBadge
import com.example.ui.components.OsSectionHeader
import com.example.ui.components.SaasEaseOutExpo
import com.example.ui.components.SaasStaggeredItem
import com.example.ui.components.saasPressScale
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsCyanDim
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurfaceGlass
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary

@Composable
fun RoadmapScreen(
    careerState: CareerState,
    onCompleteNode: (String) -> Unit,
    onNavigateToModule: (CareerModule) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("roadmap_list"),
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SaasStaggeredItem(index = 0) {
                OsSectionHeader(
                    module = CareerModule.ROADMAP,
                    badgeText = "${careerState.completedRoadmapCount}/${careerState.roadmap.size} Done"
                )
            }
        }

        itemsIndexed(careerState.roadmap, key = { _, node -> node.id }) { idx, node ->
            SaasStaggeredItem(index = idx + 1) {
                RoadmapTimelineItem(
                    node = node,
                    isLast = idx == careerState.roadmap.lastIndex,
                    onCompleteNode = { onCompleteNode(node.id) },
                    onOpenLinkedModule = { onNavigateToModule(node.linkedModule) }
                )
            }
        }
    }
}

@Composable
private fun RoadmapTimelineItem(
    node: RoadmapNode,
    isLast: Boolean,
    onCompleteNode: () -> Unit,
    onOpenLinkedModule: () -> Unit
) {
    val accent by animateColorAsState(
        targetValue = when (node.status) {
            RoadmapStatus.COMPLETED -> OsEmerald
            RoadmapStatus.ACTIVE -> OsCyan
            RoadmapStatus.LOCKED -> OsTextMuted
        },
        animationSpec = tween(280),
        label = "nodeAccent"
    )

    val lineFill by animateFloatAsState(
        targetValue = if (node.status == RoadmapStatus.COMPLETED) 1f else 0f,
        animationSpec = tween(durationMillis = 650, easing = SaasEaseOutExpo),
        label = "connectorFill"
    )

    val pulseTransition = rememberInfiniteTransition(label = "activePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = SaasEaseOutExpo),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = SaasEaseOutExpo),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (node.status == RoadmapStatus.ACTIVE) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                                alpha = pulseAlpha
                            }
                            .clip(CircleShape)
                            .background(OsCyan)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            when (node.status) {
                                RoadmapStatus.COMPLETED -> OsEmeraldDim
                                RoadmapStatus.ACTIVE -> OsCyanDim
                                RoadmapStatus.LOCKED -> OsSurfaceGlass
                            }
                        )
                        .border(1.6.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = node.status,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn()) togetherWith
                                (scaleOut() + fadeOut())
                        },
                        label = "nodeIcon"
                    ) { status ->
                        when (status) {
                            RoadmapStatus.COMPLETED -> Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Completed",
                                tint = OsEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            RoadmapStatus.ACTIVE -> Text(
                                text = "${node.stepNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = OsSilver
                            )
                            RoadmapStatus.LOCKED -> Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Locked",
                                tint = OsTextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(82.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(OsBorder)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(lineFill)
                            .background(OsEmerald)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        MorphStepCard(
            isActive = node.status == RoadmapStatus.ACTIVE,
            isCompleted = node.status == RoadmapStatus.COMPLETED,
            modifier = Modifier
                .weight(1f)
                .testTag("roadmap_node_${node.stepNumber}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step ${node.stepNumber} • ${node.eta}",
                    style = MaterialTheme.typography.labelSmall,
                    color = OsTextMuted
                )
                OsPillBadge(
                    text = when (node.status) {
                        RoadmapStatus.COMPLETED -> "Done"
                        RoadmapStatus.ACTIVE -> "Now"
                        RoadmapStatus.LOCKED -> "Next"
                    },
                    accentColor = accent,
                    backgroundColor = when (node.status) {
                        RoadmapStatus.COMPLETED -> OsEmeraldDim
                        RoadmapStatus.ACTIVE -> OsCyanDim
                        RoadmapStatus.LOCKED -> OsSurfaceGlass
                    }
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = node.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (node.status == RoadmapStatus.LOCKED) OsTextSecondary else OsTextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = node.description,
                style = MaterialTheme.typography.bodySmall,
                color = OsTextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(
                visible = node.status == RoadmapStatus.ACTIVE,
                enter = expandVertically(tween(300, easing = SaasEaseOutExpo)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(220)) + fadeOut(tween(150))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val openInteraction = remember { MutableInteractionSource() }
                    val doneInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = onOpenLinkedModule,
                        interactionSource = openInteraction,
                        border = BorderStroke(1.2.dp, OsBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .saasPressScale(openInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("roadmap_open_module_${node.stepNumber}")
                    ) {
                        Text(node.linkedModule.shortLabel, color = OsTextPrimary, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = OsCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Button(
                        onClick = onCompleteNode,
                        interactionSource = doneInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OsSilver,
                            contentColor = OsCanvas
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .saasPressScale(doneInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("complete_roadmap_step_${node.stepNumber}")
                    ) {
                        Text("Mark Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
