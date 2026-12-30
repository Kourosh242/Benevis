package io.github.kourosh242.benevis

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The voice as handwriting: a broad-nib stroke held at 60 degrees, written from right
 * to left like Persian. Louder speech swings wider and presses harder; the rhombic dot
 * at the left end is the pen.
 */
class InkStrokeView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val history = LevelHistory(POINTS)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.accent)
        style = Paint.Style.FILL_AND_STROKE
        strokeWidth = 0.5f * resources.displayMetrics.density
    }
    private val pen = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.wood) }
    private val path = Path()

    fun push(level: Float) {
        history.push(level)
        invalidate()
    }

    fun clear() {
        history.clear()
        invalidate()
    }

    /** Writes a fixed example stroke once, for screens without a live microphone. */
    fun showSample() {
        history.clear()
        ValueAnimator.ofInt(0, POINTS).apply {
            duration = 900
            addUpdateListener {
                val upTo = it.animatedValue as Int
                while (history.total < upTo) {
                    val i = history.total
                    val swell = sin(i * 0.23)
                    push((swell * swell * if (i % 3 == 0) 0.55 else 0.35).toFloat())
                }
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val dp = resources.displayMetrics.density
        val left = 8 * dp
        val step = (width - 2 * left) / (POINTS - 1)
        val mid = height / 2f
        val swing = height * 0.4f

        fun y(age: Int): Float = mid + sqrt(history[age]) * swing * sin((history.total - age) * 0.8f)
        fun nib(age: Int): Float = dp * (0.8f + sqrt(history[age]) * 4f)

        for (age in 0 until POINTS - 1) {
            var px = left + age * step
            var py = y(age)
            var pw = nib(age)
            for (j in 1..SMOOTH) {
                val t = j / SMOOTH.toFloat()
                val ease = ((1 - cos(PI * t)) / 2).toFloat()
                val x = left + (age + t) * step
                val cy = y(age) + (y(age + 1) - y(age)) * ease
                val w = nib(age) + (nib(age + 1) - nib(age)) * t
                path.rewind()
                path.moveTo(px + pw * NIB_X, py - pw * NIB_Y)
                path.lineTo(x + w * NIB_X, cy - w * NIB_Y)
                path.lineTo(x - w * NIB_X, cy + w * NIB_Y)
                path.lineTo(px - pw * NIB_X, py + pw * NIB_Y)
                path.close()
                canvas.drawPath(path, ink)
                px = x
                py = cy
                pw = w
            }
        }

        val r = 5 * dp
        val tip = y(0)
        path.rewind()
        path.moveTo(left, tip - r)
        path.lineTo(left + r, tip)
        path.lineTo(left, tip + r)
        path.lineTo(left - r, tip)
        path.close()
        canvas.drawPath(path, pen)
    }

    private companion object {
        const val POINTS = 40
        const val SMOOTH = 4
        const val NIB_X = 0.25f // half of the nib's width, at 60 degrees
        const val NIB_Y = 0.433f
    }
}
