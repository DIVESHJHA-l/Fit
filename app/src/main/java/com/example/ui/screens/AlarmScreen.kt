package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.AlarmScheduler
import com.example.alarm.BeastAlarmReceiver
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastGlassCard
import com.example.ui.components.BeastPrimaryButton
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.BeastViewModel

private val alarmSounds = listOf("Default Alarm", "Iron Siren", "Beast Pulse", "Dawn Horn")

@Composable
fun AlarmScreen(
    viewModel: BeastViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val savedEnabled by viewModel.alarmEnabled.collectAsStateWithLifecycle()
    val savedHour by viewModel.alarmHour.collectAsStateWithLifecycle()
    val savedMinute by viewModel.alarmMinute.collectAsStateWithLifecycle()
    val savedSound by viewModel.alarmSound.collectAsStateWithLifecycle()
    val savedMessage by viewModel.alarmMessage.collectAsStateWithLifecycle()

    var enabled by remember(savedEnabled) { mutableStateOf(savedEnabled) }
    var hour by remember(savedHour) { mutableIntStateOf(savedHour) }
    var minute by remember(savedMinute) { mutableIntStateOf(savedMinute) }
    var sound by remember(savedSound) { mutableStateOf(savedSound) }
    var message by remember(savedMessage) { mutableStateOf(savedMessage) }

    val exactAllowed = remember(enabled) { AlarmScheduler.canScheduleExact(context) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasNotifPermission = granted
    }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("alarm_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("4 AM DISCIPLINE ALARM", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black), color = PureWhite)
                    Text("Optional daily wake-up call with snooze & dismiss", style = MaterialTheme.typography.bodySmall, color = SteelMuted)
                }
            }
        }

        item {
            BeastGlassCard(
                accentGlow = if (enabled) ElectricRed.copy(alpha = 0.5f) else CharcoalBorder,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Alarm, contentDescription = null, tint = if (enabled) ElectricRed else SteelMuted, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        BeastBadgePill(text = if (enabled) "ARMED" else "OFF", color = if (enabled) SuccessGreen else SteelMuted)
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            if (it && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = NeonOrange),
                        modifier = Modifier.testTag("alarm_enable_switch")
                    )
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeStepper(label = "HOUR", value = "%02d".format(hour), onDec = { hour = (hour + 23) % 24 }, onInc = { hour = (hour + 1) % 24 })
                    Text(":", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black), color = NeonOrange, modifier = Modifier.padding(horizontal = 10.dp))
                    TimeStepper(label = "MIN", value = "%02d".format(minute), onDec = { minute = (minute + 55) % 60 }, onInc = { minute = (minute + 5) % 60 })
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAllowed) {
            item {
                BeastCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    borderColor = NeonOrange.copy(alpha = 0.5f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = NeonOrange)
                        Spacer(Modifier.width(10.dp))
                        Text("Exact alarm permission is off. Inexact fallback is used unless enabled.", style = MaterialTheme.typography.bodySmall, color = PureWhite, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("ALLOW EXACT ALARMS", color = NeonOrange)
                    }
                }
            }
        }

        item {
            BeastCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("ALARM SOUND", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = PureWhite)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    alarmSounds.take(2).forEach { s ->
                        SoundChip(s, sound == s, Modifier.weight(1f)) { sound = s }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    alarmSounds.drop(2).forEach { s ->
                        SoundChip(s, sound == s, Modifier.weight(1f)) { sound = s }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(200) },
                    label = { Text("Motivational Wake-up Message") },
                    modifier = Modifier.fillMaxWidth().testTag("alarm_message_input")
                )
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BeastPrimaryButton(
                    text = if (enabled) "Save & Schedule %02d:%02d".format(hour, minute) else "Save (Alarm Off)",
                    onClick = {
                        viewModel.saveAlarm(enabled, hour, minute, sound, message)
                        if (enabled) {
                            AlarmScheduler.scheduleDailyAlarm(context, hour, minute, message)
                            AlarmScheduler.scheduleInactivityReminder(context, 24L)
                        } else {
                            AlarmScheduler.cancelDailyAlarm(context)
                        }
                    },
                    testTag = "save_alarm_button",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val testIntent = Intent(context, BeastAlarmReceiver::class.java).apply {
                            action = AlarmScheduler.ACTION_ALARM_FIRE
                            putExtra(AlarmScheduler.EXTRA_MESSAGE, message)
                        }
                        context.sendBroadcast(testIntent)
                        viewModel.showMessage("Alarm preview notification sent.")
                    },
                    border = BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("preview_alarm_button")
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = NeonOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("TEST ALARM NOTIFICATION (SNOOZE / DISMISS)", color = PureWhite, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun TimeStepper(
    label: String,
    value: String,
    onDec: () -> Unit,
    onInc: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SteelMuted)
        IconButton(onClick = onInc, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Add, contentDescription = "Increase $label", tint = NeonOrange)
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = CharcoalElevated,
            border = BorderStroke(1.dp, CharcoalBorder)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
                color = PureWhite,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
        IconButton(onClick = onDec, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Filled.Remove, contentDescription = "Decrease $label", tint = NeonOrange)
        }
    }
}

@Composable
private fun SoundChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) NeonOrange.copy(alpha = 0.2f) else CharcoalElevated,
        border = BorderStroke(1.dp, if (selected) NeonOrange else CharcoalBorder),
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = if (selected) NeonOrange else SteelMuted)
        }
    }
}
