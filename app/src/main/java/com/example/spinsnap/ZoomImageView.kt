package com.example.spinsnap

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.appcompat.widget.AppCompatImageView

class ZoomImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    companion object {
        private const val MAX_ZOOM = 5f
        private const val DOUBLE_TAP_ZOOM = 2.5f
    }

    private val zoomMatrix = Matrix()
    private val matrixValues = FloatArray(9)
    private val tmpRect = RectF()
    private var baseScale = 1f
    private var ready = false

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val current = currentScale()
                val target = (current * detector.scaleFactor)
                    .coerceIn(baseScale, baseScale * MAX_ZOOM)
                val factor = target / current
                zoomMatrix.postScale(factor, factor, detector.focusX, detector.focusY)
                applyMatrix()
                return true
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float
            ): Boolean {
                if (!scaleDetector.isInProgress && currentScale() > baseScale * 1.01f) {
                    zoomMatrix.postTranslate(-distanceX, -distanceY)
                    applyMatrix()
                }
                return true
            }

            override fun onDoubleTap(e: MotionEvent): Boolean {
                val current = currentScale()
                if (current > baseScale * 1.01f) {
                    fitToView()
                } else {
                    val factor = baseScale * DOUBLE_TAP_ZOOM / current
                    zoomMatrix.postScale(factor, factor, e.x, e.y)
                    applyMatrix()
                }
                return true
            }
        }
    )

    init {
        scaleType = ScaleType.MATRIX
        ready = true
    }

    override fun setImageDrawable(drawable: Drawable?) {
        super.setImageDrawable(drawable)
        if (ready) fitToView()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (ready) fitToView()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)
        return true
    }

    private fun currentScale(): Float {
        zoomMatrix.getValues(matrixValues)
        return matrixValues[Matrix.MSCALE_X]
    }

    /** Menampilkan seluruh gambar di tengah layar (tanpa zoom). */
    private fun fitToView() {
        val d = drawable ?: return
        val dw = d.intrinsicWidth.toFloat()
        val dh = d.intrinsicHeight.toFloat()
        if (dw <= 0f || dh <= 0f || width == 0 || height == 0) return

        baseScale = minOf(width / dw, height / dh)
        zoomMatrix.reset()
        zoomMatrix.postScale(baseScale, baseScale)
        zoomMatrix.postTranslate(
            (width - dw * baseScale) / 2f,
            (height - dh * baseScale) / 2f
        )
        imageMatrix = zoomMatrix
    }

    private fun applyMatrix() {
        fixTranslation()
        imageMatrix = zoomMatrix
    }

    /** Menjaga gambar tidak bergeser keluar dari layar. */
    private fun fixTranslation() {
        val d = drawable ?: return
        tmpRect.set(0f, 0f, d.intrinsicWidth.toFloat(), d.intrinsicHeight.toFloat())
        zoomMatrix.mapRect(tmpRect)

        var dx = 0f
        var dy = 0f

        if (tmpRect.width() <= width) {
            dx = (width - tmpRect.width()) / 2f - tmpRect.left
        } else if (tmpRect.left > 0f) {
            dx = -tmpRect.left
        } else if (tmpRect.right < width) {
            dx = width - tmpRect.right
        }

        if (tmpRect.height() <= height) {
            dy = (height - tmpRect.height()) / 2f - tmpRect.top
        } else if (tmpRect.top > 0f) {
            dy = -tmpRect.top
        } else if (tmpRect.bottom < height) {
            dy = height - tmpRect.bottom
        }

        zoomMatrix.postTranslate(dx, dy)
    }
}