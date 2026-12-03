package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "CareerAiRepository"
private const val MODEL_NAME = "gemini-3.8-flash"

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

class CareerAiRepository {

    // 1. Discover Blueprint Schema
    private val careerPlanSchema = Schema.obj(
        properties = mapOf(
            "studentName" to Schema.string(description = "Friendly inferred student label or name if mentioned, else 'Student Builder'"),
            "collegeContext" to Schema.string(description = "Year, branch, and city/college summary extracted from prompt"),
            "targetRole" to Schema.string(description = "Clear, inspiring target job role title (2-4 words)"),
            "roleTagline" to Schema.string(description = "Punchy 1-line summary of what the role builds and avoids"),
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
                description = "Exactly 3 matching internship roles using exact skill names from the generated skills list",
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

    private val discoverModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = careerPlanSchema
            }
        )
    }

    // 2. Skill Quiz Schema
    private val quizSchema = Schema.obj(
        properties = mapOf(
            "question" to Schema.string(),
            "options" to Schema.array(items = Schema.string()),
            "correctIndex" to Schema.integer(),
            "explanation" to Schema.string()
        )
    )

    private val quizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
            }
        )
    }

    // 3. Project Verification Schema
    private val verifySchema = Schema.obj(
        properties = mapOf(
            "verified" to Schema.boolean(),
            "feedback" to Schema.string(),
            "polishedResumeBullet" to Schema.string()
        )
    )

    private val verifyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = verifySchema
            }
        )
    }

    // 4. Streaming Interview Prep Model
    private val streamingPrepModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_NAME)
    }

    // 5. AI Career Agent Schema (tool-like state updates)
    private val agentSchema = Schema.obj(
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

    private val agentModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = agentSchema
            }
        )
    }

    suspend fun generateCareerPlan(rawInterests: String, existingName: String): CareerState {
        val prompt = """
            You are VeloCareer, an elite college career architect for Indian & global engineering/tech students.
            A student shared their raw situation:
            "$rawInterests"
            
            Generate a hyper-personalized, practical VeloCareer blueprint:
            - Respect any explicit likes AND dislikes (if they hate CSS/frontend, DO NOT recommend frontend/CSS roles or skills).
            - Include 4 progressive roadmap milestones.
            - Include 3 concrete skills with 3 concise takeaways each and a 4-option multiple-choice readiness check (correctOptionIndex 0..3).
            - Include 2 exciting, realistic portfolio projects directly fusing their interests, each with a 3-step checklist and a metric-ready resume bullet.
            - Include 3 curated hackathons/open-source/competitions (favoring Indian ecosystem + global programs matching their location/domain).
            - Include 3 matching internship roles whose requiredSkills reuse the exact names of the 3 generated skills (plus 1 stretch skill if helpful) so skill-gap matching works seamlessly.
            - Keep existing student name "$existingName" unless they gave a name in the prompt.
        """.trimIndent()

        try {
            val response = withTimeout(60_000L) {
                discoverModel.generateContent(prompt)
            }
            val jsonText = response.text ?: throw IllegalStateException("Gemini returned an empty response.")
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
                val options = obj.getJSONArray("quizOptions").toStringList().ifEmpty {
                    listOf("Core concept", "Unrelated tool", "Deprecated pattern", "None")
                }
                val correctIdx = obj.optInt("correctOptionIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0))
                SkillModule(
                    id = "sk_${idx}_${UUID.randomUUID().toString().take(6)}",
                    name = obj.getString("name"),
                    category = obj.getString("category"),
                    summary = obj.getString("summary"),
                    keyTakeaways = obj.getJSONArray("keyTakeaways").toStringList(),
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
                val checklist = obj.getJSONArray("checklist").toStringList()
                PortfolioProject(
                    id = "pr_${idx}_${UUID.randomUUID().toString().take(6)}",
                    title = obj.getString("title"),
                    difficulty = obj.optString("difficulty", "Intermediate"),
                    description = obj.getString("description"),
                    techStack = obj.getJSONArray("techStack").toStringList(),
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
                    tags = obj.getJSONArray("tags").toStringList(),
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
                    requiredSkills = obj.getJSONArray("requiredSkills").toStringList(),
                    focusDomain = obj.getString("focusDomain"),
                    applied = false
                )
            }

            val studentName = root.optString("studentName").ifBlank { existingName }
            val collegeContext = root.optString("collegeContext").ifBlank { "Undergraduate Builder" }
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
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Discover plan generation timed out", e)
            throw IllegalStateException("VeloCareer blueprint generation timed out after 60s. Please retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Discover plan generation failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Failed to generate career blueprint.", e)
        }
    }

    suspend fun generateFreshQuiz(skillName: String, targetRole: String): QuizCheckResult {
        val prompt = """
            Create 1 sharp, practical 4-option multiple-choice readiness check question for a college student learning "$skillName" for the target role "$targetRole".
            Keep options concise and unambiguous. Provide correctIndex (0..3) and a 1-sentence explanation.
        """.trimIndent()
        try {
            val response = withTimeout(45_000L) {
                quizModel.generateContent(prompt)
            }
            val root = JSONObject(response.text ?: throw IllegalStateException("Empty quiz response."))
            val options = root.getJSONArray("options").toStringList()
            val idx = root.optInt("correctIndex", 0).coerceIn(0, (options.size - 1).coerceAtLeast(0))
            return QuizCheckResult(
                question = root.getString("question"),
                options = options,
                correctIndex = idx,
                explanation = root.getString("explanation")
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiz generation timed out", e)
            throw IllegalStateException("Quiz generation timed out.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiz generation failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Could not generate readiness check.", e)
        }
    }

    suspend fun verifyProject(
        project: PortfolioProject,
        buildNotes: String,
        targetRole: String
    ): ProjectVerificationResult {
        val prompt = """
            A student targeting "$targetRole" wants to verify their portfolio project:
            Project: ${project.title}
            Tech stack: ${project.techStack.joinToString(", ")}
            Checklist progress: ${project.completedSteps.count { it }}/${project.checklist.size} steps checked.
            Repo URL: ${project.repoUrl.ifBlank { "Not provided yet" }}
            Student verification notes: "$buildNotes"
            
            Evaluate whether they demonstrated enough implementation detail to verify completion (be encouraging for genuine technical notes; if notes are empty/trivial, still give constructive feedback and set verified=false unless checklist is all done or repo/notes show real work).
            Craft a crisp, metric-oriented polishedResumeBullet tailored to "$targetRole".
        """.trimIndent()
        try {
            val response = withTimeout(45_000L) {
                verifyModel.generateContent(prompt)
            }
            val root = JSONObject(response.text ?: throw IllegalStateException("Empty verification response."))
            return ProjectVerificationResult(
                verified = root.getBoolean("verified"),
                feedback = root.getString("feedback"),
                polishedResumeBullet = root.getString("polishedResumeBullet")
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Project verification timed out", e)
            throw IllegalStateException("AI verification timed out.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Project verification failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Project verification failed.", e)
        }
    }

    fun streamInterviewPrep(role: InternshipRole, state: CareerState): Flow<String> = flow {
        val missing = state.missingSkillsFor(role)
        val matched = state.matchedSkillsFor(role)
        val prompt = """
            You are an engineering hiring mentor preparing ${state.studentName} (${state.collegeContext}) for:
            Role: ${role.roleTitle} at ${role.company} (${role.focusDomain})
            Current Match Score: ${state.matchScoreFor(role)}%
            Matched Skills: ${matched.joinToString(", ").ifBlank { "Foundational skills" }}
            Missing Skill Gaps: ${missing.joinToString(", ").ifBlank { "None!" }}
            Completed Projects: ${state.projects.filter { it.completed }.joinToString { it.title }.ifBlank { "In-progress portfolio projects" }}
            
            Provide concise, high-signal interview prep with these exact sections:
            1. 3 Likely Technical Questions (tailored to ${role.company} & ${role.focusDomain})
            2. How to Pitch Your Projects (2 punchy talking points)
            3. 48-Hour Skill-Gap Bridge Plan (addressing: ${missing.joinToString(", ").ifBlank { "system depth & edge cases" }})
            Keep formatting clean with short bullet points and no fluff.
        """.trimIndent()

        try {
            val accumulated = StringBuilder()
            withTimeout(60_000L) {
                streamingPrepModel.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("Interview prep returned empty output.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Interview prep stream timed out", e)
            throw IllegalStateException("Interview prep timed out after 60s.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Interview prep stream failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Failed to stream interview prep.", e)
        }
    }

    suspend fun sendAgentMessage(userMessage: String, state: CareerState): AgentTurnResult {
        val recentHistory = state.agentMessages.takeLast(6).joinToString("\n") { msg ->
            "${if (msg.isUser) "Student" else "Agent"}: ${msg.text}"
        }
        val prompt = """
            You are the VeloCareer AI Career Agent (Module 8) embedded inside the student's workspace.
            You have direct tool-like control over the student's CareerState across all 7 modules.
            
            CURRENT LIVE CAREER STATE:
            ${state.toCompactContextSummary()}
            
            RECENT CONVERSATION:
            $recentHistory
            
            STUDENT'S NEW MESSAGE:
            "$userMessage"
            
            INSTRUCTIONS:
            - If the student says they finished/learned a skill (e.g., "Add Python to my learned skills", "I learned FastAPI"), emit MARK_SKILL_LEARNED (if it matches an existing skill in Skills above) or ADD_LEARNED_SKILL (if it's a new skill name like "Docker" or "Python"), putting the skill name in targetValue.
            - If the student says they finished/built/completed a project (e.g., "I just finished building my project", "Completed CricPulse"), emit COMPLETE_PROJECT with the project title or "" to complete the next incomplete project.
            - If they ask to unlock or advance the roadmap directly, emit UNLOCK_NEXT_ROADMAP.
            - If they ask to change their target role directly, emit UPDATE_TARGET_ROLE with the new role title.
            - If it's a question/advice request with no state change implied, emit actions: [] (or type NONE).
            - In "reply", be crisp, encouraging, specific to their state, and confirm exactly what modules updated if you emitted actions!
        """.trimIndent()

        try {
            val response = withTimeout(60_000L) {
                agentModel.generateContent(prompt)
            }
            val root = JSONObject(response.text ?: throw IllegalStateException("Agent returned empty response."))
            val reply = root.getString("reply")
            val actionsArr = root.optJSONArray("actions") ?: JSONArray()
            val commands = (0 until actionsArr.length()).mapNotNull { idx ->
                val obj = actionsArr.getJSONObject(idx)
                val typeStr = obj.optString("type", "NONE")
                val type = AgentActionType.entries.firstOrNull { it.name == typeStr } ?: AgentActionType.NONE
                if (type == AgentActionType.NONE) null
                else AgentActionCommand(type = type, targetValue = obj.optString("targetValue", "").trim())
            }
            return AgentTurnResult(reply = reply, commands = commands)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Agent turn timed out", e)
            throw IllegalStateException("AI Career Agent timed out after 60s. Please try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Agent turn failed", e)
            throw IllegalStateException(e.localizedMessage ?: "AI Career Agent request failed.", e)
        }
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { getString(it) }
    }
}
