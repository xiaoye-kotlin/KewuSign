package com.kewu.app.kewuui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kewu.app.kewuui.liquidglass.KewuClearGlassCard
import kotlin.math.abs
import kotlin.math.roundToInt

/** 底部导航栏的一个 tab（kewu 同款：只留索引和文字，配色走主题色）。 */
data class KewuNavItem(val index: Int, val label: String)

/** CSF 的 3 个 tab：签到 / 代签 / 设置。 */
val KEWU_NAV_ITEMS = listOf(
    KewuNavItem(0, "签到"),
    KewuNavItem(1, "代签"),
    KewuNavItem(2, "设置"),
)

/**
 * 底部液态玻璃导航栏（kewu AppleLiquidGlassNavBar 同款）：
 * 玻璃胶囊托盘 + 可拖拽/长按放大/速度横向拉伸的玻璃泡泡 + 彩虹棱边 + tab 图标染主色。
 */
@Composable
fun KewuLiquidGlassNavBar(
    items: List<KewuNavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    preview: Int,
    onPreview: (Int) -> Unit,
    previewFloat: Float,
    onPreviewFloat: (Float) -> Unit,
    backdrop: LayerBackdrop,
    hidden: Boolean = false,
    badges: Map<Int, Int> = emptyMap(),
    tabW: MutableState<Float>,
    centerAnim: Animatable<Float, AnimationVector1D>,
    onSlideTo: (Float) -> Unit,
    onGestureStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val expanded = remember { mutableStateOf(false) }
    val dragging = remember { mutableStateOf(false) }
    val settling = remember { mutableStateOf(false) }
    val dragCenter = remember { mutableStateOf(0f) }
    val dragVel = remember { mutableStateOf(0f) }
    val tapExpand = remember { mutableStateOf(false) }
    // 2026-12-08：按用户反馈压低导航栏高度（原 66/76/100/24 太高、遮内容）
    val barHeight = 62.dp
    val bubbleRestH = 70.dp
    val bubbleActiveH = 96.dp
    val barBottomGap = 10.dp
    val containerHeight = barHeight + barBottomGap * 2
    val bubbleWFactor = 1.34f

    val bubbleWBoost by animateFloatAsState(
        targetValue = if (expanded.value || tapExpand.value) 0.42f else 0f,
        animationSpec = if (settling.value) spring(dampingRatio = 0.8f, stiffness = 650f)
        else spring(dampingRatio = 0.65f, stiffness = 800f),
        label = "bubbleWBoost",
    )

    val indicatorW = tabW.value * (bubbleWFactor + bubbleWBoost)
    val indicatorWdp = (indicatorW / density.density).dp

    val focusT by animateFloatAsState(
        targetValue = if (expanded.value) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 380f),
        label = "focusT",
    )

    var centerPositioned by remember { mutableStateOf(false) }
    LaunchedEffect(tabW.value) {
        if (tabW.value > 0f && !centerPositioned) {
            centerPositioned = true
            centerAnim.snapTo(selected * tabW.value + tabW.value / 2f)
        }
    }

    val stretch by animateFloatAsState(
        targetValue = (if (dragging.value) (abs(dragVel.value) * 0.045f).coerceIn(0f, 0.5f) else 0f)
            .coerceAtLeast(if (!dragging.value) (abs(centerAnim.velocity) * 0.00045f).coerceIn(0f, 0.26f) else 0f),
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 240f),
        label = "stretch",
    )
    val bubbleCenter = if (dragging.value) dragCenter.value else centerAnim.value
    val bubbleOffsetX = bubbleCenter - indicatorW / 2f

    val targetCenter = selected * tabW.value + tabW.value / 2f
    val active = expanded.value || dragging.value || tapExpand.value ||
            (abs(centerAnim.value - targetCenter) > 2f && !settling.value)
    val bubbleScale by animateFloatAsState(
        targetValue = if (active) 1.12f else 1f,
        animationSpec = if (settling.value) spring(dampingRatio = 0.8f, stiffness = 650f)
        else spring(dampingRatio = 0.34f, stiffness = 320f),
        label = "bubbleScale",
    )
    val bubbleHeight by animateDpAsState(
        targetValue = if (active) bubbleActiveH else bubbleRestH,
        animationSpec = if (settling.value) spring(dampingRatio = 0.8f, stiffness = 650f)
        else spring(dampingRatio = 0.58f, stiffness = 360f),
        label = "bubbleHeight",
    )
    val rainbowDone = !active && bubbleHeight <= bubbleRestH
    val rainbowFade by animateFloatAsState(
        targetValue = if (rainbowDone) 0f else 1f,
        animationSpec = tween(
            durationMillis = if (rainbowDone) 260 else 150,
            easing = if (rainbowDone) LinearOutSlowInEasing else FastOutSlowInEasing,
        ),
        label = "rainbowFade",
    )
    val trayScale by animateFloatAsState(
        targetValue = if (expanded.value) 1.035f else 1f,
        animationSpec = if (settling.value)
            spring(dampingRatio = 0.4f, stiffness = 800f, visibilityThreshold = 0.0005f)
        else spring(dampingRatio = 0.55f, stiffness = 320f),
        label = "trayScale",
    )

    Box(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 56.dp)
            .height(containerHeight),
    ) {
        // 1) 底部玻璃胶囊托盘
        KewuClearGlassCard(
            shape = RoundedCornerShape(26.dp),
            tintAlpha = 0.10f,
            modifier = Modifier.fillMaxWidth().height(barHeight).align(Alignment.Center).scale(trayScale),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val h = size.height
                val r = h / 2f
                val edge = h * 0.011f
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.045f),
                    topLeft = Offset(edge / 2f, edge / 2f),
                    size = Size(size.width - edge, h - edge),
                    cornerRadius = CornerRadius(r - edge / 2f),
                    style = Stroke(width = edge),
                )
                val rimW = h * 0.032f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.32f),
                    topLeft = Offset(rimW, rimW),
                    size = Size(size.width - rimW * 2f, h - rimW * 2f),
                    cornerRadius = CornerRadius(r - rimW),
                    style = Stroke(width = rimW),
                    blendMode = BlendMode.Screen,
                )
            }
        }

        // 2) 可交互玻璃泡泡
        val shadowPadX = 18.dp
        val shadowPadY = 14.dp
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset {
                    IntOffset(
                        (bubbleOffsetX - shadowPadX.value * density.density).toInt(),
                        0,
                    )
                }
                .width(indicatorWdp + shadowPadX * 2)
                .height(bubbleHeight + shadowPadY * 2),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .width(indicatorWdp)
                    .height(bubbleHeight)
                    .scale(bubbleScale * (1f + stretch), bubbleScale * (1f - stretch * 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                val bubbleActive = expanded.value || tapExpand.value
                KewuClearGlassCard(
                    shape = RoundedCornerShape(50),
                    tintAlpha = if (bubbleActive) 0.10f else 0.07f,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val r = h / 2f
                        val edge = h * 0.012f
                        drawRoundRect(
                            color = Color.Black.copy(alpha = if (bubbleActive) 0.05f else 0.10f),
                            topLeft = Offset(edge / 2f, edge / 2f),
                            size = Size(w - edge, h - edge),
                            cornerRadius = CornerRadius(r - edge / 2f),
                            style = Stroke(width = edge),
                        )
                        val rimW = h * 0.045f
                        val rimColor = Color.White.copy(alpha = 0.60f)
                        val rimBlend = if (bubbleActive) BlendMode.Screen else BlendMode.SrcOver
                        drawRoundRect(
                            color = rimColor,
                            topLeft = Offset(rimW, rimW),
                            size = Size(w - rimW * 2f, h - rimW * 2f),
                            cornerRadius = CornerRadius(r - rimW),
                            style = Stroke(width = rimW),
                            blendMode = rimBlend,
                        )
                        if (rainbowFade > 0.01f) {
                            val mainInset = h * 0.058f
                            val mainW = h * 0.026f
                            drawRoundRect(
                                brush = kewuSpectralBrush(alpha = 0.30f * rainbowFade),
                                topLeft = Offset(mainInset, mainInset),
                                size = Size(w - mainInset * 2f, h - mainInset * 2f),
                                cornerRadius = CornerRadius(r - mainInset),
                                style = Stroke(width = mainW),
                            )
                            val softInset = h * 0.095f
                            val softW = h * 0.030f
                            drawRoundRect(
                                brush = kewuSpectralBrush(alpha = 0.13f * rainbowFade),
                                topLeft = Offset(softInset, softInset),
                                size = Size(w - softInset * 2f, h - softInset * 2f),
                                cornerRadius = CornerRadius(r - softInset),
                                style = Stroke(width = softW),
                            )
                        }
                    }
                }
            }
        }

        // 3) 标签行（最上层，承载手势）
        Row(
            Modifier
                .fillMaxWidth()
                .height(barHeight)
                .align(Alignment.Center)
                .onSizeChanged { tabW.value = it.width.toFloat() / items.size }
                .then(if (hidden) Modifier else Modifier.pointerInput(Unit) {
                    kewuNavGestures(
                        scope = scope,
                        tabW = tabW,
                        itemCount = items.size,
                        expanded = expanded,
                        dragging = dragging,
                        settling = settling,
                        dragCenter = dragCenter,
                        dragVel = dragVel,
                        bubbleWFactor = bubbleWFactor,
                        centerAnim = centerAnim,
                        tapExpand = tapExpand,
                        onSelect = onSelect,
                        onPreview = onPreview,
                        onSlideTo = onSlideTo,
                        onGestureStart = onGestureStart,
                        onPreviewFloat = onPreviewFloat,
                    )
                }),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { i, item ->
                val tx = tabW.value * (i + 0.5f)
                val scaleH = bubbleScale * (1f + stretch)
                val half = (indicatorW / 2f) * scaleH
                val ble = bubbleCenter - half
                val bre = bubbleCenter + half
                val rim = if (tabW.value > 1f) {
                    val dL = abs(tx - ble)
                    val dR = abs(tx - bre)
                    val dEdge = if (dL < dR) dL else dR
                    (1f - dEdge / (tabW.value * 0.6f)).coerceIn(0f, 1f)
                } else 0f
                Box(
                    Modifier.weight(1f).fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    KewuNavTab(
                        item,
                        selected = i == preview,
                        dimT = if (i == preview) 0f else focusT,
                        rim = rim,
                        coverL = ble,
                        coverR = bre,
                        tabCenterX = tx,
                        tabLeftX = tabW.value * i,
                    )
                    val badge = badges[i] ?: 0
                    if (badge > 0 && selected != i) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-12).dp, y = 8.dp)
                                .size(if (badge > 9) 20.dp else 18.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                if (badge > 99) "99+" else badge.toString(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun PointerInputScope.kewuNavGestures(
    scope: CoroutineScope,
    tabW: MutableState<Float>,
    itemCount: Int,
    expanded: MutableState<Boolean>,
    dragging: MutableState<Boolean>,
    settling: MutableState<Boolean>,
    dragCenter: MutableState<Float>,
    dragVel: MutableState<Float>,
    bubbleWFactor: Float,
    centerAnim: Animatable<Float, AnimationVector1D>,
    tapExpand: MutableState<Boolean>,
    onSelect: (Int) -> Unit,
    onPreview: (Int) -> Unit,
    onPreviewFloat: (Float) -> Unit,
    onSlideTo: (Float) -> Unit,
    onGestureStart: () -> Unit,
) {
    val longPressMs = 120L
    val tapExpandMs = 350L
    val moveCancelPx = 12f
    var tapExpandJob: Job? = null
    var releaseJob: Job? = null
    awaitPointerEventScope {
        while (true) {
            val down = awaitPointerEvent().changes.firstOrNull { it.pressed } ?: continue
            settling.value = false
            tapExpandJob?.cancel()
            releaseJob?.cancel()
            onGestureStart()
            val downX = down.position.x
            var engaged = false
            var isTap = true
            val minC = tabW.value * 0.5f
            val maxC = tabW.value * (itemCount - 0.5f)
            val downTab = kewuTabIndexFromX(downX, tabW.value, itemCount)
            val grabOffset = downTab * tabW.value + tabW.value / 2f - downX
            var lastCx = (downX + grabOffset).coerceIn(minC, maxC)
            val job = scope.launch {
                delay(longPressMs)
                engaged = true
                expanded.value = true
                dragging.value = true
                dragCenter.value = lastCx
                onPreview(downTab)
                onPreviewFloat(kewuTabIndexFloatFromX(lastCx, tabW.value, itemCount))
            }
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                if (!engaged) {
                    val dx = change.position.x - downX
                    val dy = change.position.y - down.position.y
                    if (abs(dx) > moveCancelPx) {
                        job.cancel()
                        engaged = true
                        expanded.value = true
                        dragging.value = true
                    } else if (abs(dy) > moveCancelPx) {
                        job.cancel()
                        isTap = false
                        break
                    } else {
                        continue
                    }
                }
                isTap = false
                val cx = (change.position.x + grabOffset).coerceIn(minC, maxC)
                val dv = cx - lastCx
                lastCx = cx
                dragVel.value = dragVel.value * 0.6f + dv * 0.4f
                dragCenter.value = cx
                onPreview(kewuTabIndexFromX(cx, tabW.value, itemCount))
                onPreviewFloat(kewuTabIndexFloatFromX(cx, tabW.value, itemCount))
                change.consume()
            }
            job.cancel()
            dragVel.value = 0f
            if (engaged) {
                tapExpandJob?.cancel()
                val ni = kewuTabIndexFromX(dragCenter.value, tabW.value, itemCount)
                releaseJob = scope.launch {
                    centerAnim.snapTo(dragCenter.value)
                    dragging.value = false
                    settling.value = true
                    expanded.value = false
                    try {
                        centerAnim.animateTo(
                            targetValue = ni * tabW.value + tabW.value / 2f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 380f),
                        )
                    } finally {
                        expanded.value = false
                    }
                }
                onSelect(ni)
            } else if (isTap) {
                val ti = kewuTabIndexFromX(downX, tabW.value, itemCount)
                onSlideTo(ti * tabW.value + tabW.value / 2f)
                val halfW = tabW.value * bubbleWFactor / 2f
                if (abs(downX - centerAnim.value) <= halfW + 8f) {
                    tapExpandJob?.cancel()
                    tapExpandJob = scope.launch {
                        tapExpand.value = true
                        try {
                            delay(tapExpandMs)
                        } finally {
                            tapExpand.value = false
                        }
                    }
                }
                onSelect(ti)
            }
        }
    }
}

/** 泡泡滑行并逐栏触发 perColumn。 */
internal suspend fun Animatable<Float, AnimationVector1D>.kewuSlidePassHaptic(
    targetValue: Float,
    tabW: Float,
    animationSpec: AnimationSpec<Float>,
    initialVelocity: Float = this.velocity,
    perColumn: () -> Unit,
) {
    if (tabW <= 0f) {
        animateTo(targetValue, animationSpec, initialVelocity)
        return
    }
    var lastCol = (value / tabW).toInt()
    animateTo(targetValue, animationSpec, initialVelocity) {
        val col = (value / tabW).toInt()
        if (col != lastCol) {
            lastCol = col
            perColumn()
        }
    }
}

private fun kewuTabIndexFromX(x: Float, tabW: Float, itemCount: Int): Int {
    if (tabW <= 0f) return 0
    return (x / tabW).toInt().coerceIn(0, itemCount - 1)
}

private fun kewuTabIndexFloatFromX(x: Float, tabW: Float, itemCount: Int): Float {
    if (tabW <= 0f) return 0f
    return (x / tabW - 0.5f).coerceIn(0f, (itemCount - 1).toFloat())
}

private class KewuHorizontalBandShape(
    private val left: Float,
    private val right: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density,
    ): Outline {
        val l = left.coerceIn(0f, size.width)
        val r = right.coerceIn(0f, size.width)
        val rr = if (l > r) l else r
        return Outline.Rectangle(Rect(l, 0f, rr, size.height))
    }
}

@Composable
private fun KewuNavTab(
    item: KewuNavItem,
    selected: Boolean,
    dimT: Float = 0f,
    rim: Float = 0f,
    coverL: Float = 0f,
    coverR: Float = 0f,
    tabCenterX: Float = 0f,
    tabLeftX: Float = 0f,
) {
    val baseColor = if (selected) KewuBlue else COUITheme.colorScheme.onSurfaceSecondary
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "tabScale",
    )
    val dimAlpha = 1f - 0.62f * dimT
    val dimScale = 1f - 0.08f * dimT
    val r = rim.coerceIn(0f, 1f)
    val w = if (selected) FontWeight.Bold else FontWeight.Medium
    Column(
        modifier = Modifier.fillMaxWidth().alpha(dimAlpha).scale(dimScale),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(24.dp).scale(scale)) {
            val sz = size
            drawKewuGlyph(item.index, baseColor, sz)
            val visScale = scale * dimScale
            val cx = sz.minDimension / 2f
            if (visScale > 0.01f) {
                val cl = ((coverL - tabCenterX + cx * visScale) / visScale).coerceIn(0f, sz.width)
                val cr = ((coverR - tabCenterX + cx * visScale) / visScale).coerceIn(0f, sz.width)
                if (cr - cl > 0.5f) {
                    clipRect(left = cl, right = cr) {
                        drawKewuGlyph(item.index, KewuBlue, sz)
                    }
                }
            }
            if (r > 0.01f) {
                val off = r * sz.minDimension * 0.10f
                withTransform({ translate(off, off * 0.3f) }) {
                    drawKewuGlyphStroke(item.index, size = sz, color = Color(0xFFFF2D55).copy(alpha = r))
                }
                withTransform({ translate(-off, -off * 0.3f) }) {
                    drawKewuGlyphStroke(item.index, size = sz, color = Color(0xFF00E5FF).copy(alpha = r))
                }
                drawKewuGlyphStroke(item.index, size = sz, brush = kewuSpectralBrush(alpha = r))
            }
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (r > 0.01f) {
                val spectral = listOf(
                    Color(0xFFFF0040), Color(0xFFFFA500), Color(0xFFFFFF00),
                    Color(0xFF00FF66), Color(0xFF00BFFF), Color(0xFF8A2BE2),
                )
                spectral.forEachIndexed { k, c ->
                    val dx = ((k - 2.5f) * r).dp
                    Text(
                        item.label,
                        color = c.copy(alpha = r * 0.55f),
                        fontSize = 13.sp,
                        fontWeight = w,
                        modifier = Modifier.offset(x = dx, y = 0.dp),
                    )
                }
            }
            Text(item.label, color = baseColor, fontSize = 13.sp, fontWeight = w)
            if (!selected && coverR - coverL > 0.5f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(KewuHorizontalBandShape(coverL - tabLeftX, coverR - tabLeftX)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(item.label, color = KewuBlue, fontSize = 13.sp, fontWeight = w)
                }
            }
        }
    }
}

// ── CSF 三个 tab 的自绘图标：签到(clipboard+勾) / 代签(多人) / 设置(齿轮) ──
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawKewuGlyph(
    index: Int,
    color: Color,
    size: Size,
) {
    val s = size.minDimension
    val stroke = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (index) {
        0 -> { // 签到：剪贴板 + 勾
            drawRoundRect(
                color, style = stroke,
                topLeft = Offset(s * 0.18f, s * 0.16f),
                size = Size(s * 0.64f, s * 0.76f),
                cornerRadius = CornerRadius(s * 0.12f),
            )
            val clip = Path().apply {
                moveTo(s * 0.38f, s * 0.12f)
                lineTo(s * 0.62f, s * 0.12f)
            }
            drawPath(clip, color, style = Stroke(width = s * 0.13f, cap = StrokeCap.Round))
            val check = Path().apply {
                moveTo(s * 0.31f, s * 0.52f)
                lineTo(s * 0.44f, s * 0.65f)
                lineTo(s * 0.69f, s * 0.38f)
            }
            drawPath(check, color, style = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        1 -> { // 代签：多人
            drawCircle(color, style = stroke, radius = s * 0.15f, center = Offset(s * 0.38f, s * 0.32f))
            val body = Path().apply {
                moveTo(s * 0.12f, s * 0.86f)
                cubicTo(s * 0.14f, s * 0.62f, s * 0.26f, s * 0.55f, s * 0.38f, s * 0.55f)
                cubicTo(s * 0.50f, s * 0.55f, s * 0.62f, s * 0.62f, s * 0.64f, s * 0.86f)
            }
            drawPath(body, color, style = stroke)
            drawCircle(color, style = stroke, radius = s * 0.12f, center = Offset(s * 0.70f, s * 0.36f))
            val body2 = Path().apply {
                moveTo(s * 0.60f, s * 0.82f)
                cubicTo(s * 0.60f, s * 0.64f, s * 0.68f, s * 0.56f, s * 0.76f, s * 0.56f)
                cubicTo(s * 0.84f, s * 0.56f, s * 0.90f, s * 0.64f, s * 0.90f, s * 0.82f)
            }
            drawPath(body2, color, style = stroke)
        }
        2 -> { // 设置：齿轮（圆环 + 8 齿简化）
            drawCircle(color, style = Stroke(width = s * 0.14f), radius = s * 0.22f, center = Offset(s * 0.5f, s * 0.5f))
            drawCircle(color, radius = s * 0.07f, center = Offset(s * 0.5f, s * 0.5f))
            for (k in 0 until 6) {
                val ang = (k * 60 * Math.PI / 180).toFloat()
                val x1 = s * 0.5f + kotlin.math.cos(ang) * s * 0.30f
                val y1 = s * 0.5f + kotlin.math.sin(ang) * s * 0.30f
                val x2 = s * 0.5f + kotlin.math.cos(ang) * s * 0.42f
                val y2 = s * 0.5f + kotlin.math.sin(ang) * s * 0.42f
                drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = s * 0.11f, cap = StrokeCap.Round)
            }
        }
    }
}

/** 薄膜干涉式光谱（彩虹）笔刷。 */
fun kewuSpectralBrush(alpha: Float = 1f): Brush = Brush.linearGradient(
    0.00f to Color(0xFFFF0040).copy(alpha = alpha),
    0.18f to Color(0xFFFFA500).copy(alpha = alpha),
    0.36f to Color(0xFFFFFF00).copy(alpha = alpha),
    0.54f to Color(0xFF00FF66).copy(alpha = alpha),
    0.72f to Color(0xFF00BFFF).copy(alpha = alpha),
    0.90f to Color(0xFF8A2BE2).copy(alpha = alpha),
    1.00f to Color(0xFFFF0040).copy(alpha = alpha),
)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawKewuGlyphStroke(
    index: Int,
    size: Size,
    color: Color? = null,
    brush: Brush? = null,
    blendMode: BlendMode = BlendMode.Screen,
) {
    val s = size.minDimension
    val stroke = Stroke(width = s * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (index) {
        0 -> {
            val rx = s * 0.18f
            val ry = s * 0.16f
            val rw = s * 0.64f
            val rh = s * 0.76f
            val check = Path().apply {
                moveTo(s * 0.31f, s * 0.52f)
                lineTo(s * 0.44f, s * 0.65f)
                lineTo(s * 0.69f, s * 0.38f)
            }
            if (color != null) {
                drawRoundRect(color = color, topLeft = Offset(rx, ry), size = Size(rw, rh), cornerRadius = CornerRadius(s * 0.12f), style = stroke, blendMode = blendMode)
                drawPath(check, color = color, style = stroke, blendMode = blendMode)
            } else if (brush != null) {
                drawRoundRect(brush = brush, topLeft = Offset(rx, ry), size = Size(rw, rh), cornerRadius = CornerRadius(s * 0.12f), style = stroke, blendMode = blendMode)
                drawPath(check, brush = brush, style = stroke, blendMode = blendMode)
            }
        }
        1 -> {
            val head = Offset(s * 0.38f, s * 0.32f)
            val body = Path().apply {
                moveTo(s * 0.12f, s * 0.86f)
                cubicTo(s * 0.14f, s * 0.62f, s * 0.26f, s * 0.55f, s * 0.38f, s * 0.55f)
                cubicTo(s * 0.50f, s * 0.55f, s * 0.62f, s * 0.62f, s * 0.64f, s * 0.86f)
            }
            if (color != null) {
                drawCircle(color, style = stroke, radius = s * 0.15f, center = head, blendMode = blendMode)
                drawPath(body, color, style = stroke, blendMode = blendMode)
            } else if (brush != null) {
                drawCircle(brush, style = stroke, radius = s * 0.15f, center = head, blendMode = blendMode)
                drawPath(body, brush, style = stroke, blendMode = blendMode)
            }
        }
        2 -> {
            val circle = Offset(s * 0.5f, s * 0.5f)
            if (color != null) {
                drawCircle(color, style = Stroke(width = s * 0.14f), radius = s * 0.22f, center = circle, blendMode = blendMode)
                drawCircle(color, radius = s * 0.07f, center = circle, blendMode = blendMode)
            } else if (brush != null) {
                drawCircle(brush, style = Stroke(width = s * 0.14f), radius = s * 0.22f, center = circle, blendMode = blendMode)
                drawCircle(brush, radius = s * 0.07f, center = circle, blendMode = blendMode)
            }
        }
    }
}
