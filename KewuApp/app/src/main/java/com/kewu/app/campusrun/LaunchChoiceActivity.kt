/*
 * 启动科技选择页（kewu 同款 coui + 液态玻璃）
 *
 * 每次冷启动先到这里，让用户选择：
 *   · 校园跑科技（campus_run）→ CampusRunActivity
 *   · 随地签科技（sign）      → MainActivity
 * 勾选「下次不再询问」后，之后直接进入上次选择的科技；在两边设置页都可随时切回本页。
 */
package com.kewu.app.campusrun

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.theme.COUITheme
import com.kewu.app.MainActivity
import com.kewu.app.kewuui.KewuBlue
import com.kewu.app.kewuui.KewuGreen
import com.kewu.app.kewuui.KewuSky
import com.kewu.app.kewuui.KewuTheme
import com.kewu.app.kewuui.kewuAppContext
import com.kewu.app.kewuui.kewuHaptic
import com.kewu.app.kewuui.KewuHapticKind
import com.kewu.app.kewuui.coui.Switch
import com.kewu.app.kewuui.liquidglass.KewuGlassCard
import com.kewu.app.kewuui.liquidglass.isLight
import com.kewu.app.kewuui.liquidglass.rememberGlassBackdrop
import com.kewu.app.kewuui.KewuPrimaryButton
import kotlin.math.sin

class LaunchChoiceActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        kewuAppContext = applicationContext

        // 已记住选择 → 直接进入对应科技，一闪而过不打扰
        val remembered = CampusRunStore.isRememberChoice(this)
        val savedMode = CampusRunStore.getMode(this)
        if (remembered && savedMode != null) {
            launchMode(savedMode)
            return
        }

        setContent {
            KewuTheme {
                TechChoiceScreen(
                    initial = savedMode ?: TechMode.CampusRun,
                    remembered = remembered,
                    onEnter = { mode, remember ->
                        CampusRunStore.setMode(this, mode)
                        CampusRunStore.setRememberChoice(this, remember)
                        launchMode(mode)
                    },
                )
            }
        }
    }

    private fun launchMode(mode: TechMode) {
        val target = when (mode) {
            TechMode.CampusRun -> CampusRunActivity::class.java
            TechMode.Sign -> MainActivity::class.java
        }
        startActivity(Intent(this, target))
        finish()
    }
}

@Composable
private fun TechChoiceScreen(
    initial: TechMode,
    remembered: Boolean,
    onEnter: (TechMode, Boolean) -> Unit,
) {
    val cs = COUITheme.colorScheme
    val backdrop = rememberGlassBackdrop()
    val transition = rememberInfiniteTransition(label = "choiceBreath")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "choiceBreathPhase",
    )
    val isDark = !cs.surface.isLight()
    var selected by remember { mutableStateOf(initial) }
    var remember by remember { mutableStateOf(remembered) }

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        // 背景层（被玻璃采样）：coui 底色 + 两枚呼吸品牌光斑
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
                        color = KewuBlue.copy(alpha = if (isDark) 0.26f else 0.16f),
                        radius = minD * 0.52f * (1f + 0.06f * sin(t * 6.2831853f)),
                        center = Offset(
                            w * 0.20f + sin(t * 6.2831853f) * w * 0.06f,
                            h * 0.18f + sin(t * 6.2831853f + 1.3f) * h * 0.03f,
                        ),
                    )
                    drawCircle(
                        color = KewuSky.copy(alpha = if (isDark) 0.22f else 0.14f),
                        radius = minD * 0.46f * (1f + 0.05f * sin(t * 6.2831853f + 2.1f)),
                        center = Offset(
                            w * 0.84f + sin(t * 6.2831853f + 3.14f) * w * 0.05f,
                            h * 0.84f + sin(t * 6.2831853f + 2.6f) * h * 0.025f,
                        ),
                    )
                },
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            // 品牌标：三色小方块 + Kewu
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(KewuBlue))
                Spacer(Modifier.width(4.dp))
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(KewuSky))
                Spacer(Modifier.width(4.dp))
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(KewuGreen))
                Spacer(Modifier.width(10.dp))
                Text("Kewu", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "请选择要进入的科技",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "两套科技共用同一套界面语言，可随时在设置里切换",
                fontSize = 13.sp,
                color = cs.onSurfaceSecondary,
            )
            Spacer(Modifier.height(22.dp))

            TechCard(
                backdrop = backdrop,
                icon = "🏃",
                title = TechMode.CampusRun.label,
                desc = TechMode.CampusRun.desc,
                selected = selected == TechMode.CampusRun,
                onClick = {
                    kewuHaptic(KewuHapticKind.Tick)
                    selected = TechMode.CampusRun
                },
            )
            Spacer(Modifier.height(12.dp))
            TechCard(
                backdrop = backdrop,
                icon = "✍️",
                title = TechMode.Sign.label,
                desc = TechMode.Sign.desc,
                selected = selected == TechMode.Sign,
                onClick = {
                    kewuHaptic(KewuHapticKind.Tick)
                    selected = TechMode.Sign
                },
            )

            Spacer(Modifier.height(20.dp))
            KewuGlassCard(
                backdrop = backdrop,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("下次不再询问", fontSize = 15.sp, color = cs.onSurface)
                        Text(
                            "直接进入上次选择的科技",
                            fontSize = 12.sp,
                            color = cs.onSurfaceSecondary,
                        )
                    }
                    Switch(remember, onCheckedChange = {
                        kewuHaptic(KewuHapticKind.Tick)
                        remember = it
                    })
                }
            }

            Spacer(Modifier.height(20.dp))
            KewuPrimaryButton(
                text = "进入 ${selected.label}",
                onClick = { onEnter(selected, remember) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun TechCard(
    backdrop: io.github.suqi8.coui.kmp.blur.LayerBackdrop,
    icon: String,
    title: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val cs = COUITheme.colorScheme
    KewuGlassCard(
        backdrop = backdrop,
        shape = RoundedCornerShape(22.dp),
        tintAlpha = if (selected) 0.42f else 0.24f,
        highlight = null,
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (selected) KewuBlue.copy(alpha = 0.16f) else cs.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) { Text(icon, fontSize = 22.sp) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = cs.onSurface)
                Spacer(Modifier.height(3.dp))
                Text(desc, fontSize = 12.sp, color = cs.onSurfaceSecondary, lineHeight = 17.sp)
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) KewuBlue else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Text("✓", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
