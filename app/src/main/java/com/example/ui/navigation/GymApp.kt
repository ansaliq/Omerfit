package com.example.ui.navigation

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.signOutFromGymTracker
import com.example.core.GymFormatters
import com.example.data.model.MuscleGroup
import com.example.data.model.NewRecordAchievement
import com.example.data.repository.AchievementRepository
import com.example.data.repository.AiMealRepository
import com.example.data.repository.AiReportRepository
import com.example.data.repository.AssistantRepository
import com.example.data.repository.CustomProgramRepository
import com.example.data.repository.GymRepository
import com.example.data.repository.NutritionRepository
import com.example.data.repository.ReadinessRepository
import com.example.data.repository.SmartProgramRepository
import com.example.integrations.huaweihealth.HuaweiHealthRepository
import com.example.ui.components.BadgeUnlockCelebrationOverlay
import com.example.ui.components.CustomExerciseBuilderDialog
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AiMealAnalysisScreen
import com.example.ui.screens.AppAssistantScreen
import com.example.ui.screens.CustomProgramEditorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExercisesScreen
import com.example.ui.screens.MuscleFrequencyScreen
import com.example.ui.screens.MuscleMapScreen
import com.example.ui.screens.MyProgramsScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.PerformanceComparisonScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.RecoveryScreen
import com.example.ui.screens.SmartAnalysisScreen
import com.example.ui.screens.SmartProgramScreen
import com.example.ui.screens.WorkoutCreationScreen
import com.example.ui.screens.WorkoutScreen
import com.example.ui.theme.GymBlack
import com.example.ui.theme.GymRed
import com.example.ui.theme.GymSuccess
import com.example.ui.theme.GymSurfaceHigh
import com.example.ui.theme.GymSurfaceLow
import com.example.ui.theme.GymWarning
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.viewmodel.GymViewModel
import com.example.voice.VoiceAssistantController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_WORKOUT = "workout"
const val ROUTE_WORKOUT_CREATE = "workout_create"
const val ROUTE_EXERCISES = "exercises"
const val ROUTE_MUSCLE_MAP = "muscle_map"
const val ROUTE_PROGRESS = "progress"
const val ROUTE_PROFILE = "profile"
const val ROUTE_AI_ANALYSIS = "ai_analysis"
const val ROUTE_SMART_PROGRAM = "smart_program"
const val ROUTE_MUSCLE_FREQUENCY = "muscle_frequency"
const val ROUTE_PERFORMANCE_COMPARISON = "performance_comparison"
const val ROUTE_RECOVERY = "recovery"
const val ROUTE_NUTRITION = "nutrition"
const val ROUTE_AI_MEAL_ANALYSIS = "ai_meal_analysis"
const val ROUTE_ACHIEVEMENTS = "achievements"
const val ROUTE_MY_PROGRAMS = "my_programs"
const val ROUTE_CUSTOM_PROGRAM_EDITOR = "custom_program_editor"
const val ROUTE_AI_ASSISTANT = "ai_assistant"

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val gymDestinations = listOf(
    NavDestination(ROUTE_DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavDestination(ROUTE_WORKOUT, R.string.nav_workout, Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_workout"),
    NavDestination(ROUTE_MY_PROGRAMS, R.string.nav_my_programs, Icons.Filled.DateRange, Icons.Outlined.DateRange, "nav_my_programs"),
    NavDestination(ROUTE_EXERCISES, R.string.nav_exercises, Icons.Filled.LibraryBooks, Icons.Outlined.LibraryBooks, "nav_exercises"),
    NavDestination(ROUTE_MUSCLE_MAP, R.string.nav_muscle_map, Icons.Filled.AccessibilityNew, Icons.Outlined.AccessibilityNew, "nav_muscle_map"),
    NavDestination(ROUTE_AI_ANALYSIS, R.string.nav_ai_analysis, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai_analysis"),
    NavDestination(ROUTE_PERFORMANCE_COMPARISON, R.string.nav_performance, Icons.AutoMirrored.Filled.TrendingUp, Icons.AutoMirrored.Outlined.TrendingUp, "nav_performance"),
    NavDestination(ROUTE_RECOVERY, R.string.nav_recovery, Icons.Filled.Bedtime, Icons.Outlined.Bedtime, "nav_recovery"),
    NavDestination(ROUTE_NUTRITION, R.string.nav_nutrition, Icons.Filled.Restaurant, Icons.Outlined.Restaurant, "nav_nutrition"),
    NavDestination(ROUTE_PROGRESS, R.string.nav_progress, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_progress"),
    NavDestination(ROUTE_AI_ASSISTANT, R.string.nav_ai_assistant, Icons.Filled.SmartToy, Icons.Outlined.SmartToy, "nav_ai_assistant"),
    NavDestination(ROUTE_PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun GymApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedGymShell(
                currentUserId = user.uid,
                currentUserEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedGymShell(
    currentUserId: String,
    currentUserEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GymViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GymViewModel(
                    gymRepository = GymRepository(db),
                    huaweiRepository = HuaweiHealthRepository(db),
                    aiReportRepository = AiReportRepository(db),
                    smartProgramRepository = SmartProgramRepository(db),
                    readinessRepository = ReadinessRepository(db),
                    nutritionRepository = NutritionRepository(db),
                    aiMealRepository = AiMealRepository(db),
                    achievementRepository = AchievementRepository(db),
                    customProgramRepository = CustomProgramRepository(db),
                    assistantRepository = AssistantRepository(db),
                    voiceAssistant = VoiceAssistantController(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val recordsState by viewModel.recordsState.collectAsStateWithLifecycle()
    val measurementsState by viewModel.measurementsState.collectAsStateWithLifecycle()
    val allExercises by viewModel.allExercises.collectAsStateWithLifecycle()
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val activeWorkout by viewModel.activeWorkout.collectAsStateWithLifecycle()
    val isRestoringDraft by viewModel.isRestoringDraft.collectAsStateWithLifecycle()
    val draftSyncState by viewModel.draftSyncState.collectAsStateWithLifecycle()
    val latestSetsByExercise by viewModel.latestSetsByExercise.collectAsStateWithLifecycle()
    val elapsedSeconds by viewModel.elapsedSeconds.collectAsStateWithLifecycle()
    val restTimer by viewModel.restTimer.collectAsStateWithLifecycle()
    val preferredUnit by viewModel.currentUnit.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val huaweiState by viewModel.huaweiState.collectAsStateWithLifecycle()
    val huaweiDiagnostics by viewModel.huaweiDiagnostics.collectAsStateWithLifecycle()
    val huaweiSyncMessage by viewModel.huaweiSyncMessage.collectAsStateWithLifecycle()
    val recentPersonalRecords by viewModel.recentPersonalRecords.collectAsStateWithLifecycle()
    val latestAchievements by viewModel.latestAchievements.collectAsStateWithLifecycle()
    val aiSnapshot by viewModel.aiAnalysis.analyticsSnapshot.collectAsStateWithLifecycle()
    val aiReportType by viewModel.aiAnalysis.selectedReportType.collectAsStateWithLifecycle()
    val aiReportState by viewModel.aiAnalysis.activeReportState.collectAsStateWithLifecycle()
    val smartProgramsState by viewModel.smartProgram.programsState.collectAsStateWithLifecycle()
    val selectedSmartProgram by viewModel.smartProgram.selectedProgram.collectAsStateWithLifecycle()
    val programGenerationState by viewModel.smartProgram.generationState.collectAsStateWithLifecycle()
    val progressionSuggestions by viewModel.smartProgram.progressionSuggestions.collectAsStateWithLifecycle()
    val programCoachMessages by viewModel.smartProgram.activeCoachMessages.collectAsStateWithLifecycle()
    val isProgramCoachLoading by viewModel.smartProgram.isCoachLoading.collectAsStateWithLifecycle()
    val readinessLogsState by viewModel.recovery.readinessLogsState.collectAsStateWithLifecycle()
    val recoverySnapshot by viewModel.recovery.snapshot.collectAsStateWithLifecycle()
    val isRecoverySaving by viewModel.recovery.isSaving.collectAsStateWithLifecycle()
    val huaweiSleepNotice by viewModel.recovery.huaweiSleepNotice.collectAsStateWithLifecycle()
    val nutritionDateKey by viewModel.nutrition.selectedDateKey.collectAsStateWithLifecycle()
    val nutritionEntriesState by viewModel.nutrition.entriesForDateState.collectAsStateWithLifecycle()
    val nutritionRecentEntries by viewModel.nutrition.recentEntries.collectAsStateWithLifecycle()
    val nutritionDailySummaries by viewModel.nutrition.dailySummaries.collectAsStateWithLifecycle()
    val nutritionFoods by viewModel.nutrition.allFoods.collectAsStateWithLifecycle()
    val nutritionCustomFoods by viewModel.nutrition.customFoods.collectAsStateWithLifecycle()
    val nutritionSavedMeals by viewModel.nutrition.savedMeals.collectAsStateWithLifecycle()
    val nutritionPreferences by viewModel.nutrition.preferences.collectAsStateWithLifecycle()
    val nutritionSnapshot by viewModel.nutrition.snapshot.collectAsStateWithLifecycle()
    val nutritionCoachMessages by viewModel.nutrition.coachMessages.collectAsStateWithLifecycle()
    val isNutritionCoachLoading by viewModel.nutrition.isCoachLoading.collectAsStateWithLifecycle()
    val aiMealUiState by viewModel.aiMeal.uiState.collectAsStateWithLifecycle()
    val aiMealPreviewBitmap by viewModel.aiMeal.previewBitmap.collectAsStateWithLifecycle()
    val isAiMealSaving by viewModel.aiMeal.isSaving.collectAsStateWithLifecycle()
    val aiMealKeepPhoto by viewModel.aiMeal.keepPhotoLocally.collectAsStateWithLifecycle()
    val aiMealHistory by viewModel.aiMeal.history.collectAsStateWithLifecycle()
    val badgeEvaluation by viewModel.achievements.evaluation.collectAsStateWithLifecycle()
    val pendingBadgeCelebrations by viewModel.achievements.pendingCelebration.collectAsStateWithLifecycle()
    val voiceSettings by viewModel.voiceAssistant.settings.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceAssistant.status.collectAsStateWithLifecycle()
    val customProgramsState by viewModel.customPrograms.programsState.collectAsStateWithLifecycle()
    val customProgramIsSaving by viewModel.customPrograms.isSaving.collectAsStateWithLifecycle()
    val customEditorProgram by viewModel.customPrograms.editorProgram.collectAsStateWithLifecycle()
    val customEditorDayIndex by viewModel.customPrograms.selectedEditorDayIndex.collectAsStateWithLifecycle()
    val assistantConversationsState by viewModel.assistant.conversationsState.collectAsStateWithLifecycle()
    val assistantMessagesState by viewModel.assistant.messagesState.collectAsStateWithLifecycle()
    val assistantActiveConvId by viewModel.assistant.activeConversationId.collectAsStateWithLifecycle()
    val assistantContextRoute by viewModel.assistant.lastContextRoute.collectAsStateWithLifecycle()
    val assistantShareStats by viewModel.assistant.shareStatsEnabled.collectAsStateWithLifecycle()
    val assistantVoiceLang by viewModel.assistant.voiceLanguageTag.collectAsStateWithLifecycle()
    val assistantIsSending by viewModel.assistant.isSending.collectAsStateWithLifecycle()
    val assistantError by viewModel.assistant.errorMessage.collectAsStateWithLifecycle()
    var assistantExercisePrefill by remember { mutableStateOf<org.json.JSONObject?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    LaunchedEffect(currentRoute) {
        viewModel.assistant.updateContextRoute(currentRoute)
    }
    var progressInitialTab by remember { mutableIntStateOf(0) }
    var progressTabToken by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.flushActiveWorkoutSave()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.restCompletedTick.collect {
            triggerRestVibration(context)
        }
    }

    fun navigateTo(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(GymBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = GymBlack,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                val showChrome = currentRoute != ROUTE_WORKOUT_CREATE && currentRoute != ROUTE_SMART_PROGRAM && currentRoute != ROUTE_MUSCLE_FREQUENCY && currentRoute != ROUTE_AI_MEAL_ANALYSIS && currentRoute != ROUTE_ACHIEVEMENTS && currentRoute != ROUTE_CUSTOM_PROGRAM_EDITOR
                if (!useRail && showChrome) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(visible = activeWorkout != null && currentRoute != ROUTE_WORKOUT) {
                            ActiveWorkoutMiniBanner(
                                title = activeWorkout?.title ?: "",
                                elapsedSeconds = elapsedSeconds,
                                onClick = { navigateTo(ROUTE_WORKOUT) },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            color = GymSurfaceLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                HorizontalDivider(
                                    color = Color.White.copy(alpha = 0.08f),
                                    thickness = 0.75.dp
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    gymDestinations.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        Column(
                                            modifier = Modifier
                                                .widthIn(min = 66.dp)
                                                .heightIn(min = 54.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { navigateTo(dest.route) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag(dest.testTag),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (selected) GymRed else Color.Transparent)
                                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = stringResource(dest.labelRes),
                                                    tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = stringResource(dest.labelRes),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) GymRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val showChrome = currentRoute != ROUTE_WORKOUT_CREATE && currentRoute != ROUTE_SMART_PROGRAM && currentRoute != ROUTE_MUSCLE_FREQUENCY && currentRoute != ROUTE_AI_MEAL_ANALYSIS && currentRoute != ROUTE_ACHIEVEMENTS && currentRoute != ROUTE_CUSTOM_PROGRAM_EDITOR
                if (useRail && showChrome) {
                    NavigationRail(
                        containerColor = GymSurfaceLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        gymDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = GymRed,
                                    indicatorColor = GymRed,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            profileState = profileState,
                            workoutsState = workoutsState,
                            recordsState = recordsState,
                            summary = summary,
                            activeWorkout = activeWorkout,
                            elapsedSeconds = elapsedSeconds,
                            preferredUnit = preferredUnit,
                            onStartWorkout = {
                                if (activeWorkout != null) {
                                    navigateTo(ROUTE_WORKOUT)
                                } else {
                                    navController.navigate(ROUTE_WORKOUT_CREATE) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onSeeAllWorkouts = {
                                progressInitialTab = 2
                                progressTabToken += 1
                                navigateTo(ROUTE_PROGRESS)
                            },
                            onSeeRecords = {
                                progressInitialTab = 1
                                progressTabToken += 1
                                navigateTo(ROUTE_PROGRESS)
                            },
                            recentPersonalRecords = recentPersonalRecords,
                            onSeeExercises = { navigateTo(ROUTE_EXERCISES) },
                            onOpenSmartAnalysis = {
                                navigateTo(ROUTE_AI_ANALYSIS)
                            },
                            onOpenSmartProgram = {
                                navController.navigate(ROUTE_SMART_PROGRAM) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenMuscleFrequency = {
                                navController.navigate(ROUTE_MUSCLE_FREQUENCY) {
                                    launchSingleTop = true
                                }
                            },
                            onDeleteWorkout = viewModel::deleteWorkout
                        )
                    }

                    composable(ROUTE_WORKOUT_CREATE) {
                        WorkoutCreationScreen(
                            exercises = allExercises,
                            preferredUnit = preferredUnit,
                            getPreviousSets = { id -> latestSetsByExercise[id].orEmpty() },
                            onBack = { navController.popBackStack() },
                            onCreateWorkout = { title, selectedItems ->
                                viewModel.startWorkoutWithExercises(title, selectedItems)
                                navController.navigate(ROUTE_WORKOUT) {
                                    popUpTo(ROUTE_WORKOUT_CREATE) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(ROUTE_WORKOUT) {
                        WorkoutScreen(
                            activeWorkout = activeWorkout,
                            isRestoringDraft = isRestoringDraft,
                            draftSyncState = draftSyncState,
                            elapsedSeconds = elapsedSeconds,
                            restTimer = restTimer,
                            exercises = allExercises,
                            preferredUnit = preferredUnit,
                            isSaving = isSaving,
                            latestSetsByExercise = latestSetsByExercise,
                            onOpenWorkoutCreator = {
                                navController.navigate(ROUTE_WORKOUT_CREATE) {
                                    launchSingleTop = true
                                }
                            },
                            onStartTemplate = viewModel::startFromTemplate,
                            onUpdateTitle = viewModel::updateActiveTitle,
                            onUpdateNotes = viewModel::updateActiveNotes,
                            onAddExercises = viewModel::addExercisesToActiveWorkout,
                            onApplyPreviousWeights = viewModel::applyPreviousWeightsToExercise,
                            onRemoveExercise = viewModel::removeExerciseFromActive,
                            onAddSet = viewModel::addSetToExercise,
                            onUpdateSet = { exId, setId, weight, reps, done ->
                                viewModel.updateSet(exId, setId, weight, reps, done)
                            },
                            onDeleteSet = viewModel::deleteSet,
                            onStartRestPreset = { seconds -> viewModel.startRestTimer(seconds) },
                            onAdjustRest = viewModel::adjustRestTimer,
                            onStopRest = viewModel::stopRestTimer,
                            onSaveWorkout = {
                                viewModel.saveActiveWorkout {
                                    navigateTo(ROUTE_DASHBOARD)
                                }
                            },
                            onDiscardWorkout = viewModel::discardActiveWorkout,
                            voiceSettings = voiceSettings,
                            voiceStatus = voiceStatus,
                            onVoiceStart = {
                                val nextEx = activeWorkout?.exercises?.firstOrNull { ex -> ex.sets.any { !it.completed } }
                                    ?: activeWorkout?.exercises?.firstOrNull()
                                viewModel.voiceAssistant.start(
                                    currentExerciseName = nextEx?.exerciseName.orEmpty(),
                                    currentExerciseSets = nextEx?.sets?.size ?: 0
                                )
                            },
                            onVoicePause = viewModel.voiceAssistant::pause,
                            onVoiceResume = viewModel.voiceAssistant::resume,
                            onVoiceStop = viewModel.voiceAssistant::stop,
                            onVoiceToggleSilent = viewModel.voiceAssistant::toggleSilentMode,
                            onVoiceUpdateSettings = viewModel.voiceAssistant::updateSettings,
                            onVoicePreview = viewModel.voiceAssistant::previewVoice
                        )
                    }

                    composable(ROUTE_EXERCISES) {
                        ExercisesScreen(
                            exercises = allExercises,
                            recordsState = recordsState,
                            preferredUnit = preferredUnit,
                            getExerciseHistory = viewModel::getExerciseHistory,
                            onAddToWorkout = { item ->
                                viewModel.addExerciseToActiveWorkout(item)
                                navigateTo(ROUTE_WORKOUT)
                            },
                            onAddCustomExercise = { name, group, eq, desc ->
                                viewModel.addCustomExercise(name, group, eq, desc)
                            },
                            onDeleteCustomExercise = viewModel::deleteCustomExercise
                        )
                    }

                    composable(ROUTE_MUSCLE_MAP) {
                        MuscleMapScreen(
                            workoutsState = workoutsState,
                            preferredUnit = preferredUnit,
                            onStartWorkout = {
                                if (activeWorkout != null) {
                                    navigateTo(ROUTE_WORKOUT)
                                } else {
                                    navController.navigate(ROUTE_WORKOUT_CREATE) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onOpenMuscleFrequency = {
                                navController.navigate(ROUTE_MUSCLE_FREQUENCY) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(ROUTE_PROGRESS) {
                        ProgressScreen(
                            workoutsState = workoutsState,
                            recordsState = recordsState,
                            measurementsState = measurementsState,
                            summary = summary,
                            preferredUnit = preferredUnit,
                            getExerciseHistory = viewModel::getExerciseHistory,
                            onDeleteWorkout = viewModel::deleteWorkout,
                            onAddMeasurement = { w, bf, chest, waist, arm, thigh, notes ->
                                viewModel.addMeasurement(w, bf, chest, waist, arm, thigh, notes)
                            },
                            onDeleteMeasurement = viewModel::deleteMeasurement,
                            onOpenSmartAnalysis = {
                                navigateTo(ROUTE_AI_ANALYSIS)
                            },
                            initialTab = progressInitialTab,
                            initialTabToken = progressTabToken
                        )
                    }

                    composable(ROUTE_AI_ANALYSIS) {
                        SmartAnalysisScreen(
                            workoutsState = workoutsState,
                            snapshot = aiSnapshot,
                            selectedReportType = aiReportType,
                            activeReportState = aiReportState,
                            preferredUnit = preferredUnit,
                            personalRecords = (recordsState as? com.example.core.UiState.Success)?.data ?: emptyList(),
                            showBackButton = false,
                            onSelectReportType = viewModel.aiAnalysis::selectReportType,
                            onGenerateReport = viewModel.aiAnalysis::generateReport,
                            onOpenMuscleMap = { navigateTo(ROUTE_MUSCLE_MAP) },
                            onOpenMuscleFrequency = {
                                navController.navigate(ROUTE_MUSCLE_FREQUENCY) {
                                    launchSingleTop = true
                                }
                            },
                            onStartWorkout = {
                                if (activeWorkout != null) {
                                    navigateTo(ROUTE_WORKOUT)
                                } else {
                                    navController.navigate(ROUTE_WORKOUT_CREATE) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    composable(ROUTE_PROFILE) {
                        ProfileScreen(
                            profileState = profileState,
                            userEmail = currentUserEmail,
                            huaweiState = huaweiState,
                            huaweiDiagnostics = huaweiDiagnostics,
                            huaweiSyncMessage = huaweiSyncMessage,
                            isSaving = isSaving,
                            onUpdatePreferences = { name, goal, unit, rest ->
                                viewModel.updateProfilePreferences(name, goal, unit, rest)
                            },
                            onUpdateTrainingProfile = { age, heightCm, weightKg, exp, days, duration, goals, equipment, injuries ->
                                viewModel.updateTrainingProfile(
                                    age = age,
                                    heightCm = heightCm,
                                    weightKg = weightKg,
                                    experienceLevel = exp,
                                    availableDaysPerWeek = days,
                                    workoutDurationMinutes = duration,
                                    trainingGoals = goals,
                                    availableEquipment = equipment,
                                    injuriesNotes = injuries
                                )
                            },
                            onOpenSmartProgram = {
                                navController.navigate(ROUTE_SMART_PROGRAM) {
                                    launchSingleTop = true
                                }
                            },
                            nutritionPreferences = nutritionPreferences,
                            onSaveNutritionPreferences = viewModel.nutrition::savePreferences,
                            onOpenNutrition = { navigateTo(ROUTE_NUTRITION) },
                            badgeEvaluation = badgeEvaluation,
                            onOpenAchievements = {
                                navController.navigate(ROUTE_ACHIEVEMENTS) {
                                    launchSingleTop = true
                                }
                            },
                            voiceSettings = voiceSettings,
                            voiceStatus = voiceStatus,
                            onVoiceUpdateSettings = viewModel.voiceAssistant::updateSettings,
                            onVoiceStart = {
                                val nextEx = activeWorkout?.exercises?.firstOrNull { ex -> ex.sets.any { !it.completed } }
                                    ?: activeWorkout?.exercises?.firstOrNull()
                                viewModel.voiceAssistant.start(
                                    currentExerciseName = nextEx?.exerciseName.orEmpty(),
                                    currentExerciseSets = nextEx?.sets?.size ?: 0
                                )
                            },
                            onVoicePause = viewModel.voiceAssistant::pause,
                            onVoiceResume = viewModel.voiceAssistant::resume,
                            onVoiceStop = viewModel.voiceAssistant::stop,
                            onVoicePreview = viewModel.voiceAssistant::previewVoice,
                            onRefreshHuaweiDiagnostics = { viewModel.refreshHuaweiDiagnostics(context) },
                            onToggleHuaweiScope = viewModel::toggleHuaweiScope,
                            onRequestHuaweiAuth = viewModel::attemptHuaweiAuthorization,
                            onAttemptHuaweiSync = viewModel::attemptHuaweiWorkoutSync,
                            onDismissHuaweiMessage = viewModel::clearHuaweiMessage,
                            onSignOut = {
                                signOutFromGymTracker(credentialManager, scope)
                            }
                        )
                    }

                    composable(ROUTE_SMART_PROGRAM) {
                        SmartProgramScreen(
                            userId = currentUserId,
                            profile = (profileState as? com.example.core.UiState.Success)?.data,
                            preferredUnit = preferredUnit,
                            programsState = smartProgramsState,
                            selectedProgram = selectedSmartProgram,
                            generationState = programGenerationState,
                            progressionSuggestions = progressionSuggestions,
                            coachMessages = programCoachMessages,
                            isCoachLoading = isProgramCoachLoading,
                            onBack = { navController.popBackStack() },
                            onSelectProgram = viewModel.smartProgram::selectProgram,
                            onGenerateProgram = viewModel.smartProgram::generatePersonalizedProgram,
                            onClearGenerationState = viewModel.smartProgram::clearGenerationState,
                            onToggleDayCompleted = viewModel.smartProgram::toggleDayCompleted,
                            onRescheduleDay = viewModel.smartProgram::rescheduleDay,
                            onSwapExercise = viewModel.smartProgram::swapExerciseWithAlternative,
                            onUpdateExercise = viewModel.smartProgram::updateProgramExercise,
                            onRenameProgram = viewModel.smartProgram::renameProgram,
                            onToggleStatus = viewModel.smartProgram::toggleProgramStatus,
                            onDuplicateProgram = viewModel.smartProgram::duplicateProgram,
                            onDeleteProgram = viewModel.smartProgram::deleteProgram,
                            onApproveProgression = viewModel.smartProgram::approveProgression,
                            onDismissSuggestion = viewModel.smartProgram::dismissSuggestion,
                            onAskCoach = viewModel.smartProgram::askCoach,
                            onStartProgramDayWorkout = { program, day ->
                                viewModel.startWorkoutFromProgramDay(program, day)
                                navigateTo(ROUTE_WORKOUT)
                            },
                            onOpenMuscleMap = { navigateTo(ROUTE_MUSCLE_MAP) },
                            onOpenSmartAnalysis = { navigateTo(ROUTE_AI_ANALYSIS) }
                        )
                    }

                    composable(ROUTE_MUSCLE_FREQUENCY) {
                        MuscleFrequencyScreen(
                            workoutsState = workoutsState,
                            preferredUnit = preferredUnit,
                            onBack = { navController.popBackStack() },
                            onOpenMuscleMap = { navigateTo(ROUTE_MUSCLE_MAP) },
                            onOpenSmartAnalysis = { navigateTo(ROUTE_AI_ANALYSIS) },
                            onStartWorkout = {
                                if (activeWorkout != null) {
                                    navigateTo(ROUTE_WORKOUT)
                                } else {
                                    navController.navigate(ROUTE_WORKOUT_CREATE) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    composable(ROUTE_PERFORMANCE_COMPARISON) {
                        PerformanceComparisonScreen(
                            workoutsState = workoutsState,
                            preferredUnit = preferredUnit,
                            onStartWorkout = {
                                if (activeWorkout != null) {
                                    navigateTo(ROUTE_WORKOUT)
                                } else {
                                    navController.navigate(ROUTE_WORKOUT_CREATE) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        )
                    }

                    composable(ROUTE_RECOVERY) {
                        RecoveryScreen(
                            workoutsState = workoutsState,
                            readinessLogsState = readinessLogsState,
                            snapshot = recoverySnapshot,
                            isSaving = isRecoverySaving,
                            huaweiSleepNotice = huaweiSleepNotice,
                            preferredUnit = preferredUnit,
                            onSaveReadiness = viewModel.recovery::saveReadinessEntry,
                            onDeleteReadiness = viewModel.recovery::deleteReadinessEntry,
                            onAttemptHuaweiSleepSync = viewModel.recovery::attemptHuaweiSleepSync,
                            onDismissHuaweiNotice = viewModel.recovery::dismissHuaweiSleepNotice,
                            onOpenMuscleFrequency = {
                                navController.navigate(ROUTE_MUSCLE_FREQUENCY) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenMuscleMap = { navigateTo(ROUTE_MUSCLE_MAP) },
                            onOpenSmartAnalysis = { navigateTo(ROUTE_AI_ANALYSIS) }
                        )
                    }

                    composable(ROUTE_NUTRITION) {
                        NutritionScreen(
                            selectedDateKey = nutritionDateKey,
                            entriesState = nutritionEntriesState,
                            recentEntries = nutritionRecentEntries,
                            dailySummaries = nutritionDailySummaries,
                            foods = nutritionFoods,
                            customFoods = nutritionCustomFoods,
                            savedMeals = nutritionSavedMeals,
                            preferences = nutritionPreferences,
                            snapshot = nutritionSnapshot,
                            coachMessages = nutritionCoachMessages,
                            isCoachLoading = isNutritionCoachLoading,
                            onShiftDate = viewModel.nutrition::shiftDate,
                            onAddFoodEntry = viewModel.nutrition::addFoodEntry,
                            onUpdateFoodEntry = viewModel.nutrition::updateFoodEntry,
                            onDeleteFoodEntry = viewModel.nutrition::deleteFoodEntry,
                            onDuplicateMeal = viewModel.nutrition::duplicatePreviousMeal,
                            onAddWater = viewModel.nutrition::addWater,
                            onRemoveWaterLog = viewModel.nutrition::removeWaterLog,
                            onAddCustomFood = viewModel.nutrition::addCustomFood,
                            onDeleteCustomFood = viewModel.nutrition::deleteCustomFood,
                            onSaveMealTemplate = viewModel.nutrition::saveMealTemplate,
                            onApplySavedMeal = viewModel.nutrition::applySavedMeal,
                            onDeleteSavedMeal = viewModel.nutrition::deleteSavedMeal,
                            onSavePreferences = viewModel.nutrition::savePreferences,
                            onAskCoach = viewModel.nutrition::askNutritionCoach,
                            onClearCoach = viewModel.nutrition::clearCoachHistory,
                            onOpenRecovery = { navigateTo(ROUTE_RECOVERY) },
                            onOpenAiMealAnalysis = {
                                navController.navigate(ROUTE_AI_MEAL_ANALYSIS) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(ROUTE_AI_MEAL_ANALYSIS) {
                        AiMealAnalysisScreen(
                            uiState = aiMealUiState,
                            previewBitmap = aiMealPreviewBitmap,
                            isSaving = isAiMealSaving,
                            keepPhotoLocally = aiMealKeepPhoto,
                            history = aiMealHistory,
                            selectedDateKey = nutritionDateKey,
                            onBack = { navController.popBackStack() },
                            onSetKeepPhotoLocally = viewModel.aiMeal::setKeepPhotoLocally,
                            onPhotoSelected = { uri -> viewModel.aiMeal.selectPhotoUri(context, uri) },
                            onAnalyzePhoto = viewModel.aiMeal::analyzeCurrentPhoto,
                            onUpdateDraftTitle = viewModel.aiMeal::updateDraftTitle,
                            onUpdateDraftItem = viewModel.aiMeal::updateDraftItem,
                            onAddManualItem = viewModel.aiMeal::addManualItemToDraft,
                            onRemoveDraftItem = viewModel.aiMeal::removeDraftItem,
                            onResetAnalysis = viewModel.aiMeal::startFreshAnalysis,
                            onSaveConfirmedMeal = { cat ->
                                viewModel.aiMeal.saveConfirmedMeal(context, cat) {
                                    navController.popBackStack()
                                }
                            },
                            onReuseHistoryMeal = viewModel.aiMeal::reuseHistoryMeal,
                            onDeleteHistoryRecord = { rec -> viewModel.aiMeal.deleteHistoryRecord(context, rec) }
                        )
                    }

                    composable(ROUTE_ACHIEVEMENTS) {
                        AchievementsScreen(
                            evaluation = badgeEvaluation,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_MY_PROGRAMS) {
                        MyProgramsScreen(
                            programsState = customProgramsState,
                            isSaving = customProgramIsSaving,
                            onCreateProgram = {
                                viewModel.customPrograms.openNewProgramEditor()
                                navController.navigate(ROUTE_CUSTOM_PROGRAM_EDITOR) {
                                    launchSingleTop = true
                                }
                            },
                            onEditProgram = { program ->
                                viewModel.customPrograms.openEditProgramEditor(program)
                                navController.navigate(ROUTE_CUSTOM_PROGRAM_EDITOR) {
                                    launchSingleTop = true
                                }
                            },
                            onStartDayWorkout = { program, day ->
                                viewModel.startWorkoutFromCustomProgramDay(program, day)
                                navigateTo(ROUTE_WORKOUT)
                            },
                            onSetActive = viewModel.customPrograms::setActive,
                            onDuplicate = viewModel.customPrograms::duplicate,
                            onSetArchived = viewModel.customPrograms::setArchived,
                            onDelete = viewModel.customPrograms::delete,
                            onCreateCustomExercise = { name, primary, secondary, equipment, description, sets, targetReps, restSeconds, notes ->
                                viewModel.customPrograms.createAndOptionallyAddCustomExercise(
                                    name = name,
                                    muscleGroup = primary,
                                    secondaryMuscleGroups = secondary,
                                    equipment = equipment,
                                    description = description,
                                    defaultSets = sets,
                                    targetReps = targetReps,
                                    restSeconds = restSeconds,
                                    notes = notes,
                                    addToDayIndex = null
                                )
                            }
                        )
                    }

                    composable(ROUTE_CUSTOM_PROGRAM_EDITOR) {
                        CustomProgramEditorScreen(
                            program = customEditorProgram,
                            selectedDayIndex = customEditorDayIndex,
                            exercisesLibrary = allExercises,
                            isSaving = customProgramIsSaving,
                            onBack = {
                                viewModel.customPrograms.discardEditor()
                                navController.popBackStack()
                            },
                            onSelectDay = viewModel.customPrograms::selectEditorDay,
                            onUpdateName = viewModel.customPrograms::updateEditorName,
                            onUpdateDescription = viewModel.customPrograms::updateEditorDescription,
                            onUpdateDayTitle = viewModel.customPrograms::updateDayTitle,
                            onToggleDayRest = viewModel.customPrograms::toggleDayRest,
                            onAddExercisesToDay = viewModel.customPrograms::addExercisesToDay,
                            onUpdateDayExercise = viewModel.customPrograms::updateDayExercise,
                            onRemoveDayExercise = viewModel.customPrograms::removeDayExercise,
                            onReorderDayExercises = viewModel.customPrograms::reorderDayExercises,
                            onToggleSupersetWithNext = viewModel.customPrograms::toggleSupersetWithNext,
                            onCopyExerciseToDay = viewModel.customPrograms::copyExerciseToDay,
                            onCopyAllExercisesToDay = viewModel.customPrograms::copyAllExercisesToDay,
                            onCreateCustomExerciseAndAdd = { name, primary, secondary, equipment, description, sets, targetReps, restSeconds, notes, addToDay ->
                                viewModel.customPrograms.createAndOptionallyAddCustomExercise(
                                    name = name,
                                    muscleGroup = primary,
                                    secondaryMuscleGroups = secondary,
                                    equipment = equipment,
                                    description = description,
                                    defaultSets = sets,
                                    targetReps = targetReps,
                                    restSeconds = restSeconds,
                                    notes = notes,
                                    addToDayIndex = addToDay
                                )
                            },
                            onSaveProgram = {
                                viewModel.customPrograms.saveEditorProgram {
                                    navController.popBackStack()
                                }
                            }
                        )
                    }

                    composable(ROUTE_AI_ASSISTANT) {
                        AppAssistantScreen(
                            conversationsState = assistantConversationsState,
                            messagesState = assistantMessagesState,
                            activeConversationId = assistantActiveConvId,
                            lastContextRoute = assistantContextRoute,
                            shareStatsEnabled = assistantShareStats,
                            voiceLanguageTag = assistantVoiceLang,
                            isSending = assistantIsSending,
                            errorMessage = assistantError,
                            onSendMessage = viewModel.assistant::sendMessage,
                            onStartNewConversation = viewModel.assistant::startNewConversation,
                            onSelectConversation = viewModel.assistant::selectConversation,
                            onDeleteConversation = viewModel.assistant::deleteConversation,
                            onToggleShareStats = viewModel.assistant::toggleShareStats,
                            onToggleVoiceLanguage = viewModel.assistant::toggleVoiceLanguage,
                            onClearError = viewModel.assistant::clearError,
                            onRetry = viewModel.assistant::retryLastPrompt,
                            onNavigateRoute = { targetRoute ->
                                if (targetRoute in setOf(ROUTE_SMART_PROGRAM, ROUTE_MUSCLE_FREQUENCY, ROUTE_AI_MEAL_ANALYSIS, ROUTE_ACHIEVEMENTS, ROUTE_WORKOUT_CREATE)) {
                                    navController.navigate(targetRoute) { launchSingleTop = true }
                                } else {
                                    navigateTo(targetRoute)
                                }
                            },
                            onConfirmAction = viewModel.assistant::confirmAction,
                            onDismissAction = viewModel.assistant::dismissAction,
                            onOpenExerciseBuilderFromAction = { msg, action ->
                                viewModel.assistant.confirmAction(msg, action)
                                assistantExercisePrefill = try {
                                    org.json.JSONObject(action.payloadJson)
                                } catch (_: Exception) {
                                    org.json.JSONObject()
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    assistantExercisePrefill?.let { pre ->
        CustomExerciseBuilderDialog(
            initialPrimaryMuscle = MuscleGroup.fromKey(pre.optString("muscleGroup")),
            initialName = pre.optString("name"),
            initialEquipment = pre.optString("equipment", "Dumbbell"),
            initialSets = pre.optInt("sets", 3),
            initialTargetReps = pre.optString("targetReps", "8-12"),
            initialRestSeconds = pre.optInt("restSeconds", 90),
            initialNotes = pre.optString("notes"),
            isSaving = customProgramIsSaving,
            onCreate = { name, primary, secondary, equipment, description, sets, targetReps, restSeconds, notes ->
                viewModel.customPrograms.createAndOptionallyAddCustomExercise(
                    name = name,
                    muscleGroup = primary,
                    secondaryMuscleGroups = secondary,
                    equipment = equipment,
                    description = description,
                    defaultSets = sets,
                    targetReps = targetReps,
                    restSeconds = restSeconds,
                    notes = notes,
                    addToDayIndex = null,
                    onDone = { assistantExercisePrefill = null }
                )
            },
            onDismiss = { assistantExercisePrefill = null }
        )
    }

    if (latestAchievements.isNotEmpty() && pendingBadgeCelebrations.isEmpty()) {
        NewPrAchievementsDialog(
            achievements = latestAchievements,
            preferredUnit = preferredUnit,
            onDismiss = viewModel::dismissAchievements,
            onViewRecords = {
                viewModel.dismissAchievements()
                progressInitialTab = 1
                progressTabToken += 1
                navigateTo(ROUTE_PROGRESS)
            }
        )
    }

    BadgeUnlockCelebrationOverlay(
        unlockedItems = pendingBadgeCelebrations,
        onViewCollection = {
            viewModel.achievements.dismissCelebration()
            navController.navigate(ROUTE_ACHIEVEMENTS) {
                launchSingleTop = true
            }
        },
        onDismiss = viewModel.achievements::dismissCelebration
    )
}

@Composable
private fun NewPrAchievementsDialog(
    achievements: List<NewRecordAchievement>,
    preferredUnit: String,
    onDismiss: () -> Unit,
    onViewRecords: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymSurfaceLow,
        icon = {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = GymWarning,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = if (achievements.size == 1) "Yeni Kişisel Rekor!" else "${achievements.size} Yeni Kişisel Rekor!",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                achievements.forEach { item ->
                    Surface(
                        color = GymSurfaceHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.exerciseName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.muscleGroup.displayNameTr,
                                style = MaterialTheme.typography.labelSmall,
                                color = GymRed
                            )
                            if (item.recordKind == "WEIGHT" || item.recordKind == "BOTH" || item.recordKind == "NEW") {
                                if (item.newWeightKg > 0.0) {
                                    val weightLabel = if (!item.isFirstRecord && item.previousWeightKg > 0.0) {
                                        "Ağırlık: ${GymFormatters.formatWeight(item.previousWeightKg, preferredUnit)} → ${GymFormatters.formatWeight(item.newWeightKg, preferredUnit)}"
                                    } else {
                                        "İlk Ağırlık Rekoru: ${GymFormatters.formatWeight(item.newWeightKg, preferredUnit)}"
                                    }
                                    Text(
                                        text = weightLabel,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = GymWarning,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            if (item.recordKind == "REPS" || item.recordKind == "BOTH" || item.recordKind == "NEW") {
                                if (item.newTotalReps > 0L) {
                                    val repsLabel = if (!item.isFirstRecord && item.previousTotalReps > 0L) {
                                        "Toplam Tekrar: ${item.previousTotalReps} → ${item.newTotalReps}"
                                    } else {
                                        "İlk Tekrar Rekoru: ${item.newTotalReps} tekrar"
                                    }
                                    Text(
                                        text = repsLabel,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = GymSuccess,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onViewRecords,
                colors = ButtonDefaults.buttonColors(containerColor = GymRed, contentColor = Color.White),
                modifier = Modifier.testTag("pr_dialog_view_records_button")
            ) {
                Text("Rekorları Gör")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("pr_dialog_dismiss_button")
            ) {
                Text("Harika!", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun ActiveWorkoutMiniBanner(
    title: String,
    elapsedSeconds: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GymRed,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title.ifBlank { "Aktif Antrenman" },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
            }
            Text(
                text = GymFormatters.formatDurationSeconds(elapsedSeconds),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
        }
    }
}

private fun triggerRestVibration(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(260L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(260L)
        }
    } catch (_: Exception) {
        // Ignore on devices without vibrator hardware
    }
}
