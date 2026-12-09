/*
 * 校园跑科技 —— 跨进程配置通道（root 文件通道）
 *
 * 为什么不用 ContentProvider：Android 11+ 的包可见性会让目标 App（闪动校园）
 * 查不到我们暴露的 provider（除非对方在自己的 queries 里声明我们，做不到）。
 *
 * 方案：root 把配置写到 /data/local/tmp/kewu_campus.json 并 chmod 644。
 * 该目录 other 位有 x（可穿越），文件 644（可读），因此任意 App 进程都能读到，
 * 模块在目标进程里直接 File.readText() 即可，不需要 IPC、不受包可见性限制。
 */
package com.kewu.app.campusrun

import android.content.Context
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

object CampusConfigFile {

    const val PATH = "/data/local/tmp/kewu_campus.json"

    @Volatile private var lastPublishAt = 0L

    /** 单线程后台执行器：fork su 很重，绝不能放在主线程。 */
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "kewu-config-publish").apply { isDaemon = true }
    }
    private val publishPending = AtomicBoolean(false)

    /** 高频更新（路线每秒一步）时节流，避免频繁 fork su。 */
    fun publishThrottled(context: Context, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastPublishAt < 1500L) return
        // 上一次还没跑完就跳过，避免任务堆积
        if (!publishPending.compareAndSet(false, true)) return
        lastPublishAt = now
        val app = context.applicationContext
        executor.execute {
            try {
                publish(app)
            } catch (_: Throwable) {
            } finally {
                publishPending.set(false)
            }
        }
    }

    /**
     * 系统属性通道（与文件通道双保险）：
     * SELinux 会拦 untrusted_app 读 /data/local/tmp 下的 shell_data_file，
     * 但所有 App 都能读系统属性，所以把关键状态也 setprop 一份。
     */
    fun publishProps(context: Context): Boolean {
        if (!RootHelper.hasRoot()) return false
        val state = listOf(
            if (CampusMockState.enabled) 1 else 0,
            CampusMockState.latitude,
            CampusMockState.longitude,
            CampusMockState.altitude,
            CampusMockState.accuracy,
            CampusMockState.speed,
            CampusMockState.bearing,
            if (CampusMockState.jitter) 1 else 0,
            CampusMockState.satellites,
            CampusMockState.coordMode,
        ).joinToString("|")
        var ok = RootHelper.su("setprop kewu.cfg.state '$state'").ok

        // 前 5 个 WiFi：ssid|bssid|level|freq
        val env = runCatching { CampusRunStore.getEnvironment(context) }.getOrNull()
        val wifis = env?.wifis.orEmpty().take(5)
        ok = RootHelper.su("setprop kewu.cfg.wificount '${wifis.size}'").ok && ok
        wifis.forEachIndexed { idx, w ->
            val ssid = w.ssid.take(18)
            val v = "$ssid|${w.bssid}|${w.level}|${w.frequency}"
            RootHelper.su("setprop kewu.cfg.wifi$idx '$v'")
        }
        val counts = "${env?.wifis?.size ?: 0}|${env?.bles?.size ?: 0}|${env?.cells?.size ?: 0}"
        RootHelper.su("setprop kewu.cfg.envcounts '$counts'")
        return ok
    }

    /** 把当前状态 + 环境写进公共配置文件（需要 root）。 */
    fun publish(context: Context): Boolean {
        if (!RootHelper.hasRoot()) return false
        runCatching { publishProps(context) }
        val json = buildJson()
        return runCatching {
            val p = ProcessBuilder(
                "su", "-c",
                "cat > $PATH && chmod 644 $PATH",
            ).redirectErrorStream(true).start()
            p.outputStream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            val ok = p.waitFor() == 0
            ok
        }.getOrDefault(false)
    }

    fun buildJson(): String {
        val sb = StringBuilder()
        sb.append('{')
        sb.append("\"enabled\":").append(CampusMockState.enabled).append(',')
        sb.append("\"lat\":").append(CampusMockState.latitude).append(',')
        sb.append("\"lon\":").append(CampusMockState.longitude).append(',')
        sb.append("\"altitude\":").append(CampusMockState.altitude).append(',')
        sb.append("\"accuracy\":").append(CampusMockState.accuracy).append(',')
        sb.append("\"speed\":").append(CampusMockState.speed).append(',')
        sb.append("\"bearing\":").append(CampusMockState.bearing).append(',')
        sb.append("\"jitter\":").append(CampusMockState.jitter).append(',')
        sb.append("\"satellites\":").append(CampusMockState.satellites).append(',')
        sb.append("\"coordMode\":\"").append(CampusMockState.coordMode).append("\",")
        sb.append("\"hookGroups\":\"").append(CampusMockState.hookGroups).append("\",")
        sb.append("\"mockWifi\":").append(CampusMockState.mockWifi).append(',')
        sb.append("\"mockCell\":").append(CampusMockState.mockCell).append(',')
        sb.append("\"mockBluetooth\":").append(CampusMockState.mockBluetooth).append(',')
        sb.append("\"env\":").append(CampusMockState.environmentJson.ifBlank { "{}" })
        sb.append('}')
        return sb.toString()
    }

    fun exists(): Boolean = File(PATH).exists()
}
