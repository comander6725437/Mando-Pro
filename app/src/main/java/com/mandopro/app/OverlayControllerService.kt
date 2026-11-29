package com.mandopro.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager

/**
 * Foreground service que mantiene el ControllerOverlayView dibujado
 * sobre cualquier otra app (incluido el juego), usando TYPE_APPLICATION_OVERLAY.
 */
class OverlayControllerService : Service() {

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_DISPLAY_NAME = "extra_display_name"
        const val EXTRA_EDIT_MODE = "extra_edit_mode"
        private const val CHANNEL_ID = "mando_pro_overlay"
        private const val NOTIF_ID = 1001
    }

    private lateinit var windowManager: WindowManager
    private var overlayView: ControllerOverlayView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID, buildNotification())

        val pkg = intent?.getStringExtra(EXTRA_PACKAGE_NAME) ?: "generic"
        val name = intent?.getStringExtra(EXTRA_DISPLAY_NAME) ?: "Generico"
        val editMode = intent?.getBooleanExtra(EXTRA_EDIT_MODE, false) ?: false

        if (overlayView == null) {
            addOverlay()
        }
        overlayView?.profile = ProfileStore.getOrDefault(this, pkg, name)
        overlayView?.editMode = editMode
        overlayView?.onButtonDragged = { _, _, _ ->
            overlayView?.profile?.let { ProfileStore.save(this, it) }
        }
        overlayView?.onJoystickDragged = { xf, yf, _ ->
            overlayView?.profile?.let {
                val updated = it.copy(joystick = it.joystick.copy(centerXFraction = xf, centerYFraction = yf))
                overlayView?.profile = updated
                ProfileStore.save(this, updated)
            }
        }
        overlayView?.invalidate()
        return START_STICKY
    }

    private fun addOverlay() {
        val view = ControllerOverlayView(this)
        overlayView = view

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        windowManager.addView(view, params)
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Control flotante activo", NotificationManager.IMPORTANCE_LOW
            )
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
        val stopIntent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this, 0, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Mando Pro activo")
            .setContentText("Tocá para volver a la app y detenerlo")
            .setSmallIcon(android.R.drawable.ic_menu_manage)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        overlayView?.let { windowManager.removeView(it) }
        overlayView = null
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
