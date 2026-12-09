/*
 * 校园跑科技（kewu 同款 coui + 液态玻璃）
 *
 * 四个 tab：位置 / 路线 / 收藏 / 设置。
 * 底层用 Android 测试定位提供者做真实位置模拟（无需 Xposed / Root）。
 * 全部控件走 coui（kewuui.coui 兼容层 + coui 原生 Card/Text/Button/Switch），
 * 底部导航为 kewu 液态玻璃胶囊导航，不出现任何其它 UI 风格。
 */
package com.kewu.app.campusrun

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlin.random.Random
import com.vincenthzr.locationspoofer.utils.CoordinateUtils.LatLng
import com.vincenthzr.locationspoofer.utils.GeoMath
import com.vincenthzr.locationspoofer.utils.MotionRealism
import com.vincenthzr.locationspoofer.utils.RoutePath
import com.kewu.app.MainActivity
import com.kewu.app.kewuui.KewuBlue
import com.kewu.app.kewuui.KewuCardGroup
import com.kewu.app.kewuui.KewuGreen
import com.kewu.app.kewuui.KewuHapticKind
import com.kewu.app.kewuui.KewuLiquidGlassNavBar
import com.kewu.app.kewuui.KewuNavItem
import com.kewu.app.kewuui.KewuPrimaryButton
import com.kewu.app.kewuui.KewuPage
import com.kewu.app.kewuui.KewuSectionTitle
import com.kewu.app.kewuui.KewuTag
import com.kewu.app.kewuui.KewuTheme
import com.kewu.app.kewuui.KewuTopBar
import com.kewu.app.kewuui.coui.Switch
import com.kewu.app.kewuui.coui.TextField
import com.kewu.app.kewuui.kewuAppContext
import com.kewu.app.kewuui.kewuCardColors
import com.kewu.app.kewuui.kewuHaptic
import com.kewu.app.kewuui.kewuSlidePassHaptic
import com.kewu.app.kewuui.liquidglass.isLight
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import com.kewu.app.kewuui.liquidglass.rememberGlassBackdrop

private val CAMPUS_NAV_ITEMS = listOf(
    KewuNavItem(0, "位置"),
    KewuNavItem(1, "路线"),
    KewuNavItem(2, "收藏"),
    KewuNavItem(3, "环境"),
    KewuNavItem(4, "设置"),
)

class CampusRunActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        kewuAppContext = applicationContext

        setContent {
            KewuTheme { CampusRunRoot() }
        }
    }

    override fun onDestroy() {
        MockLocationEngine.stop()
        super.onDestroy()
    }
}

@Composable
private fun CampusRunRoot() {
    val context = LocalContext.current
    val cs = COUITheme.colorScheme
    val backdrop = rememberGlassBackdrop()
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(0) }
    var preview by remember { mutableStateOf(0) }
    var previewFloat by remember { mutableStateOf(0f) }
    val tabW = remember { mutableStateOf(0f) }
    val centerAnim = remember { Animatable(0f) }
    var bubbleJob by remember { mutableStateOf<Job?>(null) }

    // ── 模拟状态 ──
    var latitude by remember { mutableStateOf(39.9042) }
    var longitude by remember { mutableStateOf(116.4074) }
    var pointName by remember { mutableStateOf("未选点") }
    var running by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var routeProgress by remember { mutableStateOf(0f) }
    var routeRunning by remember { mutableStateOf(false) }
    /** 路线进行中：禁止普通状态发布重置源码模块的路线起点/开始时间 */
    var routeSessionActive by remember { mutableStateOf(false) }
    var routeJob by remember { mutableStateOf<Job?>(null) }

    var accuracy by remember { mutableStateOf(CampusRunStore.getAccuracy(context)) }
    var interval by remember { mutableStateOf(CampusRunStore.getIntervalMs(context)) }
    var paceSeconds by remember { mutableStateOf(CampusRunStore.getPaceSeconds(context).takeIf { it > 0 } ?: 277) }
    var rememberChoice by remember { mutableStateOf(CampusRunStore.isRememberChoice(context)) }
    var favorites by remember { mutableStateOf(CampusRunStore.getFavorites(context)) }
    var importedRoutes by remember { mutableStateOf(CampusRunStore.getImportedRoutes(context)) }
    var environment by remember { mutableStateOf(CampusEnvironmentStore.load(context)) }
    var activeRoute by remember { mutableStateOf<CampusRunStore.StoredRoute?>(null) }
    var customRoutes by remember { mutableStateOf(CampusRunStore.getCustomRoutes(context)) }
    var editorPoints by remember { mutableStateOf(emptyList<Pair<Double, Double>>()) }
    var editMode by remember { mutableStateOf(RouteEditMode.VIEW) }
    var editorFocus by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var editorFocusKey by remember { mutableStateOf(0L) }
    var routeName by remember { mutableStateOf("我的路线") }
    var routeDeviationM by remember { mutableStateOf(CampusRunStore.getRouteDeviationM(context)) }
    var realismLevel by remember { mutableStateOf(CampusRunStore.getRealismLevel(context)) }
    var speedFluctuationPct by remember { mutableStateOf(CampusRunStore.getSpeedFluctuationPct(context)) }
    var altitudeVariationM by remember { mutableStateOf(CampusRunStore.getAltitudeVariationM(context)) }
    var stepSimulation by remember { mutableStateOf(CampusRunStore.isStepSimulation(context)) }
    var envCounts by remember { mutableStateOf(CampusRunStore.getEnvCounts(context)) }
    var rootStatus by remember { mutableStateOf(RootChecker.check(context)) }
    var lsposed by remember { mutableStateOf(RootChecker.lsposedStatus(context)) }
    var targetPackage by remember { mutableStateOf(CampusRunStore.getTargetPackage(context)) }
    var mockWifi by remember { mutableStateOf(CampusRunStore.isMockWifi(context)) }
    var mockCell by remember { mutableStateOf(CampusRunStore.isMockCell(context)) }
    var mockBle by remember { mutableStateOf(CampusRunStore.isMockBluetooth(context)) }
    var jitter by remember { mutableStateOf(CampusRunStore.isJitter(context)) }
    var altitude by remember { mutableStateOf(CampusRunStore.getAltitude(context)) }
    var satellites by remember { mutableStateOf(CampusRunStore.getSatellites(context)) }
    var joystickEnabled by remember { mutableStateOf(false) }
    var activeRoutePath by remember { mutableStateOf<RoutePath?>(null) }
    var activeRunPath by remember { mutableStateOf(emptyList<Pair<Double, Double>>()) }
    var routeEpoch by remember { mutableStateOf(0L) }
    var routeDistanceBase by remember { mutableStateOf(0.0) }
    var lastTraveled by remember { mutableStateOf(0.0) }
    var lastJoystickPublish by remember { mutableStateOf(0L) }
    var coordMode by remember { mutableStateOf(CampusRunStore.getCoordMode(context)) }

    fun publishMockState(writeSourceConfig: Boolean = true, forcePoint: Boolean = false) {
        CampusMockState.enabled = running
        CampusMockState.latitude = latitude
        CampusMockState.longitude = longitude
        CampusMockState.accuracy = accuracy
        CampusMockState.altitude = altitude
        CampusMockState.speed = paceToKmh(paceSeconds) / 3.6f
        CampusMockState.jitter = jitter
        MockLocationEngine.jitterEnabled = jitter
        CampusMockState.satellites = satellites
        CampusMockState.targetPackage = targetPackage
        CampusMockState.save(context)

        // 路线进行中只更新本地状态/地图，不能重写配置：
        // 原版 MotionController 在 ROUTE 模式下也只在开始、暂停恢复、变速时写一次配置。
        if (!writeSourceConfig) return

        // 按源码模块的格式发布配置（模块入口已换成源码 LocationHooker）
        // 普通定点/摇杆模式不能带 route_points，否则 hook 会误判成路线模式。
        val pts: List<Pair<Double, Double>> = if (routeSessionActive && !forcePoint) {
            activeRoute?.points?.mapNotNull { p ->
                if (p.size >= 2) p[0] to p[1] else null
            } ?: emptyList()
        } else {
            emptyList()
        }
        SourceConfigPublisher.publish(
            context = context,
            latitude = latitude,
            longitude = longitude,
            active = running,
            accuracy = accuracy,
            speed = CampusMockState.speed,
            bearing = CampusMockState.bearing,
            jitter = jitter,
            satellites = satellites,
            altitude = altitude,
            routePoints = pts,
        )
    }
    LaunchedEffect(running, latitude, longitude, accuracy, altitude, paceSeconds, jitter, satellites, targetPackage, routeSessionActive) {
        if (!routeSessionActive) publishMockState()
    }
    LaunchedEffect(environment) {
        CampusMockState.coordMode = coordMode
        CampusMockState.environmentJson = environment.toJson()
        CampusMockState.save(context)
        if (!routeSessionActive) publishMockState()
        CampusMockState.mockWifi = mockWifi
        CampusMockState.mockCell = mockCell
        CampusMockState.mockBluetooth = mockBle
    }

    fun nearestAlongDistance(path: RoutePath, target: LatLng): Double {
        var best = Double.MAX_VALUE
        var bestAlong = 0.0
        var cumulative = 0.0
        for (i in 0 until path.points.size - 1) {
            val a = path.points[i]
            val b = path.points[i + 1]
            val seg = GeoMath.distance(a, b)
            if (seg <= 0.0) continue
            val dA = GeoMath.distance(a, target)
            val dB = GeoMath.distance(b, target)
            val t = ((dA * dA - dB * dB + seg * seg) / (2 * seg * seg)).coerceIn(0.0, 1.0)
            val candidate = LatLng(a.lat + (b.lat - a.lat) * t, a.lng + (b.lng - a.lng) * t)
            val d = GeoMath.distance(candidate, target)
            if (d < best) {
                best = d
                bestAlong = cumulative + seg * t
            }
            cumulative += seg
        }
        return bestAlong
    }

    // 摇杆接管路线：按下暂停路线并切成定点配置，松开后从落点继续跑。
    DisposableEffect(Unit) {
        RouteJoystickBridge.onTakeover = {
            if (routeSessionActive && activeRoutePath != null) {
                latitude = CampusMockState.latitude
                longitude = CampusMockState.longitude
                publishMockState(writeSourceConfig = true, forcePoint = true)
                message = "摇杆接管中：松开后从当前位置继续路线"
            }
        }
        RouteJoystickBridge.onMove = { lat, lon ->
            latitude = lat
            longitude = lon
            val now = System.currentTimeMillis()
            if (now - lastJoystickPublish >= 80L) {
                lastJoystickPublish = now
                publishMockState(writeSourceConfig = true, forcePoint = true)
            } else {
                publishMockState(writeSourceConfig = false)
            }
        }
        RouteJoystickBridge.onRelease = { lat, lon ->
            latitude = lat
            longitude = lon
            val path = activeRoutePath
            if (routeSessionActive && path != null && path.isValid && activeRunPath.size >= 2) {
                val (gLat, gLon) = wgs84ToGcj02(lat, lon)
                val along = nearestAlongDistance(path, LatLng(gLat, gLon))
                routeDistanceBase = along
                routeEpoch = System.currentTimeMillis()
                lastTraveled = along
                publishMockState(writeSourceConfig = false)
                SourceConfigPublisher.publish(
                    context = context,
                    latitude = lat,
                    longitude = lon,
                    active = true,
                    accuracy = accuracy,
                    speed = CampusMockState.speed,
                    bearing = CampusMockState.bearing,
                    jitter = jitter,
                    satellites = satellites,
                    altitude = altitude,
                    routePoints = activeRunPath,
                    startTimestamp = routeEpoch,
                    routeDistanceOffset = along,
                    stopAtDestination = false,
                )
                val alongText = String.format("%.0f", along)
                message = "已回到路线，继续从 $alongText 米处跑"
            } else {
                publishMockState()
            }
        }
        onDispose {
            RouteJoystickBridge.onTakeover = null
            RouteJoystickBridge.onMove = null
            RouteJoystickBridge.onRelease = null
        }
    }

    // 路线起终点（默认用当前点与第一个收藏）
    var routeFrom by remember { mutableStateOf<FavoriteSpot?>(null) }
    var routeTo by remember { mutableStateOf<FavoriteSpot?>(null) }

    // 地图选点结果（WGS84）
    val mapPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            val lat = data?.getDoubleExtra("lat", Double.NaN) ?: Double.NaN
            val lon = data?.getDoubleExtra("lon", Double.NaN) ?: Double.NaN
            if (!lat.isNaN() && !lon.isNaN()) {
                latitude = lat
                longitude = lon
                pointName = "地图选点"
                message = "已选点：${"%.6f".format(lat)}, ${"%.6f".format(lon)}"
                if (running) MockLocationEngine.moveTo(lat, lon, accuracy)
            }
        }
    }

    // 导入环境数据（location spoofer 导出 JSON）
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val result = EnvironmentImporter.importFrom(context, uri)
            message = result.message
            if (result.ok) {
                envCounts = CampusRunStore.getEnvCounts(context)
                importedRoutes = CampusRunStore.getImportedRoutes(context)
                environment = CampusEnvironmentStore.load(context)
                mockWifi = CampusRunStore.isMockWifi(context)
                mockCell = CampusRunStore.isMockCell(context)
                mockBle = CampusRunStore.isMockBluetooth(context)
                jitter = CampusRunStore.isJitter(context)
                altitude = CampusRunStore.getAltitude(context)
                satellites = CampusRunStore.getSatellites(context)
                result.env?.let { env ->
                    if (env.latitude != null && env.longitude != null) {
                        latitude = env.latitude
                        longitude = env.longitude
                        pointName = env.placeName.ifBlank { "导入位置" }
                        if (running) MockLocationEngine.moveTo(latitude, longitude, accuracy)
                    }
                }
            }
        }
    }

    // 导出配置（SAF CreateDocument）
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            EnvironmentExporter.exportTo(context, uri)
                .onSuccess { message = "已导出配置（${it} 字节）" }
                .onFailure { message = "导出失败：${it.message}" }
        }
    }

    val slideBubbleTo: (Float) -> Unit = { target ->
        if (tabW.value > 0f) {
            bubbleJob?.cancel()
            bubbleJob = scope.launch {
                centerAnim.kewuSlidePassHaptic(
                    targetValue = target,
                    tabW = tabW.value,
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
                    perColumn = { kewuHaptic(KewuHapticKind.Tick) },
                )
            }
        }
    }

    LaunchedEffect(tab) {
        preview = tab
        slideBubbleTo(tab * tabW.value + tabW.value / 2f)
    }

    fun refreshFavorites() {
        favorites = CampusRunStore.getFavorites(context)
    }

    fun startMock() {
        routeSessionActive = false
        // root 下自动把自己设为系统模拟位置应用，省掉开发者选项
        if (rootStatus.rooted) {
            RootHelper.grantSelfPermissions(context.packageName)
            RootHelper.grantMockLocation(context.packageName)
        }
        MockLocationEngine.jitterEnabled = jitter
        val speedMs = paceToKmh(paceSeconds) / 3.6f
        // 启动 provider 是 binder 操作，别占主线程；结果回主线程更新 UI
        Thread {
            val result = MockLocationEngine.start(context, latitude, longitude, accuracy, speedMs, 0f)
            scope.launch {
                result.onSuccess {
                    running = true
                    publishMockState()
                    CampusRunService.start(context)
                    message = "已开始模拟：$pointName"
                }.onFailure {
                    running = false
                    message = MockLocationEngine.lastError ?: "启动失败"
                }
            }
        }.start()
    }

    fun stopMock() {
        routeSessionActive = false
        RouteJoystickBridge.driving = false
        activeRoutePath = null
        activeRunPath = emptyList()
        routeJob?.cancel()
        routeRunning = false
        MockLocationEngine.stop()
        CampusRunService.stop(context)
        running = false
        CampusMockState.enabled = false
        message = "已停止模拟"
    }

    /** 编辑器定位自身：同时移动地图视野，并用版本号保证重复定位也能生效。 */
    fun locateEditorSelf() {
        message = "正在读取当前真实位置…"
        SelfLocator.requestOnce(context) { result ->
            result.onSuccess { (lat, lon) ->
                editorFocus = lat to lon
                editorFocusKey += 1
                val latText = String.format("%.6f", lat)
                val lonText = String.format("%.6f", lon)
                message = "地图已定位到：$latText, $lonText"
            }.onFailure {
                message = it.message ?: "定位失败"
            }
        }
    }

    fun startRoute() {
        val totalPath: List<Pair<Double, Double>>
        val label: String
        val route = activeRoute
        if (route != null && route.points.size >= 2) {
            totalPath = route.points.map { it[0] to it[1] }
            label = route.name
        } else {
            val from = routeFrom
            val to = routeTo
            if (from == null || to == null) {
                message = "请先选择路线的起点与终点，或加载一条导入路线"
                return
            }
            totalPath = listOf(from.latitude to from.longitude, to.latitude to to.longitude)
            label = "${from.name} → ${to.name}"
        }

        // 每次开始都生成新的随机种子，把路线做平滑横向扰动；hook 与 UI 用同一份扰动后的点。
        val runSeed = System.nanoTime() xor Random.nextLong()
        val runPath = RouteRandomizer.applyRunDeviation(totalPath, runSeed, routeDeviationM)

        // 与源码模块共用同一套路线几何：配置里是 GCJ-02，RouteEngine 也按 GCJ-02 算距离/方位。
        val gcjPath = runPath.map { (la, ln) ->
            val (gLat, gLon) = wgs84ToGcj02(la, ln)
            LatLng(gLat, gLon)
        }
        val routePath = RoutePath(gcjPath)
        if (!routePath.isValid || routePath.totalDistance < 1.0) {
            message = "路线太短（<1 米）"
            return
        }
        val total = routePath.totalDistance
        val metersPerSecond = (paceToKmh(paceSeconds) / 3.6f).toDouble()
        // 只在开始这一刻固定时间戳；之后由 hook 端按 elapsed * speed 沿路线推算。
        val startTimestamp = System.currentTimeMillis()
        val realism = MotionRealism.session(startTimestamp, realismLevel, speedFluctuationPct)
        activeRunPath = runPath
        activeRoutePath = routePath
        routeEpoch = startTimestamp
        routeDistanceBase = 0.0
        lastTraveled = 0.0

        routeJob?.cancel()
        publishMockState(writeSourceConfig = false)
        val published = SourceConfigPublisher.publish(
            context = context,
            latitude = runPath.first().first,
            longitude = runPath.first().second,
            active = true,
            accuracy = accuracy,
            speed = metersPerSecond.toFloat(),
            bearing = 0f,
            jitter = jitter,
            satellites = satellites,
            altitude = altitude,
            routePoints = runPath,
            startTimestamp = startTimestamp,
            routeDistanceOffset = 0.0,
            stopAtDestination = false,
        )

        routeSessionActive = true
        routeRunning = true
        routeProgress = 0f
        running = true
        routeJob = scope.launch {
            MockLocationEngine.jitterEnabled = jitter
            // binder 调用放后台线程，避免开始模拟时卡顿
            withContext(Dispatchers.Default) {
                MockLocationEngine.start(
                    context, runPath.first().first, runPath.first().second, accuracy,
                    metersPerSecond.toFloat(), 0f,
                )
            }
            while (routeRunning) {
                // 摇杆按下期间完全让位给用户，路线里程冻结。
                if (RouteJoystickBridge.driving) {
                    delay(interval)
                    continue
                }
                val elapsedSec = (System.currentTimeMillis() - routeEpoch).coerceAtLeast(0L) / 1000.0
                // 与源码 RouteEngine 完全相同的行进距离/速度公式（含真实度起伏）
                val traveled = routeDistanceBase + realism.distance(metersPerSecond, elapsedSec)
                lastTraveled = traveled
                val currentSpeed = realism.speed(metersPerSecond, elapsedSec)
                val pos = routePath.positionAt(traveled, false)
                val (wgsLat, wgsLon) = gcj02ToWgs84(pos.lat, pos.lng)

                withContext(Dispatchers.Default) {
                    MockLocationEngine.moveTo(wgsLat, wgsLon, accuracy, currentSpeed.toFloat(), pos.bearing)
                }
                latitude = wgsLat
                longitude = wgsLon

                // 闭环：走完一圈从头再跑；非闭环：到终点后原路往返（与源码 RoutePath 一致）
                val cycle = total * 2
                val inCycle = traveled % cycle
                val along = if (routePath.isClosedLoop) {
                    traveled % total
                } else if (inCycle <= total) inCycle else cycle - inCycle
                routeProgress = (along / total).toFloat().coerceIn(0f, 1f)

                // 只更新 App 本地状态与地图 marker，不重写 hook 配置
                publishMockState(writeSourceConfig = false)
                delay(interval)
            }
            routeRunning = false
        }
        message = if (published) {
            val loop = if (routePath.isClosedLoop) "自动循环，${"%.0f".format(total)} 米/圈" else "到终点后往返，全程 ${"%.0f".format(total)} 米"
            "路线模拟中：$label（$loop；随机偏差 ${"%.1f".format(routeDeviationM)} 米，真实度 ${listOf("关", "低", "中", "高").getOrElse(realismLevel) { "中" }}）"
        } else {
            "路线已启动，但配置写入失败：请确认 LSPosed 服务已绑定"
        }
    }

    Box(Modifier.fillMaxSize()) {
        // 内容层 = 玻璃采样层（layerBackdrop 与采样器是兄弟节点，coui 硬约束）
        Column(
            Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(cs.surface)
                .safeDrawingPadding()
                .padding(bottom = 112.dp),
        ) {
            KewuTopBar(
                title = when (tab) {
                    0 -> "校园跑科技"
                    1 -> "路线模拟"
                    2 -> "收藏地点"
                    3 -> "环境模拟"
                    else -> "设置"
                },
                subtitle = if (running) "模拟中" else "未开始",
                onBack = {
                    // 回到科技选择页
                    context.startActivity(Intent(context, LaunchChoiceActivity::class.java))
                    (context as? ComponentActivity)?.finish()
                },
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 12.dp),
            ) {
                when (tab) {
                    0 -> LocationTab(
                        pointName = pointName,
                        latitude = latitude,
                        longitude = longitude,
                        running = running,
                        message = message,
                        favorites = favorites,
                        rootStatus = rootStatus,
                        lsposedOk = lsposed.installed && lsposed.daemonRunning && lsposed.moduleLoaded,
                        lsposedDetail = lsposed.detail,
                        targetPackage = targetPackage,
                        envCounts = envCounts,
                        onPick = { spot ->
                            pointName = spot.name
                            latitude = spot.latitude
                            longitude = spot.longitude
                            message = "已选点：${spot.name}"
                            if (running) MockLocationEngine.moveTo(latitude, longitude, accuracy)
                        },
                        onOpenMap = {
                            mapPicker.launch(Intent(context, CampusRunMapActivity::class.java))
                        },
                        onLocateSelf = {
                            message = "正在读取当前真实位置…"
                            SelfLocator.requestOnce(context) { result ->
                                result.onSuccess { (lat, lon) ->
                                    latitude = lat
                                    longitude = lon
                                    pointName = "我的位置"
                                    message = "已定位自身：${"%.6f".format(lat)}, ${"%.6f".format(lon)}"
                                    if (running) MockLocationEngine.moveTo(lat, lon, accuracy)
                                    publishMockState()
                                }.onFailure {
                                    message = it.message ?: "定位失败"
                                }
                            }
                        },
                        onImport = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onStart = { startMock() },
                        onStop = { stopMock() },
                        onRecheckRoot = {
                            rootStatus = RootChecker.check(context)
                            lsposed = RootChecker.lsposedStatus(context)
                            message = if (rootStatus.rooted) "Root 已授权" else "未检测到 root"
                        },
                        onOpenLsposed = {
                            val ok = runCatching {
                                context.startActivity(
                                    Intent().setClassName(
                                        "org.lsposed.manager",
                                        "org.lsposed.manager.ui.activity.MainActivity"
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                                true
                            }.getOrDefault(false)
                            if (!ok) message = "未安装 LSPosed 管理器"
                        },
                    )

                    1 -> RouteTab(
                        from = routeFrom,
                        to = routeTo,
                        favorites = favorites,
                        importedRoutes = importedRoutes,
                        customRoutes = customRoutes,
                        editorPoints = editorPoints,
                        editMode = editMode,
                        routeName = routeName,
                        routeDeviationM = routeDeviationM,
                        paceSeconds = paceSeconds,
                        onPaceChange = {
                            paceSeconds = it
                            CampusRunStore.setPaceSeconds(context, it)
                        },
                        progress = routeProgress,
                        running = routeRunning,
                        track = activeRoute?.points?.mapNotNull { p ->
                            if (p.size >= 2) p[0] to p[1] else null
                        } ?: listOfNotNull(
                            routeFrom?.let { it.latitude to it.longitude },
                            routeTo?.let { it.latitude to it.longitude },
                        ),
                        current = latitude to longitude,
                        onPickFrom = { routeFrom = it },
                        onPickTo = { routeTo = it },
                        onLoadRoute = { route ->
                            val pts = route.points
                            if (pts.size >= 2) {
                                val a = pts.first(); val b = pts.last()
                                routeFrom = FavoriteSpot(1, "${route.name} 起点", a[0], a[1])
                                routeTo = FavoriteSpot(2, "${route.name} 终点", b[0], b[1])
                                activeRoute = route
                                editorPoints = pts.mapNotNull { p -> p.getOrNull(0)?.let { la -> p.getOrNull(1)?.let { ln -> la to ln } } }
                                routeName = route.name
                                editMode = RouteEditMode.VIEW
                                routeProgress = 0f
                                message = "已加载路线：${route.name}（${pts.size} 点，按整条轨迹模拟）"
                            }
                        },
                        onEditorPointsChange = { pts ->
                            editorPoints = pts
                            if (pts.size >= 2) {
                                activeRoute = CampusRunStore.StoredRoute(
                                    routeName.ifBlank { "当前编辑路线" },
                                    pts.map { listOf(it.first, it.second) },
                                )
                            }
                        },
                        onEditModeChange = { editMode = it },
                        onRouteNameChange = { routeName = it },
                        onRouteDeviationChange = {
                            routeDeviationM = it
                            CampusRunStore.setRouteDeviationM(context, it)
                        },
                        onSaveCustomRoute = {
                            if (editorPoints.size >= 2) {
                                val saved = CampusRunStore.addCustomRoute(context, routeName, editorPoints)
                                customRoutes = CampusRunStore.getCustomRoutes(context)
                                routeName = saved.name
                                activeRoute = saved
                                editMode = RouteEditMode.VIEW
                                kewuHaptic(KewuHapticKind.Tick)
                                message = "已保存路线「${saved.name}」，${editorPoints.size} 个点，可随时加载"
                            }
                        },
                        onDeleteCustomRoute = { route ->
                            CampusRunStore.removeCustomRoute(context, route.name)
                            customRoutes = CampusRunStore.getCustomRoutes(context)
                            message = "已删除路线「${route.name}」"
                        },
                        onStart = {
                            if (editorPoints.size >= 2 && activeRoute == null) {
                                activeRoute = CampusRunStore.StoredRoute(
                                    routeName.ifBlank { "当前编辑路线" },
                                    editorPoints.map { listOf(it.first, it.second) },
                                )
                            }
                            startRoute()
                        },
                        onStop = {
                            routeSessionActive = false
                            routeRunning = false
                            routeJob?.cancel()
                            MockLocationEngine.stop()
                            CampusRunService.stop(context)
                            running = false
                            CampusMockState.enabled = false
                            message = "路线已停止"
                        },
                    )

                    2 -> FavoritesTab(
                        favorites = favorites,
                        importedRoutes = importedRoutes,
                        onApply = { spot ->
                            pointName = spot.name
                            latitude = spot.latitude
                            longitude = spot.longitude
                            message = "已选点：${spot.name}"
                            if (running) MockLocationEngine.moveTo(latitude, longitude, accuracy)
                        },
                        onDelete = { spot ->
                            CampusRunStore.removeFavorite(context, spot.id)
                            refreshFavorites()
                        },
                        onAddCurrent = {
                            CampusRunStore.addFavorite(context, pointName.ifBlank { "当前点" }, latitude, longitude)
                            refreshFavorites()
                            message = "已收藏当前坐标"
                        },
                        onDeleteImportedRoutes = {
                            CampusRunStore.clearImportedRoutes(context)
                            importedRoutes = emptyList()
                            message = "已清空导入的路线"
                        },
                    )

                    3 -> EnvironmentTab(
                        environment = environment,
                        mockWifi = mockWifi,
                        mockCell = mockCell,
                        mockBluetooth = mockBle,
                        onMockWifi = { mockWifi = it; CampusRunStore.setMockWifi(context, it) },
                        onMockCell = { mockCell = it; CampusRunStore.setMockCell(context, it) },
                        onMockBluetooth = { mockBle = it; CampusRunStore.setMockBluetooth(context, it) },
                        onImport = {
                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onExport = {
                            exportLauncher.launch("kewu_environment_${System.currentTimeMillis()}.json")
                        },
                        onClear = {
                            CampusEnvironmentStore.clear(context)
                            CampusRunStore.clearImportedRoutes(context)
                            environment = CampusEnvironment()
                            importedRoutes = emptyList()
                            envCounts = Triple(0, 0, 0)
                            message = "已清空导入的环境数据"
                        },
                    )

                    else -> SettingsTab(
                        accuracy = accuracy,
                        interval = interval,
                        paceSeconds = paceSeconds,
                        rememberChoice = rememberChoice,
                        mockWifi = mockWifi,
                        mockCell = mockCell,
                        mockBluetooth = mockBle,
                        jitter = jitter,
                        realismLevel = realismLevel,
                        speedFluctuationPct = speedFluctuationPct,
                        altitudeVariationM = altitudeVariationM,
                        stepSimulation = stepSimulation,
                        altitude = altitude,
                        satellites = satellites,
                        targetPackage = targetPackage,
                        onAccuracy = {
                            accuracy = it
                            CampusRunStore.setAccuracy(context, it)
                        },
                        onInterval = {
                            interval = it
                            CampusRunStore.setIntervalMs(context, it)
                        },
                        onRememberChoice = {
                            rememberChoice = it
                            CampusRunStore.setRememberChoice(context, it)
                        },
                        onMockWifi = { mockWifi = it; CampusRunStore.setMockWifi(context, it) },
                        onMockCell = { mockCell = it; CampusRunStore.setMockCell(context, it) },
                        onMockBluetooth = { mockBle = it; CampusRunStore.setMockBluetooth(context, it) },
                        onJitter = { jitter = it; CampusRunStore.setJitter(context, it) },
                        onRealismLevel = {
                            realismLevel = it
                            CampusRunStore.setRealismLevel(context, it)
                        },
                        onSpeedFluctuation = {
                            speedFluctuationPct = it
                            CampusRunStore.setSpeedFluctuationPct(context, it)
                        },
                        onAltitudeVariation = {
                            altitudeVariationM = it
                            CampusRunStore.setAltitudeVariationM(context, it)
                        },
                        onStepSimulation = {
                            stepSimulation = it
                            CampusRunStore.setStepSimulation(context, it)
                        },
                        onAltitude = { altitude = it; CampusRunStore.setAltitude(context, it) },
                        onSatellites = { satellites = it; CampusRunStore.setSatellites(context, it) },
                        onTargetPackage = {
                            targetPackage = it
                            CampusRunStore.setTargetPackage(context, it)
                            CampusMockState.targetPackage = it
                            message = "作用域已设为 $it（需在 LSPosed 重新勾选）"
                        },
                        joystickEnabled = joystickEnabled,
                        coordMode = coordMode,
                        onCoordMode = { mode ->
                            coordMode = mode
                            CampusRunStore.setCoordMode(context, mode)
                            CampusMockState.coordMode = mode
                            message = "坐标输出已设为 ${
                                when (mode) {
                                    "auto" -> "自动识别"
                                    "gcj02" -> "GCJ02"
                                    "bd09" -> "BD09"
                                    else -> "WGS84"
                                }
                            }"
                        },
                        onJoystickChange = { want ->
                            if (want) {
                                if (android.provider.Settings.canDrawOverlays(context)) {
                                    FloatingJoystickService.start(context)
                                    joystickEnabled = true
                                    message = "悬浮摇杆已开启"
                                } else {
                                    message = "请先授予「显示在其他应用上层」权限"
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                android.net.Uri.parse("package:${context.packageName}")
                                            )
                                        )
                                    }
                                }
                            } else {
                                FloatingJoystickService.stop(context)
                                joystickEnabled = false
                                message = "悬浮摇杆已关闭"
                            }
                        },
                        onOpenOverlaySettings = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        android.net.Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        },
                        onOpenDeveloperOptions = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                            }
                        },
                        onSwitchToSign = {
                            CampusRunStore.setMode(context, TechMode.Sign)
                            context.startActivity(Intent(context, MainActivity::class.java))
                            (context as? ComponentActivity)?.finish()
                        },
                        onBackToChoice = {
                            context.startActivity(Intent(context, LaunchChoiceActivity::class.java))
                            (context as? ComponentActivity)?.finish()
                        },
                    )
                }
            }
        }

        // 底部液态玻璃导航（浮层）
        KewuLiquidGlassNavBar(
            items = CAMPUS_NAV_ITEMS,
            selected = tab,
            onSelect = { idx ->
                kewuHaptic(KewuHapticKind.Light)
                tab = idx
                preview = idx
                slideBubbleTo(idx * tabW.value + tabW.value / 2f)
            },
            preview = preview,
            onPreview = { preview = it },
            previewFloat = previewFloat,
            onPreviewFloat = { previewFloat = it },
            backdrop = backdrop,
            tabW = tabW,
            centerAnim = centerAnim,
            onSlideTo = slideBubbleTo,
            onGestureStart = { bubbleJob?.cancel() },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )

        // 自定义路线全屏编辑器：盖住底部导航，避免误滑，地图占满可用区域。
        if (editMode != RouteEditMode.VIEW) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(cs.surface)
                    .safeDrawingPadding(),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KewuPrimaryButton(
                            "完成",
                            onClick = { editMode = RouteEditMode.VIEW },
                            modifier = Modifier.weight(0.8f),
                        )
                        Spacer(Modifier.width(8.dp))
                        KewuPrimaryButton(
                            if (editMode == RouteEditMode.DRAW) "手绘中 ✓" else "手绘",
                            onClick = {
                                editMode = RouteEditMode.DRAW
                                locateEditorSelf()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        KewuPrimaryButton(
                            if (editMode == RouteEditMode.POINT) "点选中 ✓" else "点选",
                            onClick = {
                                editMode = RouteEditMode.POINT
                                locateEditorSelf()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    RouteEditorMap(
                        points = editorPoints,
                        onPointsChange = { pts ->
                            editorPoints = pts
                            if (pts.size >= 2) {
                                activeRoute = CampusRunStore.StoredRoute(
                                    routeName.ifBlank { "当前编辑路线" },
                                    pts.map { listOf(it.first, it.second) },
                                )
                            }
                        },
                        mode = editMode,
                        height = null,
                        focus = editorFocus,
                        focusKey = editorFocusKey,
                        modifier = Modifier.weight(1f),
                    )

                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(
                            text = when (editMode) {
                                RouteEditMode.DRAW -> "单指拖动直接画；每 5 米取一点。双指可平移/缩放地图。"
                                RouteEditMode.POINT -> "轻点地图设点，滑动不会误加点。双指可平移/缩放地图。"
                                RouteEditMode.VIEW -> ""
                            },
                            fontSize = 11.sp,
                            color = cs.onSurfaceSecondary,
                        )
                        if (!message.isNullOrBlank()) {
                            Text(
                                text = message!!,
                                fontSize = 11.sp,
                                color = cs.onSurface,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KewuPrimaryButton(
                                "定位自身",
                                onClick = { locateEditorSelf() },
                                modifier = Modifier.weight(1f),
                            )
                            KewuPrimaryButton(
                                "撤销",
                                onClick = { editorPoints = editorPoints.dropLast(1) },
                                modifier = Modifier.weight(1f),
                            )
                            KewuPrimaryButton(
                                "清空",
                                onClick = { editorPoints = emptyList(); activeRoute = null },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KewuPrimaryButton(
                                "平滑",
                                onClick = { editorPoints = RouteRandomizer.simplify(editorPoints, 3.0) },
                                modifier = Modifier.weight(1f),
                                enabled = editorPoints.size > 2,
                            )
                            KewuPrimaryButton(
                                "闭合",
                                onClick = {
                                    if (editorPoints.size >= 3 && !RouteRandomizer.isClosedRoute(editorPoints)) {
                                        editorPoints = editorPoints + editorPoints.first()
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = editorPoints.size >= 3,
                            )
                            KewuPrimaryButton(
                                "保存",
                                onClick = {
                                    if (editorPoints.size >= 2) {
                                        val saved = CampusRunStore.addCustomRoute(context, routeName, editorPoints)
                                        customRoutes = CampusRunStore.getCustomRoutes(context)
                                        routeName = saved.name
                                        activeRoute = saved
                                        editMode = RouteEditMode.VIEW
                                        message = "已保存路线「${saved.name}」"
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = editorPoints.size >= 2,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${editorPoints.size} 个点 · ${"%.0f".format(RouteRandomizer.distanceMeters(editorPoints))} 米" +
                                if (RouteRandomizer.isClosedRoute(editorPoints)) " · 闭环循环" else " · 到终点后往返",
                            fontSize = 12.sp,
                            color = cs.onSurfaceSecondary,
                        )
                    }
                }
            }
        }
    }
}
