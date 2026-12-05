package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PersonaMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OsAmber
import com.example.ui.theme.OsAmberDim
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsRose
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary
import com.example.viewmodel.CloudSyncStatus
import kotlinx.coroutines.delay

@Composable
fun OsTopStatusBar(
    targetRole: String,
    readinessPercent: Int,
    personaMode: PersonaMode,
    streakCount: Int,
    checkedInToday: Boolean,
    cloudSyncStatus: CloudSyncStatus,
    isAgentOpen: Boolean,
    onTogglePersona: () -> Unit,
    onToggleAgent: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previousReadiness by remember { mutableIntStateOf(readinessPercent) }
    var lastPositiveDelta by remember { mutableIntStateOf(0) }
    var showDeltaBadge by remember { mutableStateOf(false) }
    val badgePop = remember { Animatable(1f) }

    LaunchedEffect(readinessPercent) {
        val diff = readinessPercent - previousReadiness
        previousReadiness = readinessPercent
        if (diff > 0) {
            lastPositiveDelta = diff
            showDeltaBadge = true
            badgePop.animateTo(1.16f, tween(150, easing = SaasEaseOutExpo))
            badgePop.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
            delay(1800L)
            showDeltaBadge = false
        }
    }

    val personaInteraction = remember { MutableInteractionSource() }
    val agentInteraction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color(0xE60E0907), Color(0xBF170E0A))))
    ) {
        Column {
            Column(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                1.3.dp,
                                Brush.linearGradient(listOf(Color.White, Color(0xFFFB923C), Color(0xFFFDBA74)))
                            )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.velocareer_icon_fg),
                                contentDescription = "VeloCareer Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Spacer(modifier = Modifier.width(9.dp))
                        VeloCareerBrandWordmark(fontSize = 20.sp)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (checkedInToday) OsAmberDim.copy(alpha = 0.85f) else Color(0x8A241811),
                            border = BorderStroke(
                                1.dp,
                                if (checkedInToday) OsAmber.copy(alpha = 0.75f) else Color(0x45FFFFFF)
                            ),
                            modifier = Modifier
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "$streakCount day streak"
                                }
                                .testTag("top_streak_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (streakCount > 0 || checkedInToday) OsAmber else OsTextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "${streakCount}d",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (checkedInToday) OsAmber else OsTextPrimary
                                )
                            }
                        }

                        val isDemo = personaMode == PersonaMode.DEMO_AARAV
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .saasPressScale(personaInteraction)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    interactionSource = personaInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = if (isDemo) "Switch to Fresh profile" else "Switch to Demo profile",
                                    onClick = onTogglePersona
                                )
                                .testTag("persona_switch_button"),
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0x8A241811),
                            border = BorderStroke(
                                1.2.dp,
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.72f),
                                        if (isDemo) OsEmerald.copy(alpha = 0.7f) else Color(0x55FB923C)
                                    )
                                )
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isDemo) OsEmerald else OsAmber)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                AnimatedContent(
                                    targetState = if (isDemo) "Aarav" else "Fresh",
                                    transitionSpec = {
                                        (slideInVertically(tween(220, easing = SaasEaseOutExpo)) { it / 2 } + fadeIn()) togetherWith
                                            (slideOutVertically(tween(160)) { -it / 2 } + fadeOut())
                                    },
                                    label = "personaText"
                                ) { label ->
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OsTextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .saasPressScale(agentInteraction)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    interactionSource = agentInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = if (isAgentOpen) "Close Career Agent" else "Open Career Agent",
                                    onClick = onToggleAgent
                                )
                                .testTag("toggle_ai_agent_button"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (isAgentOpen) OsSilver else Color(0x9933190B),
                            border = BorderStroke(
                                1.3.dp,
                                Brush.linearGradient(listOf(Color.White, Color(0xFFFB923C), Color(0xFFFDBA74)))
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isAgentOpen) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isAgentOpen) OsCanvas else OsCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Agent",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAgentOpen) OsCanvas else OsSilver
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x78211610),
                        border = BorderStroke(
                            1.1.dp,
                            Brush.verticalGradient(listOf(Color(0x88FFFFFF), Color(0x33FB923C)))
                        ),
                        modifier = Modifier.weight(1.1f)
                    ) {
                        AnimatedContent(
                            targetState = targetRole,
                            transitionSpec = {
                                (slideInVertically(tween(260, easing = SaasEaseOutExpo)) { it / 2 } + fadeIn(tween(220))) togetherWith
                                    (slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(160)))
                            },
                            label = "roleFlip"
                        ) { role ->
                            Text(
                                text = role,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (role == "Undecided") OsTextSecondary else OsSilver,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("top_target_role_text")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.weight(0.9f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SaasVectorProgressRing(
                            progress = readinessPercent / 100f,
                            ringColor = if (readinessPercent >= 70) OsEmerald else OsCyan,
                            trackColor = Color(0x555C4030),
                            size = 24.dp,
                            strokeWidth = 3.dp
                        )
                        SaasAnimatedProgressBar(
                            progress = readinessPercent / 100f,
                            barColor = if (readinessPercent >= 70) OsEmerald else OsCyan,
                            trackColor = Color(0x662B1D16),
                            height = 6.dp,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedCounterText(
                            targetValue = readinessPercent,
                            suffix = "%",
                            color = if (readinessPercent >= 70) OsEmerald else OsTextPrimary,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = badgePop.value
                                    scaleY = badgePop.value
                                }
                                .testTag("top_readiness_percent")
                        )
                        AnimatedVisibility(
                            visible = showDeltaBadge,
                            enter = slideInVertically { it / 2 } + scaleIn(initialScale = 0.8f) + fadeIn(),
                            exit = slideOutVertically { -it / 2 } + fadeOut()
                        ) {
                            OsPillBadge(
                                text = "+$lastPositiveDelta%",
                                accentColor = OsEmerald,
                                backgroundColor = OsEmeraldDim
                            )
                        }
                        Icon(
                            imageVector = when (cloudSyncStatus) {
                                CloudSyncStatus.SYNCED -> Icons.Filled.CloudDone
                                CloudSyncStatus.SYNCING -> Icons.Filled.CloudSync
                                CloudSyncStatus.LOCAL_GUEST -> Icons.Filled.Smartphone
                                CloudSyncStatus.ERROR -> Icons.Filled.CloudOff
                            },
                            contentDescription = when (cloudSyncStatus) {
                                CloudSyncStatus.SYNCED -> "Synced to Cloud"
                                CloudSyncStatus.SYNCING -> "Syncing to Cloud"
                                CloudSyncStatus.LOCAL_GUEST -> "Guest Mode (On-Device)"
                                CloudSyncStatus.ERROR -> "Cloud sync error"
                            },
                            tint = when (cloudSyncStatus) {
                                CloudSyncStatus.SYNCED -> OsEmerald
                                CloudSyncStatus.SYNCING -> OsCyan
                                CloudSyncStatus.LOCAL_GUEST -> OsTextSecondary
                                CloudSyncStatus.ERROR -> OsRose
                            },
                            modifier = Modifier
                                .size(16.dp)
                                .testTag("cloud_sync_indicator")
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0x22FFFFFF), Color(0x66FB923C), Color(0x44FFFFFF), Color(0x22FFFFFF))
                        )
                    )
            )
        }
    }
}
