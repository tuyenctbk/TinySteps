package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DayPebbleDot(
    val shortLabel: String,
    val pebbles: Int
)

data class WinsRhythmInsight(
    val bestTimeWindow: String,
    val bestTimePebbles: Int,
    val strongestEnergyLabel: String,
    val strongestEnergyPebbles: Int,
    val gentleTakeaway: String,
    val last7Days: List<DayPebbleDot>,
    val topMoodLabel: String? = null,
    val topMoodCount: Int = 0,
    val moodCounts: Map<String, Int> = emptyMap(),
    val moodInsightLine: String? = null
)

object WinsInsightCalculator {

    fun calculate(
        wins: List<WinRecordEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): WinsRhythmInsight? {
        if (wins.isEmpty()) return null

        val timeBuckets = linkedMapOf(
            "Mornings" to 0,
            "Afternoons" to 0,
            "Evenings" to 0,
            "Late Nights" to 0
        )
        val energyBuckets = mutableMapOf<String, Int>()
        val dayKeyToPebbles = mutableMapOf<String, Int>()
        val moodCounts = linkedMapOf<String, Int>()
        val moodExampleTask = mutableMapOf<String, String>()

        val cal = Calendar.getInstance()
        wins.forEach { win ->
            cal.timeInMillis = win.timestampMillis
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val bucket = when (hour) {
                in 5..11 -> "Mornings"
                in 12..16 -> "Afternoons"
                in 17..21 -> "Evenings"
                else -> "Late Nights"
            }
            timeBuckets[bucket] = (timeBuckets[bucket] ?: 0) + win.completedSteps

            val energyKey = win.energyLevelName.ifBlank { "Okay" }
            energyBuckets[energyKey] = (energyBuckets[energyKey] ?: 0) + win.completedSteps

            val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
            dayKeyToPebbles[dayKey] = (dayKeyToPebbles[dayKey] ?: 0) + win.completedSteps

            val mood = win.moodTag.trim()
            if (mood.isNotBlank()) {
                moodCounts[mood] = (moodCounts[mood] ?: 0) + 1
                if (mood !in moodExampleTask && win.taskTitle.isNotBlank()) {
                    moodExampleTask[mood] = win.taskTitle
                }
            }
        }

        val topTime = timeBuckets.maxByOrNull { it.value } ?: ("Mornings" to 0).let {
            object : Map.Entry<String, Int> {
                override val key = it.first
                override val value = it.second
            }
        }
        val topEnergy = energyBuckets.maxByOrNull { it.value }
        val strongestEnergyLabel = topEnergy?.key ?: "Okay"
        val strongestEnergyPebbles = topEnergy?.value ?: 0

        val lowSpoonPebbles = energyBuckets["Exhausted"] ?: 0
        val gentleTakeaway = when {
            lowSpoonPebbles >= 3 ->
                "You banked $lowSpoonPebbles pebbles even on Exhausted days — starting tiny really works for your brain."
            topTime.value >= 3 ->
                "${topTime.key} look like your sweetest flow window so far (${topTime.value} pebbles banked)."
            else ->
                "Every pebble teaches you your natural rhythm — zero streak pressure, just gentle curiosity."
        }

        val topMood = moodCounts.maxByOrNull { it.value }
        val moodInsightLine = topMood?.let { (moodLabel, count) ->
            val exampleTask = moodExampleTask[moodLabel]
            when {
                moodLabel.equals("Still tired", ignoreCase = true) ->
                    "You checked in as Still tired $count time${if (count == 1) "" else "s"} — showing up while tired takes quiet courage."
                !exampleTask.isNullOrBlank() ->
                    "Sessions like \"$exampleTask\" most often leave you feeling $moodLabel ($count logged)."
                else ->
                    "Most often you leave TinySteps feeling $moodLabel ($count logged)."
            }
        }

        val locale = Locale.getDefault()
        val dayFormat = SimpleDateFormat("EEE", locale)
        val narrowDayFormat = SimpleDateFormat("EEEEE", locale)
        val last7Days = (6 downTo 0).map { offset ->
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val key = "${dayCal.get(Calendar.YEAR)}-${dayCal.get(Calendar.DAY_OF_YEAR)}"
            val date = Date(dayCal.timeInMillis)
            val shortName = dayFormat.format(date).trim()
            val label = if (shortName.startsWith("ال") || locale.language in setOf("ar", "zh", "ja", "ko", "th", "hi")) {
                narrowDayFormat.format(date).trim().ifBlank { shortName.take(2) }
            } else {
                shortName.take(2)
            }
            DayPebbleDot(
                shortLabel = label,
                pebbles = dayKeyToPebbles[key] ?: 0
            )
        }

        return WinsRhythmInsight(
            bestTimeWindow = topTime.key,
            bestTimePebbles = topTime.value,
            strongestEnergyLabel = strongestEnergyLabel,
            strongestEnergyPebbles = strongestEnergyPebbles,
            gentleTakeaway = gentleTakeaway,
            last7Days = last7Days,
            topMoodLabel = topMood?.key,
            topMoodCount = topMood?.value ?: 0,
            moodCounts = moodCounts,
            moodInsightLine = moodInsightLine
        )
    }
}
