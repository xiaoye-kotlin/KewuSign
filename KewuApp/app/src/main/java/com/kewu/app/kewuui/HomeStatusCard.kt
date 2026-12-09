package com.kewu.app.kewuui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * 首页状态卡 —— 逐行对齐 kewu/ui/ClassroomPage.kt 的 StatusSection。
 *
 * 复刻要点（用户明确要求"右下角半露水印"）：
 * - Row 用 height(IntrinsicSize.Min)，左卡 fillMaxHeight()，高度由右侧两张小卡撑开
 * - 170dp 大半圆+勾水印用 lambda 版 offset（px，纯视觉平移，不撑 intrinsic 尺寸）
 *   偏移 52dp/58dp，外层 clipToBounds 裁掉越界部分 → 勾只露一半、半圆只露一大半
 * - 不能用 Dp 版 offset(x,y)：它会把 x/y 加进 min intrinsic 尺寸，撑高 Row
 */
@Composable
fun HomeStatusCard(
    hasNewSignIn: Boolean,
    newSignCount: Int,
    courseCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = COUITheme.colorScheme
    val statusTint = if (hasNewSignIn) KewuAmber else KewuGreen

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 12.dp, bottom = 6.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 左侧大状态卡（kewu 同款 coui Card + 右下角半露水印）
        Card(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            cornerRadius = 22.dp,
            insideMargin = PaddingValues(0.dp),
            colors = kewuCardColors(),
            onClick = {
                kewuHaptic(KewuHapticKind.Tick)
                onClick()
            },
        ) {
            // 裁剪节点必须留在卡片原点
            Box(Modifier.fillMaxSize().clipToBounds()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .offset { IntOffset(52.dp.roundToPx(), 58.dp.roundToPx()) },
                    contentAlignment = Alignment.BottomEnd,
                ) {
                    AnimatedContent(
                        targetState = hasNewSignIn,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "statusWatermark",
                    ) { isNew ->
                        if (isNew) {
                            ExclaimMark(size = 170.dp, color = statusTint, alpha = 0.45f)
                        } else {
                            ThreeQuarterCheck(
                                size = 170.dp,
                                color = KewuWatermarkGreen,
                                alpha = 0.55f,
                            )
                        }
                    }
                }
                Column(Modifier.fillMaxSize().padding(16.dp)) {
                    AnimatedContent(
                        targetState = hasNewSignIn,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "statusTitle",
                    ) { isNew ->
                        Text(
                            if (isNew) "！发现新签到" else "暂无新签到",
                            color = statusTint,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (hasNewSignIn) "$newSignCount 个签到待处理" else "共 $courseCount 门课程",
                        color = cs.onSurfaceSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    Text(
                        if (hasNewSignIn) "点此前往处理" else "点击查看全部课程",
                        color = cs.onSurfaceSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }

        // 右侧两张堆叠小卡（kewu MiniStatCard 同款）
        Column(Modifier.weight(1f).fillMaxHeight()) {
            MiniStatCard(
                label = "待处理签到",
                value = if (hasNewSignIn) "$newSignCount" else "0",
                valueColor = statusTint,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            Spacer(Modifier.height(12.dp))
            MiniStatCard(
                label = "课程总数",
                value = "$courseCount",
                valueColor = cs.onSurface,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
        }
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val cs = COUITheme.colorScheme
    Card(
        modifier = modifier,
        cornerRadius = 22.dp,
        insideMargin = PaddingValues(16.dp),
        colors = kewuCardColors(),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
            Column {
                Text(label, color = cs.onSurfaceSecondary, fontSize = 13.sp, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                Text(
                    value,
                    color = valueColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}
