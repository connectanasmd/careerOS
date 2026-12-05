package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.data.CareerState
import com.example.data.InputSanitizer
import com.example.data.PortfolioProject
import com.example.ui.components.MorphStepCard
import com.example.ui.components.OsCard
import com.example.ui.components.OsErrorBanner
import com.example.ui.components.OsPillBadge
import com.example.ui.components.OsSectionHeader
import com.example.ui.components.SaasAnimatedProgressBar
import com.example.ui.components.SaasEaseOutExpo
import com.example.ui.components.SaasStaggeredItem
import com.example.ui.components.SaasVectorProgressRing
import com.example.ui.components.saasPressScale
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsCyanDim
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsIndigo
import com.example.ui.theme.OsIndigoDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurfaceGlass
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary

@Composable
fun BuildScreen(
    careerState: CareerState,
    verifyingProjectId: String?,
    verifyError: String?,
    onToggleStep: (projectId: String, stepIdx: Int) -> Unit,
    onUpdateRepoUrl: (projectId: String, url: String) -> Unit,
    onVerifyWithAi: (projectId: String, notes: String) -> Unit,
    onMarkCompleted: (projectId: String) -> Unit,
    onGoToDiscover: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("build_list"),
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SaasStaggeredItem(index = 0) {
                OsSectionHeader(
                    module = CareerModule.BUILD,
                    badgeText = "${careerState.completedProjectsCount}/${careerState.projects.size} Shipped"
                )
            }
        }

        if (!verifyError.isNullOrBlank()) {
            item { OsErrorBanner(message = verifyError) }
        }

        if (careerState.projects.isEmpty()) {
            item {
                SaasStaggeredItem(index = 1) {
                    MorphStepCard(isActive = true) {
                        Text(
                            text = "No projects yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = OsTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Build a plan in Discover or switch to Demo.",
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
            itemsIndexed(careerState.projects, key = { _, p -> p.id }) { idx, project ->
                SaasStaggeredItem(index = idx + 1) {
                    PortfolioProjectCard(
                        project = project,
                        isVerifying = verifyingProjectId == project.id,
                        onToggleStep = { stepIdx -> onToggleStep(project.id, stepIdx) },
                        onUpdateRepoUrl = { url -> onUpdateRepoUrl(project.id, url) },
                        onVerifyWithAi = { notes -> onVerifyWithAi(project.id, notes) },
                        onMarkCompleted = { onMarkCompleted(project.id) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PortfolioProjectCard(
    project: PortfolioProject,
    isVerifying: Boolean,
    onToggleStep: (Int) -> Unit,
    onUpdateRepoUrl: (String) -> Unit,
    onVerifyWithAi: (String) -> Unit,
    onMarkCompleted: () -> Unit
) {
    var buildNotes by rememberSaveable(project.id) { mutableStateOf("") }
    val doneSteps = project.completedSteps.count { it }
    val totalSteps = project.checklist.size.coerceAtLeast(1)
    val buildProgress = if (project.completed) 1f else doneSteps.toFloat() / totalSteps

    MorphStepCard(
        isActive = !project.completed && doneSteps > 0,
        isCompleted = project.completed
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OsPillBadge(text = project.difficulty, accentColor = OsIndigo, backgroundColor = OsIndigoDim)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SaasVectorProgressRing(
                    progress = buildProgress,
                    ringColor = if (project.completed) OsEmerald else OsCyan,
                    trackColor = OsBorder,
                    size = 24.dp,
                    strokeWidth = 3.dp
                )
                if (project.completed) {
                    OsPillBadge(text = "Shipped", accentColor = OsEmerald, backgroundColor = OsEmeraldDim)
                } else {
                    OsPillBadge(text = "$doneSteps/$totalSteps steps", accentColor = OsCyan, backgroundColor = OsCyanDim)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        SaasAnimatedProgressBar(
            progress = buildProgress,
            barColor = if (project.completed) OsEmerald else OsCyan,
            trackColor = OsSurfaceGlass,
            height = 6.dp
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = project.title,
            style = MaterialTheme.typography.titleMedium,
            color = OsTextPrimary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = project.description,
            style = MaterialTheme.typography.bodySmall,
            color = OsTextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            project.techStack.take(4).forEach { tech ->
                OsPillBadge(text = tech, accentColor = OsCyan, backgroundColor = OsCyanDim)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        project.checklist.forEachIndexed { idx, step ->
            val checked = project.completedSteps.getOrElse(idx) { false }
            val stepInteraction = remember { MutableInteractionSource() }
            val stepColor by animateColorAsState(
                if (checked) OsTextPrimary else OsTextSecondary,
                tween(200),
                label = "stepColor"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .saasPressScale(stepInteraction, pressedScale = 0.985f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(
                        interactionSource = stepInteraction,
                        indication = null,
                        role = Role.Checkbox,
                        onClickLabel = if (checked) "Uncheck $step" else "Complete $step"
                    ) { onToggleStep(idx) }
                    .testTag("build_step_${project.id}_$idx"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(
                        checkedColor = OsEmerald,
                        uncheckedColor = OsBorder,
                        checkmarkColor = OsCanvas
                    )
                )
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodySmall,
                    color = stepColor
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        val repoUrlError = remember(project.repoUrl) {
            InputSanitizer.validateRepoUrl(project.repoUrl)
        }
        OutlinedTextField(
            value = project.repoUrl,
            onValueChange = onUpdateRepoUrl,
            placeholder = { Text("GitHub / Demo Link (https://...)", style = MaterialTheme.typography.bodySmall, color = OsTextMuted) },
            isError = repoUrlError != null,
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OsSilver,
                unfocusedBorderColor = OsBorder,
                errorBorderColor = com.example.ui.theme.OsRose,
                focusedTextColor = OsTextPrimary,
                unfocusedTextColor = OsTextPrimary,
                focusedContainerColor = OsCanvas.copy(alpha = 0.72f),
                unfocusedContainerColor = OsCanvas.copy(alpha = 0.72f)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("build_repo_input_${project.id}")
        )
        if (repoUrlError != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = repoUrlError,
                style = MaterialTheme.typography.labelSmall,
                color = com.example.ui.theme.OsRose,
                modifier = Modifier
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("build_repo_error_${project.id}")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = buildNotes,
            onValueChange = { buildNotes = InputSanitizer.sanitizeText(it, InputSanitizer.MAX_BUILD_NOTES_LENGTH, allowNewlines = true) },
            placeholder = { Text("What did you build? (Optional)", style = MaterialTheme.typography.bodySmall, color = OsTextMuted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = OsIndigo,
                unfocusedBorderColor = OsBorder,
                focusedTextColor = OsTextPrimary,
                unfocusedTextColor = OsTextPrimary,
                focusedContainerColor = OsCanvas.copy(alpha = 0.72f),
                unfocusedContainerColor = OsCanvas.copy(alpha = 0.72f)
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("build_notes_input_${project.id}")
        )

        AnimatedVisibility(
            visible = project.aiVerificationNote.isNotBlank(),
            enter = slideInVertically(tween(280, easing = SaasEaseOutExpo)) { 14 } + fadeIn(tween(200))
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = OsEmeraldDim,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = null,
                        tint = OsEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = project.aiVerificationNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = OsTextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val verifyInteraction = remember { MutableInteractionSource() }
            val completeInteraction = remember { MutableInteractionSource() }

            OutlinedButton(
                onClick = { onVerifyWithAi(buildNotes) },
                enabled = !isVerifying,
                interactionSource = verifyInteraction,
                border = BorderStroke(1.2.dp, OsBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .saasPressScale(verifyInteraction)
                    .minimumInteractiveComponentSize()
                    .testTag("verify_project_ai_${project.id}")
            ) {
                if (isVerifying) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = OsCyan)
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = OsCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("AI Verify", color = OsTextPrimary, fontWeight = FontWeight.Bold)
                }
            }

            Button(
                onClick = onMarkCompleted,
                enabled = !project.completed,
                interactionSource = completeInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OsSilver,
                    contentColor = OsCanvas,
                    disabledContainerColor = OsEmeraldDim,
                    disabledContentColor = OsEmerald
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1.1f)
                    .saasPressScale(completeInteraction)
                    .minimumInteractiveComponentSize()
                    .testTag("complete_project_${project.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(if (project.completed) "Done" else "Complete", fontWeight = FontWeight.Bold)
            }
        }
    }
}
