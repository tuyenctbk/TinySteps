package com.example

import com.example.ai.CuratedChoreLibrary
import com.example.ai.HeuristicTaskSplitter
import com.example.audio.SoundscapeType
import com.example.data.ActiveSession
import com.example.data.BodyDoubleBuddy
import com.example.data.BreakdownSource
import com.example.data.CoachTone
import com.example.data.EnergyLevel
import com.example.data.MicroStep
import com.example.data.POST_WIN_MOOD_OPTIONS
import com.example.data.PinnedPackKeys
import com.example.data.TimeOfDaySuggester
import com.example.data.WinRecordEntity
import com.example.data.WinsInsightCalculator
import com.example.ui.theme.SanctuaryPalette
import com.example.viewmodel.TinyStepsUiState
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun curatedLibraryMatchesEverydayChoresInstantly() {
        val match = CuratedChoreLibrary.findBestMatch("Clean the apartment", EnergyLevel.LOW_SPOON)
        assertNotNull("Expected curated pack for apartment cleaning", match)
        val (pack, steps) = match!!
        assertEquals("clean_apartment", pack.id)
        assertTrue("Low spoon should start with <= 45s anchor", steps.first().estimatedSeconds <= 45)
    }

    @Test
    fun customComplexTasksDoNotFalseMatchCuratedLibrary() {
        val match = CuratedChoreLibrary.findBestMatch("Prepare Kyoto visa paperwork for autumn", EnergyLevel.STEADY)
        assertNull("Custom tasks should proceed to Cloud AI or Smart Offline Heuristic", match)
    }

    @Test
    fun heuristicSplitterHandlesCompoundTasksAndLowSpoons() {
        val (title, _, steps) = HeuristicTaskSplitter.split(
            "sort garage tools and wash the balcony chairs",
            EnergyLevel.LOW_SPOON
        )
        assertTrue(title.isNotBlank())
        assertTrue("Should produce multiple micro-steps", steps.size >= 5)
        assertEquals(30, steps.first().estimatedSeconds)
    }

    @Test
    fun shrinkRampProgressivelyLowersFriction() {
        val step = MicroStep(instruction = "Wash and load all the dirty dishes in the sink", estimatedSeconds = 120)
        val level1 = HeuristicTaskSplitter.shrinkStep(step)
        val level2 = HeuristicTaskSplitter.shrinkStep(level1)
        val level3 = HeuristicTaskSplitter.shrinkStep(level2)

        assertEquals(1, level1.shrinkLevel)
        assertEquals(45, level1.estimatedSeconds)
        assertEquals(2, level2.shrinkLevel)
        assertEquals(30, level2.estimatedSeconds)
        assertEquals(3, level3.shrinkLevel)
        assertEquals(20, level3.estimatedSeconds)
    }

    @Test
    fun splitStepIntoTwoSplitsCompoundAndSingleSteps() {
        val compound = MicroStep(
            instruction = "Clear the desk corner and wipe down the keyboard",
            estimatedSeconds = 120
        )
        val (first, second) = HeuristicTaskSplitter.splitStepIntoTwo(compound)
        assertEquals(60, first.estimatedSeconds)
        assertEquals(60, second.estimatedSeconds)
        assertTrue(first.instruction.contains("Clear the desk corner"))
        assertTrue(second.instruction.contains("wipe down the keyboard", ignoreCase = true))

        val single = MicroStep(
            instruction = "Read chapter four summary",
            estimatedSeconds = 90
        )
        val (readFirst, readSecond) = HeuristicTaskSplitter.splitStepIntoTwo(single)
        assertEquals(45, readFirst.estimatedSeconds)
        assertEquals(45, readSecond.estimatedSeconds)
        assertTrue(readFirst.instruction.isNotBlank())
        assertTrue(readSecond.instruction.isNotBlank())
    }

    @Test
    fun sanctuaryPalettesUnlockByPebbleCount() {
        assertTrue(SanctuaryPalette.BOTANICAL_SAGE.isUnlocked(0))
        assertFalse(SanctuaryPalette.COASTAL_MIST.isUnlocked(2))
        assertTrue(SanctuaryPalette.COASTAL_MIST.isUnlocked(3))
        assertFalse(SanctuaryPalette.LAVENDER_DUSK.isUnlocked(7))
        assertTrue(SanctuaryPalette.LAVENDER_DUSK.isUnlocked(8))
        assertFalse(SanctuaryPalette.GOLDEN_MEADOW.isUnlocked(14))
        assertTrue(SanctuaryPalette.GOLDEN_MEADOW.isUnlocked(15))
        assertEquals(4, SoundscapeType.entries.size)
    }

    @Test
    fun photoFallbackProducesGentleVisualSteps() {
        val (title, _, steps) = HeuristicTaskSplitter.splitPhotoFallback("messy work desk", EnergyLevel.LOW_SPOON)
        assertEquals("Messy work desk", title)
        assertTrue("Expected at least 6 steps including low-spoon anchor", steps.size >= 6)
        assertEquals(30, steps.first().estimatedSeconds)
    }

    @Test
    fun winsInsightCalculatorSummarizesRhythmAndSevenDayDots() {
        assertNull(WinsInsightCalculator.calculate(emptyList()))

        val baseCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val morningToday = baseCal.timeInMillis
        val eveningYesterday = (baseCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -1)
            set(Calendar.HOUR_OF_DAY, 19)
        }.timeInMillis

        val wins = listOf(
            WinRecordEntity(
                id = 1,
                taskTitle = "Clean kitchen sink",
                completedSteps = 4,
                totalSteps = 4,
                focusedSeconds = 300,
                energyLevelName = "Exhausted",
                sourceLabel = "Offline Pack",
                timestampMillis = morningToday
            ),
            WinRecordEntity(
                id = 2,
                taskTitle = "Fold laundry",
                completedSteps = 2,
                totalSteps = 4,
                focusedSeconds = 180,
                energyLevelName = "Okay",
                sourceLabel = "Gemini AI",
                timestampMillis = eveningYesterday
            )
        )

        val insight = WinsInsightCalculator.calculate(wins, nowMillis = morningToday)
        assertNotNull(insight)
        assertEquals("Mornings", insight!!.bestTimeWindow)
        assertEquals(4, insight.bestTimePebbles)
        assertEquals("Exhausted", insight.strongestEnergyLabel)
        assertEquals(4, insight.strongestEnergyPebbles)
        assertEquals(7, insight.last7Days.size)
        assertEquals(4, insight.last7Days.last().pebbles)
        assertEquals(2, insight.last7Days[5].pebbles)
        assertTrue(insight.gentleTakeaway.contains("Exhausted"))
    }

    @Test
    fun skipToLaterMovesBlockedStepToEndOfQueue() {
        val steps = listOf(
            MicroStep(id = "a", instruction = "Step A", isCompleted = true),
            MicroStep(id = "b", instruction = "Step B", isCompleted = false),
            MicroStep(id = "c", instruction = "Step C", isCompleted = false)
        )
        val session = ActiveSession(
            taskTitle = "Reset kitchen",
            encouragement = "One small step.",
            energyLevel = EnergyLevel.STEADY,
            steps = steps,
            currentStepIndex = 1,
            source = BreakdownSource.CuratedLibrary
        )

        assertTrue(session.canSkipToLater)
        val rotated = session.skipCurrentStepToLater()
        assertNotNull(rotated)
        assertEquals(listOf("a", "c", "b"), rotated!!.steps.map { it.id })
        assertEquals("c", rotated.currentStep?.id)

        val singleLeft = rotated.copy(
            steps = rotated.steps.mapIndexed { idx, s -> if (idx == 1) s.copy(isCompleted = true) else s },
            currentStepIndex = 2
        )
        assertFalse(singleLeft.canSkipToLater)
        assertNull(singleLeft.skipCurrentStepToLater())
        assertEquals("curated:dishes", PinnedPackKeys.forCurated("dishes"))
        assertEquals("custom:42", PinnedPackKeys.forCustom(42L))
    }

    @Test
    fun timeOfDaySuggesterMatchesFourWindowsAndCoachTonesDiffer() {
        val morning = TimeOfDaySuggester.suggestForHour(8)
        val afternoon = TimeOfDaySuggester.suggestForHour(14)
        val evening = TimeOfDaySuggester.suggestForHour(19)
        val night = TimeOfDaySuggester.suggestForHour(23)

        assertEquals("Morning Routine", morning.periodLabel)
        assertEquals("brush_teeth", morning.pack.id)
        assertEquals("Afternoon Reset", afternoon.periodLabel)
        assertEquals("digital_declutter", afternoon.pack.id)
        assertEquals("Evening Reset", evening.periodLabel)
        assertEquals("wash_dishes", evening.pack.id)
        assertEquals("Night Wind-Down", night.periodLabel)
        assertEquals("sleep_wind_down", night.pack.id)

        val fullMessages = CoachTone.entries.map {
            it.celebrationCopy(isFull = true, pct = 100, completed = 4, total = 4)
        }.toSet()
        val partialMessages = CoachTone.entries.map {
            it.celebrationCopy(isFull = false, pct = 50, completed = 2, total = 4)
        }.toSet()

        assertEquals(3, fullMessages.size)
        assertEquals(3, partialMessages.size)
        assertTrue(POST_WIN_MOOD_OPTIONS.size >= 4)
    }

    @Test
    fun bodyDoubleAndMoodInsightsAndWinsFilteringWork() {
        assertEquals(
            BodyDoubleBuddy.MILO.quietActivity,
            BodyDoubleBuddy.MILO.statusLine(stepIndex = 0, isTimerRunning = false, coachTone = CoachTone.WARM_FRIEND)
        )
        assertTrue(
            BodyDoubleBuddy.SAGE.statusLine(stepIndex = 1, isTimerRunning = true, coachTone = CoachTone.CALM_MINIMALIST)
                .contains("Sage")
        )

        val now = System.currentTimeMillis()
        val wins = listOf(
            WinRecordEntity(
                id = 1,
                taskTitle = "Wash dishes",
                completedSteps = 3,
                totalSteps = 4,
                focusedSeconds = 240,
                energyLevelName = "Exhausted",
                sourceLabel = "Curated Pack",
                timestampMillis = now,
                moodTag = "Relieved"
            ),
            WinRecordEntity(
                id = 2,
                taskTitle = "Reply to scary email",
                completedSteps = 4,
                totalSteps = 4,
                focusedSeconds = 300,
                energyLevelName = "Okay",
                sourceLabel = "Gemini AI",
                timestampMillis = now - 3_600_000L,
                moodTag = "Relieved"
            ),
            WinRecordEntity(
                id = 3,
                taskTitle = "Clear desk corner",
                completedSteps = 2,
                totalSteps = 3,
                focusedSeconds = 120,
                energyLevelName = "Okay",
                sourceLabel = "Offline Split",
                timestampMillis = now - 7_200_000L,
                moodTag = "Proud"
            )
        )

        val insight = WinsInsightCalculator.calculate(wins, nowMillis = now)
        assertNotNull(insight)
        assertEquals("Relieved", insight!!.topMoodLabel)
        assertEquals(2, insight.topMoodCount)
        assertEquals(2, insight.moodCounts["Relieved"])
        assertEquals(1, insight.moodCounts["Proud"])
        assertNotNull(insight.moodInsightLine)
        assertTrue(insight.moodInsightLine!!.contains("Relieved"))

        val state = TinyStepsUiState(
            wins = wins,
            winsSearchQuery = "email",
            selectedWinsMoodFilter = "Relieved"
        )
        assertEquals(1, state.filteredWins.size)
        assertEquals("Reply to scary email", state.filteredWins.first().taskTitle)
    }

    @Test
    fun quotaPlaybookThresholdsAndBrainDumpSortingWork() {
        val healthy = com.example.data.QuotaStatus(dailyLimit = 5, usedToday = 2)
        assertEquals(3, healthy.remaining)
        assertFalse(healthy.shouldShowSoftNudge)
        assertFalse(healthy.shouldUseEcoLiteAutomatically)
        assertFalse(healthy.canClaimGraceCredits)

        val nudge = com.example.data.QuotaStatus(dailyLimit = 5, usedToday = 4)
        assertEquals(1, nudge.remaining)
        assertTrue(nudge.shouldShowSoftNudge)
        assertTrue(nudge.shouldUseEcoLiteAutomatically)
        assertTrue(nudge.canClaimGraceCredits)

        val graced = nudge.copy(bonusGraceCredits = 3, graceClaimedToday = true)
        assertEquals(8, graced.effectiveLimit)
        assertEquals(4, graced.remaining)
        assertFalse(graced.canClaimGraceCredits)
        assertFalse(graced.shouldShowSoftNudge)

        val rambling = "I need to clean the kitchen sink, also need to email Alex about Friday, and buy cat food"
        assertTrue(HeuristicTaskSplitter.looksMultiItemBrainDump(rambling))
        val sorted = HeuristicTaskSplitter.sortBrainDump(rambling)
        assertNotNull(sorted)
        assertEquals("Clean the kitchen sink", sorted!!.first)
        assertEquals(2, sorted.second.size)
        assertFalse(HeuristicTaskSplitter.looksMultiItemBrainDump("Wash dishes"))
    }

    @Test
    fun dailyReminderFormattingAndTriggerWork() {
        assertEquals("9:30 AM", com.example.reminder.DailyCheckInScheduler.formatTime(9, 30))
        assertEquals("12:05 AM", com.example.reminder.DailyCheckInScheduler.formatTime(0, 5))
        assertEquals("12:00 PM", com.example.reminder.DailyCheckInScheduler.formatTime(12, 0))
        assertEquals("7:45 PM", com.example.reminder.DailyCheckInScheduler.formatTime(19, 45))

        val baseCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val futureLaterToday = com.example.reminder.DailyCheckInScheduler.nextTriggerMillis(11, 30, baseCal.timeInMillis)
        assertTrue(futureLaterToday > baseCal.timeInMillis)
        val futureTomorrow = com.example.reminder.DailyCheckInScheduler.nextTriggerMillis(9, 30, baseCal.timeInMillis)
        assertTrue(futureTomorrow > baseCal.timeInMillis + 20L * 3_600_000L)
    }

    @Test
    fun curatedLibraryUsesWholeWordBoundariesWithoutSubstringFalsePositives() {
        assertNull(CuratedChoreLibrary.findBestMatch("Start garden trellis", EnergyLevel.STEADY))
        assertNull(CuratedChoreLibrary.findBestMatch("Theater ticket booking", EnergyLevel.STEADY))
        assertNull(CuratedChoreLibrary.findBestMatch("Treadmill belt repair", EnergyLevel.STEADY))
        assertNull(CuratedChoreLibrary.findBestMatch("Apple cider vinegar recipe", EnergyLevel.STEADY))

        // True matches still work cleanly
        assertEquals("make_food", CuratedChoreLibrary.findBestMatch("Eat something quick", EnergyLevel.LOW_SPOON)?.first?.id)
        assertEquals("scary_email", CuratedChoreLibrary.findBestMatch("Reply to DM from Sarah", EnergyLevel.STEADY)?.first?.id)
    }

    @Test
    fun heuristicDomainClassificationAvoidsSubstringCollisions() {
        val (_, _, careerSteps) = HeuristicTaskSplitter.split("Create career roadmap", EnergyLevel.STEADY)
        val joined = careerSteps.joinToString(" ") { it.instruction }.lowercase()
        assertFalse("Should not misclassify 'career' as car/clean", joined.contains("trash bag"))
        assertFalse("Should not misclassify 'create' as eat/kitchen", joined.contains("stove"))

        val (_, _, emailSteps) = HeuristicTaskSplitter.split("Reply to scary client email", EnergyLevel.STEADY)
        assertTrue(
            "Should classify real email tasks as communication",
            emailSteps.any { it.instruction.contains("message", ignoreCase = true) || it.instruction.contains("reply", ignoreCase = true) }
        )
    }

    @Test
    fun winsInsightCalculatorProducesDistinctArabicWeekdayLabels() {
        val prevLocale = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar"))
            val now = System.currentTimeMillis()
            val win = WinRecordEntity(
                id = 10,
                taskTitle = "تنظيف المكتب",
                completedSteps = 3,
                totalSteps = 3,
                focusedSeconds = 180,
                energyLevelName = "Okay",
                sourceLabel = "Local",
                timestampMillis = now
            )
            val insight = WinsInsightCalculator.calculate(listOf(win), nowMillis = now)
            assertNotNull(insight)
            val labels = insight!!.last7Days.map { it.shortLabel }
            assertEquals(7, labels.size)
            assertTrue("Arabic weekday labels should not collapse to identical 'ال'", labels.toSet().size >= 4)
        } finally {
            java.util.Locale.setDefault(prevLocale)
        }
    }
}
