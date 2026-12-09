/*
 * 校园跑科技 —— 自定义路线地图编辑器
 *
 * 手势方案（百度地图 8.0.0 原生回调）：
 *   VIEW  ：所有手势归地图，单指平移、双指缩放/平移都最顺滑。
 *   DRAW  ：单指拖动只更新一条临时 Polyline，松手才提交 Compose 状态，不 clear/不改视野；
 *           单指平移由 onMapScroll 拦截，双指平移/捏合放行给地图。
 *   POINT ：只有“轻点”才落点；按下后滑动超过阈值不加点，滑动本身交给地图平移。
 *   双指  ：pointerCount > 1 时跳过绘制，平移和缩放全部由地图原生处理。
 */
package com.kewu.app.campusrun

import android.graphics.Point as AndroidPoint
import android.view.MotionEvent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.baidu.mapapi.SDKInitializer
import com.baidu.mapapi.map.BaiduMap
import com.baidu.mapapi.map.MapStatus
import com.baidu.mapapi.map.MapStatusUpdateFactory
import com.baidu.mapapi.map.MapView
import com.baidu.mapapi.map.MarkerOptions
import com.baidu.mapapi.map.OverlayOptions
import com.baidu.mapapi.map.Polyline
import com.baidu.mapapi.map.PolylineOptions
import com.baidu.mapapi.model.LatLng
import com.baidu.mapapi.model.LatLngBounds
enum class RouteEditMode { VIEW, DRAW, POINT }

@Composable
fun RouteEditorMap(
    points: List<Pair<Double, Double>>,
    onPointsChange: (List<Pair<Double, Double>>) -> Unit,
    mode: RouteEditMode,
    modifier: Modifier = Modifier,
    height: Dp? = 280.dp,
    focus: Pair<Double, Double>? = null,
    focusKey: Long = 0L,
) {
    val holder = remember { arrayOfNulls<MapView>(1) }
    val modeRef = remember { mutableStateOf(mode) }
    val pointerCountRef = remember { mutableStateOf(1) }
    val draftRef = remember {
        mutableStateOf<MutableList<Pair<Double, Double>>>(ArrayList(points))
    }
    val draftOverlayRef = remember { mutableStateOf<Polyline?>(null) }
    val changeRef = remember { mutableStateOf<(List<Pair<Double, Double>>) -> Unit>({}) }
    val skipFitRef = remember { mutableStateOf(false) }

    val mapModifier = if (height == null) {
        modifier.fillMaxSize()
    } else {
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(18.dp))
    }

    AndroidView(
        modifier = mapModifier,
        factory = { ctx ->
            if (!SDKInitializer.isInitialized()) {
                runCatching { SDKInitializer.initialize(ctx.applicationContext) }
            }
            val mapView = MapView(ctx).apply {
                map.mapType = BaiduMap.MAP_TYPE_NORMAL
                map.uiSettings.isCompassEnabled = false
                map.uiSettings.setRotateGesturesEnabled(false)
                map.uiSettings.setOverlookingGesturesEnabled(false)
                // 平移始终开启：VIEW 单指平移，编辑模式单指由手势回调拦截，双指平移放行。
                map.uiSettings.setScrollGesturesEnabled(true)
                map.uiSettings.setZoomGesturesEnabled(true)
                map.uiSettings.setDoubleClickZoomEnabled(true)
                map.uiSettings.setTwoTouchClickZoomEnabled(true)
                onCreate(ctx, null)
                onResume()
            }
            holder[0] = mapView

            mapView.map.setOnMapTouchListener { event ->
                pointerCountRef.value = event.pointerCount
                handleEditorTouch(
                    event = event,
                    map = mapView.map,
                    mode = modeRef.value,
                    draftRef = draftRef,
                    changeRef = changeRef,
                    skipFitRef = skipFitRef,
                    overlayRef = draftOverlayRef,
                )
            }

            // POINT 模式用百度原生点击回调：只有真正的 click 才落点，滑动地图绝不误加。
            mapView.map.setOnMapClickListener(object : BaiduMap.OnMapClickListener {
                override fun onMapClick(latLng: LatLng) {
                    if (modeRef.value == RouteEditMode.POINT) {
                        val p = bd09ToWgs84(latLng.latitude, latLng.longitude)
                        draftRef.value.add(p)
                        commitDraft(draftRef.value, changeRef, skipFitRef)
                    }
                }

                override fun onMapPoiClick(poi: com.baidu.mapapi.map.MapPoi) = Unit
            })

            mapView.map.setOnMapGestureListener(object : BaiduMap.onMapGestureListener {
                override fun onMapScroll(
                    start: AndroidPoint,
                    end: AndroidPoint,
                    curStatus: MapStatus,
                ): Boolean = blockGesture(modeRef.value, pointerCountRef.value)

                override fun onMapDoubleTouch(point: AndroidPoint, curStatus: MapStatus): Boolean = false

                override fun onMapTwoClick(
                    p1: AndroidPoint,
                    p2: AndroidPoint,
                    curStatus: MapStatus,
                ): Boolean = false

                override fun onMapKneading(
                    p1: AndroidPoint,
                    p2: AndroidPoint,
                    curStatus: MapStatus,
                ): Boolean = false

                override fun onMapOverLooking(
                    p1: AndroidPoint,
                    p2: AndroidPoint,
                    curStatus: MapStatus,
                ): Boolean = false

                override fun onMapFling(
                    event: MotionEvent,
                    velocityX: Float,
                    velocityY: Float,
                    curStatus: MapStatus,
                ): Boolean = blockGesture(modeRef.value, pointerCountRef.value)

                override fun onMapStatusChangeFinish(status: MapStatus) = Unit
            })
            mapView
        },
        update = { mapView ->
            modeRef.value = mode
            changeRef.value = onPointsChange
            if (points != draftRef.value.toList()) {
                draftRef.value = ArrayList(points)
                draftOverlayRef.value = null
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

    // focusKey 递增即使经纬度相同也会重新定位；避免“定位自身”点了没反应。
    LaunchedEffect(focusKey) {
        val target = focus ?: return@LaunchedEffect
        val map = holder[0]?.map ?: return@LaunchedEffect
        val bd = wgs84ToBd09(target.first, target.second)
        runCatching {
            map.animateMapStatus(
                MapStatusUpdateFactory.newLatLngZoom(LatLng(bd.first, bd.second), 17f),
            )
        }
    }

    LaunchedEffect(points) {
        val map = holder[0]?.map ?: return@LaunchedEffect
        val skipFit = skipFitRef.value
        skipFitRef.value = false

        map.clear()
        draftOverlayRef.value = null
        val bd = points.map { wgs84ToBd09(it.first, it.second) }
        if (bd.isEmpty()) return@LaunchedEffect

        val options = mutableListOf<OverlayOptions>()
        if (bd.size >= 2) {
            options += PolylineOptions()
                .points(bd.map { LatLng(it.first, it.second) })
                .width(14)
                .color(android.graphics.Color.parseColor("#FF1450C8"))
        }
        val step = maxOf(1, bd.size / 12)
        bd.indices.filter { it % step == 0 || it == bd.lastIndex }.forEach { i ->
            options += MarkerOptions()
                .position(LatLng(bd[i].first, bd[i].second))
                .icon(circleIcon(android.graphics.Color.parseColor("#1450C8")))
        }
        options += MarkerOptions()
            .position(LatLng(bd.first().first, bd.first().second))
            .icon(circleIcon(android.graphics.Color.parseColor("#2FBF71")))
        if (bd.size > 1 && bd.first() != bd.last()) {
            options += MarkerOptions()
                .position(LatLng(bd.last().first, bd.last().second))
                .icon(circleIcon(android.graphics.Color.parseColor("#E5484D")))
        }
        map.addOverlays(options)

        // 内部绘制提交后保持当前视野；外部加载路线才自动缩放到全貌。
        if (!skipFit) {
            if (bd.size >= 2) {
                val builder = LatLngBounds.Builder()
                bd.forEach { builder.include(LatLng(it.first, it.second)) }
                runCatching {
                    map.animateMapStatus(
                        MapStatusUpdateFactory.newLatLngBounds(builder.build(), 100, 100),
                    )
                }
            } else {
                runCatching {
                    map.animateMapStatus(
                        MapStatusUpdateFactory.newLatLngZoom(
                            LatLng(bd.first().first, bd.first().second),
                            17f,
                        ),
                    )
                }
            }
        }
    }
}

/** true = 监听器拦截手势；false = 放行给百度地图（平移/缩放生效）。 */
private fun blockGesture(mode: RouteEditMode, pointerCount: Int): Boolean =
    mode != RouteEditMode.VIEW && pointerCount < 2

private fun handleEditorTouch(
    event: MotionEvent,
    map: BaiduMap,
    mode: RouteEditMode,
    draftRef: MutableState<MutableList<Pair<Double, Double>>>,
    changeRef: MutableState<(List<Pair<Double, Double>>) -> Unit>,
    skipFitRef: MutableState<Boolean>,
    overlayRef: MutableState<Polyline?>,
) {
    // POINT 模式由百度原生 OnMapClickListener 处理，滑动地图不会误加点。
    if (mode != RouteEditMode.DRAW) return
    // 双指缩放/平移完全交给地图，绝不产生绘制点。
    if (event.pointerCount > 1) return

    when (event.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
            val p = pointFromScreen(map, event) ?: return
            if (shouldAppend(draftRef.value, p)) {
                draftRef.value.add(p)
                drawDraftOverlay(map, draftRef.value, overlayRef)
            }
        }

        MotionEvent.ACTION_MOVE -> {
            val p = pointFromScreen(map, event) ?: return
            if (shouldAppend(draftRef.value, p)) {
                draftRef.value.add(p)
                // 只改一条临时折线，不触发 Compose 重组，所以不会卡/抽搐。
                drawDraftOverlay(map, draftRef.value, overlayRef)
            }
        }

        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
            commitDraft(draftRef.value, changeRef, skipFitRef)
        }
    }
}


private fun shouldAppend(
    draft: List<Pair<Double, Double>>,
    p: Pair<Double, Double>,
): Boolean = draft.isEmpty() || RouteRandomizer.distanceMeters(listOf(draft.last(), p)) >= 5.0

private fun commitDraft(
    draft: MutableList<Pair<Double, Double>>,
    changeRef: MutableState<(List<Pair<Double, Double>>) -> Unit>,
    skipFitRef: MutableState<Boolean>,
) {
    skipFitRef.value = true
    changeRef.value(draft.toList())
}

private fun drawDraftOverlay(
    map: BaiduMap,
    draft: List<Pair<Double, Double>>,
    overlayRef: MutableState<Polyline?>,
) {
    if (draft.isEmpty()) return
    val bdPoints = draft.map { wgs84ToBd09(it.first, it.second) }
        .map { LatLng(it.first, it.second) }
    val existing = overlayRef.value
    if (existing == null) {
        overlayRef.value = map.addOverlay(
            PolylineOptions()
                .points(bdPoints)
                .width(14)
                .color(android.graphics.Color.parseColor("#FF1450C8")),
        ) as? Polyline
    } else {
        runCatching { existing.points = bdPoints }
    }
}

private fun pointFromScreen(map: BaiduMap, event: MotionEvent): Pair<Double, Double>? = runCatching {
    val screen = map.projection.fromScreenLocation(
        AndroidPoint(event.x.toInt(), event.y.toInt()),
    )
    bd09ToWgs84(screen.latitude, screen.longitude)
}.getOrNull()
