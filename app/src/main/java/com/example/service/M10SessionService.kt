package com.example.service

import android.app.Notification
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.R

class M10SessionService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val connectedCount = intent?.getIntExtra(EXTRA_CONNECTED_COUNT, 0) ?: 0
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("M10 Ecosystem Bridge Active")
            .setContentText("$connectedCount TLS device session(s) monitored")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(NOTIFICATION_ID, notification)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "m10_session_channel"
        const val NOTIFICATION_ID = 1001
        const val EXTRA_CONNECTED_COUNT = "connected_count"
    }
}
