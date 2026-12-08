package com.skar.skaiciai

import kotlin.math.pow

/**
 * Easy: a wrong answer can be tried again; the row freezes only when the equation lands.
 * Normal: the first wrong answer freezes the row.
 */
enum class Difficulty { Easy, Normal }

/** How fast the game starts: [factor] multiplies the starting time per row. */
enum class FallSpeed(val factor: Double) { VerySlow(2.0), Slow(1.5), Normal(1.0) }

/**
 * The falling-equations game. One equation falls down a well of [ROWS] rows, one row
 * per [tickMs]. A right answer clears it and the next one starts at the top. If it
 * lands (or, on Normal, gets a wrong answer) a row freezes at the bottom, so the well
 * gets shorter. The game is [over] when the frozen rows reach the top. Every
 * [LEVEL_EVERY] right answers the level goes up and equations fall faster.
 */
class FallGame(
    private val quiz: Quiz,
    val difficulty: Difficulty,
    val speed: FallSpeed = FallSpeed.Normal,
) {

    enum class Result { Right, TryAgain, Frozen }

    /** Frozen equations, the bottom one first. */
    val frozen = mutableListOf<Question>()

    /** Row of the falling equation, 0 at the top. */
    var row = 0
        private set
    var score = 0
        private set

    /** Wrong answers given to the equation that is falling now. */
    var misses = 0
        private set

    val current: Question get() = quiz.current
    val level: Int get() = 1 + score / LEVEL_EVERY

    /** Number of rows the falling equation can still use. */
    val floor: Int get() = ROWS - frozen.size
    val over: Boolean get() = floor <= 0

    /** Questions that froze a row, in the order they froze, without repeats. */
    val missed: List<Question> get() = frozen.distinct()

    val tickMs: Long
        get() {
            val start = if (difficulty == Difficulty.Easy) EASY_START_MS else NORMAL_START_MS
            return (start * speed.factor * SPEED_UP.pow(level - 1)).toLong().coerceAtLeast(MIN_TICK_MS)
        }

    /** Moves the equation down one row. Returns true if it landed and froze a row. */
    fun tick(): Boolean {
        if (over) return false
        if (row + 1 < floor) {
            row++
            return false
        }
        if (misses == 0) quiz.miss()
        freeze()
        return true
    }

    fun answer(value: Int): Result {
        if (over) return Result.TryAgain
        val first = misses == 0
        val ok = if (first) quiz.answer(value) else value == current.answer
        if (ok) {
            score++
            spawn()
            return Result.Right
        }
        misses++
        if (difficulty == Difficulty.Easy) return Result.TryAgain
        freeze()
        return Result.Frozen
    }

    private fun freeze() {
        frozen += current
        if (!over) spawn()
    }

    private fun spawn() {
        quiz.next()
        row = 0
        misses = 0
    }

    companion object {
        const val ROWS = 10
        const val LEVEL_EVERY = 10
        const val EASY_START_MS = 1100.0
        const val NORMAL_START_MS = 800.0
        const val SPEED_UP = 0.85
        const val MIN_TICK_MS = 150L
    }
}
