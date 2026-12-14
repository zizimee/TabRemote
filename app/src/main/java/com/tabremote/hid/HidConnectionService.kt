package com.tabremote.hid

import android.app.*
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class HidConnectionService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): HidConnectionService = this@HidConnectionService
    }

    private val binder = LocalBinder()
    lateinit var hidController: BluetoothHidController
        private set

    var onConnectionStateListener: ((BluetoothDevice?, String, Boolean) -> Unit)? = null
    var onHidUnsupportedListener: (() -> Unit)? = null
    var lastStatusText: String = "블루투스 초기화 중..."
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification("태블릿 리모컨 대기 중"))

        hidController = BluetoothHidController(
            context = this,
            onStatusChanged = { device, statusText, isConnected ->
                lastStatusText = statusText
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, buildNotification(statusText))
                onConnectionStateListener?.invoke(device, statusText, isConnected)
            },
            onHidUnsupported = {
                onHidUnsupportedListener?.invoke()
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SERVICE) {
            hidController.stop()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        hidController.start()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "태블릿 원격 리모컨 연결 유지",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "다른 앱을 사용하는 동안에도 태블릿 블루투스 리모컨 연결을 유지합니다."
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(status: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this, 0, openIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, HidConnectionService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val pendingStop = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("TabRemote Pro 실행 중")
            .setContentText(status)
            .setContentIntent(pendingOpen)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "연결 종료", pendingStop)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "tab_remote_hid_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP_SERVICE = "com.tabremote.hid.STOP_SERVICE"
    }
}
