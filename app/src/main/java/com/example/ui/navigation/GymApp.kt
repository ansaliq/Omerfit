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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.model.NewRecordAchievement
import com.example.data.repository.GymRepository
import com.example.integrations.huaweihealth.HuaweiHealthRepository
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExercisesScreen
import com.example.ui.screens.MuscleMapScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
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
    NavDestination(ROUTE_EXERCISES, R.string.nav_exercises, Icons.Filled.LibraryBooks, Icons.Outlined.LibraryBooks, "nav_exercises"),
    NavDestination(ROUTE_MUSCLE_MAP, R.string.nav_muscle_map, Icons.Filled.AccessibilityNew, Icons.Outlined.AccessibilityNew, "nav_muscle_map"),
    NavDestination(ROUTE_PROGRESS, R.string.nav_progress, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_progress"),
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

    val snackbarHostState = remember { SnackbarHostState() }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD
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
                if (!useRail && currentRoute != ROUTE_WORKOUT_CREATE) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedVisibility(visible = activeWorkout != null && currentRoute != ROUTE_WORKOUT) {
                            ActiveWorkoutMiniBanner(
                                title = activeWorkout?.title ?: "",
                                elapsedSeconds = elapsedSeconds,
                                onClick = { navigateTo(ROUTE_WORKOUT) },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        NavigationBar(
                            containerColor = GymSurfaceLow,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            gymDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                letterSpacing = (-0.25).sp
                                            ),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = GymRed,
                                        indicatorColor = GymRed,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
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
                if (useRail && currentRoute != ROUTE_WORKOUT_CREATE) {
                    NavigationRail(
                        containerColor = GymSurfaceLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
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
                                label = { Text(stringResource(dest.labelRes)) },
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
                            onDiscardWorkout = viewModel::discardActiveWorkout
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
                            initialTab = progressInitialTab,
                            initialTabToken = progressTabToken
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
                }
            }
        }
    }

    if (latestAchievements.isNotEmpty()) {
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
