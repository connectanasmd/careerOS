package com.example.viewmodel

import androidx.compose.runtime.Immutable
import com.example.data.CareerModule
import com.example.data.CareerPresets
import com.example.data.CareerState
import com.example.data.DailyStreakDoc
import com.example.data.InternshipRole
import com.example.data.OsToastEvent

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
    val isBlueprintRefining: Boolean = false,
    val blueprintSourceNote: String? = null,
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
