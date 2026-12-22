package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppSettings
import com.example.data.model.DefaultCatalog
import com.example.data.model.Exercise
import com.example.data.model.MusicTrack
import com.example.data.model.UiState
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastMetricTile
import com.example.ui.components.BeastPrimaryButton
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.BeastViewModel

private val adminTabs = listOf("Analytics", "Users", "Exercises", "Music", "Notify", "Config")

@Composable
fun AdminDashboardScreen(
    viewModel: BeastViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val isAdminVerified by viewModel.isAdminVerified.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminWorkouts by viewModel.adminWorkouts.collectAsStateWithLifecycle()
    val adminRuns by viewModel.adminRuns.collectAsStateWithLifecycle()
    val adminNotifs by viewModel.adminNotifications.collectAsStateWithLifecycle()
    val adminMusic by viewModel.adminMusicTracks.collectAsStateWithLifecycle()
    val exercisesState by viewModel.exercisesState.collectAsStateWithLifecycle()
    val settingsState by viewModel.appSettingsState.collectAsStateWithLifecycle()

    val exercises = (exercisesState as? UiState.Success)?.data ?: DefaultCatalog.defaultExercises
    val settings = (settingsState as? UiState.Success)?.data ?: AppSettings()

    var selectedTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("ADMIN CONTROL CENTER", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = PureWhite)
                Text("Server-verified RBAC • djha9742@gmail.com", style = MaterialTheme.typography.bodySmall, color = ElectricRed)
            }
        }

        if (!isAdminVerified) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                BeastCard(borderColor = ElectricRed.copy(alpha = 0.5f)) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricRed, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Access Denied", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    Text("Server security rules rejected administrator verification for this account.", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                }
            }
            return@Column
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(adminTabs.indices.toList()) { idx ->
                val active = selectedTab == idx
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) ElectricRed.copy(alpha = 0.22f) else CharcoalCard,
                    border = BorderStroke(1.dp, if (active) ElectricRed else CharcoalBorder),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { selectedTab = idx }
                        .testTag("admin_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(adminTabs[idx].uppercase(), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (active) ElectricRed else SteelMuted)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        when (selectedTab) {
            0 -> AdminAnalyticsTab(
                userCount = adminUsers.size,
                workoutCount = adminWorkouts.size,
                runCount = adminRuns.size,
                totalKm = adminRuns.sumOf { it.distanceMeters } / 1000.0,
                totalXpAwarded = adminWorkouts.sumOf { it.xpEarned } + adminRuns.sumOf { it.xpEarned }
            )
            1 -> AdminUsersTab(viewModel, adminUsers)
            2 -> AdminExercisesTab(viewModel, exercises)
            3 -> AdminMusicTab(viewModel, adminMusic)
            4 -> AdminNotificationsTab(viewModel, adminNotifs)
            5 -> AdminConfigTab(viewModel, settings)
        }
    }
}

@Composable
private fun AdminAnalyticsTab(
    userCount: Int,
    workoutCount: Int,
    runCount: Int,
    totalKm: Double,
    totalXpAwarded: Long,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile("Athletes", "$userCount", NeonOrange, modifier = Modifier.weight(1f))
                BeastMetricTile("AI Workouts", "$workoutCount", SuccessGreen, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile("Beast Runs", "$runCount", ElectricRed, modifier = Modifier.weight(1f))
                BeastMetricTile("Total km", "%.1f".format(totalKm), NeonOrange, modifier = Modifier.weight(1f))
            }
        }
        item {
            BeastCard {
                Text("TOTAL XP DISTRIBUTED", style = MaterialTheme.typography.labelLarge, color = SteelMuted)
                Spacer(Modifier.height(6.dp))
                Text("$totalXpAwarded XP", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black), color = NeonOrange)
            }
        }
    }
}

@Composable
private fun AdminUsersTab(
    viewModel: BeastViewModel,
    users: List<com.example.data.model.UserProfile>,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(users, query) {
        if (query.isBlank()) users else users.filter {
            it.username.contains(query, ignoreCase = true) || it.email.contains(query, ignoreCase = true)
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search athletes by name or email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(filtered, key = { it.userId.ifBlank { it.id } }) { u ->
            val uid = u.userId.ifBlank { u.id }
            BeastCard {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(u.username, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Text("${u.email} • ${u.level} • ${u.totalXp} XP", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                    }
                    BeastBadgePill(text = if (u.suspended) "SUSPENDED" else "ACTIVE", color = if (u.suspended) ElectricRed else SuccessGreen)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.adminToggleSuspend(uid, !u.suspended) },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(if (u.suspended) Icons.Filled.CheckCircle else Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (u.suspended) SuccessGreen else ElectricRed)
                        Spacer(Modifier.width(6.dp))
                        Text(if (u.suspended) "RESTORE" else "SUSPEND", color = PureWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminExercisesTab(
    viewModel: BeastViewModel,
    exercises: List<Exercise>,
) {
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Upper Body") }
    var detectorKey by remember { mutableStateOf("custom_manual") }
    var aiSupported by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            BeastPrimaryButton(
                text = "Add Exercise",
                icon = Icons.Filled.Add,
                onClick = { showAdd = true },
                testTag = "admin_add_exercise",
                modifier = Modifier.fillMaxWidth()
            )
        }
        items(exercises, key = { it.id.ifBlank { it.name } }) { ex ->
            BeastCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ex.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Text("${ex.category} • detector: ${ex.detectorKey}", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                        Spacer(Modifier.height(4.dp))
                        BeastBadgePill(
                            text = if (ex.aiSupported) "AI SUPPORTED" else "MANUAL ONLY",
                            color = if (ex.aiSupported) SuccessGreen else NeonOrange
                        )
                    }
                    IconButton(onClick = { if (ex.id.isNotBlank()) viewModel.adminDeleteExercise(ex.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete exercise", tint = ElectricRed)
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            containerColor = CharcoalElevated,
            title = { Text("Publish Exercise", color = PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = detectorKey, onValueChange = { detectorKey = it }, label = { Text("Detector key (verified or custom_manual)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("AI Supported", color = PureWhite, modifier = Modifier.weight(1f))
                        Switch(
                            checked = aiSupported,
                            onCheckedChange = { aiSupported = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = NeonOrange)
                        )
                    }
                    Text("Server rules block AI flag unless detectorKey is in the verified engine allowlist.", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.adminSaveExercise(
                            Exercise(
                                name = name.trim(),
                                category = category.trim(),
                                detectorKey = detectorKey.trim(),
                                aiSupported = aiSupported,
                                instructions = "Maintain controlled form through full range of motion.",
                                active = true
                            )
                        )
                        name = ""
                        showAdd = false
                    }
                }) { Text("SAVE", color = NeonOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text("CANCEL", color = SteelMuted) }
            }
        )
    }
}

@Composable
private fun AdminMusicTab(
    viewModel: BeastViewModel,
    tracks: List<MusicTrack>,
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var bpmText by remember { mutableStateOf("132") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            BeastCard {
                Text("ADD HTTPS STREAM / TRACK", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("HTTPS MP3 URL or synth://hiit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bpmText, onValueChange = { bpmText = it.filter { c -> c.isDigit() } }, label = { Text("BPM") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                BeastPrimaryButton(
                    text = "Publish Track",
                    onClick = {
                        if (title.isNotBlank() && url.isNotBlank()) {
                            viewModel.adminSaveTrack(
                                MusicTrack(
                                    title = title.trim(),
                                    artist = artist.ifBlank { "BEAST MODE" },
                                    streamUrl = url.trim(),
                                    bpm = bpmText.toLongOrNull() ?: 128L,
                                    active = true
                                )
                            )
                            title = ""
                            artist = ""
                            url = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        items(tracks, key = { it.id }) { t ->
            BeastCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(t.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text("${t.artist} • ${t.bpm} BPM", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                    }
                    IconButton(onClick = { viewModel.adminDeleteTrack(t.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete track", tint = ElectricRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminNotificationsTab(
    viewModel: BeastViewModel,
    notifications: List<com.example.data.model.NotificationItem>,
) {
    var recipient by remember { mutableStateOf("all") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            BeastCard {
                Text("BROADCAST NOTIFICATION", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("Recipient UID or 'all'") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                BeastPrimaryButton(
                    text = "Send Notification",
                    icon = Icons.Filled.Send,
                    onClick = {
                        if (title.isNotBlank() && body.isNotBlank()) {
                            viewModel.adminBroadcastNotification(recipient.trim(), title.trim(), body.trim(), "announcement")
                            title = ""
                            body = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        items(notifications.take(25), key = { it.id }) { n ->
            BeastCard {
                Text(n.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                Text(n.body, style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                Spacer(Modifier.height(4.dp))
                BeastBadgePill(text = "TO: ${n.recipientUid}", color = NeonOrange)
            }
        }
    }
}

@Composable
private fun AdminConfigTab(
    viewModel: BeastViewModel,
    settings: AppSettings,
) {
    var quote by remember(settings.motivationalQuote) { mutableStateOf(settings.motivationalQuote) }
    var announcement by remember(settings.announcement) { mutableStateOf(settings.announcement) }
    var multiplier by remember(settings.xpMultiplier) { mutableStateOf(settings.xpMultiplier.toString()) }
    var dailyBonus by remember(settings.dailyBonusXp) { mutableStateOf(settings.dailyBonusXp.toString()) }
    var maintenance by remember(settings.maintenanceMode) { mutableStateOf(settings.maintenanceMode) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            BeastCard {
                OutlinedTextField(value = quote, onValueChange = { quote = it }, label = { Text("Motivational Quote") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Banner Announcement") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = multiplier, onValueChange = { multiplier = it }, label = { Text("XP Multiplier (0.5 - 5.0)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = dailyBonus, onValueChange = { dailyBonus = it.filter { c -> c.isDigit() } }, label = { Text("Daily Bonus XP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Maintenance Mode", color = PureWhite, modifier = Modifier.weight(1f))
                    Switch(
                        checked = maintenance,
                        onCheckedChange = { maintenance = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = ElectricRed)
                    )
                }
                Spacer(Modifier.height(12.dp))
                BeastPrimaryButton(
                    text = "Save Global Config",
                    onClick = {
                        viewModel.adminSaveSettings(
                            quote = quote,
                            announcement = announcement,
                            maintenance = maintenance,
                            multiplier = multiplier.toDoubleOrNull() ?: 1.0,
                            dailyBonus = dailyBonus.toLongOrNull() ?: 50L
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
