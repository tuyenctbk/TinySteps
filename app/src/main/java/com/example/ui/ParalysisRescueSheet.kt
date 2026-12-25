package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PebbleHoney
import com.example.ui.theme.PebbleSage
import com.example.ui.theme.PebbleTerracotta
import kotlinx.coroutines.delay

private val SENSORY_WARMUP_ACTIONS = listOf(
    "Unclench your jaw and drop your shoulders away from your ears.",
    "Wiggle your toes slowly for 5 seconds to wake up your body.",
    "Take one slow sip of water (or just look at where water is).",
    "Press both feet gently into the floor and notice the solid ground.",
    "Touch one cool, warm, or textured object right within arm's reach.",
    "Shake out both hands loosely for 5 seconds to release static.",
    "Look at the farthest object in the room and quietly name its color.",
    "Roll your shoulders backward twice — slow, easy, zero effort."
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParalysisRescueSheet(
    reducedMotionEnabled: Boolean,
    gentleHapticsEnabled: Boolean,
    onDismiss: () -> Unit,
    onBankRescuePebble: (String) -> Unit,
    onLaunchRandomStarter: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current

    // 0 = Grounding Breath (20s), 1 = Tiny Sensory Reset, 2 = Momentum Bridge
    var phase by rememberSaveable { mutableIntStateOf(0) }
    var breathSecondsLeft by rememberSaveable { mutableIntStateOf(20) }
    var actionIndex by rememberSaveable { mutableIntStateOf(SENSORY_WARMUP_ACTIONS.indices.random()) }
    var completedAction by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(phase) {
        if (phase == 0) {
            if (breathSecondsLeft <= 0) {
                breathSecondsLeft = 20
            }
            while (breathSecondsLeft > 0) {
                delay(1000L)
                breathSecondsLeft--
            }
            phase = 1
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 600.dp,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Subtle step indicator pill
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SelfImprovement,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when (phase) {
                            0 -> "60s PARALYSIS RESCUE • STEP 1 OF 2"
                            1 -> "60s PARALYSIS RESCUE • STEP 2 OF 2"
                            else -> "FREEZE BROKEN • YOU'RE MOVING"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    if (reducedMotionEnabled) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else {
                        fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                    }
                },
                label = "rescue_phase_anim"
            ) { currentPhase ->
                when (currentPhase) {
                    0 -> BreathingWarmupPhase(
                        secondsLeft = breathSecondsLeft,
                        reducedMotionEnabled = reducedMotionEnabled,
                        onSkipToSensory = { phase = 1 }
                    )

                    1 -> {
                        val currentAction = SENSORY_WARMUP_ACTIONS[actionIndex]
                        SensoryActionPhase(
                            actionText = currentAction,
                            onShuffle = {
                                actionIndex = (actionIndex + 1 + (0..2).random()) % SENSORY_WARMUP_ACTIONS.size
                            },
                            onComplete = {
                                if (gentleHapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                if (!completedAction) {
                                    completedAction = true
                                    onBankRescuePebble(currentAction)
                                }
                                phase = 2
                            }
                        )
                    }

                    else -> MomentumBridgePhase(
                        onRollStarter = onLaunchRandomStarter,
                        onReturnHome = onDismiss
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun BreathingWarmupPhase(
    secondsLeft: Int,
    reducedMotionEnabled: Boolean,
    onSkipToSensory: () -> Unit
) {
    val breathAnim = remember { Animatable(if (reducedMotionEnabled) 0.78f else 0.56f) }
    var isInhaling by remember { mutableStateOf(true) }

    LaunchedEffect(reducedMotionEnabled) {
        if (reducedMotionEnabled) {
            breathAnim.snapTo(0.78f)
        } else {
            breathAnim.snapTo(0.56f)
            while (true) {
                isInhaling = true
                breathAnim.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(durationMillis = 4000, easing = EaseInOutSine)
                )
                isInhaling = false
                breathAnim.animateTo(
                    targetValue = 0.56f,
                    animationSpec = tween(durationMillis = 4000, easing = EaseInOutSine)
                )
            }
        }
    }

    val breathScale = breathAnim.value
    val cueText = if (reducedMotionEnabled) {
        val elapsed = (20 - secondsLeft).coerceAtLeast(0)
        if ((elapsed / 4) % 2 == 0) "Breathe in gently…" else "Breathe out slowly…"
    } else {
        if (isInhaling) "Breathe in gently…" else "Breathe out slowly…"
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "You're not lazy. Your brain is just overloaded.",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Don't think about any tasks yet. Just follow this gentle circle for 20 seconds.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val circleSize = if (maxWidth < 320.dp) 148.dp else 180.dp
            Box(
                modifier = Modifier.size(circleSize),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(circleSize)) {
                    val maxR = size.minDimension * 0.48f
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.12f),
                        radius = maxR
                    )
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.24f),
                        radius = maxR * breathScale
                    )
                    drawCircle(
                        color = tertiaryColor.copy(alpha = 0.20f),
                        radius = maxR * breathScale * 0.68f
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${secondsLeft}s",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = cueText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        TextButton(
            onClick = onSkipToSensory,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("rescue_skip_breath_button")
        ) {
            Text(stringResource(R.string.rescue_skip_breath))
        }
    }
}

@Composable
private fun SensoryActionPhase(
    actionText: String,
    onShuffle: () -> Unit,
    onComplete: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "One 15-second body reset",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )

        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Spa,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Button(
            onClick = onComplete,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("rescue_complete_action_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.rescue_bank_pebble))
        }

        OutlinedButton(
            onClick = onShuffle,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("rescue_shuffle_action_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.rescue_shuffle_reset))
        }
    }
}

@Composable
private fun MomentumBridgePhase(
    onRollStarter: () -> Unit,
    onReturnHome: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Canvas(modifier = Modifier.size(84.dp)) {
            drawCircle(color = PebbleHoney.copy(alpha = 0.22f), radius = size.minDimension * 0.48f)
            drawCircle(
                color = PebbleSage,
                radius = size.minDimension * 0.21f,
                center = Offset(size.width * 0.38f, size.height * 0.56f)
            )
            drawCircle(
                color = PebbleTerracotta,
                radius = size.minDimension * 0.19f,
                center = Offset(size.width * 0.64f, size.height * 0.52f)
            )
            drawCircle(
                color = PebbleHoney,
                radius = size.minDimension * 0.15f,
                center = Offset(size.width * 0.50f, size.height * 0.34f)
            )
        }

        Text(
            text = "Look at that — you unfroze.",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Your warm pebble is already in your Wins Jar. Want to ride this tiny bit of momentum?",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        FilledTonalButton(
            onClick = onRollStarter,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("rescue_random_starter_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Casino,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.rescue_roll_starter))
        }

        TextButton(
            onClick = onReturnHome,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("rescue_back_home_button")
        ) {
            Text(stringResource(R.string.action_back))
        }
    }
}
