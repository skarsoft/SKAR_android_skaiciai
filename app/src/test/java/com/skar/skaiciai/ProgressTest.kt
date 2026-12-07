package com.skar.skaiciai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {

    private val q = Question(7, 8)

    private fun Progress.answer(ok: Boolean, ms: Long = 2000, day: Long = 100) =
        recordAnswer(q, ok, ms, day)

    @Test
    fun orderDoesNotMatterForFacts() {
        val p = Progress().answer(true)
        assertEquals(1, p.stats(Fact.of(8, 7)).right)
        assertEquals(55, Fact.ALL.size)
    }

    @Test
    fun masteryGoesFromNewToKnown() {
        var p = Progress()
        assertEquals(Mastery.New, p.mastery(q))
        p = p.answer(false)
        assertEquals(Mastery.Weak, p.mastery(q))
        p = p.answer(true)
        // One right answer after a mistake isn't enough yet.
        assertEquals(Mastery.Weak, p.mastery(q))
        p = p.answer(true)
        assertEquals(Mastery.Learning, p.mastery(q))
        p = p.answer(true)
        assertEquals(Mastery.Known, p.mastery(q))
        p = p.answer(false)
        assertEquals(Mastery.Weak, p.mastery(q))
    }

    @Test
    fun slowAnswersAreNotKnown() {
        var p = Progress()
        repeat(5) { p = p.answer(true, ms = 12_000) }
        assertEquals(Mastery.Learning, p.mastery(q))
    }

    @Test
    fun weakFactsWeighMore() {
        val p = Progress().answer(false)
        assertTrue(p.weight(q) > p.weight(Question(2, 3)))
    }

    @Test
    fun streakCountsDaysInARow() {
        var p = Progress().answer(true, day = 10)
        p = p.answer(true, day = 10)
        assertEquals(1, p.streak)
        p = p.answer(true, day = 11).answer(true, day = 12)
        assertEquals(3, p.streak)
        assertEquals(3, p.currentStreak(13))
        assertEquals(0, p.currentStreak(14))
        p = p.answer(true, day = 20)
        assertEquals(1, p.streak)
        assertEquals(3, p.bestStreak)
    }

    @Test
    fun starsForRoundsAndChallenges() {
        assertEquals(3, roundStars(10, 10))
        assertEquals(2, roundStars(8, 10))
        assertEquals(1, roundStars(6, 10))
        assertEquals(0, roundStars(5, 10))
        assertEquals(0, roundStars(0, 0))
        assertEquals(0, challengeStars(9))
        assertEquals(2, challengeStars(25))
        assertEquals(3, challengeStars(44))
    }

    @Test
    fun roundsAndChallengesUpdateTotals() {
        val p = Progress().recordRound(10, 10).recordRound(5, 10).recordChallenge(22).recordChallenge(12)
        assertEquals(2, p.roundsCompleted)
        assertEquals(1, p.perfectRounds)
        assertEquals(22, p.challengeBest)
        assertEquals(3 + 0 + 2 + 1, p.stars)
    }

    @Test
    fun badgesAreEarned() {
        assertTrue(Progress().badges().isEmpty())
        val p = Progress(roundsCompleted = 1, perfectRounds = 1, bestStreak = 7, totalRight = 100, challengeBest = 20)
        assertEquals(Badge.values().toSet() - Badge.Master, p.badges())
        val allKnown = Progress(facts = Fact.ALL.associateWith { FactStats(3, 0, "111", 1000) })
        assertTrue(Badge.Master in allKnown.badges())
    }

    @Test
    fun factsSurviveSaving() {
        var p = Progress()
        p = p.answer(false).answer(true, ms = 3000)
        p = p.recordAnswer(Question(2, 3), true, 1500, 100)
        val restored = Progress.decodeFacts(p.encodeFacts())
        assertEquals(p.facts, restored)
    }

    @Test
    fun brokenSavedFactsAreSkipped() {
        val restored = Progress.decodeFacts("7:8:1:0:1:900;garbage;2:3:x:0:1:5;4:5:1:0:12:500")
        assertEquals(setOf(Fact(7, 8)), restored.keys)
        assertFalse(Progress.decodeFacts(null).isNotEmpty())
    }
}
