package com.example

import com.example.engagement.EngagementSnapshot
import com.example.engagement.EngagementSuggestionEngine
import com.example.engagement.SuggestionHistory
import com.example.engagement.SuggestionMoment
import com.example.engagement.SuggestionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class EngagementSuggestionEngineTest {

    private val baseNow = TimeUnit.DAYS.toMillis(200)

    private fun happyReturningSnapshot(
        lastSuggestionShownMillis: Long = 0L,
        lastSuggestionType: SuggestionType? = null,
        lastMomentWasPositive: Boolean = true,
        historyByType: Map<SuggestionType, SuggestionHistory> = emptyMap(),
        days: Int = 5,
        opens: Int = 6,
        wins: Int = 8,
        fullCompletions: Int = 2
    ) = EngagementSnapshot(
        totalAppOpens = opens,
        distinctActiveDays = days,
        totalSessionsStarted = opens,
        totalStepsCompleted = wins * 2,
        totalWinsBanked = wins,
        totalFullCompletions = fullCompletions,
        lastMomentWasPositive = lastMomentWasPositive,
        lastSuggestionShownMillis = lastSuggestionShownMillis,
        lastSuggestionType = lastSuggestionType,
        historyByType = historyByType
    )

    @Test
    fun blocksPromptAtAppStartActiveFocusAndAfterRescue() {
        val snapshot = happyReturningSnapshot()

        assertNull(
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = snapshot,
                moment = SuggestionMoment.APP_START,
                currentVersionCode = 1,
                availableUpdateVersionCode = 2,
                nowMillis = baseNow
            )
        )
        assertNull(
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = snapshot,
                moment = SuggestionMoment.ACTIVE_FOCUS,
                currentVersionCode = 1,
                availableUpdateVersionCode = 2,
                nowMillis = baseNow
            )
        )
        assertNull(
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = snapshot,
                moment = SuggestionMoment.AFTER_RESCUE,
                currentVersionCode = 1,
                availableUpdateVersionCode = 2,
                nowMillis = baseNow
            )
        )
    }

    @Test
    fun enforcesGlobalFourteenDayCooldown() {
        val snapshot = happyReturningSnapshot(
            lastSuggestionShownMillis = baseNow - TimeUnit.DAYS.toMillis(13)
        )
        val result = EngagementSuggestionEngine.evaluateBestSuggestion(
            snapshot = snapshot,
            moment = SuggestionMoment.POST_WIN_HOME,
            currentVersionCode = 1,
            availableUpdateVersionCode = 2,
            nowMillis = baseNow
        )
        assertNull(result)
    }

    @Test
    fun blocksRateAndShareWhenLastMomentWasNotPositive() {
        val snapshot = happyReturningSnapshot(lastMomentWasPositive = false)
        val result = EngagementSuggestionEngine.evaluateBestSuggestion(
            snapshot = snapshot,
            moment = SuggestionMoment.POST_WIN_HOME,
            currentVersionCode = 1,
            availableUpdateVersionCode = null,
            nowMillis = baseNow
        )
        assertNull(result)
    }

    @Test
    fun suggestsUpdateOnlyForNewerVersionAndOncePerVersion() {
        val snapshot = happyReturningSnapshot()
        assertEquals(
            SuggestionType.UPDATE_APP,
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = snapshot,
                moment = SuggestionMoment.POST_WIN_HOME,
                currentVersionCode = 1,
                availableUpdateVersionCode = 2,
                nowMillis = baseNow
            )?.type
        )

        val ignoredSameVersion = happyReturningSnapshot(
            historyByType = mapOf(
                SuggestionType.UPDATE_APP to SuggestionHistory(lastIgnoredVersionCode = 2)
            ),
            wins = 1,
            fullCompletions = 0,
            days = 1,
            opens = 1
        )
        assertNull(
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = ignoredSameVersion,
                moment = SuggestionMoment.POST_WIN_HOME,
                currentVersionCode = 1,
                availableUpdateVersionCode = 2,
                nowMillis = baseNow
            )
        )
    }

    @Test
    fun enforcesRateThresholdsBackoffCapAndOptOut() {
        val tooEarly = happyReturningSnapshot(days = 2, opens = 2, wins = 2, fullCompletions = 0)
        assertNull(
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = tooEarly,
                moment = SuggestionMoment.POST_WIN_HOME,
                currentVersionCode = 1,
                nowMillis = baseNow
            )
        )

        val eligible = happyReturningSnapshot()
        assertEquals(
            SuggestionType.RATE_APP,
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = eligible,
                moment = SuggestionMoment.WINS_JAR_VIEW,
                currentVersionCode = 1,
                nowMillis = baseNow
            )?.type
        )

        val rateBackoff = happyReturningSnapshot(
            lastSuggestionShownMillis = baseNow - TimeUnit.DAYS.toMillis(20),
            lastSuggestionType = SuggestionType.RATE_APP,
            historyByType = mapOf(
                SuggestionType.RATE_APP to SuggestionHistory(
                    shownCount = 1,
                    lastDismissedMillis = baseNow - TimeUnit.DAYS.toMillis(20)
                )
            )
        )
        // Rate is still on 45-day backoff, so Share may be offered once global 14d cooldown cleared.
        assertEquals(
            SuggestionType.SHARE_APP,
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = rateBackoff,
                moment = SuggestionMoment.POST_WIN_HOME,
                currentVersionCode = 1,
                nowMillis = baseNow
            )?.type
        )

        val optedOutBoth = happyReturningSnapshot(
            historyByType = mapOf(
                SuggestionType.RATE_APP to SuggestionHistory(optedOut = true),
                SuggestionType.SHARE_APP to SuggestionHistory(optedOut = true)
            )
        )
        assertNull(
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = optedOutBoth,
                moment = SuggestionMoment.POST_WIN_HOME,
                currentVersionCode = 1,
                nowMillis = baseNow
            )
        )

        val cappedBoth = happyReturningSnapshot(
            historyByType = mapOf(
                SuggestionType.RATE_APP to SuggestionHistory(shownCount = 2),
                SuggestionType.SHARE_APP to SuggestionHistory(shownCount = 2)
            )
        )
        assertNull(
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = cappedBoth,
                moment = SuggestionMoment.POST_WIN_HOME,
                currentVersionCode = 1,
                nowMillis = baseNow
            )
        )
    }

    @Test
    fun avoidsConsecutiveShareSuggestions() {
        val snapshot = happyReturningSnapshot(
            lastSuggestionShownMillis = baseNow - TimeUnit.DAYS.toMillis(40),
            lastSuggestionType = SuggestionType.SHARE_APP,
            historyByType = mapOf(
                SuggestionType.RATE_APP to SuggestionHistory(accepted = true),
                SuggestionType.SHARE_APP to SuggestionHistory(
                    shownCount = 1,
                    lastDismissedMillis = baseNow - TimeUnit.DAYS.toMillis(40)
                )
            )
        )
        assertNull(
            EngagementSuggestionEngine.evaluateBestSuggestion(
                snapshot = snapshot,
                moment = SuggestionMoment.POST_WIN_HOME,
                currentVersionCode = 1,
                nowMillis = baseNow
            )
        )
    }
}
