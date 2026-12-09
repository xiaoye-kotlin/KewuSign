/*
 * Copyright (c) 2025-2026, @xiaoye-kotlin (@海蓝色的咕咕鸽). All Rights Reserved.
 * Author: xiaoye-kotlin@163.com (Github: https://github.com/xiaoye-kotlin) and Brainspark (previously RenegadeCreation)
 * Repository: https://github.com/xiaoye-kotlin/Kewu
 */

package com.kewu.app

//noinspection UsingMaterialAndMaterial3Libraries
//noinspection UsingMaterialAndMaterial3Libraries
//noinspection UsingMaterialAndMaterial3Libraries
import io.github.suqi8.coui.kmp.theme.COUITheme
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Debug
import android.os.Process
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.ContentAlpha
import androidx.compose.material3.AlertDialog
import com.kewu.app.kewuui.coui.Badge
import com.kewu.app.kewuui.coui.BadgedBox
import com.kewu.app.kewuui.coui.Button
import com.kewu.app.kewuui.coui.Icon
import androidx.compose.material3.MaterialTheme
import com.kewu.app.kewuui.coui.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import io.github.suqi8.coui.kmp.basic.Text
import com.kewu.app.kewuui.coui.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.kewu.app.kewuui.KewuNavItem
import com.kewu.app.kewuui.KewuLiquidGlassNavBar
import com.kewu.app.kewuui.KewuTheme
import com.kewu.app.kewuui.KEWU_NAV_ITEMS
import com.kewu.app.kewuui.kewuAppContext
import com.kewu.app.kewuui.KewuHapticKind
import com.kewu.app.kewuui.kewuHaptic
import com.kewu.app.kewuui.kewuSlidePassHaptic
import com.kewu.app.kewuui.liquidglass.rememberGlassBackdrop
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.baidu.location.LocationClient
import com.baidu.mapapi.SDKInitializer
import com.umeng.analytics.MobclickAgent
import io.sentry.android.core.SentryAndroid
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import com.kewu.app.api.ChaoxingCourseHelper
import com.kewu.app.api.ChaoxingFaceHelper
import com.kewu.app.api.ChaoxingHttpClient
import com.kewu.app.api.ChaoxingHttpRequesterPool
import com.kewu.app.components.CenterCircularProgressIndicator
import com.kewu.app.components.CloneSessionTips
import com.kewu.app.components.FavoriteLocationSettingComponent
import com.kewu.app.components.FavoriteLocationSettingDestination
import com.kewu.app.components.chaoxingClientInfo
import com.kewu.app.entity.ChaoxingClientInfo
import com.kewu.app.entity.ChaoxingCourseEntity
import com.kewu.app.entity.ChaoxingEasemobIMGroup
import com.kewu.app.entity.ChaoxingSignActivityEntity
import com.kewu.app.entity.NavigationBarItemData
import com.kewu.app.screen.CourseDetailDestination
import com.kewu.app.screen.CourseDetailScreen
import com.kewu.app.screen.CourseListDestination
import com.kewu.app.screen.CourseListScreen
import com.kewu.app.screen.GestureSignDestination
import com.kewu.app.screen.GestureSignScreen
import com.kewu.app.screen.GetLocationDestination
import com.kewu.app.screen.GroupDetailDestination
import com.kewu.app.screen.GroupDetailScreen
import com.kewu.app.screen.GroupListDestination
import com.kewu.app.screen.GroupListScreen
import com.kewu.app.screen.LocationSignScreen
import com.kewu.app.screen.LoginDestination
import com.kewu.app.screen.LoginPage
import com.kewu.app.screen.OtherUserDestination
import com.kewu.app.screen.OtherUserGraphDestination
import com.kewu.app.screen.OtherUserScreen
import com.kewu.app.screen.PasswordSignDestination
import com.kewu.app.screen.PasswordSignScreen
import com.kewu.app.screen.PhotoSignDestination
import com.kewu.app.screen.PhotoSignScreen
import com.kewu.app.screen.QRCodeSignDestination
import com.kewu.app.screen.QRCodeSignScreen
import com.kewu.app.screen.SettingDestination
import com.kewu.app.screen.SettingGraphDestination
import com.kewu.app.screen.SettingScreen
import com.kewu.app.screen.SignGraphDestination
import com.kewu.app.screen.WelcomeDestination
import com.kewu.app.screen.WelcomeScreen
import com.kewu.app.screen.isAllowExternalQuerySettingTipsRequested
import com.kewu.app.screen.isAlwaysForceSign
import com.kewu.app.ui.theme.KewuAppTheme
import com.kewu.app.ui.theme.Orange
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import kotlinx.coroutines.delay
import com.kewu.app.components.UpdateAvailableDialog
import com.kewu.app.utilities.GitHubUpdateChecker
import com.kewu.app.utilities.UpdateInfo
import com.kewu.app.utilities.ChaoxingParseDataException
import com.kewu.app.utilities.ChaoxingPredictableException
import com.kewu.app.utilities.LocalImageLoader
import com.kewu.app.utilities.LocalSnackbarHostState
import com.kewu.app.utilities.UMengHelper
import com.kewu.app.utilities.chaoxingDataStore
import com.kewu.app.utilities.isDevelopedMode
import com.kewu.app.utilities.requirePredictable
import com.kewu.app.utilities.sentryReport
import com.kewu.app.utilities.toastReport
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksPolicy
import org.xiaoyekotlin.brainspark.stackbricks.StackbricksService
import org.xiaoyekotlin.brainspark.stackbricks.rememberStackbricksStatus
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.reflect.typeOf
import kotlin.system.exitProcess

class MainActivity : ComponentActivity() {
    companion object {
        const val INTENT_EXTRA_EXIT_FLAG = "intent_extra_exit_flag"
    }

    private var pendingSignRequest by mutableStateOf<ExternalSignRequest?>(null)

    private var isPendingOpenAllowExternalQuerySetting by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // kewu UI：注入 Vibrator 上下文（供液态玻璃导航栏 / 状态卡震动反馈）
        kewuAppContext = applicationContext
        pendingSignRequest = intent.parseExternalSignRequest()
        isPendingOpenAllowExternalQuerySetting =
            intent.isOpenSettingToAllowExternalQueryPermission()
        @Suppress("DEPRECATION")
        val versionData = packageManager.getPackageInfo(
            packageName,
            (PackageManager.GET_META_DATA or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES))
        )
        val verifiedSignature = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            versionData.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            versionData.signatures
        }?.joinToString {
            MessageDigest.getInstance("SHA-256").digest(it.toByteArray())
                .joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
        }
        SentryAndroid.init(this) { options ->
            if (Debug.isDebuggerConnected()) {
                options.isEnabled = false
            }

            options.setTracePropagationTargets(emptyList<String>())

            val versionName = versionData.versionName!!
            if (versionName.contains("rc"))
                options.environment = "rc"
            else if (versionName.contains("beta"))
                options.environment = "beta"
            else if (versionName.contains("alpha")) {
                options.environment = "alpha"
                options.isAnrEnabled = false
            } else
                options.environment = "stable"
            val ignoreExceptions = listOf(
                "ChaoxingGetUserInfoException",
                "NoAvailableManifestException",
                "NoAvailablePackageException",
                "ForgottenCoroutineScopeException",
                "LeftCompositionCancellationException",
                "SocketTimeoutException",
                "UnknownHostException",
                "ConnectException",
                "SSLHandshakeException",
                "SocketException"
            )
            options.beforeSend = { event, _ ->
                event.setExtra("sign", verifiedSignature)
                if (ignoreExceptions.contains(event.throwable?.javaClass?.simpleName)) {
                    null
                } else {
                    (event.throwable as? ChaoxingParseDataException)?.let {
                        event.setExtra("data", it.data ?: "empty")
                    }
                    event
                }
            }
        }
        UMengHelper.preInit(this)
        enableEdgeToEdge()
        setContent {
            val hapticFeedback = LocalHapticFeedback.current
            val navController = rememberNavController()
            var isNewVersionAvailable by remember {
                mutableStateOf(false)
            }
            // GitHub 更新检测：循环轮询，命中新版本时弹窗（进程内只提示一次）
            var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
            val updateContext = LocalContext.current
            LaunchedEffect(Unit) {
                while (true) {
                    runCatching {
                        GitHubUpdateChecker.fetchLatest()?.let { latest ->
                            if (
                                GitHubUpdateChecker.isNewer(latest.tagName, BuildConfig.VERSION_NAME) &&
                                !GitHubUpdateChecker.hasNotified(latest.tagName)
                            ) {
                                GitHubUpdateChecker.markNotified(latest.tagName)
                                updateInfo = latest
                                isNewVersionAvailable = true
                            }
                        }
                    }.onFailure { it.sentryReport() }
                    delay(GitHubUpdateChecker.CHECK_INTERVAL_MS)
                }
            }
            updateInfo?.let { info ->
                UpdateAvailableDialog(
                    info = info,
                    currentVersion = BuildConfig.VERSION_NAME,
                    onDismiss = { updateInfo = null },
                    onOpen = {
                        runCatching<Unit> {
                            updateContext.startActivity(
                                Intent(Intent.ACTION_VIEW, info.releaseUrl.toUri())
                            )
                        }.onFailure { it.sentryReport() }
                        updateInfo = null
                    },
                )
            }
            var destination by remember { mutableStateOf<Any?>(null) }
            LaunchedEffect(destination) {
                val loginDestination = destination as? LoginDestination ?: return@LaunchedEffect
                if (ChaoxingHttpClient.instance != null) return@LaunchedEffect
                if (navController.currentBackStackEntry?.destination?.hasRoute(LoginDestination::class) == true) return@LaunchedEffect
                runCatching {
                    navController.navigate(loginDestination) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }.onFailure {
                    it.sentryReport()
                }
            }
            val snackbarHostState = remember { SnackbarHostState() }
            KewuAppTheme {
                KewuTheme {
                    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
                        // ── kewu 液态玻璃导航栏状态 ──
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination
                        val currentTabIndex = when {
                            currentDestination?.hierarchy?.any {
                                it.hasRoute(SignGraphDestination::class)
                            } == true -> 0
                            currentDestination?.hierarchy?.any {
                                it.hasRoute(OtherUserGraphDestination::class)
                            } == true -> 1
                            currentDestination?.hierarchy?.any {
                                it.hasRoute(SettingGraphDestination::class)
                            } == true -> 2
                            else -> -1
                        }
                        val isBottomBarVisible by remember(currentDestination) {
                            mutableStateOf(
                                listOf(WelcomeDestination::class, LoginDestination::class)
                                    .any { currentDestination?.hasRoute(it) ?: false }.not()
                            )
                        }
                        var glassSelected by remember { mutableStateOf(0) }
                        var glassPreview by remember { mutableStateOf(0) }
                        var glassPreviewFloat by remember { mutableStateOf(0f) }
                        val glassTabW = remember { mutableStateOf(0f) }
                        val glassCenterAnim = remember { Animatable(0f) }
                        val glassScope = rememberCoroutineScope()
                        var glassBubbleJob by remember { mutableStateOf<Job?>(null) }
                        val glassBackdrop = rememberGlassBackdrop()

                        // 泡泡统一滑行入口：取消旧任务 → 从当前位置携带速度改奔新目标（kewu 同款）
                        val slideGlassBubbleTo: (Float) -> Unit = { targetPx ->
                            if (glassTabW.value > 0f) {
                                glassBubbleJob?.cancel()
                                glassBubbleJob = glassScope.launch {
                                    val v = glassCenterAnim.velocity.coerceIn(-1800f, 1800f)
                                    glassCenterAnim.kewuSlidePassHaptic(
                                        targetValue = targetPx,
                                        tabW = glassTabW.value,
                                        animationSpec = spring(
                                            dampingRatio = 0.8f,
                                            stiffness = 260f
                                        ),
                                        initialVelocity = v,
                                    ) { kewuHaptic(KewuHapticKind.Tick) }
                                    if (kotlin.math.abs(glassCenterAnim.value - targetPx) > 1f) {
                                        glassCenterAnim.animateTo(
                                            targetValue = targetPx,
                                            animationSpec = spring(
                                                dampingRatio = 0.85f,
                                                stiffness = 260f
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                        // 导航到指定 tab（沿用原 BottomNavigationItem 的导航语义）
                        val navigateToTab: (Int) -> Unit = { idx ->
                            val graph = when (idx) {
                                0 -> SignGraphDestination
                                1 -> OtherUserGraphDestination
                                2 -> SettingGraphDestination
                                else -> SignGraphDestination
                            }
                            if (destination != null) {
                                runCatching {
                                    if (currentTabIndex == idx) {
                                        navController.navigate(graph) {
                                            popUpTo(graph) { inclusive = false }
                                            launchSingleTop = true
                                        }
                                    } else {
                                        navController.navigate(graph) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }.onFailure {
                                    it.sentryReport()
                                    it.printStackTrace()
                                }
                            }
                        }
                        LaunchedEffect(currentTabIndex) {
                            if (currentTabIndex >= 0) {
                                glassSelected = currentTabIndex
                                glassPreview = currentTabIndex
                                slideGlassBubbleTo(
                                    currentTabIndex * glassTabW.value + glassTabW.value / 2f
                                )
                            }
                        }
                        // 返回键：在「代签 / 设置」tab 时先回到「签到」，不要直接退出 App。
                        // （各 tab 内部的子页面仍由 NavHost 自己的返回栈优先处理）
                        BackHandler(enabled = currentTabIndex == 1 || currentTabIndex == 2) {
                            kewuHaptic(KewuHapticKind.Light)
                            glassSelected = 0
                            glassPreview = 0
                            navigateToTab(0)
                        }
                        Scaffold(
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.zIndex(9999f)
                            )
                        },
                    ) { innerPadding ->
                        val state = rememberStackbricksStatus()
                        // 自动更新（stackbricks）已停用，且不再保留任何外部 CDN 配置。
                        val stackbricksService = remember {
                            StackbricksService(
                                this,
                                possibleMessageProvider = emptyList(),
                                possiblePackageProvider = emptyList(),
                                state = state,
                                stackbricksPolicy = StackbricksPolicy(
                                    versionName = BuildConfig.VERSION_NAME,
                                    isAllowedToDisableCheckUpdateOnLaunch = false,
                                    isForceInstallValueCallback = false,
                                ),
                            )
                        }
                        // 根 Box：内容在上层绘制进玻璃采样层，底部液态玻璃导航栏作为浮层叠在内容之上
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                        Column(
                            modifier = Modifier
                                .background(COUITheme.colorScheme.surface)
                                .padding(innerPadding)
                                // 全局留白：所有页面内容都落在底部液态玻璃导航栏之上，控件不被遮挡
                                .padding(bottom = 96.dp)
                                .fillMaxSize()
                                // kewu 液态玻璃：内容区作为被采样层，供底部导航泡泡折射/模糊
                                .layerBackdrop(glassBackdrop)
                        ) {
                            val imageLoader = remember {
                                ImageLoader.Builder(applicationContext).components {
                                    add(
                                        OkHttpNetworkFetcherFactory(
                                            callFactory = {
                                                ChaoxingHttpClient.instance?.okHttpClient
                                                    ?: OkHttpClient()
                                            })
                                    )
                                }.diskCache {
                                    DiskCache.Builder()
                                        .directory(applicationContext.cacheDir.resolve("image_cache"))
                                        .maxSizePercent(0.02)
                                        .build()
                                }.crossfade(true).build()
                            }
                            CompositionLocalProvider(LocalImageLoader provides imageLoader) {
                                LaunchedEffect(Unit) {
                                    withContext(Dispatchers.IO) {
                                        val datastore =
                                            applicationContext.chaoxingDataStore.data.first()
                                        ChaoxingHttpRequesterPool.initialize(datastore.otherUsersList)
                                        ChaoxingFaceHelper.storedFaceRecognitionImages.setValue(
                                            datastore.faceRecognitionConfiguresMap.mapValues { it.value.imagesList }
                                        )
                                        if (datastore.agreeTerms) {
                                            UMengHelper.init(applicationContext)
                                            LocationClient.setAgreePrivacy(true)
                                            SDKInitializer.setAgreePrivacy(applicationContext, true)
                                        }
                                        chaoxingClientInfo = ChaoxingClientInfo.resolve(
                                            datastore.preferences.customizedUserAgent,
                                            datastore.preferences.customizedPackageName
                                        )
                                        isDevelopedMode = datastore.preferences.isDevelopedMode
                                        isAlwaysForceSign = datastore.preferences.alwaysForceSign
                                        destination =
                                            when {
                                                // 「首次打开声明界面」已按用户要求移除：新用户直接进入登录/首页
                                                !datastore.hasLoginSession() -> LoginDestination()
                                                else -> {
                                                    runCatching {
                                                        ChaoxingHttpClient.loadFromDataStore(
                                                            datastore,
                                                            applicationContext
                                                        )
                                                        return@runCatching SignGraphDestination
                                                    }.onSuccess {
                                                        launch {
                                                            if (UMengHelper.md5(
                                                                    packageManager.getApplicationLabel(
                                                                        versionData.applicationInfo!!
                                                                    ).toString()
                                                                ) != "181b23fb3bfa29181fcde41f72757e97" && UMengHelper.md5(
                                                                    packageName
                                                                ) != "717670698be98532464cfc122894908b"
                                                            ) {
                                                                UMengHelper.onIllegalChannelEvent(
                                                                    this@MainActivity,
                                                                    versionData
                                                                )
                                                                MobclickAgent.onKillProcess(this@MainActivity)
                                                                Process.killProcess(Process.myPid())
                                                                exitProcess(0)
                                                                @Suppress("KotlinUnreachableCode")
                                                                throw ChaoxingPredictableException.ApplicationIllegalChannelException()
                                                            }
                                                        }
                                                    }.getOrElse {
                                                        it.printStackTrace()
                                                        withContext(Dispatchers.Main) {
                                                            Toast.makeText(
                                                                applicationContext,
                                                                "初始化客户端失败，可能是网络问题或登录过期。",
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        }
                                                        LoginDestination(failureNetworkRedirectPhoneNumber = datastore.loginSession.phoneNumber)
                                                    }
                                                }
                                            }

                                    }
                                }
                                if (destination == null) {
                                    CenterCircularProgressIndicator(isDelay = false)
                                } else {
                                    val coroutineScope = rememberCoroutineScope()
                                    val isCloning =
                                        ChaoxingHttpClient.cloneInstance != null
                                    val exitCloneMode = {
                                        hapticFeedback.performHapticFeedback(
                                            HapticFeedbackType.ContextClick
                                        )
                                        ChaoxingHttpClient.exitCloning(
                                            coroutineScope,
                                            snackbarHostState
                                        )
                                        navController.navigate(CourseListDestination(false)) {
                                            popUpTo(navController.graph.id) {
                                                inclusive = true
                                            }
                                        }
                                    }
                                    var showExitCloneDialog by remember { mutableStateOf(false) }
                                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                                    val isInSignGraph =
                                        navBackStackEntry?.destination?.hierarchy?.any {
                                            it.hasRoute(SignGraphDestination::class)
                                        } == true
                                    BackHandler(
                                        enabled = isCloning &&
                                                navBackStackEntry?.destination?.hasRoute(
                                                    OtherUserDestination::class
                                                ) == true &&
                                                navController.previousBackStackEntry == null
                                    ) {
                                        showExitCloneDialog = true
                                    }
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        AnimatedVisibility(
                                            isCloning && isInSignGraph,
                                            enter = slideInVertically(
                                                animationSpec = tween(300), initialOffsetY = { -it }
                                            ) + fadeIn(
                                                animationSpec = tween(300)
                                            ),
                                            exit = slideOutVertically(
                                                animationSpec = tween(300), targetOffsetY = { -it }
                                            ) + fadeOut(
                                                animationSpec = tween(300)
                                            )
                                        ) {
                                            CloneSessionTips(onExitCloning = exitCloneMode)
                                        }
                                        NavHost(
                                            navController,
                                            destination!!,
                                            enterTransition = {
                                                slideInHorizontally(
                                                    initialOffsetX = { it }
                                                )
                                            },
                                            exitTransition = {
                                                slideOutHorizontally(
                                                    targetOffsetX = { -it / 2 }
                                                ) + scaleOut(
                                                    targetScale = 0.7f
                                                ) + fadeOut()
                                            },
                                            popEnterTransition = {
                                                slideInHorizontally(
                                                    initialOffsetX = { -it / 2 }
                                                ) + scaleIn(
                                                    initialScale = 0.7f
                                                ) + fadeIn()
                                            },
                                            popExitTransition = {
                                                slideOutHorizontally(
                                                    targetOffsetX = { it }
                                                )
                                            },
                                            predictivePopEnterTransition = {
                                                slideInHorizontally(
                                                    initialOffsetX = { -it / 2 }
                                                ) + scaleIn(
                                                    initialScale = 0.7f
                                                ) + fadeIn()
                                            },
                                            predictivePopExitTransition = {
                                                slideOutHorizontally(
                                                    targetOffsetX = { it }
                                                )
                                            },
                                        ) {
                                            navigation<SignGraphDestination>(startDestination = CourseListDestination()) {
                                                composable<CourseListDestination> { entry ->
                                                    CourseListScreen(
                                                        entry.toRoute(),
                                                        stackbricksService,
                                                        navToDetailDestination = {
                                                            navController.navigate(it)
                                                        },
                                                        onNewVersionAvailable = {
                                                            isNewVersionAvailable = true
                                                        },
                                                        navToSignActivityDestination = {
                                                            navController.navigate(it)
                                                        },
                                                        navToSettingDestination = {
                                                            navController.navigate(
                                                                SettingDestination
                                                            ) {
                                                                popUpTo<CourseListDestination> {
                                                                    inclusive = true
                                                                    saveState = true
                                                                }
                                                                restoreState = true
                                                            }
                                                        }, navToLoginDestination = {
                                                            navController.navigate(
                                                                LoginDestination(
                                                                    failureNetworkRedirectPhoneNumber = ChaoxingHttpClient.instance?.phoneNumber
                                                                )
                                                            ) {
                                                                popUpTo<CourseListDestination> {
                                                                    inclusive = true
                                                                    saveState = true
                                                                }
                                                                restoreState = true
                                                            }
                                                        }, navToGroupDestination = {
                                                            navController.navigate(
                                                                GroupListDestination(
                                                                    it
                                                                )
                                                            )
                                                        })
                                                }
                                                composable<GroupDetailDestination>(
                                                    typeMap = mapOf(
                                                        typeOf<List<ChaoxingEasemobIMGroup>>() to ChaoxingEasemobIMGroup.ChaoxingEasemobIMGroupListNavType
                                                    )
                                                ) {
                                                    GroupDetailScreen(
                                                        it.toRoute(),
                                                        navToGroupListDestination = {
                                                            navController.navigateUp()
                                                        },
                                                        onSignAction = {
                                                            navController.navigate(it)
                                                        })
                                                }

                                                composable<GroupListDestination> {
                                                    GroupListScreen(
                                                        it.toRoute(),
                                                        navToGroupDetail = { destination ->
                                                            navController.navigate(destination)
                                                        },
                                                        navBack = {
                                                            navController.navigateUp()
                                                        }
                                                    )
                                                }

                                                composable<QRCodeSignDestination> { entry ->
                                                    QRCodeSignScreen(
                                                        entry.toRoute(),
                                                        navToOtherSign = {
                                                            navController.navigate(it)
                                                        },
                                                        navToOtherUser = {
                                                            navController.navigate(
                                                                OtherUserGraphDestination
                                                            )
                                                        }) {
                                                        navController.navigateUp()
                                                    }
                                                }

                                                composable<GetLocationDestination>(
                                                    typeMap = mapOf(
                                                        typeOf<ChaoxingSignActivityEntity>() to ChaoxingSignActivityEntity.SignActivityNavType
                                                    )
                                                ) {
                                                    LocationSignScreen(
                                                        it.toRoute(), navToOtherSign = {
                                                            navController.navigate(it)
                                                        },
                                                        navToCourseDetailDestination = {
                                                            navController.navigateUp()
                                                        }) {
                                                        navController.navigate(
                                                            OtherUserGraphDestination
                                                        )
                                                    }
                                                }

                                                composable<CourseDetailDestination>(
                                                    typeMap = mapOf(
                                                        typeOf<List<ChaoxingCourseEntity>>() to ChaoxingCourseEntity.Companion.ChaoxingCourseEntityListNavType
                                                    )
                                                ) {
                                                    CourseDetailScreen(
                                                        it.toRoute(),
                                                        navToSignerDestination = { destination ->
                                                            navController.navigate(destination)
                                                        },
                                                        navToNonCloningListDestination = {
                                                            navController.navigate(
                                                                CourseListDestination(
                                                                    false
                                                                )
                                                            ) {
                                                                popUpTo<CourseListDestination>()
                                                            }
                                                        },
                                                        navToGroupDetailDestination = {
                                                            navController.navigate(it)
                                                        }) {
                                                        navController.navigateUp()
                                                    }
                                                }

                                                composable<PhotoSignDestination> {
                                                    PhotoSignScreen(it.toRoute(), navToOtherSign = {
                                                        navController.navigate(it)
                                                    }, navBack = {
                                                        navController.navigateUp()
                                                    }) {
                                                        navController.navigate(
                                                            OtherUserGraphDestination
                                                        )
                                                    }
                                                }

                                                composable<GestureSignDestination> { route ->
                                                    GestureSignScreen(
                                                        route.toRoute(), navToOtherSign = {
                                                            navController.navigate(it)
                                                        },
                                                        navToCourseDetailDestination = {
                                                            navController.navigateUp()
                                                        }) {
                                                        navController.navigate(
                                                            OtherUserGraphDestination
                                                        )
                                                    }
                                                }

                                                composable<PasswordSignDestination> { route ->
                                                    PasswordSignScreen(
                                                        route.toRoute(), navToOtherSign = {
                                                            navController.navigate(it)
                                                        },
                                                        navToCourseDetailDestination = {
                                                            navController.navigateUp()
                                                        }) {
                                                        navController.navigate(
                                                            OtherUserGraphDestination
                                                        )
                                                    }
                                                }
                                            }

                                            navigation<OtherUserGraphDestination>(startDestination = OtherUserDestination) {
                                                composable<OtherUserDestination> {
                                                    OtherUserScreen(naviCloneCourseListScreen = {
                                                        navController.navigate(OtherUserDestination) {
                                                            popUpTo(navController.graph.id) {
                                                                inclusive = true
                                                            }
                                                            launchSingleTop = true
                                                        }
                                                        navController.navigate(
                                                            CourseListDestination(
                                                                true
                                                            )
                                                        )
                                                    }) {
                                                        navController.navigateUp()
                                                    }
                                                }
                                            }

                                            navigation<SettingGraphDestination>(startDestination = SettingDestination) {
                                                composable<SettingDestination> {
                                                    SettingScreen(
                                                        stackbricksService,
                                                        naviToLoginScreen = {
                                                            navController.navigate(LoginDestination()) {
                                                                popUpTo<SettingDestination> {
                                                                    inclusive = true
                                                                }
                                                            }
                                                        },
                                                        naviToFavoriteLocationSetting = {
                                                            navController.navigate(
                                                                FavoriteLocationSettingDestination
                                                            )
                                                        }
                                                    )
                                                }
                                                composable<FavoriteLocationSettingDestination>(
                                                    enterTransition = {
                                                        slideInHorizontally(
                                                            initialOffsetX = { it },
                                                            animationSpec = tween(300)
                                                        )
                                                    },
                                                    exitTransition = {
                                                        slideOutHorizontally(
                                                            animationSpec = tween(300),
                                                            targetOffsetX = { -it }
                                                        )
                                                    },
                                                    popEnterTransition = {
                                                        slideInHorizontally(
                                                            initialOffsetX = { -it },
                                                            animationSpec = tween(300)
                                                        )
                                                    },
                                                    popExitTransition = {
                                                        slideOutHorizontally(
                                                            animationSpec = tween(400),
                                                            targetOffsetX = { (it * 1.5).toInt() }
                                                        )
                                                    }
                                                ) {
                                                    FavoriteLocationSettingComponent(
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }


                                            composable<WelcomeDestination> {
                                                WelcomeScreen {
                                                    navController.navigate(LoginDestination()) {
                                                        popUpTo<WelcomeDestination> {
                                                            inclusive = true
                                                        }
                                                    }
                                                }
                                            }

                                            composable<LoginDestination> {
                                                LoginPage(it.toRoute(), stackbricksService) {
                                                    navController.navigate(CourseListDestination()) {
                                                        popUpTo<LoginDestination> {
                                                            inclusive = true
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        LaunchedEffect(
                                            isPendingOpenAllowExternalQuerySetting,
                                            destination
                                        ) {
                                            if (!isPendingOpenAllowExternalQuerySetting) return@LaunchedEffect
                                            if (destination == null) return@LaunchedEffect
                                            isPendingOpenAllowExternalQuerySetting = false
                                            if (destination is LoginDestination || destination is WelcomeDestination) {
                                                Toast.makeText(
                                                    applicationContext,
                                                    "请先登录 Kewu",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                return@LaunchedEffect
                                            }
                                            isAllowExternalQuerySettingTipsRequested = true
                                            runCatching {
                                                navController.navigate(SettingDestination) {
                                                    launchSingleTop = true
                                                }
                                            }.onFailure {
                                                it.sentryReport()
                                                it.printStackTrace()
                                            }
                                        }
                                        LaunchedEffect(pendingSignRequest, destination) {
                                            val request =
                                                pendingSignRequest ?: return@LaunchedEffect
                                            if (destination == null) return@LaunchedEffect
                                            pendingSignRequest = null
                                            if (destination is LoginDestination || destination is WelcomeDestination) {
                                                Toast.makeText(
                                                    applicationContext,
                                                    "请先登录 Kewu",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                return@LaunchedEffect
                                            }
                                            runCatching {
                                                val client = ChaoxingHttpClient.instance
                                                requirePredictable(client != null) {
                                                    "请先登录 Kewu"
                                                }
                                                val classId = request.classId
                                                requirePredictable(classId != null && classId > 0) {
                                                    "跳转签到列表必须传递 classId"
                                                }
                                                val courseId = request.courseId
                                                requirePredictable(courseId != null && courseId > 0) {
                                                    "跳转签到列表必须传递 courseId"
                                                }
                                                val fid = request.fid
                                                requirePredictable(fid != null && fid > 0) {
                                                    "跳转签到列表必须传递 fid"
                                                }
                                                val activeId = request.activeId
                                                val signType = request.signType
                                                requirePredictable((activeId == null) == (signType == null)) {
                                                    "跳转签到事件必须同时传递 signType 和 activeId"
                                                }
                                                if (client.configuredFid != fid) {
                                                    client.updateConfiguredFid(
                                                        applicationContext,
                                                        fid
                                                    )
                                                }
                                                if (activeId != null && signType != null) {
                                                    val signDestination =
                                                        ExternalSignEntry.destinationOf(
                                                            activeId, classId, courseId, signType
                                                        )
                                                    requirePredictable(signDestination != null) {
                                                        "不支持的 signType: $signType"
                                                    }
                                                    navController.navigate(signDestination)
                                                } else {
                                                    val courseName = request.courseName
                                                        ?: runCatching {
                                                            ChaoxingCourseHelper.queryClassName(
                                                                client,
                                                                classId
                                                            )
                                                        }.getOrDefault("")
                                                    val course = ChaoxingCourseEntity(
                                                        courseName = courseName,
                                                        teacherName = null,
                                                        courseId = courseId,
                                                        classId = classId,
                                                        className = courseName,
                                                        imageUrl = "",
                                                        schools = null,
                                                        isCloneSession = false
                                                    )
                                                    navController.navigate(
                                                        CourseDetailDestination(listOf(course))
                                                    )
                                                }
                                            }.onFailure {
                                                it.toastReport(applicationContext, "跳转失败")
                                            }
                                        }
                                    }
                                    if (showExitCloneDialog) {
                                        AlertDialog(
                                            onDismissRequest = {
                                                showExitCloneDialog = false
                                            },
                                            icon = {
                                                Icon(
                                                    painterResource(R.drawable.ic_circle_question_mark),
                                                    contentDescription = null
                                                )
                                            },
                                            title = {
                                                Text("是否要退出克隆模式？")
                                            },
                                            confirmButton = {
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(
                                                            8.dp
                                                        )
                                                    ) {
                                                        OutlinedButton(onClick = {
                                                            hapticFeedback.performHapticFeedback(
                                                                HapticFeedbackType.ContextClick
                                                            )
                                                            showExitCloneDialog = false
                                                        }) {
                                                            Text("否")
                                                        }
                                                        Button(onClick = {
                                                            hapticFeedback.performHapticFeedback(
                                                                HapticFeedbackType.ContextClick
                                                            )
                                                            showExitCloneDialog = false
                                                            exitCloneMode()
                                                        }) {
                                                            Text("是")
                                                        }
                                                    }
                                                    TextButton(
                                                        onClick = {
                                                            hapticFeedback.performHapticFeedback(
                                                                HapticFeedbackType.ContextClick
                                                            )
                                                            showExitCloneDialog = false
                                                            finishAffinity()
                                                        },
                                                        modifier = Modifier.align(Alignment.End)
                                                    ) {
                                                        Text("关闭程序")
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        // ── 底部液态玻璃导航栏（浮层，盖在内容之上；sampler 在采样层之外） ──
                        AnimatedVisibility(
                            visible = isBottomBarVisible,
                            enter = expandVertically(),
                            exit = shrinkVertically(),
                            modifier = Modifier.align(Alignment.BottomCenter),
                        ) {
                            KewuLiquidGlassNavBar(
                                items = KEWU_NAV_ITEMS,
                                selected = glassSelected,
                                onSelect = { idx ->
                                    kewuHaptic(KewuHapticKind.Light)
                                    glassSelected = idx
                                    glassPreview = idx
                                    navigateToTab(idx)
                                },
                                preview = glassPreview,
                                onPreview = { glassPreview = it },
                                previewFloat = glassPreviewFloat,
                                onPreviewFloat = { glassPreviewFloat = it },
                                backdrop = glassBackdrop,
                                badges = mapOf(2 to if (isNewVersionAvailable) 1 else 0),
                                tabW = glassTabW,
                                centerAnim = glassCenterAnim,
                                onSlideTo = slideGlassBubbleTo,
                                onGestureStart = { glassBubbleJob?.cancel() },
                                modifier = Modifier.navigationBarsPadding(),
                            )
                        }
                        }
                    }
                }
            }
        }
    }
    }

    override fun onNewIntent(intent: Intent) {
        if (intent.getBooleanExtra(INTENT_EXTRA_EXIT_FLAG, false)) {
            finish()
        }
        intent.parseExternalSignRequest()?.let { pendingSignRequest = it }
        if (intent.isOpenSettingToAllowExternalQueryPermission()) {
            isPendingOpenAllowExternalQuerySetting = true
        }
        super.onNewIntent(intent)
    }

    override fun onResume() {
        MobclickAgent.onResume(this)
        super.onResume()
    }

    override fun onPause() {
        MobclickAgent.onPause(this)
        super.onPause()
    }

    override fun onStop() {
        MobclickAgent.onKillProcess(this)
        super.onStop()
    }

    override fun onDestroy() {
        MobclickAgent.onKillProcess(this)
        super.onDestroy()
    }
}
