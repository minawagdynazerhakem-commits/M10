package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.di.M10AppContainer
import com.example.service.M10ScreenShareService
import com.example.service.M10SessionService

class M10Application : Application() {

    val container: M10AppContainer by lazy { M10AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        // Note: Firebase App Check is intentionally configured in MainActivity.onCreate(savedInstanceState)
        // with the launch Intent so debug tokens are extracted cleanly.
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return

            val sessionChannel = NotificationChannel(
                M10SessionService.CHANNEL_ID,
                getString(R.string.notif_channel_session_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_session_desc)
            }

            val projectionChannel = NotificationChannel(
                M10ScreenShareService.CHANNEL_ID,
                getString(R.string.notif_channel_projection_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notif_channel_projection_desc)
            }

            manager.createNotificationChannel(sessionChannel)
            manager.createNotificationChannel(projectionChannel)
        }
    }
}
