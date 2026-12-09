/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app.screen

import io.github.suqi8.coui.kmp.theme.COUITheme
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.kewu.app.kewuui.coui.Button
import androidx.compose.material3.ButtonDefaults
import com.kewu.app.kewuui.coui.Card
import androidx.compose.material3.CardDefaults
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import com.kewu.app.kewuui.coui.Icon
import com.kewu.app.kewuui.coui.IconButton
import androidx.compose.material3.MaterialTheme
import com.kewu.app.kewuui.coui.OutlinedButton
import com.kewu.app.kewuui.coui.Switch
import io.github.suqi8.coui.kmp.basic.Text
import com.kewu.app.kewuui.coui.TextField
import com.kewu.app.kewuui.coui.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import com.kewu.app.BuildConfig
import com.kewu.app.R
import com.kewu.app.api.ChaoxingHttpClient
import com.kewu.app.components.CurrentDataStoreDialog
import com.kewu.app.components.CustomizeClientCard
import com.kewu.app.components.SnackbarAlertDialog
import com.kewu.app.ui.theme.FontGilroy
import com.kewu.app.utilities.LocalImageLoader
import com.kewu.app.utilities.LocalSnackbarHostState
import com.kewu.app.utilities.OnlyAppDevelopedMode
import com.kewu.app.utilities.UMengHelper
import com.kewu.app.utilities.chaoxingDataStore
import com.kewu.app.utilities.displaySnackbar
import com.kewu.app.utilities.isDevelopedMode
import com.kewu.app.utilities.sentryReport
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksComponent
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksEventTrigger
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksService
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksVersionData

@Serializable
object SettingGraphDestination

@Serializable
object SettingDestination

private const val BYPASS_BLOCKED_CHECKING_KEY = "ggg1215love"

@OnlyAppDevelopedMode
private const val COMMAND_SET_RANK_COUNT_PREFIX = "setRankCount"

@OnlyAppDevelopedMode
private const val COMMAND_ALWAYS_FORCE_SIGN_PREFIX = "alwaysForceSign "

var isAlwaysForceSign by mutableStateOf(false)

var isAllowExternalQuerySettingTipsRequested by mutableStateOf(false)

@Composable
fun SettingScreen(
    stackbricksService: StackbricksService,
    naviToLoginScreen: () -> Unit,
    naviToFavoriteLocationSetting: () -> Unit = {}
) {
    val imageLoader = LocalImageLoader.current
    Column(
        modifier = Modifier
            .padding(16.dp, 4.dp, 16.dp, 0.dp)
            .verticalScroll(rememberScrollState())
    ) {
        val context = LocalContext.current
        val hapticFeedback = LocalHapticFeedback.current
        val coroutineScope = rememberCoroutineScope()
        val snackbarHostState = LocalSnackbarHostState.current
        val displayUserEntity =
            (ChaoxingHttpClient.cloneInstance ?: ChaoxingHttpClient.instance)?.userEntity

        fun currentClientName() =
            (ChaoxingHttpClient.cloneInstance ?: ChaoxingHttpClient.instance)?.name.orEmpty()
        var isShowSignoffDialog by remember { mutableStateOf(false) }
        var isBypassBlockedChecking by remember { mutableStateOf(false) }
        var isUnblockDialog by remember { mutableStateOf(false) }
        var isIgnoreAllConsistentDeviceCodeComponents by remember { mutableStateOf(false) }
        var isAllowExternalProviderFetchInformation by remember { mutableStateOf(false) }
        var isExternalProviderInformationTipsDialogVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            context.chaoxingDataStore.data.first().apply {
                isBypassBlockedChecking = bypassBlockedChecking
                isIgnoreAllConsistentDeviceCodeComponents =
                    preferences.isIgnoreAllConsistentDeviceCodeComponents
                isAllowExternalProviderFetchInformation =
                    preferences.isAllowExternalProviderFetchInformation
            }
            if (isAllowExternalQuerySettingTipsRequested) {
                isAllowExternalQuerySettingTipsRequested = false
                isExternalProviderInformationTipsDialogVisible = true
            }
            launch(Dispatchers.IO) {
                stackbricksService.deleteTemp()
            }
        }
        if (isUnblockDialog) {
            var inputPassword by remember { mutableStateOf("") }
            SnackbarAlertDialog(onDismissRequest = {
                isUnblockDialog = false
            }, title = {
                Text("输入密码：")
            }, text = {
                TextField(inputPassword, onValueChange = {
                    inputPassword = it
                }, label = {
                    Text("密码")
                })
            }, dismissButton = {
                OutlinedButton(onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                    isUnblockDialog = false
                }) {
                    Text("取消")
                }
            }, confirmButton = {
                val dialogSnackbarHost = LocalSnackbarHostState.current
                Button(onClick = {
                    if (inputPassword == BYPASS_BLOCKED_CHECKING_KEY) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        coroutineScope.launch(Dispatchers.IO) {
                            isBypassBlockedChecking = true
                            dialogSnackbarHost.displaySnackbar(
                                "成功解锁@BypassBlockedChecking",
                                coroutineScope
                            )
                            context.chaoxingDataStore.updateData {
                                it.toBuilder().setBypassBlockedChecking(true).build()
                            }
                        }
                    } else if (inputPassword.startsWith(COMMAND_SET_RANK_COUNT_PREFIX)) {
                        inputPassword.substringAfter(COMMAND_SET_RANK_COUNT_PREFIX).toIntOrNull()
                            ?.let { count ->
                                coroutineScope.launch(Dispatchers.IO) {
                                    context.chaoxingDataStore.updateData {
                                        it.toBuilder().setPreferences(
                                            it.preferences.toBuilder()
                                                .setDisplayRankCount(count.coerceAtLeast(5))
                                        ).build()
                                    }
                                    dialogSnackbarHost.displaySnackbar(
                                        "已设置排行榜显示数量为$count",
                                        coroutineScope
                                    )
                                }
                            }
                    } else if (inputPassword.startsWith(COMMAND_ALWAYS_FORCE_SIGN_PREFIX)) {
                        inputPassword.substringAfter(COMMAND_ALWAYS_FORCE_SIGN_PREFIX)
                            .toBooleanStrictOrNull()
                            ?.let { value ->
                                coroutineScope.launch(Dispatchers.IO) {
                                    context.chaoxingDataStore.updateData {
                                        it.toBuilder().setPreferences(
                                            it.preferences.toBuilder()
                                                .setAlwaysForceSign(value)
                                        ).build()
                                    }
                                    dialogSnackbarHost.displaySnackbar(
                                        "已设置${if (value) "总是强制签到" else "不总是强制签到"}",
                                        coroutineScope
                                    )
                                }
                            }
                    } else {
                        dialogSnackbarHost.displaySnackbar(
                            "密码错误",
                            coroutineScope
                        )
                    }
                }) {
                    Text("确认")
                }
            })
        }
        StackbricksComponent(
            stackbricksService,
            trigger = object : StackbricksEventTrigger() {
                override fun onChannelChanged(isTestChannel: Boolean) {
                    UMengHelper.onStackbricksTestChannelChangedEvent(
                        context,
                        currentClientName(),
                        isTestChannel
                    )
                }

                override fun onCheckUpdate(isTestChannel: Boolean) {
                    UMengHelper.onStackbricksCheckUpdateEvent(
                        context,
                        currentClientName()
                    )
                }

                override fun onCheckUpdateOnLaunchChanged(isChecked: Boolean) {
                    UMengHelper.onStackbricksCheckOnLaunchChangedEvent(
                        context,
                        currentClientName(),
                        isChecked
                    )
                }

                override fun onDownloadPackage() {

                }

                override fun onInstallPackage(
                    isTestChannel: Boolean,
                    versionData: StackbricksVersionData
                ) {
                    if (isTestChannel)
                        UMengHelper.onStackbricksInstallTestChannelEvent(
                            context,
                            currentClientName(),
                            versionData
                        )
                    else
                        UMengHelper.onStackbricksInstallNewestEvent(
                            context,
                            currentClientName(),
                            versionData
                        )
                }
            }
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (isShowSignoffDialog) {
            SnackbarAlertDialog(
                onDismissRequest = { isShowSignoffDialog = false },
                title = { Text("确定要登出吗？") },
                text = {
                    Text("当你登出时，你的签到统计数据和代签用户不会丢失。")
                },
                dismissButton = {
                    OutlinedButton(onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                        isShowSignoffDialog = false
                    }) {
                        Text("取消")
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            coroutineScope.launch {
                                ChaoxingHttpClient.cloneInstance = null
                                context.chaoxingDataStore.updateData {
                                    it.toBuilder()
                                        .clearLoginSession()
                                        .build()
                                }
                                UMengHelper.profileSignOff()
                                naviToLoginScreen()
                            }
                        }
                    ) {
                        Text("登出")
                    }
                }
            )
        }
        displayUserEntity?.let { entity ->
            // kewu 同款：coui Card 用户资料卡（头像 + 姓名 + 学校 + 登出）
            val client = ChaoxingHttpClient.cloneInstance ?: ChaoxingHttpClient.instance
            val schoolName = entity.fidList
                .firstOrNull { it.first == client?.configuredFid }?.second
                ?: entity.fidList.firstOrNull()?.second.orEmpty()
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = COUITheme.colorScheme.surfaceContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        entity.pic,
                        imageLoader = imageLoader,
                        contentDescription = "头像",
                        modifier = Modifier
                            .height(52.dp)
                            .width(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(Modifier.padding(start = 12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            entity.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = COUITheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (schoolName.isNotBlank()) "$schoolName · ${entity.phoneNumber}" else entity.phoneNumber,
                            fontSize = 12.sp,
                            color = COUITheme.colorScheme.onSurfaceSecondary,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                            isShowSignoffDialog = true
                        }
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_log_out),
                            null,
                            tint = COUITheme.colorScheme.onSurfaceSecondary
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))


        Button(
            onClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                naviToFavoriteLocationSetting()
            },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7FB0DC))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_map_pinned),
                    contentDescription = null,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        "收藏的签到位置",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 18.sp
                    )
                    Text(
                        "在地图上收藏常用的签到位置，位置签到时可以直接选用。",
                        fontSize = 10.sp,
                        lineHeight = 12.sp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Spacer(modifier = Modifier.height(8.dp))
        CustomizeClientCard()
        Spacer(modifier = Modifier.height(8.dp))
        // 科技切换：回到启动选择页（校园跑科技 / 随地签科技）
        Card(
            onClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                context.startActivity(
                    Intent(context, com.kewu.app.campusrun.LaunchChoiceActivity::class.java)
                )
                (context as? android.app.Activity)?.finish()
            },
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = COUITheme.colorScheme.surfaceContainer
            )
        ) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("科技切换", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = COUITheme.colorScheme.onSurface)
                    Text(
                        "在校园跑科技与随地签科技之间切换",
                        fontSize = 11.sp,
                        color = COUITheme.colorScheme.onSurfaceSecondary,
                    )
                }
                Text("›", fontSize = 20.sp, color = COUITheme.colorScheme.onSurfaceSecondary)
            }
        }
        // 外部链接（GitHub 主页 / 联系邮箱）已按需求移除
        Spacer(modifier = Modifier.height(8.dp))
        var clickCount by remember { mutableIntStateOf(0) }
        Text(
            "Kewu ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})," +
                    " channel: ${BuildConfig.umengChannel}," +
                    " buildDate: ${BuildConfig.releaseDate}," +
                    " " +
                    "${if (isBypassBlockedChecking) " BypassBlockedChecking," else ""} " +
                    "developed by @xiaoye-kotlin, All Rights Reserved.",
            fontSize = 10.sp,
            lineHeight = 12.sp,
            color = Color.Gray,
            modifier = Modifier.clickable {
                if (isBypassBlockedChecking || clickCount++ == 0) {
                    val clipboard =
                        context.getSystemService(ClipboardManager::class.java)?.primaryClip?.getItemAt(
                            0
                        )?.text
                    if (clipboard == BYPASS_BLOCKED_CHECKING_KEY) {
                        isBypassBlockedChecking = true
                        snackbarHostState.displaySnackbar(
                            "成功解锁@BypassBlockedChecking",
                            coroutineScope
                        )
                        coroutineScope.launch(Dispatchers.IO) {
                            context.chaoxingDataStore.updateData {
                                it.toBuilder().setBypassBlockedChecking(true).build()
                            }
                        }
                    } else {
                        isUnblockDialog = true
                    }
                }
            }
        )
        var isUiDevelopedMode by remember { mutableStateOf(isDevelopedMode) }
        // kewu 同款：设置项整体放进一张 coui Card 分组（灰底页面 + 白卡边界）
        Card(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().zIndex(1f),
            colors = CardDefaults.cardColors(
                containerColor = COUITheme.colorScheme.surfaceContainer
            )
        ) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Spacer(modifier = Modifier.height(2.dp))
            fun setIgnoreAllConsistentDeviceCodeComponents(checked: Boolean) {
                isIgnoreAllConsistentDeviceCodeComponents = checked
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                coroutineScope.launch(Dispatchers.IO) {
                    context.chaoxingDataStore.updateData {
                        it.toBuilder().setPreferences(
                            it.preferences.toBuilder().setIsIgnoreAllConsistentDeviceCodeComponents(
                                isIgnoreAllConsistentDeviceCodeComponents
                            ).build()
                        ).build()
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_tablet_smartphone_check),
                    contentDescription = null,
                    tint = COUITheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    "关闭设备码提示图标",
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .clickable {
                            setIgnoreAllConsistentDeviceCodeComponents(
                                !isIgnoreAllConsistentDeviceCodeComponents
                            )
                        },
                    lineHeight = 15.sp
                )
                VerticalDivider(
                    modifier = Modifier
                        .height(32.dp)
                        .padding(horizontal = 6.dp)
                )
                Switch(isIgnoreAllConsistentDeviceCodeComponents, onCheckedChange = { checked ->
                    setIgnoreAllConsistentDeviceCodeComponents(checked)
                })
            }

            Spacer(modifier = Modifier.height(2.dp))
            fun setAllowExternalProviderFetchInformation(checked: Boolean) {
                isAllowExternalProviderFetchInformation = checked
                hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                coroutineScope.launch(Dispatchers.IO) {
                    context.chaoxingDataStore.updateData {
                        it.toBuilder().setPreferences(
                            it.preferences.toBuilder().setIsAllowExternalProviderFetchInformation(
                                isAllowExternalProviderFetchInformation
                            ).build()
                        ).build()
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_server_plus),
                    contentDescription = null,
                    tint = COUITheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    "允许其他应用查询学习通信息",
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .clickable {
                            setAllowExternalProviderFetchInformation(
                                !isAllowExternalProviderFetchInformation
                            )
                        },
                    lineHeight = 16.sp
                )
                IconButton(onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                    isExternalProviderInformationTipsDialogVisible = true
                }) {
                    Icon(
                        painterResource(R.drawable.ic_circle_question_mark),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = Color.Gray
                    )
                }
                VerticalDivider(
                    modifier = Modifier
                        .height(32.dp)
                        .padding(horizontal = 6.dp)
                )
                Switch(isAllowExternalProviderFetchInformation, onCheckedChange = { checked ->
                    setAllowExternalProviderFetchInformation(checked)
                })
            }
            if (isExternalProviderInformationTipsDialogVisible) {
                SnackbarAlertDialog(onDismissRequest = {
                    isExternalProviderInformationTipsDialogVisible = false
                }, confirmButton = {
                    Button(onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                        isExternalProviderInformationTipsDialogVisible = false
                    }) {
                        Text("我知道了")
                    }
                }, icon = {
                    Icon(painterResource(R.drawable.ic_triangle_alert), null)
                }, text = {
                    Column {
                        Text(buildAnnotatedString {
                            withStyle(SpanStyle(color = Color.Red)) {
                                append("启用此选项会允许其他应用查询你的学习通相关信息")
                            }
                            append(
                                "，包括但不限于加入的课程信息以及签到事件信息。关闭此选项不会阻止其他应用请求跳转到签到页或课程详情页的操作。"
                            )
                        })
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text("你可以随时在设置页修改此设置。")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Switch(
                                isAllowExternalProviderFetchInformation,
                                onCheckedChange = { checked ->
                                    setAllowExternalProviderFetchInformation(checked)
                                })
                            Text(
                                "允许其他应用查询学习通信息",
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 8.dp)
                                    .clickable {
                                        setAllowExternalProviderFetchInformation(
                                            !isAllowExternalProviderFetchInformation
                                        )
                                    }
                            )
                        }
                    }
                })
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painterResource(R.drawable.ic_wrench),
                    contentDescription = null,
                    tint = COUITheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    "启用开发模式",
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .clickable {
                            isUiDevelopedMode = !isUiDevelopedMode
                            isDevelopedMode = !isUiDevelopedMode
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                            coroutineScope.launch(Dispatchers.IO) {
                                context.chaoxingDataStore.updateData {
                                    it.toBuilder().setPreferences(
                                        it.preferences.toBuilder().setIsDevelopedMode(
                                            isUiDevelopedMode
                                        ).build()
                                    ).build()
                                }
                            }
                        },
                    lineHeight = 15.sp
                )
                VerticalDivider(
                    modifier = Modifier
                        .height(32.dp)
                        .padding(horizontal = 6.dp)
                )
                Switch(isUiDevelopedMode, onCheckedChange = { value ->
                    isUiDevelopedMode = value
                    isDevelopedMode = value
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                    coroutineScope.launch(Dispatchers.IO) {
                        context.chaoxingDataStore.updateData {
                            it.toBuilder().setPreferences(
                                it.preferences.toBuilder().setIsDevelopedMode(value).build()
                            ).build()
                        }
                    }
                })
            }
        }
        @OnlyAppDevelopedMode AnimatedVisibility(
            isUiDevelopedMode,
            enter = slideInVertically(),
            exit = slideOutVertically()
        ) {
            Column {
                var isDataStoreDialogVisible by remember { mutableStateOf(false) }
                Button(onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                    coroutineScope.launch(Dispatchers.IO) {
                        context.chaoxingDataStore.updateData {
                            it.toBuilder().clearLearntTooltips().build()
                        }
                    }
                }) {
                    Text("ResetAllStoredLearntTooltips")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
                    isDataStoreDialogVisible = true
                }) {
                    Text("LoadCurrentDataStore")
                }
                if (isDataStoreDialogVisible) {
                    CurrentDataStoreDialog(onDismissRequest = {
                        isDataStoreDialogVisible = false
                    })
                }
            }
        }
        }
    }
}
