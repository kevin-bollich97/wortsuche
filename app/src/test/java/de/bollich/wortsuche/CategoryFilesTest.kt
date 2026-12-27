package de.bollich.wortsuche

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

/** Prüft alle Kategorie-Dateien in assets/themen auf gültigen Inhalt. */
class CategoryFilesTest {

    private val files = File("src/main/assets/themen").listFiles { f -> f.extension == "txt" }.orEmpty().toList()

    @Test
    fun manyCategoriesExist() {
        assertTrue("nur ${files.size} Kategorien", files.size >= 50)
    }

    @Test
    fun everyFileIsValid() {
        for (file in files) {
            val lines = file.readLines(Charsets.UTF_8)
            assertTrue("${file.name}: erste Zeile muss '# Titel' sein", lines.first().startsWith("# "))
            val words = lines.drop(1).filter { it.isNotBlank() }
            assertTrue("${file.name}: nur ${words.size} Wörter", words.size >= 30)
            assertEquals("${file.name}: doppelte Wörter", words.size, words.toSet().size)
            for (w in words) {
                assertTrue("${file.name}: '$w' muss 3–10 Buchstaben haben", w.length in 3..10 && w.all(Char::isLetter))
            }
        }
    }

    @Test
    fun everyCategoryFillsAPuzzle() {
        for (file in files) {
            val words = file.readLines(Charsets.UTF_8).drop(1).filter { it.isNotBlank() }
            // Kleinstes Gitter (große Schrift) und normales Gitter mit den jeweiligen Wortanzahlen.
            for ((rows, cols, count) in listOf(Triple(9, 7, 6), Triple(12, 9, 9))) {
                repeat(20) { seed ->
                    val puzzle = PuzzleGenerator.generate(words, rows, cols, count, Random(seed))
                    assertEquals("${file.name} ${rows}x$cols (seed $seed)", count, puzzle.words.size)
                }
            }
        }
    }
}
