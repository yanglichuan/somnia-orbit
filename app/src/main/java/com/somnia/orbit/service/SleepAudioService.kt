package com.somnia.orbit.service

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
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.somnia.orbit.MainActivity
import com.somnia.orbit.MainApplication
import com.somnia.orbit.R

private const val LOG_TAG = "SleepAudioService"
private const val CHANNEL_ID = "somnia_playback_channel"
private const val NOTIFICATION_ID = 7001
private const val WAKE_LOCK_TIMEOUT_MS = 4 * 60 * 60 * 1000L

private const val ACTION_UPDATE = "com.somnia.orbit.action.UPDATE_PLAYBACK"
private const val ACTION_TOGGLE = "com.somnia.orbit.action.TOGGLE_PLAYBACK"
private const val ACTION_STOP = "com.somnia.orbit.action.STOP_PLAYBACK"

private const val EXTRA_SCENE_NAME = "extra_scene_name"
private const val EXTRA_REMAINING_SECONDS = "extra_remaining_seconds"
private const val EXTRA_IS_PLAYING = "extra_is_playing"

/**
 * Foreground media-playback service keeping synthesized ambient soundscapes uninterrupted at bedtime.
 */
class SleepAudioService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val container = (application as? MainApplication)?.container
        when (intent?.action) {
            ACTION_TOGGLE -> {
                container?.soundController?.togglePlayPause()
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                container?.soundController?.pause()
                stopForegroundSafely()
                return START_NOT_STICKY
            }
        }

        val sceneName = intent?.getStringExtra(EXTRA_SCENE_NAME) ?: "星穹混音"
        val remainingSeconds = intent?.getIntExtra(EXTRA_REMAINING_SECONDS, -1)?.takeIf { it >= 0 }
        val isPlaying = intent?.getBooleanExtra(EXTRA_IS_PLAYING, true) ?: true

        val notification = buildNotification(sceneName, remainingSeconds, isPlaying)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            if (isPlaying) {
                acquireWakeLock()
            } else {
                releaseWakeLock()
            }
        } catch (exception: Exception) {
            Log.e(LOG_TAG, "Failed starting foreground service safely.", exception)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    private fun buildNotification(
        sceneName: String,
        remainingSeconds: Int?,
        isPlaying: Boolean
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SleepAudioService::class.java).apply { action = ACTION_TOGGLE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, SleepAudioService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timerText = if (remainingSeconds != null) {
            val mins = remainingSeconds / 60
            val secs = remainingSeconds % 60
            " · 定时 ${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
        } else {
            " · 持续伴眠中"
        }

        val toggleLabel = if (isPlaying) "暂停" else "继续"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("星穹助眠 · $sceneName")
            .setContentText((if (isPlaying) "正在播放" else "已暂停") + timerText)
            .setContentIntent(openAppIntent)
            .setOngoing(isPlaying)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, toggleLabel, toggleIntent)
            .addAction(0, "关闭", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "助眠声场播放",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "控制夜间助眠白噪音播放与定时渐弱"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun acquireWakeLock() {
        val existing = wakeLock
        if (existing != null && existing.isHeld) return
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "SomniaOrbit::SleepAudioWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(WAKE_LOCK_TIMEOUT_MS)
        }
    }

    private fun releaseWakeLock() {
        val lock = wakeLock ?: return
        try {
            if (lock.isHeld) {
                lock.release()
            }
        } catch (exception: RuntimeException) {
            Log.w(LOG_TAG, "WakeLock release warning.", exception)
        } finally {
            wakeLock = null
        }
    }

    private fun stopForegroundSafely() {
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        /** Starts or updates the foreground playback notification safely. */
        fun startOrUpdate(
            context: Context,
            sceneName: String,
            remainingSeconds: Int?,
            isPlaying: Boolean
        ) {
            val intent = Intent(context, SleepAudioService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_SCENE_NAME, sceneName)
                putExtra(EXTRA_REMAINING_SECONDS, remainingSeconds ?: -1)
                putExtra(EXTRA_IS_PLAYING, isPlaying)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (exception: IllegalStateException) {
                Log.w(LOG_TAG, "Skipped foreground service start from restricted state.", exception)
            }
        }

        /** Stops the foreground playback service if running. */
        fun stopService(context: Context) {
            try {
                context.stopService(Intent(context, SleepAudioService::class.java))
            } catch (exception: IllegalStateException) {
                Log.w(LOG_TAG, "Skipped stopping service.", exception)
            }
        }
    }
}
