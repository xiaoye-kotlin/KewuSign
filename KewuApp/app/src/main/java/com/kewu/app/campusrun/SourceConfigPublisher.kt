/*
 * 校园跑科技 —— 把界面状态写成「源码模块」的配置快照
 *
 * 只做配置桥接，**不包含任何 hook 逻辑**；模块入口已切回源码的
 * com.vincenthzr.locationspoofer.xposed.LocationHooker。
 *
 * 源码模块通过 LSPosed 的 getRemotePreferences("locationspoofer_config") 读取，
 * 对应本应用 shared_prefs/locationspoofer_config.xml 里的 snapshot 键。
 */
package com.kewu.app.campusrun

import android.content.Context
import com.vincenthzr.locationspoofer.utils.FrameworkConfigChannel
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object SourceConfigPublisher {

    fun publish(
        context: Context,
        latitude: Double,
        longitude: Double,
        active: Boolean,
        accuracy: Float,
        speed: Float,
        bearing: Float,
        jitter: Boolean,
        satellites: Int,
        altitude: Double,
        routePoints: List<Pair<Double, Double>> = emptyList(),
        /** 路线开始时刻；仅路线模式需要固定，避免每次发布都把进度重置到起点 */
        startTimestamp: Long? = null,
        /** 暂停后继续时，从路线累计距离的该偏移处接着走 */
        routeDistanceOffset: Double = 0.0,
        /** true = 到达终点后停下；false = 闭环循环/非闭环往返（源码默认） */
        stopAtDestination: Boolean = false,
    ): Boolean = runCatching {
        // 源码约定 config.lat/lng 是 GCJ-02
        val (gcjLat, gcjLon) = wgs84ToGcj02(latitude, longitude)

        val env = CampusEnvironmentStore.load(context)

        val wifiObj = JSONObject().apply {
            env.wifis.firstOrNull()?.let { w ->
                put(
                    "connectedWifi",
                    JSONObject().apply {
                        put("ssid", w.ssid)
                        put("bssid", w.bssid)
                        put("level", w.level)
                        put("frequency", w.frequency)
                        put("capabilities", "[WPA2-PSK-CCMP][ESS]")
                    },
                )
            }
            put(
                "nearbyWifi",
                JSONArray().apply {
                    env.wifis.forEach { w ->
                        put(
                            JSONObject().apply {
                                put("ssid", w.ssid)
                                put("bssid", w.bssid)
                                put("level", w.level)
                                put("frequency", w.frequency)
                                put("capabilities", "[WPA2-PSK-CCMP][ESS]")
                            },
                        )
                    }
                },
            )
        }

        val bleArray = JSONArray().apply {
            env.bles.forEach { b ->
                put(
                    JSONObject().apply {
                        put("address", b.address)
                        put("name", b.name)
                        put("rssi", b.rssi)
                        put("scanRecordHex", b.scanRecordHex)
                    },
                )
            }
        }

        val cellArray = JSONArray().apply {
            env.cells.forEach { c ->
                put(
                    JSONObject().apply {
                        put("cellKey", c.cellKey)
                        put("type", c.type)
                        put("dbm", c.dbm)
                        put("isRegistered", c.registered)
                    },
                )
            }
        }

        val routeArray = JSONArray().apply {
            routePoints.forEach { (la, ln) ->
                val (rLat, rLon) = wgs84ToGcj02(la, ln)
                put(JSONObject().apply { put("lat", rLat); put("lng", rLon) })
            }
        }

        // UI 设置必须逐项落到源码模块真正读取的键上，否则开关只是“看起来生效”。
        val targetPkg = CampusRunStore.getTargetPackage(context)
        val coordSys = when (CampusRunStore.getCoordMode(context)) {
            "wgs84" -> "WGS-84"
            "gcj02" -> "GCJ-02"
            "bd09" -> "BD-09"
            else -> "AUTO"
        }
        val appCoordSystems = JSONObject().apply { put(targetPkg, coordSys) }

        val config = JSONObject().apply {
            put("lat", gcjLat)
            put("lng", gcjLon)
            put("active", active)
            put("accuracy", accuracy.toDouble())
            put("speed_m_s", speed.toDouble())
            put("sim_bearing", bearing.toDouble())
            put("sim_mode", if (routePoints.size >= 2) "ROUTE" else "STILL")
            put("start_timestamp", startTimestamp ?: System.currentTimeMillis())
            put("route_points", routeArray)
            put("is_route_mode", routePoints.size >= 2)
            put("route_distance_offset", routeDistanceOffset.coerceAtLeast(0.0))
            put("stop_at_destination", stopAtDestination)
            put("wifi_json", wifiObj)
            put("bluetooth_json", bleArray)
            put("cell_json", cellArray)
            put("mock_wifi", CampusMockState.mockWifi)
            put("mock_cell", CampusMockState.mockCell)
            put("mock_bluetooth", CampusMockState.mockBluetooth)
            put("enable_jitter", jitter)
            put("altitude", altitude)
            put("satellite_count", satellites)

            // 运动真实度：源码 RouteEngine / MotionRealism / AltitudeModel / SensorStepHooker 直接读取
            put("realism_level", CampusRunStore.getRealismLevel(context))
            put("speed_fluctuation_pct", CampusRunStore.getSpeedFluctuationPct(context))
            put("altitude_variation_m", CampusRunStore.getAltitudeVariationM(context))
            put("enable_step_simulation", CampusRunStore.isStepSimulation(context))
            put("step_cadence_spm", 165)
            put("is_auto_cadence", true)
            put("gait_template", "")
            put("force_location_enabled", true)
            put("vendor_override", "auto")
            put("debug_dump_system_services", false)

            put("app_coordinate_systems", appCoordSystems)
            // global 方案必须指定目标包名（或开全局模式），否则 system_server 的 hook 不匹配任何 App
            put("system_hook_packages", JSONArray().put(targetPkg))
            put("system_hook_global_mode", true)
        }

        val envelope = JSONObject().apply {
            put("version", FrameworkConfigChannel.VERSION)
            put("id", UUID.randomUUID().toString())
            put("payload", config.toString())
            put("published_at", System.currentTimeMillis())
        }

        val text = envelope.toString()
        // 首选：LSPosed 的 XposedService remote prefs（模块真正读取的地方）
        val service = com.kewu.app.SourceServiceHolder.service
        if (service != null) {
            val prefs = service.getRemotePreferences(FrameworkConfigChannel.GROUP)
            if (prefs.edit().putString(FrameworkConfigChannel.SNAPSHOT_KEY, text).commit()) {
                return@runCatching true
            }
        }
        // 兜底：App 自己的 shared_prefs（服务还没绑定时）
        context.getSharedPreferences(FrameworkConfigChannel.GROUP, Context.MODE_PRIVATE)
            .edit()
            .putString(FrameworkConfigChannel.SNAPSHOT_KEY, text)
            .commit()
    }.getOrDefault(false)
}
