package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundscapeType
import com.example.data.BodyDoubleBuddy
import com.example.data.CoachTone
import com.example.data.UserSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SensorySetupSheet(
    settings: UserSettings,
    reducedMotionEnabled: Boolean = settings.reducedMotionEnabled,
    onSelectCoachTone: (CoachTone) -> Unit,
    onSelectDefaultSoundscape: (SoundscapeType) -> Unit,
    onToggleCalmLargeText: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onSelectDefaultStepMinutes: (Int) -> Unit,
    onSelectBodyDoubleBuddy: (BodyDoubleBuddy) -> Unit,
    onSkip: () -> Unit,
    onFinish: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onSkip,
        sheetState = sheetState,
        sheetMaxWidth = 600.dp,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with step indicator & Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Spa,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Step ${stepIndex + 1} of 3",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                TextButton(
                    onClick = onSkip,
                    modifier = Modifier.testTag("sensory_setup_skip_button")
                ) {
                    Text(stringResource(R.string.sensory_setup_skip))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.sensory_setup_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Everything is 100% local on your phone and can be tweaked anytime in Sanctuary Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedContent(
                targetState = stepIndex,
                transitionSpec = {
                    if (reducedMotionEnabled) {
                        fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                    } else {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    }
                },
                label = "sensory_setup_step_anim"
            ) { currentStepIndex ->
                when (currentStepIndex) {
                    0 -> {
                        // Step 1: Coach Voice
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "1. Pick how TinySteps talks to you",
                                style = MaterialTheme.typography.titleMedium
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                CoachTone.entries.forEachIndexed { index, tone ->
                                    SegmentedButton(
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = CoachTone.entries.size
                                        ),
                                        onClick = { onSelectCoachTone(tone) },
                                        selected = settings.coachTone == tone,
                                        label = {
                                            Text(
                                                text = tone.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("setup_tone_${tone.name.lowercase()}")
                                    )
                                }
                            }
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = settings.coachTone.subtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "\"${settings.coachTone.celebrationCopy(isFull = false, pct = 50, completed = 2, total = 4)}\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        // Step 2: Sensory Comfort (Soundscape, Calm Large Text, Reduced Motion)
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                text = "2. Set your sensory comfort",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Default Focus Soundscape",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SoundscapeType.entries.forEachIndexed { index, sound ->
                                        SegmentedButton(
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = index,
                                                count = SoundscapeType.entries.size
                                            ),
                                            onClick = { onSelectDefaultSoundscape(sound) },
                                            selected = settings.defaultSoundscape == sound,
                                            label = {
                                                Text(
                                                    text = sound.label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            },
                                            modifier = Modifier.testTag("setup_sound_${sound.name.lowercase()}")
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .toggleable(
                                        value = settings.calmLargeTextEnabled,
                                        role = Role.Switch,
                                        onValueChange = onToggleCalmLargeText
                                    )
                                    .padding(vertical = 4.dp)
                                    .testTag("setup_large_text_switch"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_calm_large_text_title),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Bigger, airier text for tired or overwhelmed eyes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = settings.calmLargeTextEnabled,
                                    onCheckedChange = null
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .toggleable(
                                        value = settings.reducedMotionEnabled,
                                        role = Role.Switch,
                                        onValueChange = onToggleReducedMotion
                                    )
                                    .padding(vertical = 4.dp)
                                    .testTag("setup_reduced_motion_switch"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_reduced_motion_title),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Steady surfaces without floating bursts or pulses.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = settings.reducedMotionEnabled,
                                    onCheckedChange = null
                                )
                            }
                        }
                    }

                    else -> {
                    // Step 3: Default Sprint Timer & Quiet Body Double Buddy
                    val timerOptions = listOf(1, 2, 3, 5)
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "3. Pick your sprint pace & quiet buddy",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.settings_default_timer_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                timerOptions.forEachIndexed { index, mins ->
                                    SegmentedButton(
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = timerOptions.size
                                        ),
                                        onClick = { onSelectDefaultStepMinutes(mins) },
                                        selected = settings.defaultStepMinutes == mins,
                                        label = { Text("${mins}m") },
                                        modifier = Modifier.testTag("setup_timer_${mins}m")
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.body_double_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = settings.bodyDoubleBuddy.quietActivity,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                BodyDoubleBuddy.entries.forEachIndexed { index, buddy ->
                                    SegmentedButton(
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index,
                                            count = BodyDoubleBuddy.entries.size
                                        ),
                                        onClick = { onSelectBodyDoubleBuddy(buddy) },
                                        selected = settings.bodyDoubleBuddy == buddy,
                                        label = {
                                            Text(
                                                text = buddy.shortLabel,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("setup_buddy_${buddy.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            // Bottom Navigation Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (stepIndex > 0) {
                    OutlinedButton(
                        onClick = { stepIndex-- },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("sensory_setup_back_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_back),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = {
                        if (stepIndex < 2) {
                            stepIndex++
                        } else {
                            onFinish()
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(if (stepIndex > 0) 1.4f else 1f)
                        .heightIn(min = 50.dp)
                        .testTag("sensory_setup_next_button")
                ) {
                    Icon(
                        imageVector = if (stepIndex < 2) Icons.Filled.AutoAwesome else Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (stepIndex < 2) {
                            stringResource(R.string.action_next)
                        } else {
                            stringResource(R.string.sensory_setup_finish)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
