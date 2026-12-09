package com.kewu.app.kewuui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.theme.COUITheme
import com.kewu.app.kewuui.liquidglass.KewuGlassCard
import com.kewu.app.kewuui.liquidglass.isLight
import com.kewu.app.kewuui.liquidglass.rememberGlassBackdrop
import kotlin.math.sin

/**
 * kewu 登录页同款外壳（移植自 kewu/ui/LoginScreen.kt 的背景 + 居中液态玻璃卡）：
 * - 背景：coui 页面底色 + 两枚缓慢呼吸的品牌光斑（供玻璃折射采样）
 * - 内容：可滚动、imePadding/safeDrawing 避让，居中一张 KewuGlassCard 液态玻璃卡
 * - coui 硬约束：玻璃 sampler（KewuGlassCard）与 layerBackdrop 采样层是兄弟节点
 */
@Composable
fun KewuLoginShell(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = COUITheme.colorScheme
    val backdrop = rememberGlassBackdrop()
    val transition = rememberInfiniteTransition(label = "kewuBreath")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "kewuBreathPhase",
    )
    val isDark = !cs.surface.isLight()

    Box(modifier.fillMaxSize().safeDrawingPadding()) {
        // 背景层（被采样）
        Box(
            Modifier
                .matchParentSize()
                .layerBackdrop(backdrop)
                .background(cs.surface)
                .drawBehind {
                    val t = breath
                    val w = size.width
                    val h = size.height
                    val minD = if (w < h) w else h
                    drawCircle(
                        color = KewuBlue.copy(alpha = 0.18f),
                        radius = minD * 0.55f * (1f + 0.07f * sin(t * 6.2831853f)),
                        center = Offset(
                            w * 0.18f + sin(t * 6.2831853f) * w * 0.07f,
                            h * 0.16f + sin(t * 6.2831853f + 1.3f) * h * 0.035f,
                        ),
                    )
                    drawCircle(
                        color = KewuSky.copy(alpha = 0.16f),
                        radius = minD * 0.50f * (1f + 0.06f * sin(t * 6.2831853f + 2.1f)),
                        center = Offset(
                            w * 0.86f + sin(t * 6.2831853f + 3.1415927f) * w * 0.06f,
                            h * 0.82f + sin(t * 6.2831853f + 2.6f) * h * 0.03f,
                        ),
                    )
                },
        )

        // 可滚动内容区（键盘弹起时自适应）
        Column(
            Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 96.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KewuGlassCard(
                backdrop = backdrop,
                shape = RoundedCornerShape(30.dp),
                blurRadius = 22.dp,
                tintAlpha = if (isDark) 0.30f else 0.24f,
                magnify = 1.10f,
                refractionHeight = 26.dp,
                refractionAmount = 30.dp,
                depthEffect = 0.5f,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    content = content,
                )
            }
        }
    }
}
