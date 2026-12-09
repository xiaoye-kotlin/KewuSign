/*
 * 校园跑科技 —— 环境数据（WiFi / 蓝牙 / 基站）
 *
 * 导入 location spoofer 的 JSON 后，把三类环境的完整明细存下来：
 *   · 环境页展示
 *   · 之后 Hook 层（WiFi 扫描结果 / 蓝牙广播 / 基站列表）按这些数据伪造
 */
package com.kewu.app.campusrun

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class EnvWifi(
    val bssid: String,
    val ssid: String = "",
    val level: Int = -60,
    val frequency: Int = 2437,
)

@Serializable
data class EnvBle(
    val address: String,
    val name: String = "",
    val rssi: Int = -80,
    val scanRecordHex: String = "",
)

@Serializable
data class EnvCell(
    val cellKey: String,
    val type: String = "LTE",
    val dbm: Int = -95,
    val registered: Boolean = false,
)

@Serializable
data class CampusEnvironment(
    val wifis: List<EnvWifi> = emptyList(),
    val bles: List<EnvBle> = emptyList(),
    val cells: List<EnvCell> = emptyList(),
) {
    val isEmpty: Boolean get() = wifis.isEmpty() && bles.isEmpty() && cells.isEmpty()

    fun summary(): String =
        "WiFi ${wifis.size} · 蓝牙 ${bles.size} · 基站 ${cells.size}"

    /** 供 LSPosed 模块跨进程读取的 JSON。 */
    fun toJson(): String = Json { encodeDefaults = true }.encodeToString(serializer(), this)
}

object CampusEnvironmentStore {

    fun save(context: Context, env: CampusEnvironment) {
        CampusRunStore.saveEnvironment(context, env)
    }

    fun load(context: Context): CampusEnvironment = CampusRunStore.getEnvironment(context)

    fun clear(context: Context) = CampusRunStore.clearEnvironment(context)
}
