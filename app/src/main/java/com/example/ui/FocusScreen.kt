package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundscapeType
import com.example.data.ActiveSession
import com.example.data.BodyDoubleBuddy
import com.example.data.BreakdownSource
import com.example.data.CelebrationSummary
import com.example.data.MicroStep
import com.example.data.POST_WIN_MOOD_OPTIONS
import com.example.data.QuotaNotice
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PebbleHoney
import com.example.ui.theme.PebbleOlive
import com.example.ui.theme.PebbleRose
import com.example.ui.theme.PebbleSage
import com.example.ui.theme.PebbleTerracotta
import com.example.viewmodel.TinyStepsUiState
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    uiState: TinyStepsUiState,
    reducedMotionEnabled: Boolean = uiState.settings.reducedMotionEnabled,
    onBack: () -> Unit,
    onToggleTimer: () -> Unit,
    onAddOneMinute: () -> Unit,
    onSelectSoundscape: (SoundscapeType) -> Unit,
    onToggleReadAloud: () -> Unit,
    onSpeakStepNow: () -> Unit,
    onSaveSessionAsPack: () -> Unit,
    onSaveCelebrationAsPack: () -> Unit,
    onShrinkStep: () -> Unit,
    onSplitStepInTwo: () -> Unit,
    onSkipStepToLater: () -> Unit,
    onParkThought: (String) -> Unit,
    onCompleteStep: () -> Unit,
    onBankWinAndStop: () -> Unit,
    onJumpToStep: (Int) -> Unit,
    onAddStep: (String) -> Unit,
    onUpdateStep: (Int, String, Int) -> Unit,
    onMoveStep: (Int, Int) -> Unit,
    onDeleteStep: (Int) -> Unit,
    onSelectBodyDoubleBuddy: (BodyDoubleBuddy) -> Unit,
    onPauseForDriftReset: () -> Unit,
    onResumeAfterDriftReset: () -> Unit,
    onOpenQuotaOptions: () -> Unit,
    onSelectCelebrationMood: (String) -> Unit,
    onShareWinCard: () -> Unit = {},
    onShareMessage: (String) -> Unit,
    onDismissCelebration: (Boolean) -> Unit
) {
    BackHandler {
        if (uiState.celebration != null) {
            onDismissCelebration(false)
        } else {
            onBack()
        }
    }

    val reducedMotion = reducedMotionEnabled
    val gentleHaptics = uiState.settings.gentleHapticsEnabled

    val celebration = uiState.celebration
    if (celebration != null) {
        CelebrationScreen(
            summary = celebration,
            reducedMotionEnabled = reducedMotion,
            onSelectMood = onSelectCelebrationMood,
            onSaveAsPack = onSaveCelebrationAsPack,
            onShareWinCard = onShareWinCard,
            onShareMessage = onShareMessage,
            onBackHome = { onDismissCelebration(false) },
            onViewJar = { onDismissCelebration(true) }
        )
        return
    }

    val session = uiState.activeSession ?: return
    val currentStep = session.currentStep ?: return
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    var showUpNextDrawer by rememberSaveable { mutableStateOf(false) }
    var isEditingSteps by rememberSaveable { mutableStateOf(false) }
    var editingStepIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var showSoundscapePicker by rememberSaveable { mutableStateOf(false) }
    var showParkThoughtDialog by rememberSaveable { mutableStateOf(false) }
    var showRefocusDialog by rememberSaveable { mutableStateOf(false) }
    var newStepDraft by rememberSaveable { mutableStateOf("") }
    var pebbleBurstTrigger by remember { mutableIntStateOf(0) }

    // Keep the screen gently awake while the 2-minute focus timer is actively running
    DisposableEffect(view, uiState.isTimerRunning) {
        view.keepScreenOn = uiState.isTimerRunning
        onDispose {
            view.keepScreenOn = false
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = session.progressFraction.coerceIn(0f, 1f),
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        },
        label = "dopamine_progress"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top bar: Back + Task Title + Source Chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("focus_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.taskTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = session.source.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (session.source !is BreakdownSource.CuratedLibrary) {
                        IconButton(
                            onClick = onSaveSessionAsPack,
                            enabled = !session.isSavedAsPack,
                            modifier = Modifier.testTag("save_pack_button")
                        ) {
                            Icon(
                                imageVector = if (session.isSavedAsPack) {
                                    Icons.Filled.Bookmark
                                } else {
                                    Icons.Outlined.BookmarkBorder
                                },
                                contentDescription = stringResource(R.string.cd_save_chore_pack),
                                tint = if (session.isSavedAsPack) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = stringResource(
                                R.string.focus_step_progress_format,
                                session.currentStepIndex + 1,
                                session.totalSteps
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Dopamine Progress Bar
                DopamineProgressBar(
                    progress = animatedProgress,
                    completed = session.completedCount,
                    total = session.totalSteps
                )

                // Calm Non-Blocking Quota / Fallback Notice Banner
                if (session.notice !is QuotaNotice.None) {
                    QuotaFallbackBanner(
                        notice = session.notice,
                        onOpenOptions = onOpenQuotaOptions
                    )
                }

                // Virtual Body Double Co-Working Companion Strip
                BodyDoubleCompanionStrip(
                    selectedBuddy = uiState.settings.bodyDoubleBuddy,
                    stepIndex = session.currentStepIndex,
                    isTimerRunning = uiState.isTimerRunning,
                    coachTone = uiState.settings.coachTone,
                    reducedMotionEnabled = reducedMotion,
                    onSelectBuddy = onSelectBodyDoubleBuddy
                )

                // ONE-CARD TUNNEL VISION FOCUS SHIELD
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // Gentle badge (either Shrunk badge or "ONLY DO THIS STEP")
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = if (currentStep.shrinkLevel > 0) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            Text(
                                text = if (currentStep.shrinkLevel > 0) {
                                    val base = stringResource(R.string.focus_shrunk_badge)
                                    if (currentStep.shrinkLevel > 1) "$base • ×${currentStep.shrinkLevel}" else base
                                } else {
                                    stringResource(R.string.focus_just_one_step)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (currentStep.shrinkLevel > 0) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }

                        // Step instruction with smooth transition
                        AnimatedContent(
                            targetState = currentStep.id to currentStep.instruction,
                            transitionSpec = {
                                if (reducedMotion) {
                                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                                } else {
                                    (fadeIn(tween(240)) + slideInVertically(tween(240, easing = EaseOutCubic)) { it / 6 }) togetherWith
                                        fadeOut(tween(150))
                                }
                            },
                            label = "step_instruction_anim"
                        ) { (_, instruction) ->
                            Text(
                                text = instruction,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("current_step_instruction")
                            )
                        }

                        currentStep.gentleTip?.let { tip ->
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Gentle Circular Focus Timer Ring
                        GentleTimerRing(
                            remainingSeconds = uiState.timerRemainingSeconds,
                            totalSeconds = uiState.timerTotalSeconds,
                            isRunning = uiState.isTimerRunning,
                            isFinished = uiState.timerFinishedGentleChime,
                            reducedMotionEnabled = reducedMotion
                        )

                        AnimatedVisibility(
                            visible = uiState.timerCueMessage != null && uiState.isTimerRunning,
                            enter = if (reducedMotion) fadeIn(tween(1)) else fadeIn() + expandVertically(),
                            exit = if (reducedMotion) fadeOut(tween(1)) else fadeOut() + shrinkVertically()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(100.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
                                modifier = Modifier.testTag("timer_cue_pill")
                            ) {
                                Text(
                                    text = uiState.timerCueMessage.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Timer Controls Row: Start/Pause + "+1m" + Read Aloud (wraps cleanly on narrow screens)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onToggleTimer,
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("timer_toggle_button"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (uiState.isTimerRunning) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    contentColor = if (uiState.isTimerRunning) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    }
                                )
                            ) {
                                Icon(
                                    imageVector = if (uiState.isTimerRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        uiState.isTimerRunning -> stringResource(R.string.focus_pause_timer)
                                        uiState.timerRemainingSeconds <= 0 ->
                                            "Restart ${formatTimerShort(currentStep.estimatedSeconds)}"
                                        uiState.timerRemainingSeconds < uiState.timerTotalSeconds ->
                                            stringResource(R.string.focus_resume_timer)
                                        else -> "Start ${formatTimerShort(uiState.timerRemainingSeconds)}"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            OutlinedButton(
                                onClick = onAddOneMinute,
                                shape = RoundedCornerShape(100.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("timer_add_minute_button")
                            ) {
                                Text(stringResource(R.string.focus_add_minute))
                            }

                            val voiceOn = uiState.settings.voiceReadAloudEnabled
                            Surface(
                                onClick = {
                                    if (voiceOn) onSpeakStepNow() else onToggleReadAloud()
                                },
                                shape = CircleShape,
                                color = if (voiceOn) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (voiceOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("read_aloud_toggle")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.RecordVoiceOver,
                                        contentDescription = stringResource(R.string.cd_read_aloud_toggle),
                                        tint = if (voiceOn) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (uiState.settings.voiceReadAloudEnabled) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.focus_voice_active),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = onToggleReadAloud,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(stringResource(R.string.focus_mute_voice), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        // Make-it-smaller row: "Too big? Shrink it" & "Split into 2"
                        val isSoundPlaying = uiState.activeSoundscape != SoundscapeType.OFF
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (gentleHaptics) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onShrinkStep()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("shrink_step_button"),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Compress,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.focus_shrink_button),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    if (gentleHaptics) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSplitStepInTwo()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("split_step_two_button"),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.CallSplit,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.focus_split_two_button),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // ADHD Focus Relief Row: Park a Distraction Thought + Skip Blocked Step to Later
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val parkedCount = uiState.parkedThoughts.size
                            Surface(
                                onClick = { showParkThoughtDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("park_thought_button"),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lightbulb,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (parkedCount > 0) {
                                            "${stringResource(R.string.focus_park_thought)} ($parkedCount)"
                                        } else {
                                            stringResource(R.string.focus_park_thought)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (session.canSkipToLater) {
                                Surface(
                                    onClick = {
                                        if (gentleHaptics) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        onSkipStepToLater()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("skip_step_later_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SkipNext,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.focus_skip_later),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Sensory Comfort Row: Soundscape Picker + Zero-Shame 10s Drift Refocus
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = { showSoundscapePicker = !showSoundscapePicker },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("soundscape_toggle_button"),
                                shape = MaterialTheme.shapes.medium,
                                color = if (isSoundPlaying) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSoundPlaying || showSoundscapePicker) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isSoundPlaying) {
                                            Icons.Filled.GraphicEq
                                        } else {
                                            Icons.AutoMirrored.Outlined.VolumeOff
                                        },
                                        contentDescription = null,
                                        tint = if (isSoundPlaying) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isSoundPlaying) {
                                            "Sound: ${uiState.activeSoundscape.label}"
                                        } else {
                                            stringResource(R.string.soundscape_picker_title)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    if (gentleHaptics) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onPauseForDriftReset()
                                    showRefocusDialog = true
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("refocus_drift_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Air,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.focus_refocus_drift),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Inline Soundscape Selector (Off / Brown / Pink / Rain)
                        AnimatedVisibility(
                            visible = showSoundscapePicker,
                            enter = if (reducedMotion) fadeIn(tween(1)) else expandVertically() + fadeIn(),
                            exit = if (reducedMotion) fadeOut(tween(1)) else shrinkVertically() + fadeOut()
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SoundscapeType.entries.forEach { sound ->
                                    val selected = uiState.activeSoundscape == sound
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectSoundscape(sound) },
                                        label = {
                                            Text(
                                                text = sound.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        modifier = Modifier.testTag("soundscape_chip_${sound.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Primary Dopamine Action: Done! Next tiny step
                val isLastStep = !currentStep.isCompleted && session.incompleteCount == 1
                Button(
                    onClick = {
                        if (gentleHaptics) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        if (!reducedMotion) {
                            pebbleBurstTrigger++
                        }
                        onCompleteStep()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("complete_step_button"),
                    shape = MaterialTheme.shapes.large,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (isLastStep) Icons.Filled.Stars else Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isLastStep) {
                            stringResource(R.string.focus_done_finish)
                        } else {
                            stringResource(R.string.focus_done_next)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                // Shame-Free Partial Completion Action: Bank Win & Stop Here
                OutlinedButton(
                    onClick = {
                        if (gentleHaptics) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onBankWinAndStop()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("bank_win_button"),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Spa,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.focus_bank_win),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Collapsible "Up Next" Drawer (Hidden by default to prevent overwhelm!)
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showUpNextDrawer = !showUpNextDrawer }
                                .padding(horizontal = 18.dp, vertical = 16.dp)
                                .testTag("up_next_drawer_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val remainingAfterCurrent = session.steps.withIndex().count { (i, s) ->
                                !s.isCompleted && i != session.currentStepIndex
                            }
                            Text(
                                text = if (remainingAfterCurrent > 0) {
                                    stringResource(R.string.focus_up_next_format, remainingAfterCurrent)
                                } else {
                                    stringResource(R.string.focus_last_step_hint)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (showUpNextDrawer) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(
                            visible = showUpNextDrawer,
                            enter = if (reducedMotion) fadeIn(tween(1)) else expandVertically() + fadeIn(),
                            exit = if (reducedMotion) fadeOut(tween(1)) else shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isEditingSteps) {
                                            "Reorder, edit text, or adjust timers"
                                        } else {
                                            "Tap any step to jump there"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { isEditingSteps = !isEditingSteps },
                                        modifier = Modifier.testTag("toggle_edit_steps_button")
                                    ) {
                                        Icon(
                                            imageVector = if (isEditingSteps) Icons.Filled.Check else Icons.Filled.Edit,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            if (isEditingSteps) {
                                                stringResource(R.string.focus_done_editing)
                                            } else {
                                                stringResource(R.string.focus_edit_steps)
                                            }
                                        )
                                    }
                                }

                                session.steps.forEachIndexed { index, step ->
                                    val isCurrent = index == session.currentStepIndex
                                    Surface(
                                        onClick = {
                                            if (isEditingSteps) {
                                                editingStepIndex = index
                                            } else {
                                                onJumpToStep(index)
                                            }
                                        },
                                        shape = MaterialTheme.shapes.medium,
                                        color = when {
                                            isCurrent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                            step.isCompleted -> MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                                            else -> MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (step.isCompleted) {
                                                        Icons.Filled.CheckCircle
                                                    } else {
                                                        Icons.Filled.Spa
                                                    },
                                                    contentDescription = null,
                                                    tint = if (step.isCompleted) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = "${index + 1}. ${step.instruction}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (step.isCompleted) {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(100.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = formatTimerShort(step.estimatedSeconds),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }

                                            if (isEditingSteps) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 6.dp, end = 6.dp, bottom = 4.dp),
                                                    horizontalArrangement = Arrangement.End,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IconButton(
                                                        onClick = { onMoveStep(index, index - 1) },
                                                        enabled = index > 0,
                                                        modifier = Modifier.testTag("move_step_up_$index")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.KeyboardArrowUp,
                                                            contentDescription = stringResource(R.string.cd_move_step_up)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onMoveStep(index, index + 1) },
                                                        enabled = index < session.steps.lastIndex,
                                                        modifier = Modifier.testTag("move_step_down_$index")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                                            contentDescription = stringResource(R.string.cd_move_step_down)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { editingStepIndex = index },
                                                        modifier = Modifier.testTag("edit_step_$index")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Edit,
                                                            contentDescription = stringResource(R.string.cd_edit_step),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onDeleteStep(index) },
                                                        enabled = session.steps.size > 1,
                                                        modifier = Modifier.testTag("delete_step_$index")
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.DeleteOutline,
                                                            contentDescription = stringResource(R.string.cd_delete_step),
                                                            tint = if (session.steps.size > 1) {
                                                                MaterialTheme.colorScheme.error
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Inline add tiny step
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = newStepDraft,
                                        onValueChange = { newStepDraft = it },
                                        placeholder = { Text("Add another 2-min step…") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.medium
                                    )
                                    IconButton(
                                        onClick = {
                                            if (newStepDraft.isNotBlank()) {
                                                onAddStep(newStepDraft)
                                                newStepDraft = ""
                                            }
                                        },
                                        modifier = Modifier.testTag("add_step_inline_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Add tiny step",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            if (pebbleBurstTrigger > 0 && !reducedMotion) {
                GentlePebbleBurstOverlay(
                    trigger = pebbleBurstTrigger,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (showParkThoughtDialog) {
        ParkDistractionDialog(
            onDismiss = { showParkThoughtDialog = false },
            onPark = { thought ->
                onParkThought(thought)
                showParkThoughtDialog = false
            }
        )
    }

    if (showRefocusDialog) {
        GentleRefocusDialog(
            stepInstruction = currentStep.instruction,
            reducedMotionEnabled = reducedMotion,
            onDismiss = { showRefocusDialog = false },
            onResumeStep = {
                showRefocusDialog = false
                onResumeAfterDriftReset()
            }
        )
    }

    val editIdx = editingStepIndex
    val stepToEdit = editIdx?.let { session.steps.getOrNull(it) }
    if (editIdx != null && stepToEdit != null) {
        EditMicroStepDialog(
            step = stepToEdit,
            onDismiss = { editingStepIndex = null },
            onSave = { updatedText, updatedSeconds ->
                onUpdateStep(editIdx, updatedText, updatedSeconds)
                editingStepIndex = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditMicroStepDialog(
    step: MicroStep,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var draftText by rememberSaveable(step.id) { mutableStateOf(step.instruction) }
    var draftSeconds by rememberSaveable(step.id) { mutableIntStateOf(step.estimatedSeconds) }
    val durationOptions = listOf(30, 60, 90, 120, 180, 300)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Tiny Step") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    label = { Text("Step instruction") },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_step_text_input")
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Step timer duration",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        durationOptions.forEach { secs ->
                            FilterChip(
                                selected = draftSeconds == secs,
                                onClick = { draftSeconds = secs },
                                label = { Text(formatTimerShort(secs)) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draftText, draftSeconds) },
                enabled = draftText.isNotBlank(),
                modifier = Modifier.testTag("save_step_edit_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun DopamineProgressBar(
    progress: Float,
    completed: Int,
    total: Int
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val fillBrush = Brush.horizontalGradient(
        listOf(
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.tertiary
        )
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceAtLeast(if (completed > 0) 0.08f else 0.03f))
                    .height(12.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(fillBrush)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (completed == 0) {
                    "First tiny pebble unlocks momentum"
                } else {
                    "$completed tiny win${if (completed == 1) "" else "s"} earned!"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${((completed.toFloat() / total.coerceAtLeast(1)) * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun QuotaFallbackBanner(
    notice: QuotaNotice,
    onOpenOptions: () -> Unit
) {
    val message = when (notice) {
        is QuotaNotice.UserDailyLimitReached -> stringResource(R.string.quota_notice_limit)
        is QuotaNotice.CloudTemporarilyBusy -> stringResource(R.string.quota_notice_busy)
        is QuotaNotice.OfflineMode -> stringResource(R.string.quota_notice_offline)
        is QuotaNotice.OfflineFirstEnabled -> stringResource(R.string.quota_notice_offline_first)
        is QuotaNotice.CloudErrorFallback -> stringResource(R.string.quota_notice_busy)
        QuotaNotice.None -> return
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("quota_fallback_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onOpenOptions,
                modifier = Modifier.testTag("quota_banner_options_button")
            ) {
                Text(
                    text = stringResource(R.string.quota_options_button),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun GentleTimerRing(
    remainingSeconds: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    isFinished: Boolean,
    reducedMotionEnabled: Boolean
) {
    val fraction = if (totalSeconds > 0) {
        remainingSeconds.toFloat() / totalSeconds.toFloat()
    } else {
        0f
    }
    val animatedSweep by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f) * 360f,
        animationSpec = if (reducedMotionEnabled) snap() else spring(stiffness = Spring.StiffnessMediumLow),
        label = "timer_sweep"
    )
    val haloScale = if (isRunning && !reducedMotionEnabled) {
        val transition = rememberInfiniteTransition(label = "timer_halo")
        val anim by transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "timer_halo_scale"
        )
        anim
    } else {
        1f
    }
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val inFinalMinute = isRunning && totalSeconds > 90 && remainingSeconds in 1..60
    val targetActiveColor = when {
        isFinished -> MaterialTheme.colorScheme.tertiary
        inFinalMinute -> MaterialTheme.colorScheme.tertiary
        isRunning -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.secondary
    }
    val activeColor by animateColorAsState(
        targetValue = targetActiveColor,
        animationSpec = if (reducedMotionEnabled) snap() else tween(durationMillis = 420),
        label = "timer_active_color"
    )

    Box(
        modifier = Modifier.size(164.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (isRunning) {
                drawCircle(
                    color = activeColor.copy(alpha = 0.08f),
                    radius = (size.minDimension / 2f) * haloScale
                )
            }
            val strokePx = 12.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatTimerShort(remainingSeconds),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = when {
                    isFinished -> "Gentle chime!"
                    isRunning -> "Breathing steady…"
                    else -> "No rush"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CelebrationScreen(
    summary: CelebrationSummary,
    reducedMotionEnabled: Boolean,
    onSelectMood: (String) -> Unit,
    onSaveAsPack: () -> Unit,
    onShareWinCard: () -> Unit,
    onShareMessage: (String) -> Unit,
    onBackHome: () -> Unit,
    onViewJar: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardColors = MaterialTheme.colorScheme.toWinCardColors()
    val celebrationBurst = remember { Animatable(if (reducedMotionEnabled) 1f else 0f) }
    LaunchedEffect(reducedMotionEnabled) {
        if (reducedMotionEnabled) {
            celebrationBurst.snapTo(1f)
        } else {
            celebrationBurst.snapTo(0f)
            celebrationBurst.animateTo(1f, animationSpec = tween(durationMillis = 1000))
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Warm celebratory pebble emblem with gentle one-shot floating burst halo
                    val burstProgress = celebrationBurst.value
                    Canvas(modifier = Modifier.size(104.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val burstPalette = listOf(PebbleSage, PebbleTerracotta, PebbleHoney, PebbleRose, PebbleOlive)
                        val haloAlpha = (1f - burstProgress).coerceIn(0f, 1f) * 0.85f
                        if (haloAlpha > 0.02f) {
                            for (i in 0 until 8) {
                                val angle = (i * (Math.PI * 2.0 / 8.0)) - Math.PI / 2.0
                                val dist = size.minDimension * (0.26f + 0.24f * burstProgress)
                                val px = center.x + cos(angle).toFloat() * dist
                                val py = center.y + sin(angle).toFloat() * dist
                                drawCircle(
                                    color = burstPalette[i % burstPalette.size].copy(alpha = haloAlpha),
                                    radius = size.minDimension * (0.055f * (1f - burstProgress * 0.35f)),
                                    center = Offset(px, py)
                                )
                            }
                        }
                        drawCircle(
                            color = PebbleHoney.copy(alpha = 0.22f),
                            radius = size.minDimension * 0.44f
                        )
                        drawCircle(
                            color = PebbleSage,
                            radius = size.minDimension * 0.20f,
                            center = Offset(size.width * 0.37f, size.height * 0.56f)
                        )
                        drawCircle(
                            color = PebbleTerracotta,
                            radius = size.minDimension * 0.18f,
                            center = Offset(size.width * 0.63f, size.height * 0.54f)
                        )
                        drawCircle(
                            color = PebbleHoney,
                            radius = size.minDimension * 0.15f,
                            center = Offset(size.width * 0.5f, size.height * 0.35f)
                        )
                    }

                    Text(
                        text = if (summary.isFullCompletion) {
                            stringResource(R.string.celebration_full_title)
                        } else {
                            stringResource(R.string.celebration_partial_title)
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = summary.taskTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = summary.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "+${summary.completedSteps}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = if (summary.completedSteps == 1) "Pebble" else "Pebbles",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (summary.focusedSeconds >= 60) {
                                        "${summary.focusedSeconds / 60}m"
                                    } else {
                                        "<1m"
                                    },
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Calm Focus",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    // Optional Post-Win Mood Check-In saved to the Wins Jar entry
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.celebration_mood_prompt),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            POST_WIN_MOOD_OPTIONS.forEach { mood ->
                                val selected = summary.selectedMood == mood
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectMood(mood) },
                                    label = {
                                        Text(
                                            text = mood,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag(
                                        "celebration_mood_${mood.lowercase().replace(" ", "_")}"
                                    )
                                )
                            }
                        }
                    }

                    summary.unlockedPaletteName?.let { paletteName ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("celebration_palette_unlock_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "New Palette Unlocked: $paletteName!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (summary.canSaveAsPack) {
                        OutlinedButton(
                            onClick = onSaveAsPack,
                            enabled = !summary.isSavedAsPack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("celebration_save_pack_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = if (summary.isSavedAsPack) {
                                    Icons.Filled.Bookmark
                                } else {
                                    Icons.Outlined.BookmarkBorder
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (summary.isSavedAsPack) {
                                    stringResource(R.string.saved_pack_label)
                                } else {
                                    stringResource(R.string.save_pack_label)
                                }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val res = WinCardShareHelper.shareWinCard(
                                    context = context,
                                    payload = summary.toWinCardPayload(),
                                    colors = cardColors
                                )
                                if (res.isSuccess) {
                                    onShareWinCard()
                                } else {
                                    onShareMessage("Couldn't create the share card right now — try again in a moment.")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("celebration_share_win_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.share_win_card))
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onViewJar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("celebration_view_jar_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(stringResource(R.string.celebration_view_jar))
                    }

                    TextButton(
                        onClick = onBackHome,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("celebration_back_home_button")
                    ) {
                        Text(stringResource(R.string.celebration_back_home))
                    }
                }
            }
        }
    }
}

@Composable
private fun GentlePebbleBurstOverlay(
    trigger: Int,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(1f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 850)
        )
    }

    val p = progress.value
    if (p >= 0.99f) return

    val colors = remember {
        listOf(PebbleSage, PebbleTerracotta, PebbleHoney, PebbleRose, PebbleOlive)
    }

    Canvas(modifier = modifier) {
        val originX = size.width * 0.5f
        val originY = size.height * 0.58f
        val alpha = (1f - p).coerceIn(0f, 1f) * 0.88f
        val maxRadius = size.minDimension * 0.34f
        val pebbleCount = 12
        for (i in 0 until pebbleCount) {
            val angle = -Math.PI + (i.toDouble() / (pebbleCount - 1)) * Math.PI
            val spread = maxRadius * (0.45f + (i % 3) * 0.22f) * p
            val driftUp = size.height * 0.14f * p
            val x = originX + (cos(angle).toFloat() * spread)
            val y = originY + (sin(angle).toFloat() * spread * 0.72f) - driftUp
            val r = (7.dp.toPx() + (i % 3) * 2.dp.toPx()) * (1f - p * 0.35f)
            drawCircle(
                color = colors[i % colors.size].copy(alpha = alpha),
                radius = r,
                center = Offset(x, y)
            )
        }
    }
}

@Composable
private fun ParkDistractionDialog(
    onDismiss: () -> Unit,
    onPark: (String) -> Unit
) {
    var draft by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Lightbulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary
            )
        },
        title = { Text(stringResource(R.string.park_thought_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.park_thought_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(stringResource(R.string.park_thought_placeholder)) },
                    minLines = 2,
                    maxLines = 3,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("park_thought_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPark(draft) },
                enabled = draft.isNotBlank(),
                modifier = Modifier.testTag("confirm_park_thought_button")
            ) {
                Text(stringResource(R.string.park_thought_cta))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun formatTimerShort(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
