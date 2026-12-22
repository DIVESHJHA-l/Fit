package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Athlete",
    val email: String = "",
    val photoUrl: String = "",
    val level: String = "Rookie",
    val totalXp: Long = 0L,
    val streakDays: Long = 0L,
    val longestStreak: Long = 0L,
    val weeklyWorkouts: Long = 0L,
    val totalWorkouts: Long = 0L,
    val totalRuns: Long = 0L,
    val totalRunDistanceM: Double = 0.0,
    val publicProfile: Boolean = true,
    val promoNotifsEnabled: Boolean = true,
    val alarmEnabled: Boolean = false,
    val suspended: Boolean = false,
    @ServerTimestamp val lastWorkoutAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Exercise(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Full Body",
    val difficulty: String = "Beginner",
    val detectorKey: String = "custom_manual",
    val instructions: String = "",
    val cameraPositionTip: String = "",
    val demoVideoUrl: String = "",
    val targetMuscles: String = "",
    val xpPerRep: Long = 5L,
    val baseXp: Long = 40L,
    val aiSupported: Boolean = false,
    val timeBased: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorkoutSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val reps: Long = 0L,
    val rejectedReps: Long = 0L,
    val durationSec: Long = 0L,
    val avgConfidence: Double = 0.0,
    val calories: Double = 0.0,
    val xpEarned: Long = 0L,
    val manuallyCorrected: Boolean = false,
    val correctionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ExerciseRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val exerciseId: String = "",
    val exerciseName: String = "",
    val bestReps: Long = 0L,
    val bestDurationSec: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RunningSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val distanceMeters: Double = 0.0,
    val durationSec: Long = 0L,
    val avgPaceSecPerKm: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val calories: Double = 0.0,
    val xpEarned: Long = 0L,
    val routeEncoded: String = "",
    val pointCount: Long = 0L,
    val filteredJumps: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Achievement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeKey: String = "",
    val title: String = "",
    val description: String = "",
    val xpBonus: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "Athlete",
    val photoUrl: String = "",
    val level: String = "Rookie",
    val totalXp: Long = 0L,
    val weeklyXp: Long = 0L,
    val monthlyXp: Long = 0L,
    val dailyXp: Long = 0L,
    val totalRunDistanceM: Double = 0.0,
    val totalWorkouts: Long = 0L,
    val publicProfile: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Challenge(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val type: String = "daily",
    val metric: String = "reps",
    val targetValue: Long = 50L,
    val xpReward: Long = 100L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientUid: String = "all",
    val title: String = "",
    val body: String = "",
    val category: String = "announcement",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MusicTrack(
    @DocumentId val id: String = "",
    val title: String = "",
    val artist: String = "",
    val playlist: String = "Beast Mix",
    val bpm: Long = 128L,
    val durationSec: Long = 180L,
    val streamUrl: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProgressPhoto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localUri: String = "",
    val monthKey: String = "2026-12",
    val dateLabel: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
    @DocumentId val id: String = "",
    val motivationalQuote: String = "Discipline outlasts motivation every single day.",
    val announcement: String = "",
    val maintenanceMode: Boolean = false,
    val xpMultiplier: Double = 1.0,
    val dailyBonusXp: Long = 50L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class BeastLevelTier(
    val name: String,
    val minXp: Long,
    val maxXp: Long,
    val badgeTag: String,
)

object LevelProgression {
    val tiers = listOf(
        BeastLevelTier("Rookie", 0L, 499L, "LVL 1"),
        BeastLevelTier("Beginner", 500L, 1_499L, "LVL 2"),
        BeastLevelTier("Warrior", 1_500L, 3_499L, "LVL 3"),
        BeastLevelTier("Athlete", 3_500L, 6_999L, "LVL 4"),
        BeastLevelTier("Beast", 7_000L, 12_999L, "LVL 5"),
        BeastLevelTier("Elite Beast", 13_000L, 24_999L, "LVL 6"),
        BeastLevelTier("Legend", 25_000L, 100_000L, "MAX"),
    )

    fun tierForXp(xp: Long): BeastLevelTier =
        tiers.lastOrNull { xp >= it.minXp } ?: tiers.first()

    fun progressFraction(xp: Long): Float {
        val tier = tierForXp(xp)
        if (tier.name == "Legend") return 1f
        val span = (tier.maxXp - tier.minXp + 1).coerceAtLeast(1L)
        return ((xp - tier.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun nextTierXp(xp: Long): Long {
        val idx = tiers.indexOfFirst { it.name == tierForXp(xp).name }
        return if (idx in 0 until tiers.lastIndex) tiers[idx + 1].minXp else tiers.last().maxXp
    }

    fun computeWorkoutXp(reps: Int, durationSec: Int, xpPerRep: Long, baseXp: Long, multiplier: Double): Long {
        val raw = baseXp + (reps * xpPerRep) + (durationSec / 20L)
        return (raw * multiplier).toLong().coerceIn(0L, 1000L)
    }

    fun computeRunXp(distanceMeters: Double, durationSec: Long, multiplier: Double): Long {
        val km = distanceMeters / 1000.0
        val raw = 40.0 + (km * 85.0) + (durationSec / 60.0) * 2.0
        return (raw * multiplier).toLong().coerceIn(0L, 1000L)
    }
}
