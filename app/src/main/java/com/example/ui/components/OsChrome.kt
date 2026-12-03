package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CareerModule
import com.example.data.OsToastEvent
import com.example.data.PersonaMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OsAmber
import com.example.ui.theme.OsAmberDim
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsRose
import com.example.ui.theme.OsRoseDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurfaceSolid
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary
import com.example.viewmodel.CloudSyncStatus
import kotlinx.coroutines.delay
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
fun OsCard(
    modifier: Modifier = Modifier,
    borderColor: Color = OsBorder,
    backgroundColor: Color = Color.Transparent,
    content: @Composable ColumnScope.() -> Unit
) {
    val isHighlighted = borderColor != OsBorder
    LiquidGlassCardBox(
        isActive = isHighlighted,
        isCompleted = false,
        cornerRadius = 20.dp,
        modifier = modifier,
        content = content
    )
}

@Composable
fun OsPillBadge(
    text: String,
    accentColor: Color = OsCyan,
    backgroundColor: Color = Color(0x9926160E),
    modifier: Modifier = Modifier
) {
    val animBg by animateColorAsState(targetValue = backgroundColor.copy(alpha = 0.78f), animationSpec = tween(240), label = "pillBg")
    val animFg by animateColorAsState(targetValue = accentColor, animationSpec = tween(240), label = "pillFg")
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = animBg,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.55f),
                    accentColor.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.25f)
                )
            )
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = animFg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun OsSectionHeader(
    module: CareerModule,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "STEP ${module.ordinal + 1} OF 7",
                style = MaterialTheme.typography.labelSmall,
                color = OsCyan
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = module.title,
                style = MaterialTheme.typography.headlineMedium,
                color = OsTextPrimary
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(10.dp))
            AnimatedContent(
                targetState = badgeText,
                transitionSpec = {
                    (scaleIn(initialScale = 0.88f) + fadeIn(tween(180))) togetherWith
                        (scaleOut(targetScale = 0.88f) + fadeOut(tween(140)))
                },
                label = "headerBadge"
            ) { badge ->
                OsPillBadge(
                    text = badge,
                    accentColor = OsSilver,
                    backgroundColor = Color(0x8A261811)
                )
            }
        }
    }
}

@Composable
fun OsErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = OsRoseDim.copy(alpha = 0.85f),
        border = BorderStroke(1.2.dp, OsRose.copy(alpha = 0.65f))
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = OsRose,
            modifier = Modifier.padding(12.dp)
        )
    }
}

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
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xE60E0907),
                        Color(0xBF170E0A)
                    )
                )
            )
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
                    // Liquid Glass App Logo + Name
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(34.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            border = BorderStroke(
                                1.3.dp,
                                Brush.linearGradient(
                                    listOf(Color.White, Color(0xFFFB923C), Color(0xFFFDBA74))
                                )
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
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "VeloCareer",
                            style = MaterialTheme.typography.titleMedium,
                            color = OsTextPrimary
                        )
                    }

                    // Streak Flame Pill + Persona + Agent Pills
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
                            modifier = Modifier.testTag("top_streak_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = "Daily Streak",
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
                                    onClick = onToggleAgent
                                )
                                .testTag("toggle_ai_agent_button"),
                            shape = RoundedCornerShape(999.dp),
                            color = if (isAgentOpen) OsSilver else Color(0x9933190B),
                            border = BorderStroke(
                                1.3.dp,
                                Brush.linearGradient(
                                    listOf(Color.White, Color(0xFFFB923C), Color(0xFFFDBA74))
                                )
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isAgentOpen) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                    contentDescription = "Toggle AI Career Agent",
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
                            listOf(
                                Color(0x22FFFFFF),
                                Color(0x66FB923C),
                                Color(0x44FFFFFF),
                                Color(0x22FFFFFF)
                            )
                        )
                    )
            )
        }
    }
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
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xD9140E0B), Color(0xC90B0806))
                )
            )
    ) {
        Surface(
            modifier = Modifier.fillMaxHeight().fillMaxWidth(),
            color = Color.Transparent,
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x28FB923C)))
            )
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
                    val selected = module == activeModule
                    val interaction = remember { MutableInteractionSource() }
                    val corner by animateDpAsState(
                        if (selected) 16.dp else 12.dp,
                        tween(260, easing = SaasEaseOutExpo),
                        label = "railCorner"
                    )
                    val iconPop = remember { Animatable(1f) }
                    LaunchedEffect(selected) {
                        if (selected) {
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
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) { onSelectModule(module) }
                            .testTag("nav_rail_${module.name.lowercase()}"),
                        shape = RoundedCornerShape(corner),
                        color = Color.Transparent,
                        border = if (selected) {
                            BorderStroke(
                                1.2.dp,
                                Brush.linearGradient(listOf(Color.White, Color(0xFFFB923C), Color(0xFFFDBA74)))
                            )
                        } else null
                    ) {
                        Box(
                            modifier = Modifier.background(
                                if (selected) {
                                    Brush.verticalGradient(
                                        listOf(Color(0xF5FFFFFF), Color(0xE0FFEDD5), Color(0xC8FED7AA))
                                    )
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
                                    imageVector = moduleIcon(module, selected),
                                    contentDescription = module.title,
                                    tint = if (selected) OsCanvas else OsTextSecondary,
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
                                    color = if (selected) OsCanvas else OsTextSecondary,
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
 * Floating Sliding Liquid-Glass Droplet Dock:
 * A single continuous frosted iridescent droplet bubble glides horizontally with spring
 * stretch physics across all 7 VeloCareer modules.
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

        // Dynamic fluid stretch during horizontal glide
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
                Brush.linearGradient(
                    listOf(
                        Color(0xE6FFFFFF),
                        Color(0x88FB923C),
                        Color(0x66FDBA74),
                        Color(0xCCFFFFFF)
                    )
                )
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC2E1D13),
                                Color(0xE0140C08),
                                Color(0xD421150E)
                            )
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                        .padding(horizontal = 7.dp, vertical = 6.dp)
                ) {
                    // Sliding continuous Liquid Glass Droplet indicator behind tabs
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
                                Brush.linearGradient(
                                    listOf(
                                        Color.White,
                                        Color(0xFFFB923C),
                                        Color(0xFFFDBA74),
                                        Color.White
                                    )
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
                                                Color(0xD4FED7AA)
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CareerModule.entries.forEach { module ->
                            val selected = module == activeModule
                            val interaction = remember { MutableInteractionSource() }
                            val iconBounce = remember { Animatable(1f) }
                            LaunchedEffect(selected) {
                                if (selected) {
                                    iconBounce.animateTo(1.18f, tween(130, easing = SaasEaseOutExpo))
                                    iconBounce.animateTo(
                                        1f,
                                        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium)
                                    )
                                }
                            }

                            val fgColor by animateColorAsState(
                                targetValue = if (selected) OsCanvas else OsTextSecondary,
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
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null
                                    ) { onSelectModule(module) }
                                    .testTag("nav_dock_${module.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = moduleIcon(module, selected),
                                        contentDescription = module.title,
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
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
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

@Composable
fun OsToastBanner(
    toast: OsToastEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(
            initialOffsetY = { -it },
            animationSpec = tween(320, easing = SaasEaseOutExpo)
        ) + fadeIn(tween(220)),
        exit = slideOutVertically(
            targetOffsetY = { -it },
            animationSpec = tween(220)
        ) + fadeOut(tween(180)),
        modifier = modifier
    ) {
        if (toast != null) {
            var timerStarted by remember(toast.id) { mutableStateOf(false) }
            LaunchedEffect(toast.id) { timerStarted = true }
            val countdownProgress by animateFloatAsState(
                targetValue = if (timerStarted) 0f else 1f,
                animationSpec = tween(durationMillis = 4400),
                label = "toastCountdown"
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("os_sync_toast"),
                shape = RoundedCornerShape(18.dp),
                color = OsSurfaceSolid.copy(alpha = 0.94f),
                border = BorderStroke(
                    1.4.dp,
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.7f), OsEmerald, Color(0xFFFB923C)))
                ),
                shadowElevation = 10.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(OsEmeraldDim),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = OsEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = toast.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = OsTextPrimary
                            )
                            Text(
                                text = toast.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = OsTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss notification",
                                tint = OsTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    SaasChainReactionRow(
                        eventId = toast.id,
                        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth(countdownProgress)
                            .height(2.5.dp)
                            .background(OsEmerald)
                    )
                }
            }
        }
    }
}
