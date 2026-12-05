package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AgentActionCommand
import com.example.data.AgentActionType
import com.example.data.AgentTurnResult
import com.example.data.CareerAiClient
import com.example.data.CareerModule
import com.example.data.CareerPresets
import com.example.data.CareerState
import com.example.data.CareerStateStorage
import com.example.data.InternshipRole
import com.example.data.PersonaMode
import com.example.data.PortfolioProject
import com.example.data.ProjectVerificationResult
import com.example.data.QuizCheckResult
import com.example.data.RoadmapStatus
import com.example.viewmodel.CareerOsViewModel
import com.example.viewmodel.CloudSyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeCareerAiClient : CareerAiClient {
    var shouldFailDiscover = false
    var shouldVerifyPass = true
    var nextAgentResult = AgentTurnResult(reply = "Updated your OS.", commands = emptyList())

    override suspend fun generateCareerPlan(rawInterests: String, existingName: String): CareerState {
        if (shouldFailDiscover) throw IllegalStateException("Simulated AI outage")
        return CareerPresets.demoAaravState().copy(
            personaMode = PersonaMode.FRESH,
            studentName = existingName,
            rawInterestsInput = rawInterests,
            targetRole = "Robotics & Embedded Systems"
        )
    }

    override suspend fun generateFreshQuiz(skillName: String, targetRole: String): QuizCheckResult =
        QuizCheckResult(
            question = "Fresh AI check for $skillName?",
            options = listOf("Option A", "Option B", "Option C", "Option D"),
            correctIndex = 1,
            explanation = "Option B directly applies $skillName to $targetRole."
        )

    override suspend fun verifyProject(
        project: PortfolioProject,
        buildNotes: String,
        targetRole: String
    ): ProjectVerificationResult = ProjectVerificationResult(
        verified = shouldVerifyPass,
        feedback = if (shouldVerifyPass) "Strong architecture for $targetRole." else "Add architecture metrics.",
        polishedResumeBullet = "Engineered ${project.title} delivering sub-50ms latency for $targetRole."
    )

    override fun streamInterviewPrep(role: InternshipRole, state: CareerState): Flow<String> = flow {
        emit("1. Likely Questions\n")
        emit("1. Likely Questions\n- Explain ${role.requiredSkills.firstOrNull() ?: "core design"}")
    }

    override suspend fun sendAgentMessage(userMessage: String, state: CareerState): AgentTurnResult = nextAgentResult
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CareerOsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var fakeAi: FakeCareerAiClient

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking { CareerStateStorage(context).clearAll() }
        fakeAi = FakeCareerAiClient()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): CareerOsViewModel {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return CareerOsViewModel(
            userId = null,
            userDisplayName = "Riya Sharma",
            localStorage = CareerStateStorage(context),
            firestoreRepository = null,
            aiRepository = fakeAi
        )
    }

    @Test
    fun generateCareerBlueprint_validatesShortInputHandlesFailureAndSucceeds() = runBlocking {
        val vm = createViewModel()
        assertEquals("Riya Sharma", vm.uiState.value.careerState.studentName)
        assertEquals(CloudSyncStatus.LOCAL_GUEST, vm.uiState.value.cloudSyncStatus)

        // Short input rejected synchronously
        vm.generateCareerBlueprint("hi")
        assertNotNull(vm.uiState.value.discoverError)

        // AI error surfaced cleanly
        fakeAi.shouldFailDiscover = true
        vm.generateCareerBlueprint("Class 10 student who loves robotics and math")
        assertFalse(vm.uiState.value.isDiscoverLoading)
        assertTrue(vm.uiState.value.discoverError!!.contains("Simulated AI outage"))

        // AI success updates full OS state
        fakeAi.shouldFailDiscover = false
        vm.generateCareerBlueprint("Class 10 student who loves robotics and math")
        assertFalse(vm.uiState.value.isDiscoverLoading)
        assertNull(vm.uiState.value.discoverError)
        assertEquals("Robotics & Embedded Systems", vm.uiState.value.careerState.targetRole)
        vm.dismissToast()
    }

    @Test
    fun learnBuildRoadmapExploreAndInternshipsFlows_updateUiState() = runBlocking {
        val vm = createViewModel()
        vm.switchPersonaMode(PersonaMode.DEMO_AARAV)

        // Refresh AI quiz
        val firstSkill = vm.uiState.value.careerState.skills.first { !it.learned }
        vm.refreshSkillQuizWithAi(firstSkill.id)
        val refreshedSkill = vm.uiState.value.careerState.skills.first { it.id == firstSkill.id }
        assertEquals("Fresh AI check for ${firstSkill.name}?", refreshedSkill.quizQuestion)

        // Repo URL unsafe scheme rejected before calling AI verify
        val proj = vm.uiState.value.careerState.projects.first { !it.completed }
        vm.updateProjectRepoUrl(proj.id, "javascript:alert(1)")
        vm.verifyProjectWithAi(proj.id, "Built API")
        assertNotNull(vm.uiState.value.projectVerifyError)

        // Valid URL + AI review needing changes keeps project incomplete with feedback note
        vm.updateProjectRepoUrl(proj.id, "https://github.com/aarav/cricpulse")
        fakeAi.shouldVerifyPass = false
        vm.verifyProjectWithAi(proj.id, "Initial commit")
        assertNull(vm.uiState.value.projectVerifyError)
        val afterFeedback = vm.uiState.value.careerState.projects.first { it.id == proj.id }
        assertFalse(afterFeedback.completed)
        assertEquals("Add architecture metrics.", afterFeedback.aiVerificationNote)

        // Passing AI verification completes project + updates resume
        fakeAi.shouldVerifyPass = true
        vm.verifyProjectWithAi(proj.id, "Completed load tests at 5k RPS")
        val verifiedProj = vm.uiState.value.careerState.projects.first { it.id == proj.id }
        assertTrue(verifiedProj.completed)
        assertTrue(vm.uiState.value.careerState.identity.resumeBullets.any { it.contains("sub-50ms latency") })

        // Explore bookmark & Internship apply + streaming interview prep
        val opp = vm.uiState.value.careerState.opportunities.first()
        val prevBookmarked = opp.bookmarked
        vm.toggleOpportunityBookmark(opp.id)
        assertEquals(!prevBookmarked, vm.uiState.value.careerState.opportunities.first { it.id == opp.id }.bookmarked)

        val role = vm.uiState.value.careerState.internships.first()
        vm.toggleInternshipApplied(role.id)
        assertTrue(vm.uiState.value.careerState.internships.first { it.id == role.id }.applied)

        vm.openInterviewPrep(role)
        assertTrue(vm.uiState.value.interviewPrepText.contains("Likely Questions"))
        assertFalse(vm.uiState.value.isInterviewPrepStreaming)
        vm.closeInterviewPrep()
        assertNull(vm.uiState.value.interviewPrepRole)

        // Daily check-in saves streak
        vm.completeDailyMicroGoal()
        delay(50)
        assertTrue(vm.uiState.value.dailyStreak.streakCount >= 1)
        assertTrue(vm.uiState.value.recommendedMicroGoal.completedToday)
        vm.dismissToast()
    }

    @Test
    fun aiCareerAgent_executesAllFiveToolCommandsAcrossModules() = runBlocking {
        val vm = createViewModel()
        vm.switchPersonaMode(PersonaMode.DEMO_AARAV)
        val activeRoadmap = vm.uiState.value.careerState.roadmap.first { it.status == RoadmapStatus.ACTIVE }

        fakeAi.nextAgentResult = AgentTurnResult(
            reply = "Executed all career updates.",
            commands = listOf(
                AgentActionCommand(AgentActionType.MARK_SKILL_LEARNED, "FastAPI"),
                AgentActionCommand(AgentActionType.ADD_LEARNED_SKILL, "Kubernetes"),
                AgentActionCommand(AgentActionType.COMPLETE_PROJECT, ""),
                AgentActionCommand(AgentActionType.UNLOCK_NEXT_ROADMAP, ""),
                AgentActionCommand(AgentActionType.UPDATE_TARGET_ROLE, "Principal Sports Data Architect")
            )
        )

        vm.toggleAgentPanel(true)
        assertTrue(vm.uiState.value.isAgentPanelOpen)
        vm.sendAgentMessage("Update my full workspace")

        val state = vm.uiState.value.careerState
        assertTrue(state.identity.resumeSkills.contains("Kubernetes"))
        assertTrue(state.projects.any { it.completed })
        assertEquals("Principal Sports Data Architect", state.targetRole)
        assertNotNull(state.roadmap.firstOrNull { it.id == activeRoadmap.id && it.status == RoadmapStatus.COMPLETED })
        assertTrue(state.agentMessages.last().appliedActions.size >= 4)

        vm.selectModule(CareerModule.IDENTITY)
        assertEquals(CareerModule.IDENTITY, vm.uiState.value.activeModule)
        vm.dismissToast()
    }

    @Test
    fun discoverWithCache_servesInstantBlueprintAndResilientlyHandlesOfflineRefresh() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = com.example.data.CareerAiCache(context)
        cache.clearAll()

        val vm = CareerOsViewModel(
            userId = null,
            userDisplayName = "Riya Sharma",
            localStorage = CareerStateStorage(context),
            firestoreRepository = null,
            aiRepository = fakeAi,
            aiCache = cache
        )

        // First run caches the generated blueprint
        val prompt = "Class 10 student who loves math and robotics"
        vm.generateCareerBlueprint(prompt)
        delay(50)
        assertEquals("Robotics & Embedded Systems", vm.uiState.value.careerState.targetRole)
        assertFalse(vm.uiState.value.isBlueprintRefining)

        // Subsequent run with normalized variation hits cache immediately even when AI is offline
        val vm2 = CareerOsViewModel(
            userId = null,
            userDisplayName = "Riya Sharma",
            localStorage = CareerStateStorage(context),
            firestoreRepository = null,
            aiRepository = fakeAi.apply { shouldFailDiscover = true },
            aiCache = cache
        )
        vm2.generateCareerBlueprint("  CLASS 10 student who loves math and robotics! ")
        delay(50)
        assertEquals("Robotics & Embedded Systems", vm2.uiState.value.careerState.targetRole)
        assertNull(vm2.uiState.value.discoverError)
        assertFalse(vm2.uiState.value.isBlueprintRefining)
        cache.clearAll()
    }
}
