package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AgentMessage
import com.example.data.CareerAiCache
import com.example.data.CareerAiClient
import com.example.data.CareerAiRepository
import com.example.data.CareerFirestoreRepository
import com.example.data.CareerModule
import com.example.data.CareerPresets
import com.example.data.CareerStarterMatcher
import com.example.data.CareerState
import com.example.data.CareerStateEngine
import com.example.data.CareerStateStorage
import com.example.data.CustomSkillOutcome
import com.example.data.InputSanitizer
import com.example.data.InternshipRole
import com.example.data.OsToastEvent
import com.example.data.PersonaMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private const val TAG = "CareerOsViewModel"

class CareerOsViewModel(
    private val userId: String?,
    private val userDisplayName: String,
    private val localStorage: CareerStateStorage,
    private val firestoreRepository: CareerFirestoreRepository?,
    private val aiRepository: CareerAiClient = CareerAiRepository(),
    private val aiCache: CareerAiCache? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CareerOsUiState(
            careerState = personalizedFreshState(),
            todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().time),
            cloudSyncStatus = if (!userId.isNullOrBlank()) CloudSyncStatus.SYNCING else CloudSyncStatus.LOCAL_GUEST
        )
    )
    val uiState: StateFlow<CareerOsUiState> = _uiState.asStateFlow()

    private var toastJob: Job? = null
    private var interviewPrepJob: Job? = null
    private var discoverJob: Job? = null

    @Volatile
    private var hasUserMutatedState = false

    private val syncCoordinator = WorkspaceSyncCoordinator(
        userId = userId,
        localStorage = localStorage,
        firestoreRepository = firestoreRepository,
        scope = viewModelScope,
        uiState = _uiState,
        personalizedFreshProvider = ::personalizedFreshState,
        hasUserMutated = { hasUserMutatedState },
        emitToast = ::emitToast
    )

    init {
        if (syncCoordinator.isCloudSession) {
            syncCoordinator.startCloudListeners(userId!!)
        } else {
            syncCoordinator.loadGuestLocalState()
        }
    }

    private fun personalizedFreshState(): CareerState {
        val base = CareerPresets.freshStudentState()
        val cleanName = InputSanitizer.sanitizeText(userDisplayName, 80).trim()
        return if (cleanName.isNotBlank()) {
            base.copy(studentName = cleanName, identity = base.identity.copy(fullName = cleanName))
        } else {
            base
        }
    }

    fun selectModule(module: CareerModule) {
        _uiState.update { it.copy(activeModule = module) }
    }

    fun toggleAgentPanel(open: Boolean? = null) {
        _uiState.update { current -> current.copy(isAgentPanelOpen = open ?: !current.isAgentPanelOpen) }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _uiState.update { it.copy(activeToast = null) }
    }

    fun completeDailyMicroGoal() {
        if (_uiState.value.isStreakSubmitting) return
        hasUserMutatedState = true
        val state = _uiState.value
        syncCoordinator.submitDailyCheckIn(state.recommendedMicroGoal.title, state.dailyStreak)
    }

    fun onResumePdfExported(fileName: String) {
        emitToast("Resume PDF Exported", "Generated $fileName • Choose an app to share or save.")
    }

    fun onResumePdfError(message: String) {
        emitToast("PDF Export Issue", message)
    }

    fun switchPersonaMode(mode: PersonaMode) {
        discoverJob?.cancel()
        val nextState = when (mode) {
            PersonaMode.FRESH -> personalizedFreshState()
            PersonaMode.DEMO_AARAV -> CareerPresets.demoAaravState()
        }
        val targetModule = if (mode == PersonaMode.FRESH) CareerModule.DISCOVER else _uiState.value.activeModule
        updateCareerState(nextState)
        _uiState.update {
            it.copy(
                activeModule = targetModule,
                isDiscoverLoading = false,
                isBlueprintRefining = false,
                blueprintSourceNote = null,
                discoverError = null,
                agentError = null
            )
        }
        emitToast(
            "OS Profile Switched: ${mode.label}",
            if (mode == PersonaMode.DEMO_AARAV) {
                "Loaded Aarav's 7-module workspace (${nextState.readinessPercent}% readiness)."
            } else {
                "Reset to Fresh Student onboarding. Enter interests in Discover to generate your OS."
            }
        )
    }

    fun updateRawInterests(text: String) {
        hasUserMutatedState = true
        val clean = InputSanitizer.sanitizeText(text, InputSanitizer.MAX_INTERESTS_LENGTH, allowNewlines = true)
        _uiState.update { current ->
            current.copy(careerState = current.careerState.copy(rawInterestsInput = clean), discoverError = null)
        }
    }

    fun generateCareerBlueprint(rawInterests: String) {
        val trimmed = InputSanitizer.sanitizeText(rawInterests, InputSanitizer.MAX_INTERESTS_LENGTH, allowNewlines = true).trim()
        if (trimmed.length < 8) {
            _uiState.update {
                it.copy(discoverError = "Add a little more context (class/year, subjects you enjoy, or what you dislike).")
            }
            return
        }
        hasUserMutatedState = true
        discoverJob?.cancel()

        discoverJob = viewModelScope.launch {
            val existingName = _uiState.value.careerState.studentName.takeIf { it != "Student Explorer" } ?: "Student Builder"
            val cached = aiCache?.getCachedBlueprint(trimmed)
            if (cached != null) {
                val restored = cached.copy(
                    personaMode = PersonaMode.FRESH,
                    studentName = existingName,
                    rawInterestsInput = trimmed,
                    identity = cached.identity.copy(fullName = existingName)
                )
                updateCareerState(restored)
                _uiState.update {
                    it.copy(
                        isDiscoverLoading = false,
                        isBlueprintRefining = true,
                        blueprintSourceNote = "Instant cache • Refreshing with AI",
                        discoverError = null
                    )
                }
                emitToast(
                    "Loaded Instant Plan: ${restored.targetRole}",
                    "Refreshing personalized details with Gemini in the background."
                )
            } else {
                val starter = CareerStarterMatcher.matchStarterBlueprint(trimmed, existingName)
                updateCareerState(starter)
                _uiState.update {
                    it.copy(
                        isDiscoverLoading = false,
                        isBlueprintRefining = true,
                        blueprintSourceNote = "Starter ready • Refining with AI",
                        discoverError = null
                    )
                }
            }

            try {
                val generated = aiRepository.generateCareerPlan(trimmed, existingName)
                aiCache?.putBlueprint(trimmed, generated)
                updateCareerState(generated)
                _uiState.update {
                    it.copy(
                        isDiscoverLoading = false,
                        isBlueprintRefining = false,
                        blueprintSourceNote = "AI Personalized",
                        discoverError = null
                    )
                }
                emitToast(
                    "VeloCareer Synthesized: ${generated.targetRole}",
                    "Populated 4-step Roadmap, ${generated.skills.size} skills, ${generated.projects.size} projects & ${generated.internships.size} internships."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Discover blueprint error", e)
                _uiState.update {
                    it.copy(
                        isDiscoverLoading = false,
                        isBlueprintRefining = false,
                        blueprintSourceNote = if (cached != null) "Using cached plan" else null,
                        discoverError = if (cached != null) null else (e.localizedMessage ?: "Failed to generate VeloCareer plan.")
                    )
                }
            }
        }
    }

    fun markSkillLearned(skillId: String) {
        val outcome = CareerStateEngine.markSkillLearned(_uiState.value.careerState, skillId) ?: return
        updateCareerState(outcome.nextState)
        val unlockNote = outcome.unlockedTitle?.let { "Roadmap unlocked \"$it\"" } ?: "Roadmap synced"
        emitToast("OS Sync: \"${outcome.skillName}\" Learned (+${outcome.deltaPercent}%)", "$unlockNote • Added resume bullet • Synced")
    }

    fun addAndLearnCustomSkill(skillName: String) {
        when (val outcome = CareerStateEngine.addOrLearnCustomSkill(_uiState.value.careerState, skillName)) {
            CustomSkillOutcome.EmptyInput -> Unit
            is CustomSkillOutcome.AlreadyLearned -> emitToast("Already Mastered", "\"${outcome.skillName}\" is already on your verified resume.")
            is CustomSkillOutcome.LearnedExisting -> {
                updateCareerState(outcome.nextState)
                val unlockNote = outcome.unlockedTitle?.let { "Roadmap unlocked \"$it\"" } ?: "Roadmap synced"
                emitToast("OS Sync: \"${outcome.skillName}\" Learned (+${outcome.deltaPercent}%)", "$unlockNote • Added resume bullet • Synced")
            }
            is CustomSkillOutcome.AddedAndLearned -> {
                updateCareerState(outcome.nextState)
                val unlockNote = outcome.unlockedTitle?.let { "Unlocked \"$it\"" } ?: "Roadmap synced"
                emitToast("OS Sync: \"${outcome.skillName}\" Added (+${outcome.deltaPercent}%)", "$unlockNote • Added to Resume & Synced")
            }
        }
    }

    fun refreshSkillQuizWithAi(skillId: String) {
        val current = _uiState.value.careerState
        val skill = current.skills.firstOrNull { it.id == skillId } ?: return
        viewModelScope.launch {
            val cachedQuiz = aiCache?.getCachedQuiz(skill.name, current.targetRole)
            if (cachedQuiz != null && cachedQuiz.question != skill.quizQuestion) {
                applyQuizUpdate(skillId, cachedQuiz)
                return@launch
            }
            _uiState.update { it.copy(aiQuizLoadingSkillId = skillId, aiQuizError = null) }
            try {
                val fresh = aiRepository.generateFreshQuiz(skill.name, current.targetRole)
                aiCache?.putQuiz(skill.name, current.targetRole, fresh)
                applyQuizUpdate(skillId, fresh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz refresh failed", e)
                _uiState.update {
                    it.copy(aiQuizLoadingSkillId = null, aiQuizError = e.localizedMessage ?: "Failed to load fresh AI check.")
                }
            }
        }
    }

    private fun applyQuizUpdate(skillId: String, fresh: com.example.data.QuizCheckResult) {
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
            ui.copy(careerState = nextCareer, aiQuizLoadingSkillId = null, aiQuizError = null)
        }
        updatedStateForCloud?.let { syncCoordinator.persistWorkspace(it) }
    }

    fun toggleProjectStep(projectId: String, stepIndex: Int) {
        updateCareerState(CareerStateEngine.toggleProjectStep(_uiState.value.careerState, projectId, stepIndex))
    }

    fun updateProjectRepoUrl(projectId: String, url: String) {
        _uiState.update { it.copy(projectVerifyError = null) }
        updateCareerState(CareerStateEngine.updateProjectRepoUrl(_uiState.value.careerState, projectId, url))
    }

    fun markProjectCompleted(projectId: String, polishedBullet: String? = null, verificationNote: String? = null) {
        val outcome = CareerStateEngine.markProjectCompleted(_uiState.value.careerState, projectId, polishedBullet, verificationNote) ?: return
        updateCareerState(outcome.nextState)
        val unlockNote = outcome.unlockedTitle?.let { "Unlocked \"$it\"" } ?: "Roadmap progressed"
        emitToast("Project Shipped: ${outcome.projectTitle} (+${outcome.deltaPercent}%)", "$unlockNote • Impact bullet added to Resume • Synced")
    }

    fun verifyProjectWithAi(projectId: String, notes: String) {
        val current = _uiState.value.careerState
        val project = current.projects.firstOrNull { it.id == projectId } ?: return
        val urlError = InputSanitizer.validateRepoUrl(project.repoUrl)
        if (urlError != null) {
            _uiState.update { it.copy(projectVerifyError = urlError) }
            return
        }

        val cleanNotes = InputSanitizer.sanitizeText(notes, InputSanitizer.MAX_BUILD_NOTES_LENGTH, allowNewlines = true)
        viewModelScope.launch {
            _uiState.update { it.copy(projectVerifyLoadingId = projectId, projectVerifyError = null) }
            try {
                val result = aiRepository.verifyProject(project, cleanNotes, current.targetRole)
                _uiState.update { it.copy(projectVerifyLoadingId = null) }
                if (result.verified) {
                    markProjectCompleted(projectId, result.polishedResumeBullet, result.feedback)
                } else {
                    val updated = _uiState.value.careerState.projects.map {
                        if (it.id == projectId) it.copy(aiVerificationNote = result.feedback, resumeBullet = result.polishedResumeBullet) else it
                    }
                    updateCareerState(_uiState.value.careerState.copy(projects = updated))
                    emitToast("AI Reviewer Feedback Ready", "Review suggestions in Build & Showcase to finalize verification.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Project verify failed", e)
                _uiState.update {
                    it.copy(projectVerifyLoadingId = null, projectVerifyError = e.localizedMessage ?: "AI verification failed.")
                }
            }
        }
    }

    fun completeRoadmapStep(nodeId: String) {
        val outcome = CareerStateEngine.completeRoadmapStep(_uiState.value.careerState, nodeId) ?: return
        updateCareerState(outcome.nextState)
        emitToast(
            "Milestone Completed (+${outcome.deltaPercent}%)",
            outcome.unlockedTitle?.let { "Unlocked next node: $it" } ?: "All current milestones unlocked!"
        )
    }

    fun toggleOpportunityBookmark(opportunityId: String) {
        updateCareerState(CareerStateEngine.toggleOpportunityBookmark(_uiState.value.careerState, opportunityId))
    }

    fun toggleInternshipApplied(roleId: String) {
        val prevState = _uiState.value.careerState
        val (updated, newlyApplied) = CareerStateEngine.toggleInternshipApplied(prevState, roleId)
        updateCareerState(updated)
        if (newlyApplied != null) {
            emitToast(
                "Application Tracked: ${newlyApplied.company}",
                "${newlyApplied.roleTitle} marked as Applied (${prevState.matchScoreFor(newlyApplied)}% match)."
            )
        }
    }

    fun openInterviewPrep(role: InternshipRole) {
        interviewPrepJob?.cancel()
        _uiState.update {
            it.copy(interviewPrepRole = role, interviewPrepText = "", isInterviewPrepStreaming = true, interviewPrepError = null)
        }
        val stateSnapshot = _uiState.value.careerState
        interviewPrepJob = viewModelScope.launch {
            try {
                aiRepository.streamInterviewPrep(role, stateSnapshot).collect { partial ->
                    _uiState.update { it.copy(interviewPrepText = partial, isInterviewPrepStreaming = true) }
                }
                _uiState.update { it.copy(isInterviewPrepStreaming = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Interview prep stream error", e)
                _uiState.update {
                    it.copy(isInterviewPrepStreaming = false, interviewPrepError = e.localizedMessage ?: "Failed to generate interview prep.")
                }
            }
        }
    }

    fun closeInterviewPrep() {
        interviewPrepJob?.cancel()
        _uiState.update { it.copy(interviewPrepRole = null, isInterviewPrepStreaming = false, interviewPrepError = null) }
    }

    fun sendAgentMessage(messageText: String) {
        val clean = InputSanitizer.sanitizeText(messageText, InputSanitizer.MAX_AGENT_MESSAGE_LENGTH, allowNewlines = true).trim()
        if (clean.isBlank() || _uiState.value.isAgentLoading) return

        val userMsg = AgentMessage(id = "usr_${UUID.randomUUID().toString().take(8)}", isUser = true, text = clean)
        val stateWithUser = _uiState.value.careerState.copy(agentMessages = _uiState.value.careerState.agentMessages + userMsg)
        updateCareerState(stateWithUser)
        _uiState.update { it.copy(isAgentLoading = true, agentError = null) }

        viewModelScope.launch {
            try {
                val result = aiRepository.sendAgentMessage(clean, stateWithUser)
                val execution = AgentCommandExecutor.executeAll(_uiState.value.careerState, result.commands)
                val botMsg = AgentMessage(
                    id = "bot_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    text = result.reply,
                    appliedActions = execution.appliedSummaries
                )
                updateCareerState(execution.nextState.copy(agentMessages = execution.nextState.agentMessages + botMsg))
                _uiState.update { it.copy(isAgentLoading = false, agentError = null) }
                if (execution.toastTitle != null && execution.toastDetail != null) {
                    emitToast(execution.toastTitle, execution.toastDetail)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Career Agent error", e)
                _uiState.update {
                    it.copy(isAgentLoading = false, agentError = e.localizedMessage ?: "AI Career Agent encountered an error.")
                }
            }
        }
    }

    private fun updateCareerState(nextState: CareerState) {
        hasUserMutatedState = true
        _uiState.update { it.copy(careerState = nextState) }
        syncCoordinator.persistWorkspace(nextState)
    }

    private fun emitToast(title: String, detail: String) {
        toastJob?.cancel()
        val event = OsToastEvent(id = System.currentTimeMillis(), title = title, detail = detail)
        _uiState.update { it.copy(activeToast = event) }
        toastJob = viewModelScope.launch {
            delay(4500L)
            _uiState.update { current ->
                if (current.activeToast?.id == event.id) current.copy(activeToast = null) else current
            }
        }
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
                    firestoreRepository = if (!userId.isNullOrBlank()) CareerFirestoreRepository(appContext) else null,
                    aiCache = CareerAiCache(appContext)
                )
            }
        }
    }
}
