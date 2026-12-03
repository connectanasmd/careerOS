package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.data.CareerPresets
import com.example.data.CareerState
import com.example.data.DailyStreakDoc
import com.example.data.PersonaMode
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.MorphStepCard
import com.example.ui.components.OsErrorBanner
import com.example.ui.components.OsPillBadge
import com.example.ui.components.OsSectionHeader
import com.example.ui.components.SaasEaseOutExpo
import com.example.ui.components.SaasPipelineTicker
import com.example.ui.components.SaasStaggeredItem
import com.example.ui.components.saasPressScale
import com.example.ui.theme.OsAmber
import com.example.ui.theme.OsAmberDim
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsCyanDim
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsIndigo
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary
import com.example.viewmodel.DailyMicroGoal
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val compactPromptLabels = listOf(
    "Python + Cricket" to CareerPresets.discoverStarterPrompts[0],
    "ECE + Drones" to CareerPresets.discoverStarterPrompts[1],
    "UI/UX + AI" to CareerPresets.discoverStarterPrompts[2],
    "SQL + Fintech" to CareerPresets.discoverStarterPrompts[3]
)

private val discoverPipelineSteps = listOf(
    "Reading interests...",
    "Finding best role...",
    "Creating 4 steps...",
    "Matching jobs..."
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverScreen(
    careerState: CareerState,
    dailyStreak: DailyStreakDoc,
    microGoal: DailyMicroGoal,
    isStreakSubmitting: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onInterestsChange: (String) -> Unit,
    onGenerateBlueprint: (String) -> Unit,
    onLoadDemoAarav: () -> Unit,
    onCompleteDailyMicroGoal: () -> Unit,
    onNavigateToModule: (CareerModule) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SaasStaggeredItem(index = 0) {
                OsSectionHeader(
                    module = CareerModule.DISCOVER,
                    badgeText = "AI Finder"
                )
            }
        }

        // Card 1: Simple Interests Prompt
        item {
            SaasStaggeredItem(index = 1) {
                MorphStepCard(isActive = !careerState.hasActivePlan) {
                    Text(
                        text = "What do you enjoy learning?",
                        style = MaterialTheme.typography.titleMedium,
                        color = OsTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Share your year, branch, or favorite topics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OsTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = careerState.rawInterestsInput,
                        onValueChange = onInterestsChange,
                        minLines = 2,
                        maxLines = 4,
                        placeholder = {
                            Text(
                                text = "e.g., 2nd year CSE, love Python & cricket stats, hate CSS",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OsTextMuted
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OsSilver,
                            unfocusedBorderColor = Color(0x55FFFFFF),
                            focusedTextColor = OsTextPrimary,
                            unfocusedTextColor = OsTextPrimary,
                            focusedContainerColor = Color(0x8A1A120D),
                            unfocusedContainerColor = Color(0x70140D0A)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discover_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        compactPromptLabels.forEach { (shortLabel, fullPrompt) ->
                            val chipInteraction = remember { MutableInteractionSource() }
                            Surface(
                                modifier = Modifier
                                    .saasPressScale(chipInteraction)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(
                                        interactionSource = chipInteraction,
                                        indication = null,
                                        enabled = !isLoading
                                    ) {
                                        onInterestsChange(fullPrompt)
                                    },
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0x8C241811),
                                border = BorderStroke(
                                    1.1.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xAAFFFFFF),
                                            Color(0x55FB923C)
                                        )
                                    )
                                )
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OsTextPrimary,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OsErrorBanner(message = errorMessage)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val genInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { onGenerateBlueprint(careerState.rawInterestsInput) },
                            enabled = !isLoading,
                            interactionSource = genInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OsSilver,
                                contentColor = OsCanvas
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .saasPressScale(genInteraction)
                                .minimumInteractiveComponentSize()
                                .testTag("discover_generate_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = OsCanvas
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                SaasPipelineTicker(
                                    steps = discoverPipelineSteps,
                                    color = OsCanvas,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Build My Plan", fontWeight = FontWeight.Bold)
                            }
                        }

                        if (careerState.personaMode == PersonaMode.FRESH) {
                            val demoInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = onLoadDemoAarav,
                                enabled = !isLoading,
                                interactionSource = demoInteraction,
                                border = BorderStroke(
                                    1.2.dp,
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0x99FFFFFF),
                                            Color(0x4494A3B8)
                                        )
                                    )
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .saasPressScale(demoInteraction)
                                    .minimumInteractiveComponentSize()
                                    .testTag("discover_demo_aarav_button")
                            ) {
                                Text("Demo", color = OsTextPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Morphing Target Path Summary
        item {
            SaasStaggeredItem(index = 2) {
                MorphStepCard(
                    isActive = careerState.hasActivePlan,
                    isCompleted = false
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CareerVectorConstellation(
                                isLockedOn = careerState.hasActivePlan,
                                isSpinningFast = isLoading
                            )
                            Text(
                                text = "YOUR TARGET PATH",
                                style = MaterialTheme.typography.labelSmall,
                                color = OsCyan
                            )
                        }
                        OsPillBadge(
                            text = if (careerState.hasActivePlan) "Ready" else "Waiting",
                            accentColor = if (careerState.hasActivePlan) OsEmerald else OsCyan,
                            backgroundColor = if (careerState.hasActivePlan) OsEmeraldDim else OsCyanDim
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    AnimatedContent(
                        targetState = careerState.targetRole,
                        transitionSpec = {
                            (slideInVertically(tween(280, easing = SaasEaseOutExpo)) { it / 3 } + fadeIn()) togetherWith
                                (slideOutVertically(tween(180)) { -it / 3 } + fadeOut())
                        },
                        label = "discoverTargetRole"
                    ) { role ->
                        Text(
                            text = role,
                            style = MaterialTheme.typography.headlineMedium,
                            color = OsTextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = careerState.roleTagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OsTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MinimalStatBox(
                            label = "Steps",
                            count = careerState.completedRoadmapCount,
                            total = careerState.roadmap.size,
                            modifier = Modifier.weight(1f)
                        )
                        MinimalStatBox(
                            label = "Skills",
                            count = careerState.learnedSkillsCount,
                            total = careerState.skills.size,
                            modifier = Modifier.weight(1f)
                        )
                        MinimalStatBox(
                            label = "Projects",
                            count = careerState.completedProjectsCount,
                            total = careerState.projects.size,
                            modifier = Modifier.weight(1f)
                        )
                        MinimalStatBox(
                            label = "Jobs",
                            count = careerState.internships.size,
                            total = null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    val navInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = { onNavigateToModule(CareerModule.ROADMAP) },
                        interactionSource = navInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0x992B1910),
                            contentColor = OsSilver
                        ),
                        border = BorderStroke(
                            1.2.dp,
                            Brush.linearGradient(
                                listOf(
                                    Color(0xB3FFFFFF),
                                    Color(0x77FB923C)
                                )
                            )
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .saasPressScale(navInteraction)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Next: View Roadmap", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = OsCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Card 3: Daily Streak & 5-Min Micro-Goal (Cloud-Synced)
        item {
            SaasStaggeredItem(index = 3) {
                MorphStepCard(
                    isActive = !microGoal.completedToday,
                    isCompleted = microGoal.completedToday,
                    modifier = Modifier.testTag("daily_streak_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Streak Flame",
                                tint = OsAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "TODAY'S 5-MIN MOVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = OsAmber
                            )
                        }
                        OsPillBadge(
                            text = "${dailyStreak.streakCount} Day Streak",
                            accentColor = if (microGoal.completedToday) OsEmerald else OsAmber,
                            backgroundColor = if (microGoal.completedToday) OsEmeraldDim else OsAmberDim
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = microGoal.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = OsTextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (microGoal.completedToday) {
                            "Checked in for today (${dailyStreak.totalCheckIns} total check-ins synced)."
                        } else {
                            "Complete your daily move and check in to grow your cloud streak."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = OsTextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val checkInInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onCompleteDailyMicroGoal,
                            enabled = !isStreakSubmitting && !microGoal.completedToday,
                            interactionSource = checkInInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (microGoal.completedToday) OsEmeraldDim else OsSilver,
                                contentColor = if (microGoal.completedToday) OsEmerald else OsCanvas,
                                disabledContainerColor = if (microGoal.completedToday) OsEmeraldDim else Color(0x6694A3B8),
                                disabledContentColor = if (microGoal.completedToday) OsEmerald else OsCanvas
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .saasPressScale(checkInInteraction)
                                .minimumInteractiveComponentSize()
                                .testTag("daily_streak_checkin_button")
                        ) {
                            if (isStreakSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = OsCanvas
                                )
                            } else {
                                Icon(
                                    imageVector = if (microGoal.completedToday) Icons.Filled.CheckCircle else Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (microGoal.completedToday) "Checked In" else "Check In",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (microGoal.module != CareerModule.DISCOVER) {
                            val jumpInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { onNavigateToModule(microGoal.module) },
                                interactionSource = jumpInteraction,
                                border = BorderStroke(
                                    1.2.dp,
                                    Brush.linearGradient(
                                        listOf(Color(0x99FFFFFF), Color(0x55FB923C))
                                    )
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .saasPressScale(jumpInteraction)
                                    .minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Open ${microGoal.module.shortLabel}",
                                    color = OsSilver,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CareerVectorConstellation(
    isLockedOn: Boolean,
    isSpinningFast: Boolean
) {
    val transition = rememberInfiniteTransition(label = "constellation")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isSpinningFast) 1600 else 6500,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val accent = if (isLockedOn) OsEmerald else OsCyan

    Canvas(modifier = Modifier.size(22.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.36f
        val rad = angle * (PI / 180.0)
        val dot1 = Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat())
        val dot2 = Offset(cx + (r * cos(rad + 2.1)).toFloat(), cy + (r * sin(rad + 2.1)).toFloat())

        drawCircle(
            color = accent.copy(alpha = 0.35f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawLine(
            color = accent.copy(alpha = 0.65f),
            start = Offset(cx, cy),
            end = dot1,
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = accent, radius = 3.2.dp.toPx(), center = Offset(cx, cy))
        drawCircle(color = OsIndigo, radius = 2.4.dp.toPx(), center = dot1)
        drawCircle(color = OsSilver, radius = 2.dp.toPx(), center = dot2)
    }
}

@Composable
private fun MinimalStatBox(
    label: String,
    count: Int,
    total: Int?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0x88211610),
        border = BorderStroke(
            1.1.dp,
            Brush.verticalGradient(
                listOf(
                    Color(0x88FFFFFF),
                    Color(0x28FB923C)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedCounterText(
                targetValue = count,
                suffix = if (total != null) "/$total" else "",
                color = OsTextPrimary,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = OsTextSecondary
            )
        }
    }
}
