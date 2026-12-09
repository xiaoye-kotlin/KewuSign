package com.kewu.app.kewuui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/**
 * kewu 标志性图形：**大半圆包着中间的勾／叉**。
 *
 * startAngle = 135f, sweepAngle = 270f —— 缺口落在正下方。
 * 出场动效：先扫出大半圆（400ms），提笔呼吸 70ms，再一笔「写」出中间的勾（240ms）。
 *
 * 用法：首页状态卡 170dp 超大水印，offset 到右下角被卡片裁掉大半。
 */
@Composable
fun ThreeQuarterCheck(
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    cross: Boolean = false,
    animateEntry: Boolean = true,
) {
    val arcP = remember { Animatable(if (animateEntry) 0f else 1f) }
    val markP = remember { Animatable(if (animateEntry) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!animateEntry) return@LaunchedEffect
        arcP.animateTo(1f, tween(durationMillis = 400, easing = FastOutSlowInEasing))
        kotlinx.coroutines.delay(70)
        markP.animateTo(1f, tween(durationMillis = 240, easing = LinearOutSlowInEasing))
    }
    Canvas(modifier.size(size)) {
        val s = this.size.width
        val sw = s * 0.072f
        val inset = sw / 2f
        val c = color.copy(alpha = alpha)
        // ① 大半圆：sweep 从 0 扫到 270°
        drawArc(
            color = c,
            startAngle = 135f,
            sweepAngle = 270f * arcP.value,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(s - sw, s - sw),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        val t = markP.value
        if (t <= 0f) return@Canvas
        val mw = sw * 1.25f
        val style = Stroke(width = mw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (cross) {
            fun stroke(ax: Float, ay: Float, bx: Float, by: Float, prog: Float) {
                val p = prog.coerceIn(0f, 1f)
                if (p <= 0f) return
                val path = Path().apply { moveTo(ax, ay); lineTo(bx, by) }
                val measure = PathMeasure().apply { setPath(path, false) }
                val seg = Path()
                if (measure.getSegment(0f, measure.length * p, seg, true)) {
                    drawPath(seg, c, style = style)
                }
            }
            stroke(s * 0.35f, s * 0.35f, s * 0.65f, s * 0.65f, t * 2f)
            stroke(s * 0.65f, s * 0.35f, s * 0.35f, s * 0.65f, (t - 0.5f) * 2f)
        } else {
            // 勾 = 一笔折线（短边下笔 → 长边提起），PathMeasure 按进度截取，单次 drawPath 无接缝
            val path = Path().apply {
                moveTo(s * 0.31f, s * 0.50f)
                lineTo(s * 0.44f, s * 0.63f)
                lineTo(s * 0.69f, s * 0.37f)
            }
            val measure = PathMeasure().apply { setPath(path, false) }
            val seg = Path()
            if (measure.getSegment(0f, measure.length * t.coerceIn(0f, 1f), seg, true)) {
                drawPath(seg, c, style = style)
            }
        }
    }
}

/**
 * 警示感叹号水印（kewu 上课态同款）：大半圆弧 + 中央「!」，配琥珀黄。
 * 与 [ThreeQuarterCheck] 同尺寸、同右下偏移布局、同款「先画圆再画符号」描绘动效，
 * 可直接替换状态块水印 —— 首页检测到新签到时用它替换绿勾。
 */
@Composable
fun ExclaimMark(
    size: Dp,
    color: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    animateEntry: Boolean = true,
) {
    val arcP = remember { Animatable(if (animateEntry) 0f else 1f) }
    val markP = remember { Animatable(if (animateEntry) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!animateEntry) return@LaunchedEffect
        arcP.animateTo(1f, tween(durationMillis = 400, easing = FastOutSlowInEasing))
        kotlinx.coroutines.delay(70)
        markP.animateTo(1f, tween(durationMillis = 240, easing = LinearOutSlowInEasing))
    }
    Canvas(modifier.size(size)) {
        val s = this.size.width
        val sw = s * 0.072f
        val inset = sw / 2f
        val c = color.copy(alpha = alpha)
        drawArc(
            color = c,
            startAngle = 135f,
            sweepAngle = 270f * arcP.value,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(s - sw, s - sw),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        val t = markP.value
        if (t <= 0f) return@Canvas
        val cx = s * 0.5f
        val mw = sw * 1.35f
        val style = Stroke(width = mw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // 先写竖（前 55%），再落点（后 45% 半径生长）
        val barP = (t / 0.55f).coerceIn(0f, 1f)
        if (barP > 0f) {
            val bar = Path().apply { moveTo(cx, s * 0.30f); lineTo(cx, s * 0.56f) }
            val measure = PathMeasure().apply { setPath(bar, false) }
            val seg = Path()
            if (measure.getSegment(0f, measure.length * barP, seg, true)) {
                drawPath(seg, c, style = style)
            }
        }
        val dotP = ((t - 0.55f) / 0.45f).coerceIn(0f, 1f)
        if (dotP > 0f) {
            drawCircle(color = c, radius = sw * 0.80f * dotP, center = Offset(cx, s * 0.70f))
        }
    }
}
