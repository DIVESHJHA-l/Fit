package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.Challenge
import com.example.data.model.DefaultCatalog
import com.example.data.model.LevelProgression
import com.example.data.model.RunningSession
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WorkoutSession
import com.example.service.BeastMusicService
import com.example.service.MusicController
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastGlassCard
import com.example.ui.components.BeastMetricTile
import com.example.ui.components.BeastPrimaryButton
import com.example.ui.components.XpProgressBar
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelLight
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.BeastViewModel

@Composable
fun HomeDashboardScreen(
    viewModel: BeastViewModel,
    onOpenWorkout: () -> Unit,
    onOpenRun: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenAlarm: () -> Unit,
) {
    val context = LocalContext.current
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val workoutsUi by viewModel.workoutsState.collectAsStateWithLifecycle()
    val runsUi by viewModel.runsState.collectAsStateWithLifecycle()
    val challengesUi by viewModel.challengesState.collectAsStateWithLifecycle()
    val settingsUi by viewModel.appSettingsState.collectAsStateWithLifecycle()
    val notifsUi by viewModel.notificationsState.collectAsStateWithLifecycle()
    val musicState by MusicController.state.collectAsStateWithLifecycle()

    val profile = (profileUi as? UiState.Success)?.data ?: UserProfile()
    val workouts = (workoutsUi as? UiState.Success)?.data.orEmpty()
    val runs = (runsUi as? UiState.Success)?.data.orEmpty()
    val challenges = (challengesUi as? UiState.Success)?.data ?: DefaultCatalog.defaultChallenges
    val settings = (settingsUi as? UiState.Success)?.data ?: AppSettings()
    val unreadCount = (notifsUi as? UiState.Success)?.data?.count { !it.read } ?: 0

    val tier = LevelProgression.tierForXp(profile.totalXp)
    val xpProg = LevelProgression.progressFraction(profile.totalXp)
    val nextXp = LevelProgression.nextTierXp(profile.totalXp)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WELCOME BACK",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonOrange
                    )
                    Text(
                        text = profile.username.uppercase(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenAlarm, modifier = Modifier.testTag("home_alarm_btn")) {
                        Icon(Icons.Filled.Alarm, contentDescription = "4 AM Alarm", tint = SteelLight)
                    }
                    Box {
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("home_notif_btn")) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = PureWhite)
                        }
                        if (unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(ElectricRed)
                            )
                        }
                    }
                }
            }
        }

        // Maintenance / announcement banners
        if (settings.maintenanceMode) {
            item {
                BeastCard(borderColor = WarningAmber, backgroundColor = WarningAmber.copy(alpha = 0.12f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = WarningAmber)
                        Spacer(Modifier.width(10.dp))
                        Text("Maintenance Mode Active — Workouts remain available offline.", color = WarningAmber, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else if (settings.announcement.isNotBlank()) {
            item {
                BeastCard(borderColor = NeonOrange.copy(alpha = 0.5f)) {
                    Text("ANNOUNCEMENT", style = MaterialTheme.typography.labelSmall, color = NeonOrange)
                    Spacer(Modifier.height(4.dp))
                    Text(settings.announcement, style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                }
            }
        }

        // Hero Banner + Daily Quote
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenWorkout)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_athlete_1797953408683),
                    contentDescription = "Start AI Workout",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(ObsidianBlack.copy(alpha = 0.92f), ObsidianBlack.copy(alpha = 0.45f), ObsidianBlack.copy(alpha = 0.15f))
                            )
                        )
                )
                Column(
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    BeastBadgePill("${tier.name} • ${tier.badgeTag}", NeonOrange)
                    Column {
                        Text("TIME TO DOMINATE", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "\"${settings.motivationalQuote}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SteelLight,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // XP & Level Progression Glass Card
        item {
            BeastGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("TOTAL XP", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                        Text("${profile.totalXp} XP", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = ElectricRed, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${profile.streakDays}d Streak", style = MaterialTheme.typography.titleMedium, color = ElectricRed)
                    }
                }
                Spacer(Modifier.height(10.dp))
                XpProgressBar(progress = xpProg)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tier.name.uppercase(), style = MaterialTheme.typography.labelSmall, color = NeonOrange)
                    Text("NEXT: $nextXp XP", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                }
            }
        }

        // Quick Action Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastPrimaryButton(
                    text = "AI Workout",
                    icon = Icons.Filled.CameraAlt,
                    onClick = onOpenWorkout,
                    testTag = "home_start_ai_workout",
                    modifier = Modifier.weight(1f)
                )
                BeastCard(
                    onClick = onOpenRun,
                    borderColor = ElectricRed.copy(alpha = 0.55f),
                    backgroundColor = ElectricRed.copy(alpha = 0.14f),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.weight(1f).height(52.dp).testTag("home_start_run")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.DirectionsRun, contentDescription = null, tint = ElectricRed, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("BEAST RUN", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    }
                }
            }
        }

        // Key metrics grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile("Workouts", "${profile.totalWorkouts}", NeonOrange, Modifier.weight(1f))
                BeastMetricTile("Run Dist", "%.1f km".format(profile.totalRunDistanceM / 1000.0), ElectricRed, Modifier.weight(1f))
                BeastMetricTile("Multiplier", "${settings.xpMultiplier}x", SuccessGreen, Modifier.weight(1f))
            }
        }

        // Weekly Activity Chart
        item {
            WeeklyActivityCard(workouts = workouts, runs = runs)
        }

        // AI Fitness Coach CTA
        item {
            BeastCard(
                onClick = onOpenAiCoach,
                borderColor = InfoCyan.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth().testTag("home_ai_coach_card")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(InfoCyan.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = InfoCyan)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI FITNESS COACH", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        Text("Ask for plans, form cues, recovery & stat breakdowns", style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
                    }
                }
            }
        }

        // Mini Music Player Bar
        item {
            val track = musicState.currentTrack
            BeastCard(onClick = onOpenMusic, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.img_music_cover_1797953410628),
                        contentDescription = "Music cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track?.title ?: "Workout Beats", style = MaterialTheme.typography.titleMedium, color = PureWhite, maxLines = 1)
                        Text("${track?.bpm ?: 128} BPM • ${track?.playlist ?: "Beast Mix"}", style = MaterialTheme.typography.labelSmall, color = NeonOrange)
                    }
                    IconButton(
                        onClick = {
                            BeastMusicService.sendCommand(
                                context,
                                if (musicState.playing) BeastMusicService.ACTION_PAUSE else BeastMusicService.ACTION_PLAY
                            )
                        }
                    ) {
                        Icon(
                            if (musicState.playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Toggle playback",
                            tint = PureWhite
                        )
                    }
                }
            }
        }

        // Daily Missions Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DAILY MISSIONS", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                Text(
                    "VIEW ALL",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = NeonOrange,
                    modifier = Modifier.clickable(onClick = onOpenChallenges).padding(8.dp)
                )
            }
        }

        item {
            val totalReps = workouts.sumOf { it.reps }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                challenges.take(2).forEach { ch ->
                    ChallengePreviewRow(ch, totalReps, profile.totalRunDistanceM, profile.weeklyWorkouts, onOpenChallenges)
                }
            }
        }
    }
}

@Composable
private fun WeeklyActivityCard(workouts: List<WorkoutSession>, runs: List<RunningSession>) {
    val barValues = List(7) { dayIdx ->
        val wCount = workouts.count { (it.createdAt?.seconds ?: 0L) % 7L == dayIdx.toLong() }
        val rCount = runs.count { (it.createdAt?.seconds ?: 0L) % 7L == dayIdx.toLong() }
        (wCount + rCount).toFloat()
    }
    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    val maxVal = (barValues.maxOrNull() ?: 1f).coerceAtLeast(1f)

    BeastCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TRAINING PULSE", style = MaterialTheme.typography.titleLarge, color = PureWhite)
            Text("${workouts.size + runs.size} SESSIONS", style = MaterialTheme.typography.labelSmall, color = NeonOrange)
        }
        Spacer(Modifier.height(14.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(92.dp)) {
            val gap = 14.dp.toPx()
            val barW = ((size.width - gap * 6) / 7f).coerceAtLeast(8f)
            barValues.forEachIndexed { idx, v ->
                val x = idx * (barW + gap)
                // track background
                drawRoundRect(
                    color = CharcoalElevated,
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                val fillH = (v / maxVal) * size.height
                if (fillH > 4f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(NeonOrange, ElectricRed)),
                        topLeft = Offset(x, size.height - fillH),
                        size = Size(barW, fillH),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            labels.forEach { l -> Text(l, style = MaterialTheme.typography.labelSmall, color = SteelMuted) }
        }
    }
}

@Composable
private fun ChallengePreviewRow(
    ch: Challenge,
    totalReps: Long,
    totalRunDist: Double,
    weeklyWorkouts: Long,
    onClick: () -> Unit,
) {
    val current = when (ch.metric) {
        "reps" -> totalReps.toFloat()
        "distance_m" -> totalRunDist.toFloat()
        else -> weeklyWorkouts.toFloat()
    }
    val frac = (current / ch.targetValue.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    BeastCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(ch.title, style = MaterialTheme.typography.titleMedium, color = PureWhite, modifier = Modifier.weight(1f))
            BeastBadgePill("+${ch.xpReward} XP", if (frac >= 1f) SuccessGreen else NeonOrange)
        }
        Spacer(Modifier.height(4.dp))
        Text(ch.description, style = MaterialTheme.typography.bodyMedium, color = SteelMuted)
        Spacer(Modifier.height(10.dp))
        XpProgressBar(progress = frac, height = 7.dp)
    }
}
