package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.theme.PebbleCream
import com.example.ui.theme.PebbleHoney
import com.example.ui.theme.PebbleTerracotta
import com.example.ui.theme.TinyStepsTheme
import com.example.viewmodel.MainTab
import com.example.viewmodel.TinyStepsViewModel
import kotlinx.coroutines.delay

@Composable
fun TinyStepsApp(
    widgetAction: String? = null,
    onConsumeWidgetAction: () -> Unit = {},
    viewModel: TinyStepsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(widgetAction) {
        if (!widgetAction.isNullOrBlank()) {
            viewModel.handleWidgetAction(widgetAction)
            onConsumeWidgetAction()
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(showSplash, uiState.settings.reducedMotionEnabled) {
        if (showSplash) {
            delay(if (uiState.settings.reducedMotionEnabled) 180L else 760L)
            showSplash = false
        }
    }

    TinyStepsTheme(
        themeMode = uiState.settings.themeMode,
        palette = uiState.settings.selectedPalette,
        calmLargeTextEnabled = uiState.settings.calmLargeTextEnabled
    ) {
        val reducedMotion = uiState.settings.reducedMotionEnabled

        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = uiState.isInFocusMode && (uiState.activeSession != null || uiState.celebration != null),
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else {
                        (fadeIn(tween(260)) + slideInVertically(tween(260, easing = EaseOutCubic)) { it / 28 }) togetherWith
                            fadeOut(tween(180))
                    }
                },
                label = "focus_shell_transition"
            ) { inFocus ->
                if (inFocus) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        FocusScreen(
                            uiState = uiState,
                            onBack = viewModel::exitFocusModeToHome,
                            onToggleTimer = viewModel::toggleTimer,
                            onAddOneMinute = viewModel::addOneMinute,
                            onSelectSoundscape = viewModel::selectSoundscape,
                            onToggleReadAloud = viewModel::toggleVoiceReadAloud,
                            onSpeakStepNow = viewModel::speakCurrentStepNow,
                            onSaveSessionAsPack = viewModel::saveCurrentSessionAsPack,
                            onSaveCelebrationAsPack = viewModel::saveCelebrationAsPack,
                            onShrinkStep = viewModel::shrinkCurrentStep,
                            onSplitStepInTwo = viewModel::splitCurrentStepInTwo,
                            onSkipStepToLater = viewModel::skipCurrentStepToLater,
                            onParkThought = viewModel::parkDistractionThought,
                            onCompleteStep = viewModel::completeCurrentStep,
                            onBankWinAndStop = viewModel::bankWinAndStopHere,
                            onJumpToStep = viewModel::jumpToStep,
                            onAddStep = viewModel::addStepToCurrentSession,
                            onUpdateStep = viewModel::updateSessionStep,
                            onMoveStep = viewModel::moveSessionStep,
                            onDeleteStep = viewModel::deleteSessionStep,
                            onSelectBodyDoubleBuddy = viewModel::setBodyDoubleBuddy,
                            onPauseForDriftReset = viewModel::pauseTimerForDriftReset,
                            onResumeAfterDriftReset = viewModel::resumeAfterDriftReset,
                            onOpenQuotaOptions = { viewModel.setShowQuotaSheet(true) },
                            onSelectCelebrationMood = viewModel::selectCelebrationMood,
                            onShareMessage = viewModel::showTransientMessage,
                            onDismissCelebration = viewModel::dismissCelebration
                        )
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                        )
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavigationRail = maxWidth >= 600.dp

                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (!useNavigationRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ) {
                                        MainTab.entries.forEach { tab ->
                                            val selected = uiState.selectedTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = tabIcon(tab, selected),
                                                        contentDescription = null
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = tabLabel(tab),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                            )
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useNavigationRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Spacer(modifier = Modifier.weight(1f))
                                        MainTab.entries.forEach { tab ->
                                            val selected = uiState.selectedTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(tab) },
                                                icon = {
                                                    Icon(
                                                        imageVector = tabIcon(tab, selected),
                                                        contentDescription = null
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = tabLabel(tab),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    AnimatedContent(
                                        targetState = uiState.selectedTab,
                                        transitionSpec = {
                                            if (reducedMotion) {
                                                fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                            } else {
                                                fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                                            }
                                        },
                                        label = "main_tab_transition"
                                    ) { activeTab ->
                                        when (activeTab) {
                                            MainTab.UNFREEZE -> HomeScreen(
                                                uiState = uiState,
                                                onTaskInputChange = viewModel::updateTaskInput,
                                                onVoiceTranscript = viewModel::onVoiceTranscriptReceived,
                                                onVoiceUnavailable = viewModel::showTransientMessage,
                                                onPhotoCaptured = viewModel::onPhotoBitmapCaptured,
                                                onPhotoPicked = viewModel::onPhotoUriPicked,
                                                onClearPhoto = viewModel::clearAttachedPhoto,
                                                onSelectEnergy = viewModel::selectEnergyLevel,
                                                onBreakDownClick = { viewModel.breakDownCurrentInput() },
                                                onSortBrainDump = viewModel::sortCurrentBrainDump,
                                                onEnableEcoLite = { viewModel.setEcoLiteMode(true) },
                                                onOpenManualChop = { viewModel.setShowManualChopSheet(true) },
                                                onOpenParalysisRescue = { viewModel.setShowParalysisRescueSheet(true) },
                                                onOpenQuotaSheet = { viewModel.setShowQuotaSheet(true) },
                                                onOpenSettings = { viewModel.setShowSettingsSheet(true) },
                                                onStartChorePack = viewModel::startChorePack,
                                                onStartSavedPack = viewModel::startSavedCustomPack,
                                                onUnfreezeParkedThought = viewModel::unfreezeParkedThought,
                                                onDismissParkedThought = viewModel::dismissParkedThought,
                                                onResumeSession = viewModel::resumeExistingSession,
                                                onCleanSlate = viewModel::sweepOldSessionCleanSlate
                                            )

                                            MainTab.PACKS -> LibraryScreen(
                                                uiState = uiState,
                                                onQueryChange = viewModel::updateLibraryQuery,
                                                onCategorySelected = viewModel::selectChoreCategory,
                                                onSelectPack = viewModel::startChorePack,
                                                onClonePack = viewModel::cloneCuratedPackToEditor,
                                                onTogglePinPack = viewModel::togglePinCuratedPack,
                                                onSelectSavedPack = viewModel::startSavedCustomPack,
                                                onEditSavedPack = viewModel::openCustomPackEditor,
                                                onTogglePinSavedPack = viewModel::togglePinCustomPack,
                                                onCreateNewPack = viewModel::openNewCustomPackEditor,
                                                onDeleteSavedPack = viewModel::deleteCustomPack
                                            )

                                            MainTab.WINS_JAR -> WinsJarScreen(
                                                uiState = uiState,
                                                onRepeatTask = viewModel::repeatWinTask,
                                                onDeleteWin = viewModel::deleteWinRecord,
                                                onSelectPalette = viewModel::selectPalette,
                                                onSearchQueryChange = viewModel::updateWinsSearchQuery,
                                                onSelectMoodFilter = viewModel::selectWinsMoodFilter,
                                                onClearFilters = viewModel::clearWinsFilters,
                                                onShareMessage = viewModel::showTransientMessage
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Calm branded cold-launch entrance splash overlay
            AnimatedVisibility(
                visible = showSplash,
                enter = fadeIn(tween(1)),
                exit = fadeOut(tween(if (reducedMotion) 120 else 340))
            ) {
                CalmSplashOverlay(reducedMotionEnabled = reducedMotion)
            }
        }

        // Non-blocking Quota Options Bottom Sheet
        if (uiState.showQuotaSheet) {
            QuotaOptionsBottomSheet(
                quota = uiState.settings.quotaStatus,
                hasActiveSession = uiState.activeSession != null,
                onDismiss = { viewModel.setShowQuotaSheet(false) },
                onUseSmartOfflineSplit = viewModel::startOfflineHeuristicNow,
                onBrowseChorePacks = {
                    viewModel.setShowQuotaSheet(false)
                    viewModel.selectTab(MainTab.PACKS)
                },
                onOpenManualChop = {
                    viewModel.setShowQuotaSheet(false)
                    viewModel.setShowManualChopSheet(true)
                },
                onRetryCloudAi = viewModel::retryActiveSessionWithCloudAi,
                onClaimGraceCredits = viewModel::claimGraceCredits,
                onToggleEcoLiteMode = viewModel::setEcoLiteMode,
                onToggleOfflineFirst = viewModel::setOfflineFirst
            )
        }

        // Quick Manual Chop Bottom Sheet
        if (uiState.showManualChopSheet) {
            ManualChopBottomSheet(
                initialTitle = uiState.taskInput.ifBlank { uiState.activeSession?.taskTitle.orEmpty() },
                onDismiss = { viewModel.setShowManualChopSheet(false) },
                onStartManualPlan = viewModel::startManualChop
            )
        }

        // Sanctuary Settings Bottom Sheet
        if (uiState.showSettingsSheet) {
            SettingsBottomSheet(
                settings = uiState.settings,
                onDismiss = { viewModel.setShowSettingsSheet(false) },
                onSelectTheme = viewModel::setThemeMode,
                onToggleOfflineFirst = viewModel::setOfflineFirst,
                onSelectDefaultSoundscape = viewModel::setDefaultSoundscape,
                onToggleTimerChime = viewModel::setTimerChimeEnabled,
                onToggleTimerHalfwayCues = viewModel::setTimerHalfwayCuesEnabled,
                onUpdateDailyReminder = viewModel::setDailyReminder,
                onToggleVoiceReadAloud = viewModel::setVoiceReadAloudEnabled,
                onToggleReducedMotion = viewModel::setReducedMotionEnabled,
                onToggleGentleHaptics = viewModel::setGentleHapticsEnabled,
                onSelectDefaultStepMinutes = viewModel::setDefaultStepMinutes,
                onToggleAutoStartNextStep = viewModel::setAutoStartNextStep,
                onSelectCoachTone = viewModel::setCoachTone,
                onToggleCalmLargeText = viewModel::setCalmLargeTextEnabled,
                onSelectBodyDoubleBuddy = viewModel::setBodyDoubleBuddy,
                onReplaySensorySetup = viewModel::openSensorySetup,
                onExportBackup = viewModel::exportBackupToUri,
                onImportBackup = viewModel::importBackupFromUri,
                onOpenQuotaSheet = { viewModel.setShowQuotaSheet(true) },
                onClearLocalCache = viewModel::clearLocalCache
            )
        }

        // First-Run Calm Sensory Setup Sheet (replayable anytime from Settings)
        if (uiState.showSensorySetupSheet) {
            SensorySetupSheet(
                settings = uiState.settings,
                onSelectCoachTone = viewModel::setCoachTone,
                onSelectDefaultSoundscape = viewModel::setDefaultSoundscape,
                onToggleCalmLargeText = viewModel::setCalmLargeTextEnabled,
                onToggleReducedMotion = viewModel::setReducedMotionEnabled,
                onSelectDefaultStepMinutes = viewModel::setDefaultStepMinutes,
                onSelectBodyDoubleBuddy = viewModel::setBodyDoubleBuddy,
                onSkip = { viewModel.completeSensorySetup(showConfirmation = false) },
                onFinish = { viewModel.completeSensorySetup(showConfirmation = true) }
            )
        }

        // 60-Second Paralysis Rescue & Sensory Warm-Up Sheet
        if (uiState.showParalysisRescueSheet) {
            ParalysisRescueSheet(
                reducedMotionEnabled = uiState.settings.reducedMotionEnabled,
                gentleHapticsEnabled = uiState.settings.gentleHapticsEnabled,
                onDismiss = { viewModel.setShowParalysisRescueSheet(false) },
                onBankRescuePebble = viewModel::completeParalysisRescueAction,
                onLaunchRandomStarter = viewModel::launchRandomStarterFromRescue
            )
        }

        // Full Custom Chore Pack Editor Bottom Sheet
        uiState.editingCustomPack?.let { packToEdit ->
            EditCustomPackBottomSheet(
                pack = packToEdit,
                onDismiss = viewModel::dismissCustomPackEditor,
                onSave = viewModel::saveEditedCustomPack
            )
        }

        // Low-frequency gentle suggestion dialog (never shown at app start or during focus)
        uiState.pendingSuggestion?.let { suggestion ->
            val shareText = stringResource(R.string.suggestion_share_message)
            GentleSuggestionDialog(
                suggestion = suggestion,
                onAccept = { viewModel.acceptPendingSuggestion(shareText) },
                onLater = { viewModel.dismissPendingSuggestion(permanentOptOut = false) },
                onDontAskAgain = { viewModel.dismissPendingSuggestion(permanentOptOut = true) }
            )
        }
    }
}

@Composable
private fun CalmSplashOverlay(reducedMotionEnabled: Boolean) {
    val emblemScale = remember { Animatable(if (reducedMotionEnabled) 1f else 0.86f) }
    val primaryColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(reducedMotionEnabled) {
        if (!reducedMotionEnabled) {
            emblemScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = EaseOutCubic)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .padding(32.dp)
                .graphicsLayer {
                    scaleX = emblemScale.value
                    scaleY = emblemScale.value
                }
        ) {
            Canvas(modifier = Modifier.size(96.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(0f, 0f),
                    size = size,
                    cornerRadius = CornerRadius(size.width * 0.28f, size.height * 0.28f)
                )
                // Stacked smooth river pebbles matching our app icon
                drawOval(
                    color = PebbleCream,
                    topLeft = Offset(cx - size.width * 0.31f, cy + size.height * 0.08f),
                    size = Size(size.width * 0.62f, size.height * 0.23f)
                )
                drawOval(
                    color = PebbleTerracotta,
                    topLeft = Offset(cx - size.width * 0.25f, cy - size.height * 0.11f),
                    size = Size(size.width * 0.50f, size.height * 0.20f)
                )
                drawOval(
                    color = PebbleHoney,
                    topLeft = Offset(cx - size.width * 0.18f, cy - size.height * 0.26f),
                    size = Size(size.width * 0.36f, size.height * 0.16f)
                )
                // Tiny cream sprout leaf
                val leafPath = Path().apply {
                    moveTo(cx, cy - size.height * 0.25f)
                    quadraticTo(cx + size.width * 0.01f, cy - size.height * 0.36f, cx + size.width * 0.12f, cy - size.height * 0.38f)
                    quadraticTo(cx + size.width * 0.10f, cy - size.height * 0.27f, cx, cy - size.height * 0.25f)
                    close()
                }
                drawPath(leafPath, color = PebbleCream)
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.home_greeting_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun tabLabel(tab: MainTab): String = when (tab) {
    MainTab.UNFREEZE -> stringResource(R.string.nav_unfreeze)
    MainTab.PACKS -> stringResource(R.string.nav_packs)
    MainTab.WINS_JAR -> stringResource(R.string.nav_wins)
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.UNFREEZE -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    MainTab.PACKS -> if (selected) Icons.Filled.LibraryBooks else Icons.Outlined.LibraryBooks
    MainTab.WINS_JAR -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
}
