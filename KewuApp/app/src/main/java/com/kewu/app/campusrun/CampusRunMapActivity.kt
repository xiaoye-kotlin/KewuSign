/*
 * 校园跑科技 —— 地图选点页（coui + 液态玻璃外壳 + 百度地图）
 *
 * 只做一件事：在地图上点一下取一个坐标，确认后回传给调用方。
 * 坐标系：百度地图是 BD09，模拟定位需要 WGS84，这里做 BD09→GCJ02→WGS84 的标准换算。
 */
package com.kewu.app.campusrun

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import androidx.compose.ui.viewinterop.AndroidView
import com.baidu.mapapi.SDKInitializer
import com.baidu.mapapi.map.BaiduMap
import com.baidu.mapapi.map.BitmapDescriptorFactory
import com.baidu.mapapi.map.MapStatusUpdateFactory
import com.baidu.mapapi.map.MapView
import com.baidu.mapapi.map.MapPoi
import com.baidu.mapapi.map.MarkerOptions
import com.baidu.mapapi.model.LatLng
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.theme.COUITheme
import com.kewu.app.kewuui.KewuBlue
import com.kewu.app.kewuui.KewuPrimaryButton
import com.kewu.app.kewuui.KewuTheme
import com.kewu.app.kewuui.KewuTopBar
import com.kewu.app.kewuui.kewuAppContext
import com.kewu.app.kewuui.kewuCardColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class CampusRunMapActivity : ComponentActivity() {

    private var mapView: MapView? = null
    private var picked: Pair<Double, Double>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        kewuAppContext = applicationContext
        runCatching { SDKInitializer.initialize(applicationContext) }

        setContent {
            KewuTheme {
                MapPickScreen(
                    onCreateView = { ctx ->
                        MapView(ctx).also { mapView = it }
                    },
                    onPicked = { lat, lon -> picked = lat to lon },
                    onConfirm = {
                        val p = picked
                        if (p != null) {
                            setResult(
                                Activity.RESULT_OK,
                                Intent().putExtra("lat", p.first).putExtra("lon", p.second),
                            )
                            finish()
                        }
                    },
                    onCancel = { finish() },
                )
            }
        }
    }

    override fun onResume() { super.onResume(); mapView?.onResume() }
    override fun onPause() { mapView?.onPause(); super.onPause() }
    override fun onDestroy() { mapView?.onDestroy(); super.onDestroy() }
}

@Composable
private fun MapPickScreen(
    onCreateView: (Context) -> MapView,
    onPicked: (Double, Double) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val cs = COUITheme.colorScheme
    val context = LocalContext.current
    var pickedLabel by remember { mutableStateOf("点击地图任意位置取坐标") }
    var hasPick by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        KewuTopBar(title = "地图选点", subtitle = "点一下地图即可取点", onBack = onCancel)

        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp)) {
            AndroidView(
                factory = { ctx ->
                    onCreateView(ctx).apply {
                        map.isMyLocationEnabled = false
                        map.uiSettings.isRotateGesturesEnabled = false
                        map.setOnMapClickListener(object : BaiduMap.OnMapClickListener {
                            override fun onMapClick(latLng: LatLng?) {
                                val point = latLng ?: return
                                map.clear()
                                map.addOverlay(
                                    MarkerOptions()
                                        .position(point)
                                        .icon(pinIcon()),
                                )
                                val (wLat, wLon) = bd09ToWgs84(point.latitude, point.longitude)
                                onPicked(wLat, wLon)
                                pickedLabel = "%.6f, %.6f".format(wLat, wLon)
                                hasPick = true
                            }

                            override fun onMapPoiClick(poi: MapPoi?) = Unit
                        })
                        map.setMapStatus(
                            MapStatusUpdateFactory.newLatLngZoom(LatLng(39.915, 116.404), 15f),
                        )
                    }
                },
                onRelease = { it.removeAllViews() },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(12.dp).navigationBarsPadding(),
            cornerRadius = 20.dp,
            colors = kewuCardColors(),
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    if (hasPick) "已选坐标（WGS84）" else "尚未选点",
                    fontSize = 12.sp,
                    color = cs.onSurfaceSecondary,
                )
                Spacer(Modifier.height(3.dp))
                Text(pickedLabel, fontSize = 15.sp, color = cs.onSurface)
                Spacer(Modifier.height(12.dp))
                KewuPrimaryButton(
                    "使用这个坐标",
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = hasPick,
                )
            }
        }
    }
}

/** 代码自绘的定位标记（不依赖 drawable，避免资源被裁剪后 icon 为 null 崩溃）。 */
private fun pinIcon(): com.baidu.mapapi.map.BitmapDescriptor {
    val size = 64
    val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    paint.color = android.graphics.Color.parseColor("#1450C8")
    canvas.drawCircle(size / 2f, size / 2f, size / 2.6f, paint)
    paint.color = android.graphics.Color.WHITE
    canvas.drawCircle(size / 2f, size / 2f, size / 8f, paint)
    return com.baidu.mapapi.map.BitmapDescriptorFactory.fromBitmap(bmp)
}


