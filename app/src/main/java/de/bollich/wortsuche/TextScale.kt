package de.bollich.wortsuche

import android.content.res.Resources
import android.util.TypedValue
import android.widget.TextView
import kotlin.math.min

/**
 * Texte folgen der System-Schriftgröße, aber höchstens bis [MAX_FONT_SCALE].
 * Sonst verdrängen Überschrift und Wortliste bei sehr großer Schrift das Gitter –
 * und dessen Buchstaben wachsen ohnehin mit dem verfügbaren Platz.
 */
private const val MAX_FONT_SCALE = 1.5f

fun Resources.cappedSp(sp: Float): Float = min(
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, displayMetrics),
    sp * MAX_FONT_SCALE * displayMetrics.density,
)

fun TextView.setCappedTextSize(sp: Float) =
    setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.cappedSp(sp))

/** Einzeiliger Text, der bei Platzmangel bis [minDp] schrumpft statt umzubrechen. */
fun TextView.setAutoShrinkTextSize(maxSp: Float, minDp: Float) {
    val max = resources.cappedSp(maxSp)
    val min = min(minDp * resources.displayMetrics.density, max)
    setTextSize(TypedValue.COMPLEX_UNIT_PX, max)
    setAutoSizeTextTypeUniformWithConfiguration(min.toInt(), max.toInt(), 1, TypedValue.COMPLEX_UNIT_PX)
}
