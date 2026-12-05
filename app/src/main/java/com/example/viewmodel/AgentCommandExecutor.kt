package com.example.viewmodel

import com.example.data.AgentActionCommand
import com.example.data.AgentActionType
import com.example.data.CareerState
import com.example.data.CareerStateEngine
import com.example.data.CustomSkillOutcome
import com.example.data.InputSanitizer
import com.example.data.PortfolioProject
import com.example.data.RoadmapStatus
import java.util.UUID

internal data class AgentExecutionResult(
    val nextState: CareerState,
    val appliedSummaries: List<String>,
    val toastTitle: String?,
    val toastDetail: String?
)

/**
 * Pure executor applying structured AI Career Agent tool commands across all VeloCareer modules.
 */
internal object AgentCommandExecutor {

    fun executeAll(initialState: CareerState, commands: List<AgentActionCommand>): AgentExecutionResult {
        if (commands.isEmpty()) {
            return AgentExecutionResult(initialState, emptyList(), null, null)
        }
        var working = initialState
        val summaries = mutableListOf<String>()
        var lastToastTitle: String? = null
        var lastToastDetail: String? = null

        commands.forEach { cmd ->
            when (cmd.type) {
                AgentActionType.MARK_SKILL_LEARNED -> {
                    val match = working.skills.firstOrNull {
                        !it.learned && (
                            it.name.equals(cmd.targetValue, ignoreCase = true) ||
                                it.name.contains(cmd.targetValue, ignoreCase = true) ||
                                cmd.targetValue.contains(it.name, ignoreCase = true)
                            )
                    } ?: working.skills.firstOrNull { !it.learned }

                    if (match != null) {
                        CareerStateEngine.markSkillLearned(working, match.id)?.let { outcome ->
                            working = outcome.nextState
                            summaries += "Learned ${outcome.skillName}"
                            lastToastTitle = "OS Sync: \"${outcome.skillName}\" Learned (+${outcome.deltaPercent}%)"
                            lastToastDetail = outcome.unlockedTitle?.let { "Roadmap unlocked \"$it\"" } ?: "Roadmap synced"
                        }
                    } else if (cmd.targetValue.isNotBlank()) {
                        val custom = CareerStateEngine.addOrLearnCustomSkill(working, cmd.targetValue)
                        if (custom is CustomSkillOutcome.AddedAndLearned) {
                            working = custom.nextState
                            summaries += "Added & learned ${custom.skillName}"
                            lastToastTitle = "OS Sync: \"${custom.skillName}\" Added (+${custom.deltaPercent}%)"
                            lastToastDetail = "Added to Resume & Synced"
                        }
                    }
                }

                AgentActionType.ADD_LEARNED_SKILL -> {
                    val skillName = cmd.targetValue.ifBlank { "Core Engineering" }
                    when (val outcome = CareerStateEngine.addOrLearnCustomSkill(working, skillName)) {
                        is CustomSkillOutcome.AddedAndLearned -> {
                            working = outcome.nextState
                            summaries += "Learned ${outcome.skillName}"
                            lastToastTitle = "OS Sync: \"${outcome.skillName}\" Added (+${outcome.deltaPercent}%)"
                            lastToastDetail = "Added to Resume & Synced"
                        }
                        is CustomSkillOutcome.LearnedExisting -> {
                            working = outcome.nextState
                            summaries += "Learned ${outcome.skillName}"
                            lastToastTitle = "OS Sync: \"${outcome.skillName}\" Learned (+${outcome.deltaPercent}%)"
                            lastToastDetail = "Roadmap synced"
                        }
                        is CustomSkillOutcome.AlreadyLearned,
                        CustomSkillOutcome.EmptyInput -> Unit
                    }
                }

                AgentActionType.COMPLETE_PROJECT -> {
                    val match = working.projects.firstOrNull {
                        !it.completed && cmd.targetValue.isNotBlank() &&
                            it.title.contains(cmd.targetValue, ignoreCase = true)
                    } ?: working.projects.firstOrNull { !it.completed }

                    val targetProject = if (match != null) {
                        match
                    } else {
                        val safeTitle = InputSanitizer.sanitizeText(cmd.targetValue, 80)
                            .ifBlank { "${working.targetRole} Capstone" }
                        val synthetic = PortfolioProject(
                            id = "proj_agent_${UUID.randomUUID().toString().take(6)}",
                            title = safeTitle,
                            difficulty = "Applied",
                            description = "Verified via AI Career Agent.",
                            techStack = working.identity.resumeSkills.take(3).ifEmpty { listOf("Git", "Systems") },
                            checklist = listOf("Design", "Build", "Verify"),
                            completedSteps = listOf(true, true, true),
                            resumeBullet = "Built and shipped $safeTitle verified inside VeloCareer.",
                            repoUrl = "",
                            completed = false
                        )
                        working = working.copy(projects = working.projects + synthetic)
                        synthetic
                    }
                    CareerStateEngine.markProjectCompleted(working, targetProject.id)?.let { outcome ->
                        working = outcome.nextState
                        summaries += "Completed ${outcome.projectTitle}"
                        lastToastTitle = "Project Shipped: ${outcome.projectTitle} (+${outcome.deltaPercent}%)"
                        lastToastDetail = "Impact bullet added to Resume • Synced"
                    }
                }

                AgentActionType.UNLOCK_NEXT_ROADMAP -> {
                    val nextActive = working.roadmap.firstOrNull { it.status == RoadmapStatus.ACTIVE }
                    if (nextActive != null) {
                        CareerStateEngine.completeRoadmapStep(working, nextActive.id)?.let { outcome ->
                            working = outcome.nextState
                            summaries += "Advanced Roadmap"
                            lastToastTitle = "Milestone Completed (+${outcome.deltaPercent}%)"
                            lastToastDetail = outcome.unlockedTitle?.let { "Unlocked next node: $it" } ?: "All milestones unlocked!"
                        }
                    }
                }

                AgentActionType.UPDATE_TARGET_ROLE -> {
                    val safeRole = InputSanitizer.sanitizeText(cmd.targetValue, 120).trim()
                    if (safeRole.isNotBlank()) {
                        val updatedIdentity = working.identity.copy(
                            linkedInHeadline = "${working.collegeContext} | Aspiring $safeRole"
                        )
                        working = working.copy(targetRole = safeRole, identity = updatedIdentity)
                        summaries += "Target Role -> $safeRole"
                        lastToastTitle = "Target Role Updated"
                        lastToastDetail = "Active role set to $safeRole across all modules."
                    }
                }

                AgentActionType.NONE -> Unit
            }
        }
        return AgentExecutionResult(working, summaries.distinct(), lastToastTitle, lastToastDetail)
    }
}
