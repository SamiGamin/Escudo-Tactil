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
import com.samidev.escudotactil.dominio.modelo.ConfiguracionEscudo
import com.samidev.escudotactil.dominio.modelo.EsquinaCandado
import kotlin.math.hypot
import androidx.core.graphics.toColorInt

@SuppressLint("ViewConstructor")
class VistaEscudoTactil(
    context: Context,
    configuracionInicial: ConfiguracionEscudo,
    private val alDesbloquear: () -> Unit
) : View(context) {

    private var configuracion: ConfiguracionEscudo = configuracionInicial

    private val tiempoOcultarIndicadorMs = 2500L
    private val densidad = resources.displayMetrics.density
    private val radioBoton = 30f * densidad
    private val margenEsquina = 56f * densidad

    private var indicadorVisible = false
    private var progreso = 0f
    private var animacionCancelada = false
    private var animador: ValueAnimator? = null


    private val areaArco = RectF()
    private val areaCuerpoCandado = RectF()
    private val areaArcoCandado = RectF()

    private val pinturaFondo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#B30B0F17".toColorInt()
        style = Paint.Style.FILL
    }

    private val pinturaBorde = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#4D00E5FF".toColorInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f * densidad
    }

    private val pinturaProgreso = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#00E5FF".toColorInt()
        style = Paint.Style.STROKE
        strokeWidth = 4.5f * densidad
        strokeCap = Paint.Cap.ROUND
    }

    private val pinturaIcono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * densidad
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val ocultarIndicadorRunnable = Runnable {
        indicadorVisible = false
        invalidate()
    }

    private val duracionDesbloqueoMs: Long
        get() = configuracion.segundosDesbloqueo * 1000L

    // Se recalculan con el ancho/alto actual para soportar rotación vertical/horizontal
    private val centroX: Float
        get() = when (configuracion.esquinaCandado) {
            EsquinaCandado.SUPERIOR_DERECHA,
            EsquinaCandado.INFERIOR_DERECHA -> width - margenEsquina
            EsquinaCandado.SUPERIOR_IZQUIERDA,
            EsquinaCandado.INFERIOR_IZQUIERDA -> margenEsquina
        }

    private val centroY: Float
        get() = when (configuracion.esquinaCandado) {
            EsquinaCandado.SUPERIOR_DERECHA,
            EsquinaCandado.SUPERIOR_IZQUIERDA -> margenEsquina
            EsquinaCandado.INFERIOR_DERECHA,
            EsquinaCandado.INFERIOR_IZQUIERDA -> height - margenEsquina
        }

    fun actualizarConfiguracion(nuevaConfiguracion: ConfiguracionEscudo) {
        configuracion = nuevaConfiguracion
        cancelarDesbloqueo()
        invalidate()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        // Si hay más de un dedo en pantalla, bloquea el gesto y reinicia el progreso
        if (event.pointerCount > 1) {
            cancelarDesbloqueo()
            mostrarIndicadorTemporal()
            return true
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                mostrarIndicadorTemporal()
                if (estaDentroDelBoton(event.x, event.y)) {
                    iniciarDesbloqueo()
                }
            }

            MotionEvent.ACTION_MOVE -> {
                // Si arrastra el dedo fuera del candado, se cancela
                if (animador?.isRunning == true && !estaDentroDelBoton(event.x, event.y)) {
                    cancelarDesbloqueo()
                    programarOcultado()
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                cancelarDesbloqueo()
                programarOcultado()
            }
        }

        // Siempre true: consume el evento para que nada llegue a la app de abajo
        return true
    }

    private fun estaDentroDelBoton(x: Float, y: Float): Boolean {
        return hypot(x - centroX, y - centroY) <= radioBoton * 1.4f
    }

    private fun mostrarIndicadorTemporal() {
        removeCallbacks(ocultarIndicadorRunnable)
        indicadorVisible = true
        invalidate()
        programarOcultado()
    }

    private fun programarOcultado() {
        removeCallbacks(ocultarIndicadorRunnable)
        if (animador?.isRunning != true) {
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
        if (!indicadorVisible) return

        val cx = centroX
        val cy = centroY

        // Círculo base y borde neón tenue
        canvas.drawCircle(cx, cy, radioBoton, pinturaFondo)
        canvas.drawCircle(cx, cy, radioBoton, pinturaBorde)

        // Arco de progreso alrededor del candado
        if (progreso > 0f) {
            areaArco.set(cx - radioBoton, cy - radioBoton, cx + radioBoton, cy + radioBoton)
            canvas.drawArc(areaArco, -90f, progreso * 360f, false, pinturaProgreso)
        }

        // Cuerpo del candado
        val anchoCandado = 9f * densidad
        val altoCandado = 7f * densidad
        areaCuerpoCandado.set(
            cx - anchoCandado,
            cy - 1f * densidad,
            cx + anchoCandado,
            cy + altoCandado + 3f * densidad
        )
        canvas.drawRoundRect(areaCuerpoCandado, 2.5f * densidad, 2.5f * densidad, pinturaIcono)

        // Arco superior del candado
        val radioArco = 5.5f * densidad
        areaArcoCandado.set(
            cx - radioArco,
            cy - 11f * densidad,
            cx + radioArco,
            cy + 2f * densidad
        )
        canvas.drawArc(areaArcoCandado, 180f, 180f, false, pinturaIcono)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        removeCallbacks(ocultarIndicadorRunnable)
        animador?.cancel()
    }
}