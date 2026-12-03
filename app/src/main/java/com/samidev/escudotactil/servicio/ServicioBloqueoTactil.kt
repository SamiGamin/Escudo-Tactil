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
import com.samidev.escudotactil.dominio.modelo.MetodoDesbloqueo
import com.samidev.escudotactil.overlay.VistaEscudoTactil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

class ServicioBloqueoTactil : Service() {

    private lateinit var gestorVentanas: WindowManager
    private lateinit var gestorNotificaciones: NotificationManager

    private val alcanceServicio = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var trabajoObservadorConfig: Job? = null

    private var vistaEscudo: VistaEscudoTactil? = null
    private var parametrosVentana: WindowManager.LayoutParams? = null

    private val repositorio
        get() = (application as AplicacionEscudo).repositorioEscudo

    override fun onCreate() {
        super.onCreate()
        gestorVentanas = getSystemService(WINDOW_SERVICE) as WindowManager
        gestorNotificaciones = getSystemService(NotificationManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val configActual = repositorio.configuracion.value
        iniciarEnPrimerPlano(configActual)
        mostrarEscudo(configActual)
        observarCambiosDeConfiguracion()

        _estaActivo.value = true
        MosaicoBloqueoTile.actualizarEstado(this)
        return START_NOT_STICKY
    }

    private fun iniciarEnPrimerPlano(config: ConfiguracionEscudo) {
        val canal = NotificationChannel(
            ID_CANAL,
            "Escudo Táctil",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mantiene activo el bloqueo de pantalla sobre otras apps"
        }
        gestorNotificaciones.createNotificationChannel(canal)

        val notificacion = construirNotificacion(config)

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

    private fun construirNotificacion(config: ConfiguracionEscudo): Notification {
        val titulo = if (config.modoSoloAudio) "Escudo activo (Solo audio)" else "Escudo táctil activo"
        val texto = when (config.metodoDesbloqueo) {
            MetodoDesbloqueo.MANTENER_CANDADO ->
                "Mantén el candado ${config.segundosDesbloqueo} s para desbloquear"
            MetodoDesbloqueo.DOS_ESQUINAS ->
                "Toca la esquina 1 y luego la opuesta (2) para desbloquear"
        }

        return NotificationCompat.Builder(this, ID_CANAL)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setSmallIcon(R.drawable.ic_tile_escudo)
            .setOngoing(true)
            .build()
    }

    private fun mostrarEscudo(config: ConfiguracionEscudo) {
        if (vistaEscudo != null) return

        val parametros = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            calcularBanderas(config.mantenerPantallaEncendida),
            PixelFormat.TRANSLUCENT
        ).apply {
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            screenBrightness = calcularBrillo(config.modoSoloAudio)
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

    private fun observarCambiosDeConfiguracion() {
        if (trabajoObservadorConfig != null) return

        trabajoObservadorConfig = alcanceServicio.launch {
            repositorio.configuracion.drop(1).collect { nuevaConfig ->
                aplicarNuevaConfiguracion(nuevaConfig)
            }
        }
    }

    private fun aplicarNuevaConfiguracion(config: ConfiguracionEscudo) {
        val vista = vistaEscudo ?: return
        val params = parametrosVentana ?: return

        vista.actualizarConfiguracion(config)

        val nuevasBanderas = calcularBanderas(config.mantenerPantallaEncendida)
        val nuevoBrillo = calcularBrillo(config.modoSoloAudio)

        if (params.flags != nuevasBanderas || params.screenBrightness != nuevoBrillo) {
            params.flags = nuevasBanderas
            params.screenBrightness = nuevoBrillo
            runCatching { gestorVentanas.updateViewLayout(vista, params) }
        }

        gestorNotificaciones.notify(ID_NOTIFICACION, construirNotificacion(config))
    }

    private fun calcularBanderas(mantenerPantallaEncendida: Boolean): Int {
        val base = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE

        return if (mantenerPantallaEncendida) {
            base or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        } else {
            base
        }
    }

    private fun calcularBrillo(modoSoloAudio: Boolean): Float {
        return if (modoSoloAudio) 0.01f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    override fun onDestroy() {
        alcanceServicio.cancel()
        vistaEscudo?.let { vista ->
            runCatching { gestorVentanas.removeView(vista) }
        }
        vistaEscudo = null
        parametrosVentana = null
        _estaActivo.value = false
        MosaicoBloqueoTile.actualizarEstado(this)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val ID_CANAL = "canal_escudo_tactil"
        private const val ID_NOTIFICACION = 1001

        private val _estaActivo = MutableStateFlow(false)
        val estaActivo: StateFlow<Boolean> = _estaActivo.asStateFlow()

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