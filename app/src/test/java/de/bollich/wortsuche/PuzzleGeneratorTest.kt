package de.bollich.wortsuche

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PuzzleGeneratorTest {

    private val words = listOf(
        "Hund", "Katze", "Löwe", "Bär", "Käfer", "Elefant", "Giraffe", "Fuchs",
        "Soße", "Spieß", "Kröte", "Pinguin", "Arzt", "Zahnarzt", "Schnecke",
    )

    @Test
    fun normalizeKeepsEszett() {
        assertEquals("SOßE", PuzzleGenerator.normalize(" Soße "))
        assertEquals("BÄR", PuzzleGenerator.normalize("bär"))
    }

    @Test
    fun placedWordsCanBeReadFromGrid() {
        repeat(200) { seed ->
            val puzzle = PuzzleGenerator.generate(words, 12, 9, 8, Random(seed))
            assertEquals(8, puzzle.words.size)
            for (w in puzzle.words) {
                val read = buildString {
                    for (i in w.word.indices) append(puzzle.letterAt(w.row + w.dRow * i, w.col + w.dCol * i))
                }
                assertEquals(w.word, read)
            }
        }
    }

    @Test
    fun rectangularGridHasRightShape() {
        val puzzle = PuzzleGenerator.generate(words, 12, 9, 8, Random(5))
        assertEquals(12, puzzle.rows)
        assertEquals(9, puzzle.cols)
        assertEquals(108, puzzle.letters.size)
    }

    @Test
    fun gridIsCompletelyFilled() {
        val puzzle = PuzzleGenerator.generate(words, 12, 9, 8, Random(1))
        assertTrue(puzzle.letters.all { it.isLetter() })
    }

    @Test
    fun nestedWordsAreNotBothUsed() {
        repeat(200) { seed ->
            val chosen = PuzzleGenerator.generate(words, 12, 9, 8, Random(seed)).words.map { it.word }
            assertFalse("ARZT" in chosen && "ZAHNARZT" in chosen)
        }
    }

    @Test
    fun tooLongWordsAreSkipped() {
        val puzzle = PuzzleGenerator.generate(listOf("Eichhörnchen", "Hund"), 10, 7, 8, Random(3))
        assertEquals(listOf("HUND"), puzzle.words.map { it.word })
    }
}
