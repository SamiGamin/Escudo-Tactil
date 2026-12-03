package com.samidev.escudotactil.ui.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.samidev.escudotactil.datos.RepositorioEscudo
import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
import com.samidev.escudotactil.dominio.modelo.EstadoPermisos
import com.samidev.escudotactil.servicio.ServicioBloqueoTactil
import com.samidev.escudotactil.ui.estado.EstadoUiEscudo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class EscudoViewModel(
    private val repositorio: RepositorioEscudo
) : ViewModel() {

    private val _permisos = MutableStateFlow(EstadoPermisos())

    val estadoUi: StateFlow<EstadoUiEscudo> = combine(
        ServicioBloqueoTactil.estaActivo,
        repositorio.configuracion,
        _permisos
    ) { activo, configuracion, permisos ->
        EstadoUiEscudo(
            escudoActivo = activo,
            configuracion = configuracion,
            permisos = permisos
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EstadoUiEscudo()
    )

    fun refrescarPermisos(context: Context) {
        val tieneOverlay = Settings.canDrawOverlays(context)
        val tieneNotif = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val sinRestricciones = powerManager.isIgnoringBatteryOptimizations(context.packageName)

        _permisos.value = EstadoPermisos(
            tieneOverlay = tieneOverlay,
            tieneNotificaciones = tieneNotif,
            bateriaSinRestricciones = sinRestricciones
        )
    }

    fun alternarEscudo(context: Context) {
        if (estadoUi.value.escudoActivo) {
            ServicioBloqueoTactil.detener(context)
        } else if (estadoUi.value.permisos.listoParaActivar) {
            ServicioBloqueoTactil.iniciar(context)
        }
    }

    fun cambiarSegundosDesbloqueo(segundos: Int) {
        repositorio.actualizarSegundos(segundos)
    }

    fun cambiarEsquinaCandado(esquina: EsquinaCandado) {
        repositorio.actualizarEsquina(esquina)
    }

    fun cambiarPantallaEncendida(activa: Boolean) {
        repositorio.actualizarPantallaEncendida(activa)
    }

    companion object {
        fun crearFactory(repositorio: RepositorioEscudo): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EscudoViewModel(repositorio) as T
                }
            }
        }
    }
}