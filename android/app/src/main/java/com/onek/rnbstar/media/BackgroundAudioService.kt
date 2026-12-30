package com.onek.rnbstar.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.onek.rnbstar.MainActivity
import com.onek.rnbstar.R

class BackgroundAudioService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                RnBStarPlayerController.stopPlayback(applicationContext)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                RnBStarPlayerController.previous(applicationContext)
            }
            ACTION_PLAY_PAUSE -> {
                RnBStarPlayerController.togglePlayPause(applicationContext)
            }
            ACTION_NEXT -> {
                RnBStarPlayerController.next(applicationContext)
            }
        }

        val playback = RnBStarPlayerController.state.value
        val title = intent?.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }
            ?: playback.currentTrack?.title
            ?: "RnBStar"
        val artist = intent?.getStringExtra(EXTRA_ARTIST)?.takeIf { it.isNotBlank() }
            ?: playback.currentTrack?.artistName
            ?: ""
        val isPlaying = if (intent?.hasExtra(EXTRA_IS_PLAYING) == true) {
            intent.getBooleanExtra(EXTRA_IS_PLAYING, playback.isPlaying)
        } else {
            playback.isPlaying
        }

        val notification = buildNotification(title, artist, isPlaying)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        return START_STICKY
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, BackgroundAudioService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(title: String, artist: String, isPlaying: Boolean): Notification {
        ensureChannel()

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = if (artist.isNotBlank()) {
            "$artist • ${if (isPlaying) "Playing" else "Paused"}"
        } else {
            if (isPlaying) "Playing on RnBStar" else "Paused • Tap to resume"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setOngoing(isPlaying)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)
            .addAction(0, "Prev", servicePendingIntent(ACTION_PREV, 10))
            .addAction(
                0,
                if (isPlaying) "Pause" else "Play",
                servicePendingIntent(ACTION_PLAY_PAUSE, 11)
            )
            .addAction(0, "Next", servicePendingIntent(ACTION_NEXT, 12))
            .addAction(0, "Stop", servicePendingIntent(ACTION_STOP, 13))
            .build()
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "RnBStar Audio Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls and background playback for RnBStar music"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "rnbstar_audio_playback"
        private const val NOTIFICATION_ID = 2001
        private const val ACTION_PREV = "com.onek.rnbstar.ACTION_PREV"
        private const val ACTION_PLAY_PAUSE = "com.onek.rnbstar.ACTION_PLAY_PAUSE"
        private const val ACTION_NEXT = "com.onek.rnbstar.ACTION_NEXT"
        private const val ACTION_STOP = "com.onek.rnbstar.ACTION_STOP"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_ARTIST = "extra_artist"
        private const val EXTRA_IS_PLAYING = "extra_is_playing"

        fun startOrUpdate(context: Context, title: String, artist: String, isPlaying: Boolean) {
            val intent = Intent(context, BackgroundAudioService::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_ARTIST, artist)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, BackgroundAudioService::class.java))
            }
        }
    }
}
