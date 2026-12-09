/*
 * 校园跑科技 —— 前台保活服务
 *
 * 作用：开始模拟后拉起前台通知，避免 App 切后台被系统冻结导致模拟位置中断。
 * 不在这里做定位逻辑：模拟引擎仍在应用进程内，本服务只负责提升进程优先级。
 */
package com.kewu.app.campusrun

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

class CampusRunService : Service() {

    override fun onCreate() {
        super.onCreate()
        createChannel()
        // Android 14+：FGS 类型 location 需要运行时定位权限，没有就退化为普通服务，绝不崩溃
        runCatching { startForeground(NOTIFICATION_ID, buildNotification()) }
            .onFailure { android.util.Log.w("KewuCampus", "startForeground failed: ${it.message}") }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            MockLocationEngine.stop()
            CampusMockState.enabled = false
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, CampusRunActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, CampusRunService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("校园跑科技正在模拟位置")
            .setContentText(
                "%.5f, %.5f".format(CampusMockState.latitude, CampusMockState.longitude)
            )
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "停止", stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "位置模拟", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "kewu_campus_run"
        private const val NOTIFICATION_ID = 0x4B57
        private const val ACTION_STOP = "com.kewu.app.campusrun.STOP"

        fun start(context: Context) {
            val intent = Intent(context, CampusRunService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, CampusRunService::class.java))
        }
    }
}
