package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Achievement
import com.example.data.model.AppSettings
import com.example.data.model.Challenge
import com.example.data.model.DefaultCatalog
import com.example.data.model.Exercise
import com.example.data.model.ExerciseRecord
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LevelProgression
import com.example.data.model.MusicTrack
import com.example.data.model.NotificationItem
import com.example.data.model.ProgressPhoto
import com.example.data.model.RunningSession
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class BeastRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun safeId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun <T> Flow<T>.logStreamError(path: String, uid: String? = null): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (uid == null || auth.currentUser?.uid == uid)) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    // --- Profile & Auth Initialization ---

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val uid = user.uid
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "BeastAthlete")
                    .trim().take(40).ifBlank { "BeastAthlete" }
                val payload = mapOf(
                    "userId" to uid,
                    "username" to safeName,
                    "email" to (user.email ?: "").take(160),
                    "photoUrl" to (user.photoUrl?.toString() ?: "").take(500),
                    "level" to "Rookie",
                    "totalXp" to 0L,
                    "streakDays" to 0L,
                    "longestStreak" to 0L,
                    "weeklyWorkouts" to 0L,
                    "totalWorkouts" to 0L,
                    "totalRuns" to 0L,
                    "totalRunDistanceM" to 0.0,
                    "publicProfile" to true,
                    "promoNotifsEnabled" to true,
                    "alarmEnabled" to false,
                    "suspended" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()

                // Create initial public leaderboard entry
                val lbPayload = mapOf(
                    "userId" to uid,
                    "username" to safeName,
                    "photoUrl" to (user.photoUrl?.toString() ?: "").take(500),
                    "level" to "Rookie",
                    "totalXp" to 0L,
                    "weeklyXp" to 0L,
                    "monthlyXp" to 0L,
                    "dailyXp" to 0L,
                    "totalRunDistanceM" to 0.0,
                    "totalWorkouts" to 0L,
                    "publicProfile" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                db.collection("leaderboard").document(uid).set(lbPayload).await()
            }
            val profile = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(userId = uid, username = user.displayName ?: "Athlete")
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    /**
     * Server-side admin check: queries protected `admin_roles/{uid}` or attempts a read
     * strictly gated by `isAdmin()` in Firestore security rules. Client NEVER grants itself
     * admin rights from a local email check.
     */
    suspend fun verifyServerAdminAccess(userId: String): Boolean {
        return try {
            val roleDoc = db.collection("admin_roles").document(userId).get().await()
            if (roleDoc.exists()) return true
            // Fallback probe: `admin_roles` list is strictly gated by `isAdmin()` server-side
            // (verifying `request.auth.token.email == 'djha9742@gmail.com' && email_verified == true` or admin_roles).
            db.collection("admin_roles").limit(1).get().await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError("users/$userId", userId)

    suspend fun updateProfilePreferences(
        userId: String,
        username: String,
        publicProfile: Boolean,
        promoNotifsEnabled: Boolean,
        alarmEnabled: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = username.trim().take(40).ifBlank { "Athlete" }
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanName,
                    "publicProfile" to publicProfile,
                    "promoNotifsEnabled" to promoNotifsEnabled,
                    "alarmEnabled" to alarmEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            // Sync public leaderboard visibility & username
            val lbRef = db.collection("leaderboard").document(uid)
            if (lbRef.get().await().exists()) {
                lbRef.update(
                    mapOf(
                        "username" to cleanName,
                        "publicProfile" to publicProfile,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Catalog & Settings Streams ---

    fun observeExercises(): Flow<List<Exercise>> =
        db.collection("exercises").snapshots()
            .map { snap ->
                val remote = snap.toObjects(Exercise::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (remote.isEmpty()) DefaultCatalog.defaultExercises else remote.sortedBy { it.name }
            }
            .logStreamError("exercises")

    fun observeChallenges(): Flow<List<Challenge>> =
        db.collection("challenges").snapshots()
            .map { snap ->
                val remote = snap.toObjects(Challenge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (remote.isEmpty()) DefaultCatalog.defaultChallenges else remote
            }
            .logStreamError("challenges")

    fun observeMusicTracks(): Flow<List<MusicTrack>> =
        db.collection("music").snapshots()
            .map { snap ->
                val remote = snap.toObjects(MusicTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                DefaultCatalog.builtInTracks + remote.filter { it.active }
            }
            .logStreamError("music")

    fun observeAllMusicTracksAdmin(): Flow<List<MusicTrack>> =
        db.collection("music").snapshots()
            .map { it.toObjects(MusicTrack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError("music")

    fun observeAppSettings(): Flow<AppSettings> =
        db.collection("app_settings").document("global").snapshots()
            .map {
                it.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppSettings()
            }
            .logStreamError("app_settings/global")

    // --- User History Streams ---

    fun observeWorkouts(userId: String): Flow<List<WorkoutSession>> =
        db.collection("workout_sessions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WorkoutSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError("workout_sessions", userId)

    fun observeRuns(userId: String): Flow<List<RunningSession>> =
        db.collection("running_sessions")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(RunningSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError("running_sessions", userId)

    fun observeRecords(userId: String): Flow<List<ExerciseRecord>> =
        db.collection("exercise_records")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { it.toObjects(ExerciseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError("exercise_records", userId)

    fun observeAchievements(userId: String): Flow<List<Achievement>> =
        db.collection("achievements")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { it.toObjects(Achievement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError("achievements", userId)

    fun observePublicLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .whereEqualTo("publicProfile", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.totalXp }
            }
            .logStreamError("leaderboard")

    fun observeUserNotifications(userId: String): Flow<List<NotificationItem>> =
        db.collection("notifications")
            .whereIn("recipientUid", listOf(userId, "all"))
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError("notifications", userId)

    fun observeProgressPhotos(userId: String): Flow<List<ProgressPhoto>> =
        db.collection("progress_photos")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ProgressPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError("progress_photos", userId)

    // --- Core Mutations (Workouts, Runs, XP, Records, Achievements) ---

    suspend fun saveWorkoutSession(
        exercise: Exercise,
        reps: Int,
        rejectedReps: Int,
        durationSec: Int,
        avgConfidence: Double,
        manuallyCorrected: Boolean,
        correctionNote: String,
        xpMultiplier: Double,
    ): Result<Pair<Long, Boolean>> {
        val path = "workout_sessions"
        return try {
            val uid = requireUserId()
            val safeReps = reps.coerceIn(0, 2000)
            val safeRejected = rejectedReps.coerceIn(0, 2000)
            val safeDur = durationSec.coerceIn(0, 14400)
            val safeConf = avgConfidence.coerceIn(0.0, 1.0)
            val calories = (safeReps * 0.45 + safeDur * 0.08).coerceIn(0.0, 5000.0)
            val xp = LevelProgression.computeWorkoutXp(
                reps = safeReps,
                durationSec = safeDur,
                xpPerRep = exercise.xpPerRep,
                baseXp = exercise.baseXp,
                multiplier = xpMultiplier
            )

            val sessionId = safeId("ws")
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "exerciseId" to exercise.id.ifBlank { exercise.detectorKey },
                "exerciseName" to exercise.name.take(60),
                "reps" to safeReps.toLong(),
                "rejectedReps" to safeRejected.toLong(),
                "durationSec" to safeDur.toLong(),
                "avgConfidence" to safeConf,
                "calories" to calories,
                "xpEarned" to xp,
                "manuallyCorrected" to manuallyCorrected,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (correctionNote.isNotBlank()) {
                payload["correctionNote"] = correctionNote.take(300)
            }
            db.collection("workout_sessions").document(sessionId).set(payload).await()

            // Check & update PR
            val recId = "${uid}_${exercise.detectorKey}".take(120)
            val recRef = db.collection("exercise_records").document(recId)
            val recSnap = recRef.get().await()
            var isNewPr = false
            if (!recSnap.exists()) {
                recRef.set(
                    mapOf(
                        "userId" to uid,
                        "exerciseId" to exercise.detectorKey,
                        "exerciseName" to exercise.name.take(60),
                        "bestReps" to safeReps.toLong(),
                        "bestDurationSec" to safeDur.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                isNewPr = safeReps > 0 || safeDur > 0
            } else {
                val prevReps = recSnap.getLong("bestReps") ?: 0L
                val prevDur = recSnap.getLong("bestDurationSec") ?: 0L
                if (safeReps > prevReps || (exercise.timeBased && safeDur > prevDur)) {
                    recRef.update(
                        mapOf(
                            "bestReps" to maxOf(prevReps, safeReps.toLong()),
                            "bestDurationSec" to maxOf(prevDur, safeDur.toLong()),
                            "exerciseName" to exercise.name.take(60),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    isNewPr = true
                }
            }

            applyXpAndProgression(uid = uid, xpDelta = xp, workoutDelta = 1L, runDelta = 0L, distanceDelta = 0.0)
            unlockEligibleAchievements(uid = uid, workoutReps = safeReps, distanceAdded = 0.0)
            Result.success(xp to isNewPr)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveRunningSession(
        distanceMeters: Double,
        durationSec: Long,
        avgPaceSecPerKm: Double,
        maxSpeedMps: Double,
        calories: Double,
        routeEncoded: String,
        pointCount: Int,
        filteredJumps: Int,
        xpMultiplier: Double,
    ): Result<Long> {
        val path = "running_sessions"
        return try {
            val uid = requireUserId()
            val safeDist = distanceMeters.coerceIn(0.0, 250000.0)
            val safeDur = durationSec.coerceIn(1L, 86400L)
            val safePace = avgPaceSecPerKm.coerceIn(0.0, 3600.0)
            val safeSpeed = maxSpeedMps.coerceIn(0.0, 15.0)
            val safeCal = calories.coerceIn(0.0, 15000.0)
            val xp = LevelProgression.computeRunXp(safeDist, safeDur, xpMultiplier)
            val runId = safeId("run")
            val payload = mapOf(
                "userId" to uid,
                "distanceMeters" to safeDist,
                "durationSec" to safeDur,
                "avgPaceSecPerKm" to safePace,
                "maxSpeedMps" to safeSpeed,
                "calories" to safeCal,
                "xpEarned" to xp,
                "routeEncoded" to routeEncoded.take(100000),
                "pointCount" to pointCount.coerceIn(0, 50000).toLong(),
                "filteredJumps" to filteredJumps.coerceIn(0, 50000).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("running_sessions").document(runId).set(payload).await()
            applyXpAndProgression(uid = uid, xpDelta = xp, workoutDelta = 0L, runDelta = 1L, distanceDelta = safeDist)
            unlockEligibleAchievements(uid = uid, workoutReps = 0, distanceAdded = safeDist)
            Result.success(xp)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun applyXpAndProgression(
        uid: String,
        xpDelta: Long,
        workoutDelta: Long,
        runDelta: Long,
        distanceDelta: Double,
    ) {
        val clampedDelta = xpDelta.coerceIn(0L, 1000L)
        val userRef = db.collection("users").document(uid)
        val snap = userRef.get().await()
        if (!snap.exists()) return
        val currentXp = snap.getLong("totalXp") ?: 0L
        val currentWorkouts = snap.getLong("totalWorkouts") ?: 0L
        val currentWeekly = snap.getLong("weeklyWorkouts") ?: 0L
        val currentRuns = snap.getLong("totalRuns") ?: 0L
        val currentDist = snap.getDouble("totalRunDistanceM") ?: 0.0
        val currentStreak = snap.getLong("streakDays") ?: 0L
        val longestStreak = snap.getLong("longestStreak") ?: 0L
        val lastTs = snap.getTimestamp("lastWorkoutAt")

        val nowSec = System.currentTimeMillis() / 1000L
        val newStreak = when {
            lastTs == null -> 1L
            (nowSec - lastTs.seconds) in 43_200L..172_800L -> currentStreak + 1L
            (nowSec - lastTs.seconds) > 172_800L -> 1L
            else -> currentStreak.coerceAtLeast(1L)
        }
        val newXp = currentXp + clampedDelta
        val newLevel = LevelProgression.tierForXp(newXp).name
        val username = snap.getString("username") ?: "Athlete"
        val photoUrl = snap.getString("photoUrl") ?: ""
        val publicProfile = snap.getBoolean("publicProfile") ?: true

        userRef.update(
            mapOf(
                "totalXp" to newXp,
                "level" to newLevel,
                "streakDays" to newStreak,
                "longestStreak" to maxOf(longestStreak, newStreak),
                "weeklyWorkouts" to (currentWeekly + workoutDelta + runDelta),
                "totalWorkouts" to (currentWorkouts + workoutDelta),
                "totalRuns" to (currentRuns + runDelta),
                "totalRunDistanceM" to (currentDist + distanceDelta),
                "lastWorkoutAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()

        val lbRef = db.collection("leaderboard").document(uid)
        val lbSnap = lbRef.get().await()
        if (!lbSnap.exists()) {
            lbRef.set(
                mapOf(
                    "userId" to uid,
                    "username" to username,
                    "photoUrl" to photoUrl,
                    "level" to newLevel,
                    "totalXp" to clampedDelta,
                    "weeklyXp" to clampedDelta,
                    "monthlyXp" to clampedDelta,
                    "dailyXp" to clampedDelta,
                    "totalRunDistanceM" to (currentDist + distanceDelta),
                    "totalWorkouts" to (currentWorkouts + workoutDelta),
                    "publicProfile" to publicProfile,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } else {
            val prevLbXp = lbSnap.getLong("totalXp") ?: 0L
            val nextLbXp = (prevLbXp + clampedDelta).coerceAtMost(prevLbXp + 1000L)
            lbRef.update(
                mapOf(
                    "username" to username,
                    "photoUrl" to photoUrl,
                    "level" to newLevel,
                    "totalXp" to nextLbXp,
                    "weeklyXp" to ((lbSnap.getLong("weeklyXp") ?: 0L) + clampedDelta),
                    "monthlyXp" to ((lbSnap.getLong("monthlyXp") ?: 0L) + clampedDelta),
                    "dailyXp" to ((lbSnap.getLong("dailyXp") ?: 0L) + clampedDelta),
                    "totalRunDistanceM" to (currentDist + distanceDelta),
                    "totalWorkouts" to (currentWorkouts + workoutDelta),
                    "publicProfile" to publicProfile,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    private suspend fun unlockEligibleAchievements(uid: String, workoutReps: Int, distanceAdded: Double) {
        val existingSnap = db.collection("achievements").whereEqualTo("userId", uid).get().await()
        val owned = existingSnap.documents.mapNotNull { it.getString("badgeKey") }.toSet()
        val userSnap = db.collection("users").document(uid).get().await()
        val totalXp = userSnap.getLong("totalXp") ?: 0L
        val totalDist = userSnap.getDouble("totalRunDistanceM") ?: 0.0
        val streak = userSnap.getLong("streakDays") ?: 0L
        val workouts = userSnap.getLong("totalWorkouts") ?: 0L
        val runs = userSnap.getLong("totalRuns") ?: 0L

        val toUnlock = mutableListOf<DefaultCatalog.AchievementDef>()
        DefaultCatalog.achievementDefinitions.forEach { def ->
            if (def.key in owned) return@forEach
            val ok = when (def.key) {
                "first_blood" -> workouts >= 1L
                "centurion" -> workoutReps >= 100
                "first_run" -> runs >= 1L || distanceAdded > 0.0
                "runner_5k" -> totalDist >= 5000.0
                "streak_3" -> streak >= 3L
                "streak_7" -> streak >= 7L
                "level_warrior" -> totalXp >= 1500L
                "level_beast" -> totalXp >= 7000L
                else -> false
            }
            if (ok) toUnlock += def
        }
        toUnlock.forEach { def ->
            val id = "${uid}_${def.key}".take(120)
            db.collection("achievements").document(id).set(
                mapOf(
                    "userId" to uid,
                    "badgeKey" to def.key,
                    "title" to def.title,
                    "description" to def.description,
                    "xpBonus" to def.xpBonus,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("notifications").document(safeId("notif")).set(
                mapOf(
                    "recipientUid" to uid,
                    "title" to "Badge Unlocked: ${def.title}",
                    "body" to def.description,
                    "category" to "achievement",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    // --- Progress Photos (strictly private) ---

    suspend fun addProgressPhoto(localUri: String, monthKey: String, dateLabel: String, note: String): Result<Unit> {
        val path = "progress_photos"
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "localUri" to localUri.take(600),
                "monthKey" to monthKey.take(7),
                "dateLabel" to dateLabel.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            if (note.isNotBlank()) payload["note"] = note.take(300)
            db.collection("progress_photos").document(safeId("pp")).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProgressPhoto(photoId: String): Result<Unit> {
        val path = "progress_photos/$photoId"
        return try {
            requireUserId()
            db.collection("progress_photos").document(photoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("notifications").document(notifId).update("read", true).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
            Result.failure(e)
        }

    // --- Account Deletion (User Privacy Compliance) ---

    suspend fun deleteUserAccountData(userId: String): Result<Unit> =
        try {
            val uid = requireUserId()
            check(uid == userId)
            val collections = listOf("workout_sessions", "running_sessions", "exercise_records", "achievements", "progress_photos")
            for (col in collections) {
                val snap = db.collection(col).whereEqualTo("userId", uid).get().await()
                snap.documents.forEach { it.reference.delete().await() }
            }
            db.collection("leaderboard").document(uid).delete().await()
            db.collection("users").document(uid).delete().await()
            auth.currentUser?.delete()?.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$userId")
            Result.failure(e)
        }

    // --- Admin Operations (enforced server-side by firestore.rules isAdmin()) ---

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users").snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError("users")

    fun observeAllWorkoutsAdmin(): Flow<List<WorkoutSession>> =
        db.collection("workout_sessions").snapshots()
            .map { it.toObjects(WorkoutSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError("workout_sessions")

    fun observeAllRunsAdmin(): Flow<List<RunningSession>> =
        db.collection("running_sessions").snapshots()
            .map { it.toObjects(RunningSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logStreamError("running_sessions")

    fun observeAllNotificationsAdmin(): Flow<List<NotificationItem>> =
        db.collection("notifications").snapshots()
            .map { snap ->
                snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logStreamError("notifications")

    suspend fun adminSetUserSuspended(targetUid: String, suspended: Boolean): Result<Unit> =
        try {
            db.collection("users").document(targetUid).update(
                mapOf("suspended" to suspended, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }

    suspend fun adminSaveExercise(exercise: Exercise): Result<Unit> {
        val id = exercise.id.ifBlank { safeId("ex") }
        val verifiedAi = exercise.aiSupported && exercise.detectorKey in DefaultCatalog.verifiedDetectorKeys
        if (exercise.aiSupported && !verifiedAi) {
            return Result.failure(IllegalArgumentException("Only tested detector implementations can be published as AI-supported."))
        }
        return try {
            val ref = db.collection("exercises").document(id)
            val exists = ref.get().await().exists()
            val payload = mutableMapOf<String, Any>(
                "name" to exercise.name.trim().take(60),
                "category" to exercise.category.trim().take(40),
                "difficulty" to exercise.difficulty.ifBlank { "Beginner" },
                "detectorKey" to exercise.detectorKey.ifBlank { "custom_manual" },
                "instructions" to exercise.instructions.take(1000),
                "cameraPositionTip" to exercise.cameraPositionTip.take(300),
                "demoVideoUrl" to exercise.demoVideoUrl.take(500),
                "targetMuscles" to exercise.targetMuscles.take(200),
                "xpPerRep" to exercise.xpPerRep.coerceIn(0L, 100L),
                "baseXp" to exercise.baseXp.coerceIn(0L, 500L),
                "aiSupported" to verifiedAi,
                "timeBased" to exercise.timeBased,
                "active" to exercise.active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!exists) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "exercises/$id")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteExercise(exerciseId: String): Result<Unit> =
        try {
            db.collection("exercises").document(exerciseId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "exercises/$exerciseId")
            Result.failure(e)
        }

    suspend fun adminSaveMusicTrack(track: MusicTrack): Result<Unit> {
        val id = track.id.ifBlank { safeId("trk") }
        return try {
            val payload = mutableMapOf<String, Any>(
                "title" to track.title.trim().take(80),
                "artist" to track.artist.trim().take(80),
                "playlist" to track.playlist.trim().take(60),
                "bpm" to track.bpm.coerceIn(40L, 220L),
                "durationSec" to track.durationSec.coerceIn(10L, 7200L),
                "streamUrl" to track.streamUrl.trim().take(600),
                "active" to track.active,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("music").document(id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "music/$id")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteMusicTrack(trackId: String): Result<Unit> =
        try {
            db.collection("music").document(trackId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "music/$trackId")
            Result.failure(e)
        }

    suspend fun adminSendNotification(
        recipientUid: String,
        title: String,
        body: String,
        category: String,
    ): Result<Unit> =
        try {
            val id = safeId("notif")
            db.collection("notifications").document(id).set(
                mapOf(
                    "recipientUid" to recipientUid.ifBlank { "all" }.take(128),
                    "title" to title.trim().take(100),
                    "body" to body.trim().take(500),
                    "category" to category.ifBlank { "announcement" },
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }

    suspend fun adminUpdateAppSettings(
        quote: String,
        announcement: String,
        maintenanceMode: Boolean,
        xpMultiplier: Double,
        dailyBonusXp: Long,
    ): Result<Unit> =
        try {
            db.collection("app_settings").document("global").set(
                mapOf(
                    "motivationalQuote" to quote.trim().take(300),
                    "announcement" to announcement.trim().take(400),
                    "maintenanceMode" to maintenanceMode,
                    "xpMultiplier" to xpMultiplier.coerceIn(0.5, 5.0),
                    "dailyBonusXp" to dailyBonusXp.coerceIn(0L, 500L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "app_settings/global")
            Result.failure(e)
        }

    suspend fun adminSaveChallenge(challenge: Challenge): Result<Unit> {
        val id = challenge.id.ifBlank { safeId("ch") }
        return try {
            db.collection("challenges").document(id).set(
                mapOf(
                    "title" to challenge.title.trim().take(80),
                    "description" to challenge.description.trim().take(300),
                    "type" to if (challenge.type == "weekly") "weekly" else "daily",
                    "metric" to challenge.metric.ifBlank { "reps" },
                    "targetValue" to challenge.targetValue.coerceIn(1L, 100000L),
                    "xpReward" to challenge.xpReward.coerceIn(10L, 1000L),
                    "active" to challenge.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "challenges/$id")
            Result.failure(e)
        }
    }
}
