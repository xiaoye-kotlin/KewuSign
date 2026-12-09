/*
 * 校园跑科技 —— 本地存储（科技选择 / 收藏点 / 模拟参数）
 *
 * 全部落 SharedPreferences，不引入任何数据库或 UI 依赖。
 */
package com.kewu.app.campusrun

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class FavoriteSpot(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

/** 科技模式：campus_run = 校园跑科技；sign = 随地签科技。 */
enum class TechMode(val key: String, val label: String, val desc: String) {
    CampusRun("campus_run", "校园跑科技", "模拟位置与路线，用于校园跑步打卡"),
    Sign("sign", "随地签科技", "学习通签到 / 代签 / 课程管理");

    companion object {
        fun of(key: String?): TechMode? = entries.firstOrNull { it.key == key }
    }
}

object CampusRunStore {
    private const val PREF = "campus_run_prefs"
    private const val KEY_MODE = "tech_mode"
    private const val KEY_REMEMBER = "remember_choice"
    private const val KEY_FAVORITES = "favorites"
    private const val KEY_INTERVAL = "interval_ms"
    private const val KEY_ACCURACY = "accuracy_m"
    private const val KEY_SPEED = "speed_kmh"
    private const val KEY_CUSTOM_ROUTES = "custom_routes"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    // ── 科技选择 ──
    fun getMode(context: Context): TechMode? =
        TechMode.of(prefs(context).getString(KEY_MODE, null))

    fun setMode(context: Context, mode: TechMode) {
        prefs(context).edit().putString(KEY_MODE, mode.key).apply()
    }

    fun isRememberChoice(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REMEMBER, false)

    fun setRememberChoice(context: Context, remember: Boolean) {
        prefs(context).edit().putBoolean(KEY_REMEMBER, remember).apply()
    }

    // ── 收藏点 ──
    fun getFavorites(context: Context): List<FavoriteSpot> {
        val raw = prefs(context).getString(KEY_FAVORITES, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<FavoriteSpot>>(raw)
        }.getOrDefault(emptyList())
    }

    fun addFavorite(context: Context, name: String, latitude: Double, longitude: Double): FavoriteSpot {
        val spot = FavoriteSpot(System.currentTimeMillis(), name.ifBlank { "未命名地点" }, latitude, longitude)
        saveFavorites(context, getFavorites(context) + spot)
        return spot
    }

    fun removeFavorite(context: Context, id: Long) {
        saveFavorites(context, getFavorites(context).filterNot { it.id == id })
    }

    private fun saveFavorites(context: Context, list: List<FavoriteSpot>) {
        prefs(context).edit().putString(KEY_FAVORITES, json.encodeToString(list)).apply()
    }

    // ── 模拟参数 ──
    fun getIntervalMs(context: Context): Long = prefs(context).getLong(KEY_INTERVAL, 1000L)
    fun setIntervalMs(context: Context, value: Long) {
        prefs(context).edit().putLong(KEY_INTERVAL, value.coerceIn(200L, 5000L)).apply()
    }

    fun getAccuracy(context: Context): Float = prefs(context).getFloat(KEY_ACCURACY, 5f)
    fun setAccuracy(context: Context, value: Float) {
        prefs(context).edit().putFloat(KEY_ACCURACY, value.coerceIn(1f, 50f)).apply()
    }

    fun getSpeedKmh(context: Context): Float = prefs(context).getFloat(KEY_SPEED, 8f)
    fun setSpeedKmh(context: Context, value: Float) {
        prefs(context).edit().putFloat(KEY_SPEED, value.coerceIn(1f, 30f)).apply()
    }

    // ── 配速（秒/公里）：界面显示 4'37'' ──
    fun getPaceSeconds(context: Context): Int = prefs(context).getInt("pace_sec", 0)
    fun setPaceSeconds(context: Context, sec: Int) {
        prefs(context).edit().putInt("pace_sec", sec.coerceIn(180, 1800)).apply()
    }

    // ── 环境模拟开关 ──
    fun isMockWifi(context: Context) = prefs(context).getBoolean("mock_wifi", true)
    fun setMockWifi(context: Context, v: Boolean) = prefs(context).edit().putBoolean("mock_wifi", v).apply()
    fun isMockCell(context: Context) = prefs(context).getBoolean("mock_cell", true)
    fun setMockCell(context: Context, v: Boolean) = prefs(context).edit().putBoolean("mock_cell", v).apply()
    fun isMockBluetooth(context: Context) = prefs(context).getBoolean("mock_ble", true)
    fun setMockBluetooth(context: Context, v: Boolean) = prefs(context).edit().putBoolean("mock_ble", v).apply()
    fun isJitter(context: Context) = prefs(context).getBoolean("jitter", true)
    fun setJitter(context: Context, v: Boolean) = prefs(context).edit().putBoolean("jitter", v).apply()

    // ── 运动真实度（源码 MotionRealism / AltitudeModel / SensorStepHooker 直接读取）──
    /** 0=关闭 1=低 2=中 3=高；默认中等，确保速度/步频/海拔不是完全直线 */
    fun getRealismLevel(context: Context): Int = prefs(context).getInt("realism_level", 2)
    fun setRealismLevel(context: Context, v: Int) =
        prefs(context).edit().putInt("realism_level", v.coerceIn(0, 3)).apply()

    /** 速度浮动百分比 0~30，源码上限 30 */
    fun getSpeedFluctuationPct(context: Context): Int = prefs(context).getInt("speed_fluctuation_pct", 10)
    fun setSpeedFluctuationPct(context: Context, v: Int) =
        prefs(context).edit().putInt("speed_fluctuation_pct", v.coerceIn(0, 30)).apply()

    /** 海拔起伏幅度（米），源码 RouteEngine.realisticAltitude 读取 */
    fun getAltitudeVariationM(context: Context): Double =
        prefs(context).getInt("altitude_variation_m", 3).toDouble()
    fun setAltitudeVariationM(context: Context, v: Double) =
        prefs(context).edit().putInt("altitude_variation_m", v.coerceIn(0.0, 30.0).toInt()).apply()

    fun isStepSimulation(context: Context) = prefs(context).getBoolean("enable_step_simulation", true)
    fun setStepSimulation(context: Context, v: Boolean) =
        prefs(context).edit().putBoolean("enable_step_simulation", v).apply()

    /** 每次开始路线时叠加的随机横向偏差上限（米） */
    fun getRouteDeviationM(context: Context): Double =
        prefs(context).getFloat("route_deviation_m", 3f).toDouble()
    fun setRouteDeviationM(context: Context, v: Double) =
        prefs(context).edit().putFloat("route_deviation_m", v.coerceIn(0.0, 12.0).toFloat()).apply()
    fun getAltitude(context: Context): Double = prefs(context).getFloat("altitude", 0f).toDouble()
    fun setAltitude(context: Context, v: Double) = prefs(context).edit().putFloat("altitude", v.toFloat()).apply()
    fun getSatellites(context: Context): Int = prefs(context).getInt("satellites", 12)
    fun setSatellites(context: Context, v: Int) = prefs(context).edit().putInt("satellites", v.coerceIn(0, 40)).apply()
    fun getTargetPackage(context: Context): String =
        prefs(context).getString("target_pkg", "com.huachenjie.shandong_school") ?: "com.huachenjie.shandong_school"
    fun setTargetPackage(context: Context, v: String) = prefs(context).edit().putString("target_pkg", v).apply()

    // ── 导入的环境数据 ──
    fun saveImportedEnvironment(context: Context, env: ImportedEnvironment) {
        prefs(context).edit()
            .putInt("env_wifi", env.wifiCount)
            .putInt("env_ble", env.bluetoothCount)
            .putInt("env_cell", env.cellCount)
            .putBoolean("mock_wifi", env.mockWifi)
            .putBoolean("mock_cell", env.mockCell)
            .putBoolean("mock_ble", env.mockBluetooth)
            .putBoolean("jitter", env.jitter)
            .putFloat("altitude", env.altitude.toFloat())
            .putInt("satellites", env.satellites)
            .putString("map_engine", env.mapEngine)
            .apply()
    }

    fun getEnvCounts(context: Context): Triple<Int, Int, Int> = Triple(
        prefs(context).getInt("env_wifi", 0),
        prefs(context).getInt("env_ble", 0),
        prefs(context).getInt("env_cell", 0),
    )

    fun getMapEngine(context: Context): String = prefs(context).getString("map_engine", "AMAP") ?: "AMAP"

    fun getCoordMode(context: Context): String = prefs(context).getString("coord_mode", "auto") ?: "auto"
    fun setCoordMode(context: Context, mode: String) = prefs(context).edit().putString("coord_mode", mode).apply()

    // ── 导入的路线（完整点序列）──
    @Serializable
    data class StoredRoute(val name: String, val points: List<List<Double>>)

    fun addImportedRoute(context: Context, route: ImportedRoute) {
        val list = getImportedRoutes(context).toMutableList()
        list.removeAll { it.name == route.name }
        list += StoredRoute(route.name, route.points.map { listOf(it.first, it.second) })
        prefs(context).edit().putString("imported_routes", json.encodeToString(list)).apply()
    }

    fun getImportedRoutes(context: Context): List<StoredRoute> {
        val raw = prefs(context).getString("imported_routes", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<StoredRoute>>(raw) }.getOrDefault(emptyList())
    }

    fun clearImportedRoutes(context: Context) {
        prefs(context).edit().remove("imported_routes").apply()
    }

    // ── 手绘 / 点选保存的自定义路线 ──
    fun addCustomRoute(context: Context, name: String, points: List<Pair<Double, Double>>): StoredRoute {
        val route = StoredRoute(name.ifBlank { "未命名路线" }, points.map { listOf(it.first, it.second) })
        val list = getCustomRoutes(context).toMutableList()
        list.removeAll { it.name == route.name }
        list += route
        prefs(context).edit().putString(KEY_CUSTOM_ROUTES, json.encodeToString(list)).apply()
        return route
    }

    fun getCustomRoutes(context: Context): List<StoredRoute> {
        val raw = prefs(context).getString(KEY_CUSTOM_ROUTES, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<StoredRoute>>(raw) }.getOrDefault(emptyList())
    }

    fun removeCustomRoute(context: Context, name: String) {
        val list = getCustomRoutes(context).filterNot { it.name == name }
        prefs(context).edit().putString(KEY_CUSTOM_ROUTES, json.encodeToString(list)).apply()
    }

    // ── 环境明细（WiFi / 蓝牙 / 基站）──
    fun saveEnvironment(context: Context, env: CampusEnvironment) {
        prefs(context).edit().putString("environment", json.encodeToString(env)).apply()
    }

    fun getEnvironment(context: Context): CampusEnvironment {
        val raw = prefs(context).getString("environment", null) ?: return CampusEnvironment()
        return runCatching { json.decodeFromString<CampusEnvironment>(raw) }
            .getOrDefault(CampusEnvironment())
    }

    fun clearEnvironment(context: Context) {
        prefs(context).edit().remove("environment").apply()
    }
}
