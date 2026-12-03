package com.samidev.escudotactil.servicio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class ControladorPausaAudio(context: Context) {

    private val audioManager = context.applicationContext
        .getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var solicitudActiva: AudioFocusRequest? = null
    private var trabajoLiberacion: Job? = null

    fun pausarReproduccion(alcance: CoroutineScope) {
        liberar()

        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
            .build()

        val solicitud = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(atributos)
            .setWillPauseWhenDucked(true)
            .setOnAudioFocusChangeListener { }
            .build()

        solicitudActiva = solicitud
        audioManager.requestAudioFocus(solicitud)

        // Respaldo para reproductores que ignoran pérdida breve de foco
        val ahora = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(ahora, ahora, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(ahora, ahora, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))

        // Libera el foco poco después para no interferir cuando el adulto vuelva a reproducir
        trabajoLiberacion = alcance.launch {
            delay(1500L.milliseconds)
            abandonarFoco()
        }
    }

    fun liberar() {
        trabajoLiberacion?.cancel()
        trabajoLiberacion = null
        abandonarFoco()
    }

    private fun abandonarFoco() {
        solicitudActiva?.let { solicitud ->
            runCatching { audioManager.abandonAudioFocusRequest(solicitud) }
        }
        solicitudActiva = null
    }
}