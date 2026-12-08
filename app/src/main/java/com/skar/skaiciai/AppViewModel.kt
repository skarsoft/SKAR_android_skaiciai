package com.skar.skaiciai

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { Home, Practice, Summary, Table, Progress, Options, FallStart, Fall }

/**
 * Round: a set number of questions, then a summary.
 * Challenge: as many as possible in 60 seconds, then a summary.
 * Endless: practise until "Baigti", no summary.
 */
enum class Mode { Round, Challenge, Endless }

sealed interface Feedback {
    val question: Question

    data class Right(override val question: Question) : Feedback
    data class Wrong(override val question: Question, val given: Int) : Feedback
}

data class Summary(
    val mode: Mode,
    val right: Int,
    val total: Int,
    val timeMs: Long,
    val stars: Int,
    val missed: List<Question>,
    val challengeBest: Int,
    val newRecord: Boolean,
    val newBadges: List<Badge>,
)

/** The line under the well in the falling-equations game. */
sealed interface FallMessage {
    data class Right(val question: Question) : FallMessage
    data class Frozen(val question: Question) : FallMessage
    data object TryAgain : FallMessage
}

data class FallResult(
    val difficulty: Difficulty,
    val speed: FallSpeed,
    val score: Int,
    val level: Int,
    val stars: Int,
    val best: Int,
    val newRecord: Boolean,
    val missed: List<Question>,
    val newBadges: List<Badge>,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val settingsStore = SettingsStore(app)
    private val progressStore = ProgressStore(app)
    private val sounds = Sounds()

    var screen by mutableStateOf(Screen.Home)
        private set
    var settings by mutableStateOf(settingsStore.load())
        private set
    var progress by mutableStateOf(progressStore.load())
        private set

    // Practice
    var mode by mutableStateOf(Mode.Round)
        private set
    private var quiz: Quiz? = null
    var question by mutableStateOf(Question(1, 1))
        private set
    var choices by mutableStateOf(emptyList<Int>())
        private set
    var correct by mutableStateOf(0)
        private set
    var wrong by mutableStateOf(0)
        private set
    var input by mutableStateOf("")
        private set
    var feedback by mutableStateOf<Feedback?>(null)
        private set
    var secondsLeft by mutableStateOf(CHALLENGE_SECONDS)
        private set
    var summary by mutableStateOf<Summary?>(null)
        private set

    private var timer: Job? = null
    private var startedAt = 0L
    private var questionShownAt = 0L
    private var badgesBefore = emptySet<Badge>()

    /** Outside the challenge, a wrong answer stays on screen until the user taps "Toliau". */
    val waitingForNext: Boolean get() = mode != Mode.Challenge && feedback is Feedback.Wrong

    /** Number of the question on screen, counting from 1. */
    val questionNumber: Int get() = minOf(correct + wrong + if (waitingForNext) 0 else 1, settings.roundLength)

    // Falling equations
    private var fall: FallGame? = null
    var fallQuestion by mutableStateOf(Question(1, 1))
        private set
    var fallRow by mutableStateOf(0)
        private set
    var fallFrozen by mutableStateOf(emptyList<Question>())
        private set
    var fallScore by mutableStateOf(0)
        private set
    var fallLevel by mutableStateOf(1)
        private set
    var fallChoices by mutableStateOf(emptyList<Int>())
        private set
    /** Choices already picked wrongly for the falling equation (Easy only). */
    var fallWrongChoices by mutableStateOf(emptySet<Int>())
        private set
    var fallInput by mutableStateOf("")
        private set
    var fallMessage by mutableStateOf<FallMessage?>(null)
        private set
    var fallResult by mutableStateOf<FallResult?>(null)
        private set
    private var fallTicker: Job? = null
    private var fallPaused = false

    fun go(to: Screen) {
        if (to != Screen.Practice) stopTimer()
        if (to != Screen.Fall) stopFall()
        screen = to
    }

    fun back() = go(if (screen == Screen.Fall) Screen.FallStart else Screen.Home)

    // ---------- Practice ----------

    fun startRound() = start(Mode.Round)

    fun startChallenge() = start(Mode.Challenge)

    fun startEndless() = start(Mode.Endless)

    fun again() = start(summary?.mode ?: Mode.Round)

    private fun start(newMode: Mode) {
        stopTimer()
        mode = newMode
        badgesBefore = progress.badges()
        quiz = Quiz(
            pool = settings.questions(),
            weight = { progress.weight(it) },
            limit = if (newMode == Mode.Round) settings.roundLength else null,
        )
        input = ""
        feedback = null
        summary = null
        startedAt = SystemClock.elapsedRealtime()
        showQuestion()
        screen = Screen.Practice
        if (newMode == Mode.Challenge) startTimer()
    }

    private fun startTimer() {
        val end = startedAt + CHALLENGE_SECONDS * 1000L
        secondsLeft = CHALLENGE_SECONDS
        timer = viewModelScope.launch {
            while (true) {
                val left = end - SystemClock.elapsedRealtime()
                if (left <= 0) break
                secondsLeft = ((left + 999) / 1000).toInt()
                delay(minOf(left, 200L))
            }
            secondsLeft = 0
            finish()
        }
    }

    private fun stopTimer() {
        timer?.cancel()
        timer = null
    }

    fun typeDigit(digit: Int) {
        if (waitingForNext || input.length >= MAX_DIGITS) return
        input = if (input == "0") "$digit" else input + digit
    }

    fun erase() {
        if (waitingForNext) return
        input = input.dropLast(1)
    }

    fun check() {
        val value = input.toIntOrNull() ?: return
        if (waitingForNext) return
        input = ""
        submit(value)
    }

    fun choose(value: Int) {
        if (waitingForNext) return
        submit(value)
    }

    private fun submit(value: Int) {
        val q = quiz ?: return
        if (screen != Screen.Practice) return
        val asked = q.current
        val ok = q.answer(value)
        val ms = SystemClock.elapsedRealtime() - questionShownAt
        progress = progress.recordAnswer(asked, ok, ms, today())
        progressStore.save(progress)
        correct = q.correct
        wrong = q.wrong
        if (ok) {
            feedback = Feedback.Right(asked)
            if (settings.sound) sounds.right()
            advance()
        } else {
            feedback = Feedback.Wrong(asked, value)
            if (settings.sound) sounds.wrong()
            // In the challenge the clock is running, so don't stop on mistakes.
            if (mode == Mode.Challenge) advance()
        }
    }

    fun next() {
        if (!waitingForNext) return
        feedback = null
        advance()
    }

    private fun advance() {
        val q = quiz ?: return
        if (q.finished) {
            finish()
            return
        }
        q.next()
        showQuestion()
    }

    private fun showQuestion() {
        val q = quiz ?: return
        question = q.current
        choices = choicesFor(q.current)
        correct = q.correct
        wrong = q.wrong
        questionShownAt = SystemClock.elapsedRealtime()
    }

    private fun finish() {
        val q = quiz ?: return
        if (screen != Screen.Practice) return
        stopTimer()
        val bestBefore = progress.challengeBest
        val stars: Int
        if (mode == Mode.Round) {
            stars = roundStars(q.correct, q.answered)
            progress = progress.recordRound(q.correct, q.answered)
        } else {
            stars = challengeStars(q.correct)
            progress = progress.recordChallenge(q.correct)
        }
        progressStore.save(progress)
        summary = Summary(
            mode = mode,
            right = q.correct,
            total = q.answered,
            timeMs = SystemClock.elapsedRealtime() - startedAt,
            stars = stars,
            missed = q.missed,
            challengeBest = progress.challengeBest,
            newRecord = mode == Mode.Challenge && q.correct > bestBefore,
            newBadges = Badge.values().filter { it in progress.badges() && it !in badgesBefore },
        )
        quiz = null
        if (settings.sound) sounds.finish()
        screen = Screen.Summary
    }

    // ---------- Falling equations ----------

    fun setDifficulty(value: Difficulty) = update(settings.copy(difficulty = value))

    fun setFallSpeed(value: FallSpeed) = update(settings.copy(fallSpeed = value))

    fun startFall() {
        stopFall()
        badgesBefore = progress.badges()
        val quiz = Quiz(pool = settings.questions(), weight = { progress.weight(it) })
        fall = FallGame(quiz, settings.difficulty, settings.fallSpeed)
        fallMessage = null
        fallResult = null
        fallPaused = false
        screen = Screen.Fall
        syncFall(newEquation = true)
    }

    /** Stops the equation while the app is in the background. */
    fun pauseFall() {
        fallPaused = true
        fallTicker?.cancel()
    }

    fun resumeFall() {
        fallPaused = false
        if (screen == Screen.Fall && fall != null) startTicker()
    }

    private fun stopFall() {
        fallTicker?.cancel()
        fallTicker = null
        fall = null
    }

    private fun startTicker() {
        fallTicker?.cancel()
        if (fallPaused) return
        fallTicker = viewModelScope.launch {
            while (true) {
                val game = fall ?: break
                delay(game.tickMs)
                val asked = game.current
                val unanswered = game.misses == 0
                if (game.tick()) {
                    // A wrong guess (Easy) was already recorded; count the fact once.
                    if (unanswered) recordFall(asked, false)
                    fallMessage = FallMessage.Frozen(asked)
                    if (settings.sound) sounds.wrong()
                    if (finishFallIfOver()) break
                    syncFall(newEquation = true)
                    break
                }
                syncFall(newEquation = false)
            }
        }
    }

    fun fallType(digit: Int) {
        if (fall == null || fallInput.length >= MAX_DIGITS) return
        fallInput = if (fallInput == "0") "$digit" else fallInput + digit
    }

    fun fallErase() {
        fallInput = fallInput.dropLast(1)
    }

    fun fallCheck() {
        val value = fallInput.toIntOrNull() ?: return
        fallInput = ""
        fallSubmit(value)
    }

    fun fallChoose(value: Int) {
        if (value in fallWrongChoices) return
        fallSubmit(value)
    }

    private fun fallSubmit(value: Int) {
        val game = fall ?: return
        if (screen != Screen.Fall || fallPaused) return
        val asked = game.current
        val first = game.misses == 0
        val levelBefore = game.level
        when (game.answer(value)) {
            FallGame.Result.Right -> {
                if (first) recordFall(asked, true)
                fallMessage = FallMessage.Right(asked)
                if (settings.sound) if (game.level > levelBefore) sounds.finish() else sounds.right()
                syncFall(newEquation = true)
            }
            FallGame.Result.TryAgain -> {
                if (first) recordFall(asked, false)
                fallMessage = FallMessage.TryAgain
                fallWrongChoices = fallWrongChoices + value
                if (settings.sound) sounds.wrong()
            }
            FallGame.Result.Frozen -> {
                recordFall(asked, false)
                fallMessage = FallMessage.Frozen(asked)
                if (settings.sound) sounds.wrong()
                if (!finishFallIfOver()) syncFall(newEquation = true)
            }
        }
    }

    private fun recordFall(q: Question, ok: Boolean) {
        val ms = SystemClock.elapsedRealtime() - questionShownAt
        progress = progress.recordAnswer(q, ok, ms, today())
        progressStore.save(progress)
    }

    /** Copies the game into the screen state. A new equation also restarts the tick timer. */
    private fun syncFall(newEquation: Boolean) {
        val game = fall ?: return
        fallRow = game.row
        fallFrozen = game.frozen.toList()
        fallScore = game.score
        fallLevel = game.level
        if (newEquation) {
            fallQuestion = game.current
            fallChoices = choicesFor(game.current)
            fallWrongChoices = emptySet()
            fallInput = ""
            questionShownAt = SystemClock.elapsedRealtime()
            startTicker()
        }
    }

    private fun finishFallIfOver(): Boolean {
        val game = fall ?: return false
        if (!game.over) return false
        fallTicker?.cancel()
        val bestBefore = progress.fallBest(game.difficulty, game.speed)
        progress = progress.recordFall(game.difficulty, game.speed, game.score)
        progressStore.save(progress)
        fallFrozen = game.frozen.toList()
        fallResult = FallResult(
            difficulty = game.difficulty,
            speed = game.speed,
            score = game.score,
            level = game.level,
            stars = challengeStars(game.score),
            best = progress.fallBest(game.difficulty, game.speed),
            newRecord = game.score > bestBefore,
            missed = game.missed,
            newBadges = Badge.values().filter { it in progress.badges() && it !in badgesBefore },
        )
        fall = null
        if (settings.sound) sounds.finish()
        return true
    }

    // ---------- Options ----------

    /** Switches [number] on or off. The last switched-on number can't be switched off. */
    fun toggleNumber(number: Int): Boolean {
        val numbers = settings.numbers
        if (number in numbers && numbers.size == 1) return false
        update(settings.copy(numbers = if (number in numbers) numbers - number else numbers + number))
        return true
    }

    fun selectAll() = update(settings.copy(numbers = TABLE_NUMBERS.toSet()))

    fun setAnySecond(value: Boolean) = update(settings.copy(anySecond = value))

    fun setRoundLength(value: Int) = update(settings.copy(roundLength = value))

    fun setAnswerMode(value: AnswerMode) = update(settings.copy(answerMode = value))

    fun setSound(value: Boolean) = update(settings.copy(sound = value))

    fun resetProgress() {
        progressStore.clear()
        progress = Progress()
    }

    private fun update(new: PracticeSettings) {
        settings = new
        settingsStore.save(new)
    }

    override fun onCleared() {
        sounds.release()
    }

    private companion object {
        const val MAX_DIGITS = 3
    }
}
