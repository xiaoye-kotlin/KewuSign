/*
 * 校园跑科技 —— 四个 tab 的 coui 界面
 * 全部控件：coui Card / Text / TextButton / Switch / Slider / TextField，无任何其它 UI 风格。
 */
package com.kewu.app.campusrun

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Slider
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import com.kewu.app.kewuui.KewuBlue
import com.kewu.app.kewuui.KewuCardGroup
import com.kewu.app.kewuui.KewuGreen
import com.kewu.app.kewuui.KewuHapticKind
import com.kewu.app.kewuui.KewuPrimaryButton
import com.kewu.app.kewuui.KewuSectionTitle
import com.kewu.app.kewuui.KewuTag
import com.kewu.app.kewuui.coui.Switch
import com.kewu.app.kewuui.coui.TextButton
import com.kewu.app.kewuui.coui.TextField
import com.kewu.app.kewuui.kewuHaptic

private fun fmt(v: Double): String = "%.6f".format(v)

/** 452 秒 → 7'32'' */
fun formatPace(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "${s / 60}'${"%02d".format(s % 60)}''"
}

/** 配速换算车速：秒/公里 → km/h */
fun paceToKmh(seconds: Int): Float = if (seconds <= 0) 8f else (3600f / seconds)

/** 位置页 */
@Composable
fun LocationTab(
    pointName: String,
    latitude: Double,
    longitude: Double,
    running: Boolean,
    message: String?,
    favorites: List<FavoriteSpot>,
    rootStatus: RootStatus,
    lsposedOk: Boolean,
    lsposedDetail: String,
    targetPackage: String,
    envCounts: Triple<Int, Int, Int>,
    onPick: (FavoriteSpot) -> Unit,
    onOpenMap: () -> Unit,
    onLocateSelf: () -> Unit,
    onImport: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onRecheckRoot: () -> Unit,
    onOpenLsposed: () -> Unit,
) {
    val cs = COUITheme.colorScheme
    KewuSectionTitle("当前模拟点")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape)
                        .background(if (running) KewuGreen.copy(alpha = 0.16f) else cs.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (running) "●" else "○",
                        fontSize = 16.sp,
                        color = if (running) KewuGreen else cs.onSurfaceSecondary,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(pointName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                    Text(
                        "${fmt(latitude)}, ${fmt(longitude)}",
                        fontSize = 12.sp,
                        color = cs.onSurfaceSecondary,
                    )
                }
                KewuTag(
                    text = if (running) "模拟中" else "未开始",
                    color = if (running) KewuGreen.copy(alpha = 0.18f) else cs.surfaceVariant,
                    contentColor = if (running) KewuGreen else cs.onSurfaceSecondary,
                )
            }
            Spacer(Modifier.height(14.dp))
            if (running) {
                KewuPrimaryButton("停止模拟", onClick = onStop, modifier = Modifier.fillMaxWidth(), danger = true)
            } else {
                KewuPrimaryButton("开始模拟此位置", onClick = onStart, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KewuPrimaryButton("地图选点", onClick = onOpenMap, modifier = Modifier.weight(1f))
                KewuPrimaryButton("定位自身", onClick = onLocateSelf, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            KewuPrimaryButton("导入环境数据", onClick = onImport, modifier = Modifier.fillMaxWidth())
        }
    }

    message?.let {
        Text(
            it,
            fontSize = 12.sp,
            color = cs.onSurfaceSecondary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("模块状态")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            StatusRow(
                "Root",
                if (rootStatus.rooted) "已授权" else "未授权",
                rootStatus.detail,
                if (rootStatus.rooted) KewuGreen else cs.error,
            )
            Spacer(Modifier.height(10.dp))
            StatusRow(
                "LSPosed",
                if (lsposedOk) "可用" else "未就绪",
                lsposedDetail,
                if (lsposedOk) KewuGreen else cs.error,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KewuPrimaryButton("重新检测", onClick = onRecheckRoot, modifier = Modifier.weight(1f))
                KewuPrimaryButton("打开 LSPosed", onClick = onOpenLsposed, modifier = Modifier.weight(1f))
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("已导入环境")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KewuTag("WiFi ${envCounts.first}", KewuBlue.copy(alpha = 0.14f), KewuBlue)
                KewuTag("蓝牙 ${envCounts.second}", KewuGreen.copy(alpha = 0.14f), KewuGreen)
                KewuTag("基站 ${envCounts.third}", cs.tertiaryContainer, cs.primary)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                if (envCounts.first + envCounts.second + envCounts.third == 0)
                    "还没有导入数据，点上方「导入环境数据」选择导出的 JSON"
                else "环境数据已就绪，模拟时会一并发布给目标 App",
                fontSize = 12.sp,
                color = cs.onSurfaceSecondary,
            )
        }
    }

    if (favorites.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        KewuSectionTitle("快捷收藏")
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(6.dp)) {
                favorites.take(3).forEach { spot ->
                    TextButton(
                        onClick = { kewuHaptic(KewuHapticKind.Tick); onPick(spot) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                                Text(spot.name, fontSize = 14.sp, color = cs.onSurface)
                                Text(fmt(spot.latitude), fontSize = 11.sp, color = cs.onSurfaceSecondary)
                            }
                            Text("使用", fontSize = 12.sp, color = KewuBlue)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String, detail: String, color: Color) {
    val cs = COUITheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, color = cs.onSurface)
            Text(detail, fontSize = 11.sp, color = cs.onSurfaceSecondary, lineHeight = 16.sp)
        }
        Text(value, fontSize = 13.sp, color = color, fontWeight = FontWeight.Medium)
    }
}

/** 路线页：起点 → 终点，按配速插值移动 */
@Composable
fun RouteTab(
    from: FavoriteSpot?,
    to: FavoriteSpot?,
    favorites: List<FavoriteSpot>,
    importedRoutes: List<CampusRunStore.StoredRoute>,
    customRoutes: List<CampusRunStore.StoredRoute>,
    editorPoints: List<Pair<Double, Double>>,
    editMode: RouteEditMode,
    routeName: String,
    routeDeviationM: Double,
    paceSeconds: Int,
    onPaceChange: (Int) -> Unit,
    progress: Float,
    running: Boolean,
    track: List<Pair<Double, Double>>,
    current: Pair<Double, Double>?,
    onPickFrom: (FavoriteSpot) -> Unit,
    onPickTo: (FavoriteSpot) -> Unit,
    onLoadRoute: (CampusRunStore.StoredRoute) -> Unit,
    onEditorPointsChange: (List<Pair<Double, Double>>) -> Unit,
    onEditModeChange: (RouteEditMode) -> Unit,
    onRouteNameChange: (String) -> Unit,
    onRouteDeviationChange: (Double) -> Unit,
    onSaveCustomRoute: () -> Unit,
    onDeleteCustomRoute: (CampusRunStore.StoredRoute) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val cs = COUITheme.colorScheme
    KewuSectionTitle("轨迹预览")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            RouteMapCard(
                track = track,
                current = current,
            )
            if (track.isEmpty()) {
                Text(
                    "选好起终点或加载一条导入路线后，这里会画出完整轨迹",
                    fontSize = 11.sp,
                    color = cs.onSurfaceSecondary,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("自定义路线（全屏编辑）")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                "${editorPoints.size} 个点 · ${"%.0f".format(RouteRandomizer.distanceMeters(editorPoints))} 米" +
                    if (RouteRandomizer.isClosedRoute(editorPoints)) " · 闭环循环" else " · 到终点后往返",
                fontSize = 13.sp,
                color = cs.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KewuPrimaryButton(
                    "手绘路线",
                    onClick = { kewuHaptic(KewuHapticKind.Tick); onEditModeChange(RouteEditMode.DRAW) },
                    modifier = Modifier.weight(1f),
                )
                KewuPrimaryButton(
                    "点选路线",
                    onClick = { kewuHaptic(KewuHapticKind.Tick); onEditModeChange(RouteEditMode.POINT) },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "进入后地图全屏，支持双指缩放；不会在列表里误滑。",
                fontSize = 11.sp,
                color = cs.onSurfaceSecondary,
            )
            Spacer(Modifier.height(12.dp))
            TextField(
                value = routeName,
                onValueChange = onRouteNameChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("给这条路线起个名字", fontSize = 12.sp, color = cs.onSurfaceSecondary) },
            )
            Spacer(Modifier.height(8.dp))
            KewuPrimaryButton(
                "保存为我的路线",
                onClick = onSaveCustomRoute,
                modifier = Modifier.fillMaxWidth(),
                enabled = editorPoints.size >= 2,
            )
            Spacer(Modifier.height(10.dp))
            Text("每次跑步的随机偏差 ${"%.1f".format(routeDeviationM)} 米", fontSize = 12.sp, color = cs.onSurface)
            Slider(
                value = routeDeviationM.toFloat(),
                onValueChange = { onRouteDeviationChange(it.toDouble()) },
                valueRange = 0f..12f,
            )
            Text(
                "0 = 完全按路线；数值越大，每次跑步左右微调越明显（最大 12 米）。",
                fontSize = 11.sp,
                color = cs.onSurfaceSecondary,
            )
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("路线")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            RouteLine("起点", from?.name ?: "未选择", from?.let { "${fmt(it.latitude)}, ${fmt(it.longitude)}" })
            Spacer(Modifier.height(10.dp))
            RouteLine("终点", to?.name ?: "未选择", to?.let { "${fmt(it.latitude)}, ${fmt(it.longitude)}" })
            if (track.size >= 2 || (from != null && to != null)) {
                Spacer(Modifier.height(10.dp))
                // 有导入轨迹时按整条轨迹累计，否则按起终点直线
                val total = if (track.size >= 2) {
                    track.zipWithNext().sumOf { (a, b) ->
                        MockLocationEngine.distanceMeters(a.first, a.second, b.first, b.second)
                    }
                } else {
                    MockLocationEngine.distanceMeters(
                        from!!.latitude, from.longitude, to!!.latitude, to.longitude,
                    )
                }
                val kmh = paceToKmh(paceSeconds)
                val eta = if (kmh > 0) total / (kmh / 3.6f) else 0.0
                Text(
                    "全程 ${"%.0f".format(total)} 米 · 约 ${"%.0f".format(eta)} 秒",
                    fontSize = 12.sp,
                    color = cs.onSurfaceSecondary,
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("跑步配速")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(formatPace(paceSeconds), fontSize = 40.sp, fontWeight = FontWeight.Bold, color = KewuBlue)
                Spacer(Modifier.width(10.dp))
                Text(
                    "/km · ${"%.1f".format(paceToKmh(paceSeconds))} km/h",
                    fontSize = 12.sp,
                    color = cs.onSurfaceSecondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Slider(
                value = paceSeconds.toFloat(),
                onValueChange = { onPaceChange(it.toInt()) },
                valueRange = 180f..900f,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("3'00''", fontSize = 10.sp, color = cs.onSurfaceSecondary)
                Text("15'00''", fontSize = 10.sp, color = cs.onSurfaceSecondary)
            }
        }
    }

    if (importedRoutes.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        KewuSectionTitle("导入的路线（${importedRoutes.size}）")
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                importedRoutes.forEach { route ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(route.name, fontSize = 14.sp, color = cs.onSurface)
                            Text("${route.points.size} 个点", fontSize = 11.sp, color = cs.onSurfaceSecondary)
                        }
                        TextButton(onClick = { kewuHaptic(KewuHapticKind.Tick); onLoadRoute(route) }) {
                            Text("加载", fontSize = 12.sp, color = KewuBlue)
                        }
                    }
                }
            }
        }
    }

    if (customRoutes.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        KewuSectionTitle("我的路线（${customRoutes.size}）")
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                customRoutes.forEach { route ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(route.name, fontSize = 14.sp, color = cs.onSurface)
                            Text("${route.points.size} 个点 · 每次自动微调", fontSize = 11.sp, color = cs.onSurfaceSecondary)
                        }
                        TextButton(onClick = { kewuHaptic(KewuHapticKind.Tick); onLoadRoute(route) }) {
                            Text("加载", fontSize = 12.sp, color = KewuBlue)
                        }
                        TextButton(onClick = { onDeleteCustomRoute(route) }) {
                            Text("删除", fontSize = 12.sp, color = cs.error)
                        }
                    }
                }
            }
        }
    }

    if (favorites.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        KewuSectionTitle("从收藏里选择")
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(8.dp)) {
                favorites.forEach { spot ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(spot.name, fontSize = 14.sp, color = cs.onSurface)
                            Text(fmt(spot.latitude), fontSize = 11.sp, color = cs.onSurfaceSecondary)
                        }
                        TextButton(onClick = { kewuHaptic(KewuHapticKind.Tick); onPickFrom(spot) }) {
                            Text("起点", fontSize = 12.sp, color = KewuBlue)
                        }
                        TextButton(onClick = { kewuHaptic(KewuHapticKind.Tick); onPickTo(spot) }) {
                            Text("终点", fontSize = 12.sp, color = KewuBlue)
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (running) {
            Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                Box(
                    Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                        .background(cs.surfaceVariant),
                ) {
                    Box(
                        Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(8.dp)
                            .clip(RoundedCornerShape(4.dp)).background(KewuBlue),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("进度 ${(progress * 100).toInt()}%", fontSize = 12.sp, color = cs.onSurfaceSecondary)
            }
            KewuPrimaryButton("停止路线", onClick = onStop, modifier = Modifier.fillMaxWidth(), danger = true)
        } else {
            KewuPrimaryButton("开始路线模拟", onClick = onStart, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun RouteLine(label: String, name: String, coord: String?) {
    val cs = COUITheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        KewuTag(text = label, color = cs.primary.copy(alpha = 0.14f), contentColor = cs.primary)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 14.sp, color = cs.onSurface)
            coord?.let { Text(it, fontSize = 11.sp, color = cs.onSurfaceSecondary) }
        }
    }
}

/** 收藏页 */
@Composable
fun FavoritesTab(
    favorites: List<FavoriteSpot>,
    importedRoutes: List<CampusRunStore.StoredRoute>,
    onApply: (FavoriteSpot) -> Unit,
    onDelete: (FavoriteSpot) -> Unit,
    onAddCurrent: () -> Unit,
    onDeleteImportedRoutes: () -> Unit,
) {
    val cs = COUITheme.colorScheme
    KewuSectionTitle("收藏地点")
    if (favorites.isEmpty()) {
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("还没有收藏地点", fontSize = 14.sp, color = cs.onSurfaceSecondary)
                Spacer(Modifier.height(6.dp))
                Text("在位置页选好点后，点下方按钮即可收藏", fontSize = 11.sp, color = cs.onSurfaceSecondary)
            }
        }
    } else {
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(6.dp)) {
                favorites.forEach { spot ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { kewuHaptic(KewuHapticKind.Tick); onApply(spot) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                Text(spot.name, fontSize = 14.sp, color = cs.onSurface)
                                Text(
                                    "${fmt(spot.latitude)}, ${fmt(spot.longitude)}",
                                    fontSize = 11.sp,
                                    color = cs.onSurfaceSecondary,
                                )
                            }
                        }
                        TextButton(onClick = { onDelete(spot) }) {
                            Text("删除", fontSize = 12.sp, color = cs.error)
                        }
                    }
                }
            }
        }
    }

    if (importedRoutes.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        KewuSectionTitle("导入的路线")
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                importedRoutes.forEach {
                    Text("· ${it.name}（${it.points.size} 点）", fontSize = 13.sp, color = cs.onSurface)
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDeleteImportedRoutes) {
                    Text("清空导入的路线", fontSize = 12.sp, color = cs.error)
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Column(Modifier.padding(horizontal = 16.dp)) {
        KewuPrimaryButton("收藏当前坐标", onClick = onAddCurrent, modifier = Modifier.fillMaxWidth())
    }
}

/** 设置页 */
@Composable
fun SettingsTab(
    accuracy: Float,
    interval: Long,
    paceSeconds: Int,
    rememberChoice: Boolean,
    mockWifi: Boolean,
    mockCell: Boolean,
    mockBluetooth: Boolean,
    jitter: Boolean,
    realismLevel: Int,
    speedFluctuationPct: Int,
    altitudeVariationM: Double,
    stepSimulation: Boolean,
    altitude: Double,
    satellites: Int,
    targetPackage: String,
    joystickEnabled: Boolean,
    coordMode: String,
    onCoordMode: (String) -> Unit,
    onAccuracy: (Float) -> Unit,
    onInterval: (Long) -> Unit,
    onRememberChoice: (Boolean) -> Unit,
    onMockWifi: (Boolean) -> Unit,
    onMockCell: (Boolean) -> Unit,
    onMockBluetooth: (Boolean) -> Unit,
    onJitter: (Boolean) -> Unit,
    onRealismLevel: (Int) -> Unit,
    onSpeedFluctuation: (Int) -> Unit,
    onAltitudeVariation: (Double) -> Unit,
    onStepSimulation: (Boolean) -> Unit,
    onAltitude: (Double) -> Unit,
    onSatellites: (Int) -> Unit,
    onTargetPackage: (String) -> Unit,
    onJoystickChange: (Boolean) -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onSwitchToSign: () -> Unit,
    onBackToChoice: () -> Unit,
) {
    val cs = COUITheme.colorScheme
    KewuSectionTitle("模拟参数")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            SettingSlider("定位精度 ${"%.0f".format(accuracy)} 米", accuracy, 1f..30f) { onAccuracy(it) }
            Spacer(Modifier.height(10.dp))
            SettingSlider("刷新间隔 ${interval} ms", interval.toFloat(), 200f..5000f) { onInterval(it.toLong()) }
            Spacer(Modifier.height(10.dp))
            Text("当前配速 ${formatPace(paceSeconds)}", fontSize = 14.sp, color = cs.onSurface)
            Text("在「路线」页调整", fontSize = 11.sp, color = cs.onSurfaceSecondary)
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("环境模拟")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            ToggleRow("模拟 WiFi 扫描", mockWifi, onMockWifi)
            ToggleRow("模拟基站信息", mockCell, onMockCell)
            ToggleRow("模拟蓝牙信标", mockBluetooth, onMockBluetooth)
            Spacer(Modifier.height(8.dp))
            SettingSlider("海拔 ${"%.0f".format(altitude)} 米", altitude.toFloat(), 0f..3000f) { onAltitude(it.toDouble()) }
            Spacer(Modifier.height(6.dp))
            SettingSlider("卫星数 $satellites", satellites.toFloat(), 0f..40f) { onSatellites(it.toInt()) }
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("人类跑步真实度")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            val levelName = listOf("关闭", "低", "中", "高").getOrElse(realismLevel) { "中" }
            Text("运动真实度：$levelName", fontSize = 14.sp, color = cs.onSurface)
            Slider(
                value = realismLevel.toFloat(),
                onValueChange = { onRealismLevel(it.toInt()) },
                valueRange = 0f..3f,
            )
            Text(
                "同时影响速度、步频、海拔和加速度波形，避免匀速直线运动。",
                fontSize = 11.sp,
                color = cs.onSurfaceSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Text("速度波动 $speedFluctuationPct%", fontSize = 14.sp, color = cs.onSurface)
            Slider(
                value = speedFluctuationPct.toFloat(),
                onValueChange = { onSpeedFluctuation(it.toInt()) },
                valueRange = 0f..30f,
            )
            Spacer(Modifier.height(8.dp))
            Text("海拔起伏 ${"%.0f".format(altitudeVariationM)} 米", fontSize = 14.sp, color = cs.onSurface)
            Slider(
                value = altitudeVariationM.toFloat(),
                onValueChange = { onAltitudeVariation(it.toDouble()) },
                valueRange = 0f..20f,
            )
            Spacer(Modifier.height(8.dp))
            ToggleRow("模拟计步与加速度传感器", stepSimulation, onStepSimulation)
            ToggleRow("坐标抖动（每次读取微调）", jitter, onJitter)
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("坐标输出")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text("目标 App 读到的坐标系", fontSize = 14.sp, color = cs.onSurface)
            Text("自动：百度→BD09，高德/腾讯→GCJ02，其它→WGS84", fontSize = 11.sp, color = cs.onSurfaceSecondary)
            Spacer(Modifier.height(8.dp))
            listOf("auto" to "自动识别", "wgs84" to "WGS84", "gcj02" to "GCJ02", "bd09" to "BD09").forEach { (key, label) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, fontSize = 14.sp, color = cs.onSurface, modifier = Modifier.weight(1f))
                    Switch(coordMode == key, onCheckedChange = { if (it) onCoordMode(key) })
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("模块作用域")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("目标 App 包名", fontSize = 14.sp, color = cs.onSurface)
            Text(
                targetPackage,
                fontSize = 12.sp,
                color = cs.onSurfaceSecondary,
                modifier = Modifier.padding(top = 3.dp, bottom = 8.dp),
            )
            KewuPrimaryButton(
                "恢复默认（闪动校园）",
                onClick = { onTargetPackage("com.huachenjie.shandong_school") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "改包名后需要在 LSPosed 里重新勾选作用域并重启目标 App。",
                fontSize = 11.sp,
                color = cs.onSurfaceSecondary,
            )
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("悬浮摇杆")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("悬浮摇杆", fontSize = 15.sp, color = cs.onSurface)
                    Text("在闪动校园里直接拖动摇杆微调位置", fontSize = 11.sp, color = cs.onSurfaceSecondary)
                }
                Switch(joystickEnabled, onCheckedChange = onJoystickChange)
            }
            Spacer(Modifier.height(8.dp))
            KewuPrimaryButton("授予悬浮窗权限", onClick = onOpenOverlaySettings, modifier = Modifier.fillMaxWidth())
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("系统准备")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                "未 root 时可用系统「开发者选项 → 选择模拟位置信息应用」的 mock provider；" +
                        "要对付检测（闪动校园会查 mock 标志），请用 LSPosed 启用本模块。",
                fontSize = 12.sp,
                color = cs.onSurfaceSecondary,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(8.dp))
            KewuPrimaryButton("打开开发者选项", onClick = onOpenDeveloperOptions, modifier = Modifier.fillMaxWidth())
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("科技切换")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("下次不再询问", fontSize = 15.sp, color = cs.onSurface)
                    Text("启动时直接进入上次的科技", fontSize = 11.sp, color = cs.onSurfaceSecondary)
                }
                Switch(rememberChoice, onCheckedChange = onRememberChoice)
            }
            Spacer(Modifier.height(10.dp))
            KewuPrimaryButton("切换到随地签科技", onClick = onSwitchToSign, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onBackToChoice, modifier = Modifier.fillMaxWidth()) {
                Text("重新选择科技", fontSize = 14.sp, color = KewuBlue)
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val cs = COUITheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 14.sp, color = cs.onSurface, modifier = Modifier.weight(1f))
        Switch(checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val cs = COUITheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 14.sp, color = cs.onSurface)
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

/** 环境页：WiFi / 蓝牙 / 基站明细（来自导入数据） */
@Composable
fun EnvironmentTab(
    environment: CampusEnvironment,
    mockWifi: Boolean,
    mockCell: Boolean,
    mockBluetooth: Boolean,
    onMockWifi: (Boolean) -> Unit,
    onMockCell: (Boolean) -> Unit,
    onMockBluetooth: (Boolean) -> Unit,
    onImport: () -> Unit,
    onExport: () -> Unit,
    onClear: () -> Unit,
) {
    val cs = COUITheme.colorScheme
    KewuSectionTitle("环境模拟开关")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("模拟 WiFi 扫描", fontSize = 14.sp, color = cs.onSurface, modifier = Modifier.weight(1f))
                Switch(mockWifi, onCheckedChange = onMockWifi)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("模拟基站信息", fontSize = 14.sp, color = cs.onSurface, modifier = Modifier.weight(1f))
                Switch(mockCell, onCheckedChange = onMockCell)
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("模拟蓝牙信标", fontSize = 14.sp, color = cs.onSurface, modifier = Modifier.weight(1f))
                Switch(mockBluetooth, onCheckedChange = onMockBluetooth)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    KewuSectionTitle("数据概览")
    KewuCardGroup {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(environment.summary(), fontSize = 15.sp, color = cs.onSurface)
            Spacer(Modifier.height(6.dp))
            Text(
                if (environment.isEmpty) "尚未导入，点下面按钮选择导出的 JSON" else "已就绪，模拟时按这些明细伪造环境",
                fontSize = 12.sp,
                color = cs.onSurfaceSecondary,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KewuPrimaryButton("导入", onClick = onImport, modifier = Modifier.weight(1f))
                KewuPrimaryButton("导出", onClick = onExport, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            KewuPrimaryButton("清空数据", onClick = onClear, modifier = Modifier.fillMaxWidth(), danger = true)
        }
    }

    if (environment.wifis.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        KewuSectionTitle("WiFi（${environment.wifis.size}）")
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                environment.wifis.take(20).forEach { w ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(w.ssid.ifBlank { "(隐藏网络)" }, fontSize = 13.sp, color = cs.onSurface)
                            Text(w.bssid, fontSize = 10.sp, color = cs.onSurfaceSecondary)
                        }
                        Text("${w.level} dBm", fontSize = 11.sp, color = cs.onSurfaceSecondary)
                    }
                }
            }
        }
    }

    if (environment.bles.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        KewuSectionTitle("蓝牙信标（${environment.bles.size}）")
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                environment.bles.take(20).forEach { b ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(b.name.ifBlank { "(未命名信标)" }, fontSize = 13.sp, color = cs.onSurface)
                            Text(b.address, fontSize = 10.sp, color = cs.onSurfaceSecondary)
                        }
                        Text("${b.rssi} dBm", fontSize = 11.sp, color = cs.onSurfaceSecondary)
                    }
                }
            }
        }
    }

    if (environment.cells.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        KewuSectionTitle("基站（${environment.cells.size}）")
        KewuCardGroup {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                environment.cells.take(20).forEach { c ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${c.type} · ${if (c.registered) "主服务小区" else "邻区"}", fontSize = 13.sp, color = cs.onSurface)
                            Text(c.cellKey, fontSize = 10.sp, color = cs.onSurfaceSecondary)
                        }
                        Text("${c.dbm} dBm", fontSize = 11.sp, color = cs.onSurfaceSecondary)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
}
