package com.skar.skaiciai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuizTest {

    @Test
    fun allNumbersGiveFullTable() {
        val questions = PracticeSettings().questions()
        assertEquals(100, questions.size)
        assertEquals(100, questions.toSet().size)
    }

    @Test
    fun switchedOffNumbersNeverAppear() {
        val settings = PracticeSettings(numbers = setOf(3, 4, 6, 7, 8, 9))
        val questions = settings.questions()
        assertEquals(36, questions.size)
        assertTrue(questions.none { it.a in setOf(1, 2, 5, 10) || it.b in setOf(1, 2, 5, 10) })
    }

    @Test
    fun anySecondDrillsOneTableBothWays() {
        val questions = PracticeSettings(numbers = setOf(7), anySecond = true).questions()
        // 7x1..7x10 and 1x7..10x7, with 7x7 counted once
        assertEquals(19, questions.size)
        assertTrue(questions.all { it.a == 7 || it.b == 7 })
        assertTrue(Question(7, 5) in questions && Question(5, 7) in questions)
    }

    @Test
    fun numbersOutsideTableAreIgnored() {
        val questions = PracticeSettings(numbers = setOf(0, 2, 11)).questions()
        assertEquals(listOf(Question(2, 2)), questions)
    }

    @Test
    fun answerCountsResults() {
        val quiz = Quiz(listOf(Question(3, 4)))
        assertTrue(quiz.answer(12))
        assertFalse(quiz.answer(13))
        assertEquals(1, quiz.correct)
        assertEquals(1, quiz.wrong)
    }

    @Test
    fun sameQuestionIsNotAskedTwiceInARow() {
        val quiz = Quiz(PracticeSettings(numbers = setOf(2, 3)).questions(), Random(1))
        repeat(200) {
            val before = quiz.current
            quiz.next()
            assertNotEquals(before, quiz.current)
        }
    }

    @Test
    fun wrongAnswerComesBackLater() {
        val quiz = Quiz(PracticeSettings().questions(), Random(42))
        val missed = quiz.current
        quiz.answer(missed.answer + 1)
        val asked = mutableListOf<Question>()
        repeat(Quiz.RETRY_AFTER) {
            quiz.next()
            asked += quiz.current
        }
        assertEquals(missed, asked.last())
    }

    @Test
    fun roundFinishesAfterLimitAndListsMissed() {
        val quiz = Quiz(PracticeSettings().questions(), Random(3), limit = 3)
        val first = quiz.current
        quiz.answer(first.answer + 1)
        quiz.next()
        quiz.answer(quiz.current.answer)
        assertFalse(quiz.finished)
        quiz.next()
        quiz.answer(quiz.current.answer)
        assertTrue(quiz.finished)
        assertEquals(listOf(first), quiz.missed)
        assertFalse(Quiz(listOf(Question(1, 1))).finished)
    }

    @Test
    fun heavierQuestionsComeUpMoreOften() {
        val target = Question(7, 8)
        val pool = PracticeSettings().questions()
        val quiz = Quiz(pool, Random(5), weight = { if (it == target) 200 else 1 })
        var hits = 0
        repeat(1000) {
            quiz.next()
            if (quiz.current == target) hits++
        }
        // It can't repeat back to back, so about 40 % is expected; picking evenly would give about 1 %.
        assertTrue("hits=$hits", hits > 300)
    }

    @Test
    fun choicesHoldTheAnswerAndThreeOthers() {
        val random = Random(9)
        for (q in PracticeSettings().questions()) {
            val choices = choicesFor(q, random)
            assertEquals(4, choices.size)
            assertEquals(4, choices.toSet().size)
            assertTrue(q.answer in choices)
            assertTrue(choices.all { it > 0 })
        }
    }

    @Test
    fun singleQuestionPoolKeepsAsking() {
        val quiz = Quiz(listOf(Question(7, 7)))
        quiz.next()
        assertEquals(Question(7, 7), quiz.current)
    }
}
