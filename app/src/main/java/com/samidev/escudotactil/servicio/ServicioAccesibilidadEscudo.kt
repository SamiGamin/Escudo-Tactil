package com.samidev.escudotactil.servicio

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.samidev.escudotactil.AplicacionEscudo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ServicioAccesibilidadEscudo : AccessibilityService() {

    private val manejador = Handler(Looper.getMainLooper())

    private var volArribaPresionado = false
    private var volAbajoPresionado = false
    private var comboProgramado = false

    private val desbloqueoComboRunnable = Runnable {
        comboProgramado = false
        volArribaPresionado = false
        volAbajoPresionado = false
        if (ServicioBloqueoTactil.estaActivo.value) {
            ServicioBloqueoTactil.desbloquearPorUsuario(this)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        _estaConectado.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No se inspecciona contenido de otras apps
    }

    override fun onInterrupt() {
        cancelarCombo()
    }

    override fun onKeyEvent(event: KeyEvent?): Boolean {
        if (event == null || !ServicioBloqueoTactil.estaActivo.value) {
            cancelarCombo()
            return super.onKeyEvent(event)
        }

        val esTeclaVolumen = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN

        if (!esTeclaVolumen) {
            return super.onKeyEvent(event)
        }

        val config = (application as AplicacionEscudo).repositorioEscudo.configuracion.value
        if (!config.bloquearBotonesVolumen && !config.desbloqueoComboVolumen) {
            cancelarCombo()
            return super.onKeyEvent(event)
        }

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) volArribaPresionado = true
                if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) volAbajoPresionado = true

                if (config.desbloqueoComboVolumen && volArribaPresionado && volAbajoPresionado && !comboProgramado) {
                    comboProgramado = true
                    manejador.postDelayed(desbloqueoComboRunnable, DURACION_COMBO_MS)
                }
            }

            KeyEvent.ACTION_UP -> {
                if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) volArribaPresionado = false
                if (event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) volAbajoPresionado = false
                cancelarCombo()
            }
        }

        return config.bloquearBotonesVolumen || comboProgramado
    }

    private fun cancelarCombo() {
        if (comboProgramado) {
            manejador.removeCallbacks(desbloqueoComboRunnable)
            comboProgramado = false
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cancelarCombo()
        _estaConectado.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cancelarCombo()
        _estaConectado.value = false
        super.onDestroy()
    }

    companion object {
        private const val DURACION_COMBO_MS = 1500L

        private val _estaConectado = MutableStateFlow(false)
        val estaConectado: StateFlow<Boolean> = _estaConectado.asStateFlow()
    }
}