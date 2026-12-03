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
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

class ControladorPausaAudio(context: Context) {

    private val audioManager = context.applicationContext
        .getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var solicitudActiva: AudioFocusRequest? = null
    private var trabajoLiberacion: Job? = null

    private var volumenOriginal: Int? = null
    private var volumenBaseFade: Int? = null

    fun aplicarTopeVolumen(porcentajeMaximo: Int) {
        if (porcentajeMaximo <= 0) return

        val actual = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maximo = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (maximo <= 0) return

        val tope = ((maximo * porcentajeMaximo) / 100f).roundToInt().coerceIn(1, maximo)
        if (actual > tope) {
            if (volumenOriginal == null) {
                volumenOriginal = actual
            }
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, tope, 0)
            }
        }
    }

    fun aplicarDesvanecimiento(progreso: Float) {
        val actual = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (volumenOriginal == null) {
            volumenOriginal = actual
        }
        if (volumenBaseFade == null) {
            volumenBaseFade = actual
        }

        val base = volumenBaseFade ?: return
        val factor = (1f - progreso.coerceIn(0f, 1f))
        val objetivo = (base * factor).roundToInt().coerceAtLeast(0)

        if (actual != objetivo) {
            runCatching {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, objetivo, 0)
            }
        }
    }

    fun reiniciarFade() {
        volumenBaseFade = null
    }

    fun restaurarVolumenOriginal() {
        val previo = volumenOriginal ?: return
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, previo, 0)
        }
        volumenOriginal = null
        volumenBaseFade = null
    }

    fun pausarReproduccion(alcance: CoroutineScope) {
        liberarFoco()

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

        val ahora = SystemClock.uptimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(ahora, ahora, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(ahora, ahora, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PAUSE, 0))

        trabajoLiberacion = alcance.launch {
            delay(1500L.milliseconds)
            abandonarFoco()
        }
    }

    fun liberar() {
        restaurarVolumenOriginal()
        liberarFoco()
    }

    private fun liberarFoco() {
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