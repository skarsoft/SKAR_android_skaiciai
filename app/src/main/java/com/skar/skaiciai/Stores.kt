package com.skar.skaiciai

import android.content.Context
import java.util.TimeZone

/** Saves [PracticeSettings] between app starts. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): PracticeSettings {
        val defaults = PracticeSettings()
        val numbers = prefs.getString("numbers", null)
            ?.split(',')?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in TABLE_NUMBERS }?.toSet()
        val length = prefs.getInt("round_length", defaults.roundLength)
        val mode = prefs.getString("answer_mode", null)
        val difficulty = prefs.getString("difficulty", null)
        val fallSpeed = prefs.getString("fall_speed", null)
        return PracticeSettings(
            numbers = if (numbers.isNullOrEmpty()) defaults.numbers else numbers,
            anySecond = prefs.getBoolean("any_second", defaults.anySecond),
            roundLength = if (length in ROUND_LENGTHS) length else defaults.roundLength,
            answerMode = AnswerMode.values().firstOrNull { it.name == mode } ?: defaults.answerMode,
            sound = prefs.getBoolean("sound", defaults.sound),
            difficulty = Difficulty.values().firstOrNull { it.name == difficulty } ?: defaults.difficulty,
            fallSpeed = FallSpeed.values().firstOrNull { it.name == fallSpeed } ?: defaults.fallSpeed,
        )
    }

    fun save(s: PracticeSettings) {
        prefs.edit()
            .putString("numbers", s.numbers.sorted().joinToString(","))
            .putBoolean("any_second", s.anySecond)
            .putInt("round_length", s.roundLength)
            .putString("answer_mode", s.answerMode.name)
            .putBoolean("sound", s.sound)
            .putString("difficulty", s.difficulty.name)
            .putString("fall_speed", s.fallSpeed.name)
            .apply()
    }
}

/** Saves [Progress] between app starts. */
class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    fun load() = Progress(
        facts = Progress.decodeFacts(prefs.getString("facts", null)),
        totalRight = prefs.getInt("total_right", 0),
        stars = prefs.getInt("stars", 0),
        roundsCompleted = prefs.getInt("rounds", 0),
        perfectRounds = prefs.getInt("perfect_rounds", 0),
        challengeBest = prefs.getInt("challenge_best", 0),
        fallBests = buildMap {
            for (d in Difficulty.values()) for (s in FallSpeed.values()) {
                val best = prefs.getInt(fallBestKey(d, s), 0)
                if (best > 0) put(d to s, best)
            }
        },
        streak = prefs.getInt("streak", 0),
        bestStreak = prefs.getInt("best_streak", 0),
        lastDay = prefs.getLong("last_day", -1),
    )

    fun save(p: Progress) {
        val edit = prefs.edit()
        for ((mode, best) in p.fallBests) edit.putInt(fallBestKey(mode.first, mode.second), best)
        edit
            .putString("facts", p.encodeFacts())
            .putInt("total_right", p.totalRight)
            .putInt("stars", p.stars)
            .putInt("rounds", p.roundsCompleted)
            .putInt("perfect_rounds", p.perfectRounds)
            .putInt("challenge_best", p.challengeBest)
            .putInt("streak", p.streak)
            .putInt("best_streak", p.bestStreak)
            .putLong("last_day", p.lastDay)
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}

/**
 * Prefs key of a falling-equations record. Records from before speeds existed were
 * all at the normal speed, so those keep their old names.
 */
fun fallBestKey(d: Difficulty, s: FallSpeed): String {
    val base = "fall_best_" + d.name.lowercase()
    return if (s == FallSpeed.Normal) base else base + "_" + s.name.lowercase()
}

/** Today in the phone's time zone, counted in days since 1970-01-01. */
fun today(): Long {
    val now = System.currentTimeMillis()
    return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
}
