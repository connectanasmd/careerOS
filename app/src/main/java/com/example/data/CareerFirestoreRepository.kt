package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.firebase.unwrapFirestoreException
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class DailyStreakDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val streakCount: Int = 0,
    val lastCheckInDate: String = "",
    val lastPromptTitle: String = "",
    val totalCheckIns: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CareerFirestoreRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    fun observeWorkspace(uid: String): Flow<CareerState?> = flow {
        check(uid.isNotBlank()) { "UID must not be blank when observing workspace." }
        val path = "users/$uid/workspace/main"
        val docRef = db.collection("users").document(uid).collection("workspace").document("main")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        val raw = snapshot.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        raw?.let { CareerStateFirestoreMapper.fromMap(it) }
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveWorkspace(state: CareerState): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/workspace/main"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("workspace").document("main")
            docPath = docRef.path

            val existingSnapshot = docRef.get().await()
            val mutablePayload = CareerStateFirestoreMapper.toMutableMap(state)

            if (!existingSnapshot.exists()) {
                val createPayload = mutablePayload + mapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutablePayload + mapOf(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeDailyStreak(uid: String): Flow<DailyStreakDoc> = flow {
        check(uid.isNotBlank()) { "UID must not be blank when observing daily streak." }
        val path = "users/$uid/streak/summary"
        val docRef = db.collection("users").document(uid).collection("streak").document("summary")
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        DailyStreakDoc(userId = uid)
                    } else {
                        snapshot.toObject(
                            DailyStreakDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: DailyStreakDoc(userId = uid)
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordDailyCheckIn(
        promptTitle: String,
        todayIso: String,
        yesterdayIso: String
    ): Result<DailyStreakDoc> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/streak/summary"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("streak").document("summary")
            docPath = docRef.path

            val snapshot = docRef.get().await()
            val current = if (snapshot.exists()) {
                snapshot.toObject(
                    DailyStreakDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else null

            val alreadyCheckedToday = current?.lastCheckInDate == todayIso
            val nextStreakCount = when {
                alreadyCheckedToday -> (current?.streakCount ?: 1).coerceAtLeast(1)
                current?.lastCheckInDate == yesterdayIso -> ((current?.streakCount ?: 0) + 1).coerceAtMost(10000)
                else -> 1
            }
            val nextTotalCheckIns = if (alreadyCheckedToday) {
                (current?.totalCheckIns ?: 1).coerceAtLeast(1)
            } else {
                ((current?.totalCheckIns ?: 0) + 1).coerceAtMost(10000)
            }

            val cleanDate = todayIso.trim().take(20)
            val cleanPrompt = promptTitle.trim().take(200)

            if (current == null) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "streakCount" to nextStreakCount,
                    "lastCheckInDate" to cleanDate,
                    "lastPromptTitle" to cleanPrompt,
                    "totalCheckIns" to nextTotalCheckIns,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "streakCount" to nextStreakCount,
                    "lastCheckInDate" to cleanDate,
                    "lastPromptTitle" to cleanPrompt,
                    "totalCheckIns" to nextTotalCheckIns,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }

            Result.success(
                DailyStreakDoc(
                    id = "summary",
                    userId = uid,
                    streakCount = nextStreakCount,
                    lastCheckInDate = cleanDate,
                    lastPromptTitle = cleanPrompt,
                    totalCheckIns = nextTotalCheckIns
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}

object CareerStateFirestoreMapper {

    fun toMutableMap(state: CareerState): Map<String, Any> {
        return mapOf(
            "personaMode" to state.personaMode.name,
            "studentName" to state.studentName.ifBlank { "Student Explorer" }.take(100),
            "collegeContext" to state.collegeContext.take(200),
            "rawInterestsInput" to state.rawInterestsInput.take(1200),
            "targetRole" to state.targetRole.ifBlank { "Undecided" }.take(140),
            "roleTagline" to state.roleTagline.take(280),
            "claritySummary" to state.claritySummary.take(1600),
            "roadmap" to state.roadmap.take(20).map { n ->
                mapOf(
                    "id" to n.id,
                    "stepNumber" to n.stepNumber,
                    "title" to n.title,
                    "description" to n.description,
                    "eta" to n.eta,
                    "status" to n.status.name,
                    "linkedModule" to n.linkedModule.name
                )
            },
            "skills" to state.skills.take(40).map { s ->
                mapOf(
                    "id" to s.id,
                    "name" to s.name,
                    "category" to s.category,
                    "summary" to s.summary,
                    "keyTakeaways" to s.keyTakeaways,
                    "estimatedMinutes" to s.estimatedMinutes,
                    "quizQuestion" to s.quizQuestion,
                    "quizOptions" to s.quizOptions,
                    "correctOptionIndex" to s.correctOptionIndex,
                    "quizExplanation" to s.quizExplanation,
                    "learned" to s.learned,
                    "linkedResumeBullet" to s.linkedResumeBullet
                )
            },
            "projects" to state.projects.take(20).map { p ->
                mapOf(
                    "id" to p.id,
                    "title" to p.title,
                    "difficulty" to p.difficulty,
                    "description" to p.description,
                    "techStack" to p.techStack,
                    "checklist" to p.checklist,
                    "completedSteps" to p.completedSteps,
                    "resumeBullet" to p.resumeBullet,
                    "repoUrl" to p.repoUrl,
                    "completed" to p.completed,
                    "aiVerificationNote" to p.aiVerificationNote
                )
            },
            "opportunities" to state.opportunities.take(30).map { o ->
                mapOf(
                    "id" to o.id,
                    "title" to o.title,
                    "organizer" to o.organizer,
                    "category" to o.category,
                    "locationMode" to o.locationMode,
                    "deadline" to o.deadline,
                    "perks" to o.perks,
                    "tags" to o.tags,
                    "bookmarked" to o.bookmarked,
                    "actionHint" to o.actionHint
                )
            },
            "internships" to state.internships.take(30).map { i ->
                mapOf(
                    "id" to i.id,
                    "roleTitle" to i.roleTitle,
                    "company" to i.company,
                    "location" to i.location,
                    "stipend" to i.stipend,
                    "requiredSkills" to i.requiredSkills,
                    "focusDomain" to i.focusDomain,
                    "applied" to i.applied
                )
            },
            "identity" to mapOf(
                "fullName" to state.identity.fullName.ifBlank { "Student Explorer" }.take(120),
                "collegeLine" to state.identity.collegeLine,
                "linkedInHeadline" to state.identity.linkedInHeadline,
                "gitHubBio" to state.identity.gitHubBio,
                "summary" to state.identity.summary,
                "resumeSkills" to state.identity.resumeSkills.take(50),
                "resumeBullets" to state.identity.resumeBullets.take(50)
            ),
            "agentMessages" to state.agentMessages.takeLast(20).map { m ->
                mapOf(
                    "id" to m.id,
                    "isUser" to m.isUser,
                    "text" to m.text,
                    "appliedActions" to m.appliedActions
                )
            }
        )
    }

    fun fromMap(data: Map<String, Any?>): CareerState {
        val personaRaw = data["personaMode"] as? String
        val personaMode = PersonaMode.entries.firstOrNull { it.name == personaRaw } ?: PersonaMode.FRESH

        val roadmap = (data["roadmap"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val statusRaw = m["status"] as? String
            val modRaw = m["linkedModule"] as? String
            RoadmapNode(
                id = (m["id"] as? String).orEmpty(),
                stepNumber = (m["stepNumber"] as? Number)?.toInt() ?: 1,
                title = (m["title"] as? String).orEmpty(),
                description = (m["description"] as? String).orEmpty(),
                eta = (m["eta"] as? String).orEmpty(),
                status = RoadmapStatus.entries.firstOrNull { it.name == statusRaw } ?: RoadmapStatus.LOCKED,
                linkedModule = CareerModule.entries.firstOrNull { it.name == modRaw } ?: CareerModule.LEARN
            )
        } ?: emptyList()

        val skills = (data["skills"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SkillModule(
                id = (m["id"] as? String).orEmpty(),
                name = (m["name"] as? String).orEmpty(),
                category = (m["category"] as? String).orEmpty(),
                summary = (m["summary"] as? String).orEmpty(),
                keyTakeaways = m["keyTakeaways"].asStringList(),
                estimatedMinutes = (m["estimatedMinutes"] as? Number)?.toInt() ?: 20,
                quizQuestion = (m["quizQuestion"] as? String).orEmpty(),
                quizOptions = m["quizOptions"].asStringList(),
                correctOptionIndex = (m["correctOptionIndex"] as? Number)?.toInt() ?: 0,
                quizExplanation = (m["quizExplanation"] as? String).orEmpty(),
                learned = (m["learned"] as? Boolean) ?: false,
                linkedResumeBullet = (m["linkedResumeBullet"] as? String).orEmpty()
            )
        } ?: emptyList()

        val projects = (data["projects"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val checklist = m["checklist"].asStringList()
            val rawSteps = (m["completedSteps"] as? List<*>)?.map { (it as? Boolean) ?: false }
            val completedSteps = if (rawSteps != null && rawSteps.size == checklist.size) {
                rawSteps
            } else {
                checklist.map { false }
            }
            PortfolioProject(
                id = (m["id"] as? String).orEmpty(),
                title = (m["title"] as? String).orEmpty(),
                difficulty = (m["difficulty"] as? String) ?: "Intermediate",
                description = (m["description"] as? String).orEmpty(),
                techStack = m["techStack"].asStringList(),
                checklist = checklist,
                completedSteps = completedSteps,
                resumeBullet = (m["resumeBullet"] as? String).orEmpty(),
                repoUrl = (m["repoUrl"] as? String).orEmpty(),
                completed = (m["completed"] as? Boolean) ?: false,
                aiVerificationNote = (m["aiVerificationNote"] as? String).orEmpty()
            )
        } ?: emptyList()

        val opportunities = (data["opportunities"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            OpportunityItem(
                id = (m["id"] as? String).orEmpty(),
                title = (m["title"] as? String).orEmpty(),
                organizer = (m["organizer"] as? String).orEmpty(),
                category = (m["category"] as? String).orEmpty(),
                locationMode = (m["locationMode"] as? String).orEmpty(),
                deadline = (m["deadline"] as? String).orEmpty(),
                perks = (m["perks"] as? String).orEmpty(),
                tags = m["tags"].asStringList(),
                bookmarked = (m["bookmarked"] as? Boolean) ?: false,
                actionHint = (m["actionHint"] as? String).orEmpty()
            )
        } ?: emptyList()

        val internships = (data["internships"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            InternshipRole(
                id = (m["id"] as? String).orEmpty(),
                roleTitle = (m["roleTitle"] as? String).orEmpty(),
                company = (m["company"] as? String).orEmpty(),
                location = (m["location"] as? String).orEmpty(),
                stipend = (m["stipend"] as? String).orEmpty(),
                requiredSkills = m["requiredSkills"].asStringList(),
                focusDomain = (m["focusDomain"] as? String).orEmpty(),
                applied = (m["applied"] as? Boolean) ?: false
            )
        } ?: emptyList()

        val idMap = data["identity"] as? Map<*, *>
        val identity = if (idMap != null) {
            ProfessionalIdentity(
                fullName = (idMap["fullName"] as? String) ?: "Student Explorer",
                collegeLine = (idMap["collegeLine"] as? String).orEmpty(),
                linkedInHeadline = (idMap["linkedInHeadline"] as? String).orEmpty(),
                gitHubBio = (idMap["gitHubBio"] as? String).orEmpty(),
                summary = (idMap["summary"] as? String).orEmpty(),
                resumeSkills = idMap["resumeSkills"].asStringList(),
                resumeBullets = idMap["resumeBullets"].asStringList()
            )
        } else {
            CareerPresets.freshStudentState().identity
        }

        val messages = (data["agentMessages"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            AgentMessage(
                id = (m["id"] as? String).orEmpty(),
                isUser = (m["isUser"] as? Boolean) ?: false,
                text = (m["text"] as? String).orEmpty(),
                appliedActions = m["appliedActions"].asStringList()
            )
        } ?: emptyList()

        return CareerState(
            personaMode = personaMode,
            studentName = (data["studentName"] as? String) ?: "Student Explorer",
            collegeContext = (data["collegeContext"] as? String).orEmpty(),
            rawInterestsInput = (data["rawInterestsInput"] as? String).orEmpty(),
            targetRole = (data["targetRole"] as? String) ?: "Undecided",
            roleTagline = (data["roleTagline"] as? String).orEmpty(),
            claritySummary = (data["claritySummary"] as? String).orEmpty(),
            roadmap = roadmap,
            skills = skills,
            projects = projects,
            opportunities = opportunities,
            internships = internships,
            identity = identity,
            agentMessages = messages
        )
    }

    private fun Any?.asStringList(): List<String> =
        (this as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
}
