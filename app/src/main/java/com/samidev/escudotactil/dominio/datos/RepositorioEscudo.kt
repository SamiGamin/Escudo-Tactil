package com.samidev.escudotactil.dominio.datos

import android.content.Context
import androidx.core.content.edit
import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
import com.samidev.escudotactil.dominio.modelo.LimiteVolumen
import com.samidev.escudotactil.dominio.modelo.MetodoDesbloqueo
import com.samidev.escudotactil.dominio.modelo.PerfilTemporizador
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate

class RepositorioEscudo(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "prefs_escudo_tactil",
        Context.MODE_PRIVATE
    )

    private val _configuracion = MutableStateFlow(cargarConfiguracion())
    val configuracion: StateFlow<ConfiguracionEscudo> = _configuracion.asStateFlow()

    private val _minutosUsoHoy = MutableStateFlow(cargarMinutosHoy())
    val minutosUsoHoy: StateFlow<Int> = _minutosUsoHoy.asStateFlow()

    private fun cargarConfiguracion(): ConfiguracionEscudo {
        val nombreMetodo = prefs.getString(CLAVE_METODO, MetodoDesbloqueo.MANTENER_CANDADO.name)
        val metodo = runCatching { MetodoDesbloqueo.valueOf(nombreMetodo.orEmpty()) }
            .getOrDefault(MetodoDesbloqueo.MANTENER_CANDADO)

        val segundos = prefs.getInt(CLAVE_SEGUNDOS, 3).coerceIn(2, 5)
        val nombreEsquina = prefs.getString(CLAVE_ESQUINA, EsquinaCandado.SUPERIOR_DERECHA.name)
        val esquina = runCatching { EsquinaCandado.valueOf(nombreEsquina.orEmpty()) }
            .getOrDefault(EsquinaCandado.SUPERIOR_DERECHA)

        val nombreTemporizador = prefs.getString(CLAVE_TEMPORIZADOR, PerfilTemporizador.SIN_LIMITE.name)
        val perfilTemporizador = runCatching { PerfilTemporizador.valueOf(nombreTemporizador.orEmpty()) }
            .getOrDefault(PerfilTemporizador.SIN_LIMITE)

        val nombreLimite = prefs.getString(CLAVE_LIMITE_VOLUMEN, LimiteVolumen.SIN_LIMITE.name)
        val limiteVolumen = runCatching { LimiteVolumen.valueOf(nombreLimite.orEmpty()) }
            .getOrDefault(LimiteVolumen.SIN_LIMITE)

        return ConfiguracionEscudo(
            metodoDesbloqueo = metodo,
            segundosDesbloqueo = segundos,
            esquinaCandado = esquina,
            mantenerPantallaEncendida = prefs.getBoolean(CLAVE_PANTALLA_ENCENDIDA, true),
            modoSoloAudio = prefs.getBoolean(CLAVE_MODO_SOLO_AUDIO, false),
            bloquearBotonesVolumen = prefs.getBoolean(CLAVE_BLOQUEAR_VOLUMEN, false),
            desbloqueoComboVolumen = prefs.getBoolean(CLAVE_COMBO_VOLUMEN, false),
            vibrarAlDesbloquear = prefs.getBoolean(CLAVE_VIBRAR_DESBLOQUEO, true),
            perfilTemporizador = perfilTemporizador,
            atenuacionProgresiva = prefs.getBoolean(CLAVE_ATENUACION_PROGRESIVA, true),
            pausarAudioAlTerminar = prefs.getBoolean(CLAVE_PAUSAR_AUDIO, true),
            modoSigiloso = prefs.getBoolean(CLAVE_MODO_SIGILOSO, false),
            filtroCalma = prefs.getBoolean(CLAVE_FILTRO_CALMA, false),
            bloquearOrientacionHorizontal = prefs.getBoolean(CLAVE_BLOQUEAR_ORIENTACION, false),
            transicionSoloAudio = prefs.getBoolean(CLAVE_TRANSICION_SOLO_AUDIO, false),
            desvanecerAudioAlTerminar = prefs.getBoolean(CLAVE_DESVANECER_AUDIO, true),
            limiteVolumen = limiteVolumen
        )
    }

    private fun fechaActualIso(): String = LocalDate.now().toString()

    private fun cargarMinutosHoy(): Int {
        val fechaGuardada = prefs.getString(CLAVE_FECHA_USO, null)
        if (fechaGuardada != fechaActualIso()) return 0
        return prefs.getInt(CLAVE_SEGUNDOS_USO_HOY, 0) / 60
    }

    fun refrescarUsoDiario() {
        _minutosUsoHoy.value = cargarMinutosHoy()
    }

    fun registrarSegundosUso(segundosNuevos: Int) {
        if (segundosNuevos <= 0) return
        val hoy = fechaActualIso()
        val fechaGuardada = prefs.getString(CLAVE_FECHA_USO, null)
        val acumuladoPrevio = if (fechaGuardada == hoy) {
            prefs.getInt(CLAVE_SEGUNDOS_USO_HOY, 0)
        } else {
            0
        }
        val totalSegundos = acumuladoPrevio + segundosNuevos
        prefs.edit {
            putString(CLAVE_FECHA_USO, hoy)
            putInt(CLAVE_SEGUNDOS_USO_HOY, totalSegundos)
        }
        _minutosUsoHoy.value = totalSegundos / 60
    }

    fun actualizarMetodoDesbloqueo(metodo: MetodoDesbloqueo) {
        prefs.edit { putString(CLAVE_METODO, metodo.name) }
        _configuracion.value = _configuracion.value.copy(metodoDesbloqueo = metodo)
    }

    fun actualizarSegundos(segundos: Int) {
        val valorSeguro = segundos.coerceIn(2, 5)
        prefs.edit { putInt(CLAVE_SEGUNDOS, valorSeguro) }
        _configuracion.value = _configuracion.value.copy(segundosDesbloqueo = valorSeguro)
    }

    fun actualizarEsquina(esquina: EsquinaCandado) {
        prefs.edit { putString(CLAVE_ESQUINA, esquina.name) }
        _configuracion.value = _configuracion.value.copy(esquinaCandado = esquina)
    }

    fun actualizarPantallaEncendida(activa: Boolean) {
        prefs.edit { putBoolean(CLAVE_PANTALLA_ENCENDIDA, activa) }
        _configuracion.value = _configuracion.value.copy(mantenerPantallaEncendida = activa)
    }

    fun actualizarModoSoloAudio(activo: Boolean) {
        prefs.edit { putBoolean(CLAVE_MODO_SOLO_AUDIO, activo) }
        _configuracion.value = _configuracion.value.copy(modoSoloAudio = activo)
    }

    fun actualizarBloquearVolumen(activo: Boolean) {
        prefs.edit { putBoolean(CLAVE_BLOQUEAR_VOLUMEN, activo) }
        _configuracion.value = _configuracion.value.copy(bloquearBotonesVolumen = activo)
    }

    fun actualizarComboVolumen(activo: Boolean) {
        prefs.edit { putBoolean(CLAVE_COMBO_VOLUMEN, activo) }
        _configuracion.value = _configuracion.value.copy(desbloqueoComboVolumen = activo)
    }

    fun actualizarVibracion(activa: Boolean) {
        prefs.edit { putBoolean(CLAVE_VIBRAR_DESBLOQUEO, activa) }
        _configuracion.value = _configuracion.value.copy(vibrarAlDesbloquear = activa)
    }

    fun actualizarTemporizador(perfil: PerfilTemporizador) {
        prefs.edit { putString(CLAVE_TEMPORIZADOR, perfil.name) }
        _configuracion.value = _configuracion.value.copy(perfilTemporizador = perfil)
    }

    fun actualizarAtenuacionProgresiva(activa: Boolean) {
        prefs.edit { putBoolean(CLAVE_ATENUACION_PROGRESIVA, activa) }
        _configuracion.value = _configuracion.value.copy(atenuacionProgresiva = activa)
    }

    fun actualizarPausarAudio(activo: Boolean) {
        prefs.edit { putBoolean(CLAVE_PAUSAR_AUDIO, activo) }
        _configuracion.value = _configuracion.value.copy(pausarAudioAlTerminar = activo)
    }

    fun actualizarModoSigiloso(activo: Boolean) {
        prefs.edit { putBoolean(CLAVE_MODO_SIGILOSO, activo) }
        _configuracion.value = _configuracion.value.copy(modoSigiloso = activo)
    }

    fun actualizarFiltroCalma(activo: Boolean) {
        prefs.edit { putBoolean(CLAVE_FILTRO_CALMA, activo) }
        _configuracion.value = _configuracion.value.copy(filtroCalma = activo)
    }

    fun actualizarBloquearOrientacion(activo: Boolean) {
        prefs.edit { putBoolean(CLAVE_BLOQUEAR_ORIENTACION, activo) }
        _configuracion.value = _configuracion.value.copy(bloquearOrientacionHorizontal = activo)
    }

    fun actualizarTransicionSoloAudio(activa: Boolean) {
        prefs.edit { putBoolean(CLAVE_TRANSICION_SOLO_AUDIO, activa) }
        _configuracion.value = _configuracion.value.copy(transicionSoloAudio = activa)
    }

    fun actualizarDesvanecerAudio(activo: Boolean) {
        prefs.edit { putBoolean(CLAVE_DESVANECER_AUDIO, activo) }
        _configuracion.value = _configuracion.value.copy(desvanecerAudioAlTerminar = activo)
    }

    fun actualizarLimiteVolumen(limite: LimiteVolumen) {
        prefs.edit { putString(CLAVE_LIMITE_VOLUMEN, limite.name) }
        _configuracion.value = _configuracion.value.copy(limiteVolumen = limite)
    }

    companion object {
        private const val CLAVE_METODO = "metodo_desbloqueo"
        private const val CLAVE_SEGUNDOS = "segundos_desbloqueo"
        private const val CLAVE_ESQUINA = "esquina_candado"
        private const val CLAVE_PANTALLA_ENCENDIDA = "mantener_pantalla_encendida"
        private const val CLAVE_MODO_SOLO_AUDIO = "modo_solo_audio"
        private const val CLAVE_BLOQUEAR_VOLUMEN = "bloquear_botones_volumen"
        private const val CLAVE_COMBO_VOLUMEN = "desbloqueo_combo_volumen"
        private const val CLAVE_VIBRAR_DESBLOQUEO = "vibrar_al_desbloquear"
        private const val CLAVE_TEMPORIZADOR = "perfil_temporizador"
        private const val CLAVE_ATENUACION_PROGRESIVA = "atenuacion_progresiva"
        private const val CLAVE_PAUSAR_AUDIO = "pausar_audio_al_terminar"
        private const val CLAVE_MODO_SIGILOSO = "modo_sigiloso"
        private const val CLAVE_FILTRO_CALMA = "filtro_calma"
        private const val CLAVE_BLOQUEAR_ORIENTACION = "bloquear_orientacion_horizontal"
        private const val CLAVE_TRANSICION_SOLO_AUDIO = "transicion_solo_audio"
        private const val CLAVE_DESVANECER_AUDIO = "desvanecer_audio_al_terminar"
        private const val CLAVE_LIMITE_VOLUMEN = "limite_volumen"
        private const val CLAVE_FECHA_USO = "fecha_uso_diario"
        private const val CLAVE_SEGUNDOS_USO_HOY = "segundos_uso_hoy"
    }
}