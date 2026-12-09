/*
 * 校园跑科技 —— 模拟定位引擎
 *
 * 用 Android 标准的测试位置提供者（LocationManager.addTestProvider）实现，
 * 不依赖 Xposed / Root。使用前提：系统「开发者选项 → 选择模拟位置信息应用」里选中本应用，
 * 否则 setTestProviderLocation 会抛 SecurityException（引擎会把原因回传给 UI 引导用户开启）。
 */
package com.kewu.app.campusrun

import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock

object MockLocationEngine {

    private var locationManager: LocationManager? = null
    private val installedProviders = mutableSetOf<String>()

    /** 是否已成功注入模拟位置。 */
    @Volatile
    var isRunning: Boolean = false
        private set

    /** 最近一次注入的误差信息（null = 正常）。 */
    @Volatile
    var lastError: String? = null
        private set

    private val candidateProviders = listOf(
        LocationManager.GPS_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
    )

    /** 是否给坐标加 ±1.5 米随机抖动（让轨迹更像真实 GPS）。 */
    @Volatile var jitterEnabled: Boolean = false

    fun start(
        context: Context,
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        speed: Float = 0f,
        bearing: Float = 0f,
    ): Result<Unit> =
        runCatching {
            val lm = context.applicationContext.getSystemService(LocationManager::class.java)
                ?: error("系统未提供定位服务")
            locationManager = lm
            val available = lm.allProviders.toSet()
            val usable = candidateProviders.filter { it in available }
            if (usable.isEmpty()) error("设备没有可用的定位提供者")

            usable.forEach { provider ->
                if (provider !in installedProviders) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        lm.addTestProvider(
                            provider,
                            /* requiresNetwork = */ false,
                            /* requiresSatellite = */ false,
                            /* requiresCell = */ false,
                            /* hasMonetaryCost = */ false,
                            /* supportsAltitude = */ true,
                            /* supportsSpeed = */ true,
                            /* supportsBearing = */ true,
                            Criteria.POWER_LOW,
                            Criteria.ACCURACY_FINE,
                        )
                        installedProviders += provider
                    }
                }
                lm.setTestProviderEnabled(provider, true)
                lm.setTestProviderLocation(
                    provider,
                    buildLocation(provider, jitter(latitude), jitter(longitude), accuracy, speed, bearing),
                )
            }
            isRunning = true
            lastError = null
        }.onFailure {
            isRunning = false
            lastError = if (it is SecurityException) {
                "缺少模拟位置权限：请到「开发者选项 → 选择模拟位置信息应用」选择本应用后重试"
            } else {
                it.message ?: "模拟定位启动失败"
            }
        }

    /** 运行中更新坐标（路线模拟每步调用）。 */
    fun moveTo(
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        speed: Float = 0f,
        bearing: Float = 0f,
    ): Result<Unit> = runCatching {
        val lm = locationManager ?: error("模拟定位尚未启动")
        val providers = installedProviders.ifEmpty { candidateProviders.filter { it in lm.allProviders } }
        providers.forEach { provider ->
            lm.setTestProviderLocation(
                provider,
                buildLocation(provider, jitter(latitude), jitter(longitude), accuracy, speed, bearing),
            )
        }
        isRunning = true
    }.onFailure { lastError = it.message ?: "更新模拟位置失败" }

    fun stop() {
        val lm = locationManager
        runCatching {
            lm?.let { manager ->
                installedProviders.forEach { provider ->
                    runCatching { manager.setTestProviderEnabled(provider, false) }
                    runCatching { manager.removeTestProvider(provider) }
                }
                installedProviders.clear()
            }
        }
        locationManager = null
        isRunning = false
        lastError = null
    }

    /** ±1.5 米抖动（约 0.0000135 度），只在开启时生效。 */
    private fun jitter(value: Double): Double =
        if (!jitterEnabled) value else value + (Math.random() - 0.5) * 0.000027

    private fun buildLocation(
        provider: String,
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        speed: Float = 0f,
        bearing: Float = 0f,
    ): Location = Location(provider).apply {
        this.latitude = latitude
        this.longitude = longitude
        this.accuracy = accuracy.coerceAtLeast(1f)
        this.time = System.currentTimeMillis()
        this.elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        this.speed = speed.coerceAtLeast(0f)
        this.bearing = ((bearing % 360f) + 360f) % 360f
    }

    /** 两点间距离（米），Haversine。 */
    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        return 2 * r * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }

    /** 从 a 到 b 的方位角（0=正北，顺时针）。 */
    fun bearingBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val dLon = Math.toRadians(lon2 - lon1)
        val y = Math.sin(dLon) * Math.cos(Math.toRadians(lat2))
        val x = Math.cos(Math.toRadians(lat1)) * Math.sin(Math.toRadians(lat2)) -
                Math.sin(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.cos(dLon)
        return ((Math.toDegrees(Math.atan2(y, x)) + 360) % 360).toFloat()
    }

    /** 按比例插值两点坐标。 */
    fun interpolate(lat1: Double, lon1: Double, lat2: Double, lon2: Double, t: Double): Pair<Double, Double> {
        val f = t.coerceIn(0.0, 1.0)
        return (lat1 + (lat2 - lat1) * f) to (lon1 + (lon2 - lon1) * f)
    }
}
