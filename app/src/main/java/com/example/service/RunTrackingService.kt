package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.engine.run.GpsFilter
import com.example.engine.run.GpsRejectReason
import com.example.engine.run.TrackPoint
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class RunPhase { IDLE, RUNNING, PAUSED, FINISHED }

data class LiveRunState(
    val phase: RunPhase = RunPhase.IDLE,
    val distanceMeters: Double = 0.0,
    val durationSec: Long = 0L,
    val currentSpeedMps: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val avgPaceSecPerKm: Double = 0.0,
    val currentPaceSecPerKm: Double = 0.0,
    val gpsAccuracyM: Float = 0f,
    val calories: Double = 0.0,
    val filteredJumps: Int = 0,
    val points: List<TrackPoint> = emptyList(),
    val gpsStatusText: String = "Waiting for GPS lock...",
)

object RunSessionHolder {
    private val _state = MutableStateFlow(LiveRunState())
    val state: StateFlow<LiveRunState> = _state.asStateFlow()

    fun update(transform: (LiveRunState) -> LiveRunState) {
        _state.update(transform)
    }

    fun reset() {
        _state.value = LiveRunState()
    }
}

class RunTrackingService : Service() {

    private lateinit var fusedClient: FusedLocationProviderClient
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null
    private var lastAcceptedPoint: TrackPoint? = null

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            if (RunSessionHolder.state.value.phase != RunPhase.RUNNING) return
            for (loc in result.locations) {
                val candidate = TrackPoint(
                    lat = loc.latitude,
                    lng = loc.longitude,
                    accuracyM = loc.accuracy,
                    timestampMs = System.currentTimeMillis(),
                    speedMps = if (loc.hasSpeed()) loc.speed else 0f
                )
                val (reason, deltaDist) = GpsFilter.evaluatePoint(lastAcceptedPoint, candidate)
                when (reason) {
                    GpsRejectReason.ACCEPTED -> {
                        lastAcceptedPoint = candidate
                        RunSessionHolder.update { st ->
                            val newDist = st.distanceMeters + deltaDist
                            val spd = candidate.speedMps.toDouble().coerceIn(0.0, 14.0)
                            val curPace = if (spd > 0.5) (1000.0 / spd).coerceIn(0.0, 3600.0) else 0.0
                            st.copy(
                                distanceMeters = newDist,
                                currentSpeedMps = spd,
                                maxSpeedMps = maxOf(st.maxSpeedMps, spd),
                                currentPaceSecPerKm = curPace,
                                avgPaceSecPerKm = GpsFilter.paceSecPerKm(newDist, st.durationSec),
                                gpsAccuracyM = candidate.accuracyM,
                                calories = GpsFilter.estimateCalories(newDist),
                                points = st.points + candidate,
                                gpsStatusText = "GPS Locked (±${candidate.accuracyM.toInt()}m)"
                            )
                        }
                        updateNotification()
                    }
                    GpsRejectReason.TELEPORT_JUMP -> {
                        RunSessionHolder.update { st ->
                            st.copy(
                                filteredJumps = st.filteredJumps + 1,
                                gpsAccuracyM = candidate.accuracyM,
                                gpsStatusText = "Filtered GPS jump"
                            )
                        }
                    }
                    GpsRejectReason.POOR_ACCURACY -> {
                        RunSessionHolder.update { st ->
                            st.copy(
                                gpsAccuracyM = candidate.accuracyM,
                                gpsStatusText = "Low GPS accuracy (±${candidate.accuracyM.toInt()}m)"
                            )
                        }
                    }
                    GpsRejectReason.MICRO_JITTER -> {
                        RunSessionHolder.update { it.copy(gpsAccuracyM = candidate.accuracyM) }
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_PAUSE -> pauseTracking()
            ACTION_RESUME -> resumeTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_NOT_STICKY
    }

    private fun startTracking() {
        if (!hasLocationPermission()) {
            RunSessionHolder.update { it.copy(gpsStatusText = "Location permission required") }
            stopSelf()
            return
        }
        lastAcceptedPoint = null
        RunSessionHolder.update { LiveRunState(phase = RunPhase.RUNNING, gpsStatusText = "Acquiring GPS signal...") }
        startForegroundWithNotification()
        requestLocationUpdates()
        startTimer()
    }

    private fun pauseTracking() {
        RunSessionHolder.update { it.copy(phase = RunPhase.PAUSED, gpsStatusText = "Run paused") }
        timerJob?.cancel()
        updateNotification()
    }

    private fun resumeTracking() {
        RunSessionHolder.update { it.copy(phase = RunPhase.RUNNING, gpsStatusText = "Tracking active") }
        lastAcceptedPoint = null // avoid calculating jump across paused interval
        startTimer()
        updateNotification()
    }

    private fun stopTracking() {
        timerJob?.cancel()
        try {
            fusedClient.removeLocationUpdates(locationCallback)
        } catch (_: Exception) { }
        RunSessionHolder.update { it.copy(phase = RunPhase.FINISHED) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (RunSessionHolder.state.value.phase == RunPhase.RUNNING) {
                delay(1000L)
                RunSessionHolder.update { st ->
                    val nextDur = st.durationSec + 1L
                    st.copy(
                        durationSec = nextDur,
                        avgPaceSecPerKm = GpsFilter.paceSecPerKm(st.distanceMeters, nextDur)
                    )
                }
                if (RunSessionHolder.state.value.durationSec % 5L == 0L) updateNotification()
            }
        }
    }

    private fun requestLocationUpdates() {
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
            .setMinUpdateIntervalMillis(1000L)
            .setMinUpdateDistanceMeters(1f)
            .build()
        try {
            fusedClient.requestLocationUpdates(req, locationCallback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            RunSessionHolder.update { it.copy(gpsStatusText = "Location permission denied") }
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun startForegroundWithNotification() {
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val st = RunSessionHolder.state.value
        val km = "%.2f km".format(st.distanceMeters / 1000.0)
        val dur = GpsFilter.formatDuration(st.durationSec)
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val status = if (st.phase == RunPhase.PAUSED) "Paused" else "Active"
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("BEAST RUN • $status")
            .setContentText("$km  •  $dur  •  Pace ${GpsFilter.formatPace(st.avgPaceSecPerKm)}/km")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID, "Beast Run GPS Tracking", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "beast_run_tracking"
        const val NOTIF_ID = 4101
        const val ACTION_START = "com.example.action.RUN_START"
        const val ACTION_PAUSE = "com.example.action.RUN_PAUSE"
        const val ACTION_RESUME = "com.example.action.RUN_RESUME"
        const val ACTION_STOP = "com.example.action.RUN_STOP"

        fun sendCommand(context: Context, action: String) {
            val intent = Intent(context, RunTrackingService::class.java).apply { this.action = action }
            if (action == ACTION_START && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
