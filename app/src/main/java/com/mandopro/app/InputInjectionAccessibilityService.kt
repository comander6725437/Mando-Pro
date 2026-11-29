package com.mandopro.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

/**
 * Este servicio es el unico componente de Android con permiso para "tocar"
 * la pantalla en nombre tuyo, por fuera de nuestra propia app. Lo usamos
 * para traducir cada toque en el overlay en un toque real, en las
 * coordenadas del juego que esta debajo.
 *
 * No lee contenido de pantalla ni texto: solo despacha gestos (dispatchGesture).
 */
class InputInjectionAccessibilityService : AccessibilityService() {

    companion object {
        // Referencia estatica simple para que el overlay pueda pedirle gestos
        // a este servicio sin necesidad de bind/unbind manual.
        var instance: InputInjectionAccessibilityService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) instance = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No necesitamos leer eventos de la UI, solo despachar gestos.
    }

    override fun onInterrupt() {}

    /** Toque simple y corto (para botones tipo A/B/X/Y). */
    fun tap(x: Float, y: Float, durationMs: Long = 50) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, durationMs)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    /** Mantiene presionado un punto (para gatillos / botones sostenidos). Devuelve un id de gesto a cancelar. */
    fun holdStart(x: Float, y: Float): Long {
        val path = Path().apply { moveTo(x, y) }
        // Duracion larga: la vamos "renovando" mientras el dedo siga abajo.
        val stroke = GestureDescription.StrokeDescription(path, 0, 60_000, true)
        val id = System.currentTimeMillis()
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        return id
    }

    /** Arrastre continuo (joystick): mueve el punto de contacto sin levantar el dedo. */
    fun dragTo(fromX: Float, fromY: Float, toX: Float, toY: Float, durationMs: Long = 16) {
        val path = Path().apply {
            moveTo(fromX, fromY)
            lineTo(toX, toY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, durationMs, true)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    /** Levanta el dedo virtual en ese punto (termina el gesto). */
    fun release(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 1)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }
}
