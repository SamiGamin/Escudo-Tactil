package com.samidev.escudotactil.servicio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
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
    private var transicionSoloAudioActiva: Boolean? = null

    private var enFaseSoloAudio = false
    private var tiempoFinalizado = false
    private var inicioSesionMs = 0L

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
        if (inicioSesionMs == 0L) {
            inicioSesionMs = SystemClock.elapsedRealtime()
        }
        enFaseSoloAudio = false
        tiempoFinalizado = false

        controladorAudio.aplicarTopeVolumen(configActual.limiteVolumen.porcentajeMaximo)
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
        val textoTiempo = temporizador.textoFormateado()
        val titulo = when {
            temporizador.finalizado -> getString(R.string.notif_titulo_finalizado)
            temporizador.enFaseSoloAudio && textoTiempo != null ->
                getString(R.string.notif_titulo_solo_audio_fase, textoTiempo)
            textoTiempo != null -> getString(R.string.notif_titulo_temporizador, textoTiempo)
            config.modoSoloAudio -> getString(R.string.notif_titulo_solo_audio)
            else -> getString(R.string.notif_titulo_activo)
        }

        val texto = when {
            temporizador.finalizado -> getString(R.string.notif_texto_finalizado)
            temporizador.enFaseSoloAudio -> getString(R.string.notif_texto_solo_audio_fase)
            config.metodoDesbloqueo == MetodoDesbloqueo.MANTENER_CANDADO ->
                getString(R.string.notif_texto_candado, config.segundosDesbloqueo)
            else -> getString(R.string.notif_texto_esquinas)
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
            screenBrightness = calcularBrillo(config, soloAudioFase = false, finalizado = false)
            screenOrientation = calcularOrientacion(config.bloquearOrientacionHorizontal)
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
        if (
            perfilTemporizadorActivo == config.perfilTemporizador &&
            transicionSoloAudioActiva == config.transicionSoloAudio &&
            trabajoTemporizador?.isActive == true
        ) {
            return
        }

        trabajoTemporizador?.cancel()
        trabajoTemporizador = null
        controladorAudio.reiniciarFade()

        perfilTemporizadorActivo = config.perfilTemporizador
        transicionSoloAudioActiva = config.transicionSoloAudio
        enFaseSoloAudio = false
        tiempoFinalizado = false

        val minutos = config.perfilTemporizador.minutos
        if (minutos <= 0) {
            _estadoTemporizador.value = EstadoTemporizador()
            vistaEscudo?.actualizarAtenuacion(0f, soloAudioPorTemporizador = false, finalizado = false)
            actualizarParametrosVentana(config)
            actualizarNotificacion(config)
            return
        }

        val duracionFaseVideoMs = minutos * 60_000L
        val finFaseVideoMs = SystemClock.elapsedRealtime() + duracionFaseVideoMs
        val tieneFaseSoloAudio = config.transicionSoloAudio
        val finTotalMs = if (tieneFaseSoloAudio) {
            finFaseVideoMs + DURACION_FASE_SOLO_AUDIO_MS
        } else {
            finFaseVideoMs
        }

        var ultimoSegundoReportado = -1
        var ultimaFaseReportada = false

        trabajoTemporizador = alcanceServicio.launch {
            while (isActive) {
                val ahoraMs = SystemClock.elapsedRealtime()
                val configActual = repositorio.configuracion.value

                if (!tieneFaseSoloAudio || ahoraMs < finFaseVideoMs) {
                    // Fase 1: Video activo
                    val restanteVideoMs = (finFaseVideoMs - ahoraMs).coerceAtLeast(0L)
                    val segundos = ((restanteVideoMs + 999L) / 1000L).toInt()

                    if (segundos != ultimoSegundoReportado || ultimaFaseReportada) {
                        ultimoSegundoReportado = segundos
                        ultimaFaseReportada = false
                        _estadoTemporizador.value = EstadoTemporizador(
                            segundosRestantes = segundos,
                            enFaseSoloAudio = false,
                            finalizado = false
                        )
                        actualizarNotificacion(configActual)
                    }

                    val progresoFinal = if (restanteVideoMs <= DURACION_ATENUACION_MS) {
                        1f - (restanteVideoMs.toFloat() / DURACION_ATENUACION_MS.toFloat())
                    } else {
                        0f
                    }

                    val opacidad = if (configActual.atenuacionProgresiva) progresoFinal else 0f
                    vistaEscudo?.actualizarAtenuacion(
                        opacidad = opacidad,
                        soloAudioPorTemporizador = false,
                        finalizado = false
                    )

                    // Si no hay fase solo audio, el fade-out ocurre en los últimos 30 s de la Fase 1
                    if (!tieneFaseSoloAudio && configActual.desvanecerAudioAlTerminar && progresoFinal > 0f) {
                        controladorAudio.aplicarDesvanecimiento(progresoFinal)
                    }

                    if (!tieneFaseSoloAudio && restanteVideoMs <= 0L) {
                        alFinalizarTemporizador(configActual)
                        break
                    }
                } else {
                    // Fase 2: Solo audio (pantalla OLED negra, audio activo 3 min antes de pausar)
                    if (!enFaseSoloAudio) {
                        enFaseSoloAudio = true
                        vistaEscudo?.actualizarAtenuacion(
                            opacidad = 1f,
                            soloAudioPorTemporizador = true,
                            finalizado = false
                        )
                        actualizarParametrosVentana(configActual)
                    }

                    val restanteAudioMs = (finTotalMs - ahoraMs).coerceAtLeast(0L)
                    val segundos = ((restanteAudioMs + 999L) / 1000L).toInt()

                    if (segundos != ultimoSegundoReportado || !ultimaFaseReportada) {
                        ultimoSegundoReportado = segundos
                        ultimaFaseReportada = true
                        _estadoTemporizador.value = EstadoTemporizador(
                            segundosRestantes = segundos,
                            enFaseSoloAudio = true,
                            finalizado = false
                        )
                        actualizarNotificacion(configActual)
                    }

                    if (configActual.desvanecerAudioAlTerminar && restanteAudioMs <= DURACION_ATENUACION_MS) {
                        val progresoFade = 1f - (restanteAudioMs.toFloat() / DURACION_ATENUACION_MS.toFloat())
                        controladorAudio.aplicarDesvanecimiento(progresoFade)
                    }

                    if (restanteAudioMs <= 0L) {
                        alFinalizarTemporizador(configActual)
                        break
                    }
                }

                delay(INTERVALO_ACTUALIZACION_MS.milliseconds)
            }
        }
    }

    private fun alFinalizarTemporizador(config: ConfiguracionEscudo) {
        enFaseSoloAudio = false
        tiempoFinalizado = true
        _estadoTemporizador.value = EstadoTemporizador(
            segundosRestantes = 0,
            enFaseSoloAudio = false,
            finalizado = true
        )

        vistaEscudo?.actualizarAtenuacion(
            opacidad = 1f,
            soloAudioPorTemporizador = false,
            finalizado = true
        )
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
        controladorAudio.aplicarTopeVolumen(config.limiteVolumen.porcentajeMaximo)

        if (
            perfilTemporizadorActivo != config.perfilTemporizador ||
            transicionSoloAudioActiva != config.transicionSoloAudio
        ) {
            configurarTemporizador(config)
        }

        actualizarParametrosVentana(config)
        actualizarNotificacion(config)
    }

    private fun actualizarParametrosVentana(config: ConfiguracionEscudo) {
        val vista = vistaEscudo ?: return
        val params = parametrosVentana ?: return

        val nuevasBanderas = calcularBanderas(config.mantenerPantallaEncendida, tiempoFinalizado)
        val nuevoBrillo = calcularBrillo(config, enFaseSoloAudio, tiempoFinalizado)
        val nuevaOrientacion = calcularOrientacion(config.bloquearOrientacionHorizontal)

        if (
            params.flags != nuevasBanderas ||
            params.screenBrightness != nuevoBrillo ||
            params.screenOrientation != nuevaOrientacion
        ) {
            params.flags = nuevasBanderas
            params.screenBrightness = nuevoBrillo
            params.screenOrientation = nuevaOrientacion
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

        return if (mantenerPantallaEncendida && !finalizado) {
            base or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        } else {
            base
        }
    }

    private fun calcularBrillo(
        config: ConfiguracionEscudo,
        soloAudioFase: Boolean,
        finalizado: Boolean
    ): Float {
        return when {
            config.modoSoloAudio || soloAudioFase || finalizado -> 0.01f
            config.filtroCalma -> BRILLO_FILTRO_CALMA
            else -> WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }

    private fun calcularOrientacion(bloquearHorizontal: Boolean): Int {
        return if (bloquearHorizontal) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    override fun onDestroy() {
        if (inicioSesionMs > 0L) {
            val segundosTranscurridos = ((SystemClock.elapsedRealtime() - inicioSesionMs) / 1000L).toInt()
            repositorio.registrarSegundosUso(segundosTranscurridos)
            inicioSesionMs = 0L
        }

        trabajoTemporizador?.cancel()
        controladorAudio.liberar()
        alcanceServicio.cancel()

        vistaEscudo?.let { vista ->
            runCatching { gestorVentanas.removeView(vista) }
        }
        vistaEscudo = null
        parametrosVentana = null
        perfilTemporizadorActivo = null
        transicionSoloAudioActiva = null
        enFaseSoloAudio = false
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
        private const val DURACION_FASE_SOLO_AUDIO_MS = 3 * 60_000L
        private const val INTERVALO_ACTUALIZACION_MS = 200L
        private const val BRILLO_FILTRO_CALMA = 0.30f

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