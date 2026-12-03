package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CareerModule
import com.example.data.CareerStateStorage
import com.example.data.PersonaMode
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutFromCareerOs
import com.example.ui.components.AiCareerAgentPanel
import com.example.ui.components.DarkHalftoneMorphBackground
import com.example.ui.components.MorphStepIndicatorStrip
import com.example.ui.components.OsBottomDock
import com.example.ui.components.OsErrorBanner
import com.example.ui.components.OsLeftRail
import com.example.ui.components.OsToastBanner
import com.example.ui.components.OsTopStatusBar
import com.example.ui.components.SaasEaseOutExpo
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuildScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.IdentityScreen
import com.example.ui.screens.InternshipsScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.OpportunitiesScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.theme.CareerOsTheme
import com.example.viewmodel.CareerOsUiState
import com.example.viewmodel.CareerOsViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before setContent or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            CareerOsTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storage = remember(context) { CareerStateStorage(context.applicationContext) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }
    var prefsChecked by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isGuestMode = storage.isGuestMode()
        prefsChecked = true
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (!prefsChecked && currentUser == null) {
        DarkHalftoneMorphBackground(morphStep = 0)
        return
    }

    if (currentUser == null && !isGuestMode) {
        AuthScreen(
            onAuthSuccess = {
                scope.launch { storage.setGuestMode(false) }
                isGuestMode = false
                currentUser = Firebase.auth.currentUser
            },
            onContinueAsGuest = {
                scope.launch { storage.setGuestMode(true) }
                isGuestMode = true
            }
        )
    } else {
        val user = currentUser
        val uid = user?.uid
        val vmKey = uid ?: "local_guest"
        val credentialManager = remember(context) { CredentialManager.create(context) }

        key(vmKey) {
            val viewModel: CareerOsViewModel = viewModel(
                key = vmKey,
                factory = CareerOsViewModel.provideFactory(
                    context = context,
                    userId = uid,
                    userDisplayName = user?.displayName.orEmpty()
                )
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            CareerOsWorkspace(
                uiState = uiState,
                userEmail = user?.email.orEmpty(),
                isGuestMode = uid == null,
                onConnectGoogle = {
                    scope.launch { storage.setGuestMode(false) }
                    isGuestMode = false
                },
                onSignOut = {
                    signOutFromCareerOs(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = {
                            scope.launch { storage.setGuestMode(false) }
                            isGuestMode = false
                            currentUser = null
                        }
                    )
                },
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
}

@Composable
fun CareerOsWorkspace(
    uiState: CareerOsUiState,
    userEmail: String,
    isGuestMode: Boolean,
    onConnectGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onSelectModule: (CareerModule) -> Unit,
    onToggleAgent: () -> Unit,
    onCloseAgent: () -> Unit,
    onTogglePersona: () -> Unit,
    onLoadDemoAarav: () -> Unit,
    onCompleteDailyMicroGoal: () -> Unit,
    onResumePdfExported: (String) -> Unit,
    onResumePdfError: (String) -> Unit,
    onDismissToast: () -> Unit,
    onRawInterestsChange: (String) -> Unit,
    onGenerateBlueprint: (String) -> Unit,
    onCompleteRoadmapStep: (String) -> Unit,
    onMarkSkillLearned: (String) -> Unit,
    onAddCustomSkill: (String) -> Unit,
    onRefreshQuiz: (String) -> Unit,
    onToggleProjectStep: (String, Int) -> Unit,
    onUpdateProjectRepoUrl: (String, String) -> Unit,
    onVerifyProjectWithAi: (String, String) -> Unit,
    onMarkProjectCompleted: (String) -> Unit,
    onToggleOpportunityBookmark: (String) -> Unit,
    onToggleInternshipApplied: (String) -> Unit,
    onOpenInterviewPrep: (com.example.data.InternshipRole) -> Unit,
    onCloseInterviewPrep: () -> Unit,
    onSendAgentMessage: (String) -> Unit
) {
    BackHandler(enabled = uiState.isAgentPanelOpen || uiState.activeModule != CareerModule.DISCOVER) {
        if (uiState.isAgentPanelOpen) {
            onCloseAgent()
        } else {
            onSelectModule(CareerModule.DISCOVER)
        }
    }

    // Dynamic morph step combines active module, user progress, and daily streak so every move morphs the waves
    val dynamicMorphStep = uiState.activeModule.ordinal +
        uiState.careerState.completedRoadmapCount +
        uiState.careerState.learnedSkillsCount +
        uiState.careerState.completedProjectsCount +
        uiState.dailyStreak.streakCount

    val moduleShortLabels = remember { CareerModule.entries.map { it.shortLabel } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isMediumOrExpanded = maxWidth >= 600.dp
        val hasPersistentAgentPane = maxWidth >= 840.dp

        // Layer 0: Ultra-crisp Dark Black Halftone Wave Background that morphs on every step
        DarkHalftoneMorphBackground(morphStep = dynamicMorphStep)

        // Layer 1: Clean Translucent OS Workspace
        Column(modifier = Modifier.fillMaxSize()) {
            OsTopStatusBar(
                targetRole = uiState.careerState.targetRole,
                readinessPercent = uiState.careerState.readinessPercent,
                personaMode = uiState.careerState.personaMode,
                streakCount = uiState.dailyStreak.streakCount,
                checkedInToday = uiState.recommendedMicroGoal.completedToday,
                cloudSyncStatus = uiState.cloudSyncStatus,
                isAgentOpen = uiState.isAgentPanelOpen,
                onTogglePersona = onTogglePersona,
                onToggleAgent = onToggleAgent
            )

            // Morphing 7-Step Flow Strip that reshapes on every preceding/next step
            MorphStepIndicatorStrip(
                totalSteps = CareerModule.entries.size,
                currentStepIndex = uiState.activeModule.ordinal,
                labels = moduleShortLabels,
                onSelectStep = { idx -> onSelectModule(CareerModule.entries[idx]) },
                modifier = Modifier.widthIn(max = 780.dp).align(Alignment.CenterHorizontally)
            )

            if (!uiState.cloudSyncError.isNullOrBlank()) {
                OsErrorBanner(
                    message = uiState.cloudSyncError,
                    modifier = Modifier.widthIn(max = 780.dp).align(Alignment.CenterHorizontally)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (isMediumOrExpanded) {
                        OsLeftRail(
                            activeModule = uiState.activeModule,
                            onSelectModule = onSelectModule
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        AnimatedContent(
                            targetState = uiState.activeModule,
                            transitionSpec = {
                                val forward = targetState.ordinal >= initialState.ordinal
                                val enterSlide = slideInHorizontally(
                                    animationSpec = tween(durationMillis = 360, easing = SaasEaseOutExpo)
                                ) { width -> if (forward) width / 5 else -width / 5 }
                                val exitSlide = slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 240, easing = SaasEaseOutExpo)
                                ) { width -> if (forward) -width / 7 else width / 7 }
                                val enterMorph = scaleIn(
                                    initialScale = 0.94f,
                                    animationSpec = tween(durationMillis = 360, easing = SaasEaseOutExpo)
                                )
                                val exitMorph = scaleOut(
                                    targetScale = 1.03f,
                                    animationSpec = tween(durationMillis = 240, easing = SaasEaseOutExpo)
                                )
                                (enterSlide + enterMorph + fadeIn(tween(260))) togetherWith
                                    (exitSlide + exitMorph + fadeOut(tween(170)))
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 780.dp),
                            label = "moduleMorphTransition"
                        ) { module ->
                            when (module) {
                                CareerModule.DISCOVER -> DiscoverScreen(
                                    careerState = uiState.careerState,
                                    dailyStreak = uiState.dailyStreak,
                                    microGoal = uiState.recommendedMicroGoal,
                                    isStreakSubmitting = uiState.isStreakSubmitting,
                                    isLoading = uiState.isDiscoverLoading,
                                    errorMessage = uiState.discoverError,
                                    onInterestsChange = onRawInterestsChange,
                                    onGenerateBlueprint = onGenerateBlueprint,
                                    onLoadDemoAarav = onLoadDemoAarav,
                                    onCompleteDailyMicroGoal = onCompleteDailyMicroGoal,
                                    onNavigateToModule = onSelectModule
                                )

                                CareerModule.ROADMAP -> RoadmapScreen(
                                    careerState = uiState.careerState,
                                    onCompleteNode = onCompleteRoadmapStep,
                                    onNavigateToModule = onSelectModule
                                )

                                CareerModule.LEARN -> LearnScreen(
                                    careerState = uiState.careerState,
                                    quizLoadingSkillId = uiState.aiQuizLoadingSkillId,
                                    quizError = uiState.aiQuizError,
                                    onMarkSkillLearned = onMarkSkillLearned,
                                    onAddCustomSkill = onAddCustomSkill,
                                    onRefreshQuiz = onRefreshQuiz
                                )

                                CareerModule.BUILD -> BuildScreen(
                                    careerState = uiState.careerState,
                                    verifyingProjectId = uiState.projectVerifyLoadingId,
                                    verifyError = uiState.projectVerifyError,
                                    onToggleStep = onToggleProjectStep,
                                    onUpdateRepoUrl = onUpdateProjectRepoUrl,
                                    onVerifyWithAi = onVerifyProjectWithAi,
                                    onMarkCompleted = onMarkProjectCompleted,
                                    onGoToDiscover = { onSelectModule(CareerModule.DISCOVER) }
                                )

                                CareerModule.OPPORTUNITIES -> OpportunitiesScreen(
                                    careerState = uiState.careerState,
                                    onToggleBookmark = onToggleOpportunityBookmark
                                )

                                CareerModule.IDENTITY -> IdentityScreen(
                                    careerState = uiState.careerState,
                                    userEmail = userEmail,
                                    isGuestMode = isGuestMode,
                                    cloudSyncStatus = uiState.cloudSyncStatus,
                                    onResumePdfExported = onResumePdfExported,
                                    onResumePdfError = onResumePdfError,
                                    onConnectGoogle = onConnectGoogle,
                                    onSignOut = onSignOut
                                )

                                CareerModule.INTERNSHIPS -> InternshipsScreen(
                                    careerState = uiState.careerState,
                                    interviewPrepRole = uiState.interviewPrepRole,
                                    interviewPrepText = uiState.interviewPrepText,
                                    isInterviewPrepStreaming = uiState.isInterviewPrepStreaming,
                                    interviewPrepError = uiState.interviewPrepError,
                                    onToggleApplied = onToggleInternshipApplied,
                                    onOpenInterviewPrep = onOpenInterviewPrep,
                                    onCloseInterviewPrep = onCloseInterviewPrep,
                                    onGoToDiscover = { onSelectModule(CareerModule.DISCOVER) }
                                )
                            }
                        }
                    }

                    if (hasPersistentAgentPane) {
                        AnimatedVisibility(
                            visible = uiState.isAgentPanelOpen,
                            enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                            exit = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
                        ) {
                            AiCareerAgentPanel(
                                careerState = uiState.careerState,
                                isLoading = uiState.isAgentLoading,
                                errorMessage = uiState.agentError,
                                onSendMessage = onSendAgentMessage,
                                onClose = onCloseAgent,
                                modifier = Modifier.width(340.dp)
                            )
                        }
                    }
                }

                OsToastBanner(
                    toast = uiState.activeToast,
                    onDismiss = onDismissToast,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 560.dp)
                )

                if (!hasPersistentAgentPane) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isAgentPanelOpen,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.58f))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = onCloseAgent
                                )
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.isAgentPanelOpen,
                        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        AiCareerAgentPanel(
                            careerState = uiState.careerState,
                            isLoading = uiState.isAgentLoading,
                            errorMessage = uiState.agentError,
                            onSendMessage = onSendAgentMessage,
                            onClose = onCloseAgent,
                            modifier = Modifier
                                .fillMaxWidth(0.92f)
                                .widthIn(max = 400.dp)
                        )
                    }
                }
                if (!isMediumOrExpanded) {
                    OsBottomDock(
                        activeModule = uiState.activeModule,
                        onSelectModule = onSelectModule,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}
