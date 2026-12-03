package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AgentActionCommand
import com.example.data.AgentActionType
import com.example.data.AgentMessage
import com.example.data.CareerAiRepository
import com.example.data.CareerFirestoreRepository
import com.example.data.CareerModule
import com.example.data.CareerPresets
import com.example.data.CareerState
import com.example.data.CareerStateStorage
import com.example.data.DailyStreakDoc
import com.example.data.InternshipRole
import com.example.data.OsToastEvent
import com.example.data.PersonaMode
import com.example.data.PortfolioProject
import com.example.data.RoadmapNode
import com.example.data.RoadmapStatus
import com.example.data.SkillModule
import com.example.firebase.unwrapFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private const val TAG = "CareerOsViewModel"

enum class CloudSyncStatus {
    SYNCING,
    SYNCED,
    LOCAL_GUEST,
    ERROR
}

@Immutable
data class DailyMicroGoal(
    val title: String,
    val module: CareerModule,
    val completedToday: Boolean
)

@Immutable
data class CareerOsUiState(
    val activeModule: CareerModule = CareerModule.DISCOVER,
    val careerState: CareerState = CareerPresets.freshStudentState(),
    val dailyStreak: DailyStreakDoc = DailyStreakDoc(),
    val todayIso: String = "",
    val cloudSyncStatus: CloudSyncStatus = CloudSyncStatus.SYNCING,
    val cloudSyncError: String? = null,
    val isStreakSubmitting: Boolean = false,
    val isAgentPanelOpen: Boolean = false,
    val isDiscoverLoading: Boolean = false,
    val discoverError: String? = null,
    val isAgentLoading: Boolean = false,
    val agentError: String? = null,
    val activeToast: OsToastEvent? = null,
    val aiQuizLoadingSkillId: String? = null,
    val aiQuizError: String? = null,
    val projectVerifyLoadingId: String? = null,
    val projectVerifyError: String? = null,
    val interviewPrepRole: InternshipRole? = null,
    val interviewPrepText: String = "",
    val isInterviewPrepStreaming: Boolean = false,
    val interviewPrepError: String? = null
) {
    val recommendedMicroGoal: DailyMicroGoal
        get() {
            val doneToday = todayIso.isNotBlank() && dailyStreak.lastCheckInDate == todayIso
            val (title, mod) = when {
                !careerState.hasActivePlan ->
                    "Lock in your Target Role using Discover AI" to CareerModule.DISCOVER
                careerState.skills.any { !it.learned } -> {
                    val nextSkill = careerState.skills.first { !it.learned }.name
                    "Pass \"$nextSkill\" readiness check in Learn" to CareerModule.LEARN
                }
                careerState.projects.any { !it.completed } -> {
                    val nextProject = careerState.projects.first { !it.completed }.title
                    "Ship a milestone on $nextProject" to CareerModule.BUILD
                }
                careerState.identity.resumeBullets.isNotEmpty() ->
                    "Export & review your latest PDF Resume" to CareerModule.IDENTITY
                else ->
                    "Practice 1 AI mock interview drill in Jobs" to CareerModule.INTERNSHIPS
            }
            return DailyMicroGoal(title = title, module = mod, completedToday = doneToday)
        }
}

class CareerOsViewModel(
    private val userId: String?,
    private val userDisplayName: String,
    private val localStorage: CareerStateStorage,
    private val firestoreRepository: CareerFirestoreRepository?,
    private val aiRepository: CareerAiRepository = CareerAiRepository()
) : ViewModel() {

    private val isCloudSession: Boolean
        get() = !userId.isNullOrBlank() && firestoreRepository != null

    private val _uiState = MutableStateFlow(
        CareerOsUiState(
            careerState = personalizedFreshState(),
            todayIso = currentIsoDate(),
            cloudSyncStatus = if (!userId.isNullOrBlank()) CloudSyncStatus.SYNCING else CloudSyncStatus.LOCAL_GUEST
        )
    )
    val uiState: StateFlow<CareerOsUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null
    private var interviewPrepJob: Job? = null
    private var seededInitialWorkspace = false

    init {
        if (isCloudSession) {
            startCloudListeners(userId!!)
        } else {
            loadGuestLocalState()
        }
    }

    private fun loadGuestLocalState() {
        viewModelScope.launch {
            val savedState = localStorage.loadState()
            val savedStreak = localStorage.loadDailyStreak()
            _uiState.update { current ->
                current.copy(
                    careerState = savedState ?: current.careerState,
                    dailyStreak = savedStreak,
                    todayIso = currentIsoDate(),
                    cloudSyncStatus = CloudSyncStatus.LOCAL_GUEST,
                    cloudSyncError = null
                )
            }
        }
    }

    private fun startCloudListeners(uid: String) {
        val repo = firestoreRepository ?: return
        viewModelScope.launch {
            repo.observeWorkspace(uid)
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val message = firestoreError?.localizedMessage
                        ?: error.localizedMessage
                        ?: "Failed to sync VeloCareer workspace."
                    _uiState.update {
                        it.copy(
                            cloudSyncStatus = CloudSyncStatus.ERROR,
                            cloudSyncError = message
                        )
                    }
                }
                .collect { remoteState ->
                    if (remoteState == null) {
                        if (!seededInitialWorkspace) {
                            seededInitialWorkspace = true
                            val starter = localStorage.loadState() ?: personalizedFreshState()
                            _uiState.update { it.copy(careerState = starter) }
                            persistWorkspaceToCloud(starter)
                        }
                    } else {
                        seededInitialWorkspace = true
                        _uiState.update {
                            it.copy(
                                careerState = remoteState,
                                cloudSyncStatus = CloudSyncStatus.SYNCED,
                                cloudSyncError = null
                            )
                        }
                    }
                }
        }

        viewModelScope.launch {
            repo.observeDailyStreak(uid)
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Daily streak listener error: ${error.message}")
                }
                .collect { streakDoc ->
                    _uiState.update {
                        it.copy(
                            dailyStreak = streakDoc,
                            todayIso = currentIsoDate()
                        )
                    }
                }
        }
    }

    private fun personalizedFreshState(): CareerState {
        val base = CareerPresets.freshStudentState()
        val cleanName = userDisplayName.trim()
        return if (cleanName.isNotBlank()) {
            base.copy(
                studentName = cleanName.take(80),
                identity = base.identity.copy(fullName = cleanName.take(80))
            )
        } else {
            base
        }
    }

    fun selectModule(module: CareerModule) {
        _uiState.update { it.copy(activeModule = module) }
    }

    fun toggleAgentPanel(open: Boolean? = null) {
        _uiState.update { current ->
            current.copy(isAgentPanelOpen = open ?: !current.isAgentPanelOpen)
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _uiState.update { it.copy(activeToast = null) }
    }

    fun completeDailyMicroGoal() {
        if (_uiState.value.isStreakSubmitting) return
        val goal = _uiState.value.recommendedMicroGoal
        val today = currentIsoDate()
        val yesterday = yesterdayIsoDate()

        viewModelScope.launch {
            _uiState.update { it.copy(isStreakSubmitting = true, todayIso = today) }
            val repo = firestoreRepository
            if (isCloudSession && repo != null) {
                val result = repo.recordDailyCheckIn(
                    promptTitle = goal.title,
                    todayIso = today,
                    yesterdayIso = yesterday
                )
                result.onSuccess { updatedDoc ->
                    _uiState.update {
                        it.copy(
                            dailyStreak = updatedDoc,
                            todayIso = today,
                            isStreakSubmitting = false,
                            cloudSyncStatus = CloudSyncStatus.SYNCED,
                            cloudSyncError = null
                        )
                    }
                    emitToast(
                        title = "Day ${updatedDoc.streakCount} Streak Synced",
                        detail = "Checked in today (${updatedDoc.totalCheckIns} total wins) • Cloud saved"
                    )
                }.onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isStreakSubmitting = false,
                            cloudSyncStatus = CloudSyncStatus.ERROR,
                            cloudSyncError = error.localizedMessage ?: "Could not save streak check-in."
                        )
                    }
                }
            } else {
                val prev = _uiState.value.dailyStreak
                val alreadyDone = prev.lastCheckInDate == today
                val nextStreak = when {
                    alreadyDone -> prev.streakCount.coerceAtLeast(1)
                    prev.lastCheckInDate == yesterday -> prev.streakCount + 1
                    else -> 1
                }
                val nextTotal = if (alreadyDone) prev.totalCheckIns.coerceAtLeast(1) else prev.totalCheckIns + 1
                val updatedDoc = DailyStreakDoc(
                    id = "local",
                    userId = "guest",
                    streakCount = nextStreak,
                    lastCheckInDate = today,
                    lastPromptTitle = goal.title,
                    totalCheckIns = nextTotal
                )
                localStorage.saveDailyStreak(updatedDoc)
                _uiState.update {
                    it.copy(
                        dailyStreak = updatedDoc,
                        todayIso = today,
                        isStreakSubmitting = false,
                        cloudSyncStatus = CloudSyncStatus.LOCAL_GUEST
                    )
                }
                emitToast(
                    title = "Day $nextStreak Streak Saved",
                    detail = "Checked in today ($nextTotal total wins) • Saved on device"
                )
            }
        }
    }

    fun onResumePdfExported(fileName: String) {
        emitToast(
            title = "Resume PDF Exported",
            detail = "Generated $fileName • Choose an app to share or save."
        )
    }

    fun onResumePdfError(message: String) {
        emitToast(
            title = "PDF Export Issue",
            detail = message
        )
    }

    fun switchPersonaMode(mode: PersonaMode) {
        val nextState = when (mode) {
            PersonaMode.FRESH -> personalizedFreshState()
            PersonaMode.DEMO_AARAV -> CareerPresets.demoAaravState()
        }
        val targetModule = if (mode == PersonaMode.FRESH) {
            CareerModule.DISCOVER
        } else {
            _uiState.value.activeModule
        }
        updateCareerState(nextState)
        _uiState.update {
            it.copy(
                activeModule = targetModule,
                discoverError = null,
                agentError = null
            )
        }
        emitToast(
            title = "OS Profile Switched: ${mode.label}",
            detail = if (mode == PersonaMode.DEMO_AARAV) {
                "Loaded Aarav's 7-module workspace (${nextState.readinessPercent}% readiness)."
            } else {
                "Reset to Fresh Student onboarding. Enter interests in Discover to generate your OS."
            }
        )
    }

    fun updateRawInterests(text: String) {
        _uiState.update { current ->
            current.copy(
                careerState = current.careerState.copy(rawInterestsInput = text),
                discoverError = null
            )
        }
    }

    // =========================================================================
    // MODULE 1: DISCOVER (Live Gemini Structured JSON Blueprint)
    // =========================================================================

    fun generateCareerBlueprint(rawInterests: String) {
        val trimmed = rawInterests.trim()
        if (trimmed.length < 8) {
            _uiState.update {
                it.copy(discoverError = "Add a little more context (year, subjects you enjoy, or what you dislike).")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDiscoverLoading = true,
                    discoverError = null
                )
            }
            try {
                val existingName = _uiState.value.careerState.studentName
                    .takeIf { it != "Student Explorer" } ?: "Student Builder"
                val generated = aiRepository.generateCareerPlan(trimmed, existingName)
                updateCareerState(generated)
                _uiState.update {
                    it.copy(
                        isDiscoverLoading = false,
                        discoverError = null
                    )
                }
                emitToast(
                    title = "VeloCareer Synthesized: ${generated.targetRole}",
                    detail = "Populated 4-step Roadmap, ${generated.skills.size} skills, ${generated.projects.size} projects & ${generated.internships.size} internships."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Discover blueprint error", e)
                _uiState.update {
                    it.copy(
                        isDiscoverLoading = false,
                        discoverError = e.localizedMessage ?: "Failed to generate VeloCareer plan."
                    )
                }
            }
        }
    }

    // =========================================================================
    // CONNECTED STATE ENGINE (Cross-Module Sync Loop)
    // =========================================================================

    fun markSkillLearned(skillId: String) {
        val current = _uiState.value.careerState
        val targetSkill = current.skills.firstOrNull { it.id == skillId } ?: return
        if (targetSkill.learned) return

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
        updateCareerState(nextState)

        val delta = (nextState.readinessPercent - prevReadiness).coerceAtLeast(1)
        val unlockNote = unlockedTitle?.let { "Roadmap unlocked \"$it\"" } ?: "Roadmap synced"
        emitToast(
            title = "OS Sync: \"${targetSkill.name}\" Learned (+${delta}%)",
            detail = "$unlockNote • Added resume bullet • Cloud synced"
        )
    }

    fun addAndLearnCustomSkill(skillName: String) {
        val clean = skillName.trim()
        if (clean.isBlank()) return
        val current = _uiState.value.careerState

        val existing = current.skills.firstOrNull {
            it.name.equals(clean, ignoreCase = true) ||
                it.name.contains(clean, ignoreCase = true) ||
                clean.contains(it.name, ignoreCase = true)
        }
        if (existing != null && !existing.learned) {
            markSkillLearned(existing.id)
            return
        }
        if (existing != null && existing.learned) {
            emitToast(
                title = "Already Mastered",
                detail = "\"${existing.name}\" is already on your verified resume."
            )
            return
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
        updateCareerState(nextState)

        val delta = (nextState.readinessPercent - prevReadiness).coerceAtLeast(1)
        val unlockNote = unlockedTitle?.let { "Unlocked \"$it\"" } ?: "Roadmap synced"
        emitToast(
            title = "OS Sync: \"$clean\" Added (+${delta}%)",
            detail = "$unlockNote • Added to Resume & Cloud synced"
        )
    }

    fun refreshSkillQuizWithAi(skillId: String) {
        val current = _uiState.value.careerState
        val skill = current.skills.firstOrNull { it.id == skillId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(aiQuizLoadingSkillId = skillId, aiQuizError = null) }
            try {
                val fresh = aiRepository.generateFreshQuiz(skill.name, current.targetRole)
                var updatedStateForCloud: CareerState? = null
                _uiState.update { ui ->
                    val updatedSkills = ui.careerState.skills.map {
                        if (it.id == skillId) {
                            it.copy(
                                quizQuestion = fresh.question,
                                quizOptions = fresh.options,
                                correctOptionIndex = fresh.correctIndex,
                                quizExplanation = fresh.explanation
                            )
                        } else it
                    }
                    val nextCareer = ui.careerState.copy(skills = updatedSkills)
                    updatedStateForCloud = nextCareer
                    ui.copy(
                        careerState = nextCareer,
                        aiQuizLoadingSkillId = null,
                        aiQuizError = null
                    )
                }
                updatedStateForCloud?.let { persistWorkspaceToCloud(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz refresh failed", e)
                _uiState.update {
                    it.copy(
                        aiQuizLoadingSkillId = null,
                        aiQuizError = e.localizedMessage ?: "Failed to load fresh AI check."
                    )
                }
            }
        }
    }

    fun toggleProjectStep(projectId: String, stepIndex: Int) {
        val current = _uiState.value.careerState
        val updated = current.projects.map { proj ->
            if (proj.id == projectId && stepIndex in proj.completedSteps.indices) {
                val mutable = proj.completedSteps.toMutableList()
                mutable[stepIndex] = !mutable[stepIndex]
                proj.copy(completedSteps = mutable)
            } else proj
        }
        updateCareerState(current.copy(projects = updated))
    }

    fun updateProjectRepoUrl(projectId: String, url: String) {
        val current = _uiState.value.careerState
        val updated = current.projects.map { proj ->
            if (proj.id == projectId) proj.copy(repoUrl = url) else proj
        }
        updateCareerState(current.copy(projects = updated))
    }

    fun markProjectCompleted(
        projectId: String,
        polishedBullet: String? = null,
        verificationNote: String? = null
    ) {
        val current = _uiState.value.careerState
        val targetProject = current.projects.firstOrNull { it.id == projectId } ?: return
        if (targetProject.completed && polishedBullet == null) return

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
        updateCareerState(nextState)

        val delta = (nextState.readinessPercent - prevReadiness).coerceAtLeast(1)
        val unlockNote = unlockedTitle?.let { "Unlocked \"$it\"" } ?: "Roadmap progressed"
        emitToast(
            title = "Project Shipped: ${targetProject.title} (+${delta}%)",
            detail = "$unlockNote • Impact bullet added to Resume • Cloud synced"
        )
    }

    fun verifyProjectWithAi(projectId: String, notes: String) {
        val current = _uiState.value.careerState
        val project = current.projects.firstOrNull { it.id == projectId } ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(projectVerifyLoadingId = projectId, projectVerifyError = null) }
            try {
                val result = aiRepository.verifyProject(project, notes, current.targetRole)
                _uiState.update { it.copy(projectVerifyLoadingId = null) }
                if (result.verified) {
                    markProjectCompleted(
                        projectId = projectId,
                        polishedBullet = result.polishedResumeBullet,
                        verificationNote = result.feedback
                    )
                } else {
                    val updated = _uiState.value.careerState.projects.map {
                        if (it.id == projectId) {
                            it.copy(
                                aiVerificationNote = result.feedback,
                                resumeBullet = result.polishedResumeBullet
                            )
                        } else it
                    }
                    updateCareerState(_uiState.value.careerState.copy(projects = updated))
                    emitToast(
                        title = "AI Reviewer Feedback Ready",
                        detail = "Review suggestions in Build & Showcase to finalize verification."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Project verify failed", e)
                _uiState.update {
                    it.copy(
                        projectVerifyLoadingId = null,
                        projectVerifyError = e.localizedMessage ?: "AI verification failed."
                    )
                }
            }
        }
    }

    fun completeRoadmapStep(nodeId: String) {
        val current = _uiState.value.careerState
        val idx = current.roadmap.indexOfFirst { it.id == nodeId }
        if (idx == -1) return
        val node = current.roadmap[idx]
        if (node.status == RoadmapStatus.LOCKED || node.status == RoadmapStatus.COMPLETED) return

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
        updateCareerState(nextState)
        val delta = (nextState.readinessPercent - prevReadiness).coerceAtLeast(1)
        emitToast(
            title = "Milestone Completed (+${delta}%)",
            detail = unlockedNext?.let { "Unlocked next node: $it" } ?: "All current milestones unlocked!"
        )
    }

    fun toggleOpportunityBookmark(opportunityId: String) {
        val current = _uiState.value.careerState
        val updated = current.opportunities.map {
            if (it.id == opportunityId) it.copy(bookmarked = !it.bookmarked) else it
        }
        updateCareerState(current.copy(opportunities = updated))
    }

    fun toggleInternshipApplied(roleId: String) {
        val current = _uiState.value.careerState
        val target = current.internships.firstOrNull { it.id == roleId } ?: return
        val nextApplied = !target.applied
        val updated = current.internships.map {
            if (it.id == roleId) it.copy(applied = nextApplied) else it
        }
        updateCareerState(current.copy(internships = updated))
        if (nextApplied) {
            emitToast(
                title = "Application Tracked: ${target.company}",
                detail = "${target.roleTitle} marked as Applied (${current.matchScoreFor(target)}% match)."
            )
        }
    }

    // =========================================================================
    // MODULE 7: STREAMING AI INTERVIEW PREP
    // =========================================================================

    fun openInterviewPrep(role: InternshipRole) {
        interviewPrepJob?.cancel()
        _uiState.update {
            it.copy(
                interviewPrepRole = role,
                interviewPrepText = "",
                isInterviewPrepStreaming = true,
                interviewPrepError = null
            )
        }
        val stateSnapshot = _uiState.value.careerState
        interviewPrepJob = viewModelScope.launch {
            try {
                aiRepository.streamInterviewPrep(role, stateSnapshot).collect { partial ->
                    _uiState.update {
                        it.copy(
                            interviewPrepText = partial,
                            isInterviewPrepStreaming = true
                        )
                    }
                }
                _uiState.update { it.copy(isInterviewPrepStreaming = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Interview prep stream error", e)
                _uiState.update {
                    it.copy(
                        isInterviewPrepStreaming = false,
                        interviewPrepError = e.localizedMessage ?: "Failed to generate interview prep."
                    )
                }
            }
        }
    }

    fun closeInterviewPrep() {
        interviewPrepJob?.cancel()
        _uiState.update {
            it.copy(
                interviewPrepRole = null,
                isInterviewPrepStreaming = false,
                interviewPrepError = null
            )
        }
    }

    // =========================================================================
    // MODULE 8: AI CAREER AGENT (Tool-like Direct State Updates)
    // =========================================================================

    fun sendAgentMessage(messageText: String) {
        val clean = messageText.trim()
        if (clean.isBlank() || _uiState.value.isAgentLoading) return

        val userMsg = AgentMessage(
            id = "usr_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = clean
        )
        val stateWithUser = _uiState.value.careerState.copy(
            agentMessages = _uiState.value.careerState.agentMessages + userMsg
        )
        updateCareerState(stateWithUser)
        _uiState.update { it.copy(isAgentLoading = true, agentError = null) }

        viewModelScope.launch {
            try {
                val result = aiRepository.sendAgentMessage(clean, stateWithUser)
                val appliedDescriptions = executeAgentCommands(result.commands)

                val latestState = _uiState.value.careerState
                val botMsg = AgentMessage(
                    id = "bot_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    text = result.reply,
                    appliedActions = appliedDescriptions
                )
                updateCareerState(
                    latestState.copy(agentMessages = latestState.agentMessages + botMsg)
                )
                _uiState.update { it.copy(isAgentLoading = false, agentError = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Career Agent error", e)
                _uiState.update {
                    it.copy(
                        isAgentLoading = false,
                        agentError = e.localizedMessage ?: "AI Career Agent encountered an error."
                    )
                }
            }
        }
    }

    private fun executeAgentCommands(commands: List<AgentActionCommand>): List<String> {
        if (commands.isEmpty()) return emptyList()
        val summaries = mutableListOf<String>()

        commands.forEach { cmd ->
            val current = _uiState.value.careerState
            when (cmd.type) {
                AgentActionType.MARK_SKILL_LEARNED -> {
                    val match = current.skills.firstOrNull {
                        !it.learned && (
                            it.name.equals(cmd.targetValue, ignoreCase = true) ||
                                it.name.contains(cmd.targetValue, ignoreCase = true) ||
                                cmd.targetValue.contains(it.name, ignoreCase = true)
                            )
                    } ?: current.skills.firstOrNull { !it.learned }

                    if (match != null) {
                        markSkillLearned(match.id)
                        summaries += "Learned ${match.name}"
                    } else if (cmd.targetValue.isNotBlank()) {
                        addAndLearnCustomSkill(cmd.targetValue)
                        summaries += "Added & learned ${cmd.targetValue}"
                    }
                }

                AgentActionType.ADD_LEARNED_SKILL -> {
                    val skillName = cmd.targetValue.ifBlank { "Core Engineering" }
                    addAndLearnCustomSkill(skillName)
                    summaries += "Learned $skillName"
                }

                AgentActionType.COMPLETE_PROJECT -> {
                    val match = current.projects.firstOrNull {
                        !it.completed && cmd.targetValue.isNotBlank() &&
                            it.title.contains(cmd.targetValue, ignoreCase = true)
                    } ?: current.projects.firstOrNull { !it.completed }

                    if (match != null) {
                        markProjectCompleted(match.id)
                        summaries += "Completed ${match.title}"
                    } else {
                        val synthetic = PortfolioProject(
                            id = "proj_agent_${UUID.randomUUID().toString().take(6)}",
                            title = cmd.targetValue.ifBlank { "${current.targetRole} Capstone" },
                            difficulty = "Applied",
                            description = "Verified via AI Career Agent.",
                            techStack = current.identity.resumeSkills.take(3).ifEmpty { listOf("Git", "Systems") },
                            checklist = listOf("Design", "Build", "Verify"),
                            completedSteps = listOf(true, true, true),
                            resumeBullet = "Built and shipped ${cmd.targetValue.ifBlank { "${current.targetRole} Capstone" }} verified inside VeloCareer.",
                            repoUrl = "",
                            completed = false
                        )
                        updateCareerState(current.copy(projects = current.projects + synthetic))
                        markProjectCompleted(synthetic.id)
                        summaries += "Completed ${synthetic.title}"
                    }
                }

                AgentActionType.UNLOCK_NEXT_ROADMAP -> {
                    val nextActive = current.roadmap.firstOrNull { it.status == RoadmapStatus.ACTIVE }
                    if (nextActive != null) {
                        completeRoadmapStep(nextActive.id)
                        summaries += "Advanced Roadmap"
                    }
                }

                AgentActionType.UPDATE_TARGET_ROLE -> {
                    if (cmd.targetValue.isNotBlank()) {
                        val updatedIdentity = current.identity.copy(
                            linkedInHeadline = "${current.collegeContext} | Aspiring ${cmd.targetValue}"
                        )
                        updateCareerState(
                            current.copy(
                                targetRole = cmd.targetValue,
                                identity = updatedIdentity
                            )
                        )
                        emitToast(
                            title = "Target Role Updated",
                            detail = "Active role set to ${cmd.targetValue} across all modules."
                        )
                        summaries += "Target Role -> ${cmd.targetValue}"
                    }
                }

                AgentActionType.NONE -> Unit
            }
        }
        return summaries.distinct()
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private fun advanceRoadmap(roadmap: List<RoadmapNode>): Pair<List<RoadmapNode>, String?> {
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

    private fun syncIdentity(
        base: com.example.data.ProfessionalIdentity,
        targetRole: String,
        addedSkills: List<String>,
        addedBullet: String
    ): com.example.data.ProfessionalIdentity {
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

    private fun updateCareerState(nextState: CareerState) {
        _uiState.update { it.copy(careerState = nextState) }
        persistWorkspaceToCloud(nextState)
    }

    private fun persistWorkspaceToCloud(state: CareerState) {
        viewModelScope.launch {
            localStorage.saveState(state)
            val repo = firestoreRepository
            if (!isCloudSession || repo == null) {
                _uiState.update {
                    it.copy(
                        cloudSyncStatus = CloudSyncStatus.LOCAL_GUEST,
                        cloudSyncError = null
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(cloudSyncStatus = CloudSyncStatus.SYNCING) }
            val result = repo.saveWorkspace(state)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        cloudSyncStatus = CloudSyncStatus.SYNCED,
                        cloudSyncError = null
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        cloudSyncStatus = CloudSyncStatus.ERROR,
                        cloudSyncError = error.localizedMessage ?: "Cloud sync failed."
                    )
                }
            }
        }
    }

    private fun emitToast(title: String, detail: String) {
        toastJob?.cancel()
        val event = OsToastEvent(
            id = System.currentTimeMillis(),
            title = title,
            detail = detail
        )
        _uiState.update { it.copy(activeToast = event) }
        toastJob = viewModelScope.launch {
            delay(4500L)
            _uiState.update { current ->
                if (current.activeToast?.id == event.id) current.copy(activeToast = null) else current
            }
        }
    }

    private fun currentIsoDate(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(Calendar.getInstance().time)
    }

    private fun yesterdayIsoDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    companion object {
        fun provideFactory(
            context: Context,
            userId: String?,
            userDisplayName: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                CareerOsViewModel(
                    userId = userId?.takeIf { it.isNotBlank() },
                    userDisplayName = userDisplayName,
                    localStorage = CareerStateStorage(appContext),
                    firestoreRepository = if (!userId.isNullOrBlank()) {
                        CareerFirestoreRepository(appContext)
                    } else null
                )
            }
        }
    }
}
