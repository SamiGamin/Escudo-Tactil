package com.samidev.escudotactil.ui.viewmodel

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.samidev.escudotactil.dominio.datos.EstadoActualizacion
import com.samidev.escudotactil.dominio.datos.RepositorioEscudo
import com.samidev.escudotactil.dominio.datos.VerificadorActualizaciones

import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
import com.samidev.escudotactil.dominio.modelo.EstadoPermisos
import com.samidev.escudotactil.dominio.modelo.LimiteVolumen
import com.samidev.escudotactil.dominio.modelo.MetodoDesbloqueo
import com.samidev.escudotactil.dominio.modelo.PerfilTemporizador
import com.samidev.escudotactil.servicio.ServicioAccesibilidadEscudo
import com.samidev.escudotactil.servicio.ServicioBloqueoTactil
import com.samidev.escudotactil.ui.estado.EstadoUiEscudo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EscudoViewModel(
    private val repositorio: RepositorioEscudo
) : ViewModel() {

    private val _permisos = MutableStateFlow(EstadoPermisos())

    private val estadoBase = combine(
        ServicioBloqueoTactil.estaActivo,
        repositorio.configuracion,
        _permisos,
        ServicioAccesibilidadEscudo.estaConectado,
        ServicioBloqueoTactil.estadoTemporizador
    ) { activo, configuracion, permisos, accesibilidadConectada, temporizador ->
        EstadoUiEscudo(
            escudoActivo = activo,
            configuracion = configuracion,
            permisos = permisos.copy(
                tieneAccesibilidad = permisos.tieneAccesibilidad || accesibilidadConectada
            ),
            temporizador = temporizador
        )
    }

    val estadoUi: StateFlow<EstadoUiEscudo> = combine(
        estadoBase,
        repositorio.minutosUsoHoy
    ) { base, minutosHoy ->
        base.copy(minutosUsoHoy = minutosHoy)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EstadoUiEscudo()
    )

    fun refrescarPermisos(context: Context) {
        val tieneOverlay = Settings.canDrawOverlays(context)
        val tieneNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val sinRestricciones = powerManager.isIgnoringBatteryOptimizations(context.packageName)
        val tieneAccesibilidad = verificarAccesibilidad(context)

        _permisos.value = EstadoPermisos(
            tieneOverlay = tieneOverlay,
            tieneNotificaciones = tieneNotif,
            bateriaSinRestricciones = sinRestricciones,
            tieneAccesibilidad = tieneAccesibilidad
        )
    }
    private val _estadoActualizacion = MutableStateFlow<EstadoActualizacion>(EstadoActualizacion.Inactivo)
    val estadoActualizacion: StateFlow<EstadoActualizacion> = _estadoActualizacion.asStateFlow()

    fun buscarActualizaciones() {
        if (_estadoActualizacion.value is EstadoActualizacion.Verificando) return
        viewModelScope.launch {
            _estadoActualizacion.value = EstadoActualizacion.Verificando
            _estadoActualizacion.value = VerificadorActualizaciones.verificar()
        }

    }
    fun descargarEInstalarActualizacion(context: Context) {
        val estadoActual = _estadoActualizacion.value as? EstadoActualizacion.Disponible ?: return
        val appContext = context.applicationContext

        viewModelScope.launch {
            _estadoActualizacion.value = EstadoActualizacion.Descargando(estadoActual.version, 0f)

            val archivo = VerificadorActualizaciones.descargarApk(
                context = appContext,
                version = estadoActual.version,
                urlDescarga = estadoActual.urlDescarga,
                alProgresar = { progreso ->
                    _estadoActualizacion.value = EstadoActualizacion.Descargando(
                        version = estadoActual.version,
                        progreso = progreso
                    )
                }
            )

            if (archivo != null) {
                _estadoActualizacion.value = EstadoActualizacion.ListaParaInstalar(
                    version = estadoActual.version,
                    archivoApk = archivo
                )
                VerificadorActualizaciones.instalarApk(appContext, archivo)
            } else {
                _estadoActualizacion.value = EstadoActualizacion.Error
            }
        }
    }


    private fun verificarAccesibilidad(context: Context): Boolean {
        if (ServicioAccesibilidadEscudo.estaConectado.value) return true
        val habilitados = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val componente = ComponentName(context, ServicioAccesibilidadEscudo::class.java)
        return habilitados.split(':').any { entrada ->
            entrada.equals(componente.flattenToString(), ignoreCase = true) ||
                    entrada.equals(componente.flattenToShortString(), ignoreCase = true)
        }
    }

    fun alternarEscudo(context: Context) {
        if (estadoUi.value.escudoActivo) {
            ServicioBloqueoTactil.detener(context)
        } else if (estadoUi.value.permisos.listoParaActivar) {
            ServicioBloqueoTactil.iniciar(context)
        }
    }

    fun cambiarMetodoDesbloqueo(metodo: MetodoDesbloqueo) = repositorio.actualizarMetodoDesbloqueo(metodo)
    fun cambiarSegundosDesbloqueo(segundos: Int) = repositorio.actualizarSegundos(segundos)
    fun cambiarEsquinaCandado(esquina: EsquinaCandado) = repositorio.actualizarEsquina(esquina)
    fun cambiarPantallaEncendida(activa: Boolean) = repositorio.actualizarPantallaEncendida(activa)
    fun cambiarModoSoloAudio(activo: Boolean) = repositorio.actualizarModoSoloAudio(activo)
    fun cambiarBloquearVolumen(activo: Boolean) = repositorio.actualizarBloquearVolumen(activo)
    fun cambiarComboVolumen(activo: Boolean) = repositorio.actualizarComboVolumen(activo)
    fun cambiarVibracion(activa: Boolean) = repositorio.actualizarVibracion(activa)
    fun cambiarTemporizador(perfil: PerfilTemporizador) = repositorio.actualizarTemporizador(perfil)
    fun cambiarAtenuacionProgresiva(activa: Boolean) = repositorio.actualizarAtenuacionProgresiva(activa)
    fun cambiarPausarAudio(activo: Boolean) = repositorio.actualizarPausarAudio(activo)
    fun cambiarModoSigiloso(activo: Boolean) = repositorio.actualizarModoSigiloso(activo)
    fun cambiarFiltroCalma(activo: Boolean) = repositorio.actualizarFiltroCalma(activo)
    fun cambiarBloquearOrientacion(activo: Boolean) = repositorio.actualizarBloquearOrientacion(activo)
    fun cambiarTransicionSoloAudio(activa: Boolean) = repositorio.actualizarTransicionSoloAudio(activa)
    fun cambiarDesvanecerAudio(activo: Boolean) = repositorio.actualizarDesvanecerAudio(activo)
    fun cambiarLimiteVolumen(limite: LimiteVolumen) = repositorio.actualizarLimiteVolumen(limite)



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