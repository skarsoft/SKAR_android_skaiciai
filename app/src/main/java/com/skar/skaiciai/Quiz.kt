package com.skar.skaiciai

import kotlin.random.Random

/** Smallest and largest number in the multiplication table. */
val TABLE_NUMBERS = 1..10

val ROUND_LENGTHS = listOf(10, 20, 30)

const val CHALLENGE_SECONDS = 60

data class Question(val a: Int, val b: Int) {
    val answer: Int get() = a * b
}

enum class AnswerMode { Type, Choose }

/**
 * What the user practises.
 *
 * @param numbers the numbers that are switched on in Options.
 * @param anySecond when false, both factors come from [numbers], so a switched-off
 *   number (for example 5) never appears. When true, one factor comes from [numbers]
 *   and the other can be any number 1..10, which is handy for drilling one table.
 * @param roundLength how many questions a round has.
 * @param answerMode type the answer on a keypad, or pick it from four choices.
 * @param sound play sound effects.
 * @param difficulty difficulty of the falling-equations game.
 * @param fallSpeed starting speed of the falling-equations game.
 */
data class PracticeSettings(
    val numbers: Set<Int> = TABLE_NUMBERS.toSet(),
    val anySecond: Boolean = false,
    val roundLength: Int = ROUND_LENGTHS.first(),
    val answerMode: AnswerMode = AnswerMode.Type,
    val sound: Boolean = true,
    val difficulty: Difficulty = Difficulty.Easy,
    val fallSpeed: FallSpeed = FallSpeed.Normal,
) {
    fun questions(): List<Question> {
        val selected = numbers.filter { it in TABLE_NUMBERS }.sorted()
        val others = if (anySecond) TABLE_NUMBERS.toList() else selected
        val result = LinkedHashSet<Question>()
        for (x in selected) {
            for (y in others) {
                result += Question(x, y)
                result += Question(y, x)
            }
        }
        return result.toList()
    }
}

/**
 * A practice round. Questions are picked at random, and a question with a bigger
 * [weight] is picked more often. A question answered wrongly comes back again
 * after [RETRY_AFTER] other questions. With a [limit], the round is [finished]
 * after that many answers; without one it goes on until stopped.
 */
class Quiz(
    private val pool: List<Question>,
    private val random: Random = Random.Default,
    private val weight: (Question) -> Int = { 1 },
    val limit: Int? = null,
) {
    init {
        require(pool.isNotEmpty()) { "No questions to ask" }
    }

    private class Retry(val question: Question, var wait: Int)

    private val retries = mutableListOf<Retry>()
    private val missedSet = LinkedHashSet<Question>()

    var current: Question = pick()
        private set
    var correct: Int = 0
        private set
    var wrong: Int = 0
        private set

    val answered: Int get() = correct + wrong
    val finished: Boolean get() = limit != null && answered >= limit

    /** Questions answered wrongly in this round, in the order they were missed. */
    val missed: List<Question> get() = missedSet.toList()

    /** Checks [value] against the current question and records the result. */
    fun answer(value: Int): Boolean {
        val ok = value == current.answer
        if (ok) {
            correct++
        } else {
            wrong++
            missedSet += current
            retries.removeAll { it.question == current }
            retries += Retry(current, RETRY_AFTER)
        }
        return ok
    }

    /** Counts the current question as wrong without an answer, for example when time ran out. */
    fun miss() {
        answer(-1)
    }

    /** Moves on to the next question. */
    fun next() {
        retries.forEach { it.wait-- }
        val due = retries.firstOrNull { it.wait <= 0 && it.question != current }
        if (due != null) {
            retries.remove(due)
            current = due.question
            return
        }
        if (pool.size == 1) return
        var candidate: Question
        do {
            candidate = pick()
        } while (candidate == current)
        current = candidate
    }

    private fun pick(): Question {
        val weights = pool.map { weight(it).coerceAtLeast(1) }
        var roll = random.nextInt(weights.sum())
        for (i in pool.indices) {
            roll -= weights[i]
            if (roll < 0) return pool[i]
        }
        return pool.last()
    }

    companion object {
        const val RETRY_AFTER = 3
    }
}

/**
 * Four answers to pick from: the right one and three believable wrong ones,
 * such as the neighbouring products 7×7 and 7×9 for 7×8.
 */
fun choicesFor(q: Question, random: Random = Random.Default): List<Int> {
    val answer = q.answer
    val near = listOf(
        (q.a + 1) * q.b, (q.a - 1) * q.b, q.a * (q.b + 1), q.a * (q.b - 1),
        answer + 1, answer - 1, answer + 10, answer - 10, answer + 2,
    ).filter { it > 0 && it != answer }.distinct().shuffled(random)
    val wrong = near.take(3).toMutableList()
    while (wrong.size < 3) {
        val extra = random.nextInt(1, 101)
        if (extra != answer && extra !in wrong) wrong += extra
    }
    return (wrong + answer).shuffled(random)
}
