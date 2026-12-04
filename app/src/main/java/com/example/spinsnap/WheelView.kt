package com.example.spinsnap

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import kotlin.random.Random

class WheelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    companion object {
        private val SEGMENT_COLORS = intArrayOf(
            0xFFD9CBF5.toInt(),
            0xFFC8E8D2.toInt(),
            0xFFE9DEFA.toInt(),
            0xFFFBE3DA.toInt(),
            0xFFB7E1C4.toInt(),
            0xFFCDBBF0.toInt()
        )

        fun colorFor(index: Int): Int = SEGMENT_COLORS[index % SEGMENT_COLORS.size]
    }

    var isSpinning = false
        private set

    private var options: List<String> = emptyList()
    private val density = resources.displayMetrics.density

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f * density
        color = ContextCompat.getColor(context, R.color.purple_primary)
    }

    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
        color = ContextCompat.getColor(context, R.color.white)
    }

    private val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.white)
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.purple_primary)
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_primary)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private val rect = RectF()

    fun setOptions(list: List<String>) {
        options = list
        invalidate()
    }

    /**
     * Memutar roda sampai segmen [index] berhenti di bawah penunjuk (posisi atas).
     * [onEnd] dipanggil setelah roda berhenti.
     */
    fun spinTo(index: Int, onEnd: () -> Unit) {
        if (isSpinning || options.size < 2 || index !in options.indices) return

        val sweep = 360f / options.size
        // Berhenti sedikit di luar tengah segmen supaya terasa natural, tetap di dalam segmen
        val jitter = (Random.nextFloat() - 0.5f) * sweep * 0.6f
        val desired = (360f - index * sweep) % 360f + jitter

        val current = rotation
        val currentNorm = ((current % 360f) + 360f) % 360f
        var delta = desired - currentNorm
        while (delta < 360f * 4) delta += 360f

        isSpinning = true
        animate()
            .rotation(current + delta)
            .setDuration(4500L)
            .setInterpolator(DecelerateInterpolator(1.6f))
            .withEndAction {
                rotation = rotation % 360f
                isSpinning = false
                onEnd()
            }
            .start()
    }

    override fun onDetachedFromWindow() {
        animate().cancel()
        isSpinning = false
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        val size = if (w > 0 && h > 0) minOf(w, h) else maxOf(w, h)
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val cx = width / 2f
        val cy = height / 2f
        val radius = minOf(width, height) / 2f - borderPaint.strokeWidth
        rect.set(cx - radius, cy - radius, cx + radius, cy + radius)

        if (options.isEmpty()) {
            arcPaint.color = colorFor(0)
            canvas.drawCircle(cx, cy, radius, arcPaint)
            textPaint.textSize = radius * 0.1f
            canvas.drawText(context.getString(R.string.wheel_empty), cx, cy + radius * 0.4f, textPaint)
        } else {
            val sweep = 360f / options.size
            textPaint.textSize = minOf(radius * 0.11f, 16f * density)

            options.forEachIndexed { index, label ->
                arcPaint.color = colorFor(index)
                canvas.drawArc(rect, -90f - sweep / 2f + index * sweep, sweep, true, arcPaint)

                if (options.size > 1) {
                    canvas.save()
                    canvas.rotate(index * sweep - sweep / 2f, cx, cy)
                    canvas.drawLine(cx, cy, cx, cy - radius, dividerPaint)
                    canvas.restore()
                }

                canvas.save()
                canvas.rotate(index * sweep, cx, cy)
                canvas.drawText(shortLabel(label), cx, cy - radius * 0.62f, textPaint)
                canvas.restore()
            }
        }

        canvas.drawCircle(cx, cy, radius, borderPaint)
        canvas.drawCircle(cx, cy, radius * 0.13f, centerPaint)
        canvas.drawCircle(cx, cy, radius * 0.06f, dotPaint)
    }

    private fun shortLabel(text: String): String {
        return if (text.length > 9) text.take(8) + "…" else text
    }
}