package com.samidev.escudotactil.dominio.datos

import android.content.Context
import androidx.core.content.edit
import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
import com.samidev.escudotactil.dominio.modelo.MetodoDesbloqueo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RepositorioEscudo(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "prefs_escudo_tactil",
        Context.MODE_PRIVATE
    )

    private val _configuracion = MutableStateFlow(cargarConfiguracion())
    val configuracion: StateFlow<ConfiguracionEscudo> = _configuracion.asStateFlow()

    private fun cargarConfiguracion(): ConfiguracionEscudo {
        val nombreMetodo = prefs.getString(CLAVE_METODO, MetodoDesbloqueo.MANTENER_CANDADO.name)
        val metodo = runCatching { MetodoDesbloqueo.valueOf(nombreMetodo.orEmpty()) }
            .getOrDefault(MetodoDesbloqueo.MANTENER_CANDADO)

        val segundos = prefs.getInt(CLAVE_SEGUNDOS, 3).coerceIn(2, 5)
        val nombreEsquina = prefs.getString(CLAVE_ESQUINA, EsquinaCandado.SUPERIOR_DERECHA.name)
        val esquina = runCatching { EsquinaCandado.valueOf(nombreEsquina.orEmpty()) }
            .getOrDefault(EsquinaCandado.SUPERIOR_DERECHA)


        return ConfiguracionEscudo(
            metodoDesbloqueo = metodo,
            segundosDesbloqueo = segundos,
            esquinaCandado = esquina,
            mantenerPantallaEncendida = prefs.getBoolean(CLAVE_PANTALLA_ENCENDIDA, true),
            modoSoloAudio = prefs.getBoolean(CLAVE_MODO_SOLO_AUDIO, false),
            bloquearBotonesVolumen = prefs.getBoolean(CLAVE_BLOQUEAR_VOLUMEN, false),
            desbloqueoComboVolumen = prefs.getBoolean(CLAVE_COMBO_VOLUMEN, false),
            vibrarAlDesbloquear = prefs.getBoolean(CLAVE_VIBRAR_DESBLOQUEO, true)
        )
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

    companion object {
        private const val CLAVE_METODO = "metodo_desbloqueo"
        private const val CLAVE_SEGUNDOS = "segundos_desbloqueo"
        private const val CLAVE_ESQUINA = "esquina_candado"
        private const val CLAVE_PANTALLA_ENCENDIDA = "mantener_pantalla_encendida"
        private const val CLAVE_MODO_SOLO_AUDIO = "modo_solo_audio"
        private const val CLAVE_BLOQUEAR_VOLUMEN = "bloquear_botones_volumen"
        private const val CLAVE_COMBO_VOLUMEN = "desbloqueo_combo_volumen"
        private const val CLAVE_VIBRAR_DESBLOQUEO = "vibrar_al_desbloquear"
    }
}