package com.example.data

import java.util.UUID

sealed interface CustomSkillOutcome {
    data class LearnedExisting(val skillName: String, val deltaPercent: Int, val unlockedTitle: String?, val nextState: CareerState) : CustomSkillOutcome
    data class AlreadyLearned(val skillName: String) : CustomSkillOutcome
    data class AddedAndLearned(val skillName: String, val deltaPercent: Int, val unlockedTitle: String?, val nextState: CareerState) : CustomSkillOutcome
    data object EmptyInput : CustomSkillOutcome
}

data class SkillLearnOutcome(
    val skillName: String,
    val deltaPercent: Int,
    val unlockedTitle: String?,
    val nextState: CareerState
)

data class ProjectCompleteOutcome(
    val projectTitle: String,
    val deltaPercent: Int,
    val unlockedTitle: String?,
    val nextState: CareerState
)

data class RoadmapCompleteOutcome(
    val deltaPercent: Int,
    val unlockedTitle: String?,
    val nextState: CareerState
)

/**
 * Pure, deterministic state transition engine connecting Discover, Roadmap, Learn, Build,
 * Explore, Identity, and Internships in a single synchronized loop.
 */
object CareerStateEngine {

    fun markSkillLearned(current: CareerState, skillId: String): SkillLearnOutcome? {
        val targetSkill = current.skills.firstOrNull { it.id == skillId } ?: return null
        if (targetSkill.learned) return null

        val prevReadiness = current.readinessPercent
        val updatedSkills = current.skills.map {
            if (it.id == skillId) it.copy(learned = true) else it
        }
        val (updatedRoadmap, unlockedTitle) = advanceRoadmap(current.roadmap)
        val updatedIdentity = syncIdentity(
            base = current.identity,
            targetRole = current.targetRole,
            addedSkills = listOf(targetSkill.name),
            addedBullet = targetSkill.linkedResumeBullet
        )
        val nextState = current.copy(
            skills = updatedSkills,
            roadmap = updatedRoadmap,
            identity = updatedIdentity
        )
        return SkillLearnOutcome(
            skillName = targetSkill.name,
            deltaPercent = (nextState.readinessPercent - prevReadiness).coerceAtLeast(1),
            unlockedTitle = unlockedTitle,
            nextState = nextState
        )
    }

    fun addOrLearnCustomSkill(current: CareerState, rawSkillName: String): CustomSkillOutcome {
        val clean = InputSanitizer.sanitizeText(rawSkillName, InputSanitizer.MAX_SKILL_NAME_LENGTH).trim()
        if (clean.isBlank()) return CustomSkillOutcome.EmptyInput

        val existing = current.skills.firstOrNull {
            it.name.equals(clean, ignoreCase = true) ||
                it.name.contains(clean, ignoreCase = true) ||
                clean.contains(it.name, ignoreCase = true)
        }
        if (existing != null && !existing.learned) {
            val outcome = markSkillLearned(current, existing.id)
                ?: return CustomSkillOutcome.AlreadyLearned(existing.name)
            return CustomSkillOutcome.LearnedExisting(
                skillName = outcome.skillName,
                deltaPercent = outcome.deltaPercent,
                unlockedTitle = outcome.unlockedTitle,
                nextState = outcome.nextState
            )
        }
        if (existing != null && existing.learned) {
            return CustomSkillOutcome.AlreadyLearned(existing.name)
        }

        val prevReadiness = current.readinessPercent
        val newSkill = SkillModule(
            id = "sk_custom_${UUID.randomUUID().toString().take(6)}",
            name = clean,
            category = "Custom Upskill",
            summary = "Self-added core competency aligned with ${current.targetRole}.",
            keyTakeaways = listOf(
                "Applied $clean fundamentals in practical workflows",
                "Verified readiness for ${current.targetRole} technical interviews"
            ),
            estimatedMinutes = 20,
            quizQuestion = "How does $clean strengthen your ${current.targetRole} portfolio?",
            quizOptions = listOf(
                "Directly expands deliverable capabilities and closes internship skill gaps",
                "Only useful for non-technical tasks",
                "Has no impact on production systems",
                "Replaces version control"
            ),
            correctOptionIndex = 0,
            quizExplanation = "Verified competencies in $clean directly raise your live internship match score.",
            learned = true,
            linkedResumeBullet = "Applied $clean engineering practices to build scalable solutions aligned with ${current.targetRole}."
        )
        val (updatedRoadmap, unlockedTitle) = advanceRoadmap(current.roadmap)
        val updatedIdentity = syncIdentity(
            base = current.identity,
            targetRole = current.targetRole,
            addedSkills = listOf(clean),
            addedBullet = newSkill.linkedResumeBullet
        )
        val nextState = current.copy(
            skills = current.skills + newSkill,
            roadmap = updatedRoadmap,
            identity = updatedIdentity
        )
        return CustomSkillOutcome.AddedAndLearned(
            skillName = clean,
            deltaPercent = (nextState.readinessPercent - prevReadiness).coerceAtLeast(1),
            unlockedTitle = unlockedTitle,
            nextState = nextState
        )
    }

    fun toggleProjectStep(current: CareerState, projectId: String, stepIndex: Int): CareerState {
        val updated = current.projects.map { proj ->
            if (proj.id == projectId && stepIndex in proj.completedSteps.indices) {
                val mutable = proj.completedSteps.toMutableList()
                mutable[stepIndex] = !mutable[stepIndex]
                proj.copy(completedSteps = mutable)
            } else proj
        }
        return current.copy(projects = updated)
    }

    fun updateProjectRepoUrl(current: CareerState, projectId: String, rawUrl: String): CareerState {
        val cleanUrl = InputSanitizer.sanitizeRepoUrlInput(rawUrl)
        val updated = current.projects.map { proj ->
            if (proj.id == projectId) proj.copy(repoUrl = cleanUrl) else proj
        }
        return current.copy(projects = updated)
    }

    fun markProjectCompleted(
        current: CareerState,
        projectId: String,
        polishedBullet: String? = null,
        verificationNote: String? = null
    ): ProjectCompleteOutcome? {
        val targetProject = current.projects.firstOrNull { it.id == projectId } ?: return null
        if (targetProject.completed && polishedBullet == null) return null

        val prevReadiness = current.readinessPercent
        val finalBullet = polishedBullet?.takeIf { it.isNotBlank() } ?: targetProject.resumeBullet
        val updatedProjects = current.projects.map { proj ->
            if (proj.id == projectId) {
                proj.copy(
                    completed = true,
                    completedSteps = proj.checklist.map { true },
                    resumeBullet = finalBullet,
                    aiVerificationNote = verificationNote ?: proj.aiVerificationNote
                )
            } else proj
        }
        val (updatedRoadmap, unlockedTitle) = advanceRoadmap(current.roadmap)
        val updatedIdentity = syncIdentity(
            base = current.identity,
            targetRole = current.targetRole,
            addedSkills = targetProject.techStack,
            addedBullet = finalBullet
        )
        val nextState = current.copy(
            projects = updatedProjects,
            roadmap = updatedRoadmap,
            identity = updatedIdentity
        )
        return ProjectCompleteOutcome(
            projectTitle = targetProject.title,
            deltaPercent = (nextState.readinessPercent - prevReadiness).coerceAtLeast(1),
            unlockedTitle = unlockedTitle,
            nextState = nextState
        )
    }

    fun completeRoadmapStep(current: CareerState, nodeId: String): RoadmapCompleteOutcome? {
        val idx = current.roadmap.indexOfFirst { it.id == nodeId }
        if (idx == -1) return null
        val node = current.roadmap[idx]
        if (node.status == RoadmapStatus.LOCKED || node.status == RoadmapStatus.COMPLETED) return null

        val prevReadiness = current.readinessPercent
        var unlockedNext: String? = null
        val updatedRoadmap = current.roadmap.mapIndexed { i, item ->
            when {
                i == idx -> item.copy(status = RoadmapStatus.COMPLETED)
                i == idx + 1 && item.status == RoadmapStatus.LOCKED -> {
                    unlockedNext = item.title
                    item.copy(status = RoadmapStatus.ACTIVE)
                }
                else -> item
            }
        }
        val nextState = current.copy(roadmap = updatedRoadmap)
        return RoadmapCompleteOutcome(
            deltaPercent = (nextState.readinessPercent - prevReadiness).coerceAtLeast(1),
            unlockedTitle = unlockedNext,
            nextState = nextState
        )
    }

    fun toggleOpportunityBookmark(current: CareerState, opportunityId: String): CareerState =
        current.copy(
            opportunities = current.opportunities.map {
                if (it.id == opportunityId) it.copy(bookmarked = !it.bookmarked) else it
            }
        )

    fun toggleInternshipApplied(current: CareerState, roleId: String): Pair<CareerState, InternshipRole?> {
        val target = current.internships.firstOrNull { it.id == roleId } ?: return current to null
        val nextApplied = !target.applied
        val updated = current.internships.map {
            if (it.id == roleId) it.copy(applied = nextApplied) else it
        }
        return current.copy(internships = updated) to (if (nextApplied) target else null)
    }

    fun computeNextDailyStreak(
        prev: DailyStreakDoc,
        promptTitle: String,
        todayIso: String,
        yesterdayIso: String
    ): DailyStreakDoc {
        val alreadyDone = prev.lastCheckInDate == todayIso
        val nextStreak = when {
            alreadyDone -> prev.streakCount.coerceAtLeast(1)
            prev.lastCheckInDate == yesterdayIso -> prev.streakCount + 1
            else -> 1
        }
        val nextTotal = if (alreadyDone) prev.totalCheckIns.coerceAtLeast(1) else prev.totalCheckIns + 1
        return DailyStreakDoc(
            id = prev.id.ifBlank { "local" },
            userId = prev.userId.ifBlank { "guest" },
            streakCount = nextStreak,
            lastCheckInDate = todayIso,
            lastPromptTitle = promptTitle,
            totalCheckIns = nextTotal
        )
    }

    fun advanceRoadmap(roadmap: List<RoadmapNode>): Pair<List<RoadmapNode>, String?> {
        if (roadmap.isEmpty()) return roadmap to null
        val activeIndex = roadmap.indexOfFirst { it.status == RoadmapStatus.ACTIVE }
        val firstLockedIndex = roadmap.indexOfFirst { it.status == RoadmapStatus.LOCKED }

        var unlockedTitle: String? = null
        val updated = roadmap.mapIndexed { index, node ->
            when {
                index == activeIndex -> node.copy(status = RoadmapStatus.COMPLETED)
                index == firstLockedIndex -> {
                    unlockedTitle = node.title
                    node.copy(status = RoadmapStatus.ACTIVE)
                }
                else -> node
            }
        }
        return updated to unlockedTitle
    }

    fun syncIdentity(
        base: ProfessionalIdentity,
        targetRole: String,
        addedSkills: List<String>,
        addedBullet: String
    ): ProfessionalIdentity {
        val mergedSkills = (base.resumeSkills + addedSkills)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }

        val mergedBullets = if (addedBullet.isNotBlank() && base.resumeBullets.none { it.equals(addedBullet, ignoreCase = true) }) {
            base.resumeBullets + addedBullet
        } else {
            base.resumeBullets
        }

        val topSkillHighlight = mergedSkills.take(3).joinToString(" • ")
        val newHeadline = if (targetRole != "Undecided" && topSkillHighlight.isNotBlank()) {
            "${base.collegeLine} | $targetRole | $topSkillHighlight"
        } else {
            base.linkedInHeadline
        }
        val newBio = if (topSkillHighlight.isNotBlank()) {
            "Building toward $targetRole • Stack: $topSkillHighlight"
        } else {
            base.gitHubBio
        }

        return base.copy(
            resumeSkills = mergedSkills,
            resumeBullets = mergedBullets,
            linkedInHeadline = newHeadline,
            gitHubBio = newBio
        )
    }
}
