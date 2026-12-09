/*
 * Kewu 校园跑科技 —— LSPosed 模块入口（libxposed API 102）
 *
 * 作用域默认：com.huachenjie.shandong_school（闪动校园）
 * 原理：Hook android.location.Location 的取值方法，把坐标/精度/速度/海拔/时间替换成
 *       App 侧「校园跑科技」当前模拟值。这样目标 App 拿到的 Location 天然就是模拟点，
 *       不依赖系统「模拟位置应用」开关，也不需要它自己去读 mock provider。
 *
 * 配置通道：Hook 代码运行在目标 App 进程里，无法直接读 Kewu 的私有数据，
 *          因此通过 Kewu 暴露的 ContentProvider（content://…campusmock/state）拉取 JSON。
 */
package com.kewu.app.campusrun.xposed

import android.content.Context
import android.location.Location
import android.net.Uri
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import org.json.JSONObject
import java.lang.reflect.Executable

class KewuLocationHooker : XposedModule() {

    private var appContext: Context? = null

    @Volatile private var lastFetchAt = 0L
    @Volatile private var config: MockConfig? = null

    private data class MockConfig(
        val enabled: Boolean,
        val lat: Double,
        val lon: Double,
        val altitude: Double,
        val accuracy: Float,
        val speed: Float,
        val bearing: Float,
        val jitter: Boolean,
        val satellites: Int,
        val coordMode: String = "auto",
        val mockBluetooth: Boolean = true,
    )

    override fun onModuleLoaded(param: XposedModuleInterface.ModuleLoadedParam) {
        log("Kewu module loaded, api=${param.javaClass.simpleName}")
    }

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        val pkg = param.packageName
        val cl = param.classLoader
        log("onPackageReady: $pkg")
        // 作用域完全交给 LSPosed（scope.list 默认闪动校园，可在管理器/CLI 里改），
        // 这里不再硬编码包名，避免换了目标 App 就失效。
        if (pkg == "android" || pkg == "com.android.systemui") return
        val groups = currentGroups()
        log("hookGroups=$groups")
        if ("loc" in groups) installLocationHooks(cl)
        if ("prov" in groups) installProviderHooks(cl)
        if ("anti" in groups) installAntiDetectionHooks(cl)
        if ("gnss" in groups) installGnssHooks(cl)
        if ("wifi" in groups) installWifiHooks(cl)
        if ("ble" in groups) installBleHooks(cl)
    }

    override fun onSystemServerStarting(param: XposedModuleInterface.SystemServerStartingParam) {
        // 本模块只做 scoped（单 App）注入，不碰 system_server
    }

    // ───────────────────────── Hook 安装 ─────────────────────────

    /** 读取启用的 Hook 分组；文件/属性都读不到时默认全开。 */
    private fun currentGroups(): Set<String> {
        val raw = runCatching {
            val fromFile = if (configFile.exists()) {
                JSONObject(configFile.readText()).optString("hookGroups", "")
            } else ""
            fromFile.ifBlank { readProp("kewu.cfg.groups") ?: "" }
        }.getOrDefault("")
        if (raw.isBlank()) return setOf("loc", "prov", "anti", "gnss", "wifi", "ble")
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    private fun installLocationHooks(cl: ClassLoader) {
        hookMethod(cl, "android.location.Location", "getLatitude") { chain, _ ->
            val real = chain.proceed(chain.args.toTypedArray())
            val c = currentConfig() ?: return@hookMethod real
            if (!c.enabled) return@hookMethod real
            val mode = resolveCoordMode(c.coordMode, chain.thisObject)
            coordConvert(c.lat, c.lon, mode).first
        }
        hookMethod(cl, "android.location.Location", "getLongitude") { chain, _ ->
            val real = chain.proceed(chain.args.toTypedArray())
            val c = currentConfig() ?: return@hookMethod real
            if (!c.enabled) return@hookMethod real
            val mode = resolveCoordMode(c.coordMode, chain.thisObject)
            coordConvert(c.lat, c.lon, mode).second
        }
        hookMethod(cl, "android.location.Location", "getAccuracy") { chain, _ ->
            val real = chain.proceed(chain.args.toTypedArray())
            val c = currentConfig() ?: return@hookMethod real
            if (!c.enabled) return@hookMethod real
            c.accuracy
        }
        hookMethod(cl, "android.location.Location", "getAltitude") { chain, _ ->
            val real = chain.proceed(chain.args.toTypedArray())
            val c = currentConfig() ?: return@hookMethod real
            if (!c.enabled) return@hookMethod real
            c.altitude
        }
        hookMethod(cl, "android.location.Location", "getSpeed") { chain, _ ->
            val real = chain.proceed(chain.args.toTypedArray())
            val c = currentConfig() ?: return@hookMethod real
            if (!c.enabled) return@hookMethod real
            c.speed
        }
        hookMethod(cl, "android.location.Location", "getBearing") { chain, _ ->
            val real = chain.proceed(chain.args.toTypedArray())
            val c = currentConfig() ?: return@hookMethod real
            if (!c.enabled) return@hookMethod real
            c.bearing
        }
        hookMethod(cl, "android.location.Location", "isFromMockProvider") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled) false else chain.proceed(chain.args.toTypedArray())
        }
        // Android 12+ 的新接口
        hookMethodOrNull(cl, "android.location.Location", "isMock") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled) false else chain.proceed(chain.args.toTypedArray())
        }
        // LocationManager 缓存点：真实为空时**自己造一个**，否则很多 SDK 拿到 null 就直接放弃。
        hookMethodOrNull(cl, "android.location.LocationManager", "getLastKnownLocation") { chain, _ ->
            try {
                val providerArg = chain.args.getOrNull(0) as? String ?: "gps"
                // 真实调用可能抛 SecurityException（目标没授定位权限），此时也返回模拟值
                val real = runCatching { chain.proceed(chain.args.toTypedArray()) }
                    .onFailure { log("proceed fail ${it.javaClass.simpleName}") }
                    .getOrNull()
                val c = currentConfig()
                log("enter glkl $providerArg real=${real != null} cfg=${c?.enabled}")
                if (c == null || !c.enabled) return@hookMethodOrNull real
                if (real is Location) {
                    real.latitude = c.lat
                    real.longitude = c.lon
                    real.accuracy = c.accuracy
                    real.altitude = c.altitude
                    real.speed = c.speed
                    real.bearing = c.bearing
                    real.time = System.currentTimeMillis()
                    real
                } else {
                    val fake = syntheticLocation(c, providerArg)
                    log("fake lat=${fake.latitude}")
                    fake
                }
            } catch (t: Throwable) {
                log("glkl error ${t.javaClass.simpleName}: ${t.message}")
                null
            }
        }
        hookAllMethods(cl, "android.location.LocationManager", "getCurrentLocation") { chain, _ ->
            log("ENTER getCurrentLocation cfg=${currentConfig()?.enabled}")
            chain.proceed(chain.args.toTypedArray())
        }
        log("location hooks installed")
    }

    private inline fun hookMethod(
        cl: ClassLoader,
        className: String,
        methodName: String,
        crossinline interceptor: (XposedInterface.Chain, Executable) -> Any?,
    ) {
        runCatching {
            val clazz = Class.forName(className, false, cl)
            val method = clazz.getDeclaredMethod(methodName)
            method.isAccessible = true
            hook(method).intercept(object : XposedInterface.Hooker {
                override fun intercept(chain: XposedInterface.Chain): Any? =
                    interceptor(chain, method)
            })
        }.onFailure { log("hook $className#$methodName failed: ${it.message}") }
    }

    /** Hook 某个类里**所有同名重载**。 */
    private inline fun hookAllMethods(
        cl: ClassLoader,
        className: String,
        methodName: String,
        crossinline interceptor: (XposedInterface.Chain, Executable) -> Any?,
    ) {
        runCatching {
            val clazz = Class.forName(className, false, cl)
            val matched = clazz.declaredMethods.filter { it.name == methodName }
            log("hookAll $className#$methodName matched=${matched.size}")
            matched.forEach { m ->
                runCatching {
                    m.isAccessible = true
                    hook(m).intercept(object : XposedInterface.Hooker {
                        override fun intercept(chain: XposedInterface.Chain): Any? =
                            interceptor(chain, m)
                    })
                }
            }
        }.onFailure { log("hookAll $className#$methodName failed: ${it.message}") }
    }

    // ── Provider 列表：让目标 App 看到 GPS/NETWORK 都在，且可用 ──
    private fun installProviderHooks(cl: ClassLoader) {
        // 注意：framework 返回的可能是不可变 List，直接 add 会抛 UnsupportedOperationException，
        // 进而让目标 App 崩溃/自杀。这里复制成新的 ArrayList 再返回。
        val ensure: (Any?) -> Any? = { result ->
            val list = result as? List<*>
            if (list == null) result else runCatching {
                val copy = ArrayList<String>(list.size + 2)
                list.forEach { if (it is String) copy.add(it) }
                if (!copy.contains("gps")) copy.add("gps")
                if (!copy.contains("network")) copy.add("network")
                copy as Any
            }.getOrDefault(result)
        }
        hookAllMethods(cl, "android.location.LocationManager", "getProviders") { chain, _ ->
            ensure(chain.proceed(chain.args.toTypedArray()))
        }
        hookAllMethods(cl, "android.location.LocationManager", "getAllProviders") { chain, _ ->
            ensure(chain.proceed(chain.args.toTypedArray()))
        }
        hookAllMethods(cl, "android.location.LocationManager", "isProviderEnabled") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled) true else chain.proceed(chain.args.toTypedArray())
        }
        hookAllMethods(cl, "android.location.LocationManager", "getBestProvider") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled) "gps" else chain.proceed(chain.args.toTypedArray())
        }
    }

    // ── 反检测：AppOps 的 OP_MOCK_LOCATION / Settings.Secure 的 mock_location ──
    private fun installAntiDetectionHooks(cl: ClassLoader) {
        val mockOps = setOf<Any>(58, "android:mock_location", "mock_location")
        val locationOps = setOf<Any>(
            0, 1, 2, 12, 41, 42, 59, 77,
            "android:coarse_location", "android:fine_location", "android:gps",
            "android:monitor_location", "android:monitor_location_high_power",
            "android:bluetooth_scan", "android:bluetooth_connect", "android:bluetooth_advertise",
        )
        listOf("checkOp", "checkOpNoThrow", "noteOp", "noteOpNoThrow", "noteProxyOp", "noteProxyOpNoThrow")
            .forEach { name ->
                hookAllMethods(cl, "android.app.AppOpsManager", name) { chain, _ ->
                    val c = currentConfig()
                    if (c == null || !c.enabled) return@hookAllMethods chain.proceed(chain.args.toTypedArray())
                    val op = chain.args.getOrNull(0)
                    when {
                        op in mockOps -> 1      // MODE_IGNORED：藏掉「模拟位置」这个 op
                        op in locationOps -> 0  // MODE_ALLOWED
                        else -> chain.proceed(chain.args.toTypedArray())
                    }
                }
            }
        hookAllMethods(cl, "android.provider.Settings\$Secure", "getInt") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled && chain.args.getOrNull(1) == "mock_location") 0
            else chain.proceed(chain.args.toTypedArray())
        }
        hookAllMethods(cl, "android.provider.Settings\$Secure", "getString") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled && chain.args.getOrNull(1) == "mock_location") "0"
            else chain.proceed(chain.args.toTypedArray())
        }
        log("anti-detection hooks installed")
    }

    // ── GNSS 卫星数（部分 SDK 会数卫星判断是否在高楼里/是否模拟） ──
    private fun installGnssHooks(cl: ClassLoader) {
        hookAllMethods(cl, "android.location.GnssStatus", "getSatelliteCount") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled) c.satellites else chain.proceed(chain.args.toTypedArray())
        }
        hookAllMethods(cl, "android.location.GnssStatus", "getUsedInFix") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled) true else chain.proceed(chain.args.toTypedArray())
        }
    }

    // ── WiFi 环境：扫描结果 + 连接信息 + 开关状态 ──
    @Volatile private var envCache: String = "{}"
    @Volatile private var envFetchedAt = 0L

    private fun envJson(): String {
        val now = System.currentTimeMillis()
        if (now - envFetchedAt < 5000L) return envCache
        envFetchedAt = now

        // 1) 配置文件里的 env 字段
        runCatching {
            val text = configFile.readText()
            if (text.isNotBlank()) {
                val env = JSONObject(text).optJSONObject("env")
                if (env != null) {
                    envCache = env.toString()
                    log("env from file wifis=${env.optJSONArray("wifis")?.length() ?: 0}")
                    return envCache
                }
            }
        }.onFailure { log("env file fail: ${it.message}") }

        // 2) 系统属性拼回（最多 5 个 WiFi）
        runCatching {
            val count = readProp("kewu.cfg.wificount")?.toIntOrNull() ?: 0
            if (count > 0) {
                val arr = org.json.JSONArray()
                for (i in 0 until count) {
                    val raw = readProp("kewu.cfg.wifi$i") ?: continue
                    val p = raw.split("|")
                    if (p.size < 4) continue
                    arr.put(JSONObject().apply {
                        put("ssid", p[0])
                        put("bssid", p[1])
                        put("level", p[2].toIntOrNull() ?: -60)
                        put("frequency", p[3].toIntOrNull() ?: 2437)
                    })
                }
                if (arr.length() > 0) {
                    envCache = JSONObject().put("wifis", arr).toString()
                    log("env from prop wifis=${arr.length()}")
                    return envCache
                }
            }
        }.onFailure { log("env prop fail: ${it.message}") }

        // 3) Provider
        runCatching {
            val ctx = resolveContext() ?: return@runCatching envCache
            ctx.contentResolver.query(
                Uri.parse("content://com.kewu.app.campusmock/env"),
                null, null, null, null,
            )?.use { c -> if (c.moveToFirst()) envCache = c.getString(0) ?: envCache }
        }.onFailure { log("env provider fail: ${it.message}") }
        return envCache
    }

    private fun installWifiHooks(cl: ClassLoader) {
        // 开关：模拟中一律视为已开启
        hookAllMethods(cl, "android.net.wifi.WifiManager", "isWifiEnabled") { chain, _ ->
            val c = currentConfig()
            if (c != null && c.enabled) true else chain.proceed(chain.args.toTypedArray())
        }

        // 扫描结果：用导入的 WiFi 列表造 ScanResult
        hookAllMethods(cl, "android.net.wifi.WifiManager", "getScanResults") { chain, _ ->
            val c = currentConfig()
            val real = chain.proceed(chain.args.toTypedArray())
            if (c == null || !c.enabled) return@hookAllMethods real
            val env = runCatching { JSONObject(envJson()) }.getOrNull() ?: return@hookAllMethods real
            val wifis = env.optJSONArray("wifis") ?: return@hookAllMethods real
            if (wifis.length() == 0) return@hookAllMethods real
            val list = mutableListOf<Any>()
            for (i in 0 until wifis.length()) {
                val w = wifis.optJSONObject(i) ?: continue
                buildScanResult(cl, w)?.let { list.add(it) }
            }
            if (list.isEmpty()) real else list
        }

        // 连接信息：SSID/BSSID/RSSI 用第一条导入的 WiFi
        val firstWifi: () -> JSONObject? = {
            val c = currentConfig()
            if (c == null || !c.enabled) null
            else runCatching {
                JSONObject(envJson()).optJSONArray("wifis")?.optJSONObject(0)
            }.getOrNull()
        }
        listOf("getSSID", "getBSSID").forEach { m ->
            hookAllMethods(cl, "android.net.wifi.WifiInfo", m) { chain, _ ->
                val w = firstWifi()
                if (w != null) {
                    if (m == "getSSID") "\"${w.optString("ssid")}\"" else w.optString("bssid")
                } else chain.proceed(chain.args.toTypedArray())
            }
        }
        listOf("getRssi", "getFrequency", "getLinkSpeed").forEach { m ->
            hookAllMethods(cl, "android.net.wifi.WifiInfo", m) { chain, _ ->
                val w = firstWifi()
                if (w != null) {
                    when (m) {
                        "getRssi" -> w.optInt("level", -60)
                        "getFrequency" -> w.optInt("frequency", 2437)
                        else -> 866
                    }
                } else chain.proceed(chain.args.toTypedArray())
            }
        }
        log("wifi hooks installed")
    }

    // ── 蓝牙扫描：直接把导入的信标投递给目标的 ScanCallback ──
    private val bleHandler = android.os.Handler(android.os.Looper.getMainLooper())

    private fun installBleHooks(cl: ClassLoader) {
        hookAllMethods(cl, "android.bluetooth.le.BluetoothLeScanner", "startScan") { chain, method ->
            val c = currentConfig()
            val callback = chain.args.lastOrNull()
            if (c == null || !c.enabled || !c.mockBluetooth ||
                callback !is android.bluetooth.le.ScanCallback ||
                method.parameterTypes.size < 3
            ) {
                return@hookAllMethods chain.proceed(chain.args.toTypedArray())
            }
            val bles = runCatching {
                val env = JSONObject(envJson())
                // 导入格式叫 bluetooths，本地存储序列化叫 bles，两种都认
                env.optJSONArray("bluetooths") ?: env.optJSONArray("bles")
            }.getOrNull()
            if (bles == null || bles.length() == 0) {
                return@hookAllMethods chain.proceed(chain.args.toTypedArray())
            }
            log("ble env n=${bles.length()} cfg=${c.enabled}/${c.mockBluetooth}")
            val results = runCatching {
                (0 until bles.length()).mapNotNull { i ->
                    bles.optJSONObject(i)?.let { buildBleScanResult(cl, it) }
                }
            }.getOrDefault(emptyList())
            if (results.isEmpty()) {
                return@hookAllMethods chain.proceed(chain.args.toTypedArray())
            }
            // 不调用真实扫描，直接投递假结果（延迟一点更像真实回调）
            results.forEachIndexed { idx, r ->
                bleHandler.postDelayed({
                    runCatching {
                        val sr = r as android.bluetooth.le.ScanResult
                        callback.onScanResult(android.bluetooth.le.ScanSettings.CALLBACK_TYPE_ALL_MATCHES, sr)
                    }
                }, 200L + idx * 30L)
            }
            log("ble scan injected ${results.size}")
            null
        }
        hookAllMethods(cl, "android.bluetooth.BluetoothAdapter", "getBluetoothLeScanner") { chain, _ ->
            chain.proceed(chain.args.toTypedArray())
        }
        log("ble hooks installed")
    }

    /** 构造 BLE ScanResult：BluetoothDevice + ScanRecord + rssi + 时间戳。 */
    private fun buildBleScanResult(cl: ClassLoader, b: JSONObject): Any? = runCatching {
        val adapter = runCatching {
            val cls = Class.forName("android.bluetooth.BluetoothAdapter", false, cl)
            cls.getMethod("getDefaultAdapter").invoke(null)
        }.getOrNull() ?: return@runCatching null
        val address = b.optString("address")
        val device = adapter.javaClass.getMethod("getRemoteDevice", String::class.java)
            .invoke(adapter, address) ?: return@runCatching null

        val scanRecord = runCatching {
            val hex = b.optString("scanRecordHex")
            if (hex.isBlank()) null else {
                val bytes = hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
                val cls = Class.forName("android.bluetooth.le.ScanRecord", false, cl)
                cls.getMethod("parseFromBytes", ByteArray::class.java).invoke(null, bytes)
            }
        }.getOrNull()

        val cls = Class.forName("android.bluetooth.le.ScanResult", false, cl)
        val ctor = cls.getConstructor(
            Class.forName("android.bluetooth.BluetoothDevice", false, cl),
            Class.forName("android.bluetooth.le.ScanRecord", false, cl),
            Int::class.javaPrimitiveType,
            Long::class.javaPrimitiveType,
        )
        ctor.newInstance(device, scanRecord, b.optInt("rssi", -80), System.nanoTime())
    }.getOrNull()

    /** 反射构造 android.net.wifi.ScanResult 并填字段。 */
    private fun buildScanResult(cl: ClassLoader, w: JSONObject): Any? = runCatching {
        val clazz = Class.forName("android.net.wifi.ScanResult", false, cl)
        val ctor = clazz.getDeclaredConstructor().apply { isAccessible = true }
        val sr = ctor.newInstance()
        fun field(name: String, value: Any?) {
            var c: Class<*>? = clazz
            while (c != null) {
                runCatching {
                    val f = c.getDeclaredField(name)
                    f.isAccessible = true
                    f.set(sr, value)
                }.onSuccess { return }
                c = c.superclass
            }
        }
        field("SSID", w.optString("ssid"))
        field("BSSID", w.optString("bssid"))
        field("level", w.optInt("level", -60))
        field("frequency", w.optInt("frequency", 2437))
        field("capabilities", "[WPA2-PSK-CCMP][ESS]")
        sr
    }.getOrNull()

    /** 从系统属性读状态（getprop，所有 App 可读）。 */
    private fun readPropConfig(): MockConfig? = runCatching {
        val raw = readProp("kewu.cfg.state")
        if (raw.isNullOrBlank()) {
            log("readProp state empty")
            return@runCatching null
        }
        val p = raw.split("|")
        if (p.size < 10) return@runCatching null
        MockConfig(
            enabled = p[0] == "1",
            lat = p[1].toDoubleOrNull() ?: return@runCatching null,
            lon = p[2].toDoubleOrNull() ?: return@runCatching null,
            altitude = p[3].toDoubleOrNull() ?: 0.0,
            accuracy = p[4].toDoubleOrNull()?.toFloat() ?: 5f,
            speed = p[5].toDoubleOrNull()?.toFloat() ?: 0f,
            bearing = p[6].toDoubleOrNull()?.toFloat() ?: 0f,
            jitter = p[7] == "1",
            satellites = p[8].toIntOrNull() ?: 12,
            coordMode = p[9],
            mockBluetooth = p.getOrNull(10) != "0",
        )
    }.getOrNull()

    /** 读系统属性：优先反射 SystemProperties（目标进程内可直接调用），失败再 exec getprop。 */
    private fun readProp(key: String): String? {
        runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val get = clazz.getMethod("get", String::class.java)
            val value = get.invoke(null, key) as? String
            if (!value.isNullOrBlank()) return value
        }.onFailure { log("readProp reflect fail: ${it.javaClass.simpleName} ${it.message}") }
        return runCatching {
            val p = ProcessBuilder("getprop", key).redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText().trim()
            p.waitFor()
            out.takeIf { it.isNotEmpty() }
        }.onFailure { log("readProp exec fail: ${it.message}") }.getOrNull()
    }

    /** 构造一个完整的模拟 Location（Hook 返回用）。 */
    private fun syntheticLocation(c: MockConfig, provider: String): Location {
        val (lat, lon) = coordConvert(c.lat, c.lon, resolveCoordMode("auto", null))
        return Location(provider).apply {
            latitude = lat
            longitude = lon
            accuracy = c.accuracy
            altitude = c.altitude
            speed = c.speed
            bearing = c.bearing
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = android.os.SystemClock.elapsedRealtimeNanos()
        }
    }

    // ── 坐标转换（与源码一致：国内地图 SDK 用 GCJ02，百度用 BD09，其余 WGS84）──
    private fun resolveCoordMode(mode: String, target: Any?): String {
        if (mode != "auto") return mode
        val name = target?.javaClass?.name ?: return "wgs84"
        return when {
            name.contains("baidu", true) -> "bd09"
            name.contains("amap", true) || name.contains("autonavi", true) -> "gcj02"
            name.contains("tencent", true) -> "gcj02"
            else -> "wgs84"
        }
    }

    private fun coordConvert(lat: Double, lon: Double, mode: String): Pair<Double, Double> =
        when (mode) {
            "gcj02" -> wgs84ToGcj02(lat, lon)
            "bd09" -> gcj02ToBd09(wgs84ToGcj02(lat, lon).first, wgs84ToGcj02(lat, lon).second)
            else -> lat to lon
        }

    private fun wgs84ToGcj02(lat: Double, lon: Double): Pair<Double, Double> {
        if (lon < 72.004 || lon > 137.8347 || lat < 0.8293 || lat > 55.8271) return lat to lon
        val dLat = transformLat(lon - 105.0, lat - 35.0)
        val dLon = transformLon(lon - 105.0, lat - 35.0)
        val radLat = lat / 180.0 * Math.PI
        var magic = Math.sin(radLat)
        magic = 1 - 0.00669342162296594323 * magic * magic
        val sqrtMagic = Math.sqrt(magic)
        val mgLat = lat + (dLat * 180.0) / ((6378245.0 * (1 - 0.00669342162296594323)) / (magic * sqrtMagic) * Math.PI)
        val mgLon = lon + (dLon * 180.0) / (6378245.0 / sqrtMagic * Math.cos(radLat) * Math.PI)
        return mgLat to mgLon
    }

    private fun gcj02ToBd09(lat: Double, lon: Double): Pair<Double, Double> {
        val xPi = Math.PI * 3000.0 / 180.0
        val z = Math.sqrt(lat * lat + lon * lon) + 0.00002 * Math.sin(lat * xPi)
        val theta = Math.atan2(lat, lon) + 0.000003 * Math.cos(lon * xPi)
        return (z * Math.sin(theta) + 0.006) to (z * Math.cos(theta) + 0.0065)
    }

    private fun transformLat(x: Double, y: Double): Double {
        var ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * Math.sqrt(Math.abs(x))
        ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
        ret += (20.0 * Math.sin(y * Math.PI) + 40.0 * Math.sin(y / 3.0 * Math.PI)) * 2.0 / 3.0
        ret += (160.0 * Math.sin(y / 12.0 * Math.PI) + 320 * Math.sin(y * Math.PI / 30.0)) * 2.0 / 3.0
        return ret
    }

    private fun transformLon(x: Double, y: Double): Double {
        var ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * Math.sqrt(Math.abs(x))
        ret += (20.0 * Math.sin(6.0 * x * Math.PI) + 20.0 * Math.sin(2.0 * x * Math.PI)) * 2.0 / 3.0
        ret += (20.0 * Math.sin(x * Math.PI) + 40.0 * Math.sin(x / 3.0 * Math.PI)) * 2.0 / 3.0
        ret += (150.0 * Math.sin(x / 12.0 * Math.PI) + 300.0 * Math.sin(x / 30.0 * Math.PI)) * 2.0 / 3.0
        return ret
    }

    private inline fun hookMethodOrNull(
        cl: ClassLoader,
        className: String,
        methodName: String,
        crossinline interceptor: (XposedInterface.Chain, Executable) -> Any?,
    ) {
        runCatching {
            val clazz = Class.forName(className, false, cl)
            val method = clazz.getDeclaredMethod(methodName, String::class.java)
            method.isAccessible = true
            hook(method).intercept(object : XposedInterface.Hooker {
                override fun intercept(chain: XposedInterface.Chain): Any? =
                    interceptor(chain, method)
            })
            log("hooked $className#$methodName(${method.parameterTypes.joinToString { it.simpleName }})")
        }.onFailure {
            log("hookFail $className#$methodName: ${it.javaClass.simpleName} ${it.message}")
        }
    }

    // ───────────────────────── 配置拉取 ─────────────────────────

    private fun currentConfig(): MockConfig? {
        val now = System.currentTimeMillis()
        if (now - lastFetchAt < 800L) return config
        lastFetchAt = now
        config = fetchConfig()
        return config
    }

    private val configFile = java.io.File(TARGET_CONFIG_PATH)

    /**
     * 三条通道依次尝试：文件 → 系统属性 → Provider。
     * 每一条都独立兜底，任何一条抛异常都不会影响下一条。
     */
    private fun fetchConfig(): MockConfig? {
        // 1) 文件通道（root 写入 /data/local/tmp/kewu_campus.json）
        runCatching {
            val text = configFile.readText()
            if (text.isNotBlank()) {
                val c = parseStateJson(JSONObject(text))
                log("cfg=file enabled=${c.enabled} lat=${c.lat}")
                return c
            }
        }.onFailure { log("file channel: ${it.javaClass.simpleName} ${it.message}") }

        // 2) 系统属性通道（SELinux 不限制读 prop）
        runCatching {
            val c = readPropConfig()
            if (c != null) {
                log("cfg=prop enabled=${c.enabled} lat=${c.lat}")
                return c
            }
        }.onFailure { log("prop channel: ${it.javaClass.simpleName} ${it.message}") }

        // 3) Provider 通道（同包或目标声明了可见性时可用）
        runCatching {
            val ctx = resolveContext()
            if (ctx != null) {
                var result: MockConfig? = null
                ctx.contentResolver.query(
                    Uri.parse("content://com.kewu.app.campusmock/state"),
                    null, null, null, null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0)?.let { result = parseStateJson(JSONObject(it)) }
                    }
                }
                if (result != null) {
                    log("cfg=provider")
                    return result!!
                }
            }
        }.onFailure { log("provider channel: ${it.javaClass.simpleName} ${it.message}") }

        return null
    }

    private fun parseStateJson(o: JSONObject) = MockConfig(
        enabled = o.optBoolean("enabled", false),
        lat = o.optDouble("lat", 0.0),
        lon = o.optDouble("lon", 0.0),
        altitude = o.optDouble("altitude", 0.0),
        accuracy = o.optDouble("accuracy", 5.0).toFloat(),
        speed = o.optDouble("speed", 0.0).toFloat(),
        bearing = o.optDouble("bearing", 0.0).toFloat(),
        jitter = o.optBoolean("jitter", false),
        satellites = o.optInt("satellites", 12),
        coordMode = o.optString("coordMode", "auto"),
        mockBluetooth = o.optBoolean("mockBluetooth", true),
    )

    /** 在目标 App 进程里拿到一个 Context（ActivityThread.currentApplication 反射）。 */
    private fun resolveContext(): Context? {
        appContext?.let { return it }
        val ctx = runCatching {
            val at = Class.forName("android.app.ActivityThread")
            val current = at.getMethod("currentActivityThread").invoke(null)
            at.getMethod("getApplication").invoke(current) as? Context
        }.onFailure { log("resolveContext failed: ${it.javaClass.simpleName}: ${it.message}") }
            .getOrNull()
        appContext = ctx
        return ctx
    }

    private fun log(msg: String) {
        runCatching { log(android.util.Log.INFO, "KewuCampus", msg) }
    }

    companion object {
        const val TARGET_PACKAGE = "com.huachenjie.shandong_school"
        /** root 文件通道：/data/local/tmp 下 644 配置，任意 App 进程可读。 */
        const val TARGET_CONFIG_PATH = "/data/local/tmp/kewu_campus.json"
    }
}
