package com.mandopro.app

import android.os.Bundle
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Pantalla de calibración: muestra el overlay en modo "edición" para que el
 * usuario arrastre el joystick y cada botón hasta que coincidan exactamente
 * con los controles táctiles reales del juego (abrí el juego de fondo en
 * multitarea mientras calibrás, o hacelo a ojo con una captura de pantalla).
 */
class ProfileEditorActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pkg = intent.getStringExtra(OverlayControllerService.EXTRA_PACKAGE_NAME) ?: "generic"
        val name = intent.getStringExtra(OverlayControllerService.EXTRA_DISPLAY_NAME) ?: "Genérico"

        val root = FrameLayout(this)
        setContentView(root)

        val hint = TextView(this).apply {
            text = "Calibrando: $name\nArrastrá el joystick y los botones hasta que queden sobre los controles reales del juego. Se guarda automáticamente."
            setTextColor(android.graphics.Color.WHITE)
            setBackgroundColor(android.graphics.Color.parseColor("#CC101014"))
            setPadding(24, 24, 24, 24)
        }
        root.addView(hint)

        val overlay = ControllerOverlayView(this).apply {
            profile = ProfileStore.getOrDefault(this@ProfileEditorActivity, pkg, name)
            editMode = true
            onButtonDragged = { _, _, _ -> ProfileStore.save(this@ProfileEditorActivity, profile) }
            onJoystickDragged = { xf, yf, _ ->
                profile = profile.copy(joystick = profile.joystick.copy(centerXFraction = xf, centerYFraction = yf))
                ProfileStore.save(this@ProfileEditorActivity, profile)
            }
        }
        root.addView(overlay)
    }
}
