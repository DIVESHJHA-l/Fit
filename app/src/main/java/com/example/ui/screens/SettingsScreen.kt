package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.signOutUser
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.BeastCard
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.viewmodel.BeastViewModel

@Composable
fun SettingsScreen(
    viewModel: BeastViewModel,
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()

    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentPadding = PaddingValues(bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("ACCOUNT & PRIVACY", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = PureWhite)
                    Text("Control your data, visibility, and session", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                }
            }
        }

        item {
            BeastCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                ToggleRow(
                    title = "Public Leaderboard Profile",
                    subtitle = "Show your username, level, and XP on global rankings",
                    checked = profile.publicProfile,
                    testTag = "toggle_public_profile",
                    onCheckedChange = {
                        viewModel.updateProfile(
                            profile.username, it, profile.promoNotifsEnabled, profile.alarmEnabled
                        )
                    }
                )
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    title = "Promotional & Streak Notifications",
                    subtitle = "Receive daily challenges and inactivity nudges",
                    checked = profile.promoNotifsEnabled,
                    testTag = "toggle_promo_notifs",
                    onCheckedChange = {
                        viewModel.updateProfile(
                            profile.username, profile.publicProfile, it, profile.alarmEnabled
                        )
                    }
                )
            }
        }

        item {
            BeastCard(
                modifier = Modifier.padding(horizontal = 16.dp),
                onClick = { showPrivacyPolicy = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().testTag("open_privacy_policy"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Policy, contentDescription = null, tint = NeonOrange)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Privacy Policy & Data Controls", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                        Text("On-device pose detection, private photos, foreground GPS", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable {
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut
                            )
                        }
                        .testTag("logout_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = PureWhite)
                        Spacer(Modifier.width(8.dp))
                        Text("SIGN OUT", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ElectricRed.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { showDeleteConfirm = true }
                        .testTag("delete_account_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = ElectricRed)
                        Spacer(Modifier.width(8.dp))
                        Text("DELETE ACCOUNT & DATA", style = MaterialTheme.typography.labelLarge, color = ElectricRed)
                    }
                }
            }
        }
    }

    if (showPrivacyPolicy) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicy = false },
            containerColor = CharcoalElevated,
            title = { Text("BEAST MODE Privacy Policy", color = PureWhite) },
            text = {
                Text(
                    "• Camera: Frames are analyzed on-device via MediaPipe Pose Landmarker and never uploaded or recorded.\n" +
                        "• Location: GPS is collected only during an active Beast Run foreground session.\n" +
                        "• Progress Photos: Selected through the zero-permission Android Photo Picker and stored strictly in private app storage.\n" +
                        "• Account Data: Stored in Firebase with per-user security rules. You can hide your leaderboard profile or permanently delete your account at any time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyPolicy = false }) { Text("CLOSE", color = NeonOrange) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CharcoalElevated,
            title = { Text("Delete Account Permanently?", color = ElectricRed) },
            text = {
                Text(
                    "This deletes your profile, workout history, runs, personal records, badges, progress photo metadata, and Firebase Auth account. This action cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAccount(onComplete = {
                            signOutUser(credentialManager, scope, onSignedOut)
                        })
                    },
                    modifier = Modifier.testTag("confirm_delete_account")
                ) { Text("DELETE FOREVER", color = ElectricRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("CANCEL", color = SteelMuted) }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SteelMuted)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = NeonOrange),
            modifier = Modifier.testTag(testTag)
        )
    }
}
