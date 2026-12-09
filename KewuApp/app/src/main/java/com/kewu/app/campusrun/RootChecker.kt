/*
 * 校园跑科技 —— root / Xposed 环境检测
 */
package com.kewu.app.campusrun

import android.content.Context
import android.os.Build
import java.io.File

data class RootStatus(
    val rooted: Boolean,
    val manager: String,
    val detail: String,
)

object RootChecker {

    fun check(context: Context): RootStatus {
        val traces = mutableListOf<String>()

        // 1. su 可执行文件
        val suPaths = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
            "/system/sd/xbin/su", "/system/bin/failsafe/su", "/data/local/su",
            "/data/local/bin/su", "/data/local/xbin/su",
        )
        suPaths.firstOrNull { File(it).exists() }?.let { traces += "su: $it" }

        // 2. 常见管理器包
        val managers = mapOf(
            "com.topjohnwu.magisk" to "Magisk",
            "io.github.huskydg.magisk" to "Magisk Delta",
            "me.weishu.kernelsu" to "KernelSU",
            "com.rifsxd.ksunext" to "KernelSU Next",
            "me.bmax.apatch" to "APatch",
            "org.lsposed.manager" to "LSPosed",
        )
        var manager = ""
        managers.forEach { (pkg, name) ->
            val installed = runCatching {
                context.packageManager.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
            if (installed) {
                traces += name
                if (name != "LSPosed" && manager.isEmpty()) manager = name
            }
        }

        // 3. 特征路径
        listOf("/data/adb/magisk", "/data/adb/ksu", "/data/adb/ap", "/data/adb/modules").forEach {
            if (File(it).exists()) traces += it
        }

        // 4. 直接执行 su（能拿到 # 就是有 root）
        val shellRoot = runCatching {
            val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            p.waitFor()
            out.contains("uid=0")
        }.getOrDefault(false)
        if (shellRoot) traces += "su -c id = uid=0"

        val rooted = traces.isNotEmpty() || shellRoot
        return RootStatus(
            rooted = rooted,
            manager = manager.ifEmpty { if (traces.any { it.contains("KernelSU") }) "KernelSU" else "" },
            detail = if (rooted) traces.distinct().joinToString(" · ") else "未检测到 root（${Build.MANUFACTURER} ${Build.MODEL}）",
        )
    }

    /**
     * LSPosed 状态检测。
     *
     * 踩过的坑：
     *  1. 直接 File("/data/adb/lspd").exists() —— App 没有该目录读权限，永远 false；
     *  2. 调 lspctl module list —— 官方限制「只允许 ADB root shell」，App 里调用返回
     *     "developer commands are only allowed from an ADB root shell"。
     *
     * 所以改成读 LSPosed 自己的运行日志：
     *   · pidof lspd 判断守护进程
     *   · grep KewuCampus modules_*.log 判断模块是否真的被注入过
     *   · 从日志行 "(目标包)[模块包,...]" 里反推最近注入过哪些 App（等价于作用域）
     */
    data class LsposedStatus(
        val installed: Boolean,
        val daemonRunning: Boolean,
        val moduleLoaded: Boolean,
        val loadCount: Int,
        val recentTargets: List<String>,
        val version: String,
        val detail: String,
    )

    private const val LSP_LOG_DIR = "/data/adb/lspd/log"

    fun lsposedStatus(context: Context): LsposedStatus {
        val root = RootHelper.hasRoot()

        val moduleDir = RootHelper.su("ls -d /data/adb/modules/zygisk_lsposed")
        val installed = moduleDir.ok && moduleDir.output.contains("zygisk_lsposed")

        val version = runCatching {
            RootHelper.su("grep -m1 version /data/adb/modules/zygisk_lsposed/module.prop")
                .output.substringAfter("=", "").trim()
        }.getOrDefault("")

        val pid = RootHelper.su("pidof lspd").output.trim()
        val daemonRunning = pid.isNotEmpty() && pid.all { it.isDigit() }

        val countOut = RootHelper.su("grep -c KewuCampus $LSP_LOG_DIR/modules_*.log 2>/dev/null")
        val loadCount = countOut.output.lineSequence()
            .mapNotNull { it.trim().toIntOrNull() }
            .sum()

        val recentTargets = if (loadCount > 0) {
            RootHelper.su("grep KewuCampus $LSP_LOG_DIR/modules_*.log 2>/dev/null | tail -80")
                .output
                .lineSequence()
                .mapNotNull { line ->
                    val start = line.indexOf('(')
                    val end = line.indexOf(')', start + 1)
                    if (start in 0 until end) {
                        line.substring(start + 1, end).substringBefore(":").takeIf { it.contains(".") }
                    } else null
                }
                .distinct()
                .toList()
                .takeLast(5)
        } else emptyList()

        val detail = buildString {
            if (!root) append("无 root，无法读取 LSPosed 状态；")
            append(if (installed) "框架已安装" else "未找到 zygisk_lsposed")
            if (version.isNotBlank()) append(" v").append(version)
            append(" · ")
            append(if (daemonRunning) "守护进程运行中" else "守护进程未运行")
            append(" · ")
            append(if (loadCount > 0) "模块已注入 $loadCount 次" else "模块尚未注入任何 App")
            if (recentTargets.isNotEmpty()) {
                append(" · 最近目标 ")
                append(recentTargets.joinToString(","))
            }
        }

        return LsposedStatus(
            installed = installed,
            daemonRunning = daemonRunning,
            moduleLoaded = loadCount > 0,
            loadCount = loadCount,
            recentTargets = recentTargets,
            version = version,
            detail = detail,
        )
    }

    /** 兼容旧调用。 */
    fun isLsposedAvailable(context: Context): Boolean = lsposedStatus(context).installed
}
