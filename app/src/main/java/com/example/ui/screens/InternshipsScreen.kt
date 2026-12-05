package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.data.CareerState
import com.example.data.InternshipRole
import com.example.ui.components.AnimatedCounterText
import com.example.ui.components.MorphStepCard
import com.example.ui.components.OsCard
import com.example.ui.components.OsErrorBanner
import com.example.ui.components.OsPillBadge
import com.example.ui.components.OsSectionHeader
import com.example.ui.components.SaasAnimatedProgressBar
import com.example.ui.components.SaasBouncingDots
import com.example.ui.components.SaasStaggeredItem
import com.example.ui.components.SaasVectorProgressRing
import com.example.ui.components.saasPressScale
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OsAmber
import com.example.ui.theme.OsAmberDim
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsCyanDim
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurfaceElevated
import com.example.ui.theme.OsSurfaceGlass
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InternshipsScreen(
    careerState: CareerState,
    interviewPrepRole: InternshipRole?,
    interviewPrepText: String,
    isInterviewPrepStreaming: Boolean,
    interviewPrepError: String?,
    onToggleApplied: (String) -> Unit,
    onOpenInterviewPrep: (InternshipRole) -> Unit,
    onCloseInterviewPrep: () -> Unit,
    onGoToDiscover: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sortedRoles = careerState.internships.sortedByDescending { careerState.matchScoreFor(it) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("internships_list"),
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SaasStaggeredItem(index = 0) {
                OsSectionHeader(
                    module = CareerModule.INTERNSHIPS,
                    badgeText = "Live Match"
                )
            }
        }

        if (sortedRoles.isEmpty()) {
            item {
                SaasStaggeredItem(index = 1) {
                    MorphStepCard(isActive = true) {
                        Text(
                            text = "No internships loaded",
                            style = MaterialTheme.typography.titleMedium,
                            color = OsTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Generate a plan in Discover or switch to Demo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OsTextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onGoToDiscover,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = androidx.compose.ui.graphics.Color(0x99301A0F),
                                contentColor = OsSilver
                            ),
                            border = BorderStroke(
                                1.3.dp,
                                androidx.compose.ui.graphics.Brush.linearGradient(
                                    listOf(
                                        androidx.compose.ui.graphics.Color(0xE6FFFFFF),
                                        androidx.compose.ui.graphics.Color(0x88FB923C)
                                    )
                                )
                            ),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Open Discover", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            itemsIndexed(sortedRoles, key = { _, role -> role.id }) { idx, role ->
                SaasStaggeredItem(
                    index = idx + 1,
                    modifier = Modifier.animateItem()
                ) {
                    InternshipMatchCard(
                        role = role,
                        matchPercent = careerState.matchScoreFor(role),
                        matchedSkills = careerState.matchedSkillsFor(role),
                        missingSkills = careerState.missingSkillsFor(role),
                        onToggleApplied = { onToggleApplied(role.id) },
                        onOpenInterviewPrep = { onOpenInterviewPrep(role) }
                    )
                }
            }
        }
    }

    if (interviewPrepRole != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onCloseInterviewPrep,
            sheetState = sheetState,
            containerColor = OsSurfaceElevated,
            contentColor = OsTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        OsPillBadge(text = "AI Interview Prep", accentColor = OsCyan, backgroundColor = OsCyanDim)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${interviewPrepRole.roleTitle} • ${interviewPrepRole.company}",
                            style = MaterialTheme.typography.titleMedium,
                            color = OsTextPrimary
                        )
                    }
                    IconButton(
                        onClick = onCloseInterviewPrep,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_interview_prep_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = OsTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!interviewPrepError.isNullOrBlank()) {
                    OsErrorBanner(message = interviewPrepError)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OsCanvas,
                    border = BorderStroke(1.2.dp, OsBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        if (isInterviewPrepStreaming && interviewPrepText.isBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SaasBouncingDots(dotColor = OsCyan)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Generating interview prep...",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OsTextSecondary
                                )
                            }
                        } else {
                            Text(
                                text = interviewPrepText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OsTextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InternshipMatchCard(
    role: InternshipRole,
    matchPercent: Int,
    matchedSkills: List<String>,
    missingSkills: List<String>,
    onToggleApplied: () -> Unit,
    onOpenInterviewPrep: () -> Unit
) {
    val matchColor = when {
        matchPercent >= 75 -> OsEmerald
        matchPercent >= 50 -> OsCyan
        else -> OsAmber
    }
    val matchBg = when {
        matchPercent >= 75 -> OsEmeraldDim
        matchPercent >= 50 -> OsCyanDim
        else -> OsAmberDim
    }

    MorphStepCard(
        isCompleted = role.applied,
        modifier = Modifier.testTag("internship_card_${role.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = role.roleTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = OsTextPrimary
                )
                Text(
                    text = "${role.company} • ${role.location} • ${role.stipend}",
                    style = MaterialTheme.typography.bodySmall,
                    color = OsTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SaasVectorProgressRing(
                    progress = matchPercent / 100f,
                    ringColor = matchColor,
                    trackColor = OsBorder,
                    size = 24.dp,
                    strokeWidth = 3.dp
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = matchBg
                ) {
                    AnimatedCounterText(
                        targetValue = matchPercent,
                        suffix = "%",
                        color = matchColor,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("internship_match_${role.id}")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        SaasAnimatedProgressBar(
            progress = matchPercent / 100f,
            barColor = matchColor,
            trackColor = OsSurfaceGlass,
            height = 6.dp
        )

        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            matchedSkills.forEach { sk ->
                OsPillBadge(text = "✓ $sk", accentColor = OsEmerald, backgroundColor = OsEmeraldDim)
            }
            missingSkills.forEach { sk ->
                OsPillBadge(text = "Learn: $sk", accentColor = OsAmber, backgroundColor = OsAmberDim)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val prepInteraction = remember { MutableInteractionSource() }
            val applyInteraction = remember { MutableInteractionSource() }

            OutlinedButton(
                onClick = onOpenInterviewPrep,
                interactionSource = prepInteraction,
                border = BorderStroke(1.2.dp, OsBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .saasPressScale(prepInteraction)
                    .minimumInteractiveComponentSize()
                    .testTag("interview_prep_${role.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = OsCyan,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text("AI Prep", color = OsTextPrimary, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onToggleApplied,
                interactionSource = applyInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (role.applied) OsEmerald else OsSilver,
                    contentColor = OsCanvas
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .saasPressScale(applyInteraction)
                    .minimumInteractiveComponentSize()
                    .testTag("apply_internship_${role.id}")
            ) {
                if (role.applied) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(if (role.applied) "Applied" else "Apply", fontWeight = FontWeight.Bold)
            }
        }
    }
}
