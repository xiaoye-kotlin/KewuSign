/*
 * 校园跑科技 —— 读取设备真实位置
 *
 * 使用 Android 原生 LocationManager：优先 GPS/网络实时定位，
 * 超时回退到最近一次已知位置。回调始终在主线程。
 * Android 返回的是 WGS84，与模拟引擎一致，无需坐标转换。
 */
package com.kewu.app.campusrun

import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Handler
import android.os.Looper

object SelfLocator {

    private val mainHandler = Handler(Looper.getMainLooper())
    private const val TIMEOUT_MS = 6000L

    /**
     * 请求一次真实位置。回调在主线程；失败时 result 为 failure。
     */
    fun requestOnce(context: Context, callback: (Result<Pair<Double, Double>>) -> Unit) {
        val manager = runCatching {
            context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        }.getOrNull()
        if (manager == null) {
            mainHandler.post { callback(Result.failure(IllegalStateException("系统定位服务不可用"))) }
            return
        }

        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        var delivered = false
        val listeners = mutableListOf<LocationListener>()

        fun deliver(result: Result<Pair<Double, Double>>) {
            if (delivered) return
            delivered = true
            mainHandler.post { callback(result) }
            listeners.forEach { listener ->
                runCatching { manager.removeUpdates(listener) }
            }
            listeners.clear()
        }

        fun bestLastKnown(): Location? = providers
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }

        // 先请求实时更新；长寿命令中不再依赖百度定位 SDK。
        providers.forEach { provider ->
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (location.latitude == 0.0 && location.longitude == 0.0) return
                    deliver(Result.success(location.latitude to location.longitude))
                }

                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit

                override fun onProviderEnabled(provider: String) = Unit

                override fun onProviderDisabled(provider: String) = Unit
            }
            listeners.add(listener)
            runCatching {
                manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
            }
        }

        mainHandler.postDelayed({
            if (delivered) return@postDelayed
            val last = bestLastKnown()
            if (last != null && last.latitude != 0.0 && last.longitude != 0.0) {
                deliver(Result.success(last.latitude to last.longitude))
            } else {
                deliver(Result.failure(IllegalStateException("定位失败，请检查定位权限与 GPS")))
            }
        }, TIMEOUT_MS)
    }
}
