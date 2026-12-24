package com.example.engagement

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppEventType(val key: String) {
    APP_OPEN("app_open"),
    SESSION_STARTED("session_started"),
    STEP_COMPLETED("step_completed"),
    WIN_BANKED("win_banked"),
    FULL_TASK_COMPLETED("full_task_completed"),
    RESCUE_COMPLETED("rescue_completed"),
    WIN_CARD_SHARED("win_card_shared"),
    SUGGESTION_SHOWN("suggestion_shown"),
    SUGGESTION_ACCEPTED("suggestion_accepted"),
    SUGGESTION_DISMISSED("suggestion_dismissed"),
    SUGGESTION_OPT_OUT("suggestion_opt_out")
}

data class AppEventRecord(
    val type: String,
    val timestampMillis: Long,
    val detail: String = ""
)

data class SuggestionHistory(
    val shownCount: Int = 0,
    val dismissCount: Int = 0,
    val accepted: Boolean = false,
    val optedOut: Boolean = false,
    val lastShownMillis: Long = 0L,
    val lastDismissedMillis: Long = 0L,
    val lastIgnoredVersionCode: Int = -1
)

data class EngagementSnapshot(
    val totalAppOpens: Int = 0,
    val distinctActiveDays: Int = 0,
    val totalSessionsStarted: Int = 0,
    val totalStepsCompleted: Int = 0,
    val totalWinsBanked: Int = 0,
    val totalFullCompletions: Int = 0,
    val lastMomentWasPositive: Boolean = false,
    val lastSuggestionShownMillis: Long = 0L,
    val lastSuggestionType: SuggestionType? = null,
    val historyByType: Map<SuggestionType, SuggestionHistory> = emptyMap(),
    val recentEvents: List<AppEventRecord> = emptyList()
)

/**
 * Privacy-first, 100% local event logger and engagement tracker.
 * Stores a bounded ring buffer of app events plus aggregate counters on-device
 * in SharedPreferences — zero third-party analytics SDKs and zero PII sent off-device.
 */
class AppEventTracker(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recordEvent(
        type: AppEventType,
        detail: String = "",
        nowMillis: Long = System.currentTimeMillis(),
        markPositiveMoment: Boolean? = null
    ) {
        val editor = prefs.edit()
        when (type) {
            AppEventType.APP_OPEN -> {
                val opens = prefs.getInt(KEY_APP_OPENS, 0) + 1
                editor.putInt(KEY_APP_OPENS, opens)
                val today = formatDayIso(nowMillis)
                if (prefs.getString(KEY_LAST_ACTIVE_DAY, null) != today) {
                    editor.putString(KEY_LAST_ACTIVE_DAY, today)
                    editor.putInt(KEY_DISTINCT_DAYS, prefs.getInt(KEY_DISTINCT_DAYS, 0) + 1)
                }
            }
            AppEventType.SESSION_STARTED -> {
                editor.putInt(KEY_SESSIONS_STARTED, prefs.getInt(KEY_SESSIONS_STARTED, 0) + 1)
            }
            AppEventType.STEP_COMPLETED -> {
                editor.putInt(KEY_STEPS_COMPLETED, prefs.getInt(KEY_STEPS_COMPLETED, 0) + 1)
            }
            AppEventType.WIN_BANKED -> {
                editor.putInt(KEY_WINS_BANKED, prefs.getInt(KEY_WINS_BANKED, 0) + 1)
            }
            AppEventType.FULL_TASK_COMPLETED -> {
                editor.putInt(KEY_FULL_COMPLETIONS, prefs.getInt(KEY_FULL_COMPLETIONS, 0) + 1)
            }
            AppEventType.RESCUE_COMPLETED -> {
                // Rescue means the user needed grounding support — avoid immediately nagging them.
                editor.putBoolean(KEY_LAST_MOMENT_POSITIVE, false)
            }
            else -> Unit
        }
        if (markPositiveMoment != null) {
            editor.putBoolean(KEY_LAST_MOMENT_POSITIVE, markPositiveMoment)
        }
        appendRecentEvent(editor, AppEventRecord(type.key, nowMillis, detail.take(64)))
        editor.apply()
    }

    fun recordSuggestionShown(
        type: SuggestionType,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val prefix = type.name.lowercase()
        val editor = prefs.edit()
        editor.putLong(KEY_LAST_SUGGESTION_SHOWN, nowMillis)
        editor.putString(KEY_LAST_SUGGESTION_TYPE, type.name)
        editor.putInt("${prefix}_shown_count", prefs.getInt("${prefix}_shown_count", 0) + 1)
        editor.putLong("${prefix}_last_shown", nowMillis)
        appendRecentEvent(editor, AppEventRecord(AppEventType.SUGGESTION_SHOWN.key, nowMillis, type.name))
        editor.apply()
    }

    fun recordSuggestionAccepted(
        type: SuggestionType,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val prefix = type.name.lowercase()
        val editor = prefs.edit()
        editor.putBoolean("${prefix}_accepted", true)
        appendRecentEvent(editor, AppEventRecord(AppEventType.SUGGESTION_ACCEPTED.key, nowMillis, type.name))
        editor.apply()
    }

    fun recordSuggestionDismissed(
        type: SuggestionType,
        ignoredVersionCode: Int? = null,
        permanentOptOut: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val prefix = type.name.lowercase()
        val editor = prefs.edit()
        editor.putInt("${prefix}_dismiss_count", prefs.getInt("${prefix}_dismiss_count", 0) + 1)
        editor.putLong("${prefix}_last_dismissed", nowMillis)
        if (ignoredVersionCode != null && type == SuggestionType.UPDATE_APP) {
            editor.putInt("${prefix}_ignored_version", ignoredVersionCode)
        }
        if (permanentOptOut) {
            editor.putBoolean("${prefix}_opt_out", true)
        }
        val eventType = if (permanentOptOut) AppEventType.SUGGESTION_OPT_OUT else AppEventType.SUGGESTION_DISMISSED
        appendRecentEvent(editor, AppEventRecord(eventType.key, nowMillis, type.name))
        editor.apply()
    }

    fun snapshot(): EngagementSnapshot {
        val lastTypeRaw = prefs.getString(KEY_LAST_SUGGESTION_TYPE, null)
        val lastType = lastTypeRaw?.let { raw -> SuggestionType.entries.firstOrNull { it.name == raw } }
        val histories = SuggestionType.entries.associateWith { type ->
            val p = type.name.lowercase()
            SuggestionHistory(
                shownCount = prefs.getInt("${p}_shown_count", 0),
                dismissCount = prefs.getInt("${p}_dismiss_count", 0),
                accepted = prefs.getBoolean("${p}_accepted", false),
                optedOut = prefs.getBoolean("${p}_opt_out", false),
                lastShownMillis = prefs.getLong("${p}_last_shown", 0L),
                lastDismissedMillis = prefs.getLong("${p}_last_dismissed", 0L),
                lastIgnoredVersionCode = prefs.getInt("${p}_ignored_version", -1)
            )
        }
        return EngagementSnapshot(
            totalAppOpens = prefs.getInt(KEY_APP_OPENS, 0),
            distinctActiveDays = prefs.getInt(KEY_DISTINCT_DAYS, 0),
            totalSessionsStarted = prefs.getInt(KEY_SESSIONS_STARTED, 0),
            totalStepsCompleted = prefs.getInt(KEY_STEPS_COMPLETED, 0),
            totalWinsBanked = prefs.getInt(KEY_WINS_BANKED, 0),
            totalFullCompletions = prefs.getInt(KEY_FULL_COMPLETIONS, 0),
            lastMomentWasPositive = prefs.getBoolean(KEY_LAST_MOMENT_POSITIVE, false),
            lastSuggestionShownMillis = prefs.getLong(KEY_LAST_SUGGESTION_SHOWN, 0L),
            lastSuggestionType = lastType,
            historyByType = histories,
            recentEvents = readRecentEvents()
        )
    }

    fun clearAllEvents() {
        prefs.edit().clear().apply()
    }

    private fun appendRecentEvent(editor: SharedPreferences.Editor, event: AppEventRecord) {
        val list = readRecentEvents().toMutableList()
        list.add(event)
        val trimmed = if (list.size > MAX_RECENT_EVENTS) {
            list.subList(list.size - MAX_RECENT_EVENTS, list.size)
        } else {
            list
        }
        val arr = JSONArray()
        trimmed.forEach { record ->
            arr.put(
                JSONObject().apply {
                    put("t", record.type)
                    put("ts", record.timestampMillis)
                    if (record.detail.isNotBlank()) put("d", record.detail)
                }
            )
        }
        editor.putString(KEY_RECENT_EVENTS, arr.toString())
    }

    private fun readRecentEvents(): List<AppEventRecord> {
        val raw = prefs.getString(KEY_RECENT_EVENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val type = obj.optString("t", "")
                    if (type.isBlank()) continue
                    add(
                        AppEventRecord(
                            type = type,
                            timestampMillis = obj.optLong("ts", 0L),
                            detail = obj.optString("d", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun formatDayIso(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    companion object {
        private const val PREFS_NAME = "tinysteps_engagement_events"
        private const val MAX_RECENT_EVENTS = 120
        private const val KEY_APP_OPENS = "app_opens"
        private const val KEY_LAST_ACTIVE_DAY = "last_active_day"
        private const val KEY_DISTINCT_DAYS = "distinct_days"
        private const val KEY_SESSIONS_STARTED = "sessions_started"
        private const val KEY_STEPS_COMPLETED = "steps_completed"
        private const val KEY_WINS_BANKED = "wins_banked"
        private const val KEY_FULL_COMPLETIONS = "full_completions"
        private const val KEY_LAST_MOMENT_POSITIVE = "last_moment_positive"
        private const val KEY_LAST_SUGGESTION_SHOWN = "last_suggestion_shown"
        private const val KEY_LAST_SUGGESTION_TYPE = "last_suggestion_type"
        private const val KEY_RECENT_EVENTS = "recent_events_json"
    }
}
