/*
 * 校园跑科技 —— 路线地图卡片
 *
 * 在路线页里直接显示百度地图：画出完整轨迹 + 起点/终点 + 当前模拟位置。
 * 用 AndroidView 承载 MapView，生命周期跟着 Compose 走。
 */
package com.kewu.app.campusrun

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.baidu.mapapi.SDKInitializer
import com.baidu.mapapi.map.BaiduMap
import com.baidu.mapapi.map.BitmapDescriptor
import com.baidu.mapapi.map.BitmapDescriptorFactory
import com.baidu.mapapi.map.MapStatusUpdateFactory
import com.baidu.mapapi.map.MapView
import com.baidu.mapapi.map.Marker
import com.baidu.mapapi.map.MarkerOptions
import com.baidu.mapapi.map.OverlayOptions
import com.baidu.mapapi.map.PolylineOptions
import com.baidu.mapapi.model.LatLng
import com.baidu.mapapi.model.LatLngBounds
import com.baidu.mapapi.map.BitmapDescriptorFactory as BDF

@Composable
fun RouteMapCard(
    track: List<Pair<Double, Double>>,
    current: Pair<Double, Double>?,
    modifier: Modifier = Modifier,
    height: Dp = 220.dp,
) {
    val context = LocalContext.current
    val holder = remember { arrayOfNulls<MapView>(1) }
    val currentMarker = remember { androidx.compose.runtime.mutableStateOf<Marker?>(null) }

    AndroidView(
        modifier = modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(18.dp)),
        factory = { ctx ->
            if (!SDKInitializer.isInitialized()) {
                runCatching { SDKInitializer.initialize(ctx.applicationContext) }
            }
            MapView(ctx).apply {
                map.mapType = BaiduMap.MAP_TYPE_NORMAL
                map.uiSettings.isCompassEnabled = false
                map.uiSettings.isRotateGesturesEnabled = false
                onCreate(ctx, null)
                onResume()
                holder[0] = this
            }
        },
    )

    DisposableEffect(Unit) {
        onDispose {
            holder[0]?.let {
                runCatching { it.onPause() }
                runCatching { it.onDestroy() }
            }
            holder[0] = null
        }
    }

    // 轨迹只在 track 变化时重绘一次（clear + 添加折线），当前位置只移动标记，
    // 否则每秒 clear 重画整条线会让地图掉帧。
    LaunchedEffect(track) {
        val mapView = holder[0] ?: return@LaunchedEffect
        val map = mapView.map ?: return@LaunchedEffect
        map.clear()
        currentMarker.value = null

        val bdTrack = track.map { wgs84ToBd09(it.first, it.second) }
        if (bdTrack.size >= 2) {
            val opts: MutableList<OverlayOptions> = mutableListOf()
            opts += PolylineOptions()
                .points(bdTrack.map { LatLng(it.first, it.second) })
                .width(14)
                .color(android.graphics.Color.parseColor("#FF1450C8"))
            opts += MarkerOptions()
                .position(LatLng(bdTrack.first().first, bdTrack.first().second))
                .icon(circleIcon(android.graphics.Color.parseColor("#2FBF71")))
            opts += MarkerOptions()
                .position(LatLng(bdTrack.last().first, bdTrack.last().second))
                .icon(circleIcon(android.graphics.Color.parseColor("#E5484D")))
            map.addOverlays(opts)

            val builder = LatLngBounds.Builder()
            bdTrack.forEach { builder.include(LatLng(it.first, it.second)) }
            runCatching {
                map.setMapStatus(MapStatusUpdateFactory.newLatLngBounds(builder.build(), 120, 120))
            }
        }
    }

    LaunchedEffect(current) {
        val mapView = holder[0] ?: return@LaunchedEffect
        val map = mapView.map ?: return@LaunchedEffect
        val cur = current ?: return@LaunchedEffect
        val bd = wgs84ToBd09(cur.first, cur.second)
        val pos = LatLng(bd.first, bd.second)
        val existing = currentMarker.value
        if (existing != null) {
            existing.position = pos
        } else {
            val icon = circleIcon(android.graphics.Color.parseColor("#1450C8"))
            val marker = map.addOverlay(
                MarkerOptions().position(pos).icon(icon).zIndex(10),
            ) as? Marker
            currentMarker.value = marker
            if (track.isEmpty()) {
                map.setMapStatus(MapStatusUpdateFactory.newLatLngZoom(pos, 17f))
            }
        }
    }
}

internal fun circleIcon(color: Int): BitmapDescriptor {
    val size = 48
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.color = color
    canvas.drawCircle(size / 2f, size / 2f, size / 2.6f, paint)
    paint.color = android.graphics.Color.WHITE
    canvas.drawCircle(size / 2f, size / 2f, size / 7f, paint)
    return BDF.fromBitmap(bmp)
}
