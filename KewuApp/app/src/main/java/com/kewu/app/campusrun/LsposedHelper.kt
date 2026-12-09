/*
 * 校园跑科技 —— LSPosed 一键配置（通过官方 lspctl）
 *
 * 免去用户在管理器里点来点去：
 *   1. 启用本模块
 *   2. 把作用域设为目标 App
 *   3. 强制停止目标 App，让它下次启动时加载模块
 *
 * 需要 root（KernelSU/Magisk 均可），且 LSPosed 为 zygisk 版（带 /data/adb/modules/zygisk_lsposed/lspctl）。
 */
package com.kewu.app.campusrun

import android.content.Context

object LsposedHelper {

    private const val LSPCTL = "/data/adb/modules/zygisk_lsposed/lspctl"

    data class Status(
        val available: Boolean,
        val moduleEnabled: Boolean,
        val scope: List<String>,
        val raw: String,
    )

    fun status(context: Context): Status {
        val pkg = context.packageName
        val list = RootHelper.su("$LSPCTL module list")
        if (!list.ok) return Status(false, false, emptyList(), list.output)
        val enabled = list.output.lineSequence()
            .any { it.contains(pkg) && it.startsWith("enabled") }
        val scopes = RootHelper.su("$LSPCTL scope list $pkg")
            .output
            .lineSequence()
            .mapNotNull { line -> line.split("\t").getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() } }
            .toList()
        return Status(true, enabled, scopes, list.output)
    }

    /** 一键配置：启用模块 + 设置作用域 + 停止目标 App。 */
    fun configure(context: Context, targetPackage: String): List<String> {
        val pkg = context.packageName
        val steps = mutableListOf<String>()

        if (!RootHelper.hasRoot()) {
            steps += "无 root，无法调用 lspctl"
            return steps
        }
        // 官方限制：lspctl 只接受 ADB root shell，App 内调用会被拒绝，
        // 这里先试一次，失败就把该执行的命令返回给用户去电脑上跑。
        val probe = RootHelper.su("$LSPCTL status")
        if (!probe.output.contains("LSPosed", true) && probe.output.contains("ADB root", true)) {
            steps += "lspctl 仅允许 ADB root shell，请在电脑上执行："
            steps += "adb shell su -c \"$LSPCTL module enable --user=0 $pkg\""
            steps += "adb shell su -c \"$LSPCTL scope set --user=0 $pkg $targetPackage\""
            steps += "adb shell su -c \"am force-stop $targetPackage\""
            return steps
        }

        RootHelper.su("$LSPCTL module enable --user=0 $pkg").let {
            steps += if (it.ok) "模块已启用" else "启用失败: ${it.output.take(80)}"
        }

        val installed = RootHelper.isPackageInstalled(targetPackage)
        if (!installed) {
            steps += "目标未安装($targetPackage)，装好后重试"
        } else {
            RootHelper.su("$LSPCTL scope set --user=0 $pkg $targetPackage").let {
                steps += if (it.ok) "作用域已设为 $targetPackage" else "作用域失败: ${it.output.take(80)}"
            }
            RootHelper.forceStop(targetPackage)
            steps += "已停止 $targetPackage，下次启动生效"
        }
        return steps
    }
}
