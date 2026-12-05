package com.example.data

import com.google.firebase.ai.type.Schema
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class QuizCheckResult(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class ProjectVerificationResult(
    val verified: Boolean,
    val feedback: String,
    val polishedResumeBullet: String
)

enum class AgentActionType {
    NONE,
    MARK_SKILL_LEARNED,
    ADD_LEARNED_SKILL,
    COMPLETE_PROJECT,
    UNLOCK_NEXT_ROADMAP,
    UPDATE_TARGET_ROLE
}

data class AgentActionCommand(
    val type: AgentActionType,
    val targetValue: String
)

data class AgentTurnResult(
    val reply: String,
    val commands: List<AgentActionCommand>
)

/**
 * Abstraction over Firebase AI Logic so ViewModel and UI tests can inject deterministic fakes.
 */
interface CareerAiClient {
    suspend fun generateCareerPlan(rawInterests: String, existingName: String): CareerState
    suspend fun generateFreshQuiz(skillName: String, targetRole: String): QuizCheckResult
    suspend fun verifyProject(project: PortfolioProject, buildNotes: String, targetRole: String): ProjectVerificationResult
    fun streamInterviewPrep(role: InternshipRole, state: CareerState): Flow<String>
    suspend fun sendAgentMessage(userMessage: String, state: CareerState): AgentTurnResult
}

internal object CareerAiSchemas {
    val careerPlanSchema: Schema = Schema.obj(
        properties = mapOf(
            "studentName" to Schema.string(description = "Friendly inferred student label or name if mentioned, else 'Student Builder'"),
            "collegeContext" to Schema.string(description = "Class/year, stream/branch, and city/school/college summary extracted from prompt"),
            "targetRole" to Schema.string(description = "Clear, inspiring target job role or career path title (2-5 words)"),
            "roleTagline" to Schema.string(description = "Punchy 1-line summary of what the path builds and avoids"),
            "claritySummary" to Schema.string(description = "2-3 encouraging sentences explaining why this role bridges their interests and strengths"),
            "linkedInHeadline" to Schema.string(description = "Crisp student LinkedIn headline matching the target role"),
            "gitHubBio" to Schema.string(description = "Short technical GitHub profile bio"),
            "roadmap" to Schema.array(
                description = "Exactly 4 progressive career milestones",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "description" to Schema.string(),
                        "eta" to Schema.string(description = "Estimated timeline like 'Week 1', 'Week 2-3'"),
                        "linkedModule" to Schema.enumeration(listOf("LEARN", "BUILD", "OPPORTUNITIES", "INTERNSHIPS"))
                    )
                )
            ),
            "skills" to Schema.array(
                description = "Exactly 3 high-impact skills to learn",
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "category" to Schema.string(),
                        "summary" to Schema.string(),
                        "keyTakeaways" to Schema.array(items = Schema.string()),
                        "estimatedMinutes" to Schema.integer(),
                        "quizQuestion" to Schema.string(),
                        "quizOptions" to Schema.array(items = Schema.string()),
                        "correctOptionIndex" to Schema.integer(),
                        "quizExplanation" to Schema.string(),
                        "linkedResumeBullet" to Schema.string(description = "Impact-driven resume bullet added when this skill is learned")
                    )
                )
            ),
            "projects" to Schema.array(
                description = "Exactly 2 tailored portfolio projects combining their interests",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "difficulty" to Schema.string(),
                        "description" to Schema.string(),
                        "techStack" to Schema.array(items = Schema.string()),
                        "checklist" to Schema.array(items = Schema.string(), description = "3 concrete build steps"),
                        "resumeBullet" to Schema.string(description = "Metric-driven resume bullet point when completed")
                    )
                )
            ),
            "opportunities" to Schema.array(
                description = "Exactly 3 relevant Indian or global hackathons, open-source programs, or competitions",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(),
                        "organizer" to Schema.string(),
                        "category" to Schema.enumeration(listOf("Hackathon", "Open Source", "Competition")),
                        "locationMode" to Schema.string(),
                        "deadline" to Schema.string(),
                        "perks" to Schema.string(),
                        "tags" to Schema.array(items = Schema.string()),
                        "actionHint" to Schema.string()
                    )
                )
            ),
            "internships" to Schema.array(
                description = "Exactly 3 matching internship or early apprenticeship roles using exact skill names from the generated skills list",
                items = Schema.obj(
                    properties = mapOf(
                        "roleTitle" to Schema.string(),
                        "company" to Schema.string(),
                        "location" to Schema.string(),
                        "stipend" to Schema.string(),
                        "requiredSkills" to Schema.array(items = Schema.string()),
                        "focusDomain" to Schema.string()
                    )
                )
            )
        )
    )

    val quizSchema: Schema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string(),
            "options" to Schema.array(items = Schema.string()),
            "correctIndex" to Schema.integer(),
            "explanation" to Schema.string()
        )
    )

    val verifySchema: Schema = Schema.obj(
        properties = mapOf(
            "verified" to Schema.boolean(),
            "feedback" to Schema.string(),
            "polishedResumeBullet" to Schema.string()
        )
    )

    val agentSchema: Schema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(description = "Helpful, concise response grounded in the student's current CareerState and confirming any OS updates made"),
            "actions" to Schema.array(
                description = "Zero or more state mutations to apply across VeloCareer modules based on user request",
                items = Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            listOf(
                                "NONE",
                                "MARK_SKILL_LEARNED",
                                "ADD_LEARNED_SKILL",
                                "COMPLETE_PROJECT",
                                "UNLOCK_NEXT_ROADMAP",
                                "UPDATE_TARGET_ROLE"
                            )
                        ),
                        "targetValue" to Schema.string(
                            description = "Skill name, project title/keyword, or new target role name. Empty string if not applicable."
                        )
                    )
                )
            )
        )
    )
}

internal object CareerAiJsonParser {

    fun parseCareerPlan(jsonText: String, rawInterests: String, existingName: String): CareerState {
        val root = JSONObject(jsonText)

        val roadmapArr = root.getJSONArray("roadmap")
        val roadmap = (0 until roadmapArr.length()).map { idx ->
            val obj = roadmapArr.getJSONObject(idx)
            val moduleName = obj.optString("linkedModule", "LEARN")
            RoadmapNode(
                id = "rm_${idx}_${UUID.randomUUID().toString().take(6)}",
                stepNumber = idx + 1,
                title = obj.getString("title"),
                description = obj.getString("description"),
                eta = obj.getString("eta"),
                status = if (idx == 0) RoadmapStatus.ACTIVE else RoadmapStatus.LOCKED,
                linkedModule = CareerModule.entries.firstOrNull { it.name == moduleName }
                    ?: CareerModule.LEARN
            )
        }

        val skillsArr = root.getJSONArray("skills")
        val skills = (0 until skillsArr.length()).map { idx ->
            val obj = skillsArr.getJSONObject(idx)
            val options = obj.optJSONArray("quizOptions").toStringList().ifEmpty {
                listOf("Core concept", "Unrelated tool", "Deprecated pattern", "None")
            }
            val correctIdx = obj.optInt("correctOptionIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0))
            SkillModule(
                id = "sk_${idx}_${UUID.randomUUID().toString().take(6)}",
                name = obj.getString("name"),
                category = obj.getString("category"),
                summary = obj.getString("summary"),
                keyTakeaways = obj.optJSONArray("keyTakeaways").toStringList(),
                estimatedMinutes = obj.optInt("estimatedMinutes", 25).coerceIn(10, 90),
                quizQuestion = obj.getString("quizQuestion"),
                quizOptions = options,
                correctOptionIndex = correctIdx,
                quizExplanation = obj.optString("quizExplanation", "Verified core engineering principle."),
                learned = false,
                linkedResumeBullet = obj.getString("linkedResumeBullet")
            )
        }

        val projArr = root.getJSONArray("projects")
        val projects = (0 until projArr.length()).map { idx ->
            val obj = projArr.getJSONObject(idx)
            val checklist = obj.optJSONArray("checklist").toStringList()
            PortfolioProject(
                id = "pr_${idx}_${UUID.randomUUID().toString().take(6)}",
                title = obj.getString("title"),
                difficulty = obj.optString("difficulty", "Intermediate"),
                description = obj.getString("description"),
                techStack = obj.optJSONArray("techStack").toStringList(),
                checklist = checklist,
                completedSteps = checklist.map { false },
                resumeBullet = obj.getString("resumeBullet"),
                repoUrl = "",
                completed = false
            )
        }

        val oppArr = root.getJSONArray("opportunities")
        val opportunities = (0 until oppArr.length()).map { idx ->
            val obj = oppArr.getJSONObject(idx)
            OpportunityItem(
                id = "op_${idx}_${UUID.randomUUID().toString().take(6)}",
                title = obj.getString("title"),
                organizer = obj.getString("organizer"),
                category = obj.optString("category", "Hackathon"),
                locationMode = obj.getString("locationMode"),
                deadline = obj.getString("deadline"),
                perks = obj.getString("perks"),
                tags = obj.optJSONArray("tags").toStringList(),
                bookmarked = idx == 0,
                actionHint = obj.optString("actionHint")
            )
        }

        val intArr = root.getJSONArray("internships")
        val internships = (0 until intArr.length()).map { idx ->
            val obj = intArr.getJSONObject(idx)
            InternshipRole(
                id = "in_${idx}_${UUID.randomUUID().toString().take(6)}",
                roleTitle = obj.getString("roleTitle"),
                company = obj.getString("company"),
                location = obj.getString("location"),
                stipend = obj.getString("stipend"),
                requiredSkills = obj.optJSONArray("requiredSkills").toStringList(),
                focusDomain = obj.getString("focusDomain"),
                applied = false
            )
        }

        val studentName = root.optString("studentName").ifBlank { existingName }
        val collegeContext = root.optString("collegeContext").ifBlank { "Student Builder" }
        val targetRole = root.getString("targetRole")
        val roleTagline = root.getString("roleTagline")
        val claritySummary = root.getString("claritySummary")
        val linkedInHeadline = root.getString("linkedInHeadline")
        val gitHubBio = root.getString("gitHubBio")

        return CareerState(
            personaMode = PersonaMode.FRESH,
            studentName = studentName,
            collegeContext = collegeContext,
            rawInterestsInput = rawInterests,
            targetRole = targetRole,
            roleTagline = roleTagline,
            claritySummary = claritySummary,
            roadmap = roadmap,
            skills = skills,
            projects = projects,
            opportunities = opportunities,
            internships = internships,
            identity = ProfessionalIdentity(
                fullName = studentName,
                collegeLine = collegeContext,
                linkedInHeadline = linkedInHeadline,
                gitHubBio = gitHubBio,
                summary = claritySummary,
                resumeSkills = emptyList(),
                resumeBullets = emptyList()
            ),
            agentMessages = listOf(
                AgentMessage(
                    id = "disc_ready_${System.currentTimeMillis()}",
                    isUser = false,
                    text = "Blueprint locked for $targetRole! I generated 4 roadmap milestones, ${skills.size} micro-skills, ${projects.size} portfolio projects, and ${internships.size} matched internships. Mark a skill learned or tell me when you ship a project to sync your entire OS!"
                )
            )
        )
    }

    fun parseQuiz(jsonText: String): QuizCheckResult {
        val root = JSONObject(jsonText)
        val options = root.optJSONArray("options").toStringList().ifEmpty {
            listOf("Core principle", "Secondary option", "Unrelated tool", "None")
        }
        val idx = root.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0))
        return QuizCheckResult(
            question = root.getString("question"),
            options = options,
            correctIndex = idx,
            explanation = root.getString("explanation")
        )
    }

    fun parseVerify(jsonText: String): ProjectVerificationResult {
        val root = JSONObject(jsonText)
        return ProjectVerificationResult(
            verified = root.getBoolean("verified"),
            feedback = root.getString("feedback"),
            polishedResumeBullet = root.getString("polishedResumeBullet")
        )
    }

    fun parseAgentTurn(jsonText: String): AgentTurnResult {
        val root = JSONObject(jsonText)
        val reply = root.getString("reply")
        val actionsArr = root.optJSONArray("actions") ?: JSONArray()
        val commands = (0 until actionsArr.length()).mapNotNull { idx ->
            val obj = actionsArr.getJSONObject(idx)
            val typeStr = obj.optString("type", "NONE")
            val type = AgentActionType.entries.firstOrNull { it.name == typeStr } ?: AgentActionType.NONE
            if (type == AgentActionType.NONE) {
                null
            } else {
                AgentActionCommand(type = type, targetValue = obj.optString("targetValue", "").trim())
            }
        }
        return AgentTurnResult(reply = reply, commands = commands)
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { getString(it) }
    }
}
