/*
 * 本地「无自动更新」实现（按用户要求移除自动更新功能）。
 * 保留原 stackbricks 包名/签名，使上层代码无需改动即可编译；
 * 如需恢复官方自动更新，用真实 stackbricks 依赖替换本目录。
 */
package org.xiaoyekotlin.brainspark.stackbricks

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import okhttp3.OkHttpClient

data class StackbricksVersionData(
    val versionName: String = "",
    val changelog: String = "",
    val forceInstallLessVersion: Int? = null,
)

class StackbricksPolicy(
    val versionName: String,
    val isAllowedToDisableCheckUpdateOnLaunch: Boolean = false,
    val isForceInstallValueCallback: Boolean = false,
)

class StackbricksStatus {
    var isTestChannel: Boolean = false
    var isCheckOnLaunch: Boolean = false
}

interface StackbricksProvider

@Composable
fun rememberStackbricksStatus(): StackbricksStatus = remember { StackbricksStatus() }

open class StackbricksEventTrigger {
    open fun onChannelChanged(isTestChannel: Boolean) {}
    open fun onCheckUpdate(isTestChannel: Boolean) {}
    open fun onCheckUpdateOnLaunchChanged(isChecked: Boolean) {}
    open fun onDownloadPackage() {}
    open fun onInstallPackage(isTestChannel: Boolean, versionData: StackbricksVersionData) {}
}

class StackbricksService(
    private val context: Context,
    private val possibleMessageProvider: List<StackbricksProvider>,
    private val possiblePackageProvider: List<StackbricksProvider>,
    private val state: StackbricksStatus,
    private val stackbricksPolicy: StackbricksPolicy,
) {
    val internalVersionData: StackbricksVersionData? = null
    fun isNeedUpdate(): StackbricksVersionData? = null
    fun getCurrentVersionName(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    }.getOrDefault("")
    fun deleteTemp() {}
}

@Composable
fun StackbricksComponent(
    service: StackbricksService,
    modifier: Modifier = Modifier,
    trigger: StackbricksEventTrigger = StackbricksEventTrigger(),
) {
}
