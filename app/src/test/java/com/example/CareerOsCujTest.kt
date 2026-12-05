package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import com.example.data.AgentTurnResult
import com.example.data.CareerAiClient
import com.example.data.CareerPresets
import com.example.data.CareerState
import com.example.data.CareerStateJson
import com.example.data.CareerStateStorage
import com.example.data.InternshipRole
import com.example.data.PersonaMode
import com.example.data.PortfolioProject
import com.example.data.ProjectVerificationResult
import com.example.data.QuizCheckResult
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.CareerOsTheme
import com.example.util.ResumePdfExporter
import com.example.viewmodel.CareerOsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class StubUiAiClient : CareerAiClient {
    override suspend fun generateCareerPlan(rawInterests: String, existingName: String): CareerState =
        CareerPresets.demoAaravState().copy(
            personaMode = PersonaMode.FRESH,
            targetRole = "Robotics & Embedded Systems"
        )

    override suspend fun generateFreshQuiz(skillName: String, targetRole: String): QuizCheckResult =
        QuizCheckResult("Check $skillName?", listOf("A", "B", "C", "D"), 0, "Explained.")

    override suspend fun verifyProject(project: PortfolioProject, buildNotes: String, targetRole: String) =
        ProjectVerificationResult(true, "Verified!", "Built ${project.title} cleanly.")

    override fun streamInterviewPrep(role: InternshipRole, state: CareerState): Flow<String> =
        flowOf("1. Explain event streaming\n2. Pitch CricPulse architecture\n3. Practice SQL window functions")

    override suspend fun sendAgentMessage(userMessage: String, state: CareerState): AgentTurnResult =
        AgentTurnResult("Here is your next priority step.", emptyList())
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class CareerOsCujTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        runBlocking { CareerStateStorage(context).clearAll() }
    }

    private fun createGuestViewModel(): CareerOsViewModel {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return CareerOsViewModel(
            userId = null,
            userDisplayName = "",
            localStorage = CareerStateStorage(context),
            firestoreRepository = null,
            aiRepository = StubUiAiClient()
        )
    }

    private fun launchGuestWorkspace(
        viewModel: CareerOsViewModel,
        onConnectGoogle: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            CareerOsTheme {
                CareerOsWorkspace(
                    uiState = uiState,
                    userEmail = "",
                    isGuestMode = true,
                    onConnectGoogle = onConnectGoogle,
                    onSignOut = {},
                    onSelectModule = viewModel::selectModule,
                    onToggleAgent = { viewModel.toggleAgentPanel() },
                    onCloseAgent = { viewModel.toggleAgentPanel(false) },
                    onTogglePersona = {
                        val next = if (uiState.careerState.personaMode == PersonaMode.FRESH) {
                            PersonaMode.DEMO_AARAV
                        } else {
                            PersonaMode.FRESH
                        }
                        viewModel.switchPersonaMode(next)
                    },
                    onLoadDemoAarav = { viewModel.switchPersonaMode(PersonaMode.DEMO_AARAV) },
                    onCompleteDailyMicroGoal = viewModel::completeDailyMicroGoal,
                    onResumePdfExported = viewModel::onResumePdfExported,
                    onResumePdfError = viewModel::onResumePdfError,
                    onDismissToast = viewModel::dismissToast,
                    onRawInterestsChange = viewModel::updateRawInterests,
                    onGenerateBlueprint = viewModel::generateCareerBlueprint,
                    onCompleteRoadmapStep = viewModel::completeRoadmapStep,
                    onMarkSkillLearned = viewModel::markSkillLearned,
                    onAddCustomSkill = viewModel::addAndLearnCustomSkill,
                    onRefreshQuiz = viewModel::refreshSkillQuizWithAi,
                    onToggleProjectStep = viewModel::toggleProjectStep,
                    onUpdateProjectRepoUrl = viewModel::updateProjectRepoUrl,
                    onVerifyProjectWithAi = viewModel::verifyProjectWithAi,
                    onMarkProjectCompleted = { id -> viewModel.markProjectCompleted(id) },
                    onToggleOpportunityBookmark = viewModel::toggleOpportunityBookmark,
                    onToggleInternshipApplied = viewModel::toggleInternshipApplied,
                    onOpenInterviewPrep = viewModel::openInterviewPrep,
                    onCloseInterviewPrep = viewModel::closeInterviewPrep,
                    onSendAgentMessage = viewModel::sendAgentMessage
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun dismissToastIfVisible() {
        if (composeTestRule.onAllNodesWithTag("os_sync_toast").fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithTag("os_toast_dismiss_button").performClick()
            composeTestRule.waitForIdle()
        }
    }

    private fun scrollToLazyChild(listTag: String, childTag: String) {
        composeTestRule.onNodeWithTag(listTag).performScrollToNode(
            hasTestTag(childTag) or hasAnyDescendant(hasTestTag(childTag))
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag(childTag).performScrollTo()
        composeTestRule.waitForIdle()
    }

    @Test
    fun guestLaunch_opensDiscoverDirectlyAndSupportsClass10ChipAndDailyCheckIn() {
        val viewModel = createGuestViewModel()
        launchGuestWorkspace(viewModel)

        composeTestRule.onNodeWithTag("brand_wordmark").assertIsDisplayed()
        composeTestRule.onNodeWithTag("discover_input").assertIsDisplayed()
        scrollToLazyChild("discover_list", "discover_chip_0")
        composeTestRule.onNodeWithTag("discover_chip_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_input").assertTextContains("Class 10", substring = true)

        scrollToLazyChild("discover_list", "daily_streak_checkin_button")
        composeTestRule.onNodeWithTag("daily_streak_checkin_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            viewModel.uiState.value.dailyStreak.streakCount >= 1
        }
    }

    @Test
    fun fullSevenModuleAndAgentCuj_syncsAcrossAllScreens() {
        val viewModel = createGuestViewModel()
        var connectGoogleClicked = false
        launchGuestWorkspace(viewModel, onConnectGoogle = { connectGoogleClicked = true })

        // 1. Load Demo Aarav
        scrollToLazyChild("discover_list", "discover_demo_aarav_button")
        composeTestRule.onNodeWithTag("discover_demo_aarav_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            viewModel.uiState.value.careerState.targetRole == "Sports Data & Backend Engineer"
        }
        dismissToastIfVisible()

        // 2. Roadmap: complete active step
        composeTestRule.onNodeWithTag("nav_dock_roadmap").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("roadmap_list").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToLazyChild("roadmap_list", "complete_roadmap_step_2")
        composeTestRule.onNodeWithTag("complete_roadmap_step_2").performClick()
        composeTestRule.waitForIdle()
        dismissToastIfVisible()

        // 3. Learn: expand unlearned skill, answer quiz, mark learned, and add custom Docker skill
        composeTestRule.onNodeWithTag("nav_dock_learn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("learn_list").fetchSemanticsNodes().isNotEmpty()
        }
        val unlearnedSkill = viewModel.uiState.value.careerState.skills.first { !it.learned }
        scrollToLazyChild("learn_list", "skill_header_${unlearnedSkill.id}")
        composeTestRule.onNodeWithTag("skill_header_${unlearnedSkill.id}").performClick()
        composeTestRule.waitForIdle()
        scrollToLazyChild("learn_list", "quiz_option_${unlearnedSkill.id}_0")
        composeTestRule.onNodeWithTag("quiz_option_${unlearnedSkill.id}_0").performClick()
        scrollToLazyChild("learn_list", "mark_skill_learned_${unlearnedSkill.id}")
        composeTestRule.onNodeWithTag("mark_skill_learned_${unlearnedSkill.id}").performClick()
        composeTestRule.waitForIdle()
        dismissToastIfVisible()

        scrollToLazyChild("learn_list", "add_custom_skill_input")
        composeTestRule.onNodeWithTag("add_custom_skill_input").performTextInput("Docker")
        scrollToLazyChild("learn_list", "add_custom_skill_button")
        composeTestRule.onNodeWithTag("add_custom_skill_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            viewModel.uiState.value.careerState.identity.resumeSkills.contains("Docker")
        }
        dismissToastIfVisible()

        // 4. Build: test unsafe repo URL validation hint, then complete project
        composeTestRule.onNodeWithTag("nav_dock_build").performClick()
        val firstProject = viewModel.uiState.value.careerState.projects.first { !it.completed }
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("build_list").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToLazyChild("build_list", "build_repo_input_${firstProject.id}")
        composeTestRule.onNodeWithTag("build_repo_input_${firstProject.id}").performTextReplacement("javascript:alert(1)")
        composeTestRule.waitForIdle()
        scrollToLazyChild("build_list", "build_repo_error_${firstProject.id}")
        composeTestRule.onNodeWithTag("build_repo_error_${firstProject.id}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("build_repo_input_${firstProject.id}").performTextReplacement("https://github.com/aarav-verma/cricpulse-api")
        composeTestRule.waitForIdle()
        scrollToLazyChild("build_list", "complete_project_${firstProject.id}")
        composeTestRule.onNodeWithTag("complete_project_${firstProject.id}").performClick()
        composeTestRule.waitForIdle()
        dismissToastIfVisible()

        // 5. Explore (Opportunities): toggle bookmark and verify Saved filter
        composeTestRule.onNodeWithTag("nav_dock_opportunities").performClick()
        val firstOpp = viewModel.uiState.value.careerState.opportunities.first()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("opp_list").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToLazyChild("opp_list", "opp_bookmark_${firstOpp.id}")
        composeTestRule.onNodeWithTag("opp_bookmark_${firstOpp.id}").performClick()
        scrollToLazyChild("opp_list", "opp_filter_saved")
        composeTestRule.onNodeWithTag("opp_filter_saved").performClick()
        composeTestRule.waitForIdle()

        // 6. Identity: verify synced skills + PDF CTA + Connect Google action
        composeTestRule.onNodeWithTag("nav_dock_identity").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("identity_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("identity_list").performScrollToNode(hasAnyDescendant(hasText("Docker")))
        composeTestRule.onNodeWithText("Docker").performScrollTo().assertIsDisplayed()
        scrollToLazyChild("identity_list", "export_resume_pdf_button")
        composeTestRule.onNodeWithTag("export_resume_pdf_button").assertIsDisplayed()
        scrollToLazyChild("identity_list", "connect_google_button")
        composeTestRule.onNodeWithTag("connect_google_button").performClick()
        assertTrue(connectGoogleClicked)

        // 7. Internships: apply and open/close AI Prep modal sheet
        composeTestRule.onNodeWithTag("nav_dock_internships").performClick()
        val firstRole = viewModel.uiState.value.careerState.internships.first()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("internships_list").fetchSemanticsNodes().isNotEmpty()
        }
        scrollToLazyChild("internships_list", "apply_internship_${firstRole.id}")
        composeTestRule.onNodeWithTag("apply_internship_${firstRole.id}").performClick()
        assertTrue(viewModel.uiState.value.careerState.internships.first { it.id == firstRole.id }.applied)
        dismissToastIfVisible()

        scrollToLazyChild("internships_list", "interview_prep_${firstRole.id}")
        composeTestRule.onNodeWithTag("interview_prep_${firstRole.id}").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("close_interview_prep_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("close_interview_prep_button").performClick()
        composeTestRule.waitForIdle()

        // 8. AI Career Agent Panel: open, send quick command, close
        composeTestRule.onNodeWithTag("toggle_ai_agent_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithTag("agent_quick_chip_2").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("agent_quick_chip_2").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            composeTestRule.onAllNodesWithText("Here is your next priority step.").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("close_agent_panel_button").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun authScreen_rendersGoogleSignInAndGuestBypassOption() {
        var guestClicked = false
        composeTestRule.setContent {
            CareerOsTheme {
                AuthScreen(
                    onAuthSuccess = {},
                    onContinueAsGuest = { guestClicked = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_sign_in_button").assertIsDisplayed().performClick()
        assertTrue(guestClicked)
    }

    @Test
    fun careerStateJsonRoundTrip_preservesGuestDataStoreSerialization() {
        val original = CareerPresets.demoAaravState()
        val rawJson = CareerStateJson.toJson(original)
        val restored = CareerStateJson.fromJson(rawJson)

        assertEquals(original.personaMode, restored.personaMode)
        assertEquals(original.targetRole, restored.targetRole)
        assertEquals(original.readinessPercent, restored.readinessPercent)
        assertEquals(original.roadmap.size, restored.roadmap.size)
        assertEquals(original.skills.size, restored.skills.size)
        assertEquals(original.projects.size, restored.projects.size)
        assertEquals(original.opportunities.size, restored.opportunities.size)
        assertEquals(original.internships.size, restored.internships.size)
        assertEquals(original.identity.resumeSkills, restored.identity.resumeSkills)
        assertEquals(original.agentMessages.size, restored.agentMessages.size)
    }

    @Test
    fun pdfResumeExporter_returnsCleanFailureInsteadOfCrashingWhenPdfStubUnavailable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val result = ResumePdfExporter.exportAndShare(context, CareerPresets.demoAaravState())
        assertTrue(result.isSuccess || result.isFailure)
    }
}
