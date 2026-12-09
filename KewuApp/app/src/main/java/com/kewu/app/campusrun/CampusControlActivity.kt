/*
 * 校园跑科技 —— 外部控制入口（Activity 形式，比广播可靠）
 *
 * 用法：
 *   adb shell am start -n com.kewu.app/.campusrun.CampusControlActivity \
 *       --es action start --ed lat 29.998 --ed lon 106.245 [--ef speed 2.6] [--ef bearing 45]
 *   adb shell am start … --es action route --es points "29.99,106.24;29.991,106.241" --ef speed 2.5
 *   adb shell am start … --es action sourceroute --es points "29.99,106.24;29.991,106.241;29.99,106.24" --ef speed 2.5
 *   adb shell am start … --es action sourcestop
 *   adb shell am start … --es action stop
 *   adb shell am start … --es action lsposed [--es target com.huachenjie.shandong_school]
 *
 * 执行完立即 finish，不显示界面；结果同时写进 logcat（tag=KewuCampusControl）。
 */
package com.kewu.app.campusrun

import android.app.Activity
import android.os.Bundle
import android.util.Log
import kotlin.random.Random

class CampusControlActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent?.getStringExtra("action").orEmpty()
        val result = runCatching { handle(action) }.getOrElse { "error: ${it.message}" }
        Log.i("KewuCampusControl", "action=$action -> $result")
        finish()
    }

    private fun handle(action: String): String = when (action) {
        "start" -> {
            val lat = intent.getDoubleExtra("lat", 0.0)
            val lon = intent.getDoubleExtra("lon", 0.0)
            val speed = intent.getFloatExtra("speed", 2.6f)
            val bearing = intent.getFloatExtra("bearing", 0f)
            val accuracy = intent.getFloatExtra("accuracy", 5f)
            if (lat == 0.0 || lon == 0.0) return "missing lat/lon"
            if (RootHelper.hasRoot()) {
                RootHelper.grantSelfPermissions(packageName)
                RootHelper.grantMockLocation(packageName)
            }
            MockLocationEngine.start(this, lat, lon, accuracy, speed, bearing)
            CampusMockState.enabled = true
            CampusMockState.latitude = lat
            CampusMockState.longitude = lon
            CampusMockState.accuracy = accuracy
            CampusMockState.speed = speed
            CampusMockState.bearing = bearing
            CampusMockState.save(this)
            CampusRunService.start(this)
            "started $lat,$lon"
        }

        "stop" -> {
            MockLocationEngine.stop()
            CampusRoutePlayer.stop()
            CampusMockState.enabled = false
            CampusMockState.save(this)
            CampusRunService.stop(this)
            "stopped"
        }

        "route" -> {
            val raw = intent.getStringExtra("points").orEmpty()
            val pts = raw.split(";").mapNotNull { seg ->
                val p = seg.split(",")
                val la = p.getOrNull(0)?.toDoubleOrNull() ?: return@mapNotNull null
                val ln = p.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null
                la to ln
            }
            if (pts.size < 2) return "need >=2 points"
            if (RootHelper.hasRoot()) {
                RootHelper.grantSelfPermissions(packageName)
                RootHelper.grantMockLocation(packageName)
            }
            CampusMockState.enabled = true
            CampusMockState.save(this)
            CampusRunService.start(this)
            CampusRoutePlayer.start(this, pts, intent.getFloatExtra("speed", 2.5f))
            "route started (${pts.size} points)"
        }

        /** 只写源码模块配置，验证 RouteEngine 是否按设定路线/闭环循环注入坐标 */
        "sourceroute" -> {
            val raw = intent.getStringExtra("points").orEmpty()
            val pts = raw.split(";").mapNotNull { seg ->
                val p = seg.split(",")
                val la = p.getOrNull(0)?.toDoubleOrNull() ?: return@mapNotNull null
                val ln = p.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null
                la to ln
            }
            if (pts.size < 2) return "need >=2 points"
            val deviation = intent.getFloatExtra(
                "deviation",
                CampusRunStore.getRouteDeviationM(this).toFloat(),
            ).toDouble()
            val runPath = RouteRandomizer.applyRunDeviation(pts, Random.nextLong(), deviation)
            val ok = SourceConfigPublisher.publish(
                context = this,
                latitude = pts.first().first,
                longitude = pts.first().second,
                active = true,
                accuracy = 5f,
                speed = intent.getFloatExtra("speed", 2.5f),
                bearing = 0f,
                jitter = intent.getBooleanExtra("jitter", true),
                satellites = 12,
                altitude = 0.0,
                routePoints = runPath,
                startTimestamp = System.currentTimeMillis(),
                routeDistanceOffset = 0.0,
                stopAtDestination = false,
            )
            "source route published=$ok (${runPath.size} points, speed=${intent.getFloatExtra("speed", 2.5f)} m/s, deviation=$deviation m)"
        }

        "sourcestop" -> {
            val ok = SourceConfigPublisher.publish(
                context = this,
                latitude = CampusMockState.latitude,
                longitude = CampusMockState.longitude,
                active = false,
                accuracy = 5f,
                speed = 0f,
                bearing = 0f,
                jitter = false,
                satellites = 12,
                altitude = 0.0,
            )
            "source config active=false published=$ok"
        }

        "activeconfig" -> {
            val lat = intent.getDoubleExtra("lat", 29.998156)
            val lon = intent.getDoubleExtra("lon", 106.245163)
            val ok = SourceConfigPublisher.publish(
                context = this,
                latitude = lat,
                longitude = lon,
                active = true,
                accuracy = 5f,
                speed = 2.6f,
                bearing = 45f,
                jitter = true,
                satellites = 12,
                altitude = 0.0,
            )
            "config active=true published=$ok"
        }

        "setgroups" -> {
            val groups = intent.getStringExtra("groups") ?: return "missing groups"
            CampusMockState.hookGroups = groups
            CampusMockState.save(this)
            "hookGroups=$groups"
        }

        "lsposed" -> {
            val target = intent.getStringExtra("target") ?: CampusRunStore.getTargetPackage(this)
            val r = LsposedHelper.configure(this, target)
            r.joinToString(" | ")
        }

        else -> "unknown action"
    }
}
