package com.mandopro.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.atan2
import kotlin.math.min

/**
 * El control visual (joystick + botones) que flota sobre el juego.
 * Dibuja todo con Canvas (liviano) y, en cada toque, le pide al
 * InputInjectionAccessibilityService que replique ese toque en las
 * coordenadas reales del juego segun el ControlProfile activo.
 */
class ControllerOverlayView(context: Context) : View(context) {

    var profile: ControlProfile = ControlProfile.genericDefault("generic", "Generico")
    var editMode: Boolean = false
    var onButtonDragged: ((id: String, xFraction: Float, yFraction: Float) -> Unit)? = null
    var onJoystickDragged: ((xFraction: Float, yFraction: Float, radiusFraction: Float) -> Unit)? = null

    private val stickRadiusPx = 56f
    private val buttonRadiusPx = 46f

    private var stickDx = 0f
    private var stickDy = 0f
    private var stickActive = false
    private var activeDragButton: String? = null

    private val paintPanel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(140, 27, 27, 34)
    }
    private val paintStick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 91, 140, 255)
    }
    private val paintRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(90, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val paintButton = mapOf(
        "A" to colorPaint(62, 207, 142),
        "B" to colorPaint(239, 90, 90),
        "X" to colorPaint(77, 163, 255),
        "Y" to colorPaint(255, 122, 89)
    )
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 34f
        textAlign = Paint.Align.CENTER
    }

    private fun colorPaint(r: Int, g: Int, b: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, r, g, b)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()

        // Joystick
        val jx = profile.joystick.centerXFraction * w
        val jy = profile.joystick.centerYFraction * h
        val jr = profile.joystick.radiusFraction * w
        canvas.drawCircle(jx, jy, jr, paintPanel)
        canvas.drawCircle(jx, jy, jr, paintRing)
        canvas.drawCircle(jx + stickDx, jy + stickDy, stickRadiusPx, paintStick)

        // Botones
        profile.buttons.forEach { b ->
            val bx = b.targetXFraction * w
            val by = b.targetYFraction * h
            val paint = paintButton[b.id] ?: paintPanel
            canvas.drawCircle(bx, by, buttonRadiusPx, paint)
            canvas.drawText(b.id, bx, by + 12f, paintText)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val w = width.toFloat()
        val h = height.toFloat()
        val jx = profile.joystick.centerXFraction * w
        val jy = profile.joystick.centerYFraction * h
        val jr = profile.joystick.radiusFraction * w

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                val x = event.getX(idx); val y = event.getY(idx)
                val distToStick = hypot((x - jx).toDouble(), (y - jy).toDouble())

                if (distToStick <= jr * 1.4) {
                    stickActive = true
                    updateStick(x, y, jx, jy, jr)
                } else {
                    val hit = profile.buttons.minByOrNull { b ->
                        hypot((x - b.targetXFraction * w).toDouble(), (y - b.targetYFraction * h).toDouble())
                    }
                    if (hit != null) {
                        val bx = hit.targetXFraction * w
                        val by = hit.targetYFraction * h
                        if (hypot((x - bx).toDouble(), (y - by).toDouble()) <= buttonRadiusPx * 1.8) {
                            if (editMode) {
                                activeDragButton = hit.id
                            } else {
                                InputInjectionAccessibilityService.instance?.tap(bx, by)
                            }
                        }
                    }
                }
                invalidate()
            }

            MotionEvent.ACTION_MOVE -> {
                if (stickActive) {
                    // Tomamos el primer puntero activo sobre el joystick
                    for (i in 0 until event.pointerCount) {
                        val x = event.getX(i); val y = event.getY(i)
                        if (hypot((x - jx).toDouble(), (y - jy).toDouble()) <= jr * 2.2) {
                            updateStick(x, y, jx, jy, jr)
                            break
                        }
                    }
                }
                activeDragButton?.let { id ->
                    val x = event.x; val y = event.y
                    val xf = (x / w).coerceIn(0.05f, 0.95f)
                    val yf = (y / h).coerceIn(0.05f, 0.95f)
                    profile = profile.copy(buttons = profile.buttons.map {
                        if (it.id == id) it.copy(targetXFraction = xf, targetYFraction = yf) else it
                    })
                    onButtonDragged?.invoke(id, xf, yf)
                    invalidate()
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                if (stickActive) {
                    stickActive = false
                    stickDx = 0f
                    stickDy = 0f
                    InputInjectionAccessibilityService.instance?.release(jx, jy)
                    invalidate()
                }
                activeDragButton = null
            }
        }
        return true
    }

    private fun updateStick(x: Float, y: Float, jx: Float, jy: Float, jr: Float) {
        val dx = x - jx
        val dy = y - jy
        val dist = min(hypot(dx.toDouble(), dy.toDouble()).toFloat(), jr)
        val angle = atan2(dy, dx)
        stickDx = cos(angle) * dist
        stickDy = sin(angle) * dist

        if (editMode) {
            val xf = ((jx + stickDx) / width).coerceIn(0f, 1f)
            val yf = ((jy + stickDy) / height).coerceIn(0f, 1f)
            onJoystickDragged?.invoke(xf, yf, profile.joystick.radiusFraction)
        } else {
            // Trasladamos el movimiento del joystick visual al area real
            // del joystick del juego, manteniendo la misma proporcion.
            val targetX = jx + stickDx
            val targetY = jy + stickDy
            InputInjectionAccessibilityService.instance?.dragTo(jx, jy, targetX, targetY)
        }
    }
}
