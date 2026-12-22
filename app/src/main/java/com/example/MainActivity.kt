package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.alarm.AlarmScheduler
import com.example.data.firebase.BeastRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.configureAppCheck
import com.example.data.local.BeastPreferences
import com.example.ui.components.BeastBottomBar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AlarmScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CameraWorkoutScreen
import com.example.ui.screens.ChallengesAchievementsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MusicPlayerScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressReportsScreen
import com.example.ui.screens.RunHistoryScreen
import com.example.ui.screens.RunTrackerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WorkoutHubScreen
import com.example.ui.screens.WorkoutResultScreen
import com.example.ui.theme.BeastModeTheme
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.BeastViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // MUST run before setContent / ViewModels so App Check protects every Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        AlarmScheduler.ensureChannels(this)

        val preferences = BeastPreferences(applicationContext)
        val repository = BeastRepository(applicationContext)

        setContent {
            BeastModeTheme {
                BeastModeAppRoot(
                    repository = repository,
                    preferences = preferences
                )
            }
        }
    }
}

@Composable
private fun BeastModeAppRoot(
    repository: BeastRepository,
    preferences: BeastPreferences,
) {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val onboardingSeen by preferences.onboardingSeen.collectAsStateWithLifecycle(initialValue = null)
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val scope = rememberCoroutineScope()

    when {
        showSplash -> {
            SplashScreen(onFinished = { showSplash = false })
        }
        onboardingSeen == null -> {
            Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack))
        }
        onboardingSeen == false -> {
            OnboardingScreen(
                onComplete = {
                    scope.launch { preferences.setOnboardingSeen(true) }
                }
            )
        }
        currentUser == null -> {
            AuthScreen(
                onAuthSuccess = { /* authStateFlow advances automatically */ }
            )
        }
        else -> {
            val uid = currentUser!!.uid
            key(uid) {
                val viewModel: BeastViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer { BeastViewModel(repository, preferences, uid) }
                    }
                )
                AuthenticatedBeastShell(viewModel = viewModel)
            }
        }
    }
}

private val bottomBarRoutes = setOf("home", "workout", "run", "ranking", "profile")

@Composable
private fun AuthenticatedBeastShell(
    viewModel: BeastViewModel,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val snackbarHostState = remember { SnackbarHostState() }
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val selectedExercise by viewModel.selectedExercise.collectAsStateWithLifecycle()
    val lastWorkoutResult by viewModel.lastWorkoutResult.collectAsStateWithLifecycle()

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CharcoalElevated,
                    contentColor = PureWhite,
                    actionColor = NeonOrange
                )
            }
        },
        bottomBar = {
            if (currentRoute in bottomBarRoutes) {
                BeastBottomBar(
                    currentRoute = currentRoute,
                    onSelectRoute = { navigateTopTab(it) }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            NavHost(
                navController = navController,
                startDestination = "home"
            ) {
                composable("home") {
                    HomeDashboardScreen(
                        viewModel = viewModel,
                        onOpenWorkout = { navigateTopTab("workout") },
                        onOpenRun = { navigateTopTab("run") },
                        onOpenAiCoach = { navController.navigate("ai_coach") },
                        onOpenMusic = { navController.navigate("music") },
                        onOpenNotifications = { navController.navigate("notifications") },
                        onOpenChallenges = { navController.navigate("challenges") },
                        onOpenAlarm = { navController.navigate("alarm") }
                    )
                }

                composable("workout") {
                    WorkoutHubScreen(
                        viewModel = viewModel,
                        onStartExercise = { exercise ->
                            viewModel.selectExercise(exercise)
                            navController.navigate("camera_workout")
                        }
                    )
                }

                composable("camera_workout") {
                    CameraWorkoutScreen(
                        exercise = selectedExercise,
                        onBack = { navController.popBackStack() },
                        onFinishWorkout = { reps, rejected, durationSec, avgConf, manual, note ->
                            viewModel.completeWorkout(
                                exercise = selectedExercise,
                                reps = reps,
                                rejectedReps = rejected,
                                durationSec = durationSec,
                                avgConfidence = avgConf,
                                manuallyCorrected = manual,
                                correctionNote = note,
                                onDone = {
                                    navController.navigate("workout_result") {
                                        popUpTo("camera_workout") { inclusive = true }
                                    }
                                }
                            )
                        }
                    )
                }

                composable("workout_result") {
                    val result = lastWorkoutResult
                    if (result != null) {
                        WorkoutResultScreen(
                            result = result,
                            onDone = { navigateTopTab("home") },
                            onTrainAgain = {
                                navController.navigate("camera_workout") {
                                    popUpTo("workout_result") { inclusive = true }
                                }
                            }
                        )
                    } else {
                        LaunchedEffect(Unit) { navigateTopTab("workout") }
                    }
                }

                composable("run") {
                    RunTrackerScreen(
                        viewModel = viewModel,
                        onOpenHistory = { navController.navigate("run_history") }
                    )
                }

                composable("run_history") {
                    RunHistoryScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("ranking") {
                    LeaderboardScreen(
                        viewModel = viewModel,
                        onOpenChallenges = { navController.navigate("challenges") }
                    )
                }

                composable("challenges") {
                    ChallengesAchievementsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("music") {
                    MusicPlayerScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("notifications") {
                    NotificationsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("profile") {
                    ProfileScreen(
                        viewModel = viewModel,
                        onOpenReports = { navController.navigate("reports") },
                        onOpenAiCoach = { navController.navigate("ai_coach") },
                        onOpenMusic = { navController.navigate("music") },
                        onOpenAlarm = { navController.navigate("alarm") },
                        onOpenChallenges = { navController.navigate("challenges") },
                        onOpenNotifications = { navController.navigate("notifications") },
                        onOpenSettings = { navController.navigate("settings") },
                        onOpenAdmin = { navController.navigate("admin") }
                    )
                }

                composable("reports") {
                    ProgressReportsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("ai_coach") {
                    AiCoachScreen(
                        beastViewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("alarm") {
                    AlarmScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onSignedOut = { /* authStateFlow switches cleanly to AuthScreen */ }
                    )
                }

                composable("admin") {
                    AdminDashboardScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
