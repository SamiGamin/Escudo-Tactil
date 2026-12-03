package com.samidev.escudotactil.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import com.samidev.escudotactil.R
import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
import com.samidev.escudotactil.dominio.modelo.MetodoDesbloqueo
import kotlin.math.hypot

@SuppressLint("ViewConstructor")
class VistaEscudoTactil(
    context: Context,
    configuracionInicial: ConfiguracionEscudo,
    private val alDesbloquear: () -> Unit
) : View(context) {

    private var configuracion: ConfiguracionEscudo = configuracionInicial

    private val tiempoOcultarIndicadorMs = 2500L
    private val ventanaSegundaEsquinaMs = 2000L

    private val densidad = resources.displayMetrics.density
    private val radioBoton = 30f * densidad
    private val margenEsquina = 56f * densidad

    private var indicadorVisible = false
    private var progreso = 0f
    private var animacionCancelada = false
    private var animador: ValueAnimator? = null
    private var esperandoSegundaEsquina = false

    private var opacidadAtenuacion = 0f
    private var enFaseSoloAudio = false
    private var tiempoFinalizado = false

    private val areaArco = RectF()
    private val areaCuerpoCandado = RectF()
    private val areaArcoCandado = RectF()

    private val pinturaFondo = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pinturaFondoPasoCompletado = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val pinturaBorde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * densidad
    }
    private val pinturaProgreso = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.5f * densidad
        strokeCap = Paint.Cap.ROUND
    }
    private val pinturaIcono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * densidad
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val pinturaNumero = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 16f * densidad
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val pinturaAvisoFinal = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B0BEC5")
        textSize = 15f * densidad
        textAlign = Paint.Align.CENTER
    }

    private val ocultarIndicadorRunnable = Runnable {
        indicadorVisible = false
        esperandoSegundaEsquina = false
        invalidate()
    }

    private val cancelarSecuenciaRunnable = Runnable {
        esperandoSegundaEsquina = false
        invalidate()
        programarOcultado()
    }

    private val duracionDesbloqueoMs: Long
        get() = configuracion.segundosDesbloqueo * 1000L

    init {
        aplicarPaleta(configuracion.modoSigiloso)
    }

    private fun aplicarPaleta(sigiloso: Boolean) {
        if (sigiloso) {
            pinturaFondo.color = Color.parseColor("#8012161E")
            pinturaFondoPasoCompletado.color = Color.parseColor("#2694A3B8")
            pinturaBorde.color = Color.parseColor("#4D94A3B8")
            pinturaProgreso.color = Color.parseColor("#94A3B8")
            pinturaIcono.color = Color.parseColor("#CBD5E1")
            pinturaNumero.color = Color.parseColor("#CBD5E1")
        } else {
            pinturaFondo.color = Color.parseColor("#B30B0F17")
            pinturaFondoPasoCompletado.color = Color.parseColor("#3300E5FF")
            pinturaBorde.color = Color.parseColor("#4D00E5FF")
            pinturaProgreso.color = Color.parseColor("#00E5FF")
            pinturaIcono.color = Color.WHITE
            pinturaNumero.color = Color.WHITE
        }
    }

    fun actualizarConfiguracion(nuevaConfiguracion: ConfiguracionEscudo) {
        configuracion = nuevaConfiguracion
        aplicarPaleta(nuevaConfiguracion.modoSigiloso)
        cancelarDesbloqueo()
        cancelarSecuenciaEsquinas()
        invalidate()
    }

    fun actualizarAtenuacion(
        opacidad: Float,
        soloAudioPorTemporizador: Boolean,
        finalizado: Boolean
    ) {
        val nuevaOpacidad = opacidad.coerceIn(0f, 1f)
        if (
            nuevaOpacidad == opacidadAtenuacion &&
            soloAudioPorTemporizador == enFaseSoloAudio &&
            finalizado == tiempoFinalizado
        ) return

        opacidadAtenuacion = nuevaOpacidad
        enFaseSoloAudio = soloAudioPorTemporizador
        tiempoFinalizado = finalizado
        invalidate()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.pointerCount > 1) {
            cancelarDesbloqueo()
            cancelarSecuenciaEsquinas()
            if (!configuracion.modoSigiloso) {
                mostrarIndicadorTemporal()
            } else {
                ocultarIndicadorInmediato()
            }
            return true
        }

        when (configuracion.metodoDesbloqueo) {
            MetodoDesbloqueo.MANTENER_CANDADO -> manejarModoMantener(event)
            MetodoDesbloqueo.DOS_ESQUINAS -> manejarModoDosEsquinas(event)
        }
        return true
    }

    private fun manejarModoMantener(event: MotionEvent) {
        val (cx, cy) = coordenadasDe(configuracion.esquinaCandado)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val enEsquina = estaDentroDe(event.x, event.y, cx, cy)
                if (enEsquina) {
                    mostrarIndicadorTemporal()
                    iniciarDesbloqueo()
                } else if (!configuracion.modoSigiloso) {
                    mostrarIndicadorTemporal()
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (animador?.isRunning == true && !estaDentroDe(event.x, event.y, cx, cy)) {
                    cancelarDesbloqueo()
                    if (configuracion.modoSigiloso) ocultarIndicadorInmediato() else programarOcultado()
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                cancelarDesbloqueo()
                if (configuracion.modoSigiloso) ocultarIndicadorInmediato() else programarOcultado()
            }
        }
    }

    private fun manejarModoDosEsquinas(event: MotionEvent) {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return

        val (cx1, cy1) = coordenadasDe(configuracion.esquinaCandado)
        val (cx2, cy2) = coordenadasDe(configuracion.esquinaCandado.opuesta())

        if (!esperandoSegundaEsquina) {
            if (estaDentroDe(event.x, event.y, cx1, cy1)) {
                iniciarVentanaSegundaEsquina()
            } else if (!configuracion.modoSigiloso) {
                mostrarIndicadorTemporal()
            }
        } else {
            when {
                estaDentroDe(event.x, event.y, cx2, cy2) -> {
                    cancelarSecuenciaEsquinas()
                    alDesbloquear()
                }

                estaDentroDe(event.x, event.y, cx1, cy1) -> {
                    iniciarVentanaSegundaEsquina()
                }

                else -> {
                    cancelarSecuenciaEsquinas()
                    if (configuracion.modoSigiloso) ocultarIndicadorInmediato() else mostrarIndicadorTemporal()
                }
            }
        }
    }

    private fun iniciarVentanaSegundaEsquina() {
        removeCallbacks(ocultarIndicadorRunnable)
        removeCallbacks(cancelarSecuenciaRunnable)
        indicadorVisible = true
        esperandoSegundaEsquina = true
        invalidate()
        postDelayed(cancelarSecuenciaRunnable, ventanaSegundaEsquinaMs)
    }

    private fun cancelarSecuenciaEsquinas() {
        removeCallbacks(cancelarSecuenciaRunnable)
        esperandoSegundaEsquina = false
    }

    private fun ocultarIndicadorInmediato() {
        removeCallbacks(ocultarIndicadorRunnable)
        if (indicadorVisible) {
            indicadorVisible = false
            invalidate()
        }
    }

    private fun coordenadasDe(esquina: EsquinaCandado): Pair<Float, Float> {
        val x = when (esquina) {
            EsquinaCandado.SUPERIOR_DERECHA,
            EsquinaCandado.INFERIOR_DERECHA -> width - margenEsquina
            EsquinaCandado.SUPERIOR_IZQUIERDA,
            EsquinaCandado.INFERIOR_IZQUIERDA -> margenEsquina
        }
        val y = when (esquina) {
            EsquinaCandado.SUPERIOR_DERECHA,
            EsquinaCandado.SUPERIOR_IZQUIERDA -> margenEsquina
            EsquinaCandado.INFERIOR_DERECHA,
            EsquinaCandado.INFERIOR_IZQUIERDA -> height - margenEsquina
        }
        return x to y
    }

    private fun estaDentroDe(x: Float, y: Float, cx: Float, cy: Float): Boolean {
        return hypot(x - cx, y - cy) <= radioBoton * 1.4f
    }

    private fun mostrarIndicadorTemporal() {
        removeCallbacks(ocultarIndicadorRunnable)
        indicadorVisible = true
        invalidate()
        programarOcultado()
    }

    private fun programarOcultado() {
        removeCallbacks(ocultarIndicadorRunnable)
        if (animador?.isRunning != true && !esperandoSegundaEsquina) {
            postDelayed(ocultarIndicadorRunnable, tiempoOcultarIndicadorMs)
        }
    }

    private fun iniciarDesbloqueo() {
        cancelarDesbloqueo()
        removeCallbacks(ocultarIndicadorRunnable)
        animacionCancelada = false

        animador = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = duracionDesbloqueoMs
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                progreso = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationCancel(animation: Animator) {
                    animacionCancelada = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (!animacionCancelada && progreso >= 1f) {
                        alDesbloquear()
                    }
                }
            })
            start()
        }
    }

    private fun cancelarDesbloqueo() {
        animador?.cancel()
        animador = null
        progreso = 0f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        when {
            configuracion.modoSoloAudio || enFaseSoloAudio || tiempoFinalizado -> {
                canvas.drawColor(Color.BLACK)
            }
            else -> {
                if (configuracion.filtroCalma) {
                    canvas.drawColor(COLOR_FILTRO_CALMA)
                }
                if (opacidadAtenuacion > 0f) {
                    val alfa = (opacidadAtenuacion * 255f).toInt().coerceIn(0, 255)
                    canvas.drawColor(Color.argb(alfa, 0, 0, 0))
                }
            }
        }

        if (!indicadorVisible) return

        if (tiempoFinalizado) {
            canvas.drawText(
                context.getString(R.string.overlay_tiempo_terminado),
                width / 2f,
                height / 2f,
                pinturaAvisoFinal
            )
        }

        val (cx1, cy1) = coordenadasDe(configuracion.esquinaCandado)

        when (configuracion.metodoDesbloqueo) {
            MetodoDesbloqueo.MANTENER_CANDADO -> {
                canvas.drawCircle(cx1, cy1, radioBoton, pinturaFondo)
                canvas.drawCircle(cx1, cy1, radioBoton, pinturaBorde)

                if (progreso > 0f) {
                    areaArco.set(cx1 - radioBoton, cy1 - radioBoton, cx1 + radioBoton, cy1 + radioBoton)
                    canvas.drawArc(areaArco, -90f, progreso * 360f, false, pinturaProgreso)
                }
                dibujarCandado(canvas, cx1, cy1)
            }

            MetodoDesbloqueo.DOS_ESQUINAS -> {
                canvas.drawCircle(
                    cx1,
                    cy1,
                    radioBoton,
                    if (esperandoSegundaEsquina) pinturaFondoPasoCompletado else pinturaFondo
                )
                canvas.drawCircle(
                    cx1,
                    cy1,
                    radioBoton,
                    if (esperandoSegundaEsquina) pinturaProgreso else pinturaBorde
                )
                dibujarNumeroCentrado(canvas, "1", cx1, cy1)

                if (esperandoSegundaEsquina) {
                    val (cx2, cy2) = coordenadasDe(configuracion.esquinaCandado.opuesta())
                    canvas.drawCircle(cx2, cy2, radioBoton, pinturaFondo)
                    canvas.drawCircle(cx2, cy2, radioBoton, pinturaProgreso)
                    dibujarNumeroCentrado(canvas, "2", cx2, cy2)
                }
            }
        }
    }

    private fun dibujarCandado(canvas: Canvas, cx: Float, cy: Float) {
        val anchoCandado = 9f * densidad
        val altoCandado = 7f * densidad
        areaCuerpoCandado.set(
            cx - anchoCandado,
            cy - 1f * densidad,
            cx + anchoCandado,
            cy + altoCandado + 3f * densidad
        )
        canvas.drawRoundRect(areaCuerpoCandado, 2.5f * densidad, 2.5f * densidad, pinturaIcono)

        val radioArco = 5.5f * densidad
        areaArcoCandado.set(
            cx - radioArco,
            cy - 11f * densidad,
            cx + radioArco,
            cy + 2f * densidad
        )
        canvas.drawArc(areaArcoCandado, 180f, 180f, false, pinturaIcono)
    }

    private fun dibujarNumeroCentrado(canvas: Canvas, texto: String, cx: Float, cy: Float) {
        val desplazamientoY = (pinturaNumero.descent() + pinturaNumero.ascent()) / 2f
        canvas.drawText(texto, cx, cy - desplazamientoY, pinturaNumero)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(ocultarIndicadorRunnable)
        removeCallbacks(cancelarSecuenciaRunnable)
        animador?.cancel()
    }

    companion object {
        // Velo ámbar cálido sutil (~14 % opacidad) para reducir contraste y luz azul
        private val COLOR_FILTRO_CALMA = Color.parseColor("#24E6A23C")
    }
}