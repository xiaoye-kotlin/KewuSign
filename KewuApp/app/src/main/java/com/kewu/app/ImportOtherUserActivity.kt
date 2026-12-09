/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app

import io.github.suqi8.coui.kmp.theme.COUITheme
import android.content.Intent
import android.content.pm.PackageManager.GET_META_DATA
import android.os.Bundle
import android.os.Process
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.kewu.app.kewuui.coui.Button
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import com.kewu.app.kewuui.coui.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import io.github.suqi8.coui.kmp.basic.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umeng.analytics.MobclickAgent
import com.kewu.app.api.ChaoxingOtherUserHelper
import com.kewu.app.entity.ChaoxingImportOtherUserResultStatus
import com.kewu.app.entity.ChaoxingOtherUserSharedEntity
import com.kewu.app.utilities.ChaoxingPredictableException
import com.kewu.app.utilities.UMengHelper
import com.kewu.app.utilities.toastReport
import kotlin.system.exitProcess

class ImportOtherUserActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val versionData = packageManager.getPackageInfo(
            packageName,
            GET_META_DATA
        )
        if (UMengHelper.md5(
                packageManager.getApplicationLabel(
                    versionData.applicationInfo!!
                ).toString()
            ) != "181b23fb3bfa29181fcde41f72757e97" && UMengHelper.md5(
                packageName
            ) != "717670698be98532464cfc122894908b"
        ) {
            UMengHelper.onIllegalChannelEvent(
                this,
                versionData
            )
            MobclickAgent.onKillProcess(this)
            Process.killProcess(Process.myPid())
            exitProcess(0)
            throw ChaoxingPredictableException.ApplicationIllegalChannelException()
        }
        setContent {
            Scaffold { innerPadding ->
                Column(
                    modifier = Modifier
                        .background(COUITheme.colorScheme.surface)
                        .padding(innerPadding)
                        .padding(16.dp)
                        .fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    var errorTips by remember { mutableStateOf<String?>(null) }
                    var isLoading by remember { mutableStateOf(false) }
                    var isSuccess by remember { mutableStateOf(false) }
                    val data = intent.data
                    val phone = data?.getQueryParameter("phone")
                    val pwd = data?.getQueryParameter("pwd")
                    val name = data?.getQueryParameter("name")
                    val faceObjectIds = data?.getQueryParameter("face")
                        ?.split(',')
                        ?.filter { it.isNotBlank() }
                        ?.distinct()
                        .orEmpty()
                    val deviceCode = data?.getQueryParameter("dc")?.takeIf { it.isNotEmpty() }
                    val uniqueId = data?.getQueryParameter("uid")?.takeIf { it.isNotEmpty() }
                    val deviceModel = data?.getQueryParameter("dm")?.takeIf { it.isNotEmpty() }
                    Crossfade(errorTips) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (it == null) {
                                if (data == null) {
                                    errorTips = "数据为空，请重新打开链接导入"
                                } else {
                                    if (phone == null || pwd == null || name == null) {
                                        errorTips = "错误的链接格式，请重新打开链接导入"
                                    } else {
                                        if (isLoading) {
                                            CircularProgressIndicator()
                                        }
                                        if (isSuccess) {
                                            Icon(painterResource(R.drawable.ic_check_px80), null)
                                            Text(
                                                "$name 导入成功！",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        val hapticFeedback = LocalHapticFeedback.current
                                        LaunchedEffect(Unit) {
                                            isLoading = true
                                            runCatching {
                                                ChaoxingOtherUserHelper.saveOtherUser(
                                                    this@ImportOtherUserActivity,
                                                    ChaoxingOtherUserSharedEntity(
                                                        phone,
                                                        pwd,
                                                        name,
                                                        faceObjectIds,
                                                        deviceCode,
                                                        uniqueId,
                                                        deviceModel,
                                                    )
                                                )
                                            }.onSuccess { result ->
                                                isSuccess = true
                                                isLoading = false
                                                if (result.first == ChaoxingImportOtherUserResultStatus.SUCCESS) {
                                                    result.third.let {
                                                        UMengHelper.onAccountOtherUserAddEvent(
                                                            applicationContext,
                                                            it
                                                        )
                                                    }
                                                }
                                            }.onFailure { failure ->
                                                errorTips =
                                                    failure.message ?: failure.localizedMessage
                                                            ?: "导入失败，请重试"
                                                isLoading = false
                                                failure.toastReport(
                                                    applicationContext,
                                                    hapticFeedback = hapticFeedback
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(painterResource(R.drawable.ic_user_round_x), null)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "导入失败：$errorTips",
                                        color = com.kewu.app.kewuui.KewuAmber,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(onClick = {
                                if (isSuccess)
                                    startActivity(
                                        Intent(
                                            this@ImportOtherUserActivity,
                                            MainActivity::class.java
                                        )
                                    )
                                finish()
                            }, modifier = Modifier.fillMaxWidth()) {
                                Crossfade(isSuccess) { value ->
                                    if (value) {
                                        Text("返回主页面")
                                    } else {
                                        Text("返回")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}