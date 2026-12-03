package com.samidev.escudotactil.dominio.modelo

import java.util.Locale

data class EstadoTemporizador(
    val segundosRestantes: Int? = null,
    val enFaseSoloAudio: Boolean = false,
    val finalizado: Boolean = false
) {
    fun textoFormateado(): String? {
        val total = segundosRestantes ?: return null
        val minutos = total / 60
        val segundos = total % 60
        return String.format(Locale.getDefault(), "%02d:%02d", minutos, segundos)
    }
}