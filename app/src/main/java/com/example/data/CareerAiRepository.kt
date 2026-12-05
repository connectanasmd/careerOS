package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "CareerAiRepository"
private const val PRIMARY_BLUEPRINT_MODEL = "gemini-4-hydrogen"
private const val FAST_LITE_MODEL = "gemini-3.5-flash-lite"

private const val BLUEPRINT_PRIMARY_TIMEOUT_MS = 25_000L
private const val BLUEPRINT_FALLBACK_TIMEOUT_MS = 35_000L
private const val FAST_PRIMARY_TIMEOUT_MS = 20_000L
private const val FAST_FALLBACK_TIMEOUT_MS = 30_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

/**
 * Firebase AI Logic (Gemini) repository tuned for low-latency mobile UX:
 * - Uses ThinkingLevel.MINIMAL on gemini-3.5-flash-lite for snappy interactive turns (agent, quiz, verify, prep)
 * - Uses ThinkingLevel.LOW on gemini-4-hydrogen with automatic gemini-3.5-flash-lite failover for full blueprints
 * - Streams every response via generateContentStream() to slash Time-to-First-Token
 */
class CareerAiRepository : CareerAiClient {

    private fun jsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        tokens: Int
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = tokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun textModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val discoverPrimary by lazy {
        jsonModel(PRIMARY_BLUEPRINT_MODEL, ThinkingLevel.LOW, CareerAiSchemas.careerPlanSchema, 8192)
    }
    private val discoverFallback by lazy {
        jsonModel(FAST_LITE_MODEL, ThinkingLevel.MINIMAL, CareerAiSchemas.careerPlanSchema, 8192)
    }

    private val quizPrimary by lazy {
        jsonModel(FAST_LITE_MODEL, ThinkingLevel.MINIMAL, CareerAiSchemas.quizSchema, 2048)
    }
    private val quizFallback by lazy {
        jsonModel(PRIMARY_BLUEPRINT_MODEL, ThinkingLevel.LOW, CareerAiSchemas.quizSchema, 2048)
    }

    private val verifyPrimary by lazy {
        jsonModel(FAST_LITE_MODEL, ThinkingLevel.MINIMAL, CareerAiSchemas.verifySchema, 2048)
    }
    private val verifyFallback by lazy {
        jsonModel(PRIMARY_BLUEPRINT_MODEL, ThinkingLevel.LOW, CareerAiSchemas.verifySchema, 2048)
    }

    private val agentPrimary by lazy {
        jsonModel(FAST_LITE_MODEL, ThinkingLevel.MINIMAL, CareerAiSchemas.agentSchema, 2048)
    }
    private val agentFallback by lazy {
        jsonModel(PRIMARY_BLUEPRINT_MODEL, ThinkingLevel.LOW, CareerAiSchemas.agentSchema, 2048)
    }

    private val prepPrimary by lazy {
        textModel(FAST_LITE_MODEL, ThinkingLevel.MINIMAL)
    }
    private val prepFallback by lazy {
        textModel(PRIMARY_BLUEPRINT_MODEL, ThinkingLevel.LOW)
    }

    override suspend fun generateCareerPlan(rawInterests: String, existingName: String): CareerState {
        val safeInterests = InputSanitizer.sanitizeForPrompt(rawInterests, InputSanitizer.MAX_INTERESTS_LENGTH)
        val safeName = InputSanitizer.sanitizeForPrompt(existingName, 80).ifBlank { "Student Builder" }
        val prompt = """
            You are VeloCareer, a career architect for Indian & global students (Class 10/Intermediate through college engineering).
            Student context: "$safeInterests"
            Build a concise, high-impact blueprint:
            - Honor explicit likes AND dislikes (never recommend anything they dislike).
            - For Class 10/11/12/Intermediate, include stream/degree guidance in targetRole/roleTagline plus beginner competitions.
            - Provide 4 progressive roadmap milestones, 3 skills (each with 3 concise takeaways & 4-option quiz), 2 tailored projects (3 checklist steps + metric resume bullet), 3 hackathons/competitions, and 3 internships reusing exact skill names from the 3 skills.
            - Keep existing student name "$safeName" unless explicitly provided in the prompt.
        """.trimIndent()

        val jsonText = runStreamedJsonWithFallback(
            primary = discoverPrimary,
            fallback = discoverFallback,
            primaryTimeoutMs = BLUEPRINT_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = BLUEPRINT_FALLBACK_TIMEOUT_MS,
            prompt = prompt,
            timeoutMessage = "Blueprint synthesis timed out. Please retry.",
            fallbackError = "Failed to generate career blueprint."
        )
        return CareerAiJsonParser.parseCareerPlan(jsonText, safeInterests, safeName)
    }

    override suspend fun generateFreshQuiz(skillName: String, targetRole: String): QuizCheckResult {
        val safeSkill = InputSanitizer.sanitizeForPrompt(skillName, InputSanitizer.MAX_SKILL_NAME_LENGTH)
        val safeRole = InputSanitizer.sanitizeForPrompt(targetRole, 120)
        val prompt = """
            Create 1 concise, practical 4-option MCQ readiness check for "$safeSkill" tailored to "$safeRole".
            Include correctIndex (0..3) and a 1-sentence explanation.
        """.trimIndent()

        val jsonText = runStreamedJsonWithFallback(
            primary = quizPrimary,
            fallback = quizFallback,
            primaryTimeoutMs = FAST_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = FAST_FALLBACK_TIMEOUT_MS,
            prompt = prompt,
            timeoutMessage = "Quiz generation timed out.",
            fallbackError = "Could not generate readiness check."
        )
        return CareerAiJsonParser.parseQuiz(jsonText)
    }

    override suspend fun verifyProject(
        project: PortfolioProject,
        buildNotes: String,
        targetRole: String
    ): ProjectVerificationResult {
        val safeNotes = InputSanitizer.sanitizeForPrompt(buildNotes, InputSanitizer.MAX_BUILD_NOTES_LENGTH)
        val safeRepoUrl = InputSanitizer.sanitizeRepoUrlInput(project.repoUrl)
        val safeRole = InputSanitizer.sanitizeForPrompt(targetRole, 120)
        val prompt = """
            Student targeting "$safeRole" wants to verify project "${project.title}" (${project.techStack.joinToString(", ")}).
            Checklist: ${project.completedSteps.count { it }}/${project.checklist.size} steps done.
            Repo URL: ${safeRepoUrl.ifBlank { "Not provided" }}
            Notes: "$safeNotes"
            Set verified=true if notes/checklist/repo show genuine build progress; otherwise set verified=false with actionable feedback. Write a crisp metric-ready polishedResumeBullet.
        """.trimIndent()

        val jsonText = runStreamedJsonWithFallback(
            primary = verifyPrimary,
            fallback = verifyFallback,
            primaryTimeoutMs = FAST_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = FAST_FALLBACK_TIMEOUT_MS,
            prompt = prompt,
            timeoutMessage = "AI verification timed out.",
            fallbackError = "Project verification failed."
        )
        return CareerAiJsonParser.parseVerify(jsonText)
    }

    override fun streamInterviewPrep(role: InternshipRole, state: CareerState): Flow<String> = flow {
        val missing = state.missingSkillsFor(role)
        val matched = state.matchedSkillsFor(role)
        val prompt = """
            Engineering hiring mentor prep for ${state.studentName} targeting ${role.roleTitle} at ${role.company} (${role.focusDomain}).
            Match: ${state.matchScoreFor(role)}% | Matched: ${matched.joinToString(", ").ifBlank { "Foundations" }} | Gaps: ${missing.joinToString(", ").ifBlank { "None" }}
            Projects: ${state.projects.filter { it.completed }.joinToString { it.title }.ifBlank { "In-progress projects" }}
            Return concise bullet points under:
            1. 3 Likely Technical Questions
            2. Project Pitch (2 bullets)
            3. 48-Hour Gap Plan
        """.trimIndent()

        try {
            val total = runWithFallback(
                primary = prepPrimary,
                fallback = prepFallback,
                primaryTimeoutMs = FAST_PRIMARY_TIMEOUT_MS,
                fallbackTimeoutMs = FAST_FALLBACK_TIMEOUT_MS
            ) { model ->
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
                accumulated.toString()
            }
            if (total.isBlank()) {
                throw IllegalStateException("Interview prep returned empty output.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Interview prep stream timed out", e)
            throw IllegalStateException("Interview prep timed out. Please retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Interview prep stream failed", e)
            throw IllegalStateException(e.localizedMessage ?: "Failed to stream interview prep.", e)
        }
    }

    override suspend fun sendAgentMessage(userMessage: String, state: CareerState): AgentTurnResult {
        val safeMessage = InputSanitizer.sanitizeForPrompt(userMessage, InputSanitizer.MAX_AGENT_MESSAGE_LENGTH)
        val recentHistory = state.agentMessages.takeLast(4).joinToString("\n") { msg ->
            "${if (msg.isUser) "Student" else "Agent"}: ${msg.text}"
        }
        val prompt = """
            VeloCareer AI Agent. State:
            ${state.toCompactContextSummary()}
            Recent:
            $recentHistory
            Student: "$safeMessage"
            Rules: Emit MARK_SKILL_LEARNED or ADD_LEARNED_SKILL if they learned/added a skill, COMPLETE_PROJECT if they finished a project, UNLOCK_NEXT_ROADMAP to advance roadmap, UPDATE_TARGET_ROLE to change target role, else actions=[]. Reply concisely confirming any updates.
        """.trimIndent()

        val jsonText = runStreamedJsonWithFallback(
            primary = agentPrimary,
            fallback = agentFallback,
            primaryTimeoutMs = FAST_PRIMARY_TIMEOUT_MS,
            fallbackTimeoutMs = FAST_FALLBACK_TIMEOUT_MS,
            prompt = prompt,
            timeoutMessage = "AI Career Agent timed out. Please retry.",
            fallbackError = "AI Career Agent request failed."
        )
        return CareerAiJsonParser.parseAgentTurn(jsonText)
    }

    private suspend fun runStreamedJsonWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long,
        fallbackTimeoutMs: Long,
        prompt: String,
        timeoutMessage: String,
        fallbackError: String
    ): String {
        return try {
            val result = runWithFallback(
                primary = primary,
                fallback = fallback,
                primaryTimeoutMs = primaryTimeoutMs,
                fallbackTimeoutMs = fallbackTimeoutMs
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text
                    if (!piece.isNullOrEmpty()) {
                        buffer.append(piece)
                    }
                }
                buffer.toString()
            }
            if (result.isBlank()) throw IllegalStateException("Gemini returned an empty response.")
            result
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, timeoutMessage, e)
            throw IllegalStateException(timeoutMessage, e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, fallbackError, e)
            throw IllegalStateException(e.localizedMessage ?: fallbackError, e)
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        primaryTimeoutMs: Long,
        fallbackTimeoutMs: Long,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(primaryTimeoutMs) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${primaryTimeoutMs}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(fallbackTimeoutMs) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }
}
