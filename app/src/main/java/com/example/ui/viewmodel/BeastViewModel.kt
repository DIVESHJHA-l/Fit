package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.BeastRepository
import com.example.data.local.BeastPreferences
import com.example.data.local.PendingRunUpload
import com.example.data.model.Achievement
import com.example.data.model.AppSettings
import com.example.data.model.Challenge
import com.example.data.model.DefaultCatalog
import com.example.data.model.Exercise
import com.example.data.model.ExerciseRecord
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MusicTrack
import com.example.data.model.NotificationItem
import com.example.data.model.ProgressPhoto
import com.example.data.model.RunningSession
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.service.MusicController
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorkoutResultSummary(
    val exerciseName: String,
    val reps: Int,
    val rejectedReps: Int,
    val durationSec: Int,
    val avgConfidence: Double,
    val xpEarned: Long,
    val isNewPr: Boolean,
    val manuallyCorrected: Boolean,
    val timeBased: Boolean,
)

class BeastViewModel(
    private val repository: BeastRepository,
    private val preferences: BeastPreferences,
    val currentUserId: String,
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("BeastVM", "Error in $tag", root)
                emit(UiState.Error(root.message ?: "Failed to load $tag"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val exercisesState: StateFlow<UiState<List<Exercise>>> =
        repository.observeExercises().toUiState("exercises")

    val challengesState: StateFlow<UiState<List<Challenge>>> =
        repository.observeChallenges().toUiState("challenges")

    val musicTracksState: StateFlow<UiState<List<MusicTrack>>> =
        repository.observeMusicTracks()
            .map { list ->
                MusicController.setTracks(list)
                list
            }
            .toUiState("music")

    val appSettingsState: StateFlow<UiState<AppSettings>> =
        repository.observeAppSettings().toUiState("app_settings")

    val workoutsState: StateFlow<UiState<List<WorkoutSession>>> =
        repository.observeWorkouts(currentUserId).toUiState("workouts")

    val runsState: StateFlow<UiState<List<RunningSession>>> =
        repository.observeRuns(currentUserId).toUiState("runs")

    val recordsState: StateFlow<UiState<List<ExerciseRecord>>> =
        repository.observeRecords(currentUserId).toUiState("records")

    val achievementsState: StateFlow<UiState<List<Achievement>>> =
        repository.observeAchievements(currentUserId).toUiState("achievements")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observePublicLeaderboard().toUiState("leaderboard")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeUserNotifications(currentUserId).toUiState("notifications")

    val progressPhotosState: StateFlow<UiState<List<ProgressPhoto>>> =
        repository.observeProgressPhotos(currentUserId).toUiState("progress_photos")

    val pendingRunsCount: StateFlow<Int> = preferences.pendingRuns
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val alarmEnabled = preferences.alarmEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)
    val alarmHour = preferences.alarmHour.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 4)
    val alarmMinute = preferences.alarmMinute.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)
    val alarmSound = preferences.alarmSound.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "Default Alarm")
    val alarmMessage = preferences.alarmMessage.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        "4 AM. Nobody cares about your excuses. Time to train."
    )

    private val _isAdminVerified = MutableStateFlow(false)
    val isAdminVerified: StateFlow<Boolean> = _isAdminVerified.asStateFlow()

    private val _selectedExercise = MutableStateFlow(DefaultCatalog.defaultExercises.first())
    val selectedExercise: StateFlow<Exercise> = _selectedExercise.asStateFlow()

    private val _lastWorkoutResult = MutableStateFlow<WorkoutResultSummary?>(null)
    val lastWorkoutResult: StateFlow<WorkoutResultSummary?> = _lastWorkoutResult.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Admin data (only subscribed when server verifies admin!)
    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _adminWorkouts = MutableStateFlow<List<WorkoutSession>>(emptyList())
    val adminWorkouts: StateFlow<List<WorkoutSession>> = _adminWorkouts.asStateFlow()

    private val _adminRuns = MutableStateFlow<List<RunningSession>>(emptyList())
    val adminRuns: StateFlow<List<RunningSession>> = _adminRuns.asStateFlow()

    private val _adminNotifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val adminNotifications: StateFlow<List<NotificationItem>> = _adminNotifications.asStateFlow()

    private val _adminMusicTracks = MutableStateFlow<List<MusicTrack>>(emptyList())
    val adminMusicTracks: StateFlow<List<MusicTrack>> = _adminMusicTracks.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
            val adminOk = repository.verifyServerAdminAccess(currentUserId)
            _isAdminVerified.value = adminOk
            if (adminOk) {
                launch {
                    repository.observeAllUsersAdmin()
                        .catch { Log.w("BeastVM", "Admin users stream error", it) }
                        .collect { _adminUsers.value = it }
                }
                launch {
                    repository.observeAllWorkoutsAdmin()
                        .catch { Log.w("BeastVM", "Admin workouts stream error", it) }
                        .collect { _adminWorkouts.value = it }
                }
                launch {
                    repository.observeAllRunsAdmin()
                        .catch { Log.w("BeastVM", "Admin runs stream error", it) }
                        .collect { _adminRuns.value = it }
                }
                launch {
                    repository.observeAllNotificationsAdmin()
                        .catch { Log.w("BeastVM", "Admin notifs stream error", it) }
                        .collect { _adminNotifications.value = it }
                }
                launch {
                    repository.observeAllMusicTracksAdmin()
                        .catch { Log.w("BeastVM", "Admin music stream error", it) }
                        .collect { _adminMusicTracks.value = it }
                }
            }
            syncPendingRuns()
        }
    }

    fun selectExercise(exercise: Exercise) {
        _selectedExercise.value = exercise
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    private fun currentXpMultiplier(): Double =
        (appSettingsState.value as? UiState.Success)?.data?.xpMultiplier ?: 1.0

    fun completeWorkout(
        exercise: Exercise,
        reps: Int,
        rejectedReps: Int,
        durationSec: Int,
        avgConfidence: Double,
        manuallyCorrected: Boolean,
        correctionNote: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            val res = repository.saveWorkoutSession(
                exercise = exercise,
                reps = reps,
                rejectedReps = rejectedReps,
                durationSec = durationSec,
                avgConfidence = avgConfidence,
                manuallyCorrected = manuallyCorrected,
                correctionNote = correctionNote,
                xpMultiplier = currentXpMultiplier()
            )
            res.onSuccess { (xp, isPr) ->
                _lastWorkoutResult.value = WorkoutResultSummary(
                    exerciseName = exercise.name,
                    reps = reps,
                    rejectedReps = rejectedReps,
                    durationSec = durationSec,
                    avgConfidence = avgConfidence,
                    xpEarned = xp,
                    isNewPr = isPr,
                    manuallyCorrected = manuallyCorrected,
                    timeBased = exercise.timeBased
                )
                onDone()
            }.onFailure { err ->
                _toastMessage.value = "Failed to save workout: ${err.localizedMessage}"
                _lastWorkoutResult.value = WorkoutResultSummary(
                    exerciseName = exercise.name,
                    reps = reps,
                    rejectedReps = rejectedReps,
                    durationSec = durationSec,
                    avgConfidence = avgConfidence,
                    xpEarned = 0L,
                    isNewPr = false,
                    manuallyCorrected = manuallyCorrected,
                    timeBased = exercise.timeBased
                )
                onDone()
            }
        }
    }

    fun saveRunSession(
        distanceMeters: Double,
        durationSec: Long,
        avgPaceSecPerKm: Double,
        maxSpeedMps: Double,
        calories: Double,
        routeEncoded: String,
        pointCount: Int,
        filteredJumps: Int,
    ) {
        viewModelScope.launch {
            val res = repository.saveRunningSession(
                distanceMeters = distanceMeters,
                durationSec = durationSec.coerceAtLeast(1L),
                avgPaceSecPerKm = avgPaceSecPerKm,
                maxSpeedMps = maxSpeedMps,
                calories = calories,
                routeEncoded = routeEncoded,
                pointCount = pointCount,
                filteredJumps = filteredJumps,
                xpMultiplier = currentXpMultiplier()
            )
            res.onSuccess { xp ->
                _toastMessage.value = "Beast Run saved! +$xp XP earned."
            }.onFailure {
                // Save offline to DataStore queue so no run is ever lost
                preferences.queuePendingRun(
                    PendingRunUpload(
                        distanceMeters = distanceMeters,
                        durationSec = durationSec.coerceAtLeast(1L),
                        avgPaceSecPerKm = avgPaceSecPerKm,
                        maxSpeedMps = maxSpeedMps,
                        calories = calories,
                        routeEncoded = routeEncoded,
                        pointCount = pointCount,
                        filteredJumps = filteredJumps,
                    )
                )
                _toastMessage.value = "Offline — run queued locally and will sync when online."
            }
        }
    }

    fun syncPendingRuns() {
        viewModelScope.launch {
            val queued = preferences.pendingRuns.first()
            if (queued.isEmpty()) return@launch
            var allOk = true
            queued.forEach { r ->
                val res = repository.saveRunningSession(
                    distanceMeters = r.distanceMeters,
                    durationSec = r.durationSec,
                    avgPaceSecPerKm = r.avgPaceSecPerKm,
                    maxSpeedMps = r.maxSpeedMps,
                    calories = r.calories,
                    routeEncoded = r.routeEncoded,
                    pointCount = r.pointCount,
                    filteredJumps = r.filteredJumps,
                    xpMultiplier = currentXpMultiplier()
                )
                if (res.isFailure) allOk = false
            }
            if (allOk) {
                preferences.clearPendingRuns()
                _toastMessage.value = "Synced ${queued.size} offline run(s) to cloud."
            }
        }
    }

    fun updateProfile(username: String, publicProfile: Boolean, promoNotifs: Boolean, alarmOn: Boolean) {
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, username, publicProfile, promoNotifs, alarmOn)
                .onSuccess { _toastMessage.value = "Profile updated." }
                .onFailure { _toastMessage.value = "Update failed: ${it.localizedMessage}" }
        }
    }

    fun saveAlarm(enabled: Boolean, hour: Int, minute: Int, sound: String, message: String) {
        viewModelScope.launch {
            preferences.saveAlarmSettings(enabled, hour, minute, sound, message)
            val profile = (profileState.value as? UiState.Success)?.data
            if (profile != null) {
                repository.updateProfilePreferences(
                    currentUserId, profile.username, profile.publicProfile, profile.promoNotifsEnabled, enabled
                )
            }
            _toastMessage.value = if (enabled) "Alarm set for %02d:%02d".format(hour, minute) else "Alarm disabled"
        }
    }

    fun addProgressPhoto(localUri: String, monthKey: String, dateLabel: String, note: String) {
        viewModelScope.launch {
            repository.addProgressPhoto(localUri, monthKey, dateLabel, note)
                .onSuccess { _toastMessage.value = "Private photo saved to journal." }
                .onFailure { _toastMessage.value = "Could not save photo: ${it.localizedMessage}" }
        }
    }

    fun deleteProgressPhoto(photoId: String) {
        viewModelScope.launch {
            repository.deleteProgressPhoto(photoId)
                .onSuccess { _toastMessage.value = "Photo deleted." }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
        }
    }

    fun deleteAccount(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.deleteUserAccountData(currentUserId)
                .onSuccess {
                    _toastMessage.value = "Account and data deleted."
                    onComplete()
                }
                .onFailure {
                    _toastMessage.value = "Account deletion requires recent sign-in: ${it.localizedMessage}"
                }
        }
    }

    // --- Admin Actions ---

    fun adminToggleSuspend(targetUid: String, suspend: Boolean) {
        viewModelScope.launch {
            repository.adminSetUserSuspended(targetUid, suspend)
                .onSuccess { _toastMessage.value = if (suspend) "Account suspended." else "Account restored." }
                .onFailure { _toastMessage.value = "Admin action failed: ${it.localizedMessage}" }
        }
    }

    fun adminSaveExercise(exercise: Exercise) {
        viewModelScope.launch {
            repository.adminSaveExercise(exercise)
                .onSuccess { _toastMessage.value = "Exercise '${exercise.name}' saved." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save exercise." }
        }
    }

    fun adminDeleteExercise(id: String) {
        viewModelScope.launch {
            repository.adminDeleteExercise(id)
                .onSuccess { _toastMessage.value = "Exercise deleted." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun adminSaveTrack(track: MusicTrack) {
        viewModelScope.launch {
            repository.adminSaveMusicTrack(track)
                .onSuccess { _toastMessage.value = "Track '${track.title}' saved." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save track." }
        }
    }

    fun adminDeleteTrack(id: String) {
        viewModelScope.launch {
            repository.adminDeleteMusicTrack(id)
                .onSuccess { _toastMessage.value = "Track deleted." }
        }
    }

    fun adminBroadcastNotification(recipientUid: String, title: String, body: String, category: String) {
        viewModelScope.launch {
            repository.adminSendNotification(recipientUid, title, body, category)
                .onSuccess { _toastMessage.value = "Notification sent." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Send failed." }
        }
    }

    fun adminSaveSettings(quote: String, announcement: String, maintenance: Boolean, multiplier: Double, dailyBonus: Long) {
        viewModelScope.launch {
            repository.adminUpdateAppSettings(quote, announcement, maintenance, multiplier, dailyBonus)
                .onSuccess { _toastMessage.value = "App settings updated." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Settings save failed." }
        }
    }

    fun adminSaveChallenge(challenge: Challenge) {
        viewModelScope.launch {
            repository.adminSaveChallenge(challenge)
                .onSuccess { _toastMessage.value = "Challenge saved." }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Challenge save failed." }
        }
    }
}
