/*
 * 登录页 — 采用 kewu 同款 UI（COUITheme + 液态玻璃卡 + coui 输入框/按钮）
 * 业务逻辑沿用 Kewu 原有登录流程；外部链接已按需求移除。
 */
package com.kewu.app.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextField
import io.github.suqi8.coui.kmp.basic.TextFieldDefaults
import io.github.suqi8.coui.kmp.basic.TextFieldMode
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Info
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import com.kewu.app.BuildConfig
import com.kewu.app.api.ChaoxingHttpClient
import com.kewu.app.components.CustomizeClientCard
import com.kewu.app.kewuui.KewuBlue
import com.kewu.app.kewuui.KewuHapticKind
import com.kewu.app.kewuui.KewuLoginShell
import com.kewu.app.kewuui.ThreeQuarterCheck
import com.kewu.app.kewuui.kewuCardColors
import com.kewu.app.kewuui.kewuHaptic
import com.kewu.app.utilities.LocalSnackbarHostState
import com.kewu.app.utilities.UMengHelper
import com.kewu.app.utilities.chaoxingDataStore
import com.kewu.app.utilities.displaySnackbar
import com.kewu.app.utilities.sentryReport
import com.kewu.app.utilities.snackbarReport
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksComponent
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksService

@Serializable
data class LoginDestination(
    val failureNetworkRedirectPhoneNumber: String? = null
)

@Composable
fun LoginPage(
    destination: LoginDestination,
    stackbricksService: StackbricksService,
    navToCourseListDestination: () -> Unit
) {
    var phoneNumber by remember(destination.failureNetworkRedirectPhoneNumber) {
        mutableStateOf(destination.failureNetworkRedirectPhoneNumber ?: "")
    }
    var password by remember { mutableStateOf("") }
    var isLoggingIn by remember { mutableStateOf(false) }
    var loginError by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val snackbarHost = LocalSnackbarHostState.current
    val focusManager = LocalFocusManager.current
    val hapticFeedback = LocalHapticFeedback.current
    val cs = COUITheme.colorScheme

    KewuLoginShell {
        // ── 品牌头（kewu 同款：圆角方块徽 + 名称 + 副标题）──
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(KewuBlue),
                contentAlignment = Alignment.Center,
            ) {
                ThreeQuarterCheck(size = 30.dp, color = Color.White, animateEntry = false)
            }
            Spacer(Modifier.size(12.dp))
            Column {
                Text("随地大小签", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Text(
                    "Kewu · 请登录学习通账号",
                    fontSize = 12.sp,
                    color = cs.onSurfaceSecondary,
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // ── coui 原生输入框 ──
        TextField(
            value = phoneNumber,
            onValueChange = { phoneNumber = it; loginError = "" },
            modifier = Modifier.fillMaxWidth(),
            backgroundMode = TextFieldMode.Rectangle,
            colors = TextFieldDefaults.textFieldColors(backgroundColor = cs.surfaceContainer),
            label = "手机号",
            useLabelAsPlaceholder = false,
            singleLine = true,
            showClearButton = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Spacer(Modifier.height(12.dp))
        TextField(
            value = password,
            onValueChange = { password = it; loginError = "" },
            modifier = Modifier.fillMaxWidth(),
            backgroundMode = TextFieldMode.Rectangle,
            colors = TextFieldDefaults.textFieldColors(backgroundColor = cs.surfaceContainer),
            label = "密码",
            useLabelAsPlaceholder = false,
            singleLine = true,
            showClearButton = false,
            showPasswordToggle = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )

        if (loginError.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(loginError, color = cs.error, fontSize = 13.sp)
        }

        Spacer(Modifier.height(18.dp))

        // ── coui 原生主按钮 ──
        Button(
            onClick = {
                if (isLoggingIn) return@Button
                kewuHaptic(KewuHapticKind.Medium)
                focusManager.clearFocus()
                loginError = ""
                isLoggingIn = true
                coroutineScope.launch {
                    runCatching {
                        ChaoxingHttpClient.create(phoneNumber.trim(), password, context)
                        UMengHelper.onLoginEvent(context, phoneNumber)
                    }.onFailure {
                        loginError = it.message ?: "登录失败"
                        it.snackbarReport(snackbarHost, coroutineScope, "登录失败", hapticFeedback)
                        it.sentryReport()
                    }.onSuccess {
                        if (ChaoxingHttpClient.instance != null) {
                            snackbarHost.displaySnackbar("登录成功", coroutineScope)
                            navToCourseListDestination()
                        } else {
                            loginError = "登录失败，请检查账号密码"
                        }
                    }
                    isLoggingIn = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            minHeight = 50.dp,
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            Text(
                if (isLoggingIn) "登录中…" else "登录",
                color = cs.onPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        // ── 自动登录失败提示（coui Card）──
        if (destination.failureNetworkRedirectPhoneNumber != null) {
            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(0.dp),
                colors = kewuCardColors(color = cs.errorContainer.copy(alpha = 0.35f)),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    fun retryAutoLogin() {
                        coroutineScope.launch {
                            runCatching {
                                ChaoxingHttpClient.loadFromDataStore(
                                    context.chaoxingDataStore.data.first(), context
                                )
                            }.onSuccess {
                                if (ChaoxingHttpClient.instance != null) {
                                    snackbarHost.displaySnackbar("登录成功", coroutineScope)
                                    navToCourseListDestination()
                                }
                            }.onFailure {
                                it.snackbarReport(snackbarHost, coroutineScope, "登录失败", hapticFeedback)
                            }
                        }
                    }
                    Text("自动登录失败，可能是网络问题或学习通密码已修改。", fontSize = 13.sp, color = cs.onSurface)
                    Button(
                        onClick = { kewuHaptic(KewuHapticKind.Tick); retryAutoLogin() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(),
                    ) {
                        Text("尝试重新自动登录", fontSize = 14.sp, color = cs.onSurface)
                    }
                    CustomizeClientCard { retryAutoLogin() }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(COUIIcons.Info, contentDescription = null, tint = cs.onSurfaceSecondary)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "若持续出现问题，请确认账号与网络后重试。",
                            fontSize = 12.sp,
                            color = cs.onSurfaceSecondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    StackbricksComponent(stackbricksService)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text(
            "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.releaseDate}",
            fontSize = 10.sp,
            color = cs.onSurfaceVariantSummary,
        )
    }
}
