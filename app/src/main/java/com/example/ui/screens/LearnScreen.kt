package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CareerModule
import com.example.data.CareerState
import com.example.data.InputSanitizer
import com.example.data.SkillModule
import com.example.ui.components.MorphStepCard
import com.example.ui.components.OsErrorBanner
import com.example.ui.components.OsPillBadge
import com.example.ui.components.OsSectionHeader
import com.example.ui.components.SaasEaseOutExpo
import com.example.ui.components.SaasStaggeredItem
import com.example.ui.components.saasPressScale
import com.example.ui.theme.OsAmber
import com.example.ui.theme.OsBorder
import com.example.ui.theme.OsCanvas
import com.example.ui.theme.OsCyan
import com.example.ui.theme.OsCyanDim
import com.example.ui.theme.OsEmerald
import com.example.ui.theme.OsEmeraldDim
import com.example.ui.theme.OsRose
import com.example.ui.theme.OsRoseDim
import com.example.ui.theme.OsSilver
import com.example.ui.theme.OsSurface
import com.example.ui.theme.OsSurfaceGlass
import com.example.ui.theme.OsTextMuted
import com.example.ui.theme.OsTextPrimary
import com.example.ui.theme.OsTextSecondary

@Composable
fun LearnScreen(
    careerState: CareerState,
    quizLoadingSkillId: String?,
    quizError: String?,
    onMarkSkillLearned: (String) -> Unit,
    onAddCustomSkill: (String) -> Unit,
    onRefreshQuiz: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var customSkillInput by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("learn_list"),
        contentPadding = PaddingValues(start = 18.dp, top = 12.dp, end = 18.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SaasStaggeredItem(index = 0) {
                OsSectionHeader(
                    module = CareerModule.LEARN,
                    badgeText = "${careerState.learnedSkillsCount}/${careerState.skills.size} Learned"
                )
            }
        }

        item {
            SaasStaggeredItem(index = 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customSkillInput,
                        onValueChange = { customSkillInput = InputSanitizer.sanitizeText(it, InputSanitizer.MAX_SKILL_NAME_LENGTH) },
                        placeholder = {
                            Text(
                                text = "Add a skill you know (e.g. Docker)",
                                style = MaterialTheme.typography.bodySmall,
                                color = OsTextMuted
                            )
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = OsSilver,
                            unfocusedBorderColor = androidx.compose.ui.graphics.Color(0x55FFFFFF),
                            focusedTextColor = OsTextPrimary,
                            unfocusedTextColor = OsTextPrimary,
                            focusedContainerColor = androidx.compose.ui.graphics.Color(0x8C1A120D),
                            unfocusedContainerColor = androidx.compose.ui.graphics.Color(0x78140D0A)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_custom_skill_input")
                    )
                    val addInteraction = remember { MutableInteractionSource() }
                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .saasPressScale(addInteraction)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable(
                                interactionSource = addInteraction,
                                indication = null,
                                enabled = customSkillInput.isNotBlank(),
                                role = Role.Button,
                                onClickLabel = "Add custom learned skill"
                            ) {
                                val skill = customSkillInput
                                customSkillInput = ""
                                onAddCustomSkill(skill)
                            }
                            .testTag("add_custom_skill_button"),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = if (customSkillInput.isNotBlank()) OsSilver else androidx.compose.ui.graphics.Color(0x8C261A13),
                        border = BorderStroke(
                            1.3.dp,
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(
                                    androidx.compose.ui.graphics.Color(0xD9FFFFFF),
                                    androidx.compose.ui.graphics.Color(0x66FB923C)
                                )
                            )
                        )
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add learned skill",
                                tint = if (customSkillInput.isNotBlank()) OsCanvas else OsTextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!quizError.isNullOrBlank()) {
            item { OsErrorBanner(message = quizError) }
        }

        itemsIndexed(careerState.skills, key = { _, sk -> sk.id }) { idx, skill ->
            SaasStaggeredItem(index = idx + 2) {
                SkillMicroModuleCard(
                    skill = skill,
                    isQuizLoading = quizLoadingSkillId == skill.id,
                    onMarkLearned = { onMarkSkillLearned(skill.id) },
                    onRefreshQuiz = { onRefreshQuiz(skill.id) }
                )
            }
        }
    }
}

@Composable
private fun SkillMicroModuleCard(
    skill: SkillModule,
    isQuizLoading: Boolean,
    onMarkLearned: () -> Unit,
    onRefreshQuiz: () -> Unit
) {
    var expanded by rememberSaveable(skill.id) { mutableStateOf(false) }
    var selectedOption by rememberSaveable(skill.id, skill.quizQuestion) { mutableIntStateOf(-1) }
    val headerInteraction = remember { MutableInteractionSource() }

    MorphStepCard(
        isActive = expanded && !skill.learned,
        isCompleted = skill.learned
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .saasPressScale(headerInteraction, pressedScale = 0.985f)
                .clip(RoundedCornerShape(8.dp))
                .semantics {
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                }
                .clickable(
                    interactionSource = headerInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = if (expanded) "Collapse ${skill.name}" else "Expand ${skill.name}"
                ) { expanded = !expanded }
                .testTag("skill_header_${skill.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = skill.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = OsTextPrimary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${skill.category} • ${skill.estimatedMinutes}m",
                    style = MaterialTheme.typography.bodySmall,
                    color = OsTextSecondary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OsPillBadge(
                    text = if (skill.learned) "Learned" else "Start",
                    accentColor = if (skill.learned) OsEmerald else OsCyan,
                    backgroundColor = if (skill.learned) OsEmeraldDim else OsCyanDim
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = OsTextMuted
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(300, easing = SaasEaseOutExpo)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220, easing = SaasEaseOutExpo)) + fadeOut(tween(150))
        ) {
            Column(modifier = Modifier.padding(top = 14.dp)) {
                Text(
                    text = skill.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = OsTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))

                skill.keyTakeaways.take(2).forEach { bullet ->
                    Row(modifier = Modifier.padding(vertical = 2.dp)) {
                        Text(text = "• ", color = OsCyan, style = MaterialTheme.typography.bodySmall)
                        Text(text = bullet, color = OsTextPrimary, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OsCanvas.copy(alpha = 0.72f),
                    border = BorderStroke(1.2.dp, OsBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "QUICK CHECK",
                                style = MaterialTheme.typography.labelSmall,
                                color = OsCyan
                            )
                            TextButton(
                                onClick = onRefreshQuiz,
                                enabled = !isQuizLoading,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("refresh_quiz_${skill.id}")
                            ) {
                                if (isQuizLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = OsCyan
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = OsCyan,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("New Question", color = OsCyan, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Text(
                            text = skill.quizQuestion,
                            style = MaterialTheme.typography.titleSmall,
                            color = OsTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        skill.quizOptions.forEachIndexed { idx, opt ->
                            val isSelected = selectedOption == idx
                            val isCorrect = idx == skill.correctOptionIndex
                            val targetBg = when {
                                selectedOption == -1 -> OsSurfaceGlass
                                isSelected && isCorrect -> OsEmeraldDim
                                isSelected && !isCorrect -> OsRoseDim
                                isCorrect -> OsEmeraldDim.copy(alpha = 0.6f)
                                else -> OsSurfaceGlass
                            }
                            val targetBorder = when {
                                selectedOption == -1 -> OsBorder
                                isCorrect -> OsEmerald
                                isSelected -> OsRose
                                else -> OsBorder
                            }
                            val animBg by animateColorAsState(targetBg, tween(240), label = "optBg")
                            val animBorder by animateColorAsState(targetBorder, tween(240), label = "optBorder")
                            val optInteraction = remember { MutableInteractionSource() }

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .saasPressScale(optInteraction)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(
                                        interactionSource = optInteraction,
                                        indication = null,
                                        role = Role.RadioButton,
                                        onClickLabel = "Select answer: $opt"
                                    ) { selectedOption = idx }
                                    .testTag("quiz_option_${skill.id}_$idx"),
                                shape = RoundedCornerShape(10.dp),
                                color = animBg,
                                border = BorderStroke(1.2.dp, animBorder)
                            ) {
                                Text(
                                    text = opt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OsTextPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = selectedOption != -1,
                            enter = expandVertically(tween(240, easing = SaasEaseOutExpo)) + fadeIn(tween(200))
                        ) {
                            val passed = selectedOption == skill.correctOptionIndex
                            Text(
                                text = skill.quizExplanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (passed) OsEmerald else OsAmber,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }

                if (!skill.learned) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val learnInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onMarkLearned,
                        interactionSource = learnInteraction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OsSilver,
                            contentColor = OsCanvas
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .saasPressScale(learnInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("mark_skill_learned_${skill.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark as Learned", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
