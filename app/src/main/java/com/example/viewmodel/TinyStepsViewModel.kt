package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.CuratedChoreLibrary
import com.example.ai.HeuristicTaskSplitter
import com.example.engagement.AppEventTracker
import com.example.engagement.AppEventType
import com.example.engagement.AppSuggestionActions
import com.example.engagement.EngagementSuggestionEngine
import com.example.engagement.PendingSuggestion
import com.example.engagement.SuggestionMoment
import com.example.engagement.SuggestionType
import com.example.audio.AmbientSoundscapeEngine
import com.example.audio.GentleChimePlayer
import com.example.audio.GentleHapticsPlayer
import com.example.audio.SoundscapeType
import com.example.audio.StepVoiceCoach
import com.example.data.ActiveSession
import com.example.data.BodyDoubleBuddy
import com.example.data.BreakdownResult
import com.example.data.BreakdownSource
import com.example.data.CelebrationSummary
import com.example.data.ChoreCategory
import com.example.data.ChorePack
import com.example.data.CoachTone
import com.example.data.EnergyLevel
import com.example.data.MicroStep
import com.example.data.NetworkMonitor
import com.example.data.ParkedThoughtEntity
import com.example.data.PinnedPackKeys
import com.example.data.PreferencesStore
import com.example.data.SavedCustomPack
import com.example.data.SessionSnapshotSerializer
import com.example.data.TaskBreakdownRepository
import com.example.data.TinyStepsDatabase
import com.example.data.UserSettings
import com.example.data.WinRecordEntity
import com.example.data.WinsInsightCalculator
import com.example.data.WinsRhythmInsight
import com.example.ui.theme.SanctuaryPalette
import com.example.ui.theme.ThemeMode
import com.example.reminder.DailyCheckInScheduler
import com.example.widget.TinyStepsWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab { UNFREEZE, PACKS, WINS_JAR }

data class TinyStepsUiState(
    val selectedTab: MainTab = MainTab.UNFREEZE,
    val taskInput: String = "",
    val attachedPhoto: Bitmap? = null,
    val energyLevel: EnergyLevel = EnergyLevel.STEADY,
    val isBreakingDown: Boolean = false,
    val activeSession: ActiveSession? = null,
    val isInFocusMode: Boolean = false,
    val timerRemainingSeconds: Int = 120,
    val timerTotalSeconds: Int = 120,
    val isTimerRunning: Boolean = false,
    val activeSoundscape: SoundscapeType = SoundscapeType.OFF,
    val timerFinishedGentleChime: Boolean = false,
    val timerCueMessage: String? = null,
    val celebration: CelebrationSummary? = null,
    val showQuotaSheet: Boolean = false,
    val showManualChopSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showParalysisRescueSheet: Boolean = false,
    val showSensorySetupSheet: Boolean = false,
    val editingCustomPack: SavedCustomPack? = null,
    val libraryQuery: String = "",
    val selectedCategory: ChoreCategory = ChoreCategory.ALL,
    val winsSearchQuery: String = "",
    val selectedWinsMoodFilter: String? = null,
    val customPacks: List<SavedCustomPack> = emptyList(),
    val parkedThoughts: List<ParkedThoughtEntity> = emptyList(),
    val wins: List<WinRecordEntity> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val pendingSuggestion: PendingSuggestion? = null,
    val snackbarMessage: String? = null
) {
    val totalPebbles: Int
        get() = wins.sumOf { it.completedSteps }

    val winsInsight: WinsRhythmInsight?
        get() = WinsInsightCalculator.calculate(wins)

    val filteredWins: List<WinRecordEntity>
        get() {
            val q = winsSearchQuery.trim().lowercase()
            val moodFilter = selectedWinsMoodFilter
            return wins.filter { record ->
                val moodMatches = moodFilter.isNullOrBlank() ||
                    record.moodTag.equals(moodFilter, ignoreCase = true)
                val queryMatches = q.isBlank() ||
                    record.taskTitle.lowercase().contains(q) ||
                    record.energyLevelName.lowercase().contains(q) ||
                    record.moodTag.lowercase().contains(q) ||
                    record.sourceLabel.lowercase().contains(q)
                moodMatches && queryMatches
            }
        }

    val pinnedCustomPacks: List<SavedCustomPack>
        get() = customPacks.filter { PinnedPackKeys.forCustom(it.id) in settings.pinnedPackKeys }

    val pinnedCuratedPacks: List<ChorePack>
        get() = CuratedChoreLibrary.allPacks.filter { PinnedPackKeys.forCurated(it.id) in settings.pinnedPackKeys }

    val filteredCustomPacks: List<SavedCustomPack>
        get() {
            if (selectedCategory != ChoreCategory.ALL && selectedCategory != ChoreCategory.SAVED) {
                return emptyList()
            }
            val q = libraryQuery.trim().lowercase()
            return customPacks.filter { pack ->
                q.isBlank() ||
                    pack.title.lowercase().contains(q) ||
                    pack.steps.any { it.instruction.lowercase().contains(q) }
            }
        }

    val filteredPacks: List<ChorePack>
        get() {
            if (selectedCategory == ChoreCategory.SAVED) return emptyList()
            val q = libraryQuery.trim().lowercase()
            return CuratedChoreLibrary.allPacks.filter { pack ->
                val catMatch = selectedCategory == ChoreCategory.ALL || pack.category == selectedCategory
                val queryMatch = q.isBlank() ||
                    pack.title.lowercase().contains(q) ||
                    pack.tagline.lowercase().contains(q) ||
                    pack.keywords.any { it.contains(q) }
                catMatch && queryMatch
            }
        }
}

class TinyStepsViewModel(application: Application) : AndroidViewModel(application) {

    private val database = TinyStepsDatabase.getInstance(application)
    private val preferencesStore = PreferencesStore(application)
    private val networkMonitor = NetworkMonitor(application)
    private val repository = TaskBreakdownRepository(
        dao = database.dao(),
        preferencesStore = preferencesStore,
        networkMonitor = networkMonitor
    )
    private val soundscapeEngine = AmbientSoundscapeEngine()
    private val chimePlayer = GentleChimePlayer()
    private val hapticsPlayer = GentleHapticsPlayer(application)
    private val voiceCoach = StepVoiceCoach(application)
    private val eventTracker = AppEventTracker(application)
    private var availableUpdateVersionCode: Int? = null

    private val _uiState = MutableStateFlow(TinyStepsUiState())
    val uiState: StateFlow<TinyStepsUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var lastWidgetSignature: Triple<Int, String, String>? = null
    private var initialRestoreCompleted: Boolean = false
    private var deferredWidgetAction: String? = null

    init {
        eventTracker.recordEvent(AppEventType.APP_OPEN)
        viewModelScope.launch {
            val initialSettings = repository.settingsFlow.first()
            if (!initialSettings.hasCompletedSensorySetup) {
                _uiState.update { it.copy(showSensorySetupSheet = true) }
            }
            preferencesStore.markActiveNow()
            // Restore any auto-saved active session across process restarts
            preferencesStore.getActiveSessionJson()?.let { savedJson ->
                SessionSnapshotSerializer.fromJson(savedJson)?.let { snapshot ->
                    val currentStepSecs = snapshot.session.currentStep?.estimatedSeconds ?: 120
                    _uiState.update { state ->
                        if (state.activeSession == null) {
                            state.copy(
                                activeSession = snapshot.session,
                                timerTotalSeconds = maxOf(currentStepSecs, snapshot.timerRemainingSeconds),
                                timerRemainingSeconds = snapshot.timerRemainingSeconds
                            )
                        } else {
                            state
                        }
                    }
                    syncWidgetSnapshot()
                }
            }
            initialRestoreCompleted = true
            deferredWidgetAction?.let { action ->
                deferredWidgetAction = null
                handleWidgetAction(action)
            }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            repository.winsFlow.collect { wins ->
                _uiState.update { it.copy(wins = wins) }
                syncWidgetSnapshot()
            }
        }
        viewModelScope.launch {
            repository.customPacksFlow.collect { packs ->
                _uiState.update { it.copy(customPacks = packs) }
            }
        }
        viewModelScope.launch {
            repository.parkedThoughtsFlow.collect { thoughts ->
                _uiState.update { it.copy(parkedThoughts = thoughts) }
            }
        }
    }

    fun handleWidgetAction(action: String) {
        if (!initialRestoreCompleted && action == TinyStepsWidgetProvider.ACTION_RESUME) {
            deferredWidgetAction = action
            return
        }
        when (action) {
            TinyStepsWidgetProvider.ACTION_RESCUE -> {
                _uiState.update {
                    it.copy(
                        isInFocusMode = false,
                        selectedTab = MainTab.UNFREEZE,
                        showParalysisRescueSheet = true
                    )
                }
            }
            TinyStepsWidgetProvider.ACTION_RESUME -> {
                if (_uiState.value.activeSession != null) {
                    resumeExistingSession()
                } else {
                    _uiState.update { it.copy(selectedTab = MainTab.UNFREEZE, isInFocusMode = false) }
                }
            }
            else -> {
                _uiState.update { it.copy(selectedTab = MainTab.UNFREEZE, isInFocusMode = false) }
            }
        }
    }

    private fun persistActiveSession(session: ActiveSession?, remainingSeconds: Int) {
        viewModelScope.launch {
            val json = session?.let { SessionSnapshotSerializer.toJson(it, remainingSeconds) }
            preferencesStore.saveActiveSessionJson(json)
            syncWidgetSnapshot()
        }
    }

    private fun syncWidgetSnapshot() {
        val state = _uiState.value
        val active = state.activeSession
        val taskTitle = active?.taskTitle.orEmpty()
        val stepText = active?.currentStep?.instruction.orEmpty()
        val signature = Triple(state.totalPebbles, taskTitle, stepText)
        if (signature == lastWidgetSignature) return
        lastWidgetSignature = signature
        preferencesStore.updateWidgetCache(
            pebbleCount = state.totalPebbles,
            activeTaskTitle = active?.taskTitle,
            activeStepText = active?.currentStep?.instruction
        )
        TinyStepsWidgetProvider.requestUpdate(getApplication())
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab, isInFocusMode = false) }
    }

    fun updateTaskInput(value: String) {
        _uiState.update { it.copy(taskInput = value) }
    }

    fun onVoiceTranscriptReceived(transcript: String) {
        val cleaned = transcript.trim()
        if (cleaned.isBlank()) return
        _uiState.update { current ->
            val merged = if (current.taskInput.isBlank()) cleaned else "${current.taskInput.trim()}, $cleaned"
            current.copy(
                taskInput = merged,
                snackbarMessage = "Voice dump captured — tap Break Into Tiny Steps when ready!"
            )
        }
    }

    fun showTransientMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun selectEnergyLevel(level: EnergyLevel) {
        _uiState.update { it.copy(energyLevel = level) }
    }

    fun updateLibraryQuery(query: String) {
        _uiState.update { it.copy(libraryQuery = query) }
    }

    fun selectChoreCategory(category: ChoreCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun onPhotoBitmapCaptured(bitmap: Bitmap) {
        viewModelScope.launch {
            val scaled = withContext(Dispatchers.Default) { scaleBitmapSafely(bitmap, maxEdge = 1024) }
            _uiState.update {
                it.copy(
                    attachedPhoto = scaled,
                    snackbarMessage = "Photo ready — tap Unfreeze Photo whenever you're ready."
                )
            }
        }
    }

    fun onPhotoUriPicked(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) { decodeAndScaleUri(uri, maxEdge = 1024) }
            if (decoded != null) {
                _uiState.update {
                    it.copy(
                        attachedPhoto = decoded,
                        snackbarMessage = "Photo ready — tap Unfreeze Photo whenever you're ready."
                    )
                }
            } else {
                _uiState.update {
                    it.copy(snackbarMessage = "Could not load that photo — try another image or type your task.")
                }
            }
        }
    }

    fun clearAttachedPhoto() {
        _uiState.update { it.copy(attachedPhoto = null) }
    }

    fun breakDownCurrentInput(forceCloudAi: Boolean = false) {
        val state = _uiState.value
        if (state.isBreakingDown) return
        val photo = state.attachedPhoto
        val raw = state.taskInput.trim()
        val energy = state.energyLevel

        if (photo != null) {
            viewModelScope.launch {
                _uiState.update { it.copy(isBreakingDown = true, celebration = null) }
                val result = repository.breakDownFromPhoto(
                    bitmap = photo,
                    optionalNote = raw,
                    energyLevel = energy,
                    coachTone = state.settings.coachTone,
                    forceCloudAi = forceCloudAi
                )
                _uiState.update { it.copy(attachedPhoto = null) }
                launchSessionFromResult(result, energy)
            }
            return
        }

        if (raw.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Type a task, use voice, or attach a photo!") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBreakingDown = true, celebration = null) }
            val result = repository.breakDownTask(
                rawInput = raw,
                energyLevel = energy,
                coachTone = state.settings.coachTone,
                forceCloudAi = forceCloudAi
            )
            launchSessionFromResult(result, energy)
        }
    }

    fun retryActiveSessionWithCloudAi() {
        val state = _uiState.value
        if (state.isBreakingDown) return
        val current = state.activeSession ?: return
        val tone = state.settings.coachTone
        viewModelScope.launch {
            _uiState.update { it.copy(showQuotaSheet = false, isBreakingDown = true) }
            val result = repository.breakDownTask(
                rawInput = current.taskTitle,
                energyLevel = current.energyLevel,
                coachTone = tone,
                forceCloudAi = true
            )
            launchSessionFromResult(result, current.energyLevel)
        }
    }

    fun startOfflineHeuristicNow() {
        val input = _uiState.value.taskInput.trim()
            .ifBlank { _uiState.value.activeSession?.taskTitle.orEmpty() }
            .ifBlank { "My next small task" }
        val energy = _uiState.value.energyLevel
        val result = repository.startOfflineHeuristic(input, energy)
        _uiState.update { it.copy(showQuotaSheet = false) }
        launchSessionFromResult(result, energy)
    }

    fun sortCurrentBrainDump() {
        val state = _uiState.value
        if (state.isBreakingDown) return
        val raw = state.taskInput.trim()
        if (raw.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBreakingDown = true) }
            val sorted = repository.sortBrainDump(raw, state.settings.coachTone)
            if (sorted == null) {
                _uiState.update {
                    it.copy(
                        isBreakingDown = false,
                        snackbarMessage = "Looks like a single task — tap Break Into Tiny Steps to start!"
                    )
                }
                return@launch
            }
            if (state.settings.gentleHapticsEnabled) {
                hapticsPlayer.playSoftStepTick()
            }
            val parkedCount = sorted.parkedItems.size
            _uiState.update {
                it.copy(
                    isBreakingDown = false,
                    taskInput = sorted.mainTask,
                    snackbarMessage = "${sorted.reassurance} ($parkedCount parked)"
                )
            }
        }
    }

    fun claimGraceCredits() {
        viewModelScope.launch {
            val granted = repository.claimGraceCredits()
            if (_uiState.value.settings.gentleHapticsEnabled && granted) {
                hapticsPlayer.playSoftStepTick()
            }
            _uiState.update {
                it.copy(
                    snackbarMessage = if (granted) {
                        "Added +${PreferencesStore.GRACE_CREDITS_AMOUNT} free Smart Splits for today — keep going gently."
                    } else {
                        "Today's bonus credits are already claimed — Instant Local Splits remain unlimited."
                    }
                )
            }
        }
    }

    fun setEcoLiteMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setEcoLiteMode(enabled)
            _uiState.update {
                it.copy(
                    snackbarMessage = if (enabled) {
                        "Eco Lite Mode on — using fast, lightweight splits to stretch today's allowance."
                    } else {
                        "Standard Smart Splits turned back on."
                    }
                )
            }
        }
    }

    fun startChorePack(pack: ChorePack) {
        val energy = _uiState.value.energyLevel
        val result = repository.startFromChorePack(pack, energy)
        _uiState.update { it.copy(showQuotaSheet = false, taskInput = pack.title) }
        launchSessionFromResult(result, energy)
    }

    fun startSavedCustomPack(pack: SavedCustomPack) {
        val energy = _uiState.value.energyLevel
        val result = repository.startFromSavedPack(pack, energy)
        _uiState.update { it.copy(showQuotaSheet = false, taskInput = pack.title) }
        launchSessionFromResult(result, energy, alreadySaved = true)
    }

    fun startManualChop(title: String, lines: List<String>) {
        if (lines.isEmpty()) return
        val energy = _uiState.value.energyLevel
        val result = repository.startFromManualChop(title, lines, energy)
        _uiState.update { it.copy(showManualChopSheet = false, showQuotaSheet = false) }
        launchSessionFromResult(result, energy)
    }

    fun repeatWinTask(title: String) {
        _uiState.update { it.copy(taskInput = title, selectedTab = MainTab.UNFREEZE) }
        breakDownCurrentInput()
    }

    fun saveCurrentSessionAsPack() {
        val session = _uiState.value.activeSession ?: return
        if (session.isSavedAsPack) return
        viewModelScope.launch {
            repository.saveAsCustomPack(
                title = session.taskTitle,
                encouragement = session.encouragement,
                steps = session.steps
            )
            val updated = _uiState.value.activeSession?.copy(isSavedAsPack = true)
            _uiState.update { state ->
                state.copy(
                    activeSession = updated,
                    snackbarMessage = "Saved \"${session.taskTitle}\" to Routines!"
                )
            }
            if (updated != null) {
                persistActiveSession(updated, _uiState.value.timerRemainingSeconds)
            }
        }
    }

    fun saveCelebrationAsPack() {
        val summary = _uiState.value.celebration ?: return
        if (summary.isSavedAsPack || summary.sessionStepsForSave.isEmpty()) return
        viewModelScope.launch {
            repository.saveAsCustomPack(
                title = summary.taskTitle,
                encouragement = summary.encouragementForSave,
                steps = summary.sessionStepsForSave
            )
            _uiState.update { state ->
                state.copy(
                    celebration = state.celebration?.copy(isSavedAsPack = true),
                    snackbarMessage = "Saved \"${summary.taskTitle}\" to Routines!"
                )
            }
        }
    }

    fun deleteCustomPack(id: Long) {
        viewModelScope.launch {
            repository.deleteCustomPack(id)
            preferencesStore.removePinnedPackKey(PinnedPackKeys.forCustom(id))
            _uiState.update { it.copy(snackbarMessage = "Removed saved routine.") }
        }
    }

    fun togglePinCuratedPack(pack: ChorePack) {
        viewModelScope.launch {
            val nowPinned = preferencesStore.togglePinnedPackKey(PinnedPackKeys.forCurated(pack.id))
            _uiState.update {
                it.copy(
                    snackbarMessage = if (nowPinned) {
                        "Pinned \"${pack.title}\" to Home!"
                    } else {
                        "Unpinned \"${pack.title}\" from Home."
                    }
                )
            }
        }
    }

    fun togglePinCustomPack(pack: SavedCustomPack) {
        viewModelScope.launch {
            val nowPinned = preferencesStore.togglePinnedPackKey(PinnedPackKeys.forCustom(pack.id))
            _uiState.update {
                it.copy(
                    snackbarMessage = if (nowPinned) {
                        "Pinned \"${pack.title}\" to Home!"
                    } else {
                        "Unpinned \"${pack.title}\" from Home."
                    }
                )
            }
        }
    }

    fun openCustomPackEditor(pack: SavedCustomPack) {
        _uiState.update { it.copy(editingCustomPack = pack) }
    }

    fun openNewCustomPackEditor() {
        val draft = SavedCustomPack(
            id = 0L,
            title = "",
            encouragement = "Your saved gentle rhythm — one tiny step at a time.",
            steps = listOf(
                MicroStep(instruction = "Take one slow breath and set up just the first item", estimatedSeconds = 60),
                MicroStep(instruction = "Spend 2 gentle minutes on the easiest tiny part", estimatedSeconds = 120)
            ),
            createdAtMillis = System.currentTimeMillis()
        )
        _uiState.update { it.copy(editingCustomPack = draft) }
    }

    fun dismissCustomPackEditor() {
        _uiState.update { it.copy(editingCustomPack = null) }
    }

    fun saveEditedCustomPack(id: Long, title: String, steps: List<MicroStep>) {
        val cleanSteps = steps.filter { it.instruction.isNotBlank() }
        if (cleanSteps.isEmpty()) return
        val encouragement = _uiState.value.editingCustomPack?.encouragement
            ?: "Your saved gentle rhythm — one tiny step at a time."
        viewModelScope.launch {
            repository.updateCustomPack(
                id = id,
                title = title,
                encouragement = encouragement,
                steps = cleanSteps
            )
            _uiState.update {
                it.copy(
                    editingCustomPack = null,
                    snackbarMessage = "Saved changes to \"${title.trim().ifBlank { "My Tiny Plan" }}\"."
                )
            }
        }
    }

    private fun launchSessionFromResult(
        result: BreakdownResult,
        energyLevel: EnergyLevel,
        alreadySaved: Boolean = result.source is BreakdownSource.CustomSavedPack
    ) {
        stopTimerInternal()
        val defaultMinutes = _uiState.value.settings.defaultStepMinutes.coerceIn(1, 5)
        val preferredStepSeconds = (defaultMinutes * 60).coerceIn(60, 300)
        val tunedSteps = result.steps.mapIndexed { idx, step ->
            val keepUltraShortAnchor = idx == 0 && energyLevel == EnergyLevel.LOW_SPOON && step.estimatedSeconds <= 45
            val keepCustomPackDuration = result.source is BreakdownSource.CustomSavedPack
            val keepTailoredDuration = defaultMinutes == 2 && (
                energyLevel == EnergyLevel.LOW_SPOON ||
                    result.source is BreakdownSource.CloudAi ||
                    result.source is BreakdownSource.PhotoVisionAi ||
                    step.estimatedSeconds <= 60
                )
            if (keepUltraShortAnchor || keepCustomPackDuration || keepTailoredDuration) {
                step
            } else {
                step.copy(estimatedSeconds = preferredStepSeconds)
            }
        }
        val firstDuration = tunedSteps.firstOrNull()?.estimatedSeconds ?: preferredStepSeconds
        val session = ActiveSession(
            taskTitle = result.taskTitle,
            encouragement = result.encouragement,
            energyLevel = energyLevel,
            steps = tunedSteps,
            currentStepIndex = 0,
            source = result.source,
            notice = result.notice,
            isSavedAsPack = alreadySaved
        )
        val defaultSound = _uiState.value.settings.defaultSoundscape
        soundscapeEngine.play(defaultSound)

        _uiState.update {
            it.copy(
                isBreakingDown = false,
                activeSession = session,
                isInFocusMode = true,
                timerTotalSeconds = firstDuration,
                timerRemainingSeconds = firstDuration,
                isTimerRunning = false,
                timerFinishedGentleChime = false,
                timerCueMessage = null,
                activeSoundscape = defaultSound,
                celebration = null
            )
        }
        persistActiveSession(session, firstDuration)
        eventTracker.recordEvent(AppEventType.SESSION_STARTED, detail = result.taskTitle)
        if (_uiState.value.settings.voiceReadAloudEnabled) {
            session.currentStep?.instruction?.let { voiceCoach.speak(it) }
        }
    }

    fun resumeExistingSession() {
        val session = _uiState.value.activeSession ?: return
        val stepSecs = session.currentStep?.estimatedSeconds ?: 120
        val defaultSound = _uiState.value.settings.defaultSoundscape
        val targetSound = if (_uiState.value.activeSoundscape == SoundscapeType.OFF && defaultSound != SoundscapeType.OFF) {
            soundscapeEngine.play(defaultSound)
            defaultSound
        } else {
            _uiState.value.activeSoundscape
        }
        if (_uiState.value.settings.showCleanSlateBanner) {
            viewModelScope.launch { preferencesStore.dismissCleanSlateBanner() }
        }
        _uiState.update {
            it.copy(
                isInFocusMode = true,
                timerTotalSeconds = maxOf(stepSecs, it.timerRemainingSeconds),
                timerRemainingSeconds = if (it.timerRemainingSeconds > 0) it.timerRemainingSeconds else stepSecs,
                timerCueMessage = null,
                activeSoundscape = targetSound
            )
        }
        if (_uiState.value.settings.voiceReadAloudEnabled) {
            session.currentStep?.instruction?.let { voiceCoach.speak(it) }
        }
    }

    fun exitFocusModeToHome() {
        stopTimerInternal()
        soundscapeEngine.stop()
        voiceCoach.stop()
        val state = _uiState.value
        persistActiveSession(state.activeSession, state.timerRemainingSeconds)
        _uiState.update {
            it.copy(
                isInFocusMode = false,
                isTimerRunning = false,
                timerCueMessage = null,
                activeSoundscape = SoundscapeType.OFF
            )
        }
    }

    fun sweepOldSessionCleanSlate() {
        stopTimerInternal()
        soundscapeEngine.stop()
        voiceCoach.stop()
        viewModelScope.launch {
            preferencesStore.dismissCleanSlateBanner()
        }
        persistActiveSession(null, 0)
        _uiState.update {
            it.copy(
                activeSession = null,
                isInFocusMode = false,
                isTimerRunning = false,
                timerCueMessage = null,
                activeSoundscape = SoundscapeType.OFF,
                taskInput = "",
                attachedPhoto = null,
                snackbarMessage = "Fresh slate ready. Zero guilt."
            )
        }
    }

    fun toggleTimer() {
        if (_uiState.value.isTimerRunning) {
            stopTimerInternal()
            _uiState.update { it.copy(isTimerRunning = false) }
            val s = _uiState.value
            persistActiveSession(s.activeSession, s.timerRemainingSeconds)
        } else {
            startTimerInternal()
        }
    }

    fun addOneMinute() {
        _uiState.update {
            it.copy(
                timerRemainingSeconds = it.timerRemainingSeconds + 60,
                timerTotalSeconds = maxOf(it.timerTotalSeconds, it.timerRemainingSeconds + 60),
                timerFinishedGentleChime = false,
                timerCueMessage = null
            )
        }
        val state = _uiState.value
        persistActiveSession(state.activeSession, state.timerRemainingSeconds)
    }

    private fun startTimerInternal() {
        timerJob?.cancel()
        if (_uiState.value.timerRemainingSeconds <= 0) {
            val reset = _uiState.value.activeSession?.currentStep?.estimatedSeconds ?: 120
            _uiState.update { it.copy(timerRemainingSeconds = reset, timerTotalSeconds = reset) }
        }
        _uiState.update { it.copy(isTimerRunning = true, timerFinishedGentleChime = false, timerCueMessage = null) }
        timerJob = viewModelScope.launch {
            var cueAutoClearTicks = 0
            while (true) {
                delay(1000L)
                val current = _uiState.value
                if (!current.isTimerRunning) break
                val nextRemaining = (current.timerRemainingSeconds - 1).coerceAtLeast(0)
                val updatedSession = current.activeSession?.let {
                    it.copy(focusedSecondsTotal = it.focusedSecondsTotal + 1)
                }
                if (nextRemaining == 0) {
                    if (current.settings.timerChimeEnabled) {
                        chimePlayer.playTimerChime()
                    }
                    if (current.settings.gentleHapticsEnabled) {
                        hapticsPlayer.playTimerCompletePulse()
                    }
                    if (current.settings.voiceReadAloudEnabled) {
                        voiceCoach.speak("Time is up. No rush — tap done when ready, or add one more minute.")
                    }
                    _uiState.update {
                        it.copy(
                            timerRemainingSeconds = 0,
                            isTimerRunning = false,
                            timerFinishedGentleChime = true,
                            timerCueMessage = null,
                            activeSession = updatedSession
                        )
                    }
                    persistActiveSession(updatedSession, 0)
                    break
                } else {
                    val total = current.timerTotalSeconds
                    val isHalfway = nextRemaining == (total / 2) && total >= 60
                    val isOneMinuteLeft = nextRemaining == 60 && total > 90
                    val triggeredCue = if (current.settings.timerHalfwayCuesEnabled) {
                        when {
                            isHalfway && isOneMinuteLeft -> "Halfway there — 1 minute left"
                            isOneMinuteLeft -> "1 minute left — gentle wrap-up"
                            isHalfway -> "Halfway there — steady pace"
                            else -> null
                        }
                    } else {
                        null
                    }
                    val newCue = when {
                        !current.settings.timerHalfwayCuesEnabled -> {
                            cueAutoClearTicks = 0
                            null
                        }
                        triggeredCue != null -> {
                            cueAutoClearTicks = 10
                            triggeredCue
                        }
                        cueAutoClearTicks > 0 -> {
                            cueAutoClearTicks--
                            if (cueAutoClearTicks == 0) null else current.timerCueMessage
                        }
                        else -> null
                    }
                    if (triggeredCue != null) {
                        if (current.settings.gentleHapticsEnabled) {
                            hapticsPlayer.playSoftStepTick()
                        }
                        if (current.settings.voiceReadAloudEnabled) {
                            voiceCoach.speak(
                                when {
                                    isHalfway && isOneMinuteLeft -> "Halfway through, one minute left."
                                    isOneMinuteLeft -> "One minute left, gently wrap up."
                                    else -> "Halfway through, nice steady pace."
                                }
                            )
                        }
                    }
                    _uiState.update {
                        it.copy(
                            timerRemainingSeconds = nextRemaining,
                            timerCueMessage = newCue,
                            activeSession = updatedSession
                        )
                    }
                }
            }
        }
    }

    private fun stopTimerInternal() {
        timerJob?.cancel()
        timerJob = null
    }

    fun selectSoundscape(type: SoundscapeType) {
        soundscapeEngine.play(type)
        _uiState.update { it.copy(activeSoundscape = type) }
    }

    fun toggleVoiceReadAloud() {
        val next = !_uiState.value.settings.voiceReadAloudEnabled
        viewModelScope.launch {
            preferencesStore.setVoiceReadAloudEnabled(next)
        }
        if (next) {
            _uiState.value.activeSession?.currentStep?.instruction?.let { voiceCoach.speak(it) }
        } else {
            voiceCoach.stop()
        }
    }

    fun speakCurrentStepNow() {
        val instruction = _uiState.value.activeSession?.currentStep?.instruction ?: return
        voiceCoach.speak(instruction)
    }

    fun shrinkCurrentStep() {
        val session = _uiState.value.activeSession ?: return
        val currentStep = session.currentStep ?: return
        val shrunk = HeuristicTaskSplitter.shrinkStep(currentStep)
        val updatedSteps = session.steps.toMutableList().apply {
            this[session.currentStepIndex] = shrunk
        }
        val updatedSession = session.copy(steps = updatedSteps)
        stopTimerInternal()
        _uiState.update {
            it.copy(
                activeSession = updatedSession,
                timerTotalSeconds = shrunk.estimatedSeconds,
                timerRemainingSeconds = shrunk.estimatedSeconds,
                isTimerRunning = false,
                timerFinishedGentleChime = false,
                timerCueMessage = null
            )
        }
        persistActiveSession(updatedSession, shrunk.estimatedSeconds)
        if (_uiState.value.settings.voiceReadAloudEnabled) {
            voiceCoach.speak(shrunk.instruction)
        }
    }

    fun splitCurrentStepInTwo() {
        val session = _uiState.value.activeSession ?: return
        val idx = session.currentStepIndex
        val currentStep = session.steps.getOrNull(idx) ?: return
        val (firstHalf, secondHalf) = HeuristicTaskSplitter.splitStepIntoTwo(currentStep)
        val updatedSteps = session.steps.toMutableList().apply {
            removeAt(idx)
            add(idx, secondHalf)
            add(idx, firstHalf)
        }
        val updatedSession = session.copy(
            steps = updatedSteps,
            currentStepIndex = idx
        )
        stopTimerInternal()
        if (_uiState.value.settings.gentleHapticsEnabled) {
            hapticsPlayer.playSoftStepTick()
        }
        _uiState.update {
            it.copy(
                activeSession = updatedSession,
                timerTotalSeconds = firstHalf.estimatedSeconds,
                timerRemainingSeconds = firstHalf.estimatedSeconds,
                isTimerRunning = false,
                timerFinishedGentleChime = false,
                timerCueMessage = null,
                snackbarMessage = "Split into 2 tinier steps — start with just the first half."
            )
        }
        persistActiveSession(updatedSession, firstHalf.estimatedSeconds)
        if (_uiState.value.settings.voiceReadAloudEnabled) {
            voiceCoach.speak(firstHalf.instruction)
        }
    }

    fun completeCurrentStep() {
        val session = _uiState.value.activeSession ?: return
        val idx = session.currentStepIndex
        if (idx !in session.steps.indices) return

        stopTimerInternal()
        val wasAlreadyCompleted = session.steps[idx].isCompleted
        if (!wasAlreadyCompleted) {
            eventTracker.recordEvent(AppEventType.STEP_COMPLETED)
        }
        val updatedSteps = session.steps.toMutableList().apply {
            this[idx] = this[idx].copy(isCompleted = true)
        }
        val nextIncompleteIdx = ((idx + 1) until updatedSteps.size)
            .firstOrNull { !updatedSteps[it].isCompleted }
            ?: updatedSteps.indexOfFirst { !it.isCompleted }

        if (nextIncompleteIdx == -1) {
            // Completed ALL micro-steps!
            val finishedSession = session.copy(steps = updatedSteps)
            finishAndCelebrate(finishedSession, isFull = true)
        } else {
            val nextStep = updatedSteps[nextIncompleteIdx]
            val nextSession = session.copy(
                steps = updatedSteps,
                currentStepIndex = nextIncompleteIdx
            )
            _uiState.update {
                it.copy(
                    activeSession = nextSession,
                    timerTotalSeconds = nextStep.estimatedSeconds,
                    timerRemainingSeconds = nextStep.estimatedSeconds,
                    isTimerRunning = false,
                    timerFinishedGentleChime = false,
                    timerCueMessage = null
                )
            }
            persistActiveSession(nextSession, nextStep.estimatedSeconds)
            if (_uiState.value.settings.voiceReadAloudEnabled) {
                voiceCoach.speak(nextStep.instruction)
            }
            if (_uiState.value.settings.autoStartNextStep) {
                startTimerInternal()
            }
        }
    }

    fun skipCurrentStepToLater() {
        val session = _uiState.value.activeSession ?: return
        val rotated = session.skipCurrentStepToLater() ?: return
        val nextStep = rotated.currentStep ?: return
        stopTimerInternal()
        if (_uiState.value.settings.gentleHapticsEnabled) {
            hapticsPlayer.playSoftStepTick()
        }
        _uiState.update {
            it.copy(
                activeSession = rotated,
                timerTotalSeconds = nextStep.estimatedSeconds,
                timerRemainingSeconds = nextStep.estimatedSeconds,
                isTimerRunning = false,
                timerFinishedGentleChime = false,
                timerCueMessage = null,
                snackbarMessage = "Tucked for later — let's try this step first."
            )
        }
        persistActiveSession(rotated, nextStep.estimatedSeconds)
        if (_uiState.value.settings.voiceReadAloudEnabled) {
            voiceCoach.speak(nextStep.instruction)
        }
    }

    fun parkDistractionThought(rawText: String) {
        val cleaned = rawText.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            repository.parkThought(cleaned)
            if (_uiState.value.settings.gentleHapticsEnabled) {
                hapticsPlayer.playSoftStepTick()
            }
            _uiState.update {
                it.copy(snackbarMessage = "Thought parked safely for later — back to your tiny step.")
            }
        }
    }

    fun dismissParkedThought(id: Long) {
        viewModelScope.launch {
            repository.deleteParkedThought(id)
        }
    }

    fun unfreezeParkedThought(thought: ParkedThoughtEntity) {
        viewModelScope.launch {
            repository.deleteParkedThought(thought.id)
        }
        _uiState.update {
            it.copy(
                taskInput = thought.text,
                attachedPhoto = null,
                selectedTab = MainTab.UNFREEZE
            )
        }
        breakDownCurrentInput()
    }

    fun jumpToStep(index: Int) {
        val session = _uiState.value.activeSession ?: return
        if (index !in session.steps.indices) return
        stopTimerInternal()
        val targetStep = session.steps[index]
        val updatedSession = session.copy(currentStepIndex = index)
        _uiState.update {
            it.copy(
                activeSession = updatedSession,
                timerTotalSeconds = targetStep.estimatedSeconds,
                timerRemainingSeconds = targetStep.estimatedSeconds,
                isTimerRunning = false,
                timerFinishedGentleChime = false,
                timerCueMessage = null
            )
        }
        persistActiveSession(updatedSession, targetStep.estimatedSeconds)
        if (_uiState.value.settings.voiceReadAloudEnabled) {
            voiceCoach.speak(targetStep.instruction)
        }
    }

    fun addStepToCurrentSession(instruction: String) {
        val clean = instruction.trim()
        if (clean.isBlank()) return
        val session = _uiState.value.activeSession ?: return
        val newStep = MicroStep(
            instruction = clean,
            estimatedSeconds = session.energyLevel.stepDurationSeconds
        )
        val updated = session.copy(steps = session.steps + newStep, isSavedAsPack = false)
        _uiState.update {
            it.copy(activeSession = updated)
        }
        persistActiveSession(updated, _uiState.value.timerRemainingSeconds)
    }

    fun updateSessionStep(index: Int, newInstruction: String, newDurationSeconds: Int) {
        val clean = newInstruction.trim()
        if (clean.isBlank()) return
        val session = _uiState.value.activeSession ?: return
        if (index !in session.steps.indices) return
        val clampedSecs = newDurationSeconds.coerceIn(20, 600)
        val updatedSteps = session.steps.toMutableList().apply {
            this[index] = this[index].copy(
                instruction = clean,
                originalInstruction = clean,
                estimatedSeconds = clampedSecs,
                shrinkLevel = 0
            )
        }
        val editingCurrent = index == session.currentStepIndex
        if (editingCurrent) stopTimerInternal()
        val updatedSession = session.copy(steps = updatedSteps, isSavedAsPack = false)
        _uiState.update { state ->
            state.copy(
                activeSession = updatedSession,
                timerTotalSeconds = if (editingCurrent) clampedSecs else state.timerTotalSeconds,
                timerRemainingSeconds = if (editingCurrent) clampedSecs else state.timerRemainingSeconds,
                isTimerRunning = if (editingCurrent) false else state.isTimerRunning,
                timerFinishedGentleChime = if (editingCurrent) false else state.timerFinishedGentleChime,
                timerCueMessage = if (editingCurrent) null else state.timerCueMessage
            )
        }
        persistActiveSession(updatedSession, if (editingCurrent) clampedSecs else _uiState.value.timerRemainingSeconds)
    }

    fun moveSessionStep(fromIndex: Int, toIndex: Int) {
        val session = _uiState.value.activeSession ?: return
        if (fromIndex !in session.steps.indices || toIndex !in session.steps.indices || fromIndex == toIndex) return
        val mutable = session.steps.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        val newCurrentIdx = when (session.currentStepIndex) {
            fromIndex -> toIndex
            in (toIndex until fromIndex) -> session.currentStepIndex + 1
            in ((fromIndex + 1)..toIndex) -> session.currentStepIndex - 1
            else -> session.currentStepIndex
        }.coerceIn(0, mutable.lastIndex)
        val updatedSession = session.copy(
            steps = mutable,
            currentStepIndex = newCurrentIdx,
            isSavedAsPack = false
        )
        _uiState.update {
            it.copy(activeSession = updatedSession)
        }
        persistActiveSession(updatedSession, _uiState.value.timerRemainingSeconds)
    }

    fun deleteSessionStep(index: Int) {
        val session = _uiState.value.activeSession ?: return
        if (session.steps.size <= 1 || index !in session.steps.indices) return
        val mutable = session.steps.toMutableList().apply { removeAt(index) }
        if (mutable.all { it.isCompleted }) {
            val finishedSession = session.copy(
                steps = mutable,
                currentStepIndex = mutable.lastIndex,
                isSavedAsPack = false
            )
            finishAndCelebrate(finishedSession, isFull = true)
            return
        }
        val candidateIdx = when {
            index < session.currentStepIndex -> session.currentStepIndex - 1
            index == session.currentStepIndex -> session.currentStepIndex.coerceAtMost(mutable.lastIndex)
            else -> session.currentStepIndex
        }
        val newIdx = if (!mutable[candidateIdx].isCompleted) {
            candidateIdx
        } else {
            mutable.indexOfFirst { !it.isCompleted }.takeIf { it >= 0 } ?: candidateIdx
        }
        val currentAffected = index == session.currentStepIndex || newIdx != candidateIdx
        if (currentAffected) stopTimerInternal()
        val nextSecs = mutable[newIdx].estimatedSeconds
        val updatedSession = session.copy(
            steps = mutable,
            currentStepIndex = newIdx,
            isSavedAsPack = false
        )
        _uiState.update { state ->
            state.copy(
                activeSession = updatedSession,
                timerTotalSeconds = if (currentAffected) nextSecs else state.timerTotalSeconds,
                timerRemainingSeconds = if (currentAffected) nextSecs else state.timerRemainingSeconds,
                isTimerRunning = if (currentAffected) false else state.isTimerRunning,
                timerFinishedGentleChime = if (currentAffected) false else state.timerFinishedGentleChime,
                timerCueMessage = if (currentAffected) null else state.timerCueMessage
            )
        }
        persistActiveSession(updatedSession, if (currentAffected) nextSecs else _uiState.value.timerRemainingSeconds)
    }

    fun bankWinAndStopHere() {
        val session = _uiState.value.activeSession ?: return
        // Even if they started the timer without tapping Done yet, credit at least 1 micro-win if they tried!
        val effectiveSession = if (session.completedCount == 0) {
            val creditedSteps = session.steps.toMutableList().apply {
                if (session.currentStepIndex in indices) {
                    this[session.currentStepIndex] = this[session.currentStepIndex].copy(isCompleted = true)
                }
            }
            session.copy(steps = creditedSteps)
        } else {
            session
        }
        finishAndCelebrate(effectiveSession, isFull = effectiveSession.completedCount >= effectiveSession.totalSteps)
    }

    private fun finishAndCelebrate(session: ActiveSession, isFull: Boolean) {
        stopTimerInternal()
        soundscapeEngine.stop()
        voiceCoach.stop()

        val previousPebbles = _uiState.value.totalPebbles
        val newPebbles = previousPebbles + session.completedCount
        val newlyUnlocked = SanctuaryPalette.entries.firstOrNull { palette ->
            !palette.isUnlocked(previousPebbles) && palette.isUnlocked(newPebbles)
        }

        val pct = ((session.completedCount.toFloat() / session.totalSteps.toFloat()) * 100).toInt()
        val message = _uiState.value.settings.coachTone.celebrationCopy(
            isFull = isFull,
            pct = pct,
            completed = session.completedCount,
            total = session.totalSteps
        )
        val canSave = session.source !is BreakdownSource.CuratedLibrary &&
            session.source !is BreakdownSource.CustomSavedPack

        persistActiveSession(null, 0)
        eventTracker.recordEvent(
            type = AppEventType.WIN_BANKED,
            detail = session.taskTitle,
            markPositiveMoment = true
        )
        if (isFull) {
            eventTracker.recordEvent(AppEventType.FULL_TASK_COMPLETED, detail = session.taskTitle)
        }

        _uiState.update {
            it.copy(
                activeSession = null,
                isTimerRunning = false,
                timerCueMessage = null,
                activeSoundscape = SoundscapeType.OFF,
                taskInput = "",
                celebration = CelebrationSummary(
                    taskTitle = session.taskTitle,
                    completedSteps = session.completedCount,
                    totalSteps = session.totalSteps,
                    focusedSeconds = session.focusedSecondsTotal,
                    isFullCompletion = isFull,
                    message = message,
                    unlockedPaletteName = newlyUnlocked?.displayName,
                    canSaveAsPack = canSave,
                    isSavedAsPack = session.isSavedAsPack,
                    sessionStepsForSave = session.steps,
                    encouragementForSave = session.encouragement,
                    energyLabel = session.energyLevel.displayName
                )
            )
        }

        viewModelScope.launch {
            val insertedId = repository.recordWin(session)
            if (insertedId != null) {
                val alreadySelectedMood = _uiState.value.celebration?.selectedMood
                if (!alreadySelectedMood.isNullOrBlank()) {
                    repository.updateWinMood(insertedId, alreadySelectedMood)
                }
                _uiState.update { state ->
                    state.copy(
                        celebration = state.celebration?.copy(recordedWinId = insertedId)
                    )
                }
            }
        }
    }

    fun selectCelebrationMood(mood: String) {
        val currentCelebration = _uiState.value.celebration ?: return
        val winId = currentCelebration.recordedWinId
        _uiState.update { state ->
            state.copy(
                celebration = state.celebration?.copy(selectedMood = mood)
            )
        }
        if (winId != null) {
            viewModelScope.launch {
                repository.updateWinMood(winId, mood)
            }
        }
    }

    fun dismissCelebration(openWinsJar: Boolean) {
        val moment = if (openWinsJar) SuggestionMoment.WINS_JAR_VIEW else SuggestionMoment.POST_WIN_HOME
        val nextSuggestion = EngagementSuggestionEngine.evaluateBestSuggestion(
            snapshot = eventTracker.snapshot(),
            moment = moment,
            currentVersionCode = BuildConfig.VERSION_CODE,
            availableUpdateVersionCode = availableUpdateVersionCode
        )
        if (nextSuggestion != null) {
            eventTracker.recordSuggestionShown(nextSuggestion.type)
        }
        _uiState.update {
            it.copy(
                celebration = null,
                isInFocusMode = false,
                selectedTab = if (openWinsJar) MainTab.WINS_JAR else MainTab.UNFREEZE,
                pendingSuggestion = nextSuggestion
            )
        }
    }

    fun setAvailableUpdateVersionCode(versionCode: Int?) {
        availableUpdateVersionCode = versionCode
    }

    fun acceptPendingSuggestion(shareMessage: String) {
        val suggestion = _uiState.value.pendingSuggestion ?: return
        eventTracker.recordSuggestionAccepted(suggestion.type)
        val appContext = getApplication<Application>().applicationContext
        when (suggestion.type) {
            SuggestionType.UPDATE_APP,
            SuggestionType.RATE_APP -> AppSuggestionActions.openPlayStoreListing(appContext)
            SuggestionType.SHARE_APP -> AppSuggestionActions.shareApp(appContext, shareMessage)
        }
        _uiState.update { it.copy(pendingSuggestion = null) }
    }

    fun dismissPendingSuggestion(permanentOptOut: Boolean) {
        val suggestion = _uiState.value.pendingSuggestion ?: return
        eventTracker.recordSuggestionDismissed(
            type = suggestion.type,
            ignoredVersionCode = suggestion.latestVersionCode,
            permanentOptOut = permanentOptOut
        )
        _uiState.update { it.copy(pendingSuggestion = null) }
    }

    fun setShowQuotaSheet(show: Boolean) {
        _uiState.update { it.copy(showQuotaSheet = show) }
    }

    fun setShowManualChopSheet(show: Boolean) {
        _uiState.update { it.copy(showManualChopSheet = show) }
    }

    fun setShowSettingsSheet(show: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = show) }
    }

    fun setShowParalysisRescueSheet(show: Boolean) {
        _uiState.update { it.copy(showParalysisRescueSheet = show) }
    }

    fun completeParalysisRescueAction(actionLabel: String) {
        if (_uiState.value.settings.timerChimeEnabled) {
            chimePlayer.playTimerChime()
        }
        if (_uiState.value.settings.gentleHapticsEnabled) {
            hapticsPlayer.playSoftStepTick()
        }
        viewModelScope.launch {
            repository.recordParalysisRescueWin(actionLabel)
            eventTracker.recordEvent(AppEventType.RESCUE_COMPLETED, detail = actionLabel)
            _uiState.update {
                it.copy(snackbarMessage = "+1 pebble banked for breaking the freeze!")
            }
        }
    }

    fun launchRandomStarterFromRescue() {
        val randomPack = CuratedChoreLibrary.allPacks.random()
        _uiState.update {
            it.copy(
                showParalysisRescueSheet = false,
                energyLevel = EnergyLevel.LOW_SPOON
            )
        }
        startChorePack(randomPack)
    }

    fun cloneCuratedPackToEditor(pack: ChorePack) {
        val cloned = SavedCustomPack(
            id = 0L,
            title = "${pack.title} (My Version)",
            encouragement = pack.gentleEncouragement,
            steps = pack.steps.map { stepText ->
                MicroStep(instruction = stepText, estimatedSeconds = 120)
            },
            createdAtMillis = System.currentTimeMillis()
        )
        _uiState.update { it.copy(editingCustomPack = cloned) }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackupJson()
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open destination file.")
                }
            }
            _uiState.update {
                it.copy(
                    snackbarMessage = if (result.isSuccess) {
                        "Local backup exported safely."
                    } else {
                        "Could not export backup: ${result.exceptionOrNull()?.localizedMessage ?: "unknown error"}"
                    }
                )
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.use { it.readText() }
                        ?: error("Unable to read selected file.")
                    repository.importBackupJson(text)
                }
            }
            _uiState.update {
                val msg = result.fold(
                    onSuccess = { (winsCount, packsCount, thoughtsCount) ->
                        val thoughtsSuffix = if (thoughtsCount > 0) ", $thoughtsCount parked thoughts" else ""
                        "Backup restored: $winsCount wins, $packsCount packs$thoughtsSuffix."
                    },
                    onFailure = { err ->
                        "Could not import backup: ${err.localizedMessage ?: "invalid JSON file"}"
                    }
                )
                it.copy(snackbarMessage = msg)
            }
        }
    }

    fun setOfflineFirst(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setOfflineFirst(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesStore.setThemeMode(mode) }
    }

    fun setDefaultSoundscape(type: SoundscapeType) {
        viewModelScope.launch { preferencesStore.setDefaultSoundscape(type) }
    }

    fun setTimerChimeEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setTimerChimeEnabled(enabled) }
    }

    fun setTimerHalfwayCuesEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setTimerHalfwayCuesEnabled(enabled) }
        if (!enabled) {
            _uiState.update { it.copy(timerCueMessage = null) }
        }
    }

    fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        val appContext = getApplication<Application>().applicationContext
        viewModelScope.launch {
            preferencesStore.setDailyReminder(enabled, hour, minute)
            if (enabled) {
                DailyCheckInScheduler.scheduleDaily(appContext, hour, minute)
                _uiState.update {
                    it.copy(
                        snackbarMessage = "Quiet check-in set for ${DailyCheckInScheduler.formatTime(hour, minute)} daily."
                    )
                }
            } else {
                DailyCheckInScheduler.cancel(appContext)
                _uiState.update {
                    it.copy(snackbarMessage = "Daily check-in paused — zero notifications.")
                }
            }
        }
    }

    fun setVoiceReadAloudEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setVoiceReadAloudEnabled(enabled) }
        if (!enabled) voiceCoach.stop()
    }

    fun setReducedMotionEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setReducedMotionEnabled(enabled) }
    }

    fun setGentleHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setGentleHapticsEnabled(enabled) }
    }

    fun setDefaultStepMinutes(minutes: Int) {
        viewModelScope.launch { preferencesStore.setDefaultStepMinutes(minutes) }
    }

    fun setAutoStartNextStep(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setAutoStartNextStep(enabled) }
    }

    fun setCoachTone(tone: CoachTone) {
        viewModelScope.launch { preferencesStore.setCoachTone(tone) }
    }

    fun setCalmLargeTextEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setCalmLargeTextEnabled(enabled) }
    }

    fun setBodyDoubleBuddy(buddy: BodyDoubleBuddy) {
        viewModelScope.launch { preferencesStore.setBodyDoubleBuddy(buddy) }
    }

    fun openSensorySetup() {
        _uiState.update { it.copy(showSettingsSheet = false, showSensorySetupSheet = true) }
    }

    fun completeSensorySetup(showConfirmation: Boolean = true) {
        viewModelScope.launch { preferencesStore.setSensorySetupCompleted(true) }
        _uiState.update {
            it.copy(
                showSensorySetupSheet = false,
                snackbarMessage = if (showConfirmation) "Sanctuary tuned to your comfort." else it.snackbarMessage
            )
        }
    }

    fun pauseTimerForDriftReset() {
        if (_uiState.value.isTimerRunning) {
            stopTimerInternal()
            _uiState.update { it.copy(isTimerRunning = false) }
        }
    }

    fun resumeAfterDriftReset() {
        val state = _uiState.value
        val step = state.activeSession?.currentStep ?: return
        if (state.settings.timerChimeEnabled) {
            chimePlayer.playTimerChime()
        }
        if (state.settings.gentleHapticsEnabled) {
            hapticsPlayer.playSoftStepTick()
        }
        if (state.settings.voiceReadAloudEnabled) {
            voiceCoach.speak("Right back to your tiny step: ${step.instruction}")
        }
        if (!state.isTimerRunning && state.timerRemainingSeconds > 0) {
            startTimerInternal()
        }
    }

    fun updateWinsSearchQuery(query: String) {
        _uiState.update { it.copy(winsSearchQuery = query) }
    }

    fun selectWinsMoodFilter(mood: String?) {
        _uiState.update { state ->
            val toggled = if (state.selectedWinsMoodFilter == mood) null else mood
            state.copy(selectedWinsMoodFilter = toggled)
        }
    }

    fun clearWinsFilters() {
        _uiState.update { it.copy(winsSearchQuery = "", selectedWinsMoodFilter = null) }
    }

    fun selectPalette(palette: SanctuaryPalette) {
        val pebbles = _uiState.value.totalPebbles
        if (!palette.isUnlocked(pebbles)) {
            val remaining = (palette.requiredPebbles - pebbles).coerceAtLeast(1)
            _uiState.update {
                it.copy(
                    snackbarMessage = "${palette.displayName} unlocks in $remaining more pebble${if (remaining == 1) "" else "s"}!"
                )
            }
            return
        }
        viewModelScope.launch {
            preferencesStore.setPalette(palette)
            _uiState.update { it.copy(snackbarMessage = "${palette.displayName} palette active.") }
        }
    }

    fun deleteWinRecord(id: Long) {
        viewModelScope.launch { repository.deleteWin(id) }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            repository.clearLocalCache()
            _uiState.update { it.copy(snackbarMessage = "Local cached splits cleared.") }
        }
    }

    fun recordWinCardShared() {
        eventTracker.recordEvent(AppEventType.WIN_CARD_SHARED)
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun decodeAndScaleUri(uri: Uri, maxEdge: Int): Bitmap? {
        return runCatching {
            val resolver = getApplication<Application>().contentResolver
            val orientation = resolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
            val longest = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (longest / sampleSize > maxEdge * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val rawBitmap = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            val upright = applyExifOrientation(rawBitmap, orientation)
            if (upright !== rawBitmap) rawBitmap.recycle()
            val scaled = scaleBitmapSafely(upright, maxEdge)
            if (scaled !== upright) upright.recycle()
            scaled
        }.getOrNull()
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    private fun scaleBitmapSafely(source: Bitmap, maxEdge: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = maxOf(w, h)
        if (longest <= maxEdge || longest <= 0) return source
        val scale = maxEdge.toFloat() / longest.toFloat()
        val targetW = (w * scale).toInt().coerceAtLeast(1)
        val targetH = (h * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    override fun onCleared() {
        super.onCleared()
        stopTimerInternal()
        soundscapeEngine.release()
        chimePlayer.release()
        voiceCoach.shutdown()
    }
}
