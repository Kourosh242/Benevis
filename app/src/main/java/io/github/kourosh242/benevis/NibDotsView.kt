package io.github.kourosh242.benevis

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View

/** Three rhombic dots written one after another, right to left, while text is produced. */
class NibDotsView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.getColor(R.color.accent) }
    private val path = Path()

    override fun onDraw(canvas: Canvas) {
        val r = 4 * resources.displayMetrics.density
        val active = (SystemClock.uptimeMillis() / STEP_MS % 3).toInt()
        for (i in 0..2) {
            val x = width / 2f + (1 - i) * r * 3
            val y = height / 2f
            path.rewind()
            path.moveTo(x, y - r)
            path.lineTo(x + r, y)
            path.lineTo(x, y + r)
            path.lineTo(x - r, y)
            path.close()
            paint.alpha = if (i == active) 255 else 70
            canvas.drawPath(path, paint)
        }
        if (isShown) postInvalidateDelayed(STEP_MS)
    }

    private companion object {
        const val STEP_MS = 280L
    }
}
