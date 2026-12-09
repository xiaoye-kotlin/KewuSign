/*
 * 校园跑科技 —— 环境数据导入（兼容 location spoofer 的导出格式 v3）
 *
 * 支持字段：
 *   locations[0].location{lat,lng,placeName,...}
 *   locations[0].wifis[] / bluetooths[] / cells[]   （数量与明细，用于环境模拟面板展示）
 *   savedRoutes[]{id,name,pointsJson, timestamp}      （导入为我们的路线收藏）
 *   settings{mockWifi,mockCell,mockBluetooth,enableJitter,altitude,satelliteCount,mapType,mapEngine}
 */
package com.kewu.app.campusrun

import android.content.Context
import android.net.Uri
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

data class ImportedEnvironment(
    val wifiCount: Int,
    val bluetoothCount: Int,
    val cellCount: Int,
    val routeCount: Int,
    val latitude: Double?,
    val longitude: Double?,
    val placeName: String,
    val mockWifi: Boolean,
    val mockCell: Boolean,
    val mockBluetooth: Boolean,
    val jitter: Boolean,
    val altitude: Double,
    val satellites: Int,
    val mapEngine: String,
)

data class ImportResult(
    val ok: Boolean,
    val message: String,
    val env: ImportedEnvironment? = null,
    val routes: List<ImportedRoute> = emptyList(),
)

data class ImportedRoute(
    val name: String,
    val points: List<Pair<Double, Double>>,
)

object EnvironmentImporter {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun importFrom(context: Context, uri: Uri): ImportResult = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.use {
            it.readBytes().toString(Charsets.UTF_8)
        } ?: return ImportResult(false, "无法读取文件")

        val root = json.parseToJsonElement(text).jsonObject
        val locations = root["locations"]?.jsonArray ?: JsonArray(emptyList())
        val first = locations.firstOrNull()?.jsonObject

        val loc = first?.get("location")?.jsonObject
        val lat = loc?.get("lat")?.jsonPrimitive?.doubleOrNull
        val lon = loc?.get("lng")?.jsonPrimitive?.doubleOrNull
        val placeName = loc?.get("placeName")?.jsonPrimitive?.content ?: ""

        val wifis = first?.get("wifis")?.let { (it as? JsonArray)?.size } ?: 0
        val bles = first?.get("bluetooths")?.let { (it as? JsonArray)?.size } ?: 0
        val cells = first?.get("cells")?.let { (it as? JsonArray)?.size } ?: 0

        // 明细：WiFi（device.ssid/bssid/frequency + locationWifi.level）
        val wifiList = mutableListOf<EnvWifi>()
        (first?.get("wifis") as? JsonArray)?.forEach { item ->
            val obj = item as? JsonObject ?: return@forEach
            val device = obj["device"] as? JsonObject
            val loc = obj["locationWifi"] as? JsonObject
            val bssid = device?.get("bssid")?.jsonPrimitive?.content
                ?: loc?.get("bssid")?.jsonPrimitive?.content ?: return@forEach
            wifiList += EnvWifi(
                bssid = bssid,
                ssid = device?.get("ssid")?.jsonPrimitive?.content ?: "",
                level = loc?.get("level")?.jsonPrimitive?.content?.toIntOrNull() ?: -60,
                frequency = device?.get("frequency")?.jsonPrimitive?.content?.toIntOrNull() ?: 2437,
            )
        }

        // 明细：蓝牙（device.address/name/scanRecordHex + locationBluetooth.rssi）
        val bleList = mutableListOf<EnvBle>()
        (first?.get("bluetooths") as? JsonArray)?.forEach { item ->
            val obj = item as? JsonObject ?: return@forEach
            val device = obj["device"] as? JsonObject
            val loc = obj["locationBluetooth"] as? JsonObject
            val address = device?.get("address")?.jsonPrimitive?.content
                ?: loc?.get("address")?.jsonPrimitive?.content ?: return@forEach
            bleList += EnvBle(
                address = address,
                name = device?.get("name")?.jsonPrimitive?.content ?: "",
                rssi = loc?.get("rssi")?.jsonPrimitive?.content?.toIntOrNull() ?: -80,
                scanRecordHex = device?.get("scanRecordHex")?.jsonPrimitive?.content ?: "",
            )
        }

        // 明细：基站（device.type + locationCell.cellKey/dbm/isRegistered）
        val cellList = mutableListOf<EnvCell>()
        (first?.get("cells") as? JsonArray)?.forEach { item ->
            val obj = item as? JsonObject ?: return@forEach
            val device = obj["device"] as? JsonObject
            val loc = obj["locationCell"] as? JsonObject
            val key = loc?.get("cellKey")?.jsonPrimitive?.content
                ?: device?.get("cellKey")?.jsonPrimitive?.content ?: return@forEach
            cellList += EnvCell(
                cellKey = key,
                type = device?.get("type")?.jsonPrimitive?.content ?: "LTE",
                dbm = loc?.get("dbm")?.jsonPrimitive?.content?.toIntOrNull() ?: -95,
                registered = loc?.get("isRegistered")?.jsonPrimitive?.content == "true",
            )
        }

        CampusEnvironmentStore.save(
            context,
            CampusEnvironment(wifiList, bleList, cellList),
        )

        val settings = root["settings"]?.jsonObject
        val mockWifi = settings?.get("mockWifi")?.jsonPrimitive?.content == "true"
        val mockCell = settings?.get("mockCell")?.jsonPrimitive?.content == "true"
        val mockBle = settings?.get("mockBluetooth")?.jsonPrimitive?.content == "true"
        val jitter = settings?.get("enableJitter")?.jsonPrimitive?.content == "true"
        val altitude = settings?.get("altitude")?.jsonPrimitive?.content?.toDoubleOrNull() ?: 0.0
        val satellites = settings?.get("satelliteCount")?.jsonPrimitive?.content?.toIntOrNull() ?: 12
        val mapEngine = settings?.get("mapEngine")?.jsonPrimitive?.content ?: "AMAP"

        val routes = mutableListOf<ImportedRoute>()
        root["savedRoutes"]?.let { el ->
            (el as? JsonArray)?.forEach { item ->
                val obj = item as? JsonObject ?: return@forEach
                val name = obj["name"]?.jsonPrimitive?.content ?: "导入路线"
                val ptsJson = obj["pointsJson"]?.jsonPrimitive?.content ?: ""
                val pts = parsePoints(ptsJson)
                if (pts.isNotEmpty()) routes += ImportedRoute(name, pts)
            }
        }

        val env = ImportedEnvironment(
            wifiCount = wifis,
            bluetoothCount = bles,
            cellCount = cells,
            routeCount = routes.size,
            latitude = lat,
            longitude = lon,
            placeName = placeName,
            mockWifi = mockWifi,
            mockCell = mockCell,
            mockBluetooth = mockBle,
            jitter = jitter,
            altitude = altitude,
            satellites = satellites,
            mapEngine = mapEngine,
        )

        // 落盘：环境计数 + 设置 + 首批路线
        CampusRunStore.saveImportedEnvironment(context, env)
        routes.forEach { r ->
            if (r.points.isNotEmpty()) {
                // 只存起终点，避免列表过长；完整路线存 route 文件
                CampusRunStore.addImportedRoute(context, r)
            }
        }

        val msg = buildString {
            append("导入成功：")
            if (lat != null && lon != null) append("位置(").append("%.5f,%.5f".format(lat, lon)).append(") ")
            append("WiFi $wifis · 蓝牙 $bles · 基站 $cells · 路线 ${routes.size}")
        }
        ImportResult(true, msg, env, routes)
    }.getOrElse { ImportResult(false, "导入失败：${it.message}") }

    private fun parsePoints(pointsJson: String): List<Pair<Double, Double>> = runCatching {
        val arr = json.parseToJsonElement(pointsJson).jsonArray
        arr.mapNotNull { el ->
            val o = el.jsonObject
            val la = o["lat"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val ln = o["lng"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            la to ln
        }
    }.getOrDefault(emptyList())
}
