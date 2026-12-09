/*
 * 校园跑科技 —— 模拟状态发布通道
 *
 * Hook 代码跑在目标 App（闪动校园）进程里，读不到 Kewu 的私有存储。
 * 这里把「当前模拟状态」放在一个进程内单例里，并通过 exported ContentProvider 暴露成 JSON，
 * Hook 侧每 800ms 拉一次，实现跨进程同步（不需要 root，也不需要写公共目录）。
 */
package com.kewu.app.campusrun

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import org.json.JSONObject

object CampusMockState {
    @Volatile var enabled: Boolean = false
    @Volatile var latitude: Double = 0.0
    @Volatile var longitude: Double = 0.0
    @Volatile var altitude: Double = 0.0
    @Volatile var accuracy: Float = 5f
    @Volatile var speed: Float = 0f
    @Volatile var bearing: Float = 0f
    @Volatile var jitter: Boolean = false
    @Volatile var satellites: Int = 12

    /** 目标 App 作用域包名（默认闪动校园，可在设置里改）。 */
    @Volatile var targetPackage: String = "com.huachenjie.shandong_school"

    /** 环境明细 JSON（WiFi/蓝牙/基站），由 App 在导入后写入，Hook 侧按需拉取。 */
    @Volatile var environmentJson: String = "{}"
    @Volatile var mockWifi: Boolean = true
    @Volatile var mockCell: Boolean = true
    @Volatile var mockBluetooth: Boolean = true

    /** 坐标输出模式：auto / wgs84 / gcj02 / bd09。 */
    @Volatile var coordMode: String = "auto"

    /** 启用的 Hook 分组（逗号分隔）：loc,prov,anti,gnss,wifi,ble。用于排查兼容性。 */
    @Volatile var hookGroups: String = "loc,prov,anti,gnss,wifi,ble"

    /** 进程被杀后恢复上次状态，避免 Provider 读到全 0。 */
    fun load(context: Context) {
        val p = context.applicationContext.getSharedPreferences("campus_mock_state", Context.MODE_PRIVATE)
        if (!p.contains("lat")) return
        enabled = p.getBoolean("enabled", false)
        latitude = p.getString("lat", "0")!!.toDoubleOrNull() ?: 0.0
        longitude = p.getString("lon", "0")!!.toDoubleOrNull() ?: 0.0
        altitude = p.getString("alt", "0")!!.toDoubleOrNull() ?: 0.0
        accuracy = p.getFloat("acc", 5f)
        speed = p.getFloat("spd", 0f)
        bearing = p.getFloat("brg", 0f)
        jitter = p.getBoolean("jitter", false)
        satellites = p.getInt("sat", 12)
        coordMode = p.getString("coord", "auto") ?: "auto"
        hookGroups = p.getString("hookGroups", "loc,prov,anti,gnss,wifi,ble")
            ?: "loc,prov,anti,gnss,wifi,ble"
        targetPackage = p.getString("target", "com.huachenjie.shandong_school")
            ?: "com.huachenjie.shandong_school"
        environmentJson = p.getString("env", "{}") ?: "{}"
        mockWifi = p.getBoolean("mockWifi", true)
        mockCell = p.getBoolean("mockCell", true)
        mockBluetooth = p.getBoolean("mockBle", true)
    }

    fun save(context: Context) {
        context.applicationContext.getSharedPreferences("campus_mock_state", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("enabled", enabled)
            .putString("lat", latitude.toString())
            .putString("lon", longitude.toString())
            .putString("alt", altitude.toString())
            .putFloat("acc", accuracy)
            .putFloat("spd", speed)
            .putFloat("brg", bearing)
            .putBoolean("jitter", jitter)
            .putInt("sat", satellites)
            .putString("coord", coordMode)
            .putString("hookGroups", hookGroups)
            .putString("target", targetPackage)
            .putString("env", environmentJson)
            .putBoolean("mockWifi", mockWifi)
            .putBoolean("mockCell", mockCell)
            .putBoolean("mockBle", mockBluetooth)
            .apply()
        // 同步给模块（root 文件通道）；停止时强制刷新一次
        runCatching { CampusConfigFile.publishThrottled(context, force = !enabled) }
    }

    fun toJson(): String = JSONObject().apply {
        put("enabled", enabled)
        put("lat", latitude)
        put("lon", longitude)
        put("altitude", altitude)
        put("accuracy", accuracy)
        put("speed", speed)
        put("bearing", bearing)
        put("jitter", jitter)
        put("satellites", satellites)
        put("targetPackage", targetPackage)
        put("mockWifi", mockWifi)
        put("mockCell", mockCell)
        put("mockBluetooth", mockBluetooth)
        put("coordMode", coordMode)
        put("hookGroups", hookGroups)
    }.toString()
}

class CampusMockProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        context?.let { CampusMockState.load(it) }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cursor = MatrixCursor(arrayOf("state"))
        val payload = if (uri.lastPathSegment == "env") CampusMockState.environmentJson
        else CampusMockState.toJson()
        cursor.addRow(arrayOf<Any>(payload))
        return cursor
    }

    override fun getType(uri: Uri): String = "application/json"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
