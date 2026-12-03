package com.samidev.escudotactil.servicio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.samidev.escudotactil.AplicacionEscudo
import com.samidev.escudotactil.R
import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EstadoTemporizador
import com.samidev.escudotactil.dominio.modelo.MetodoDesbloqueo
import com.samidev.escudotactil.dominio.modelo.PerfilTemporizador
import com.samidev.escudotactil.overlay.VistaEscudoTactil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class ServicioBloqueoTactil : Service() {

    private lateinit var gestorVentanas: WindowManager
    private lateinit var gestorNotificaciones: NotificationManager
    private lateinit var controladorAudio: ControladorPausaAudio

    private val alcanceServicio = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var trabajoObservadorConfig: Job? = null
    private var trabajoTemporizador: Job? = null

    private var vistaEscudo: VistaEscudoTactil? = null
    private var parametrosVentana: WindowManager.LayoutParams? = null
    private var perfilTemporizadorActivo: PerfilTemporizador? = null
    private var tiempoFinalizado = false

    private val repositorio
        get() = (application as AplicacionEscudo).repositorioEscudo

    override fun onCreate() {
        super.onCreate()
        gestorVentanas = getSystemService(WINDOW_SERVICE) as WindowManager
        gestorNotificaciones = getSystemService(NotificationManager::class.java)
        controladorAudio = ControladorPausaAudio(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val configActual = repositorio.configuracion.value
        tiempoFinalizado = false

        iniciarEnPrimerPlano(configActual)
        mostrarEscudo(configActual)
        configurarTemporizador(configActual)
        observarCambiosDeConfiguracion()

        _estaActivo.value = true
        MosaicoBloqueoTile.actualizarEstado(this)
        return START_NOT_STICKY
    }

    private fun iniciarEnPrimerPlano(config: ConfiguracionEscudo) {
        val canal = NotificationChannel(
            ID_CANAL,
            getString(R.string.canal_notif_nombre),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.canal_notif_desc)
        }
        gestorNotificaciones.createNotificationChannel(canal)

        val notificacion = construirNotificacion(config, _estadoTemporizador.value)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                ID_NOTIFICACION,
                notificacion,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(ID_NOTIFICACION, notificacion)
        }
    }

    private fun construirNotificacion(
        config: ConfiguracionEscudo,
        temporizador: EstadoTemporizador
    ): Notification {
        val titulo = when {
            temporizador.finalizado -> getString(R.string.notif_titulo_finalizado)
            temporizador.textoFormateado() != null -> getString(R.string.notif_titulo_temporizador)
            config.modoSoloAudio -> getString(R.string.notif_titulo_solo_audio)
            else -> getString(R.string.notif_titulo_activo)
        }

        val texto = when {
            temporizador.finalizado ->
                getString(R.string.notif_texto_finalizado)
            config.metodoDesbloqueo == MetodoDesbloqueo.MANTENER_CANDADO ->
                getString(R.string.notif_texto_candado)
            else ->
                getString(R.string.notif_texto_esquinas)
        }

        return NotificationCompat.Builder(this, ID_CANAL)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setSmallIcon(R.drawable.ic_tile_escudo)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .build()
    }

    private fun mostrarEscudo(config: ConfiguracionEscudo) {
        if (vistaEscudo != null) return

        val parametros = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            calcularBanderas(config.mantenerPantallaEncendida, finalizado = false),
            PixelFormat.TRANSLUCENT
        ).apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            screenBrightness = calcularBrillo(config.modoSoloAudio, finalizado = false)
        }

        val vista = VistaEscudoTactil(
            context = this,
            configuracionInicial = config,
            alDesbloquear = { desbloquearPorUsuario(this) }
        )

        parametrosVentana = parametros
        vistaEscudo = vista
        gestorVentanas.addView(vista, parametros)
    }

    private fun configurarTemporizador(config: ConfiguracionEscudo) {
        if (perfilTemporizadorActivo == config.perfilTemporizador && trabajoTemporizador?.isActive == true) {
            return
        }

        trabajoTemporizador?.cancel()
        trabajoTemporizador = null
        perfilTemporizadorActivo = config.perfilTemporizador
        tiempoFinalizado = false

        val minutos = config.perfilTemporizador.minutos
        if (minutos <= 0) {
            _estadoTemporizador.value = EstadoTemporizador()
            vistaEscudo?.actualizarAtenuacion(0f, finalizado = false)
            actualizarParametrosVentana(config)
            actualizarNotificacion(config)
            return
        }

        val duracionTotalMs = minutos * 60_000L
        val instanteFinMs = SystemClock.elapsedRealtime() + duracionTotalMs
        var ultimoSegundoReportado = -1

        trabajoTemporizador = alcanceServicio.launch {
            while (isActive) {
                val restanteMs = (instanteFinMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                val segundos = ((restanteMs + 999L) / 1000L).toInt()
                val configActual = repositorio.configuracion.value

                if (segundos != ultimoSegundoReportado) {
                    ultimoSegundoReportado = segundos
                    _estadoTemporizador.value = EstadoTemporizador(
                        segundosRestantes = segundos,
                        finalizado = false
                    )
                    actualizarNotificacion(configActual)
                }

                // Atenuación progresiva durante los últimos 30 segundos
                val opacidad = if (configActual.atenuacionProgresiva && restanteMs <= DURACION_ATENUACION_MS) {
                    1f - (restanteMs.toFloat() / DURACION_ATENUACION_MS.toFloat())
                } else {
                    0f
                }
                vistaEscudo?.actualizarAtenuacion(opacidad, finalizado = false)

                if (restanteMs <= 0L) {
                    alFinalizarTemporizador(configActual)
                    break
                }

                delay(INTERVALO_ACTUALIZACION_MS.milliseconds)
            }
        }
    }

    private fun alFinalizarTemporizador(config: ConfiguracionEscudo) {
        tiempoFinalizado = true
        _estadoTemporizador.value = EstadoTemporizador(
            segundosRestantes = 0,
            finalizado = true
        )

        vistaEscudo?.actualizarAtenuacion(1f, finalizado = true)
        actualizarParametrosVentana(config)

        if (config.pausarAudioAlTerminar) {
            controladorAudio.pausarReproduccion(alcanceServicio)
        }

        actualizarNotificacion(config)
    }

    private fun observarCambiosDeConfiguracion() {
        if (trabajoObservadorConfig != null) return

        trabajoObservadorConfig = alcanceServicio.launch {
            repositorio.configuracion.drop(1).collect { nuevaConfig ->
                aplicarNuevaConfiguracion(nuevaConfig)
            }
        }
    }

    private fun aplicarNuevaConfiguracion(config: ConfiguracionEscudo) {
        vistaEscudo?.actualizarConfiguracion(config)

        if (perfilTemporizadorActivo != config.perfilTemporizador) {
            configurarTemporizador(config)
        }

        actualizarParametrosVentana(config)
        actualizarNotificacion(config)
    }

    private fun actualizarParametrosVentana(config: ConfiguracionEscudo) {
        val vista = vistaEscudo ?: return
        val params = parametrosVentana ?: return

        val nuevasBanderas = calcularBanderas(config.mantenerPantallaEncendida, tiempoFinalizado)
        val nuevoBrillo = calcularBrillo(config.modoSoloAudio, tiempoFinalizado)

        if (params.flags != nuevasBanderas || params.screenBrightness != nuevoBrillo) {
            params.flags = nuevasBanderas
            params.screenBrightness = nuevoBrillo
            runCatching { gestorVentanas.updateViewLayout(vista, params) }
        }
    }

    private fun actualizarNotificacion(config: ConfiguracionEscudo) {
        gestorNotificaciones.notify(
            ID_NOTIFICACION,
            construirNotificacion(config, _estadoTemporizador.value)
        )
    }

    private fun calcularBanderas(mantenerPantallaEncendida: Boolean, finalizado: Boolean): Int {
        val base = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE

        // Al terminar el tiempo, se retira FLAG_KEEP_SCREEN_ON para que la pantalla pueda suspenderse
        return if (mantenerPantallaEncendida && !finalizado) {
            base or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        } else {
            base
        }
    }

    private fun calcularBrillo(modoSoloAudio: Boolean, finalizado: Boolean): Float {
        return if (modoSoloAudio || finalizado) {
            0.01f
        } else {
            WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }

    override fun onDestroy() {
        trabajoTemporizador?.cancel()
        controladorAudio.liberar()
        alcanceServicio.cancel()

        vistaEscudo?.let { vista ->
            runCatching { gestorVentanas.removeView(vista) }
        }
        vistaEscudo = null
        parametrosVentana = null
        perfilTemporizadorActivo = null
        tiempoFinalizado = false

        _estadoTemporizador.value = EstadoTemporizador()
        _estaActivo.value = false
        MosaicoBloqueoTile.actualizarEstado(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val ID_CANAL = "canal_escudo_tactil"
        private const val ID_NOTIFICACION = 1001
        private const val DURACION_ATENUACION_MS = 30_000L
        private const val INTERVALO_ACTUALIZACION_MS = 200L

        private val _estaActivo = MutableStateFlow(false)
        val estaActivo: StateFlow<Boolean> = _estaActivo.asStateFlow()

        private val _estadoTemporizador = MutableStateFlow(EstadoTemporizador())
        val estadoTemporizador: StateFlow<EstadoTemporizador> = _estadoTemporizador.asStateFlow()

        fun iniciar(context: Context) {
            val intent = Intent(context, ServicioBloqueoTactil::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun detener(context: Context) {
            context.stopService(Intent(context, ServicioBloqueoTactil::class.java))
        }

        fun desbloquearPorUsuario(context: Context) {
            val app = context.applicationContext as? AplicacionEscudo
            if (app?.repositorioEscudo?.configuracion?.value?.vibrarAlDesbloquear == true) {
                ejecutarHapticaDesbloqueo(context)
            }
            detener(context)
        }

        private fun ejecutarHapticaDesbloqueo(context: Context) {
            val vibrador = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrador.hasVibrator()) return
            vibrador.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        }
    }
}