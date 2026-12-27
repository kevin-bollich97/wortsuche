package de.bollich.wortsuche

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Zeichnet das Buchstabengitter komplett selbst per Canvas.
 * Neu gezeichnet wird nur, wenn sich die Auswahl oder die gefundenen Wörter ändern.
 */
class LetterGridView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    /** Wird beim Loslassen mit den ausgewählten Buchstaben aufgerufen; true = Wort gefunden. */
    var onWordSelected: ((String) -> Boolean)? = null

    private var puzzle: Puzzle? = null
    private var rows = 1
    private var cols = 1
    private var cell = 0f
    private var textOffsetY = 0f

    // Gefundene Markierungen: je 5 Ints (startRow, startCol, endRow, endCol, farbIndex).
    private var found = IntArray(5 * 16)
    private var foundCount = 0

    private var selecting = false
    private var selStartRow = 0
    private var selStartCol = 0
    private var selEndRow = 0
    private var selEndCol = 0

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, 600, false)
        color = context.getColor(R.color.text)
    }
    private val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val selectionColor = context.getColor(R.color.selection)
    private val markColors = intArrayOf(
        0x703B82F6, 0x7022C55E, 0x70F97316, 0x70EC4899,
        0x70A855F7, 0x7014B8A6, 0x70EAB308, 0x70EF4444,
    )

    fun setPuzzle(p: Puzzle) {
        puzzle = p
        rows = p.rows
        cols = p.cols
        requestLayout()
        foundCount = 0
        selecting = false
        updateMetrics()
        invalidate()
    }

    /** Größte quadratische Zelle, mit der rows × cols in den verfügbaren Platz passt. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val padH = paddingLeft + paddingRight
        val padV = paddingTop + paddingBottom
        val w = MeasureSpec.getSize(widthMeasureSpec) - padH
        val h = MeasureSpec.getSize(heightMeasureSpec) - padV
        val c = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            w / cols
        } else {
            min(w / cols, h / rows)
        }
        setMeasuredDimension(c * cols + padH, c * rows + padV)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = updateMetrics()

    private fun updateMetrics() {
        if (width == 0) return
        cell = (width - paddingLeft - paddingRight).toFloat() / cols
        textPaint.textSize = cell * 0.55f
        markPaint.strokeWidth = cell * 0.78f
        val fm = textPaint.fontMetrics
        textOffsetY = -(fm.ascent + fm.descent) / 2f
    }

    override fun onDraw(canvas: Canvas) {
        val p = puzzle ?: return
        for (i in 0 until foundCount) {
            val o = i * 5
            markPaint.color = markColors[found[o + 4] % markColors.size]
            drawMark(canvas, found[o], found[o + 1], found[o + 2], found[o + 3])
        }
        if (selecting) {
            markPaint.color = selectionColor
            drawMark(canvas, selStartRow, selStartCol, selEndRow, selEndCol)
        }
        val letters = p.letters
        for (r in 0 until rows) {
            val y = centerY(r) + textOffsetY
            for (c in 0 until cols) {
                canvas.drawText(letters, r * cols + c, 1, centerX(c), y, textPaint)
            }
        }
    }

    private fun drawMark(canvas: Canvas, r0: Int, c0: Int, r1: Int, c1: Int) {
        canvas.drawLine(
            centerX(c0), centerY(r0),
            centerX(c1), centerY(r1),
            markPaint,
        )
    }

    private fun centerX(col: Int) = paddingLeft + (col + 0.5f) * cell
    private fun centerY(row: Int) = paddingTop + (row + 0.5f) * cell

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (puzzle == null || cell == 0f) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // Berührungen im schmalen Rand zählen zur nächsten Zelle.
                val r = ((event.y - paddingTop) / cell).toInt().coerceIn(0, rows - 1)
                val c = ((event.x - paddingLeft) / cell).toInt().coerceIn(0, cols - 1)
                selStartRow = r; selStartCol = c
                selEndRow = r; selEndCol = c
                selecting = true
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> if (selecting && updateSelectionEnd(event.x, event.y)) invalidate()
            MotionEvent.ACTION_UP -> if (selecting) {
                selecting = false
                performClick()
                finishSelection()
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> if (selecting) {
                selecting = false
                invalidate()
            }
        }
        return true
    }

    override fun performClick(): Boolean = super.performClick()

    /** Rastet die Auswahl auf eine der 8 Richtungen ein. Gibt true zurück, wenn sich das Ende geändert hat. */
    private fun updateSelectionEnd(x: Float, y: Float): Boolean {
        val dy = (y - paddingTop) / cell - 0.5f - selStartRow
        val dx = (x - paddingLeft) / cell - 0.5f - selStartCol
        val octant = ((atan2(dy, dx) / (Math.PI / 4)).roundToInt() + 8) % 8
        val dr = PuzzleGenerator.DIR_ROW[octant]
        val dc = PuzzleGenerator.DIR_COL[octant]
        var n = max(abs(dx), abs(dy)).roundToInt()
        while (n > 0 && (selStartRow + dr * n !in 0 until rows || selStartCol + dc * n !in 0 until cols)) n--
        val er = selStartRow + dr * n
        val ec = selStartCol + dc * n
        if (er == selEndRow && ec == selEndCol) return false
        selEndRow = er
        selEndCol = ec
        return true
    }

    private fun finishSelection() {
        val p = puzzle ?: return
        val n = max(abs(selEndRow - selStartRow), abs(selEndCol - selStartCol))
        if (n == 0) return
        val dr = Integer.signum(selEndRow - selStartRow)
        val dc = Integer.signum(selEndCol - selStartCol)
        val chars = CharArray(n + 1) { p.letterAt(selStartRow + dr * it, selStartCol + dc * it) }
        if (onWordSelected?.invoke(String(chars)) == true) addMark(selStartRow, selStartCol, selEndRow, selEndCol)
    }

    private fun addMark(r0: Int, c0: Int, r1: Int, c1: Int) {
        if ((foundCount + 1) * 5 > found.size) found = found.copyOf(found.size * 2)
        val o = foundCount * 5
        found[o] = r0; found[o + 1] = c0; found[o + 2] = r1; found[o + 3] = c1
        found[o + 4] = foundCount
        foundCount++
    }
}
