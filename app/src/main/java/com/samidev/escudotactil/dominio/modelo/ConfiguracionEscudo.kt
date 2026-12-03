package com.samidev.escudotactil.dominio.modelo

enum class EsquinaCandado(val etiqueta: String) {
    SUPERIOR_DERECHA("Arriba Der."),
    SUPERIOR_IZQUIERDA("Arriba Izq."),
    INFERIOR_DERECHA("Abajo Der."),
    INFERIOR_IZQUIERDA("Abajo Izq.");

    fun opuesta(): EsquinaCandado = when (this) {
        SUPERIOR_DERECHA -> INFERIOR_IZQUIERDA
        SUPERIOR_IZQUIERDA -> INFERIOR_DERECHA
        INFERIOR_DERECHA -> SUPERIOR_IZQUIERDA
        INFERIOR_IZQUIERDA -> SUPERIOR_DERECHA
    }
}
enum class MetodoDesbloqueo(val etiqueta: String, val resumen: String) {
    MANTENER_CANDADO(
        etiqueta = "Mantener candado",
        resumen = "Pulsación continua de un solo dedo sobre el candado."
    ),
    DOS_ESQUINAS(
        etiqueta = "Dos esquinas",
        resumen = "Toca la esquina principal y luego la opuesta en menos de 2 s."
    )
}
enum class PerfilTemporizador(val minutos: Int, val etiqueta: String) {
    SIN_LIMITE(0, "Sin límite"),
    CINCO_MIN(5, "5 min"),
    DIEZ_MIN(10, "10 min"),
    QUINCE_MIN(15, "15 min"),
    TREINTA_MIN(30, "30 min")
}

data class ConfiguracionEscudo(
    val metodoDesbloqueo: MetodoDesbloqueo = MetodoDesbloqueo.MANTENER_CANDADO,
    val segundosDesbloqueo: Int = 3,
    val esquinaCandado: EsquinaCandado = EsquinaCandado.SUPERIOR_DERECHA,
    val mantenerPantallaEncendida: Boolean = true,
    val modoSoloAudio: Boolean = false,
    val bloquearBotonesVolumen: Boolean = false,
    val desbloqueoComboVolumen: Boolean = false,
    val vibrarAlDesbloquear: Boolean = true,
    val perfilTemporizador: PerfilTemporizador = PerfilTemporizador.SIN_LIMITE,
    val atenuacionProgresiva: Boolean = true,
    val pausarAudioAlTerminar: Boolean = true,
)