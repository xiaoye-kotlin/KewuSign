/*
 * kewu UI 移植包 — 品牌色与震动反馈
 * 来源：https://github.com/xiaoye-kotlin/kewu
 * 移植到 Kewu，保持 kewu 同款视觉语言。
 */
package com.kewu.app.kewuui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.ui.graphics.Color

// ───────────────────────── kewu 品牌色 ─────────────────────────
/** 品牌主色（导航泡泡染色 / coui primary）。 */
val KewuBlue = Color(0xFF1450C8)
val KewuDeepBlue = Color(0xFF0B1E4B)
val KewuSky = Color(0xFF2F7BF0)

/** 首页状态徽章「已完成/就绪」荧光绿。 */
val KewuGreen = Color(0xFF19E68C)

/** 状态大卡水印用的深绿（浅绿 alpha 太低在白卡上看不清）。 */
val KewuWatermarkGreen = Color(0xFF0B8A54)

/** 有新签到时的警示琥珀色（kewu 上课态「!」同款）。 */
val KewuAmber = Color(0xFFFFB300)

// ───────────────────────── 震动反馈 ─────────────────────────
/** 线性马达震动档位，振幅都压得很低，只是给一点"按到了"的反馈。 */
enum class KewuHapticKind { Tick, Light, Medium }

/** 由 MainActivity.onCreate 注入，供 haptic() 取 Vibrator。 */
internal lateinit var kewuAppContext: Context

/**
 * 跨平台震动入口（Android 实现）：任何异常（缺权限 / 无马达 / 服务拒绝）都静默降级。
 */
fun kewuHaptic(kind: KewuHapticKind) {
    try {
        if (!::kewuAppContext.isInitialized) return
        val vibrator =
            kewuAppContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !vibrator.hasVibrator()) return
        val (ms, amp) = when (kind) {
            KewuHapticKind.Tick -> 7L to 35
            KewuHapticKind.Light -> 14L to 55
            KewuHapticKind.Medium -> 22L to 95
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(ms)
        }
    } catch (_: Exception) {
        // 缺权限 / 服务不可用：静默降级，不影响交互
    }
}
