package com.samidev.escudotactil.dominio.modelo

import androidx.annotation.StringRes
import com.samidev.escudotactil.R

enum class EsquinaCandado(@StringRes val etiquetaRes: Int) {
    SUPERIOR_DERECHA(R.string.esquina_sup_der),
    SUPERIOR_IZQUIERDA(R.string.esquina_sup_izq),
    INFERIOR_DERECHA(R.string.esquina_inf_der),
    INFERIOR_IZQUIERDA(R.string.esquina_inf_izq);

    fun opuesta(): EsquinaCandado = when (this) {
        SUPERIOR_DERECHA -> INFERIOR_IZQUIERDA
        SUPERIOR_IZQUIERDA -> INFERIOR_DERECHA
        INFERIOR_DERECHA -> SUPERIOR_IZQUIERDA
        INFERIOR_IZQUIERDA -> SUPERIOR_DERECHA
    }
}
enum class MetodoDesbloqueo(
    @StringRes val etiquetaRes: Int,
    @StringRes val resumenRes: Int
) {
    MANTENER_CANDADO(R.string.metodo_candado, R.string.metodo_candado_resumen),
    DOS_ESQUINAS(R.string.metodo_esquinas, R.string.metodo_esquinas_resumen)
}

enum class PerfilTemporizador(
    val minutos: Int,
    @StringRes val etiquetaRes: Int
) {
    SIN_LIMITE(0, R.string.temp_sin_limite),
    CINCO_MIN(5, R.string.temp_5_min),
    DIEZ_MIN(10, R.string.temp_10_min),
    QUINCE_MIN(15, R.string.temp_15_min),
    TREINTA_MIN(30, R.string.temp_30_min)
}

enum class LimiteVolumen(
    val porcentajeMaximo: Int,
    @StringRes val etiquetaRes: Int
) {
    SIN_LIMITE(0, R.string.volumen_sin_limite),
    CUARENTA(40, R.string.volumen_40),
    CINCUENTA(50, R.string.volumen_50),
    SESENTA(60, R.string.volumen_60)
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
    val modoSigiloso: Boolean = false,
    val filtroCalma: Boolean = false,
    val bloquearOrientacionHorizontal: Boolean = false,
    val transicionSoloAudio: Boolean = false,
    val desvanecerAudioAlTerminar: Boolean = true,
    val limiteVolumen: LimiteVolumen = LimiteVolumen.SIN_LIMITE
)