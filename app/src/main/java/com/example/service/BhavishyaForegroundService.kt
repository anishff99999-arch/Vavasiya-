package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android 16-compatible Foreground Service managing background assistant presence
 * and MediaSession controls for the Auto Song Player.
 */
class BhavishyaForegroundService : Service() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels(this)
        mediaSession = MediaSession(this, "BhavishyaMediaSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    _isPlaying.value = true
                    updatePlaybackState(true)
                    updateNotification("Playing: ${_currentTrackTitle.value}")
                }

                override fun onPause() {
                    _isPlaying.value = false
                    updatePlaybackState(false)
                    updateNotification("Paused: ${_currentTrackTitle.value}")
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                _isRunning.value = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_TRACK -> {
                val title = intent.getStringExtra(EXTRA_TRACK_TITLE).orEmpty()
                val playing = intent.getBooleanExtra(EXTRA_PLAYING, false)
                if (title.isNotBlank()) _currentTrackTitle.value = title
                _isPlaying.value = playing
                updatePlaybackState(playing)
            }
        }

        val notif = buildNotification(
            if (_isPlaying.value) "Playing: ${_currentTrackTitle.value}"
            else "Bhavishya AI ready in background"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notif)
        }
        _isRunning.value = true
        return START_STICKY
    }

    private fun updatePlaybackState(playing: Boolean) {
        val state = if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        mediaSession?.setPlaybackState(
            PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT)
                .setState(state, 0L, if (playing) 1f else 0f)
                .build()
        )
    }

    private fun updateNotification(contentText: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(contentText))
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, BhavishyaForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ASSISTANT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Bhavishya AI Super Assistant")
            .setContentText(contentText)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "Open", openIntent)
            .addAction(0, "Stop", stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        _isRunning.value = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ASSISTANT = "bhavishya_assistant_channel"
        const val CHANNEL_SECURITY = "bhavishya_security_channel"
        const val CHANNEL_PAYMENTS = "bhavishya_payments_channel"
        private const val NOTIFICATION_ID = 2001

        const val ACTION_START = "com.example.action.START_ASSISTANT"
        const val ACTION_STOP = "com.example.action.STOP_ASSISTANT"
        const val ACTION_UPDATE_TRACK = "com.example.action.UPDATE_TRACK"
        const val EXTRA_TRACK_TITLE = "extra_track_title"
        const val EXTRA_PLAYING = "extra_playing"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _isPlaying = MutableStateFlow(false)
        val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

        private val _currentTrackTitle = MutableStateFlow("Ready for Music")
        val currentTrackTitle: StateFlow<String> = _currentTrackTitle.asStateFlow()

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ASSISTANT,
                    context.getString(R.string.channel_assistant_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply { description = context.getString(R.string.channel_assistant_desc) }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_SECURITY,
                    context.getString(R.string.channel_security_name),
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply { description = context.getString(R.string.channel_security_desc) }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_PAYMENTS,
                    context.getString(R.string.channel_payments_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply { description = context.getString(R.string.channel_payments_desc) }
            )
        }

        fun start(context: Context) {
            ensureChannels(context)
            val intent = Intent(context, BhavishyaForegroundService::class.java).apply { action = ACTION_START }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, BhavishyaForegroundService::class.java).apply { action = ACTION_STOP }
                )
            }
        }

        fun updateTrack(context: Context, title: String, playing: Boolean) {
            _currentTrackTitle.value = title
            _isPlaying.value = playing
            if (_isRunning.value) {
                runCatching {
                    context.startService(
                        Intent(context, BhavishyaForegroundService::class.java).apply {
                            action = ACTION_UPDATE_TRACK
                            putExtra(EXTRA_TRACK_TITLE, title)
                            putExtra(EXTRA_PLAYING, playing)
                        }
                    )
                }
            }
        }

        fun postAlertNotification(context: Context, channelId: String, title: String, body: String, id: Int) {
            ensureChannels(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val openIntent = PendingIntent.getActivity(
                context,
                id,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .build()
            runCatching { nm.notify(id, notif) }
        }
    }
}
