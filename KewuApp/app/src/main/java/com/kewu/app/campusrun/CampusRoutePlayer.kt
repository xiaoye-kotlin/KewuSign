/*
 * 校园跑科技 —— 后台路线播放器（供广播/脚本用，不依赖界面）
 *
 * 按给定点序列 + 速度逐段插值，边走边写 MockLocationEngine / CampusMockState。
 */
package com.kewu.app.campusrun

import android.content.Context
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

object CampusRoutePlayer {

    private var executor: ScheduledExecutorService? = null
    private var future: ScheduledFuture<*>? = null

    @Volatile private var running = false

    fun start(context: Context, points: List<Pair<Double, Double>>, speedMetersPerSecond: Float) {
        stop()
        if (points.size < 2) return
        running = true
        val app = context.applicationContext
        val total = points.zipWithNext().sumOf { (a, b) ->
            MockLocationEngine.distanceMeters(a.first, a.second, b.first, b.second)
        }
        val step = (speedMetersPerSecond * 1.0f).coerceAtLeast(0.8f) // 每秒一步
        val steps = (total / step).toInt().coerceAtLeast(1)
        val intervalMs = 1000L
        var i = 0
        MockLocationEngine.start(app, points.first().first, points.first().second, 5f, speedMetersPerSecond)

        val exec = Executors.newSingleThreadScheduledExecutor { r ->
            Thread(r, "kewu-route-player").apply { isDaemon = true }
        }
        executor = exec
        val job = object : Runnable {
            override fun run() {
                if (!running) return
                if (i > steps) {
                    stop()
                    return
                }
                val target = (i * step).coerceAtMost(total.toFloat()).toDouble()
                var passed = 0.0
                var idx = 0
                while (idx < points.size - 1 &&
                    passed + MockLocationEngine.distanceMeters(
                        points[idx].first, points[idx].second,
                        points[idx + 1].first, points[idx + 1].second,
                    ) < target
                ) {
                    passed += MockLocationEngine.distanceMeters(
                        points[idx].first, points[idx].second,
                        points[idx + 1].first, points[idx + 1].second,
                    )
                    idx++
                }
                val a = points[idx]
                val b = points[(idx + 1).coerceAtMost(points.size - 1)]
                val segLen = MockLocationEngine
                    .distanceMeters(a.first, a.second, b.first, b.second)
                    .coerceAtLeast(0.01)
                val t = ((target - passed) / segLen).coerceIn(0.0, 1.0)
                val (lat, lon) = MockLocationEngine.interpolate(a.first, a.second, b.first, b.second, t)
                val heading = MockLocationEngine.bearingBetween(a.first, a.second, b.first, b.second)
                MockLocationEngine.moveTo(lat, lon, 5f, speedMetersPerSecond, heading)
                CampusMockState.latitude = lat
                CampusMockState.longitude = lon
                CampusMockState.speed = speedMetersPerSecond
                CampusMockState.bearing = heading
                CampusMockState.enabled = true
                CampusMockState.save(app)
                i++
            }
        }
        future = exec.scheduleWithFixedDelay(job, 0L, intervalMs, TimeUnit.MILLISECONDS)
    }

    fun stop() {
        running = false
        future?.cancel(false)
        future = null
        executor?.shutdownNow()
        executor = null
    }

    fun isRunning(): Boolean = running
}
