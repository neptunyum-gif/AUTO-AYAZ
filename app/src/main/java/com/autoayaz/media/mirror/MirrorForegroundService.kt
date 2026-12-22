package com.autoayaz.media.mirror

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.autoayaz.media.AutoAyazApp
import com.autoayaz.media.R

/**
 * Kullanıcı Android sistem ekran yakalama onayını verdikten sonra
 * MediaProjection oturumunu ön planda tutan servis.
 */
class MirrorForegroundService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                (application as AutoAyazApp).container.setMirrorActive(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }

            else -> {
                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                (application as AutoAyazApp).container.setMirrorActive(true)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        (application as AutoAyazApp).container.setMirrorActive(false)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, AutoAyazApp.CHANNEL_MIRROR)
            .setSmallIcon(R.drawable.ic_auto_ayaz_launcher)
            .setContentTitle("AUTO-AYAZ Ekran Yansıtma")
            .setContentText("Ekran paylaşım oturumu etkin")
            .setOngoing(true)
            .build()

    companion object {
        private const val NOTIFICATION_ID = 2042
        const val ACTION_START = "com.autoayaz.media.mirror.START"
        const val ACTION_STOP = "com.autoayaz.media.mirror.STOP"

        fun start(context: Context) {
            val intent = Intent(context, MirrorForegroundService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, MirrorForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
