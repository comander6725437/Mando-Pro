package com.mandopro.app

/**
 * Describe donde caen, en la pantalla real del juego, los botones
 * tactiles originales que tu overlay va a reemplazar visualmente.
 * Las coordenadas son fracciones (0f..1f) del ancho/alto de pantalla,
 * asi el perfil sirve en cualquier resolucion.
 */
data class ButtonMapping(
    val id: String,          // "A", "B", "X", "Y", "DPAD_UP", etc.
    val targetXFraction: Float,
    val targetYFraction: Float
)

data class JoystickMapping(
    // Centro del area donde el juego espera el joystick virtual (fraccion de pantalla)
    val centerXFraction: Float,
    val centerYFraction: Float,
    // Radio maximo de desplazamiento que reconoce el juego, en fraccion del ancho de pantalla
    val radiusFraction: Float
)

data class ControlProfile(
    val packageName: String,
    val displayName: String,
    val joystick: JoystickMapping,
    val buttons: List<ButtonMapping>
) {
    companion object {
        /** Perfil generico de arranque: asume los controles tactiles tipicos
         *  de juegos sandbox (joystick abajo-izquierda, botones abajo-derecha). */
        fun genericDefault(packageName: String, displayName: String) = ControlProfile(
            packageName = packageName,
            displayName = displayName,
            joystick = JoystickMapping(0.14f, 0.80f, 0.11f),
            buttons = listOf(
                ButtonMapping("A", 0.90f, 0.78f),
                ButtonMapping("B", 0.82f, 0.86f),
                ButtonMapping("X", 0.82f, 0.70f),
                ButtonMapping("Y", 0.74f, 0.78f)
            )
        )
    }
}
