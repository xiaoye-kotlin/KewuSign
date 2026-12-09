/*
 * 校园跑科技 —— 悬浮摇杆
 *
 * 一个浮在其它应用上的小摇杆：拖动即可实时微调模拟位置（屏幕上方 = 正北）。
 * 路线运行中按下摇杆 = 用户接管：路线暂停，松开后从当前落点继续跑。
 * 需要「显示在其他应用上层」权限（设置 → 应用 → 特殊权限）。
 */
package com.kewu.app.campusrun

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.cos
import kotlin.math.hypot

/** 摇杆与校园跑主界面的桥：路线运行中也允许摇杆优先接管。 */
object RouteJoystickBridge {
    @Volatile
    var driving: Boolean = false
    var onTakeover: (() -> Unit)? = null
    var onMove: ((Double, Double) -> Unit)? = null
    var onRelease: ((Double, Double) -> Unit)? = null
}

class FloatingJoystickService : Service() {

    private var windowManager: WindowManager? = null
    private var joystickView: JoystickView? = null
    private var baseLat = 0.0
    private var baseLon = 0.0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        windowManager = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        showJoystick()
    }

    private fun pointFrom(dxMeters: Double, dyMeters: Double): Pair<Double, Double> {
        val lat = baseLat + dyMeters / 111_320.0
        val lon = baseLon + dxMeters / (
            111_320.0 * cos(Math.toRadians(baseLat))
            )
        return lat to lon
    }

    private fun apply(lat: Double, lon: Double) {
        CampusMockState.latitude = lat
        CampusMockState.longitude = lon
        MockLocationEngine.moveTo(lat, lon, CampusMockState.accuracy)
    }

    private fun showJoystick() {
        val wm = windowManager ?: return
        val size = (150 * resources.displayMetrics.density).toInt()
        val p = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 24
        }
        val view = JoystickView(
            context = this,
            onDown = {
                baseLat = CampusMockState.latitude
                baseLon = CampusMockState.longitude
                RouteJoystickBridge.driving = true
                RouteJoystickBridge.onTakeover?.invoke()
            },
            onMove = { dx, dy ->
                val (lat, lon) = pointFrom(dx, dy)
                apply(lat, lon)
                RouteJoystickBridge.onMove?.invoke(lat, lon)
            },
            onUp = { dx, dy ->
                val (lat, lon) = pointFrom(dx, dy)
                apply(lat, lon)
                RouteJoystickBridge.driving = false
                RouteJoystickBridge.onRelease?.invoke(lat, lon)
            },
        )
        joystickView = view
        runCatching { wm.addView(view, p) }
    }

    override fun onDestroy() {
        RouteJoystickBridge.driving = false
        joystickView?.let { runCatching { windowManager?.removeView(it) } }
        joystickView = null
        super.onDestroy()
    }

    companion object {
        fun start(context: Context) {
            context.startService(Intent(context, FloatingJoystickService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingJoystickService::class.java))
            RouteJoystickBridge.driving = false
        }
    }
}

/**
 * 自绘摇杆：外圈托盘 + 可拖动旋钮。
 * 拖动时把偏移换算成米（比例：满量程 = 60 米）回调出去。
 */
private class JoystickView(
    context: Context,
    private val onDown: () -> Unit,
    private val onMove: (dxMeters: Double, dyMeters: Double) -> Unit,
    private val onUp: (dxMeters: Double, dyMeters: Double) -> Unit,
) : View(context) {

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CC1450C8")
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#331450C8")
        style = Paint.Style.FILL
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val knobShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#401450C8")
        style = Paint.Style.FILL
    }

    private var knobX = 0f
    private var knobY = 0f
    private var lastDx = 0.0
    private var lastDy = 0.0
    private val maxRadius = 52f
    private val knobRadius = 26f

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        canvas.drawCircle(cx, cy, maxRadius + 10f, fillPaint)
        canvas.drawCircle(cx, cy, maxRadius + 10f, ringPaint)
        canvas.drawCircle(cx + knobX, cy + knobY, knobRadius + 4f, knobShadow)
        canvas.drawCircle(cx + knobX, cy + knobY, knobRadius, knobPaint)
    }

    private fun meters(x: Float, y: Float): Pair<Double, Double> {
        var dx = x - width / 2f
        var dy = y - height / 2f
        val dist = hypot(dx, dy)
        if (dist > maxRadius) {
            dx = dx / dist * maxRadius
            dy = dy / dist * maxRadius
        }
        knobX = dx
        knobY = dy
        invalidate()
        val scale = 60.0 / maxRadius
        return dx * scale to -dy * scale
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val (dx, dy) = meters(event.x, event.y)
                lastDx = dx
                lastDy = dy
                onDown()
                onMove(dx, dy)
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val (dx, dy) = meters(event.x, event.y)
                lastDx = dx
                lastDy = dy
                onMove(dx, dy)
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                knobX = 0f
                knobY = 0f
                invalidate()
                onUp(lastDx, lastDy)
                lastDx = 0.0
                lastDy = 0.0
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
