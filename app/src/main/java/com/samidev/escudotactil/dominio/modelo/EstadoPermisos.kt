package com.samidev.escudotactil.dominio.modelo

data class EstadoPermisos(
    val tieneOverlay: Boolean = false,
    val tieneNotificaciones: Boolean = false,
    val bateriaSinRestricciones: Boolean = false,
    val tieneAccesibilidad: Boolean = false
) {
    val listoParaActivar: Boolean
        get() = tieneOverlay
}