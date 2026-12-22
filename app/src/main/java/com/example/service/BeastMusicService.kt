package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.DefaultCatalog
import com.example.data.model.MusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class MusicPlayerState(
    val tracks: List<MusicTrack> = DefaultCatalog.builtInTracks,
    val currentIndex: Int = 0,
    val playing: Boolean = false,
    val volume: Float = 0.85f,
    val statusNote: String = "Ready",
) {
    val currentTrack: MusicTrack? get() = tracks.getOrNull(currentIndex)
}

object MusicController {
    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    fun setTracks(list: List<MusicTrack>) {
        if (list.isEmpty()) return
        _state.update { st ->
            val safeIdx = st.currentIndex.coerceIn(0, list.lastIndex)
            st.copy(tracks = list, currentIndex = safeIdx)
        }
    }

    fun update(transform: (MusicPlayerState) -> MusicPlayerState) {
        _state.update(transform)
    }
}

/**
 * Foreground workout audio service supporting BOTH HTTPS streams (added by Admin)
 * and real-time synthesized BPM rhythm loops via Android AudioTrack.
 */
class BeastMusicService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var synthJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> startCurrentTrack()
            ACTION_PAUSE -> pausePlayback()
            ACTION_NEXT -> {
                MusicController.update { st ->
                    val next = if (st.tracks.isEmpty()) 0 else (st.currentIndex + 1) % st.tracks.size
                    st.copy(currentIndex = next)
                }
                startCurrentTrack()
            }
            ACTION_PREV -> {
                MusicController.update { st ->
                    val prev = if (st.tracks.isEmpty()) 0 else (st.currentIndex - 1 + st.tracks.size) % st.tracks.size
                    st.copy(currentIndex = prev)
                }
                startCurrentTrack()
            }
            ACTION_VOLUME -> {
                val vol = intent.getFloatExtra(EXTRA_VOLUME, 0.85f).coerceIn(0f, 1f)
                MusicController.update { it.copy(volume = vol) }
                mediaPlayer?.setVolume(vol, vol)
            }
            ACTION_STOP -> {
                stopPlayback()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startCurrentTrack() {
        val track = MusicController.state.value.currentTrack ?: return
        stopAudioEngines()
        MusicController.update { it.copy(playing = true, statusNote = "Playing ${track.title}") }
        val notif = buildNotification(track, true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIF_ID, notif)
        }

        if (track.streamUrl.startsWith("https://") || track.streamUrl.startsWith("http://")) {
            startStreamPlayer(track)
        } else {
            startSynthBeat(track.bpm.toInt().coerceIn(60, 190))
        }
    }

    private fun startStreamPlayer(track: MusicTrack) {
        try {
            val vol = MusicController.state.value.volume
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(track.streamUrl)
                setVolume(vol, vol)
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    sendCommand(this@BeastMusicService, ACTION_NEXT)
                }
                setOnErrorListener { _, _, _ ->
                    MusicController.update { it.copy(statusNote = "Stream unavailable — switched to BPM synth") }
                    startSynthBeat(track.bpm.toInt().coerceIn(60, 190))
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            startSynthBeat(track.bpm.toInt().coerceIn(60, 190))
        }
    }

    private fun startSynthBeat(bpm: Int) {
        synthJob = scope.launch {
            val sampleRate = 22050
            val bufSize = AudioTrack.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val samplesPerBeat = (sampleRate * 60.0 / bpm).toInt().coerceAtLeast(2048)
            val beatBuf = ShortArray(samplesPerBeat)
            var beatIdx = 0
            audioTrack.play()
            try {
                while (isActive && MusicController.state.value.playing) {
                    val vol = MusicController.state.value.volume
                    val isDownbeat = beatIdx % 4 == 0
                    val isSnare = beatIdx % 2 == 1
                    for (i in 0 until samplesPerBeat) {
                        val t = i.toDouble() / sampleRate
                        val kickEnv = exp(-t * 16.0)
                        val kickFreq = 52.0 + 95.0 * exp(-t * 28.0)
                        var sample = sin(2.0 * PI * kickFreq * t) * kickEnv * (if (isDownbeat) 0.9 else 0.72)
                        if (isSnare && t < 0.08) {
                            sample += sin(2.0 * PI * 220.0 * t) * exp(-t * 42.0) * 0.25
                        }
                        // subtle driving bass pulse
                        sample += sin(2.0 * PI * 55.0 * t) * 0.14
                        beatBuf[i] = (sample * vol * 26000.0).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    audioTrack.write(beatBuf, 0, samplesPerBeat)
                    beatIdx++
                }
            } finally {
                try { audioTrack.stop() } catch (_: Exception) { }
                audioTrack.release()
            }
        }
    }

    private fun pausePlayback() {
        stopAudioEngines()
        MusicController.update { it.copy(playing = false, statusNote = "Paused") }
        MusicController.state.value.currentTrack?.let { tr ->
            getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, buildNotification(tr, false))
        }
    }

    private fun stopPlayback() {
        stopAudioEngines()
        MusicController.update { it.copy(playing = false, statusNote = "Stopped") }
    }

    private fun stopAudioEngines() {
        synthJob?.cancel()
        synthJob = null
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) { }
        mediaPlayer = null
    }

    private fun buildNotification(track: MusicTrack, playing: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val prevPi = actionPi(ACTION_PREV, 1)
        val togglePi = actionPi(if (playing) ACTION_PAUSE else ACTION_PLAY, 2)
        val nextPi = actionPi(ACTION_NEXT, 3)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(track.title)
            .setContentText("${track.artist} • ${track.bpm} BPM")
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_media_previous, "Prev", prevPi)
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "Pause" else "Play",
                togglePi
            )
            .addAction(android.R.drawable.ic_media_next, "Next", nextPi)
            .build()
    }

    private fun actionPi(action: String, reqCode: Int): PendingIntent =
        PendingIntent.getService(
            this, reqCode, Intent(this, BeastMusicService::class.java).apply { this.action = action },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID, "BEAST MODE Workout Music", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
    }

    override fun onDestroy() {
        stopAudioEngines()
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "beast_music_channel"
        const val NOTIF_ID = 4201
        const val ACTION_PLAY = "com.example.action.MUSIC_PLAY"
        const val ACTION_PAUSE = "com.example.action.MUSIC_PAUSE"
        const val ACTION_NEXT = "com.example.action.MUSIC_NEXT"
        const val ACTION_PREV = "com.example.action.MUSIC_PREV"
        const val ACTION_VOLUME = "com.example.action.MUSIC_VOLUME"
        const val ACTION_STOP = "com.example.action.MUSIC_STOP"
        const val EXTRA_VOLUME = "extra_volume"

        fun sendCommand(context: Context, action: String, volume: Float? = null) {
            val intent = Intent(context, BeastMusicService::class.java).apply {
                this.action = action
                if (volume != null) putExtra(EXTRA_VOLUME, volume)
            }
            if (action == ACTION_PLAY && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
