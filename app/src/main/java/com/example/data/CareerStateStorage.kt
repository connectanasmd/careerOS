package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.careerOsDataStore by preferencesDataStore(name = "careeros_state_store")

class CareerStateStorage(private val context: Context) {
    private val stateKey = stringPreferencesKey("career_state_json_v1")
    private val guestModeKey = booleanPreferencesKey("career_os_guest_mode_v1")
    private val streakCountKey = intPreferencesKey("guest_streak_count_v1")
    private val streakDateKey = stringPreferencesKey("guest_streak_date_v1")
    private val streakPromptKey = stringPreferencesKey("guest_streak_prompt_v1")
    private val streakTotalKey = intPreferencesKey("guest_streak_total_v1")

    suspend fun isGuestMode(): Boolean {
        return try {
            context.careerOsDataStore.data.first()[guestModeKey] ?: false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        try {
            context.careerOsDataStore.edit { prefs ->
                prefs[guestModeKey] = enabled
            }
        } catch (_: Exception) {
            // Non-fatal preference write error
        }
    }

    suspend fun loadState(): CareerState? {
        return try {
            val prefs = context.careerOsDataStore.data.first()
            val raw = prefs[stateKey] ?: return null
            withContext(Dispatchers.Default) {
                CareerStateJson.fromJson(raw)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveState(state: CareerState) {
        try {
            val json = withContext(Dispatchers.Default) {
                CareerStateJson.toJson(state)
            }
            context.careerOsDataStore.edit { prefs ->
                prefs[stateKey] = json
            }
        } catch (_: Exception) {
            // Non-fatal persistence error; keep in-memory state intact
        }
    }

    suspend fun loadDailyStreak(): DailyStreakDoc {
        return try {
            val prefs = context.careerOsDataStore.data.first()
            DailyStreakDoc(
                id = "local",
                userId = "guest",
                streakCount = prefs[streakCountKey] ?: 0,
                lastCheckInDate = prefs[streakDateKey] ?: "",
                lastPromptTitle = prefs[streakPromptKey] ?: "",
                totalCheckIns = prefs[streakTotalKey] ?: 0
            )
        } catch (_: Exception) {
            DailyStreakDoc(id = "local", userId = "guest")
        }
    }

    suspend fun saveDailyStreak(doc: DailyStreakDoc) {
        try {
            context.careerOsDataStore.edit { prefs ->
                prefs[streakCountKey] = doc.streakCount
                prefs[streakDateKey] = doc.lastCheckInDate
                prefs[streakPromptKey] = doc.lastPromptTitle
                prefs[streakTotalKey] = doc.totalCheckIns
            }
        } catch (_: Exception) {
            // Non-fatal persistence error
        }
    }

    suspend fun clearAll() {
        try {
            context.careerOsDataStore.edit { it.clear() }
        } catch (_: Exception) {
            // Ignore clear error
        }
    }
}

object CareerStateJson {
    fun toJson(state: CareerState): String {
        val root = JSONObject()
        root.put("personaMode", state.personaMode.name)
        root.put("studentName", state.studentName)
        root.put("collegeContext", state.collegeContext)
        root.put("rawInterestsInput", state.rawInterestsInput)
        root.put("targetRole", state.targetRole)
        root.put("roleTagline", state.roleTagline)
        root.put("claritySummary", state.claritySummary)

        root.put("roadmap", JSONArray().apply {
            state.roadmap.forEach { n ->
                put(JSONObject().apply {
                    put("id", n.id)
                    put("stepNumber", n.stepNumber)
                    put("title", n.title)
                    put("description", n.description)
                    put("eta", n.eta)
                    put("status", n.status.name)
                    put("linkedModule", n.linkedModule.name)
                })
            }
        })

        root.put("skills", JSONArray().apply {
            state.skills.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("category", s.category)
                    put("summary", s.summary)
                    put("keyTakeaways", JSONArray(s.keyTakeaways))
                    put("estimatedMinutes", s.estimatedMinutes)
                    put("quizQuestion", s.quizQuestion)
                    put("quizOptions", JSONArray(s.quizOptions))
                    put("correctOptionIndex", s.correctOptionIndex)
                    put("quizExplanation", s.quizExplanation)
                    put("learned", s.learned)
                    put("linkedResumeBullet", s.linkedResumeBullet)
                })
            }
        })

        root.put("projects", JSONArray().apply {
            state.projects.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("difficulty", p.difficulty)
                    put("description", p.description)
                    put("techStack", JSONArray(p.techStack))
                    put("checklist", JSONArray(p.checklist))
                    put("completedSteps", JSONArray(p.completedSteps))
                    put("resumeBullet", p.resumeBullet)
                    put("repoUrl", p.repoUrl)
                    put("completed", p.completed)
                    put("aiVerificationNote", p.aiVerificationNote)
                })
            }
        })

        root.put("opportunities", JSONArray().apply {
            state.opportunities.forEach { o ->
                put(JSONObject().apply {
                    put("id", o.id)
                    put("title", o.title)
                    put("organizer", o.organizer)
                    put("category", o.category)
                    put("locationMode", o.locationMode)
                    put("deadline", o.deadline)
                    put("perks", o.perks)
                    put("tags", JSONArray(o.tags))
                    put("bookmarked", o.bookmarked)
                    put("actionHint", o.actionHint)
                })
            }
        })

        root.put("internships", JSONArray().apply {
            state.internships.forEach { i ->
                put(JSONObject().apply {
                    put("id", i.id)
                    put("roleTitle", i.roleTitle)
                    put("company", i.company)
                    put("location", i.location)
                    put("stipend", i.stipend)
                    put("requiredSkills", JSONArray(i.requiredSkills))
                    put("focusDomain", i.focusDomain)
                    put("applied", i.applied)
                })
            }
        })

        root.put("identity", JSONObject().apply {
            put("fullName", state.identity.fullName)
            put("collegeLine", state.identity.collegeLine)
            put("linkedInHeadline", state.identity.linkedInHeadline)
            put("gitHubBio", state.identity.gitHubBio)
            put("summary", state.identity.summary)
            put("resumeSkills", JSONArray(state.identity.resumeSkills))
            put("resumeBullets", JSONArray(state.identity.resumeBullets))
        })

        root.put("agentMessages", JSONArray().apply {
            state.agentMessages.takeLast(20).forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("isUser", m.isUser)
                    put("text", m.text)
                    put("appliedActions", JSONArray(m.appliedActions))
                })
            }
        })

        return root.toString()
    }

    fun fromJson(raw: String): CareerState {
        val root = JSONObject(raw)
        val personaMode = PersonaMode.entries.firstOrNull {
            it.name == root.optString("personaMode")
        } ?: PersonaMode.FRESH

        val roadmapArr = root.optJSONArray("roadmap") ?: JSONArray()
        val roadmap = (0 until roadmapArr.length()).map { idx ->
            val o = roadmapArr.getJSONObject(idx)
            RoadmapNode(
                id = o.getString("id"),
                stepNumber = o.getInt("stepNumber"),
                title = o.getString("title"),
                description = o.getString("description"),
                eta = o.getString("eta"),
                status = RoadmapStatus.entries.firstOrNull { it.name == o.optString("status") }
                    ?: RoadmapStatus.LOCKED,
                linkedModule = CareerModule.entries.firstOrNull { it.name == o.optString("linkedModule") }
                    ?: CareerModule.LEARN
            )
        }

        val skillsArr = root.optJSONArray("skills") ?: JSONArray()
        val skills = (0 until skillsArr.length()).map { idx ->
            val o = skillsArr.getJSONObject(idx)
            SkillModule(
                id = o.getString("id"),
                name = o.getString("name"),
                category = o.getString("category"),
                summary = o.getString("summary"),
                keyTakeaways = o.optJSONArray("keyTakeaways").toStringList(),
                estimatedMinutes = o.optInt("estimatedMinutes", 20),
                quizQuestion = o.getString("quizQuestion"),
                quizOptions = o.optJSONArray("quizOptions").toStringList(),
                correctOptionIndex = o.optInt("correctOptionIndex", 0),
                quizExplanation = o.optString("quizExplanation"),
                learned = o.optBoolean("learned", false),
                linkedResumeBullet = o.optString("linkedResumeBullet")
            )
        }

        val projArr = root.optJSONArray("projects") ?: JSONArray()
        val projects = (0 until projArr.length()).map { idx ->
            val o = projArr.getJSONObject(idx)
            val checklist = o.optJSONArray("checklist").toStringList()
            val stepsArr = o.optJSONArray("completedSteps")
            val steps = if (stepsArr != null && stepsArr.length() == checklist.size) {
                (0 until stepsArr.length()).map { stepsArr.getBoolean(it) }
            } else {
                checklist.map { false }
            }
            PortfolioProject(
                id = o.getString("id"),
                title = o.getString("title"),
                difficulty = o.optString("difficulty", "Intermediate"),
                description = o.getString("description"),
                techStack = o.optJSONArray("techStack").toStringList(),
                checklist = checklist,
                completedSteps = steps,
                resumeBullet = o.getString("resumeBullet"),
                repoUrl = o.optString("repoUrl"),
                completed = o.optBoolean("completed", false),
                aiVerificationNote = o.optString("aiVerificationNote")
            )
        }

        val oppArr = root.optJSONArray("opportunities") ?: JSONArray()
        val opportunities = (0 until oppArr.length()).map { idx ->
            val o = oppArr.getJSONObject(idx)
            OpportunityItem(
                id = o.getString("id"),
                title = o.getString("title"),
                organizer = o.getString("organizer"),
                category = o.getString("category"),
                locationMode = o.getString("locationMode"),
                deadline = o.getString("deadline"),
                perks = o.getString("perks"),
                tags = o.optJSONArray("tags").toStringList(),
                bookmarked = o.optBoolean("bookmarked", false),
                actionHint = o.optString("actionHint")
            )
        }

        val intArr = root.optJSONArray("internships") ?: JSONArray()
        val internships = (0 until intArr.length()).map { idx ->
            val o = intArr.getJSONObject(idx)
            InternshipRole(
                id = o.getString("id"),
                roleTitle = o.getString("roleTitle"),
                company = o.getString("company"),
                location = o.getString("location"),
                stipend = o.getString("stipend"),
                requiredSkills = o.optJSONArray("requiredSkills").toStringList(),
                focusDomain = o.optString("focusDomain"),
                applied = o.optBoolean("applied", false)
            )
        }

        val idObj = root.getJSONObject("identity")
        val identity = ProfessionalIdentity(
            fullName = idObj.getString("fullName"),
            collegeLine = idObj.getString("collegeLine"),
            linkedInHeadline = idObj.getString("linkedInHeadline"),
            gitHubBio = idObj.getString("gitHubBio"),
            summary = idObj.getString("summary"),
            resumeSkills = idObj.optJSONArray("resumeSkills").toStringList(),
            resumeBullets = idObj.optJSONArray("resumeBullets").toStringList()
        )

        val msgArr = root.optJSONArray("agentMessages") ?: JSONArray()
        val messages = (0 until msgArr.length()).map { idx ->
            val o = msgArr.getJSONObject(idx)
            AgentMessage(
                id = o.getString("id"),
                isUser = o.getBoolean("isUser"),
                text = o.getString("text"),
                appliedActions = o.optJSONArray("appliedActions").toStringList()
            )
        }

        return CareerState(
            personaMode = personaMode,
            studentName = root.getString("studentName"),
            collegeContext = root.getString("collegeContext"),
            rawInterestsInput = root.optString("rawInterestsInput"),
            targetRole = root.getString("targetRole"),
            roleTagline = root.getString("roleTagline"),
            claritySummary = root.getString("claritySummary"),
            roadmap = roadmap,
            skills = skills,
            projects = projects,
            opportunities = opportunities,
            internships = internships,
            identity = identity,
            agentMessages = messages
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).map { getString(it) }
    }
}
