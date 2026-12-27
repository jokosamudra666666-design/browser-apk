package com.madify.browser

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import java.util.Calendar
import kotlin.math.sin

/**
 * Kawah Hidup: Gunung api di beranda Madify.
 * Lavanya membesar saat memori naik, dan langitnya mengikuti jam.
 */
class KawahHidupView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var memoryRatio: Float = 0.25f
        set(value) {
            field = value.coerceIn(0.05f, 1.0f)
            invalidate()
        }

    private var pulsePhase = 0f
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mountainPath = Path()
    private val lavaPath = Path()

    private val animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
        duration = 3200L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            pulsePhase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Sky gradient based on hour of day
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val (skyTop, skyBottom) = when (hour) {
            in 5..8 -> Color.parseColor("#1F2544") to Color.parseColor("#F99417")   // Subuh / Pagi
            in 9..15 -> Color.parseColor("#1D4ED8") to Color.parseColor("#93C5FD")  // Siang
            in 16..18 -> Color.parseColor("#3B1D5E") to Color.parseColor("#FB7185") // Senja
            else -> Color.parseColor("#070B19") to Color.parseColor("#1E1B4B")      // Malam
        }

        paint.shader = LinearGradient(0f, 0f, 0f, h, skyTop, skyBottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // 2. Lava glow behind crater (scales with memoryRatio)
        val pulse = 1f + 0.08f * sin(pulsePhase)
        val glowRadius = (w * (0.18f + 0.30f * memoryRatio)) * pulse
        val craterX = w * 0.5f
        val craterY = h * 0.52f

        paint.shader = RadialGradient(
            craterX, craterY, glowRadius.coerceAtLeast(10f),
            intArrayOf(
                Color.argb((180 + (75 * memoryRatio)).toInt().coerceAtMost(255), 255, 110, 20),
                Color.argb(90, 255, 60, 0),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(craterX, craterY, glowRadius, paint)
        paint.shader = null

        // 3. Volcano silhouette
        mountainPath.reset()
        mountainPath.moveTo(0f, h)
        mountainPath.lineTo(w * 0.12f, h * 0.90f)
        mountainPath.lineTo(w * 0.38f, craterY)
        mountainPath.lineTo(w * 0.45f, craterY + h * 0.03f)
        mountainPath.lineTo(w * 0.55f, craterY + h * 0.03f)
        mountainPath.lineTo(w * 0.62f, craterY)
        mountainPath.lineTo(w * 0.88f, h * 0.90f)
        mountainPath.lineTo(w, h)
        mountainPath.close()

        paint.color = Color.parseColor("#181218")
        canvas.drawPath(mountainPath, paint)

        // 4. Active lava rim & flow
        lavaPath.reset()
        val lavaDepth = h * (0.04f + 0.14f * memoryRatio) * pulse
        lavaPath.moveTo(w * 0.43f, craterY)
        lavaPath.lineTo(w * 0.57f, craterY)
        lavaPath.lineTo(w * 0.52f, craterY + lavaDepth)
        lavaPath.lineTo(w * 0.48f, craterY + lavaDepth * 0.85f)
        lavaPath.close()

        paint.color = Color.parseColor("#FF5722")
        canvas.drawPath(lavaPath, paint)
    }
}
