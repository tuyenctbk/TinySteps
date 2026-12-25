package com.example.data

import java.util.UUID

enum class EnergyLevel(
    val displayName: String,
    val subtitle: String,
    val stepDurationSeconds: Int
) {
    LOW_SPOON("Exhausted", "30s anchor start", 90),
    STEADY("Okay", "Gentle 2-min steps", 120),
    READY("Ready", "Brisk 2-min flow", 120)
}

enum class CoachTone(
    val label: String,
    val subtitle: String,
    val aiPromptStyle: String
) {
    WARM_FRIEND(
        label = "Warm",
        subtitle = "Gentle, cozy, empathetic encouragement",
        aiPromptStyle = "Use a warm, compassionate best-friend tone with gentle reassurance."
    ),
    CALM_MINIMALIST(
        label = "Calm",
        subtitle = "Short, grounded, zero-fluff clarity",
        aiPromptStyle = "Use a quiet, minimalist, matter-of-fact tone with ultra-concise phrasing and zero fluff."
    ),
    PLAYFUL_SPARK(
        label = "Playful",
        subtitle = "Upbeat micro-quest energy and light sparkle",
        aiPromptStyle = "Use a light, playful, uplifting micro-quest tone that makes starting feel fun and low-stakes."
    );

    fun celebrationCopy(isFull: Boolean, pct: Int, completed: Int, total: Int): String = when (this) {
        WARM_FRIEND -> if (isFull) {
            "Every tiny pebble added up. Dropped gently into your Wins Jar!"
        } else {
            "You banked $pct% ($completed of $total tiny steps). Stopping while ahead builds real self-trust."
        }
        CALM_MINIMALIST -> if (isFull) {
            "All $total steps complete. Progress saved to your Wins Jar."
        } else {
            "$completed of $total steps logged ($pct%). Clean stopping point."
        }
        PLAYFUL_SPARK -> if (isFull) {
            "Boss fight cleared! Every single pebble is sparkling in your Wins Jar!"
        } else {
            "Side-quest win! You banked $completed of $total steps ($pct%) — momentum unlocked!"
        }
    }
}

val POST_WIN_MOOD_OPTIONS = listOf(
    "Lighter",
    "Relieved",
    "Proud",
    "Calm",
    "Still tired"
)

enum class BodyDoubleBuddy(
    val displayName: String,
    val shortLabel: String,
    val quietActivity: String,
    val checkInLines: List<String>
) {
    OFF(
        displayName = "Solo Quiet",
        shortLabel = "Off",
        quietActivity = "Working solo in total quiet",
        checkInLines = emptyList()
    ),
    MILO(
        displayName = "Milo",
        shortLabel = "Milo",
        quietActivity = "Milo is quietly tidying their desk alongside you",
        checkInLines = listOf(
            "I'm right here sorting my corner too — zero rush.",
            "Still working quietly beside you. One tiny pebble is plenty.",
            "Nice pace. I'll keep tidying over here while you do this step.",
            "Even 30 seconds of trying counts. We've got this together."
        )
    ),
    SAGE(
        displayName = "Sage",
        shortLabel = "Sage",
        quietActivity = "Sage is sipping warm tea and reading beside you",
        checkInLines = listOf(
            "Quiet tea break energy over here — steady and unhurried.",
            "No pressure to be fast. I'm keeping the room calm with you.",
            "Breathing easy while you take just this single step.",
            "You showed up, and that's the hardest door to open."
        )
    ),
    PIP(
        displayName = "Pip",
        shortLabel = "Pip",
        quietActivity = "Pip is watering tiny desk plants while you focus",
        checkInLines = listOf(
            "Misting my little fern while you chip away at this step!",
            "Tiny progress grows real roots — I'm cheering softly!",
            "Side-by-side focus mode: one tiny tap at a time.",
            "Look at us quietly getting things moving!"
        )
    );

    fun statusLine(stepIndex: Int, isTimerRunning: Boolean, coachTone: CoachTone): String {
        if (this == OFF) return quietActivity
        if (!isTimerRunning) return quietActivity
        if (checkInLines.isEmpty()) return quietActivity
        val base = checkInLines[stepIndex.coerceAtLeast(0) % checkInLines.size]
        return when (coachTone) {
            CoachTone.CALM_MINIMALIST -> "$displayName is here — steady, quiet focus."
            else -> base
        }
    }
}

enum class ChoreCategory(val label: String) {
    ALL("All"),
    SAVED("Saved by You"),
    HOME("Home"),
    CAREER("Work & Admin"),
    SELF_CARE("Self-Care"),
    STUDY("Study & Focus"),
    ERRANDS("Errands")
}

sealed interface BreakdownSource {
    val badgeLabel: String

    data object CustomSavedPack : BreakdownSource {
        override val badgeLabel: String = "Your Saved Pack • Instant"
    }

    data object CuratedLibrary : BreakdownSource {
        override val badgeLabel: String = "Curated Pack • Instant"
    }

    data object LocalCache : BreakdownSource {
        override val badgeLabel: String = "Saved Local Split"
    }

    data object CloudAi : BreakdownSource {
        override val badgeLabel: String = "Gemini AI Split"
    }

    data object PhotoVisionAi : BreakdownSource {
        override val badgeLabel: String = "Gemini Vision Split"
    }

    data object OfflineHeuristic : BreakdownSource {
        override val badgeLabel: String = "Smart Offline Split"
    }

    data object ManualChop : BreakdownSource {
        override val badgeLabel: String = "Your Custom Chop"
    }
}

sealed interface QuotaNotice {
    data object None : QuotaNotice
    data class UserDailyLimitReached(val resetMillis: Long) : QuotaNotice
    data class CloudTemporarilyBusy(val technicalDetail: String? = null) : QuotaNotice
    data object OfflineMode : QuotaNotice
    data object OfflineFirstEnabled : QuotaNotice
    data class CloudErrorFallback(val detail: String) : QuotaNotice
}

data class MicroStep(
    val id: String = UUID.randomUUID().toString(),
    val instruction: String,
    val estimatedSeconds: Int = 120,
    val gentleTip: String? = null,
    val isCompleted: Boolean = false,
    val shrinkLevel: Int = 0,
    val originalInstruction: String = instruction
)

data class BreakdownResult(
    val taskTitle: String,
    val encouragement: String,
    val steps: List<MicroStep>,
    val source: BreakdownSource,
    val notice: QuotaNotice = QuotaNotice.None
)

data class ChorePack(
    val id: String,
    val title: String,
    val category: ChoreCategory,
    val tagline: String,
    val keywords: List<String>,
    val lowSpoonAnchor: String,
    val steps: List<String>,
    val gentleEncouragement: String
)

data class SavedCustomPack(
    val id: Long,
    val title: String,
    val encouragement: String,
    val steps: List<MicroStep>,
    val createdAtMillis: Long
)

enum class CloudUsageKind {
    TASK_SPLIT,
    PHOTO_UNFREEZE,
    BRAIN_DUMP_SORT
}

data class BrainDumpSortResult(
    val mainTask: String,
    val parkedItems: List<String>,
    val reassurance: String,
    val usedCloudAi: Boolean
)

data class QuotaStatus(
    val dailyLimit: Int = 5,
    val usedToday: Int = 0,
    val resetTimestampMillis: Long = System.currentTimeMillis() + 3_600_000L,
    val preferOfflineFirst: Boolean = false,
    val bonusGraceCredits: Int = 0,
    val graceClaimedToday: Boolean = false,
    val ecoLiteMode: Boolean = false,
    val fallbackCascadeCount: Int = 0,
    val textSplitsToday: Int = 0,
    val photoSplitsToday: Int = 0,
    val voiceSortsToday: Int = 0
) {
    val effectiveLimit: Int get() = (dailyLimit + bonusGraceCredits).coerceAtLeast(1)
    val remaining: Int get() = (effectiveLimit - usedToday).coerceAtLeast(0)
    val isExhausted: Boolean get() = remaining <= 0
    val usageFraction: Float get() = (usedToday.toFloat() / effectiveLimit.toFloat()).coerceIn(0f, 1f)
    val shouldUseEcoLiteAutomatically: Boolean get() = ecoLiteMode || usageFraction >= 0.80f
    val shouldShowSoftNudge: Boolean get() = usageFraction >= 0.80f && remaining > 0 && !preferOfflineFirst
    val canClaimGraceCredits: Boolean get() = !graceClaimedToday && (usageFraction >= 0.80f || isExhausted)
}

object PinnedPackKeys {
    fun forCurated(id: String): String = "curated:$id"
    fun forCustom(id: Long): String = "custom:$id"
}

data class ActiveSession(
    val id: String = UUID.randomUUID().toString(),
    val taskTitle: String,
    val encouragement: String,
    val energyLevel: EnergyLevel,
    val steps: List<MicroStep>,
    val currentStepIndex: Int = 0,
    val source: BreakdownSource,
    val notice: QuotaNotice = QuotaNotice.None,
    val focusedSecondsTotal: Int = 0,
    val isSavedAsPack: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val completedCount: Int get() = steps.count { it.isCompleted }
    val totalSteps: Int get() = steps.size.coerceAtLeast(1)
    val incompleteCount: Int get() = steps.count { !it.isCompleted }
    val canSkipToLater: Boolean get() = incompleteCount > 1 && currentStepIndex in steps.indices
    val progressFraction: Float get() = completedCount.toFloat() / totalSteps.toFloat()
    val currentStep: MicroStep? get() = steps.getOrNull(currentStepIndex)

    /**
     * Moves the currently focused step to the end of the session queue and focuses the next
     * incomplete step so blocked steps never stall momentum.
     */
    fun skipCurrentStepToLater(): ActiveSession? {
        if (!canSkipToLater) return null
        val mutable = steps.toMutableList()
        val deferred = mutable.removeAt(currentStepIndex)
        mutable.add(deferred)
        val nextIdx = (currentStepIndex until mutable.lastIndex)
            .firstOrNull { !mutable[it].isCompleted }
            ?: mutable.indexOfFirst { !it.isCompleted }
        if (nextIdx == -1) return null
        return copy(steps = mutable, currentStepIndex = nextIdx)
    }
}

data class CelebrationSummary(
    val taskTitle: String,
    val completedSteps: Int,
    val totalSteps: Int,
    val focusedSeconds: Int,
    val isFullCompletion: Boolean,
    val message: String,
    val unlockedPaletteName: String? = null,
    val canSaveAsPack: Boolean = false,
    val isSavedAsPack: Boolean = false,
    val sessionStepsForSave: List<MicroStep> = emptyList(),
    val encouragementForSave: String = "",
    val recordedWinId: Long? = null,
    val selectedMood: String? = null,
    val energyLabel: String = ""
)
