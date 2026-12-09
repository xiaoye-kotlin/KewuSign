/*
 * 校园跑科技 —— 导出配置（与 location spoofer 的 environment_data v3 同格式）
 *
 * 导出的 JSON 可以再导回本应用，也可以直接给原版 LocationSpoofer 用。
 */
package com.kewu.app.campusrun

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

object EnvironmentExporter {

    fun buildJson(context: Context): String {
        val env = CampusRunStore.getEnvironment(context)
        val routes = CampusRunStore.getImportedRoutes(context)
        val lat = CampusMockState.latitude
        val lon = CampusMockState.longitude

        val location = JSONObject().apply {
            put("id", 1)
            put("lat", lat)
            put("lng", lon)
            put("timestamp", System.currentTimeMillis())
            put("placeName", "")
            put("remark", "")
            put("selectedWifiBssid", JSONObject.NULL)
            put("selectedBluetoothAddress", JSONObject.NULL)
            put("selectedCellKey", JSONObject.NULL)
        }

        val wifis = JSONArray().apply {
            env.wifis.forEach { w ->
                put(
                    JSONObject().apply {
                        put(
                            "locationWifi",
                            JSONObject().apply {
                                put("locationId", 1)
                                put("bssid", w.bssid)
                                put("level", w.level)
                            },
                        )
                        put(
                            "device",
                            JSONObject().apply {
                                put("bssid", w.bssid)
                                put("ssid", w.ssid)
                                put("frequency", w.frequency)
                                put("capabilities", "[WPA2-PSK-CCMP][ESS]")
                                put("vendor", "Unknown")
                            },
                        )
                    },
                )
            }
        }

        val bles = JSONArray().apply {
            env.bles.forEach { b ->
                put(
                    JSONObject().apply {
                        put(
                            "locationBluetooth",
                            JSONObject().apply {
                                put("locationId", 1)
                                put("address", b.address)
                                put("rssi", b.rssi)
                            },
                        )
                        put(
                            "device",
                            JSONObject().apply {
                                put("address", b.address)
                                put("name", b.name)
                                put("scanRecordHex", b.scanRecordHex)
                            },
                        )
                    },
                )
            }
        }

        val cells = JSONArray().apply {
            env.cells.forEach { c ->
                put(
                    JSONObject().apply {
                        put(
                            "locationCell",
                            JSONObject().apply {
                                put("locationId", 1)
                                put("cellKey", c.cellKey)
                                put("dbm", c.dbm)
                                put("isRegistered", c.registered)
                            },
                        )
                        put(
                            "device",
                            JSONObject().apply {
                                put("cellKey", c.cellKey)
                                put("type", c.type)
                            },
                        )
                    },
                )
            }
        }

        val savedRoutes = JSONArray().apply {
            routes.forEachIndexed { idx, r ->
                val pts = JSONArray().apply {
                    r.points.forEach { p ->
                        put(
                            JSONObject().apply {
                                put("lat", p.getOrNull(0) ?: 0.0)
                                put("lng", p.getOrNull(1) ?: 0.0)
                            },
                        )
                    }
                }
                put(
                    JSONObject().apply {
                        put("id", idx + 1)
                        put("name", r.name)
                        put("pointsJson", pts.toString())
                        put("timestamp", System.currentTimeMillis())
                    },
                )
            }
        }

        val settings = JSONObject().apply {
            put("mockWifi", CampusRunStore.isMockWifi(context))
            put("mockCell", CampusRunStore.isMockCell(context))
            put("mockBluetooth", CampusRunStore.isMockBluetooth(context))
            put("enableJitter", CampusRunStore.isJitter(context))
            put("altitude", CampusRunStore.getAltitude(context).toString())
            put("satelliteCount", CampusRunStore.getSatellites(context).toString())
            put("mapType", "NORMAL")
            put("mapEngine", CampusRunStore.getMapEngine(context))
        }

        return JSONObject().apply {
            put("version", 3)
            put("exportTimestamp", System.currentTimeMillis())
            put("appVersion", "2.0.0")
            put(
                "locations",
                JSONArray().put(
                    JSONObject().apply {
                        put("location", location)
                        put("connectedWifi", JSONObject.NULL)
                        put("wifis", wifis)
                        put("bluetooths", bles)
                        put("cells", cells)
                    },
                ),
            )
            put("savedLocations", JSONArray())
            put("savedRoutes", savedRoutes)
            put("appCoordinateSystems", JSONObject())
            put("settings", settings)
            put("apiKeys", JSONObject.NULL)
        }.toString(2)
    }

    /** 写回用户选定的 Uri（SAF CreateDocument）。 */
    fun exportTo(context: Context, uri: Uri): Result<Int> = runCatching {
        val json = buildJson(context)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        } ?: error("无法写入目标文件")
        json.length
    }
}
