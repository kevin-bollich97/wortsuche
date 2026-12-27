package de.bollich.wortsuche

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/**
 * Zeigt die gesuchten Wörter zentriert in umbrechenden Zeilen an.
 * Gefundene Wörter werden durchgestrichen und ausgegraut. Eine einzige View statt vieler TextViews.
 */
class WordListView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var words: List<String> = emptyList()
    private var found = BooleanArray(0)
    private var xs = FloatArray(0)
    private var ys = FloatArray(0)

    private val maxTextSize = resources.cappedSp(17f)
    private val minTextSize = 11f * resources.displayMetrics.density
    /** Die Liste darf höchstens diesen Anteil der Bildschirmhöhe belegen, damit das Gitter groß bleibt. */
    val maxHeight = resources.displayMetrics.heightPixels * 0.22f

    private val openPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.text)
    }
    private val foundPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG).apply {
        color = context.getColor(R.color.muted)
    }
    private var gap = 0f
    private var lineHeight = 0f

    fun setWords(list: List<String>) {
        words = list
        found = BooleanArray(list.size)
        xs = FloatArray(list.size)
        ys = FloatArray(list.size)
        requestLayout()
        invalidate()
    }

    fun markFound(index: Int) {
        found[index] = true
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val available = (width - paddingLeft - paddingRight).toFloat()
        // Bei sehr großer Schrift schrittweise verkleinern, bis die Liste in ihr Höhenbudget passt.
        var size = maxTextSize
        var lines: Int
        while (true) {
            applyTextSize(size)
            lines = layoutWords(available)
            if (lines * lineHeight <= maxHeight || size <= minTextSize) break
            size = maxOf(size * 0.92f, minTextSize)
        }
        val height = (lines * lineHeight).toInt() + paddingTop + paddingBottom
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    private fun applyTextSize(size: Float) {
        openPaint.textSize = size
        foundPaint.textSize = size
        gap = size * 1.2f
        lineHeight = openPaint.fontSpacing * 1.25f
    }

    /** Verteilt die Wörter auf Zeilen und zentriert jede Zeile. Gibt die Zeilenanzahl zurück. */
    private fun layoutWords(available: Float): Int {
        if (words.isEmpty()) return 0
        val baseline = paddingTop - openPaint.fontMetrics.ascent + (lineHeight - openPaint.fontSpacing) / 2f
        var line = 0
        var lineStart = 0
        var lineWidth = 0f
        for (i in words.indices) {
            val w = openPaint.measureText(words[i])
            val needed = if (i == lineStart) w else lineWidth + gap + w
            if (needed > available && i > lineStart) {
                centerLine(lineStart, i, lineWidth, available)
                line++
                lineStart = i
                lineWidth = w
            } else {
                lineWidth = needed
            }
            ys[i] = baseline + line * lineHeight
        }
        centerLine(lineStart, words.size, lineWidth, available)
        return line + 1
    }

    private fun centerLine(from: Int, to: Int, lineWidth: Float, available: Float) {
        var x = paddingLeft + (available - lineWidth) / 2f
        for (i in from until to) {
            xs[i] = x
            x += openPaint.measureText(words[i]) + gap
        }
    }

    override fun onDraw(canvas: Canvas) {
        for (i in words.indices) {
            canvas.drawText(words[i], xs[i], ys[i], if (found[i]) foundPaint else openPaint)
        }
    }
}
