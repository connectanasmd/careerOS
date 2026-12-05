package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private val Context.careerAiCacheDataStore by preferencesDataStore(name = "careeros_ai_cache_store")

private const val MAX_CACHED_BLUEPRINTS = 12
private const val MAX_CACHED_QUIZZES = 24
private const val CACHE_TTL_MS = 7L * 24L * 60L * 60L * 1000L

/**
 * Bounded persistent + in-memory LRU cache for Discover blueprints and fresh skill quizzes,
 * plus an instant domain-matched starter generator for immediate zero-wait UI feedback.
 */
class CareerAiCache(private val context: Context) {
    private val blueprintsKey = stringPreferencesKey("cached_blueprints_v1")
    private val quizzesKey = stringPreferencesKey("cached_quizzes_v1")

    private val memoryBlueprints = LinkedHashMap<String, Pair<Long, String>>(MAX_CACHED_BLUEPRINTS, 0.75f, true)
    private val memoryQuizzes = LinkedHashMap<String, Pair<Long, QuizCheckResult>>(MAX_CACHED_QUIZZES, 0.75f, true)

    suspend fun getCachedBlueprint(rawInterests: String, nowMs: Long = System.currentTimeMillis()): CareerState? {
        val key = normalizePromptKey(rawInterests)
        if (key.isBlank()) return null

        return withContext(Dispatchers.Default) {
            synchronized(memoryBlueprints) {
                val mem = memoryBlueprints[key]
                if (mem != null && nowMs - mem.first <= CACHE_TTL_MS) {
                    return@withContext runCatching { CareerStateJson.fromJson(mem.second) }.getOrNull()
                }
            }
            val rawStore = runCatching { context.careerAiCacheDataStore.data.first()[blueprintsKey] }.getOrNull()
                ?: return@withContext null
            val arr = runCatching { JSONArray(rawStore) }.getOrNull() ?: return@withContext null
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                if (item.optString("key") == key) {
                    val ts = item.optLong("ts", 0L)
                    val payload = item.optString("state")
                    if (nowMs - ts <= CACHE_TTL_MS && payload.isNotBlank()) {
                        synchronized(memoryBlueprints) {
                            memoryBlueprints[key] = ts to payload
                        }
                        return@withContext runCatching { CareerStateJson.fromJson(payload) }.getOrNull()
                    }
                }
            }
            null
        }
    }

    suspend fun putBlueprint(rawInterests: String, state: CareerState, nowMs: Long = System.currentTimeMillis()) {
        val key = normalizePromptKey(rawInterests)
        if (key.isBlank()) return
        withContext(Dispatchers.Default) {
            val serialized = CareerStateJson.toJson(state)
            synchronized(memoryBlueprints) {
                memoryBlueprints[key] = nowMs to serialized
                while (memoryBlueprints.size > MAX_CACHED_BLUEPRINTS) {
                    val eldest = memoryBlueprints.keys.firstOrNull() ?: break
                    memoryBlueprints.remove(eldest)
                }
            }
            runCatching {
                context.careerAiCacheDataStore.edit { prefs ->
                    val arr = JSONArray()
                    synchronized(memoryBlueprints) {
                        memoryBlueprints.forEach { (k, v) ->
                            arr.put(JSONObject().apply {
                                put("key", k)
                                put("ts", v.first)
                                put("state", v.second)
                            })
                        }
                    }
                    prefs[blueprintsKey] = arr.toString()
                }
            }
        }
    }

    suspend fun getCachedQuiz(skillName: String, targetRole: String, nowMs: Long = System.currentTimeMillis()): QuizCheckResult? {
        val key = normalizePromptKey("$skillName::$targetRole")
        if (key.isBlank()) return null
        return withContext(Dispatchers.Default) {
            synchronized(memoryQuizzes) {
                val mem = memoryQuizzes[key]
                if (mem != null && nowMs - mem.first <= CACHE_TTL_MS) {
                    return@withContext mem.second
                }
            }
            val rawStore = runCatching { context.careerAiCacheDataStore.data.first()[quizzesKey] }.getOrNull()
                ?: return@withContext null
            val arr = runCatching { JSONArray(rawStore) }.getOrNull() ?: return@withContext null
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optString("key") == key) {
                    val ts = obj.optLong("ts", 0L)
                    if (nowMs - ts <= CACHE_TTL_MS) {
                        val quiz = QuizCheckResult(
                            question = obj.optString("question"),
                            options = (0 until (obj.optJSONArray("options")?.length() ?: 0)).map { idx ->
                                obj.getJSONArray("options").getString(idx)
                            },
                            correctIndex = obj.optInt("correctIndex", 0),
                            explanation = obj.optString("explanation")
                        )
                        if (quiz.question.isNotBlank() && quiz.options.size >= 2) {
                            synchronized(memoryQuizzes) { memoryQuizzes[key] = ts to quiz }
                            return@withContext quiz
                        }
                    }
                }
            }
            null
        }
    }

    suspend fun putQuiz(skillName: String, targetRole: String, quiz: QuizCheckResult, nowMs: Long = System.currentTimeMillis()) {
        val key = normalizePromptKey("$skillName::$targetRole")
        if (key.isBlank()) return
        withContext(Dispatchers.Default) {
            synchronized(memoryQuizzes) {
                memoryQuizzes[key] = nowMs to quiz
                while (memoryQuizzes.size > MAX_CACHED_QUIZZES) {
                    val eldest = memoryQuizzes.keys.firstOrNull() ?: break
                    memoryQuizzes.remove(eldest)
                }
            }
            runCatching {
                context.careerAiCacheDataStore.edit { prefs ->
                    val arr = JSONArray()
                    synchronized(memoryQuizzes) {
                        memoryQuizzes.forEach { (k, v) ->
                            arr.put(JSONObject().apply {
                                put("key", k)
                                put("ts", v.first)
                                put("question", v.second.question)
                                put("options", JSONArray(v.second.options))
                                put("correctIndex", v.second.correctIndex)
                                put("explanation", v.second.explanation)
                            })
                        }
                    }
                    prefs[quizzesKey] = arr.toString()
                }
            }
        }
    }

    suspend fun clearAll() {
        synchronized(memoryBlueprints) { memoryBlueprints.clear() }
        synchronized(memoryQuizzes) { memoryQuizzes.clear() }
        runCatching { context.careerAiCacheDataStore.edit { it.clear() } }
    }

    companion object {
        fun normalizePromptKey(raw: String): String =
            raw.trim()
                .lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]+"), " ")
                .trim()
                .take(180)
    }
}

/**
 * Provides an instant, non-blocking starter blueprint matched to the student's raw interests
 * while live Gemini AI refines personalized details in the background.
 */
object CareerStarterMatcher {

    fun matchStarterBlueprint(rawInterests: String, existingName: String): CareerState {
        val lower = rawInterests.lowercase(Locale.US)
        val cleanName = existingName.ifBlank { "Student Builder" }
        val base = when {
            listOf("class 10", "class 11", "class 12", "mpc", "stream", "robotics").any { it in lower } ->
                buildRoboticsStarter(cleanName, rawInterests)
            listOf("drone", "ece", "embedded", "arduino", "sensor", "iot", "hardware").any { it in lower } ->
                buildEmbeddedStarter(cleanName, rawInterests)
            listOf("figma", "ui", "ux", "design", "product").any { it in lower } ->
                buildDesignStarter(cleanName, rawInterests)
            listOf("sql", "excel", "fintech", "finance", "analytics", "data").any { it in lower } &&
                "cricket" !in lower ->
                buildFintechStarter(cleanName, rawInterests)
            else ->
                CareerPresets.demoAaravState().copy(
                    personaMode = PersonaMode.FRESH,
                    studentName = cleanName,
                    rawInterestsInput = rawInterests
                )
        }
        return base.copy(
            personaMode = PersonaMode.FRESH,
            studentName = cleanName,
            rawInterestsInput = rawInterests,
            identity = base.identity.copy(fullName = cleanName)
        )
    }

    private fun buildRoboticsStarter(name: String, raw: String): CareerState =
        CareerPresets.demoAaravState().copy(
            personaMode = PersonaMode.FRESH,
            studentName = name,
            collegeContext = "Class 10–12 • MPC / CS Robotics Track",
            rawInterestsInput = raw,
            targetRole = "Robotics & Embedded AI Builder",
            roleTagline = "MPC + Python/C++ microcontroller foundations toward autonomous robotics",
            claritySummary = "Preview blueprint ready while Gemini personalizes your stream comparison, olympiads, and hardware starter projects.",
            skills = listOf(
                SkillModule(
                    id = "starter_rob_1",
                    name = "Applied Math & Vectors",
                    category = "Core STEM",
                    summary = "Use coordinate geometry and trigonometry to model 2D robot motion and sensor angles.",
                    keyTakeaways = listOf("Resolve X/Y velocity vectors", "Map PID error signals", "Model wheel odometry"),
                    estimatedMinutes = 20,
                    quizQuestion = "Why do robotics engineers use trigonometry for two-wheel robot navigation?",
                    quizOptions = listOf(
                        "To convert wheel angles and heading into X/Y position updates",
                        "To style HTML web pages",
                        "To compress audio files",
                        "To remove compiler warnings"
                    ),
                    correctOptionIndex = 0,
                    quizExplanation = "Heading angles and wheel arc lengths convert directly into X/Y displacement via cos/sin.",
                    learned = false,
                    linkedResumeBullet = "Modeled 2D differential-drive kinematics using trigonometric vector decomposition."
                ),
                SkillModule(
                    id = "starter_rob_2",
                    name = "Python Logic & Simulation",
                    category = "Programming",
                    summary = "Simulate pathfinding and sensor readings in Python before flashing physical boards.",
                    keyTakeaways = listOf("Write clean state machines", "Simulate ultrasonic readings", "Test logic with unit tests"),
                    estimatedMinutes = 25,
                    quizQuestion = "What is the fastest way to debug robot obstacle logic before buying parts?",
                    quizOptions = listOf("Run a Python grid simulation", "Skip testing completely", "Guess pin voltages", "Rewrite in CSS"),
                    correctOptionIndex = 0,
                    quizExplanation = "Simulating sensor inputs in Python catches logic bugs in seconds before hardware wiring.",
                    learned = false,
                    linkedResumeBullet = "Built Python obstacle-avoidance state machines validated on simulated sensor streams."
                )
            )
        )

    private fun buildEmbeddedStarter(name: String, raw: String): CareerState =
        CareerPresets.demoAaravState().copy(
            personaMode = PersonaMode.FRESH,
            studentName = name,
            collegeContext = "ECE / Hardware Builder • Embedded Systems",
            rawInterestsInput = raw,
            targetRole = "Embedded & Drone Firmware Engineer",
            roleTagline = "Real-time C++, IMU sensor fusion & autonomous flight telemetry",
            claritySummary = "Instant embedded starter loaded while Gemini tailors your firmware milestones and hardware internships."
        )

    private fun buildDesignStarter(name: String, raw: String): CareerState =
        CareerPresets.demoAaravState().copy(
            personaMode = PersonaMode.FRESH,
            studentName = name,
            collegeContext = "Product & UI/UX Builder • AI Interfaces",
            rawInterestsInput = raw,
            targetRole = "AI Product Designer & Prototyper",
            roleTagline = "Figma design systems, user flows & interactive AI product prototypes",
            claritySummary = "Instant design starter loaded while Gemini tailors your Figma case studies and product internships."
        )

    private fun buildFintechStarter(name: String, raw: String): CareerState =
        CareerPresets.demoAaravState().copy(
            personaMode = PersonaMode.FRESH,
            studentName = name,
            collegeContext = "Fintech & Data Analytics Track",
            rawInterestsInput = raw,
            targetRole = "Fintech Data & Risk Analyst",
            roleTagline = "SQL cohort queries, Excel/Python modeling & payment fraud metrics",
            claritySummary = "Instant analytics starter loaded while Gemini tailors your SQL portfolio projects and fintech roles."
        )
}
