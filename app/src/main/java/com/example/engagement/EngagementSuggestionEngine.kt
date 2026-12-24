package com.example.engagement

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import java.util.concurrent.TimeUnit

enum class SuggestionType {
    UPDATE_APP,
    RATE_APP,
    SHARE_APP
}

enum class SuggestionMoment {
    APP_START,
    ACTIVE_FOCUS,
    AFTER_RESCUE,
    POST_WIN_HOME,
    WINS_JAR_VIEW
}

data class PendingSuggestion(
    val type: SuggestionType,
    val latestVersionCode: Int? = null
)

/**
 * Low-frequency, calm suggestion selector that protects users from pop-up fatigue:
 * - Never interrupts app start, active focus steps, or grounding rescue flows.
 * - Enforces a strict 14-day global cooldown between ANY two suggestions.
 * - Caps Rate & Share at 2 lifetime asks with long backoff and permanent opt-out.
 * - Prompts for Update at most once per newer versionCode.
 */
object EngagementSuggestionEngine {

    val GLOBAL_MIN_COOLDOWN_MILLIS: Long = TimeUnit.DAYS.toMillis(14)
    val UPDATE_COOLDOWN_MILLIS: Long = TimeUnit.DAYS.toMillis(14)
    val RATE_FIRST_BACKOFF_MILLIS: Long = TimeUnit.DAYS.toMillis(45)
    val SHARE_FIRST_BACKOFF_MILLIS: Long = TimeUnit.DAYS.toMillis(30)

    const val MAX_LIFETIME_RATE_PROMPTS = 2
    const val MAX_LIFETIME_SHARE_PROMPTS = 2

    const val MIN_RATE_DAYS = 3
    const val MIN_RATE_OPENS = 3
    const val MIN_RATE_WINS = 5
    const val MIN_RATE_FULL_COMPLETIONS = 1

    const val MIN_SHARE_DAYS = 2
    const val MIN_SHARE_OPENS = 2
    const val MIN_SHARE_WINS = 3

    fun evaluateBestSuggestion(
        snapshot: EngagementSnapshot,
        moment: SuggestionMoment,
        currentVersionCode: Int,
        availableUpdateVersionCode: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): PendingSuggestion? {
        // Hard blocks: never interrupt cold start, active focus, or emotional rescue moments.
        if (moment == SuggestionMoment.APP_START ||
            moment == SuggestionMoment.ACTIVE_FOCUS ||
            moment == SuggestionMoment.AFTER_RESCUE
        ) {
            return null
        }

        // Strict global cooldown prevents stacked or repeated prompts across sessions.
        if (snapshot.lastSuggestionShownMillis > 0L &&
            (nowMillis - snapshot.lastSuggestionShownMillis) < GLOBAL_MIN_COOLDOWN_MILLIS
        ) {
            return null
        }

        // 1. Update suggestion — only if a genuinely newer Play Store version code is known.
        if (availableUpdateVersionCode != null &&
            availableUpdateVersionCode > currentVersionCode &&
            isUpdateEligible(snapshot.historyByType[SuggestionType.UPDATE_APP], availableUpdateVersionCode, nowMillis)
        ) {
            return PendingSuggestion(
                type = SuggestionType.UPDATE_APP,
                latestVersionCode = availableUpdateVersionCode
            )
        }

        // Rate & Share require a recent positive moment so we never ask when someone feels stuck.
        if (!snapshot.lastMomentWasPositive) return null

        // 2. Rate suggestion — only for genuinely happy, returning users.
        if (isRateEligible(snapshot, nowMillis)) {
            return PendingSuggestion(type = SuggestionType.RATE_APP)
        }

        // 3. Share suggestion — gentle alternative once user has felt momentum.
        if (isShareEligible(snapshot, nowMillis)) {
            return PendingSuggestion(type = SuggestionType.SHARE_APP)
        }

        return null
    }

    private fun isUpdateEligible(
        history: SuggestionHistory?,
        availableVersionCode: Int,
        nowMillis: Long
    ): Boolean {
        val h = history ?: SuggestionHistory()
        if (h.optedOut) return false
        if (h.lastIgnoredVersionCode >= availableVersionCode) return false
        if (h.lastDismissedMillis > 0L && (nowMillis - h.lastDismissedMillis) < UPDATE_COOLDOWN_MILLIS) {
            return false
        }
        return true
    }

    private fun isRateEligible(
        snapshot: EngagementSnapshot,
        nowMillis: Long
    ): Boolean {
        val h = snapshot.historyByType[SuggestionType.RATE_APP] ?: SuggestionHistory()
        if (h.accepted || h.optedOut) return false
        if (h.shownCount >= MAX_LIFETIME_RATE_PROMPTS) return false
        if (snapshot.distinctActiveDays < MIN_RATE_DAYS) return false
        if (snapshot.totalAppOpens < MIN_RATE_OPENS) return false
        if (snapshot.totalWinsBanked < MIN_RATE_WINS) return false
        if (snapshot.totalFullCompletions < MIN_RATE_FULL_COMPLETIONS) return false
        if (h.lastDismissedMillis > 0L && (nowMillis - h.lastDismissedMillis) < RATE_FIRST_BACKOFF_MILLIS) {
            return false
        }
        return true
    }

    private fun isShareEligible(
        snapshot: EngagementSnapshot,
        nowMillis: Long
    ): Boolean {
        val h = snapshot.historyByType[SuggestionType.SHARE_APP] ?: SuggestionHistory()
        if (h.accepted || h.optedOut) return false
        if (h.shownCount >= MAX_LIFETIME_SHARE_PROMPTS) return false
        if (snapshot.lastSuggestionType == SuggestionType.SHARE_APP) return false
        if (snapshot.distinctActiveDays < MIN_SHARE_DAYS) return false
        if (snapshot.totalAppOpens < MIN_SHARE_OPENS) return false
        if (snapshot.totalWinsBanked < MIN_SHARE_WINS) return false
        if (h.lastDismissedMillis > 0L && (nowMillis - h.lastDismissedMillis) < SHARE_FIRST_BACKOFF_MILLIS) {
            return false
        }
        return true
    }
}

object AppSuggestionActions {

    fun openPlayStoreListing(context: Context) {
        val pkg = context.packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun shareApp(context: Context, shareMessage: String) {
        val pkg = context.packageName
        val storeUrl = "https://play.google.com/store/apps/details?id=$pkg"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "$shareMessage\n$storeUrl")
        }
        val chooser = Intent.createChooser(sendIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
