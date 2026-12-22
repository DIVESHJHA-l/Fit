package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.run.GpsFilter
import com.example.service.RunPhase
import com.example.service.RunSessionHolder
import com.example.service.RunTrackingService
import com.example.ui.components.BeastBadgePill
import com.example.ui.components.BeastCard
import com.example.ui.components.BeastGlassCard
import com.example.ui.components.BeastMetricTile
import com.example.ui.components.BeastPrimaryButton
import com.example.ui.components.RouteMapCanvas
import com.example.ui.theme.ElectricRed
import com.example.ui.theme.NeonOrange
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SteelLight
import com.example.ui.theme.SteelMuted
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.BeastViewModel

@Composable
fun RunTrackerScreen(
    viewModel: BeastViewModel,
    onOpenHistory: () -> Unit,
) {
    val context = LocalContext.current
    val runState by RunSessionHolder.state.collectAsStateWithLifecycle()
    val pendingOffline by viewModel.pendingRunsCount.collectAsStateWithLifecycle()

    var locationDenied by remember { mutableStateOf(false) }

    val locPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            locationDenied = false
            RunTrackingService.sendCommand(context, RunTrackingService.ACTION_START)
        } else {
            locationDenied = true
        }
    }

    fun startRunWithPermissionCheck() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            locationDenied = false
            RunTrackingService.sendCommand(context, RunTrackingService.ACTION_START)
        } else {
            locPermLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(ObsidianBlack),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("GPS TRACKER", style = MaterialTheme.typography.labelSmall, color = ElectricRed)
                    Text("BEAST RUN", style = MaterialTheme.typography.displayMedium, color = PureWhite)
                }
                IconButton(onClick = onOpenHistory, modifier = Modifier.testTag("open_run_history_button")) {
                    Icon(Icons.Filled.History, contentDescription = "Running history", tint = PureWhite)
                }
            }
        }

        if (pendingOffline > 0) {
            item {
                BeastCard(
                    onClick = { viewModel.syncPendingRuns() },
                    borderColor = WarningAmber.copy(alpha = 0.6f),
                    backgroundColor = WarningAmber.copy(alpha = 0.12f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = WarningAmber)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "$pendingOffline offline run(s) waiting to sync. Tap to retry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarningAmber
                        )
                    }
                }
            }
        }

        if (locationDenied) {
            item {
                BeastCard(borderColor = ElectricRed, backgroundColor = ElectricRed.copy(alpha = 0.12f)) {
                    Text(
                        "Location permission denied. Beast Run tracks real GPS coordinates only during an active run session.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricRed
                    )
                }
            }
        }

        // Visual banner when idle
        if (runState.phase == RunPhase.IDLE) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_run_banner_1797953410409),
                        contentDescription = "Beast Run night route",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(ObsidianBlack.copy(alpha = 0.1f), ObsidianBlack.copy(alpha = 0.85f)))
                        )
                    )
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
                    ) {
                        BeastBadgePill("FOREGROUND GPS • ANTI-DRIFT", SuccessGreen)
                        Spacer(Modifier.height(6.dp))
                        Text("NO FAKE DISTANCE. REAL STRIDES ONLY.", style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    }
                }
            }
        }

        // Interactive vector route map
        item {
            val mapCoords = runState.points.map { it.lat to it.lng }
            RouteMapCanvas(
                points = mapCoords,
                isLive = runState.phase == RunPhase.RUNNING,
                modifier = Modifier.fillMaxWidth().height(230.dp)
            )
        }

        // GPS accuracy pill row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.MyLocation,
                        contentDescription = null,
                        tint = when {
                            runState.gpsAccuracyM in 1f..20f -> SuccessGreen
                            runState.gpsAccuracyM > 20f -> WarningAmber
                            else -> SteelMuted
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(runState.gpsStatusText, style = MaterialTheme.typography.labelSmall, color = SteelLight)
                }
                if (runState.filteredJumps > 0) {
                    BeastBadgePill("${runState.filteredJumps} Jumps Filtered", WarningAmber)
                }
            }
        }

        // Big Distance & Duration card
        item {
            BeastGlassCard(accentGlow = ElectricRed.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DISTANCE", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                        Text(
                            text = "%.2f km".format(runState.distanceMeters / 1000.0),
                            style = MaterialTheme.typography.displayMedium,
                            color = PureWhite
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("DURATION", style = MaterialTheme.typography.labelSmall, color = SteelMuted)
                        Text(
                            text = GpsFilter.formatDuration(runState.durationSec),
                            style = MaterialTheme.typography.headlineLarge,
                            color = NeonOrange
                        )
                    }
                }
            }
        }

        // Telemetry tiles
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile("Avg Pace", "${GpsFilter.formatPace(runState.avgPaceSecPerKm)}/km", NeonOrange, Modifier.weight(1f))
                BeastMetricTile("Cur Pace", "${GpsFilter.formatPace(runState.currentPaceSecPerKm)}/km", ElectricRed, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BeastMetricTile("Speed", "%.1f km/h".format(runState.currentSpeedMps * 3.6), SuccessGreen, Modifier.weight(1f))
                BeastMetricTile("Calories", "${runState.calories.toInt()} kcal", NeonOrange, Modifier.weight(1f))
            }
        }

        // Controls
        item {
            Spacer(Modifier.height(4.dp))
            when (runState.phase) {
                RunPhase.IDLE, RunPhase.FINISHED -> {
                    BeastPrimaryButton(
                        text = "Start Beast Run",
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        onClick = { startRunWithPermissionCheck() },
                        testTag = "start_run_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                RunPhase.RUNNING -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { RunTrackingService.sendCommand(context, RunTrackingService.ACTION_PAUSE) },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null, tint = PureWhite)
                            Spacer(Modifier.width(6.dp))
                            Text("PAUSE", color = PureWhite, style = MaterialTheme.typography.labelLarge)
                        }
                        BeastPrimaryButton(
                            text = "Finish Run",
                            icon = Icons.Filled.Stop,
                            onClick = {
                                val st = runState
                                RunTrackingService.sendCommand(context, RunTrackingService.ACTION_STOP)
                                if (st.durationSec >= 1L) {
                                    viewModel.saveRunSession(
                                        distanceMeters = st.distanceMeters,
                                        durationSec = st.durationSec,
                                        avgPaceSecPerKm = st.avgPaceSecPerKm,
                                        maxSpeedMps = st.maxSpeedMps,
                                        calories = st.calories,
                                        routeEncoded = GpsFilter.encodeRoute(st.points),
                                        pointCount = st.points.size,
                                        filteredJumps = st.filteredJumps
                                    )
                                }
                            },
                            testTag = "finish_run_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                RunPhase.PAUSED -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BeastPrimaryButton(
                            text = "Resume",
                            icon = Icons.Filled.PlayArrow,
                            onClick = { RunTrackingService.sendCommand(context, RunTrackingService.ACTION_RESUME) },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val st = runState
                                RunTrackingService.sendCommand(context, RunTrackingService.ACTION_STOP)
                                if (st.durationSec >= 1L) {
                                    viewModel.saveRunSession(
                                        distanceMeters = st.distanceMeters,
                                        durationSec = st.durationSec,
                                        avgPaceSecPerKm = st.avgPaceSecPerKm,
                                        maxSpeedMps = st.maxSpeedMps,
                                        calories = st.calories,
                                        routeEncoded = GpsFilter.encodeRoute(st.points),
                                        pointCount = st.points.size,
                                        filteredJumps = st.filteredJumps
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f).height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, tint = ElectricRed)
                            Spacer(Modifier.width(6.dp))
                            Text("FINISH", color = ElectricRed, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
