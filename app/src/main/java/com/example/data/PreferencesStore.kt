package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.AiModelConfig
import com.example.audio.SoundscapeType
import com.example.ui.theme.SanctuaryPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

private val Context.tinyStepsPrefs: DataStore<Preferences> by preferencesDataStore(name = "tinysteps_prefs")

data class UserSettings(
    val quotaStatus: QuotaStatus = QuotaStatus(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val selectedPalette: SanctuaryPalette = SanctuaryPalette.BOTANICAL_SAGE,
    val defaultSoundscape: SoundscapeType = SoundscapeType.OFF,
    val timerChimeEnabled: Boolean = true,
    val voiceReadAloudEnabled: Boolean = false,
    val reducedMotionEnabled: Boolean = false,
    val gentleHapticsEnabled: Boolean = true,
    val defaultStepMinutes: Int = 2,
    val autoStartNextStep: Boolean = false,
    val coachTone: CoachTone = CoachTone.WARM_FRIEND,
    val calmLargeTextEnabled: Boolean = false,
    val bodyDoubleBuddy: BodyDoubleBuddy = BodyDoubleBuddy.MILO,
    val hasCompletedSensorySetup: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 9,
    val dailyReminderMinute: Int = 30,
    val timerHalfwayCuesEnabled: Boolean = true,
    val pinnedPackKeys: Set<String> = emptySet(),
    val lastActiveMillis: Long = 0L,
    val showCleanSlateBanner: Boolean = false
)

class PreferencesStore(private val context: Context) {

    companion object {
        const val DEFAULT_DAILY_CLOUD_LIMIT = AiModelConfig.DEFAULT_DAILY_LIMIT
        const val GRACE_CREDITS_AMOUNT = AiModelConfig.GRACE_CREDITS_AMOUNT
        private const val COMEBACK_THRESHOLD_MILLIS = 3L * 24L * 60L * 60L * 1000L // 3 days
        const val WIDGET_PREFS_NAME = "tinysteps_widget_cache"
        const val WIDGET_KEY_PEBBLES = "widget_pebble_count"
        const val WIDGET_KEY_TASK_TITLE = "widget_active_task_title"
        const val WIDGET_KEY_STEP_TEXT = "widget_active_step_text"
        const val WIDGET_KEY_HAS_SESSION = "widget_has_active_session"

        private val KEY_QUOTA_DATE = stringPreferencesKey("quota_date")
        private val KEY_QUOTA_USED = intPreferencesKey("quota_used")
        private val KEY_QUOTA_BONUS_GRACE = intPreferencesKey("quota_bonus_grace")
        private val KEY_QUOTA_GRACE_CLAIMED = booleanPreferencesKey("quota_grace_claimed")
        private val KEY_QUOTA_ECO_LITE = booleanPreferencesKey("quota_eco_lite")
        private val KEY_QUOTA_CASCADE_COUNT = intPreferencesKey("quota_cascade_count")
        private val KEY_QUOTA_TEXT_SPLITS = intPreferencesKey("quota_text_splits")
        private val KEY_QUOTA_PHOTO_SPLITS = intPreferencesKey("quota_photo_splits")
        private val KEY_QUOTA_VOICE_SORTS = intPreferencesKey("quota_voice_sorts")
        private val KEY_OFFLINE_FIRST = booleanPreferencesKey("offline_first")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_PALETTE = stringPreferencesKey("sanctuary_palette")
        private val KEY_DEFAULT_SOUNDSCAPE = stringPreferencesKey("default_soundscape")
        private val KEY_TIMER_CHIME = booleanPreferencesKey("timer_chime_enabled")
        private val KEY_VOICE_READ_ALOUD = booleanPreferencesKey("voice_read_aloud_enabled")
        private val KEY_REDUCED_MOTION = booleanPreferencesKey("reduced_motion_enabled")
        private val KEY_GENTLE_HAPTICS = booleanPreferencesKey("gentle_haptics_enabled")
        private val KEY_DEFAULT_STEP_MINUTES = intPreferencesKey("default_step_minutes")
        private val KEY_AUTO_START_NEXT_STEP = booleanPreferencesKey("auto_start_next_step")
        private val KEY_COACH_TONE = stringPreferencesKey("coach_tone")
        private val KEY_CALM_LARGE_TEXT = booleanPreferencesKey("calm_large_text_enabled")
        private val KEY_BODY_DOUBLE_BUDDY = stringPreferencesKey("body_double_buddy")
        private val KEY_SENSORY_SETUP_DONE = booleanPreferencesKey("sensory_setup_done")
        private val KEY_DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        private val KEY_DAILY_REMINDER_HOUR = intPreferencesKey("daily_reminder_hour")
        private val KEY_DAILY_REMINDER_MINUTE = intPreferencesKey("daily_reminder_minute")
        private val KEY_TIMER_HALFWAY_CUES = booleanPreferencesKey("timer_halfway_cues_enabled")
        private val KEY_PINNED_PACK_KEYS = stringSetPreferencesKey("pinned_pack_keys")
        private val KEY_ACTIVE_SESSION_JSON = stringPreferencesKey("active_session_json")
        private val KEY_LAST_ACTIVE = longPreferencesKey("last_active_millis")
        private val KEY_COMEBACK_DISMISSED = booleanPreferencesKey("comeback_dismissed")
    }

    val settingsFlow: Flow<UserSettings> = context.tinyStepsPrefs.data.map { prefs ->
        val todayKey = currentLocalDateKey()
        val storedDate = prefs[KEY_QUOTA_DATE]
        val isSameDay = storedDate == todayKey
        val usedToday = if (isSameDay) prefs[KEY_QUOTA_USED] ?: 0 else 0
        val bonusGrace = if (isSameDay) prefs[KEY_QUOTA_BONUS_GRACE] ?: 0 else 0
        val graceClaimed = if (isSameDay) prefs[KEY_QUOTA_GRACE_CLAIMED] ?: false else false
        val cascadeCount = if (isSameDay) prefs[KEY_QUOTA_CASCADE_COUNT] ?: 0 else 0
        val textSplitsToday = if (isSameDay) prefs[KEY_QUOTA_TEXT_SPLITS] ?: 0 else 0
        val photoSplitsToday = if (isSameDay) prefs[KEY_QUOTA_PHOTO_SPLITS] ?: 0 else 0
        val voiceSortsToday = if (isSameDay) prefs[KEY_QUOTA_VOICE_SORTS] ?: 0 else 0
        val ecoLiteMode = prefs[KEY_QUOTA_ECO_LITE] ?: false
        val offlineFirst = prefs[KEY_OFFLINE_FIRST] ?: false
        val theme = prefs[KEY_THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: ThemeMode.SYSTEM
        val palette = prefs[KEY_PALETTE]?.let {
            runCatching { SanctuaryPalette.valueOf(it) }.getOrNull()
        } ?: SanctuaryPalette.BOTANICAL_SAGE
        val soundscape = prefs[KEY_DEFAULT_SOUNDSCAPE]?.let {
            runCatching { SoundscapeType.valueOf(it) }.getOrNull()
        } ?: SoundscapeType.OFF
        val timerChime = prefs[KEY_TIMER_CHIME] ?: true
        val voiceReadAloud = prefs[KEY_VOICE_READ_ALOUD] ?: false
        val reducedMotion = prefs[KEY_REDUCED_MOTION] ?: false
        val gentleHaptics = prefs[KEY_GENTLE_HAPTICS] ?: true
        val defaultMinutes = (prefs[KEY_DEFAULT_STEP_MINUTES] ?: 2).coerceIn(1, 5)
        val autoStartNext = prefs[KEY_AUTO_START_NEXT_STEP] ?: false
        val tone = prefs[KEY_COACH_TONE]?.let {
            runCatching { CoachTone.valueOf(it) }.getOrNull()
        } ?: CoachTone.WARM_FRIEND
        val calmLargeText = prefs[KEY_CALM_LARGE_TEXT] ?: false
        val buddy = prefs[KEY_BODY_DOUBLE_BUDDY]?.let {
            runCatching { BodyDoubleBuddy.valueOf(it) }.getOrNull()
        } ?: BodyDoubleBuddy.MILO
        val pinnedPacks = prefs[KEY_PINNED_PACK_KEYS] ?: emptySet()
        val lastActive = prefs[KEY_LAST_ACTIVE] ?: 0L
        val dismissed = prefs[KEY_COMEBACK_DISMISSED] ?: false
        val sensorySetupDone = prefs[KEY_SENSORY_SETUP_DONE] ?: (lastActive > 0L)
        val reminderEnabled = prefs[KEY_DAILY_REMINDER_ENABLED] ?: false
        val reminderHour = (prefs[KEY_DAILY_REMINDER_HOUR] ?: 9).coerceIn(0, 23)
        val reminderMinute = (prefs[KEY_DAILY_REMINDER_MINUTE] ?: 30).coerceIn(0, 59)
        val halfwayCues = prefs[KEY_TIMER_HALFWAY_CUES] ?: true

        val daysAway = if (lastActive > 0L) System.currentTimeMillis() - lastActive else 0L
        val showComeback = !dismissed && lastActive > 0L && daysAway >= COMEBACK_THRESHOLD_MILLIS

        UserSettings(
            quotaStatus = QuotaStatus(
                dailyLimit = DEFAULT_DAILY_CLOUD_LIMIT,
                usedToday = usedToday,
                resetTimestampMillis = nextLocalMidnightMillis(),
                preferOfflineFirst = offlineFirst,
                bonusGraceCredits = bonusGrace,
                graceClaimedToday = graceClaimed,
                ecoLiteMode = ecoLiteMode,
                fallbackCascadeCount = cascadeCount,
                textSplitsToday = textSplitsToday,
                photoSplitsToday = photoSplitsToday,
                voiceSortsToday = voiceSortsToday
            ),
            themeMode = theme,
            selectedPalette = palette,
            defaultSoundscape = soundscape,
            timerChimeEnabled = timerChime,
            voiceReadAloudEnabled = voiceReadAloud,
            reducedMotionEnabled = reducedMotion,
            gentleHapticsEnabled = gentleHaptics,
            defaultStepMinutes = defaultMinutes,
            autoStartNextStep = autoStartNext,
            coachTone = tone,
            calmLargeTextEnabled = calmLargeText,
            bodyDoubleBuddy = buddy,
            hasCompletedSensorySetup = sensorySetupDone,
            dailyReminderEnabled = reminderEnabled,
            dailyReminderHour = reminderHour,
            dailyReminderMinute = reminderMinute,
            timerHalfwayCuesEnabled = halfwayCues,
            pinnedPackKeys = pinnedPacks,
            lastActiveMillis = lastActive,
            showCleanSlateBanner = showComeback
        )
    }

    suspend fun getQuotaStatus(): QuotaStatus = settingsFlow.first().quotaStatus

    suspend fun consumeOneCloudSplit(kind: CloudUsageKind = CloudUsageKind.TASK_SPLIT) {
        val todayKey = currentLocalDateKey()
        context.tinyStepsPrefs.edit { prefs ->
            val sameDay = prefs[KEY_QUOTA_DATE] == todayKey
            val currentUsed = if (sameDay) prefs[KEY_QUOTA_USED] ?: 0 else 0
            val bonusGrace = if (sameDay) prefs[KEY_QUOTA_BONUS_GRACE] ?: 0 else 0
            val effectiveCap = DEFAULT_DAILY_CLOUD_LIMIT + bonusGrace
            prefs[KEY_QUOTA_DATE] = todayKey
            if (!sameDay) {
                prefs[KEY_QUOTA_BONUS_GRACE] = 0
                prefs[KEY_QUOTA_GRACE_CLAIMED] = false
                prefs[KEY_QUOTA_CASCADE_COUNT] = 0
                prefs[KEY_QUOTA_TEXT_SPLITS] = 0
                prefs[KEY_QUOTA_PHOTO_SPLITS] = 0
                prefs[KEY_QUOTA_VOICE_SORTS] = 0
            }
            prefs[KEY_QUOTA_USED] = (currentUsed + 1).coerceAtMost(effectiveCap)
            when (kind) {
                CloudUsageKind.TASK_SPLIT ->
                    prefs[KEY_QUOTA_TEXT_SPLITS] = (if (sameDay) prefs[KEY_QUOTA_TEXT_SPLITS] ?: 0 else 0) + 1
                CloudUsageKind.PHOTO_UNFREEZE ->
                    prefs[KEY_QUOTA_PHOTO_SPLITS] = (if (sameDay) prefs[KEY_QUOTA_PHOTO_SPLITS] ?: 0 else 0) + 1
                CloudUsageKind.BRAIN_DUMP_SORT ->
                    prefs[KEY_QUOTA_VOICE_SORTS] = (if (sameDay) prefs[KEY_QUOTA_VOICE_SORTS] ?: 0 else 0) + 1
            }
        }
    }

    suspend fun claimGraceCredits(): Boolean {
        val todayKey = currentLocalDateKey()
        var granted = false
        context.tinyStepsPrefs.edit { prefs ->
            val sameDay = prefs[KEY_QUOTA_DATE] == todayKey
            val alreadyClaimed = sameDay && (prefs[KEY_QUOTA_GRACE_CLAIMED] ?: false)
            if (!alreadyClaimed) {
                if (!sameDay) {
                    prefs[KEY_QUOTA_DATE] = todayKey
                    prefs[KEY_QUOTA_USED] = 0
                    prefs[KEY_QUOTA_CASCADE_COUNT] = 0
                    prefs[KEY_QUOTA_TEXT_SPLITS] = 0
                    prefs[KEY_QUOTA_PHOTO_SPLITS] = 0
                    prefs[KEY_QUOTA_VOICE_SORTS] = 0
                }
                val currentBonus = if (sameDay) prefs[KEY_QUOTA_BONUS_GRACE] ?: 0 else 0
                prefs[KEY_QUOTA_BONUS_GRACE] = currentBonus + GRACE_CREDITS_AMOUNT
                prefs[KEY_QUOTA_GRACE_CLAIMED] = true
                granted = true
            }
        }
        return granted
    }

    suspend fun recordFallbackCascade() {
        val todayKey = currentLocalDateKey()
        context.tinyStepsPrefs.edit { prefs ->
            val sameDay = prefs[KEY_QUOTA_DATE] == todayKey
            val current = if (sameDay) prefs[KEY_QUOTA_CASCADE_COUNT] ?: 0 else 0
            prefs[KEY_QUOTA_DATE] = todayKey
            if (!sameDay) {
                prefs[KEY_QUOTA_USED] = 0
                prefs[KEY_QUOTA_BONUS_GRACE] = 0
                prefs[KEY_QUOTA_GRACE_CLAIMED] = false
                prefs[KEY_QUOTA_TEXT_SPLITS] = 0
                prefs[KEY_QUOTA_PHOTO_SPLITS] = 0
                prefs[KEY_QUOTA_VOICE_SORTS] = 0
            }
            prefs[KEY_QUOTA_CASCADE_COUNT] = current + 1
        }
    }

    suspend fun setEcoLiteMode(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_QUOTA_ECO_LITE] = enabled }
    }

    suspend fun setOfflineFirst(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_OFFLINE_FIRST] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.tinyStepsPrefs.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setPalette(palette: SanctuaryPalette) {
        context.tinyStepsPrefs.edit { it[KEY_PALETTE] = palette.name }
    }

    suspend fun setDefaultSoundscape(type: SoundscapeType) {
        context.tinyStepsPrefs.edit { it[KEY_DEFAULT_SOUNDSCAPE] = type.name }
    }

    suspend fun setTimerChimeEnabled(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_TIMER_CHIME] = enabled }
    }

    suspend fun setVoiceReadAloudEnabled(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_VOICE_READ_ALOUD] = enabled }
    }

    suspend fun setReducedMotionEnabled(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_REDUCED_MOTION] = enabled }
    }

    suspend fun setGentleHapticsEnabled(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_GENTLE_HAPTICS] = enabled }
    }

    suspend fun setDefaultStepMinutes(minutes: Int) {
        context.tinyStepsPrefs.edit { it[KEY_DEFAULT_STEP_MINUTES] = minutes.coerceIn(1, 5) }
    }

    suspend fun setAutoStartNextStep(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_AUTO_START_NEXT_STEP] = enabled }
    }

    suspend fun setCoachTone(tone: CoachTone) {
        context.tinyStepsPrefs.edit { it[KEY_COACH_TONE] = tone.name }
    }

    suspend fun setCalmLargeTextEnabled(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_CALM_LARGE_TEXT] = enabled }
    }

    suspend fun setBodyDoubleBuddy(buddy: BodyDoubleBuddy) {
        context.tinyStepsPrefs.edit { it[KEY_BODY_DOUBLE_BUDDY] = buddy.name }
    }

    suspend fun setSensorySetupCompleted(completed: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_SENSORY_SETUP_DONE] = completed }
    }

    suspend fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.tinyStepsPrefs.edit { prefs ->
            prefs[KEY_DAILY_REMINDER_ENABLED] = enabled
            prefs[KEY_DAILY_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[KEY_DAILY_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setTimerHalfwayCuesEnabled(enabled: Boolean) {
        context.tinyStepsPrefs.edit { it[KEY_TIMER_HALFWAY_CUES] = enabled }
    }

    suspend fun saveActiveSessionJson(json: String?) {
        context.tinyStepsPrefs.edit { prefs ->
            if (json.isNullOrBlank()) {
                prefs.remove(KEY_ACTIVE_SESSION_JSON)
            } else {
                prefs[KEY_ACTIVE_SESSION_JSON] = json
            }
        }
    }

    suspend fun getActiveSessionJson(): String? {
        return context.tinyStepsPrefs.data.first()[KEY_ACTIVE_SESSION_JSON]
    }

    fun updateWidgetCache(
        pebbleCount: Int,
        activeTaskTitle: String?,
        activeStepText: String?
    ) {
        context.getSharedPreferences(WIDGET_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(WIDGET_KEY_PEBBLES, pebbleCount)
            .putBoolean(WIDGET_KEY_HAS_SESSION, !activeTaskTitle.isNullOrBlank())
            .putString(WIDGET_KEY_TASK_TITLE, activeTaskTitle ?: "")
            .putString(WIDGET_KEY_STEP_TEXT, activeStepText ?: "")
            .apply()
    }

    suspend fun togglePinnedPackKey(key: String): Boolean {
        var nowPinned = false
        context.tinyStepsPrefs.edit { prefs ->
            val current = prefs[KEY_PINNED_PACK_KEYS]?.toMutableSet() ?: mutableSetOf()
            if (key in current) {
                current.remove(key)
                nowPinned = false
            } else {
                current.add(key)
                nowPinned = true
            }
            prefs[KEY_PINNED_PACK_KEYS] = current
        }
        return nowPinned
    }

    suspend fun removePinnedPackKey(key: String) {
        context.tinyStepsPrefs.edit { prefs ->
            val current = prefs[KEY_PINNED_PACK_KEYS]?.toMutableSet() ?: return@edit
            if (current.remove(key)) {
                prefs[KEY_PINNED_PACK_KEYS] = current
            }
        }
    }

    suspend fun markActiveNow() {
        context.tinyStepsPrefs.edit { prefs ->
            if ((prefs[KEY_LAST_ACTIVE] ?: 0L) == 0L) {
                if (prefs[KEY_SENSORY_SETUP_DONE] == null) {
                    prefs[KEY_SENSORY_SETUP_DONE] = false
                }
                prefs[KEY_LAST_ACTIVE] = System.currentTimeMillis()
            }
        }
    }

    suspend fun dismissCleanSlateBanner() {
        context.tinyStepsPrefs.edit { prefs ->
            prefs[KEY_COMEBACK_DISMISSED] = true
            prefs[KEY_LAST_ACTIVE] = System.currentTimeMillis()
        }
    }

    suspend fun recordSessionActivity() {
        context.tinyStepsPrefs.edit { prefs ->
            prefs[KEY_LAST_ACTIVE] = System.currentTimeMillis()
            prefs[KEY_COMEBACK_DISMISSED] = false
        }
    }

    private fun currentLocalDateKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun nextLocalMidnightMillis(): Long {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}
