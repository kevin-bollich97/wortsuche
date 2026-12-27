package de.bollich.wortsuche

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Kurzes, sparsames Feuerwerk (~2 s): wenige Explosionen mit fester Partikelzahl.
 * Positionen werden direkt aus der Zeit berechnet (keine Simulation, keine Allokation pro Frame).
 * Nach Ablauf wird nicht mehr neu gezeichnet. Bei deaktivierten System-Animationen passiert nichts.
 */
class FireworksView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val count = BURSTS * PARTICLES_PER_BURST

    private val startX = FloatArray(count)
    private val startY = FloatArray(count)
    private val velX = FloatArray(count)
    private val velY = FloatArray(count)
    private val delay = FloatArray(count)
    private val colors = IntArray(count)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val radius = 3f * density
    private val gravity = 260f * density
    private var startTime = 0L
    private var running = false
    /** start() kam, bevor die View ihre Größe kannte (Pop-up war gerade erst sichtbar geworden). */
    private var pendingStart = false

    fun start() {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        if (width == 0 || height == 0) {
            pendingStart = true
            return
        }
        val random = Random.Default
        val firstColor = random.nextInt(PALETTE.size)
        for (b in 0 until BURSTS) {
            // Explosionen im oberen Bereich verteilen, zeitlich leicht versetzt.
            val cx = width * (0.2f + 0.6f * random.nextFloat())
            val cy = height * (0.15f + 0.35f * random.nextFloat())
            val color = PALETTE[(firstColor + b * 2) % PALETTE.size] // jede Explosion andersfarbig
            for (p in 0 until PARTICLES_PER_BURST) {
                val i = b * PARTICLES_PER_BURST + p
                val angle = (p.toFloat() / PARTICLES_PER_BURST) * 2f * Math.PI.toFloat() + random.nextFloat() * 0.2f
                val speed = (90f + 80f * random.nextFloat()) * density
                startX[i] = cx
                startY[i] = cy
                velX[i] = cos(angle) * speed
                velY[i] = sin(angle) * speed
                delay[i] = b * BURST_GAP_S
                colors[i] = if (p % 4 == 0) 0xFFFFFFFF.toInt() else color
            }
        }
        startTime = SystemClock.uptimeMillis()
        running = true
        postInvalidateOnAnimation()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (pendingStart && w > 0 && h > 0) {
            pendingStart = false
            start()
        }
    }

    fun stop() {
        pendingStart = false
        running = false
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (!running) return
        val t = (SystemClock.uptimeMillis() - startTime) / 1000f
        if (t > DURATION_S) {
            running = false
            return
        }
        for (i in 0 until count) {
            val age = t - delay[i]
            if (age < 0f || age > LIFE_S) continue
            val x = startX[i] + velX[i] * age
            val y = startY[i] + velY[i] * age + 0.5f * gravity * age * age
            paint.color = colors[i]
            paint.alpha = ((1f - age / LIFE_S) * 255).toInt()
            canvas.drawCircle(x, y, radius, paint)
        }
        postInvalidateOnAnimation()
    }

    private companion object {
        const val BURSTS = 3
        const val PARTICLES_PER_BURST = 60
        const val BURST_GAP_S = 0.35f
        const val LIFE_S = 1.2f
        const val DURATION_S = (BURSTS - 1) * BURST_GAP_S + LIFE_S
        val PALETTE = intArrayOf(
            0xFF3D6BE0.toInt(), 0xFF22C55E.toInt(), 0xFFF97316.toInt(),
            0xFFEC4899.toInt(), 0xFFA855F7.toInt(), 0xFFEAB308.toInt(),
        )
    }
}
