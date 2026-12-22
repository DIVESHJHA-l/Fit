package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Achievement
import com.example.data.model.LevelProgression
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastGlassCard
import com.example.ui.components.BeastMetricTile
import com.example.ui.components.XpProgressBar
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.BeastViewModel

@Composable
fun ProfileScreen(
    viewModel: BeastViewModel,
    onOpenReports: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenAlarm: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val achievementsState by viewModel.achievementsState.collectAsStateWithLifecycle()
    val notifsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val isAdminVerified by viewModel.isAdminVerified.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile(username = "Athlete")
    val achievements = (achievementsState as? UiState.Success)?.data ?: emptyList<Achievement>()
    val unreadNotifs = (notifsState as? UiState.Success)?.data?.count { !it.read } ?: 0

    val tier = LevelProgression.tierForXp(profile.totalXp)
    val progress = LevelProgression.progressFraction(profile.totalXp)
    val nextXp = LevelProgression.nextTierXp(profile.totalXp)

    var showEditName by remember { mutableStateOf(false) }
    var nameDraft by remember(profile.username) { mutableStateOf(profile.username) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BeastGlassCard(accentGlow = NeonOrange.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(NeonOrange, ElectricRed)))
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(CharcoalElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = profile.photoUrl,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = "Default avatar",
                                tint = PureWhite,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.username.uppercase(),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = {
                                    nameDraft = profile.username
                                    showEditName = true
                                },
                                modifier = Modifier.testTag("edit_username_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit username", tint = NeonOrange, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (profile.email.isNotBlank()) {
                            Text(
                                text = profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = SteelMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BeastBadgePill(text = "${tier.name} • ${tier.badgeTag}", color = NeonOrange)
                            if (isAdminVerified) {
                                BeastBadgePill(text = "ADMIN", color = ElectricRed)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${profile.totalXp} XP", style = MaterialTheme.typography.labelLarge, color = NeonOrange)
                    Text("NEXT: $nextXp XP", style = MaterialTheme.typography.labelMedium, color = SteelMuted)
                }
                Spacer(Modifier.height(6.dp))
                XpProgressBar(progress = progress, height = 10.dp)
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BeastMetricTile(
                    label = "Streak",
                    value = "${profile.streakDays}d",
                    accent = NeonOrange,
                    icon = Icons.Filled.LocalFireDepartment,
                    modifier = Modifier.weight(1f)
                )
                BeastMetricTile(
                    label = "Workouts",
                    value = "${profile.totalWorkouts}",
                    accent = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
                BeastMetricTile(
                    label = "Run km",
                    value = "%.1f".format(profile.totalRunDistanceM / 1000.0),
                    accent = ElectricRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text(
                text = "TRAINING SUITE",
                style = MaterialTheme.typography.labelLarge,
                color = SteelMuted,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        item {
            BeastCard(contentPadding = PaddingValues(0.dp)) {
                ProfileMenuRow(
                    icon = Icons.Filled.BarChart,
                    title = "Progress Reports & Photos",
                    subtitle = "Analytics charts & private photo journal",
                    accent = NeonOrange,
                    testTag = "menu_reports",
                    onClick = onOpenReports
                )
                MenuDivider()
                ProfileMenuRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = "AI Fitness Coach",
                    subtitle = "Real-time coaching powered by your stats",
                    accent = ElectricRed,
                    testTag = "menu_ai_coach",
                    onClick = onOpenAiCoach
                )
                MenuDivider()
                ProfileMenuRow(
                    icon = Icons.Filled.EmojiEvents,
                    title = "Challenges & Badges",
                    subtitle = "${achievements.size} achievement(s) unlocked",
                    accent = Color(0xFFFFD600),
                    testTag = "menu_challenges",
                    onClick = onOpenChallenges
                )
                MenuDivider()
                ProfileMenuRow(
                    icon = Icons.Filled.MusicNote,
                    title = "Workout Music Player",
                    subtitle = "Offline BPM audio engine & HTTPS streams",
                    accent = NeonOrange,
                    testTag = "menu_music",
                    onClick = onOpenMusic
                )
                MenuDivider()
                ProfileMenuRow(
                    icon = Icons.Filled.Alarm,
                    title = "4 AM Discipline Alarm",
                    subtitle = if (profile.alarmEnabled) "Armed • Daily wake-up call" else "Off • Tap to configure",
                    accent = ElectricRed,
                    testTag = "menu_alarm",
                    onClick = onOpenAlarm
                )
                MenuDivider()
                ProfileMenuRow(
                    icon = Icons.Filled.Notifications,
                    title = "Notifications",
                    subtitle = if (unreadNotifs > 0) "$unreadNotifs unread message(s)" else "All caught up",
                    accent = SuccessGreen,
                    badgeCount = unreadNotifs,
                    testTag = "menu_notifications",
                    onClick = onOpenNotifications
                )
                MenuDivider()
                ProfileMenuRow(
                    icon = Icons.Filled.Settings,
                    title = "Account & Privacy Settings",
                    subtitle = "Visibility, policies, logout & deletion",
                    accent = SteelMuted,
                    testTag = "menu_settings",
                    onClick = onOpenSettings
                )
            }
        }

        if (isAdminVerified) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElectricRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricRed.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAdmin() }
                        .testTag("menu_admin_center")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricRed.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = ElectricRed)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("ADMIN CONTROL CENTER", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = PureWhite)
                            Text("Server-verified access • Users, Catalog, Config", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ElectricRed)
                    }
                }
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            containerColor = CharcoalElevated,
            title = { Text("Update Username", color = PureWhite) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it.take(40) },
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("username_edit_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.updateProfile(
                            username = nameDraft,
                            publicProfile = profile.publicProfile,
                            promoNotifs = profile.promoNotifsEnabled,
                            alarmOn = profile.alarmEnabled
                        )
                        showEditName = false
                    },
                    modifier = Modifier.testTag("save_username_button")
                ) {
                    Text("SAVE", color = NeonOrange)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text("CANCEL", color = SteelMuted) }
            }
        )
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    badgeCount: Int = 0,
    testTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.14f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SteelMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (badgeCount > 0) {
            BeastBadgePill(text = "$badgeCount", color = ElectricRed, modifier = Modifier.padding(end = 6.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SteelMuted)
    }
}

@Composable
private fun MenuDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(0.75.dp)
            .background(CharcoalBorder)
    )
}
