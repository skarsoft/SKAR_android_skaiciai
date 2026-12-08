package com.skar.skaiciai

/** How well a multiplication fact is known. Shown as a colour in the progress grid. */
enum class Mastery { New, Weak, Learning, Known }

enum class Badge { FirstRound, PerfectRound, Streak3, Streak7, Right100, Fast20, Master }

/** A fact ignores order: 7×8 and 8×7 are the same fact. */
data class Fact(val small: Int, val big: Int) {
    companion object {
        fun of(q: Question) = Fact(minOf(q.a, q.b), maxOf(q.a, q.b))
        fun of(a: Int, b: Int) = of(Question(a, b))

        val ALL: List<Fact> = TABLE_NUMBERS.flatMap { a -> (a..TABLE_NUMBERS.last).map { b -> Fact(a, b) } }
    }
}

/**
 * Answers given for one fact.
 *
 * @param recent the last [RECENT_SIZE] results, oldest first: '1' right, '0' wrong.
 * @param avgMs a running average of how long right answers took, 0 if none yet.
 */
data class FactStats(
    val right: Int = 0,
    val wrong: Int = 0,
    val recent: String = "",
    val avgMs: Int = 0,
) {
    fun record(ok: Boolean, ms: Long): FactStats {
        val time = ms.coerceIn(0, MAX_MS).toInt()
        return FactStats(
            right = right + if (ok) 1 else 0,
            wrong = wrong + if (ok) 0 else 1,
            recent = (recent + if (ok) '1' else '0').takeLast(RECENT_SIZE),
            avgMs = when {
                !ok -> avgMs
                avgMs == 0 -> time
                else -> (avgMs * 2 + time) / 3
            },
        )
    }

    val mastery: Mastery
        get() = when {
            recent.isEmpty() -> Mastery.New
            recent.last() == '0' -> Mastery.Weak
            recent.count { it == '1' } * 10 < recent.length * 6 -> Mastery.Weak
            recent.length >= 3 && recent.takeLast(3) == "111" && avgMs <= KNOWN_MS -> Mastery.Known
            else -> Mastery.Learning
        }

    companion object {
        const val RECENT_SIZE = 5
        const val KNOWN_MS = 6_000
        const val MAX_MS = 30_000L
    }
}

/** Everything the app remembers about the user's practice. */
data class Progress(
    val facts: Map<Fact, FactStats> = emptyMap(),
    val totalRight: Int = 0,
    val stars: Int = 0,
    val roundsCompleted: Int = 0,
    val perfectRounds: Int = 0,
    val challengeBest: Int = 0,
    val fallBestEasy: Int = 0,
    val fallBestNormal: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    /** Day of the last answer, counted in days since 1970-01-01; -1 if never. */
    val lastDay: Long = -1,
) {
    fun stats(fact: Fact): FactStats = facts[fact] ?: FactStats()

    fun mastery(q: Question): Mastery = stats(Fact.of(q)).mastery

    /** How often a question is picked compared with others: weak facts come up most. */
    fun weight(q: Question): Int = when (mastery(q)) {
        Mastery.Weak -> 6
        Mastery.New, Mastery.Learning -> 3
        Mastery.Known -> 1
    }

    fun recordAnswer(q: Question, ok: Boolean, ms: Long, today: Long): Progress {
        val fact = Fact.of(q)
        val newStreak = when (lastDay) {
            today -> streak
            today - 1 -> streak + 1
            else -> 1
        }
        return copy(
            facts = facts + (fact to stats(fact).record(ok, ms)),
            totalRight = totalRight + if (ok) 1 else 0,
            streak = newStreak,
            bestStreak = maxOf(bestStreak, newStreak),
            lastDay = maxOf(lastDay, today),
        )
    }

    /** The streak as it stands today: it's broken if yesterday had no practice. */
    fun currentStreak(today: Long): Int = if (lastDay >= today - 1) streak else 0

    fun recordRound(right: Int, total: Int): Progress = copy(
        stars = stars + roundStars(right, total),
        roundsCompleted = roundsCompleted + 1,
        perfectRounds = perfectRounds + if (total > 0 && right == total) 1 else 0,
    )

    fun recordChallenge(right: Int): Progress = copy(
        stars = stars + challengeStars(right),
        challengeBest = maxOf(challengeBest, right),
    )

    fun fallBest(d: Difficulty): Int = if (d == Difficulty.Easy) fallBestEasy else fallBestNormal

    /** A finished falling-equations game earns stars like the challenge: 1 per 10 right answers. */
    fun recordFall(d: Difficulty, score: Int): Progress = copy(
        stars = stars + challengeStars(score),
        fallBestEasy = if (d == Difficulty.Easy) maxOf(fallBestEasy, score) else fallBestEasy,
        fallBestNormal = if (d == Difficulty.Normal) maxOf(fallBestNormal, score) else fallBestNormal,
    )

    fun badges(): Set<Badge> = buildSet {
        if (roundsCompleted >= 1) add(Badge.FirstRound)
        if (perfectRounds >= 1) add(Badge.PerfectRound)
        if (bestStreak >= 3) add(Badge.Streak3)
        if (bestStreak >= 7) add(Badge.Streak7)
        if (totalRight >= 100) add(Badge.Right100)
        if (challengeBest >= 20) add(Badge.Fast20)
        if (Fact.ALL.all { stats(it).mastery == Mastery.Known }) add(Badge.Master)
    }

    fun encodeFacts(): String = facts.entries.joinToString(";") { (f, s) ->
        "${f.small}:${f.big}:${s.right}:${s.wrong}:${s.recent}:${s.avgMs}"
    }

    companion object {
        fun decodeFacts(text: String?): Map<Fact, FactStats> {
            if (text.isNullOrEmpty()) return emptyMap()
            return text.split(';').mapNotNull { item ->
                val p = item.split(':')
                if (p.size != 6) return@mapNotNull null
                val small = p[0].toIntOrNull() ?: return@mapNotNull null
                val big = p[1].toIntOrNull() ?: return@mapNotNull null
                val right = p[2].toIntOrNull() ?: return@mapNotNull null
                val wrong = p[3].toIntOrNull() ?: return@mapNotNull null
                val avg = p[5].toIntOrNull() ?: return@mapNotNull null
                if (p[4].any { it != '0' && it != '1' }) return@mapNotNull null
                Fact.of(small, big) to FactStats(right, wrong, p[4].takeLast(FactStats.RECENT_SIZE), avg)
            }.toMap()
        }
    }
}

/** 3 stars for no mistakes, 2 for at least 80 % right, 1 for at least 60 %. */
fun roundStars(right: Int, total: Int): Int = when {
    total <= 0 -> 0
    right == total -> 3
    right * 10 >= total * 8 -> 2
    right * 10 >= total * 6 -> 1
    else -> 0
}

/** Stars for a 60-second challenge: 1 for 10 right answers, 2 for 20, 3 for 30. */
fun challengeStars(right: Int): Int = (right / 10).coerceAtMost(3)
