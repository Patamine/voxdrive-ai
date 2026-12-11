package com.voxdrive.app.voice

import android.app.Notification
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.voxdrive.app.MainActivity
import com.voxdrive.app.VoxApplication
import com.voxdrive.app.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Service au premier plan : maintient l'écoute lorsque Android l'autorise
 * (type microphone), affiche la notification permanente avec activation
 * immédiate et arrêt vocal. Il respecte strictement les indicateurs du
 * microphone et ne s'exécute jamais en contournant les restrictions.
 */
@AndroidEntryPoint
class VoxVoiceService : LifecycleService() {

    @Inject
    lateinit var orchestrator: VoiceOrchestrator

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()
        orchestrator.start(lifecycleScope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_LISTEN -> orchestrator.startListening()
            ACTION_STOP -> {
                orchestrator.stopEverything()
                stopSelf()
            }
            else -> Unit
        }
        return START_STICKY
    }

    private fun startForegroundCompat() {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val listen = PendingIntent.getService(
            this,
            1,
            Intent(this, VoxVoiceService::class.java).setAction(ACTION_LISTEN),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this,
            2,
            Intent(this, VoxVoiceService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification: Notification = NotificationCompat.Builder(this, VoxApplication.CHANNEL_ASSISTANT)
            .setContentTitle(getString(R.string.notif_assistant_title))
            .setContentText(getString(R.string.notif_assistant_text))
            .setSmallIcon(R.drawable.ic_vox_foreground)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.notif_action_listen), listen)
            .addAction(0, getString(R.string.notif_action_stop), stop)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val NOTIFICATION_ID = 42
        const val ACTION_LISTEN = "com.voxdrive.app.action.LISTEN"
        const val ACTION_STOP = "com.voxdrive.app.action.STOP"
    }
}
