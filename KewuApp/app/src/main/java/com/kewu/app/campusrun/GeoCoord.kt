/*
 * 校园跑科技 —— 坐标转换（WGS84 ⇄ GCJ02 ⇄ BD09）
 * 地图 SDK 用 BD09，系统定位用 WGS84，两边转换都走这里，避免各写一份。
 */
package com.kewu.app.campusrun

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val PI_VAL = Math.PI
private const val A_VAL = 6378245.0
private const val EE = 0.00669342162296594323
private const val X_PI = PI_VAL * 3000.0 / 180.0

private fun outOfChina(lat: Double, lon: Double): Boolean =
    lon < 72.004 || lon > 137.8347 || lat < 0.8293 || lat > 55.8271

private fun transformLat(x: Double, y: Double): Double {
    var ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
    ret += (20.0 * sin(6.0 * x * PI_VAL) + 20.0 * sin(2.0 * x * PI_VAL)) * 2.0 / 3.0
    ret += (20.0 * sin(y * PI_VAL) + 40.0 * sin(y / 3.0 * PI_VAL)) * 2.0 / 3.0
    ret += (160.0 * sin(y / 12.0 * PI_VAL) + 320 * sin(y * PI_VAL / 30.0)) * 2.0 / 3.0
    return ret
}

private fun transformLon(x: Double, y: Double): Double {
    var ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
    ret += (20.0 * sin(6.0 * x * PI_VAL) + 20.0 * sin(2.0 * x * PI_VAL)) * 2.0 / 3.0
    ret += (20.0 * sin(x * PI_VAL) + 40.0 * sin(x / 3.0 * PI_VAL)) * 2.0 / 3.0
    ret += (150.0 * sin(x / 12.0 * PI_VAL) + 300.0 * sin(x / 30.0 * PI_VAL)) * 2.0 / 3.0
    return ret
}

fun wgs84ToGcj02(lat: Double, lon: Double): Pair<Double, Double> {
    if (outOfChina(lat, lon)) return lat to lon
    val dLat = transformLat(lon - 105.0, lat - 35.0)
    val dLon = transformLon(lon - 105.0, lat - 35.0)
    val radLat = lat / 180.0 * PI_VAL
    var magic = sin(radLat)
    magic = 1 - EE * magic * magic
    val sqrtMagic = sqrt(magic)
    val mgLat = lat + (dLat * 180.0) / ((A_VAL * (1 - EE)) / (magic * sqrtMagic) * PI_VAL)
    val mgLon = lon + (dLon * 180.0) / (A_VAL / sqrtMagic * cos(radLat) * PI_VAL)
    return mgLat to mgLon
}

/**
 * GCJ-02 → WGS84（迭代反解）。
 * 用于把源码 RouteEngine 算出的 GCJ-02 坐标换算回 App 地图/系统 mock 使用的 WGS84。
 */
fun gcj02ToWgs84(lat: Double, lon: Double): Pair<Double, Double> {
    if (outOfChina(lat, lon)) return lat to lon
    val (mgLat, mgLon) = wgs84ToGcj02(lat, lon)
    var wgsLat = lat * 2.0 - mgLat
    var wgsLon = lon * 2.0 - mgLon
    repeat(4) {
        val (gLat, gLon) = wgs84ToGcj02(wgsLat, wgsLon)
        wgsLat += lat - gLat
        wgsLon += lon - gLon
    }
    return wgsLat to wgsLon
}

fun gcj02ToBd09(lat: Double, lon: Double): Pair<Double, Double> {
    val z = sqrt(lat * lat + lon * lon) + 0.00002 * sin(lat * X_PI)
    val theta = atan2(lat, lon) + 0.000003 * cos(lon * X_PI)
    return (z * sin(theta) + 0.006) to (z * cos(theta) + 0.0065)
}

/** WGS84 → BD09（百度地图直接可用）。 */
fun wgs84ToBd09(lat: Double, lon: Double): Pair<Double, Double> {
    val (gcjLat, gcjLon) = wgs84ToGcj02(lat, lon)
    return gcj02ToBd09(gcjLat, gcjLon)
}

/** BD09 → GCJ02（百度地图选点反解）。 */
fun bd09ToGcj02(bdLat: Double, bdLon: Double): Pair<Double, Double> {
    val x = bdLon - 0.0065
    val y = bdLat - 0.006
    val z = sqrt(x * x + y * y) - 0.00002 * sin(y * X_PI)
    val theta = atan2(y, x) - 0.000003 * cos(x * X_PI)
    return (z * sin(theta)) to (z * cos(theta))
}

/** BD09 → WGS84（地图编辑器把百度坐标转回 App 内部 WGS84）。 */
fun bd09ToWgs84(bdLat: Double, bdLon: Double): Pair<Double, Double> {
    val (gcjLat, gcjLon) = bd09ToGcj02(bdLat, bdLon)
    return gcj02ToWgs84(gcjLat, gcjLon)
}
