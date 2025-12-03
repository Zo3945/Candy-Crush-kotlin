package com.example.candycrushmidterm

import android.content.Intent
import android.os.Bundle
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.abs
import kotlin.random.Random
import android.widget.ImageView
import android.view.animation.AnimationUtils


class MainActivity : AppCompatActivity() {

    companion object {
        const val NUM_ROWS = 8
        const val NUM_COLS = 8
        const val NUM_TYPES = 5
    }

    private lateinit var scoreText: TextView
    private lateinit var gridLayout: GridLayout

    private val board = Array(NUM_ROWS) { IntArray(NUM_COLS) }
    private val buttons = Array(NUM_ROWS) { arrayOfNulls<ImageButton>(NUM_COLS) }

    private var firstSelected: Pair<Int, Int>? = null
    private var score = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        scoreText = findViewById(R.id.scoreText)
        gridLayout = findViewById(R.id.gameGrid)

        gridLayout.rowCount = NUM_ROWS
        gridLayout.columnCount = NUM_COLS

        createGridButtons()
        initBoard()
        updateUI()
    }

    private fun createGridButtons() {
        for (r in 0 until NUM_ROWS) {
            for (c in 0 until NUM_COLS) {
                val button = ImageButton(this).apply {
                    layoutParams = GridLayout.LayoutParams().apply {
                        width = 0
                        height = 0
                        rowSpec = GridLayout.spec(r, 1f)
                        columnSpec = GridLayout.spec(c, 1f)
                    }
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setBackgroundResource(android.R.color.transparent)

                    setOnClickListener {
                        onCellClicked(r, c)
                    }
                }

                buttons[r][c] = button
                gridLayout.addView(button)
            }
        }
    }

    private fun initBoard() {
        do {
            for (r in 0 until NUM_ROWS)
                for (c in 0 until NUM_COLS)
                    board[r][c] = Random.nextInt(NUM_TYPES)
        } while (findMatches().isNotEmpty())
    }

    private fun onCellClicked(r: Int, c: Int) {
        val first = firstSelected
        val current = r to c

        if (first == null) {
            firstSelected = current
            return
        }

        if (first == current) {
            firstSelected = null
            return
        }

        if (!isAdjacent(first, current)) {
            firstSelected = current
            return
        }

        swap(first.first, first.second, r, c)
        val matches = findMatches()

        if (matches.isEmpty()) {
            // invalid move → shake both tiles
            val shake = AnimationUtils.loadAnimation(this, R.anim.shake)
            buttons[first.first][first.second]?.startAnimation(shake)
            buttons[r][c]?.startAnimation(shake)

            // undo swap
            swap(first.first, first.second, r, c)
        } else {
            processMatches()
        }

        firstSelected = null
        updateUI()
    }

    private fun isAdjacent(a: Pair<Int, Int>, b: Pair<Int, Int>): Boolean {
        val dr = abs(a.first - b.first)
        val dc = abs(a.second - b.second)
        return dr + dc == 1
    }

    private fun swap(r1: Int, c1: Int, r2: Int, c2: Int) {
        val tmp = board[r1][c1]
        board[r1][c1] = board[r2][c2]
        board[r2][c2] = tmp
    }

    private fun findMatches(): Set<Pair<Int, Int>> {
        val matched = mutableSetOf<Pair<Int, Int>>()

        // Horizontal
        for (r in 0 until NUM_ROWS) {
            var c = 0
            while (c < NUM_COLS - 2) {
                val type = board[r][c]
                var run = 1
                while (c + run < NUM_COLS && board[r][c + run] == type)
                    run++
                if (type != -1 && run >= 3)
                    for (k in 0 until run) matched.add(r to (c + k))
                c += run
            }
        }

        // Vertical
        for (c in 0 until NUM_COLS) {
            var r = 0
            while (r < NUM_ROWS - 2) {
                val type = board[r][c]
                var run = 1
                while (r + run < NUM_ROWS && board[r + run][c] == type)
                    run++
                if (type != -1 && run >= 3)
                    for (k in 0 until run) matched.add((r + k) to c)
                r += run
            }
        }

        return matched
    }

    private fun processMatches() {
        while (true) {
            val matches = findMatches()
            if (matches.isEmpty()) break

            // Update score
            score += matches.size
            scoreText.text = "Score: $score"

            score += matches.size
            scoreText.text = "Score: $score"
            checkWinCondition()


            // Pop animation ONLY for matched tiles
            val popAnim = AnimationUtils.loadAnimation(this, R.anim.pop)
            for ((r, c) in matches) {
                buttons[r][c]?.startAnimation(popAnim)
            }

            // Remove matched tiles
            for ((r, c) in matches) {
                board[r][c] = -1
            }

            // Collapse and refill the board
            collapse()
        }

        updateUI()
        if (!hasLegalMoves()) {
            startActivity(Intent(this, GameOverActivity::class.java))
            finish()
        }

    }



    private fun collapse() {
        val movedTiles = mutableListOf<Triple<Int, Int, Int>>() // (r, c, delayIndex)

        for (c in 0 until NUM_COLS) {
            var writeRow = NUM_ROWS - 1

            // Move tiles down
            for (r in NUM_ROWS - 1 downTo 0) {
                if (board[r][c] != -1) {
                    if (r != writeRow) {
                        val distance = writeRow - r
                        movedTiles.add(Triple(writeRow, c, distance))
                    }
                    board[writeRow][c] = board[r][c]
                    writeRow--
                }
            }

            // Fill new random tiles at top
            for (r in writeRow downTo 0) {
                board[r][c] = Random.nextInt(NUM_TYPES)
                movedTiles.add(Triple(r, c, writeRow - r + 1)) // new tiles fall from above
            }
        }

        // cascading animation
        for ((r, c, delay) in movedTiles) {
            buttons[r][c]?.postDelayed({
                val dropAnim = AnimationUtils.loadAnimation(this, R.anim.drop)
                buttons[r][c]?.startAnimation(dropAnim)
            }, (delay * 60).toLong()) // 60ms gap = perfect cascade speed
        }
    }



    private fun updateUI() {
        for (r in 0 until NUM_ROWS)
            for (c in 0 until NUM_COLS)
                buttons[r][c]?.setImageResource(getDrawableId(board[r][c]))
    }

    private fun getDrawableId(type: Int): Int {
        return when (type) {
            0 -> R.drawable.gem_red
            1 -> R.drawable.gem_blue
            2 -> R.drawable.gem_green
            3 -> R.drawable.gem_yellow
            4 -> R.drawable.gem_purple
            else -> R.drawable.gem_red
        }
    }
    private fun checkWinCondition() {
        if (score >= 100) {
            startActivity(Intent(this, WinActivity::class.java))
            finish()
        }
    }

    private fun hasLegalMoves(): Boolean {
        for (r in 0 until NUM_ROWS) {
            for (c in 0 until NUM_COLS) {

                // Try swapping right
                if (c + 1 < NUM_COLS) {
                    swap(r, c, r, c + 1)
                    if (findMatches().isNotEmpty()) {
                        swap(r, c, r, c + 1)
                        return true
                    }
                    swap(r, c, r, c + 1)
                }

                // Try swapping down
                if (r + 1 < NUM_ROWS) {
                    swap(r, c, r + 1, c)
                    if (findMatches().isNotEmpty()) {
                        swap(r, c, r + 1, c)
                        return true
                    }
                    swap(r, c, r + 1, c)
                }
            }
        }
        return false
    }

}

