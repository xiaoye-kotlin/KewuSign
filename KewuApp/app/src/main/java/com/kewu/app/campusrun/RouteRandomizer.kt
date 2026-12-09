/*
 * 校园跑科技 —— 路线平滑 + 每次跑步的随机偏差
 *
 * 只处理 UI/配置里的 WGS84 点序列，不写 hook：
 *   1. 手绘点先做 RDP 抽稀，避免几百个点塞进配置；
 *   2. 每次开始时按 seed 生成一条沿路线法线方向的平滑扰动曲线，让每次轨迹略有不同；
 *   3. 闭环路线保持首尾重合，仍然会被源码 RoutePath 识别成闭环循环。
 */
package com.kewu.app.campusrun

import com.vincenthzr.locationspoofer.utils.CoordinateUtils.LatLng
import com.vincenthzr.locationspoofer.utils.GeoMath
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

object RouteRandomizer {

    fun isClosedRoute(points: List<Pair<Double, Double>>, thresholdM: Double = 5.0): Boolean {
        if (points.size < 3) return false
        val a = points.first()
        val b = points.last()
        return GeoMath.distance(LatLng(a.first, a.second), LatLng(b.first, b.second)) <= thresholdM
    }

    fun distanceMeters(points: List<Pair<Double, Double>>): Double {
        if (points.size < 2) return 0.0
        var total = 0.0
        for (i in 1 until points.size) {
            total += GeoMath.distance(
                LatLng(points[i - 1].first, points[i - 1].second),
                LatLng(points[i].first, points[i].second),
            )
        }
        return total
    }

    /**
     * Ramer–Douglas–Peucker 抽稀。手绘时会产生大量点，这里按“偏离直线的米数”保留关键点。
     */
    fun simplify(points: List<Pair<Double, Double>>, toleranceM: Double = 3.0): List<Pair<Double, Double>> {
        if (points.size <= 2 || toleranceM <= 0.0) return points
        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.size - 1] = true

        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.addLast(0 to points.size - 1)
        while (stack.isNotEmpty()) {
            val (start, end) = stack.removeLast()
            if (end - start < 2) continue
            var maxDist = -1.0
            var maxIndex = start
            for (i in start + 1 until end) {
                val d = distanceToSegment(points[i], points[start], points[end])
                if (d > maxDist) {
                    maxDist = d
                    maxIndex = i
                }
            }
            if (maxDist > toleranceM) {
                keep[maxIndex] = true
                stack.addLast(start to maxIndex)
                stack.addLast(maxIndex to end)
            }
        }
        return points.filterIndexed { index, _ -> keep[index] }
    }

    /**
     * 给路线叠加平滑的横向偏差。不是逐点随机跳，而是多周期正弦叠加，
     * 所以看起来像真人跑步左右微调，而不是锯齿状噪点。
     */
    fun applyRunDeviation(
        points: List<Pair<Double, Double>>,
        seed: Long,
        maxDeviationM: Double,
    ): List<Pair<Double, Double>> {
        if (points.size < 2 || maxDeviationM <= 0.0) return points

        val rnd = Random(seed)
        val phase1 = rnd.nextDouble() * 2 * PI
        val phase2 = rnd.nextDouble() * 2 * PI
        val phase3 = rnd.nextDouble() * 2 * PI
        val period1 = 18.0 + rnd.nextDouble() * 22.0
        val period2 = 55.0 + rnd.nextDouble() * 45.0
        val period3 = 130.0 + rnd.nextDouble() * 80.0
        val amplitude = maxDeviationM * (0.75 + 0.25 * rnd.nextDouble())

        val cumulative = DoubleArray(points.size)
        for (i in 1 until points.size) {
            cumulative[i] = cumulative[i - 1] + GeoMath.distance(
                LatLng(points[i - 1].first, points[i - 1].second),
                LatLng(points[i].first, points[i].second),
            )
        }

        val result = ArrayList<Pair<Double, Double>>(points.size)
        for (i in points.indices) {
            val prev = points[maxOf(0, i - 1)]
            val next = points[minOf(points.size - 1, i + 1)]
            if (prev == next) {
                result += points[i]
                continue
            }
            val bearing = GeoMath.bearing(LatLng(prev.first, prev.second), LatLng(next.first, next.second))
            val d = cumulative[i]
            val offset = amplitude * (
                0.58 * sin(2 * PI * d / period1 + phase1) +
                    0.28 * sin(2 * PI * d / period2 + phase2) +
                    0.14 * sin(2 * PI * d / period3 + phase3)
                )
            val moved = GeoMath.destination(
                LatLng(points[i].first, points[i].second),
                bearing + 90.0,
                offset,
            )
            result += moved.lat to moved.lng
        }

        // 闭环必须首尾严格重合，否则源码 RoutePath 会判成非闭环来回走。
        if (isClosedRoute(points)) result[result.lastIndex] = result.first()
        return result
    }

    private fun distanceToSegment(
        p: Pair<Double, Double>,
        a: Pair<Double, Double>,
        b: Pair<Double, Double>,
    ): Double {
        val latRad = Math.toRadians((a.first + b.first) / 2.0)
        val ax = a.second * 111320.0 * cos(latRad)
        val ay = a.first * 110540.0
        val bx = b.second * 111320.0 * cos(latRad)
        val by = b.first * 110540.0
        val px = p.second * 111320.0 * cos(latRad)
        val py = p.first * 110540.0
        val dx = bx - ax
        val dy = by - ay
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 0.0) return kotlin.math.hypot(px - ax, py - ay)
        val t = (((px - ax) * dx + (py - ay) * dy) / lenSq).coerceIn(0.0, 1.0)
        val cx = ax + t * dx
        val cy = ay + t * dy
        return kotlin.math.hypot(px - cx, py - cy)
    }
}
