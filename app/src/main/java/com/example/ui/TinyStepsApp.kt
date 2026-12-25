package com.example.ui

import android.provider.Settings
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EmojiEvents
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showSplash by rememberSaveable { mutableStateOf(widgetAction.isNullOrBlank()) }
    val osAnimatorDisabled = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    LaunchedEffect(widgetAction) {
        if (!widgetAction.isNullOrBlank()) {
            showSplash = false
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

    val reducedMotion = uiState.settings.reducedMotionEnabled || osAnimatorDisabled

    LaunchedEffect(showSplash, reducedMotion) {
        if (showSplash) {
            delay(if (reducedMotion) 180L else 760L)
            showSplash = false
        }
    }

    TinyStepsTheme(
        themeMode = uiState.settings.themeMode,
        palette = uiState.settings.selectedPalette,
        calmLargeTextEnabled = uiState.settings.calmLargeTextEnabled
    ) {
        val isInFocusShell = uiState.isInFocusMode && (uiState.activeSession != null || uiState.celebration != null)

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            AnimatedContent(
                targetState = isInFocusShell,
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
                    FocusScreen(
                        uiState = uiState,
                        reducedMotionEnabled = reducedMotion,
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
                        onShareWinCard = viewModel::recordWinCardShared,
                        onShareMessage = viewModel::showTransientMessage,
                        onDismissCelebration = viewModel::dismissCelebration
                    )
                } else {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentWindowInsets = WindowInsets.safeDrawing,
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
                                    windowInsets = WindowInsets(0),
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
                                            reducedMotionEnabled = reducedMotion,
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
                                            onShareWinCard = viewModel::recordWinCardShared,
                                            onShareMessage = viewModel::showTransientMessage
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Single SnackbarHost outside AnimatedContent so toasts never duplicate or hide behind the keyboard
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = if (!isInFocusShell && !useNavigationRail) 84.dp else 8.dp)
            )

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
                onClearLocalCache = viewModel::clearLocalCache,
                onShowMessage = viewModel::showTransientMessage
            )
        }

        // First-Run Calm Sensory Setup Sheet (replayable anytime from Settings)
        if (uiState.showSensorySetupSheet && !showSplash) {
            SensorySetupSheet(
                settings = uiState.settings,
                reducedMotionEnabled = reducedMotion,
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
                reducedMotionEnabled = reducedMotion,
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
    val iconForestGreen = Color(0xFF2B5547)
    val sproutGreen = Color(0xFF7CB88E)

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
            .background(MaterialTheme.colorScheme.background)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {}
            ),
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
                    color = iconForestGreen,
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
                // Twin sprout leaves matching our refined app icon
                val rightLeaf = Path().apply {
                    moveTo(cx, cy - size.height * 0.24f)
                    quadraticTo(cx + size.width * 0.02f, cy - size.height * 0.37f, cx + size.width * 0.14f, cy - size.height * 0.38f)
                    quadraticTo(cx + size.width * 0.11f, cy - size.height * 0.26f, cx, cy - size.height * 0.24f)
                    close()
                }
                val leftLeaf = Path().apply {
                    moveTo(cx, cy - size.height * 0.24f)
                    quadraticTo(cx - size.width * 0.02f, cy - size.height * 0.34f, cx - size.width * 0.12f, cy - size.height * 0.35f)
                    quadraticTo(cx - size.width * 0.09f, cy - size.height * 0.26f, cx, cy - size.height * 0.24f)
                    close()
                }
                drawPath(leftLeaf, color = sproutGreen)
                drawPath(rightLeaf, color = PebbleCream)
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
    MainTab.PACKS -> if (selected) Icons.AutoMirrored.Filled.LibraryBooks else Icons.AutoMirrored.Outlined.LibraryBooks
    MainTab.WINS_JAR -> if (selected) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
}
