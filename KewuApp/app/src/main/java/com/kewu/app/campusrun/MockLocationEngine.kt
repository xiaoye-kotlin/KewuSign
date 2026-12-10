/*
 * 校园跑科技 —— 定位状态与路线几何工具
 *
 * 【重要 · 反封号】本对象刻意不再调用 addTestProvider / setTestProviderLocation。
 * 原因：Android 标准模拟位置通道会给 Location 打上 isFromMockProvider=true，并让系统把本 App
 * 记录为「模拟位置应用」，闪动校园的易盾风控一查这个标志即可判定作弊并封号。
 *
 * 真正的定位注入完全由原版源码模块 com.vincenthzr.locationspoofer.xposed.LocationHooker
 * 在 system_server 层 hook 返回假 Location 完成（该路径 mock=false，与原版行为一致，不封号）。
 * 本对象只保留：
 *   1) isRunning / lastError 供 UI 展示运行状态；
 *   2) distanceMeters / bearingBetween / interpolate 供路线几何计算；
 * start/moveTo/stop 变为空操作，所有既有调用点无需改动。
 */
package com.kewu.app.campusrun

object MockLocationEngine {

    /** 模拟会话的逻辑运行状态（供 UI 展示；不再代表 test provider 注入）。 */
    @Volatile
    var isRunning: Boolean = false
        private set

    /** 保留字段以兼容既有调用点；恒为 null。 */
    @Volatile
    var lastError: String? = null
        private set

    /** 保留字段以兼容既有调用点；真实感抖动由源码 MotionRealism 负责。 */
    @Volatile var jitterEnabled: Boolean = false

    /** 空操作：定位由源码 hook 负责。 */
    fun start(
        context: android.content.Context,
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        speed: Float = 0f,
        bearing: Float = 0f,
    ): Result<Unit> {
        isRunning = true
        lastError = null
        return Result.success(Unit)
    }

    /** 空操作：定位由源码 hook 负责。 */
    fun moveTo(
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        speed: Float = 0f,
        bearing: Float = 0f,
    ): Result<Unit> {
        isRunning = true
        return Result.success(Unit)
    }

    /** 空操作：定位由源码 hook 负责。 */
    fun stop() {
        isRunning = false
        lastError = null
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
