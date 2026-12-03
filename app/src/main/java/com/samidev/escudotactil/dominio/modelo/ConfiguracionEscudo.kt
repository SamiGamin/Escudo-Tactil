package com.samidev.escudotactil.dominio.modelo

enum class EsquinaCandado(val etiqueta: String) {
    SUPERIOR_DERECHA("Arriba Der."),
    SUPERIOR_IZQUIERDA("Arriba Izq."),
    INFERIOR_DERECHA("Abajo Der."),
    INFERIOR_IZQUIERDA("Abajo Izq.")
}

data class ConfiguracionEscudo(
    val segundosDesbloqueo: Int = 3,
    val esquinaCandado: EsquinaCandado = EsquinaCandado.SUPERIOR_DERECHA,
    val mantenerPantallaEncendida: Boolean = true
)