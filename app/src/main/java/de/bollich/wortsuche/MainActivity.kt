package de.bollich.wortsuche

import android.app.Activity
import android.app.AlertDialog
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.widget.TextView
import java.text.Collator
import java.util.Locale
import kotlin.random.Random

class MainActivity : Activity() {

    /** Eine Kategorie; die Wörter werden erst geladen, wenn sie gespielt wird. */
    private class Category(val key: String, val title: String)

    private lateinit var prefs: SharedPreferences
    private lateinit var categories: List<Category>
    private lateinit var gridView: LetterGridView
    private lateinit var wordListView: WordListView
    private lateinit var statusView: TextView
    private lateinit var titleView: TextView
    private lateinit var labelView: TextView
    private lateinit var gridArea: View
    private lateinit var winOverlay: View
    private lateinit var winCard: View
    private lateinit var winTitle: TextView
    private lateinit var winText: TextView
    private lateinit var fireworks: FireworksView

    /** Fest gewählte Kategorie, oder null für Zufall. */
    private var chosenKey: String? = null
    private var current: Category? = null
    private var words: List<String> = emptyList()
    private var found = BooleanArray(0)
    private var foundCount = 0
    private var categoryDialog: AlertDialog? = null
    /** Zählt Runden hoch, damit ein verzögertes Pop-up nicht in einer neuen Runde erscheint. */
    private var gameId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        applySystemBarInsets(findViewById(R.id.content))

        gridView = findViewById(R.id.grid)
        wordListView = findViewById(R.id.word_list)
        statusView = findViewById(R.id.status)
        titleView = findViewById(R.id.category_title)
        labelView = findViewById(R.id.category_label)
        gridArea = findViewById(R.id.grid_area)
        winOverlay = findViewById(R.id.win_overlay)
        winCard = findViewById(R.id.win_card)
        winTitle = findViewById(R.id.win_title)
        winText = findViewById(R.id.win_text)
        fireworks = findViewById(R.id.fireworks)
        val winNext = findViewById<TextView>(R.id.win_next)
        winTitle.setCappedTextSize(24f)
        winText.setCappedTextSize(15f)
        winNext.setCappedTextSize(16f)
        winNext.setOnClickListener { newGame() }

        labelView.setAutoShrinkTextSize(12f, 9f)
        titleView.setAutoShrinkTextSize(26f, 14f)
        statusView.setCappedTextSize(14f)

        prefs = getPreferences(MODE_PRIVATE)
        categories = loadCategories()
        chosenKey = prefs.getString(PREF_CHOICE, null)?.takeIf { key -> categories.any { it.key == key } }

        gridView.onWordSelected = ::checkWord
        findViewById<View>(R.id.category_button).setOnClickListener { chooseCategory() }
        val newGameButton = findViewById<TextView>(R.id.new_game_button)
        newGameButton.setCappedTextSize(16f)
        // Höchstens ~40 % der Breite, damit der Kategorie-Name daneben Platz behält; sonst bricht der Text um.
        newGameButton.maxWidth = (resources.displayMetrics.widthPixels * 0.42f).toInt()
        fitNewGameButton(newGameButton)
        newGameButton.setOnClickListener { newGame() }

        // Erst nach dem ersten Layout ist bekannt, wie viel Platz das Gitter hat.
        gridArea.post { newGame() }
    }

    override fun onDestroy() {
        // Offenen Dialog schließen, damit das Fenster nicht über die Activity hinaus hängen bleibt.
        categoryDialog?.dismiss()
        categoryDialog = null
        super.onDestroy()
    }

    /**
     * Passt „Neues Spiel“ samt Symbol nicht in eine Zeile (sehr große Schrift), Symbol weglassen und
     * die beiden Wörter sauber untereinander setzen – statt mitten im Wort zu trennen.
     */
    private fun fitNewGameButton(button: TextView) {
        val icon = button.compoundDrawablesRelative[0]
        val oneLine = button.paint.measureText(button.text.toString()) +
            (icon?.intrinsicWidth ?: 0) + button.compoundDrawablePadding +
            button.paddingStart + button.paddingEnd
        if (oneLine > button.maxWidth) {
            button.setCompoundDrawablesRelative(null, null, null, null)
            button.setText(R.string.new_game_two_lines)
        }
    }

    /** Liest nur die Titelzeile jeder Datei in assets/themen ("# Titel"). */
    private fun loadCategories(): List<Category> {
        val collator = Collator.getInstance(Locale.GERMAN)
        return assets.list(CATEGORY_DIR).orEmpty()
            .filter { it.endsWith(".txt") }
            .map { file ->
                val firstLine = assets.open("$CATEGORY_DIR/$file").bufferedReader().use { it.readLine() }.orEmpty()
                val key = file.removeSuffix(".txt")
                Category(key, firstLine.removePrefix("#").trim().ifEmpty { key })
            }
            .sortedWith(compareBy(collator) { it.title })
    }

    private fun loadWords(category: Category): List<String> =
        assets.open("$CATEGORY_DIR/${category.key}.txt").bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }.toList()
        }

    /**
     * Zufällige Kategorie per "Mischbeutel": jede Kategorie kommt genau einmal dran,
     * bevor sich eine wiederholt. Der Beutel wird gespeichert und übersteht App-Neustarts.
     */
    private fun nextRandomCategory(): Category {
        val byKey = categories.associateBy { it.key }
        val bag = prefs.getString(PREF_BAG, "").orEmpty()
            .split(',').filter { it in byKey }.toMutableList()
        if (bag.isEmpty()) {
            bag += categories.map { it.key }.shuffled()
            // Direkt nach dem Nachfüllen nicht dieselbe Kategorie wie eben.
            if (bag.size > 1 && bag[0] == current?.key) bag.add(bag.removeAt(0))
        }
        val key = bag.removeAt(0)
        prefs.edit().putString(PREF_BAG, bag.joinToString(",")).apply()
        return byKey.getValue(key)
    }

    private fun chooseCategory() {
        if (categoryDialog?.isShowing == true) return
        val items = arrayOf(getString(R.string.random_category_item)) + categories.map { it.title }
        val checked = chosenKey?.let { key -> categories.indexOfFirst { it.key == key } + 1 } ?: 0
        categoryDialog = AlertDialog.Builder(this)
            .setTitle(R.string.choose_category)
            .setSingleChoiceItems(items, checked) { dialog, which ->
                chosenKey = if (which == 0) null else categories[which - 1].key
                prefs.edit().putString(PREF_CHOICE, chosenKey).apply()
                dialog.dismiss()
                newGame()
            }
            .show()
    }

    private fun newGame() {
        if (categories.isEmpty()) return
        gameId++
        hideWin()
        val category = chosenKey?.let { key -> categories.first { it.key == key } } ?: nextRandomCategory()
        current = category
        labelView.setText(if (chosenKey == null) R.string.category_label_random else R.string.category_label)
        titleView.text = category.title

        val (rows, cols) = gridDimensions()
        val wordCount = (rows * cols / CELLS_PER_WORD).coerceIn(MIN_WORDS, MAX_WORDS)
        val puzzle = PuzzleGenerator.generate(loadWords(category), rows, cols, wordCount, Random.Default)
        words = puzzle.words.map { it.word }
        found = BooleanArray(words.size)
        foundCount = 0
        gridView.setPuzzle(puzzle)
        wordListView.setWords(words)
        updateStatus()
    }

    /**
     * Gittergröße passend zum Gerät: Spalten so, dass jede Zelle mindestens [MIN_CELL_DP]
     * (mal Schriftfaktor) breit ist, Zeilen im Hochformat-Verhältnis 3:4, begrenzt durch die freie Höhe.
     */
    private fun gridDimensions(): Pair<Int, Int> {
        val metrics = resources.displayMetrics
        val padH = gridView.paddingLeft + gridView.paddingRight
        val padV = gridView.paddingTop + gridView.paddingBottom
        val availW = (if (gridArea.width > 0) gridArea.width else metrics.widthPixels) - padH
        // Wortliste kann für die neue Runde höher werden: vorsichtshalber ihr Maximum einplanen.
        val availH = if (gridArea.height > 0) {
            gridArea.height + wordListView.height - wordListView.maxHeight.toInt() - padV
        } else {
            availW * 4 / 3
        }
        val minCell = MIN_CELL_DP * metrics.density * minOf(resources.configuration.fontScale, MAX_CELL_SCALE)
        val cols = (availW / minCell).toInt().coerceIn(MIN_COLS, MAX_COLS)
        val cell = availW.toFloat() / cols
        val rows = minOf((cols * 4 + 1) / 3, (availH / cell).toInt()).coerceIn(MIN_ROWS, MAX_ROWS)
        return rows to cols
    }

    /** Prüft die Auswahl gegen alle noch nicht gefundenen Wörter (in beide Leserichtungen). */
    private fun checkWord(selected: String): Boolean {
        val reversed = selected.reversed()
        for (i in words.indices) {
            if (!found[i] && (words[i] == selected || words[i] == reversed)) {
                found[i] = true
                foundCount++
                wordListView.markFound(i)
                if (foundCount == words.size) {
                    // Kurz warten, damit die letzte Markierung noch sichtbar ist.
                    val id = gameId
                    gridView.postDelayed({ if (id == gameId) showWin() }, WIN_DELAY_MS)
                }
                updateStatus()
                return true
            }
        }
        return false
    }

    private fun showWin() {
        winTitle.setText(R.string.win_title)
        winText.text = getString(R.string.win_text, words.size)
        winOverlay.visibility = View.VISIBLE
        // Kleine Einblend-Animation (hardwarebeschleunigt, ~200 ms); entfällt automatisch,
        // wenn Animationen in den Systemeinstellungen ausgeschaltet sind.
        winOverlay.alpha = 0f
        winCard.scaleX = 0.9f
        winCard.scaleY = 0.9f
        winOverlay.animate().alpha(1f).setDuration(200).start()
        winCard.animate().scaleX(1f).scaleY(1f).setDuration(200).start()
        fireworks.start()
    }

    private fun hideWin() {
        fireworks.stop()
        winOverlay.animate().cancel()
        winCard.animate().cancel()
        winOverlay.visibility = View.GONE
    }

    private fun updateStatus() {
        val done = foundCount == words.size
        statusView.text = if (done) {
            getString(R.string.status_done)
        } else {
            getString(R.string.status_progress, foundCount, words.size)
        }
        statusView.setTextColor(getColor(if (done) R.color.accent else R.color.muted))
    }

    /** targetSdk 35+ zeichnet randlos; Inhalte deshalb um die System-Leisten einrücken. */
    private fun applySystemBarInsets(root: View) {
        val left = root.paddingLeft
        val top = root.paddingTop
        val right = root.paddingRight
        val bottom = root.paddingBottom
        root.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            v.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom)
            insets
        }
    }

    private companion object {
        const val WIN_DELAY_MS = 350L
        const val MIN_CELL_DP = 38f
        const val MAX_CELL_SCALE = 1.3f
        const val MIN_COLS = 7
        const val MAX_COLS = 10
        const val MIN_ROWS = 6
        const val MAX_ROWS = 13
        const val CELLS_PER_WORD = 12
        const val MIN_WORDS = 6
        const val MAX_WORDS = 10
        const val CATEGORY_DIR = "themen"
        const val PREF_CHOICE = "category"
        const val PREF_BAG = "category_bag"
    }
}
