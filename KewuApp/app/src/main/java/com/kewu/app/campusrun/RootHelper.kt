/*
 * 校园跑科技 —— root 能力封装
 *
 * 有 root 时可以做两件让「模拟跑步」立刻可用的事：
 *   1. 直接把本应用设为系统的模拟位置应用（appops set … android:mock_location allow），
 *      省掉用户去开发者选项里点选；
 *   2. 读取/切换目标 App 的强制停止状态等（预留）。
 *
 * 全部通过 `su -c` 执行，失败静默返回 false，不影响无 root 场景。
 */
package com.kewu.app.campusrun

import java.io.File

object RootHelper {

    data class ShellResult(val code: Int, val output: String) {
        val ok: Boolean get() = code == 0
    }

    /** 执行一条 root 命令（30s 超时）。 */
    fun su(command: String): ShellResult = runCatching {
        val process = ProcessBuilder("su", "-c", command)
            .redirectErrorStream(true)
            .start()
        val out = process.inputStream.bufferedReader().readText()
        val finished = process.waitFor(30, java.util.concurrent.TimeUnit.SECONDS)
        if (!finished) {
            process.destroy()
            return ShellResult(-1, "timeout")
        }
        ShellResult(process.exitValue(), out.trim())
    }.getOrElse { ShellResult(-1, it.message ?: "su 执行失败") }

    /**
     * 【已停用 · 反封号】不再把本应用设为系统模拟位置应用。
     *
     * 原实现会执行 `appops set ... android:mock_location allow` 与
     * `settings put secure mock_location 1`，这会在系统里留下「模拟位置应用」全局标志，
     * 闪动校园的易盾风控一查即可判定作弊并封号。
     *
     * 真正的定位注入由原版源码模块在 system_server 层 hook 完成，不需要这两个开关。
     * 保留函数签名并恒返回 false，使所有既有调用点自动失效、无需改动。
     */
    fun grantMockLocation(packageName: String): Boolean = false

    /** root 下直接把自己的运行时权限授予，省去用户点授权弹窗。 */
    fun grantSelfPermissions(packageName: String) {
        listOf(
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_COARSE_LOCATION",
            "android.permission.POST_NOTIFICATIONS",
            "android.permission.BLUETOOTH_SCAN",
            "android.permission.BLUETOOTH_CONNECT",
        ).forEach { su("pm grant $packageName $it") }
    }

    /** 当前是否已被允许 mock 位置（读 appops）。 */
    fun isMockLocationAllowed(packageName: String): Boolean {
        val r = su("appops get $packageName android:mock_location")
        return r.ok && (r.output.contains("allow") || r.output.contains("MODE_ALLOWED"))
    }

    /** 强制停止目标 App（改完配置后让它重新拉配置时用）。 */
    fun forceStop(packageName: String): Boolean =
        su("am force-stop $packageName").ok

    /** 目标 App 是否安装。 */
    fun isPackageInstalled(packageName: String): Boolean {
        val r = su("pm list packages $packageName")
        return r.ok && r.output.contains(packageName)
    }

    /** 拉起目标 App。 */
    fun launchPackage(packageName: String): Boolean =
        su("monkey -p $packageName -c android.intent.category.LAUNCHER 1").ok

    /** 判断 su 是否可用（不弹授权框的静默检测）。 */
    fun hasRoot(): Boolean = su("id").output.contains("uid=0")

    /** 是否有可执行文件（保底检测）。 */
    fun hasSuBinary(): Boolean = listOf(
        "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
    ).any { File(it).exists() }
}
