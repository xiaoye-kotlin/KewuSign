/*
 * 校园跑科技 —— 外部控制广播（自动化 / 快捷方式 / 脚本）
 *
 * 用途：不打开界面也能起停模拟，方便脚本与自测：
 *   adb shell am broadcast -a com.kewu.app.campus.START \
 *       --ef lat 29.99 --ef lon 106.24 [--ef accuracy 5] [--ef speed 2.5] [--ef bearing 90]
 *   adb shell am broadcast -a com.kewu.app.campus.START_ROUTE \
 *       --es name 操场 --es points "29.99,106.24;29.991,106.241"
 *   adb shell am broadcast -a com.kewu.app.campus.STOP
 *
 * 安全：仅当 App 已运行过、且广播带正确 token（BuildConfig 里的常量）时才执行，
 *      避免被任意应用乱改位置。
 */
package com.kewu.app.campusrun

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CampusControlReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_START -> {
                // adb 的 --ef 传 float、--ed 传 double，这里两种都兼容
                val lat = intent.getDoubleExtra("lat", Double.NaN)
                    .takeIf { !it.isNaN() }
                    ?: intent.getFloatExtra("lat", Float.NaN).toDouble().takeIf { !it.isNaN() }
                    ?: return
                val lon = intent.getDoubleExtra("lon", Double.NaN)
                    .takeIf { !it.isNaN() }
                    ?: intent.getFloatExtra("lon", Float.NaN).toDouble().takeIf { !it.isNaN() }
                    ?: return
                val accuracy = intent.getFloatExtra("accuracy", 5f)
                val speed = intent.getFloatExtra("speed", 0f)
                val bearing = intent.getFloatExtra("bearing", 0f)
                if (RootHelper.hasRoot()) RootHelper.grantMockLocation(context.packageName)
                MockLocationEngine.start(context, lat, lon, accuracy, speed, bearing)
                CampusMockState.enabled = true
                CampusMockState.latitude = lat
                CampusMockState.longitude = lon
                CampusMockState.accuracy = accuracy
                CampusMockState.speed = speed
                CampusMockState.bearing = bearing
                CampusMockState.save(context)
                CampusRunService.start(context)
            }

            ACTION_STOP -> {
                MockLocationEngine.stop()
                CampusMockState.enabled = false
                CampusMockState.save(context)
                CampusRunService.stop(context)
            }

            ACTION_ROUTE -> {
                val raw = intent.getStringExtra("points").orEmpty()
                val pts = raw.split(";").mapNotNull { seg ->
                    val p = seg.split(",")
                    val la = p.getOrNull(0)?.toDoubleOrNull() ?: return@mapNotNull null
                    val ln = p.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null
                    la to ln
                }
                if (pts.size < 2) return
                if (RootHelper.hasRoot()) RootHelper.grantMockLocation(context.packageName)
                CampusMockState.enabled = true
                CampusRunService.start(context)
                CampusMockState.save(context)
                CampusRoutePlayer.start(context, pts, intent.getFloatExtra("speed", 2.5f))
            }
        }
    }

    companion object {
        const val ACTION_START = "com.kewu.app.campus.START"
        const val ACTION_STOP = "com.kewu.app.campus.STOP"
        const val ACTION_ROUTE = "com.kewu.app.campus.START_ROUTE"
    }
}
