package com.kiperku.app.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import com.google.android.material.color.MaterialColors

/**
 * Grafik garis sederhana (tanpa library) untuk tren nilai antar-pertandingan.
 * Sumbu Y mulai dari 0; sumbu X = urutan pertandingan (terlama -> terbaru).
 */
class TrendChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var values: List<Float> = emptyList()
    private var labels: List<String> = emptyList()
    private var formatter: (Float) -> String = { it.toString() }

    private val density = resources.displayMetrics.density

    private fun dp(value: Float) = value * density
    private fun sp(value: Float) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)

    private val primary = MaterialColors.getColor(context, com.google.android.material.R.attr.colorPrimary, Color.GREEN)
    private val outline = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOutline, Color.GRAY)
    private val onSurfaceVariant =
        MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurfaceVariant, Color.DKGRAY)
    private val surface = MaterialColors.getColor(context, com.google.android.material.R.attr.colorSurface, Color.WHITE)

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primary
        style = Paint.Style.STROKE
        strokeWidth = dp(2.5f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val pointFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; style = Paint.Style.FILL }
    private val pointHole = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surface; style = Paint.Style.FILL }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = outline
        alpha = 90
        style = Paint.Style.STROKE
        strokeWidth = dp(1f)
    }
    private val axisText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = onSurfaceVariant
        textSize = sp(11f)
    }
    private val valueText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = primary
        textSize = sp(12f)
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    private val path = Path()

    /** [labels] (mis. tanggal) opsional; bila ukurannya sama dengan [values], label pertama & terakhir ditampilkan. */
    fun setData(values: List<Float>, labels: List<String>, formatter: (Float) -> String) {
        this.values = values
        this.labels = labels
        this.formatter = formatter
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return

        val left = dp(48f)
        val right = width - dp(20f)
        val top = dp(24f)
        val bottom = height - dp(28f)
        if (right <= left || bottom <= top) return

        val maxValue = (values.maxOrNull() ?: 0f).coerceAtLeast(1f) * 1.1f

        fun yOf(v: Float) = bottom - (v / maxValue) * (bottom - top)
        fun xOf(index: Int) =
            if (values.size == 1) (left + right) / 2f else left + index * (right - left) / (values.size - 1)

        // Garis bantu horizontal + label sumbu Y (0, 50%, 100% dari rentang)
        axisText.textAlign = Paint.Align.RIGHT
        for (fraction in listOf(0f, 0.5f, 1f)) {
            val v = maxValue * fraction
            val y = yOf(v)
            canvas.drawLine(left, y, right, y, gridPaint)
            canvas.drawText(formatter(v), left - dp(6f), y + dp(4f), axisText)
        }

        // Garis tren
        path.reset()
        values.forEachIndexed { i, v ->
            if (i == 0) path.moveTo(xOf(i), yOf(v)) else path.lineTo(xOf(i), yOf(v))
        }
        if (values.size > 1) canvas.drawPath(path, linePaint)

        // Titik data
        values.forEachIndexed { i, v ->
            canvas.drawCircle(xOf(i), yOf(v), dp(4.5f), pointFill)
            canvas.drawCircle(xOf(i), yOf(v), dp(2f), pointHole)
        }

        // Nilai pada titik terakhir
        val lastIndex = values.lastIndex
        val lastY = yOf(values[lastIndex]) - dp(10f)
        canvas.drawText(formatter(values[lastIndex]), xOf(lastIndex).coerceIn(left + dp(16f), right), lastY, valueText)

        // Label sumbu X: pertama (kiri) dan terakhir (kanan)
        if (labels.size == values.size) {
            val baseline = height - dp(8f)
            if (values.size == 1) {
                axisText.textAlign = Paint.Align.CENTER
                canvas.drawText(labels[0], (left + right) / 2f, baseline, axisText)
            } else {
                axisText.textAlign = Paint.Align.LEFT
                canvas.drawText(labels.first(), left, baseline, axisText)
                axisText.textAlign = Paint.Align.RIGHT
                canvas.drawText(labels.last(), right, baseline, axisText)
            }
        }
    }
}
