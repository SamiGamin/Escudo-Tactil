package com.samidev.escudotactil.datos

import android.content.Context
import androidx.core.content.edit
import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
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
        val segundos = prefs.getInt(CLAVE_SEGUNDOS, 3).coerceIn(2, 5)
        val nombreEsquina = prefs.getString(CLAVE_ESQUINA, EsquinaCandado.SUPERIOR_DERECHA.name)
        val esquina = runCatching { EsquinaCandado.valueOf(nombreEsquina.orEmpty()) }
            .getOrDefault(EsquinaCandado.SUPERIOR_DERECHA)
        val pantallaEncendida = prefs.getBoolean(CLAVE_PANTALLA_ENCENDIDA, true)

        return ConfiguracionEscudo(
            segundosDesbloqueo = segundos,
            esquinaCandado = esquina,
            mantenerPantallaEncendida = pantallaEncendida
        )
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

    companion object {
        private const val CLAVE_SEGUNDOS = "segundos_desbloqueo"
        private const val CLAVE_ESQUINA = "esquina_candado"
        private const val CLAVE_PANTALLA_ENCENDIDA = "mantener_pantalla_encendida"
    }
}