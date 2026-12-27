package de.bollich.wortsuche

import kotlin.math.max
import kotlin.random.Random

/** Ein im Gitter versteckt platziertes Wort. */
class PlacedWord(val word: String, val row: Int, val col: Int, val dRow: Int, val dCol: Int)

/** Ein fertiges Rätsel: Buchstaben zeilenweise in [letters], plus die versteckten Wörter. */
class Puzzle(val rows: Int, val cols: Int, val letters: CharArray, val words: List<PlacedWord>) {
    fun letterAt(row: Int, col: Int): Char = letters[row * cols + col]
}

object PuzzleGenerator {
    /** Die 8 Richtungen im Uhrzeigersinn ab "rechts" (Index passt zu 45°-Schritten). */
    val DIR_ROW = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)
    val DIR_COL = intArrayOf(1, 1, 0, -1, -1, -1, 0, 1)

    private const val EMPTY = '\u0000'
    private const val MIN_LENGTH = 3
    private const val ATTEMPTS_PER_WORD = 200

    /** Füllbuchstaben grob nach deutscher Buchstabenhäufigkeit gewichtet, inkl. Umlauten und ß. */
    private const val FILLER =
        "EEEEEEENNNNNIIIIISSSSRRRRAAAAATTTTDDDHHHUUULLLCCGGMMOOBBWWFFKKZZPVÄÖÜßJY"

    /**
     * Großschreibung Zeichen für Zeichen, damit ß erhalten bleibt
     * (String.uppercase() würde daraus "SS" machen).
     */
    fun normalize(word: String): String {
        val trimmed = word.trim()
        val chars = CharArray(trimmed.length) { trimmed[it].uppercaseChar() }
        return String(chars)
    }

    fun generate(candidates: List<String>, rows: Int, cols: Int, wordCount: Int, random: Random): Puzzle {
        val grid = CharArray(rows * cols) { EMPTY }
        val placed = ArrayList<PlacedWord>(wordCount)
        val pool = candidates.asSequence()
            .map(::normalize)
            .filter { it.length in MIN_LENGTH..max(rows, cols) && it.all(Char::isLetter) }
            .distinct()
            .toList()
            .shuffled(random)

        for (word in pool) {
            if (placed.size == wordCount) break
            // Wörter, die in einem anderen stecken (ARZT in ZAHNARZT), wären mehrdeutig.
            if (placed.any { it.word.contains(word) || word.contains(it.word) }) continue
            tryPlace(grid, rows, cols, word, random)?.let(placed::add)
        }

        for (i in grid.indices) {
            if (grid[i] == EMPTY) grid[i] = FILLER[random.nextInt(FILLER.length)]
        }
        placed.sortBy { it.word }
        return Puzzle(rows, cols, grid, placed)
    }

    private fun tryPlace(grid: CharArray, rows: Int, cols: Int, word: String, random: Random): PlacedWord? {
        val last = word.length - 1
        repeat(ATTEMPTS_PER_WORD) {
            val dir = random.nextInt(8)
            val dr = DIR_ROW[dir]
            val dc = DIR_COL[dir]
            val row = random.nextInt(rows)
            val col = random.nextInt(cols)
            val endRow = row + dr * last
            val endCol = col + dc * last
            if (endRow !in 0 until rows || endCol !in 0 until cols) return@repeat

            var fits = true
            for (i in word.indices) {
                val existing = grid[(row + dr * i) * cols + col + dc * i]
                if (existing != EMPTY && existing != word[i]) {
                    fits = false
                    break
                }
            }
            if (!fits) return@repeat

            for (i in word.indices) grid[(row + dr * i) * cols + col + dc * i] = word[i]
            return PlacedWord(word, row, col, dr, dc)
        }
        return null
    }
}
