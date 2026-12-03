package com.example.data

import androidx.compose.runtime.Immutable
import kotlin.math.roundToInt

enum class CareerModule(
    val title: String,
    val shortLabel: String,
    val subtitle: String
) {
    DISCOVER("Discover", "Discover", "Career clarity & path finder"),
    ROADMAP("Roadmap", "Roadmap", "Interactive milestone tracker"),
    LEARN("Learn & Upskill", "Learn", "Micro-modules & AI checks"),
    BUILD("Build & Showcase", "Build", "Portfolio builder & verifier"),
    OPPORTUNITIES("Opportunities", "Explore", "Hackathons & open-source"),
    IDENTITY("Professional Identity", "Identity", "Live resume, LinkedIn & GitHub"),
    INTERNSHIPS("Internships & Jobs", "Jobs", "Live match scores & AI prep")
}

enum class PersonaMode(val label: String) {
    FRESH("Fresh Student"),
    DEMO_AARAV("Demo: Aarav")
}

enum class RoadmapStatus {
    COMPLETED,
    ACTIVE,
    LOCKED
}

@Immutable
data class RoadmapNode(
    val id: String,
    val stepNumber: Int,
    val title: String,
    val description: String,
    val eta: String,
    val status: RoadmapStatus,
    val linkedModule: CareerModule = CareerModule.LEARN
)

@Immutable
data class SkillModule(
    val id: String,
    val name: String,
    val category: String,
    val summary: String,
    val keyTakeaways: List<String>,
    val estimatedMinutes: Int,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val correctOptionIndex: Int,
    val quizExplanation: String,
    val learned: Boolean,
    val linkedResumeBullet: String
)

@Immutable
data class PortfolioProject(
    val id: String,
    val title: String,
    val difficulty: String,
    val description: String,
    val techStack: List<String>,
    val checklist: List<String>,
    val completedSteps: List<Boolean>,
    val resumeBullet: String,
    val repoUrl: String,
    val completed: Boolean,
    val aiVerificationNote: String = ""
)

@Immutable
data class OpportunityItem(
    val id: String,
    val title: String,
    val organizer: String,
    val category: String, // Hackathon, Open Source, Competition
    val locationMode: String,
    val deadline: String,
    val perks: String,
    val tags: List<String>,
    val bookmarked: Boolean = false,
    val actionHint: String = ""
)

@Immutable
data class InternshipRole(
    val id: String,
    val roleTitle: String,
    val company: String,
    val location: String,
    val stipend: String,
    val requiredSkills: List<String>,
    val focusDomain: String,
    val applied: Boolean = false
)

@Immutable
data class ProfessionalIdentity(
    val fullName: String,
    val collegeLine: String,
    val linkedInHeadline: String,
    val gitHubBio: String,
    val summary: String,
    val resumeSkills: List<String>,
    val resumeBullets: List<String>
)

@Immutable
data class AgentMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val appliedActions: List<String> = emptyList()
)

@Immutable
data class OsToastEvent(
    val id: Long,
    val title: String,
    val detail: String
)

@Immutable
data class CareerState(
    val personaMode: PersonaMode,
    val studentName: String,
    val collegeContext: String,
    val rawInterestsInput: String,
    val targetRole: String,
    val roleTagline: String,
    val claritySummary: String,
    val roadmap: List<RoadmapNode>,
    val skills: List<SkillModule>,
    val projects: List<PortfolioProject>,
    val opportunities: List<OpportunityItem>,
    val internships: List<InternshipRole>,
    val identity: ProfessionalIdentity,
    val agentMessages: List<AgentMessage>
) {
    val hasActivePlan: Boolean
        get() = targetRole.isNotBlank() && targetRole != "Undecided"

    val learnedSkillsCount: Int
        get() = skills.count { it.learned }

    val completedProjectsCount: Int
        get() = projects.count { it.completed }

    val completedRoadmapCount: Int
        get() = roadmap.count { it.status == RoadmapStatus.COMPLETED }

    /**
     * Live Career Readiness % computed deterministically across Roadmap, Learn, Build, and Clarity.
     */
    val readinessPercent: Int
        get() {
            if (!hasActivePlan && skills.isEmpty() && projects.isEmpty()) return 8
            val roleScore = if (hasActivePlan) 14f else 4f
            val skillScore = if (skills.isEmpty()) 0f else (learnedSkillsCount.toFloat() / skills.size) * 34f
            val projectScore = if (projects.isEmpty()) 0f else (completedProjectsCount.toFloat() / projects.size) * 32f
            val roadmapScore = if (roadmap.isEmpty()) 0f else {
                val weighted = roadmap.sumOf {
                    when (it.status) {
                        RoadmapStatus.COMPLETED -> 2L
                        RoadmapStatus.ACTIVE -> 1L
                        RoadmapStatus.LOCKED -> 0L
                    }
                }
                (weighted.toFloat() / (roadmap.size * 2f)) * 20f
            }
            return (roleScore + skillScore + projectScore + roadmapScore).roundToInt().coerceIn(5, 100)
        }

    fun learnedSkillTokens(): Set<String> =
        (skills.filter { it.learned }.map { it.name } + identity.resumeSkills)
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .toSet()

    fun matchedSkillsFor(role: InternshipRole): List<String> {
        val learned = learnedSkillTokens()
        return role.requiredSkills.filter { req ->
            val r = req.trim().lowercase()
            learned.any { l -> l == r || l.contains(r) || r.contains(l) }
        }
    }

    fun missingSkillsFor(role: InternshipRole): List<String> {
        val matched = matchedSkillsFor(role).toSet()
        return role.requiredSkills.filter { it !in matched }
    }

    fun matchScoreFor(role: InternshipRole): Int {
        if (role.requiredSkills.isEmpty()) return readinessPercent
        val matchedRatio = matchedSkillsFor(role).size.toFloat() / role.requiredSkills.size
        val projectBoost = (completedProjectsCount * 9).coerceAtMost(22)
        val roadmapBoost = (completedRoadmapCount * 4).coerceAtMost(12)
        val base = 22 + (matchedRatio * 52f).roundToInt() + projectBoost + roadmapBoost
        return base.coerceIn(18, 98)
    }

    fun toCompactContextSummary(): String = buildString {
        appendLine("Student: $studentName ($collegeContext)")
        appendLine("Persona Mode: ${personaMode.label}")
        appendLine("Target Role: $targetRole — $roleTagline")
        appendLine("Career Readiness: $readinessPercent%")
        appendLine("Roadmap:")
        roadmap.forEach { node ->
            appendLine("  - Step ${node.stepNumber} [${node.status}]: ${node.title}")
        }
        appendLine("Skills:")
        skills.forEach { s ->
            appendLine("  - ${s.name} (${if (s.learned) "LEARNED" else "TO LEARN"})")
        }
        appendLine("Projects:")
        projects.forEach { p ->
            appendLine("  - ${p.title} (${if (p.completed) "COMPLETED" else "IN PROGRESS"})")
        }
        appendLine("Resume Skills: ${identity.resumeSkills.joinToString(", ")}")
        appendLine("Internships:")
        internships.forEach { i ->
            appendLine("  - ${i.roleTitle} at ${i.company}: ${matchScoreFor(i)}% match (missing: ${missingSkillsFor(i).joinToString(", ")})")
        }
    }
}
