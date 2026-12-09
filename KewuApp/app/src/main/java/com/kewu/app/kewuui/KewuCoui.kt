package com.kewu.app.kewuui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardColors
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.InfiniteProgressIndicator
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.SmallTopAppBar
import io.github.suqi8.coui.kmp.basic.SnackbarDuration
import io.github.suqi8.coui.kmp.basic.SnackbarHost
import io.github.suqi8.coui.kmp.basic.SnackbarHostState
import io.github.suqi8.coui.kmp.basic.Surface
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.extended.Back
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayBottomSheet
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.Colors
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import androidx.compose.material3.MaterialTheme as M3Theme
import androidx.compose.material3.lightColorScheme as m3LightColorScheme
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner

// ───────────────────────── coui 全局主题 ─────────────────────────
//
// 课悟的界面语言 = coui 原生组件 + 项目自研液态玻璃。
// 移植到 CSF：界面语言保持 coui，颜色/字号走 COUITheme；液态玻璃见 liquidglass 包。

/** 课悟品牌色映射到 coui 浅色方案：主色 = KewuBlue，其余沿用 ColorOS 默认（灰底白卡）。 */
fun kewuCouiColors(): Colors = lightColorScheme(
    primary = KewuBlue,
    primaryVariant = KewuBlue,
    disabledPrimary = KewuBlue.copy(alpha = 0.30f),
    disabledPrimaryButton = KewuBlue.copy(alpha = 0.30f),
    primaryContainer = KewuBlue,
    tertiaryContainer = KewuBlue.copy(alpha = 0.12f),
    onTertiaryContainer = KewuBlue,
    tertiaryContainerVariant = KewuBlue.copy(alpha = 0.12f),
    sliderKeyPointForeground = KewuBlue.copy(alpha = 0.55f),
)

/** 由 coui 色板派生 M3 色板：液态玻璃与少量 M3 语义色绘制读 MaterialTheme.colorScheme。 */
private fun m3FromCoui(c: Colors) = m3LightColorScheme(
    primary = c.primary,
    onPrimary = c.onPrimary,
    primaryContainer = c.tertiaryContainer,
    onPrimaryContainer = c.onTertiaryContainer,
    secondary = c.onSurfaceSecondary,
    secondaryContainer = c.secondaryContainer,
    onSecondaryContainer = c.onSecondaryVariant,
    background = c.surface,
    onBackground = c.onSurface,
    surface = c.surfaceContainer,
    onSurface = c.onSurface,
    surfaceVariant = Color(0xFFF5F6F7),
    onSurfaceVariant = c.onSurfaceSecondary,
    outline = c.outline,
    outlineVariant = c.dividerLine,
    error = c.error,
    onError = c.onError,
    errorContainer = c.errorContainer,
    onErrorContainer = c.onErrorContainer,
    inverseSurface = Color(0xFF2E2F31),
    inverseOnSurface = Color.White,
)

/** 全局提示条（coui Snackbar）。 */
val LocalKewuSnackbar = staticCompositionLocalOf { SnackbarHostState() }

private val ToastScope = kotlinx.coroutines.CoroutineScope(
    kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main
)

/** 发一条短提示（coui Snackbar，不挂起调用方）。 */
fun SnackbarHostState.kewuToast(message: String) {
    ToastScope.launch { showSnackbar(message, duration = SnackbarDuration.Short) }
}

/**
 * App 根主题：COUITheme + 对齐的 M3 色板 + 根 coui Scaffold（覆盖层宿主 + 全局 Snackbar）。
 * 注：CHAOXING 原主题在此之外仍可保留（outer），本主题只负责 coui 层。
 */
@Composable
fun KewuTheme(content: @Composable () -> Unit) {
    val colors = remember { kewuCouiColors() }
    val snackbar = remember { SnackbarHostState() }
    // coui 弹窗内部的 NavigationBackHandler 需要一个 dispatcher。
    // ★ 关键：**直接复用宿主的 owner**，不要 new 一个。
    //   新建 owner（哪怕 parent 链上）会把返回事件在这一层吃掉，
    //   表现就是「按返回键没反应 / 直接退到桌面」。
    //   宿主没提供时才兜底创建一个（例如某些预览环境）。
    val hostNavEventOwner = LocalNavigationEventDispatcherOwner.current
        ?: rememberNavigationEventDispatcherOwner(parent = null)
    COUITheme(colors = colors) {
        M3Theme(colorScheme = m3FromCoui(colors)) {
            CompositionLocalProvider(
                LocalKewuSnackbar provides snackbar,
                LocalNavigationEventDispatcherOwner provides hostNavEventOwner,
            ) {
                Scaffold(
                    containerColor = COUITheme.colorScheme.surface,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(snackbar, modifier = Modifier.padding(bottom = 96.dp))
                    },
                ) { _ ->
                    Box(Modifier.fillMaxSize()) {
                        content()
                    }
                }
            }
        }
    }
}

// ───────────────────────── 通用 coui 件 ─────────────────────────

/** 子页顶栏：coui SmallTopAppBar + coui 返回图标。 */
@Composable
fun KewuTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    actions: @Composable RowScope.() -> Unit = {},
) {
    val cs = COUITheme.colorScheme
    SmallTopAppBar(
        title = title,
        modifier = modifier,
        color = Color.Transparent,
        subtitle = subtitle,
        navigationIcon = {
            if (onBack != null) {
                IconButton(
                    onClick = { kewuHaptic(KewuHapticKind.Tick); onBack() },
                    modifier = Modifier.padding(start = 8.dp),
                ) { Icon(COUIIcons.Back, contentDescription = "返回", tint = cs.onSurface) }
            }
        },
        actions = actions,
        defaultWindowInsetsPadding = false,
        showDivider = false,
    )
}

/** 分组小标题（coui SmallTitle）。 */
@Composable
fun KewuSectionTitle(text: String, modifier: Modifier = Modifier) {
    SmallTitle(text, modifier = modifier)
}

/** 设置组卡片（coui Card）。 */
@Composable
fun KewuCardGroup(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
        cornerRadius = cornerRadius,
        colors = kewuCardColors(),
        content = content,
    )
}

@Composable
fun kewuCardColors(color: Color = COUITheme.colorScheme.surfaceContainer): CardColors = CardColors(
    color = color,
    contentColor = COUITheme.colorScheme.onSurface,
    pressedColor = COUITheme.colorScheme.tertiaryContainer,
)

/** 状态小胶囊（coui Surface + coui Text）。 */
@Composable
fun KewuTag(text: String, color: Color, contentColor: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = color, contentColor = contentColor) {
        Text(
            text, color = contentColor, fontSize = 11.sp, fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1,
        )
    }
}

/** 主操作按钮（coui TextButton 主色）。 */
@Composable
fun KewuPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
) {
    val cs = COUITheme.colorScheme
    TextButton(
        text = text,
        onClick = { kewuHaptic(KewuHapticKind.Light); onClick() },
        modifier = modifier,
        enabled = enabled,
        colors = if (danger) ButtonDefaults.textButtonColorsPrimary(color = cs.error, disabledColor = cs.error.copy(alpha = 0.3f))
        else ButtonDefaults.textButtonColorsPrimary(),
    )
}

/** 次操作按钮（coui TextButton 灰底）。 */
@Composable
fun KewuSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    TextButton(
        text = text,
        onClick = { kewuHaptic(KewuHapticKind.Tick); onClick() },
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(),
    )
}

/** 加载中占位（coui InfiniteProgressIndicator）。 */
@Composable
fun KewuLoading(modifier: Modifier = Modifier, text: String? = null) {
    androidx.compose.foundation.layout.Column(
        modifier.fillMaxWidth().padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
    ) {
        InfiniteProgressIndicator()
        if (text != null) Text(text, color = COUITheme.colorScheme.onSurfaceSecondary, fontSize = 13.sp)
    }
}

/** 空态占位（coui 白卡 + 次级文字）。 */
@Composable
fun KewuEmpty(text: String, modifier: Modifier = Modifier) {
    KewuCardGroup(modifier) {
        Box(
            Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text,
                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 13.5.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** 确认弹窗（coui OverlayDialog + DialogButtonBar）。 */
@Composable
fun KewuConfirmDialog(
    show: Boolean,
    title: String,
    summary: String? = null,
    confirmText: String = "确定",
    cancelText: String = "取消",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onDismissFinished: (() -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    OverlayDialog(
        show = show,
        title = title,
        summary = summary,
        onDismissRequest = onDismiss,
        onDismissFinished = onDismissFinished,
    ) {
        androidx.compose.foundation.layout.Column {
            content?.invoke()
            DialogButtonBar(
                negative = DialogButtonBarAction(cancelText) { kewuHaptic(KewuHapticKind.Tick); onDismiss() },
                positive = DialogButtonBarAction(confirmText) { kewuHaptic(KewuHapticKind.Light); onConfirm() },
                hasContentAbove = content != null || summary != null,
            )
        }
    }
}

/** 底部弹层：coui OverlayBottomSheet（窗口内覆盖层）。 */
@Composable
fun KewuBottomSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    title: String? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        visible = show
        if (show) shown = true
    }
    val close = { visible = false }
    OverlayBottomSheet(
        show = visible,
        title = title,
        onDismissRequest = close,
        onDismissFinished = { if (!visible && shown) onDismiss() },
    ) {
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxWidth().imePadding().padding(bottom = 12.dp)
        ) { content(close) }
    }
}

/** 底部弹层里的整宽确认按钮。 */
@Composable
fun SheetConfirmButton(text: String, danger: Boolean = false, onClick: () -> Unit) {
    KewuPrimaryButton(text, onClick, Modifier.fillMaxWidth(), danger = danger)
}

/** 滚动页底部统一留白（导航栏压住内容约 90dp）。 */
val KewuNavClearance = 96.dp

/** 页面内容统一外边距：coui 列表左右 12dp。 */
val KewuPagePadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)

/** 全屏页底色（coui 灰底）。 */
@Composable
fun kewuPageColor(): Color = COUITheme.colorScheme.surface

/** 让子树占满并铺 coui 页面底色。 */
@Composable
fun KewuPage(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier = modifier.fillMaxSize(), color = kewuPageColor(), content = content)
}
