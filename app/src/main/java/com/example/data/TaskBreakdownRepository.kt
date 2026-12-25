package com.example.data

import android.graphics.Bitmap
import com.example.ai.AiModelConfig
import com.example.ai.CloudBrainDumpSortOutcome
import com.example.ai.CloudSplitOutcome
import com.example.ai.CloudTaskSplitter
import com.example.ai.CuratedChoreLibrary
import com.example.ai.HeuristicTaskSplitter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class TaskBreakdownRepository(
    private val dao: TinyStepsDao,
    private val preferencesStore: PreferencesStore,
    private val networkMonitor: NetworkMonitor,
    private val cloudSplitter: CloudTaskSplitter = CloudTaskSplitter()
) {
    private data class CachedDedupeEntry(
        val result: BreakdownResult,
        val cachedAtMillis: Long
    )

    // 45-second fingerprint deduplication cache so accidental double-taps cost 0 extra tokens.
    private val recentDedupeCache = LinkedHashMap<String, CachedDedupeEntry>(8, 0.75f, true)

    val winsFlow: Flow<List<WinRecordEntity>> = dao.observeAllWins()
    val settingsFlow: Flow<UserSettings> = preferencesStore.settingsFlow
    val parkedThoughtsFlow: Flow<List<ParkedThoughtEntity>> = dao.observeParkedThoughts()
    val customPacksFlow: Flow<List<SavedCustomPack>> = dao.observeCustomPacks().map { list ->
        list.map { entity ->
            SavedCustomPack(
                id = entity.id,
                title = entity.title,
                encouragement = entity.encouragement,
                steps = deserializeSteps(entity.stepsJson),
                createdAtMillis = entity.createdAtMillis
            )
        }
    }

    /**
     * 5-Tier Graceful Quota Waterfall:
     * 1A. User-Saved Custom Chore Packs (0 tokens, instant, offline)
     * 1B. Curated Chore Library (0 tokens, instant, offline)
     * 1C. Local Room Semantic Cache (0 tokens, instant, offline)
     * 2.  Connectivity & Offline-First Check -> Smart Offline Heuristic
     * 3.  Daily User Quota Check -> Smart Offline Heuristic + non-blocking Quota Options
     * 4.  Cloud Gemini AI (gemini-4-hydrogen -> gemini-3.5-flash-lite failover)
     */
    suspend fun breakDownTask(
        rawInput: String,
        energyLevel: EnergyLevel,
        coachTone: CoachTone = CoachTone.WARM_FRIEND,
        forceCloudAi: Boolean = false
    ): BreakdownResult {
        val cleaned = rawInput.trim()
        val normalizedTitle = normalizeTitleOnly(cleaned)
        val cacheKey = normalizeKey(cleaned, energyLevel)

        if (!forceCloudAi) {
            // Tier 1A: User's own saved custom Chore Pack (0 AI tokens, instant!)
            dao.findCustomPackByNormalizedTitle(normalizedTitle)?.let { saved ->
                val parsed = deserializeSteps(saved.stepsJson)
                if (parsed.isNotEmpty()) {
                    return BreakdownResult(
                        taskTitle = saved.title,
                        encouragement = saved.encouragement,
                        steps = adaptSavedStepsForEnergy(parsed, energyLevel),
                        source = BreakdownSource.CustomSavedPack,
                        notice = QuotaNotice.None
                    )
                }
            }

            // Tier 1B: Match curated chore library
            CuratedChoreLibrary.findBestMatch(cleaned, energyLevel)?.let { (pack, steps) ->
                return BreakdownResult(
                    taskTitle = pack.title,
                    encouragement = pack.gentleEncouragement,
                    steps = steps,
                    source = BreakdownSource.CuratedLibrary,
                    notice = QuotaNotice.None
                )
            }

            // Tier 1C: Check Room cache for previously split custom tasks
            dao.findCachedBreakdown(cacheKey)?.let { cached ->
                val parsed = deserializeSteps(cached.stepsJson)
                if (parsed.isNotEmpty()) {
                    return BreakdownResult(
                        taskTitle = cached.taskTitle,
                        encouragement = cached.encouragement,
                        steps = parsed,
                        source = BreakdownSource.LocalCache,
                        notice = QuotaNotice.None
                    )
                }
            }
        }

        val quota = preferencesStore.getQuotaStatus()

        if (!networkMonitor.isOnline()) {
            val (title, encouragement, steps) = HeuristicTaskSplitter.split(cleaned, energyLevel)
            return BreakdownResult(
                taskTitle = title,
                encouragement = encouragement,
                steps = steps,
                source = BreakdownSource.OfflineHeuristic,
                notice = QuotaNotice.OfflineMode
            )
        }

        if (quota.preferOfflineFirst && !forceCloudAi) {
            val (title, encouragement, steps) = HeuristicTaskSplitter.split(cleaned, energyLevel)
            return BreakdownResult(
                taskTitle = title,
                encouragement = encouragement,
                steps = steps,
                source = BreakdownSource.OfflineHeuristic,
                notice = QuotaNotice.OfflineFirstEnabled
            )
        }

        if (quota.isExhausted) {
            val (title, encouragement, steps) = HeuristicTaskSplitter.split(cleaned, energyLevel)
            return BreakdownResult(
                taskTitle = title,
                encouragement = encouragement,
                steps = steps,
                source = BreakdownSource.OfflineHeuristic,
                notice = QuotaNotice.UserDailyLimitReached(quota.resetTimestampMillis)
            )
        }

        val dedupeFingerprint = "task:$cacheKey:${coachTone.name}"
        getFreshDedupe(dedupeFingerprint)?.let { return it }

        val preferEcoLite = quota.shouldUseEcoLiteAutomatically
        return when (val outcome = cloudSplitter.splitTask(cleaned, energyLevel, coachTone, preferEcoLite)) {
            is CloudSplitOutcome.Success -> {
                preferencesStore.consumeOneCloudSplit(CloudUsageKind.TASK_SPLIT)
                if (outcome.cascadedToLite) {
                    preferencesStore.recordFallbackCascade()
                }
                dao.saveCachedBreakdown(
                    CachedBreakdownEntity(
                        cacheKey = cacheKey,
                        taskTitle = outcome.taskTitle,
                        encouragement = outcome.encouragement,
                        stepsJson = serializeSteps(outcome.steps)
                    )
                )
                BreakdownResult(
                    taskTitle = outcome.taskTitle,
                    encouragement = outcome.encouragement,
                    steps = outcome.steps,
                    source = BreakdownSource.CloudAi,
                    notice = QuotaNotice.None
                ).also { putDedupe(dedupeFingerprint, it) }
            }

            is CloudSplitOutcome.TransientQuotaOrBusy -> {
                val (title, encouragement, steps) = HeuristicTaskSplitter.split(cleaned, energyLevel)
                BreakdownResult(
                    taskTitle = title,
                    encouragement = encouragement,
                    steps = steps,
                    source = BreakdownSource.OfflineHeuristic,
                    notice = QuotaNotice.CloudTemporarilyBusy(outcome.reason)
                )
            }

            is CloudSplitOutcome.NonTransientError -> {
                val (title, encouragement, steps) = HeuristicTaskSplitter.split(cleaned, energyLevel)
                BreakdownResult(
                    taskTitle = title,
                    encouragement = encouragement,
                    steps = steps,
                    source = BreakdownSource.OfflineHeuristic,
                    notice = QuotaNotice.CloudErrorFallback(outcome.reason)
                )
            }
        }
    }

    suspend fun breakDownFromPhoto(
        bitmap: Bitmap,
        optionalNote: String,
        energyLevel: EnergyLevel,
        coachTone: CoachTone = CoachTone.WARM_FRIEND,
        forceCloudAi: Boolean = false
    ): BreakdownResult {
        val quota = preferencesStore.getQuotaStatus()

        if (!networkMonitor.isOnline()) {
            val (title, encouragement, steps) = HeuristicTaskSplitter.splitPhotoFallback(optionalNote, energyLevel)
            return BreakdownResult(
                taskTitle = title,
                encouragement = encouragement,
                steps = steps,
                source = BreakdownSource.OfflineHeuristic,
                notice = QuotaNotice.OfflineMode
            )
        }

        if (quota.preferOfflineFirst && !forceCloudAi) {
            val (title, encouragement, steps) = HeuristicTaskSplitter.splitPhotoFallback(optionalNote, energyLevel)
            return BreakdownResult(
                taskTitle = title,
                encouragement = encouragement,
                steps = steps,
                source = BreakdownSource.OfflineHeuristic,
                notice = QuotaNotice.OfflineFirstEnabled
            )
        }

        if (quota.isExhausted) {
            val (title, encouragement, steps) = HeuristicTaskSplitter.splitPhotoFallback(optionalNote, energyLevel)
            return BreakdownResult(
                taskTitle = title,
                encouragement = encouragement,
                steps = steps,
                source = BreakdownSource.OfflineHeuristic,
                notice = QuotaNotice.UserDailyLimitReached(quota.resetTimestampMillis)
            )
        }

        val photoFingerprint = "photo:${bitmap.width}x${bitmap.height}:${normalizeTitleOnly(optionalNote)}:${energyLevel.name}"
        getFreshDedupe(photoFingerprint)?.let { return it }

        val preferEcoLite = quota.shouldUseEcoLiteAutomatically
        return when (val outcome = cloudSplitter.splitFromPhoto(bitmap, optionalNote, energyLevel, coachTone, preferEcoLite)) {
            is CloudSplitOutcome.Success -> {
                preferencesStore.consumeOneCloudSplit(CloudUsageKind.PHOTO_UNFREEZE)
                if (outcome.cascadedToLite) {
                    preferencesStore.recordFallbackCascade()
                }
                BreakdownResult(
                    taskTitle = outcome.taskTitle,
                    encouragement = outcome.encouragement,
                    steps = outcome.steps,
                    source = BreakdownSource.PhotoVisionAi,
                    notice = QuotaNotice.None
                ).also { putDedupe(photoFingerprint, it) }
            }

            is CloudSplitOutcome.TransientQuotaOrBusy -> {
                val (title, encouragement, steps) = HeuristicTaskSplitter.splitPhotoFallback(optionalNote, energyLevel)
                BreakdownResult(
                    taskTitle = title,
                    encouragement = encouragement,
                    steps = steps,
                    source = BreakdownSource.OfflineHeuristic,
                    notice = QuotaNotice.CloudTemporarilyBusy(outcome.reason)
                )
            }

            is CloudSplitOutcome.NonTransientError -> {
                val (title, encouragement, steps) = HeuristicTaskSplitter.splitPhotoFallback(optionalNote, energyLevel)
                BreakdownResult(
                    taskTitle = title,
                    encouragement = encouragement,
                    steps = steps,
                    source = BreakdownSource.OfflineHeuristic,
                    notice = QuotaNotice.CloudErrorFallback(outcome.reason)
                )
            }
        }
    }

    /**
     * Turns a messy rambling voice or text brain dump into one calm starting task
     * plus safely parked thoughts using a 3-tier waterfall (Cloud Primary -> Eco Lite -> Local).
     */
    suspend fun sortBrainDump(
        rawInput: String,
        coachTone: CoachTone = CoachTone.WARM_FRIEND
    ): BrainDumpSortResult? {
        val cleaned = rawInput.trim()
        if (cleaned.length < 18) return null
        val quota = preferencesStore.getQuotaStatus()

        val cloudResult = if (networkMonitor.isOnline() && !quota.preferOfflineFirst && !quota.isExhausted) {
            when (val outcome = cloudSplitter.sortBrainDump(cleaned, coachTone, quota.shouldUseEcoLiteAutomatically)) {
                is CloudBrainDumpSortOutcome.Success -> {
                    preferencesStore.consumeOneCloudSplit(CloudUsageKind.BRAIN_DUMP_SORT)
                    if (outcome.cascadedToLite) {
                        preferencesStore.recordFallbackCascade()
                    }
                    BrainDumpSortResult(
                        mainTask = outcome.mainTask,
                        parkedItems = outcome.parkedItems,
                        reassurance = outcome.reassurance,
                        usedCloudAi = true
                    )
                }
                is CloudBrainDumpSortOutcome.FallbackNeeded -> null
            }
        } else {
            null
        }

        val resolved = cloudResult ?: run {
            val (main, parked) = HeuristicTaskSplitter.sortBrainDump(cleaned) ?: return null
            BrainDumpSortResult(
                mainTask = main,
                parkedItems = parked,
                reassurance = "Parked ${parked.size} extra thought${if (parked.size == 1) "" else "s"} safely — just focus on this one.",
                usedCloudAi = false
            )
        }

        resolved.parkedItems.forEach { item ->
            dao.insertParkedThought(ParkedThoughtEntity(text = item))
        }
        return resolved
    }

    suspend fun claimGraceCredits(): Boolean = preferencesStore.claimGraceCredits()

    suspend fun setEcoLiteMode(enabled: Boolean) = preferencesStore.setEcoLiteMode(enabled)

    private fun getFreshDedupe(key: String): BreakdownResult? {
        val entry = synchronized(recentDedupeCache) { recentDedupeCache[key] } ?: return null
        val isFresh = (System.currentTimeMillis() - entry.cachedAtMillis) <= AiModelConfig.DEDUPE_CACHE_WINDOW_MS
        if (!isFresh) {
            synchronized(recentDedupeCache) { recentDedupeCache.remove(key) }
            return null
        }
        return entry.result
    }

    private fun putDedupe(key: String, result: BreakdownResult) {
        synchronized(recentDedupeCache) {
            recentDedupeCache[key] = CachedDedupeEntry(result, System.currentTimeMillis())
            while (recentDedupeCache.size > 12) {
                val eldest = recentDedupeCache.entries.firstOrNull()?.key ?: break
                recentDedupeCache.remove(eldest)
            }
        }
    }

    suspend fun saveAsCustomPack(
        title: String,
        encouragement: String,
        steps: List<MicroStep>
    ) {
        val cleanTitle = title.trim().ifBlank { "My Tiny Plan" }
        val normalized = normalizeTitleOnly(cleanTitle)
        val cleanSteps = steps.map {
            it.copy(
                instruction = it.originalInstruction.ifBlank { it.instruction },
                isCompleted = false,
                shrinkLevel = 0
            )
        }
        val existing = dao.findCustomPackByNormalizedTitle(normalized)
        dao.insertCustomPack(
            CustomChorePackEntity(
                id = existing?.id ?: 0,
                normalizedTitle = normalized,
                title = cleanTitle,
                encouragement = encouragement.ifBlank { "Your saved gentle rhythm — one tiny step at a time." },
                stepsJson = serializeSteps(cleanSteps)
            )
        )
    }

    suspend fun updateCustomPack(
        id: Long,
        title: String,
        encouragement: String,
        steps: List<MicroStep>
    ) {
        val cleanTitle = title.trim().ifBlank { "My Tiny Plan" }
        val cleanSteps = steps
            .mapNotNull { step ->
                val text = step.instruction.trim()
                if (text.isBlank()) null
                else step.copy(
                    instruction = text,
                    originalInstruction = text,
                    estimatedSeconds = step.estimatedSeconds.coerceIn(20, 600),
                    isCompleted = false,
                    shrinkLevel = 0
                )
            }
        if (cleanSteps.isEmpty()) return
        dao.insertCustomPack(
            CustomChorePackEntity(
                id = id,
                normalizedTitle = normalizeTitleOnly(cleanTitle),
                title = cleanTitle,
                encouragement = encouragement.ifBlank { "Your saved gentle rhythm — one tiny step at a time." },
                stepsJson = serializeSteps(cleanSteps)
            )
        )
    }

    suspend fun deleteCustomPack(id: Long) = dao.deleteCustomPack(id)

    fun startFromSavedPack(pack: SavedCustomPack, energyLevel: EnergyLevel): BreakdownResult {
        return BreakdownResult(
            taskTitle = pack.title,
            encouragement = pack.encouragement,
            steps = adaptSavedStepsForEnergy(pack.steps, energyLevel),
            source = BreakdownSource.CustomSavedPack,
            notice = QuotaNotice.None
        )
    }

    fun startOfflineHeuristic(rawInput: String, energyLevel: EnergyLevel): BreakdownResult {
        val (title, encouragement, steps) = HeuristicTaskSplitter.split(rawInput, energyLevel)
        return BreakdownResult(
            taskTitle = title,
            encouragement = encouragement,
            steps = steps,
            source = BreakdownSource.OfflineHeuristic,
            notice = QuotaNotice.None
        )
    }

    fun startFromChorePack(pack: ChorePack, energyLevel: EnergyLevel): BreakdownResult {
        return BreakdownResult(
            taskTitle = pack.title,
            encouragement = pack.gentleEncouragement,
            steps = CuratedChoreLibrary.buildStepsForPack(pack, energyLevel),
            source = BreakdownSource.CuratedLibrary,
            notice = QuotaNotice.None
        )
    }

    fun startFromManualChop(title: String, stepLines: List<String>, energyLevel: EnergyLevel): BreakdownResult {
        val cleanTitle = title.trim().ifBlank { "My Tiny Plan" }
        val steps = stepLines
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .map { line ->
                MicroStep(
                    instruction = line,
                    estimatedSeconds = energyLevel.stepDurationSeconds
                )
            }
        return BreakdownResult(
            taskTitle = cleanTitle,
            encouragement = "Your own words, your own pace. Start with just step one.",
            steps = steps,
            source = BreakdownSource.ManualChop,
            notice = QuotaNotice.None
        )
    }

    suspend fun recordWin(session: ActiveSession): Long? {
        if (session.completedCount <= 0) return null
        val id = dao.insertWin(
            WinRecordEntity(
                taskTitle = session.taskTitle,
                completedSteps = session.completedCount,
                totalSteps = session.totalSteps,
                focusedSeconds = session.focusedSecondsTotal,
                energyLevelName = session.energyLevel.displayName,
                sourceLabel = session.source.badgeLabel
            )
        )
        preferencesStore.recordSessionActivity()
        return id
    }

    suspend fun updateWinMood(winId: Long, moodTag: String) {
        dao.updateWinMood(winId, moodTag)
    }

    suspend fun recordParalysisRescueWin(actionLabel: String) {
        dao.insertWin(
            WinRecordEntity(
                taskTitle = "60s Freeze Rescue: ${actionLabel.take(40)}",
                completedSteps = 1,
                totalSteps = 1,
                focusedSeconds = 60,
                energyLevelName = EnergyLevel.LOW_SPOON.displayName,
                sourceLabel = "Paralysis Rescue"
            )
        )
        preferencesStore.recordSessionActivity()
    }

    suspend fun deleteWin(id: Long) = dao.deleteWin(id)

    suspend fun parkThought(text: String) {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return
        dao.insertParkedThought(ParkedThoughtEntity(text = cleaned))
    }

    suspend fun deleteParkedThought(id: Long) = dao.deleteParkedThought(id)

    suspend fun clearLocalCache() = dao.clearCache()

    suspend fun exportBackupJson(): String {
        val wins = dao.getAllWinsOnce()
        val packs = dao.getAllCustomPacksOnce()
        val parked = dao.getAllParkedThoughtsOnce()
        val root = JSONObject().apply {
            put("format", "tinysteps_backup_v2")
            put("exportedAtMillis", System.currentTimeMillis())
            put(
                "wins",
                JSONArray().apply {
                    wins.forEach { w ->
                        put(
                            JSONObject().apply {
                                put("taskTitle", w.taskTitle)
                                put("completedSteps", w.completedSteps)
                                put("totalSteps", w.totalSteps)
                                put("focusedSeconds", w.focusedSeconds)
                                put("energyLevelName", w.energyLevelName)
                                put("sourceLabel", w.sourceLabel)
                                put("timestampMillis", w.timestampMillis)
                                put("moodTag", w.moodTag)
                            }
                        )
                    }
                }
            )
            put(
                "customPacks",
                JSONArray().apply {
                    packs.forEach { p ->
                        put(
                            JSONObject().apply {
                                put("title", p.title)
                                put("encouragement", p.encouragement)
                                put("stepsJson", p.stepsJson)
                                put("createdAtMillis", p.createdAtMillis)
                            }
                        )
                    }
                }
            )
            put(
                "parkedThoughts",
                JSONArray().apply {
                    parked.forEach { thought ->
                        put(
                            JSONObject().apply {
                                put("text", thought.text)
                                put("createdAtMillis", thought.createdAtMillis)
                            }
                        )
                    }
                }
            )
        }
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String): Triple<Int, Int, Int> {
        val root = JSONObject(jsonText)
        val existingWins = dao.getAllWinsOnce()
        val existingWinKeys = existingWins.map { "${it.timestampMillis}:${it.taskTitle}" }.toMutableSet()

        var importedWins = 0
        val winsArr = root.optJSONArray("wins")
        if (winsArr != null) {
            for (i in 0 until winsArr.length()) {
                val obj = winsArr.optJSONObject(i) ?: continue
                val title = obj.optString("taskTitle").trim()
                val ts = obj.optLong("timestampMillis", System.currentTimeMillis())
                val key = "$ts:$title"
                if (title.isNotBlank() && key !in existingWinKeys) {
                    val completed = obj.optInt("completedSteps", 1).coerceAtLeast(1)
                    val total = obj.optInt("totalSteps", completed).coerceAtLeast(completed)
                    dao.insertWin(
                        WinRecordEntity(
                            taskTitle = title,
                            completedSteps = completed,
                            totalSteps = total,
                            focusedSeconds = obj.optInt("focusedSeconds", 60).coerceAtLeast(0),
                            energyLevelName = obj.optString("energyLevelName", "Okay"),
                            sourceLabel = obj.optString("sourceLabel", "Restored Backup"),
                            timestampMillis = ts,
                            moodTag = obj.optString("moodTag", "")
                        )
                    )
                    existingWinKeys.add(key)
                    importedWins++
                }
            }
        }

        var importedPacks = 0
        val packsArr = root.optJSONArray("customPacks")
        if (packsArr != null) {
            for (i in 0 until packsArr.length()) {
                val obj = packsArr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                val stepsJson = obj.optString("stepsJson")
                val parsedSteps = deserializeSteps(stepsJson)
                if (title.isNotBlank() && parsedSteps.isNotEmpty()) {
                    val normalized = normalizeTitleOnly(title)
                    val existing = dao.findCustomPackByNormalizedTitle(normalized)
                    dao.insertCustomPack(
                        CustomChorePackEntity(
                            id = existing?.id ?: 0L,
                            normalizedTitle = normalized,
                            title = title,
                            encouragement = obj.optString(
                                "encouragement",
                                "Your saved gentle rhythm — one tiny step at a time."
                            ),
                            stepsJson = serializeSteps(parsedSteps),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                    importedPacks++
                }
            }
        }

        val existingThoughts = dao.getAllParkedThoughtsOnce()
        val existingThoughtTexts = existingThoughts.map { it.text.trim().lowercase(Locale.ROOT) }.toMutableSet()
        var importedThoughts = 0
        val thoughtsArr = root.optJSONArray("parkedThoughts")
        if (thoughtsArr != null) {
            for (i in 0 until thoughtsArr.length()) {
                val obj = thoughtsArr.optJSONObject(i) ?: continue
                val text = obj.optString("text").trim()
                val norm = text.lowercase(Locale.ROOT)
                if (text.isNotBlank() && norm !in existingThoughtTexts) {
                    dao.insertParkedThought(
                        ParkedThoughtEntity(
                            text = text,
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                    existingThoughtTexts.add(norm)
                    importedThoughts++
                }
            }
        }

        return Triple(importedWins, importedPacks, importedThoughts)
    }

    private fun adaptSavedStepsForEnergy(steps: List<MicroStep>, energyLevel: EnergyLevel): List<MicroStep> {
        val fresh = steps.map {
            MicroStep(
                instruction = it.instruction,
                estimatedSeconds = if (energyLevel == EnergyLevel.LOW_SPOON) {
                    it.estimatedSeconds.coerceAtMost(90)
                } else {
                    it.estimatedSeconds
                },
                gentleTip = it.gentleTip
            )
        }
        return if (energyLevel == EnergyLevel.LOW_SPOON && fresh.firstOrNull()?.estimatedSeconds ?: 120 > 45) {
            listOf(
                MicroStep(
                    instruction = "Take one slow breath and glance at step one — zero rush.",
                    estimatedSeconds = 30,
                    gentleTip = "Gentle low-spoon anchor."
                )
            ) + fresh
        } else {
            fresh
        }
    }

    private fun normalizeTitleOnly(raw: String): String =
        raw.lowercase(Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun normalizeKey(raw: String, energyLevel: EnergyLevel): String =
        "${energyLevel.name}:${normalizeTitleOnly(raw)}"

    private fun serializeSteps(steps: List<MicroStep>): String {
        val arr = JSONArray()
        steps.forEach { step ->
            arr.put(
                JSONObject().apply {
                    put("instruction", step.instruction)
                    put("estimatedSeconds", step.estimatedSeconds)
                    if (step.gentleTip != null) put("gentleTip", step.gentleTip)
                }
            )
        }
        return arr.toString()
    }

    private fun deserializeSteps(json: String): List<MicroStep> {
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val instruction = obj.optString("instruction")
                    if (instruction.isNotBlank()) {
                        add(
                            MicroStep(
                                instruction = instruction,
                                estimatedSeconds = obj.optInt("estimatedSeconds", 120),
                                gentleTip = obj.optString("gentleTip").takeIf { it.isNotBlank() }
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}
