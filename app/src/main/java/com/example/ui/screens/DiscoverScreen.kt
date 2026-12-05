package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.data.CareerPresets
import com.example.data.CareerState
import com.example.data.DailyStreakDoc
import com.example.data.PersonaMode
import com.example.ui.components.MorphStepCard
import com.example.ui.components.OsErrorBanner
import com.example.ui.components.OsSectionHeader
import com.example.ui.components.SaasPipelineTicker
import com.example.ui.components.SaasStaggeredItem
import com.example.ui.components.saasPressScale
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary
import com.example.viewmodel.DailyMicroGoal

private val compactPromptLabels = listOf(
    "Class 10 • Math + Tech" to CareerPresets.discoverStarterPrompts[0],
    "Python + Cricket" to CareerPresets.discoverStarterPrompts[1],
    "ECE + Drones" to CareerPresets.discoverStarterPrompts[2],
    "UI/UX + AI" to CareerPresets.discoverStarterPrompts[3],
    "SQL + Fintech" to CareerPresets.discoverStarterPrompts[4]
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
    isRefining: Boolean = false,
    sourceNote: String? = null,
    errorMessage: String?,
    onInterestsChange: (String) -> Unit,
    onGenerateBlueprint: (String) -> Unit,
    onLoadDemoAarav: () -> Unit,
    onCompleteDailyMicroGoal: () -> Unit,
    onNavigateToModule: (CareerModule) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("discover_list"),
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
                        text = "Share your class/year, subjects, or favorite topics.",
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
                                text = "e.g., Finished Class 10, love math & robotics — or 2nd year CSE, like Python",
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

                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        compactPromptLabels.forEachIndexed { idx, (shortLabel, fullPrompt) ->
                            val chipInteraction = remember { MutableInteractionSource() }
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .saasPressScale(chipInteraction)
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(
                                        interactionSource = chipInteraction,
                                        indication = null,
                                        enabled = !isLoading,
                                        role = Role.Button,
                                        onClickLabel = "Use prompt: $shortLabel"
                                    ) {
                                        onInterestsChange(fullPrompt)
                                    }
                                    .testTag("discover_chip_$idx"),
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0x8C241811),
                                border = BorderStroke(
                                    1.1.dp,
                                    Brush.linearGradient(listOf(Color(0xAAFFFFFF), Color(0x55FB923C)))
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OsTextPrimary
                                    )
                                }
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
                                    Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x4494A3B8)))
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

        item {
            SaasStaggeredItem(index = 2) {
                DiscoverTargetPathCard(
                    careerState = careerState,
                    isLoading = isLoading,
                    isRefining = isRefining,
                    sourceNote = sourceNote,
                    onNavigateToRoadmap = { onNavigateToModule(CareerModule.ROADMAP) }
                )
            }
        }

        item {
            SaasStaggeredItem(index = 3) {
                DailyStreakMoveCard(
                    dailyStreak = dailyStreak,
                    microGoal = microGoal,
                    isStreakSubmitting = isStreakSubmitting,
                    onCompleteDailyMicroGoal = onCompleteDailyMicroGoal,
                    onNavigateToModule = onNavigateToModule
                )
            }
        }
    }
}
