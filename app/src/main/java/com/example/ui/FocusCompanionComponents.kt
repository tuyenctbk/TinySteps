package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BodyDoubleBuddy
import com.example.data.CoachTone
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyDoubleCompanionStrip(
    selectedBuddy: BodyDoubleBuddy,
    stepIndex: Int,
    isTimerRunning: Boolean,
    coachTone: CoachTone,
    reducedMotionEnabled: Boolean,
    onSelectBuddy: (BodyDoubleBuddy) -> Unit,
    modifier: Modifier = Modifier
) {
    var showBuddyPicker by rememberSaveable { mutableStateOf(false) }

    val effectiveScale = if (isTimerRunning && !reducedMotionEnabled && selectedBuddy != BodyDoubleBuddy.OFF) {
        val pulseTransition = rememberInfiniteTransition(label = "buddy_breath")
        val breathScale by pulseTransition.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "buddy_halo_scale"
        )
        breathScale
    } else {
        0.92f
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val buddyColor = when (selectedBuddy) {
        BodyDoubleBuddy.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
        BodyDoubleBuddy.MILO -> primaryColor
        BodyDoubleBuddy.SAGE -> secondaryColor
        BodyDoubleBuddy.PIP -> tertiaryColor
    }

    val badgeContainerColor = when (selectedBuddy) {
        BodyDoubleBuddy.MILO -> MaterialTheme.colorScheme.primaryContainer
        BodyDoubleBuddy.SAGE -> MaterialTheme.colorScheme.secondaryContainer
        BodyDoubleBuddy.PIP -> MaterialTheme.colorScheme.tertiaryContainer
        BodyDoubleBuddy.OFF -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val badgeContentColor = when (selectedBuddy) {
        BodyDoubleBuddy.MILO -> MaterialTheme.colorScheme.onPrimaryContainer
        BodyDoubleBuddy.SAGE -> MaterialTheme.colorScheme.onSecondaryContainer
        BodyDoubleBuddy.PIP -> MaterialTheme.colorScheme.onTertiaryContainer
        BodyDoubleBuddy.OFF -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val buddyIcon = when (selectedBuddy) {
        BodyDoubleBuddy.OFF -> Icons.Filled.SelfImprovement
        BodyDoubleBuddy.MILO -> Icons.AutoMirrored.Filled.MenuBook
        BodyDoubleBuddy.SAGE -> Icons.Filled.LocalCafe
        BodyDoubleBuddy.PIP -> Icons.Filled.Park
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selectedBuddy == BodyDoubleBuddy.OFF) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selectedBuddy == BodyDoubleBuddy.OFF) {
                MaterialTheme.colorScheme.outlineVariant
            } else {
                buddyColor.copy(alpha = 0.35f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("body_double_companion_strip")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                onClick = { showBuddyPicker = !showBuddyPicker },
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("body_double_toggle_picker")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(42.dp)) {
                            val r = (size.minDimension / 2f) * effectiveScale
                            drawCircle(
                                color = buddyColor.copy(alpha = if (selectedBuddy == BodyDoubleBuddy.OFF) 0.10f else 0.18f),
                                radius = r,
                                center = Offset(size.width / 2f, size.height / 2f)
                            )
                            if (selectedBuddy != BodyDoubleBuddy.OFF && isTimerRunning) {
                                drawCircle(
                                    color = buddyColor.copy(alpha = 0.45f),
                                    radius = r,
                                    center = Offset(size.width / 2f, size.height / 2f),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                        Icon(
                            imageVector = buddyIcon,
                            contentDescription = null,
                            tint = buddyColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (selectedBuddy == BodyDoubleBuddy.OFF) {
                                    stringResource(R.string.body_double_title)
                                } else {
                                    "${selectedBuddy.displayName} • Co-Working"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (selectedBuddy != BodyDoubleBuddy.OFF && isTimerRunning) {
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = badgeContainerColor
                                ) {
                                    Text(
                                        text = "With you",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badgeContentColor,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = selectedBuddy.statusLine(stepIndex, isTimerRunning, coachTone),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = if (showBuddyPicker) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = "Choose quiet body double buddy",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showBuddyPicker,
                enter = if (reducedMotionEnabled) fadeIn(tween(1)) else expandVertically() + fadeIn(),
                exit = if (reducedMotionEnabled) fadeOut(tween(1)) else shrinkVertically() + fadeOut()
            ) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BodyDoubleBuddy.entries.forEach { buddy ->
                        val selected = buddy == selectedBuddy
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onSelectBuddy(buddy)
                                showBuddyPicker = false
                            },
                            label = {
                                Text(
                                    text = buddy.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("body_double_chip_${buddy.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GentleRefocusDialog(
    stepInstruction: String,
    reducedMotionEnabled: Boolean,
    onDismiss: () -> Unit,
    onResumeStep: () -> Unit
) {
    var secondsLeft by rememberSaveable { mutableIntStateOf(10) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    val phaseLabel = when {
        secondsLeft > 6 -> "Inhale slowly through your nose…"
        secondsLeft > 0 -> "Exhale softly & drop your shoulders…"
        else -> "Grounded. Ready whenever you are."
    }

    val targetProgress = (10 - secondsLeft) / 10f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = if (reducedMotionEnabled) snap() else tween(durationMillis = 850),
        label = "refocus_ring_progress"
    )
    val targetBreathScale = when {
        reducedMotionEnabled -> 0.72f
        secondsLeft > 6 -> 0.55f + (10 - secondsLeft) * 0.08f
        else -> 0.87f - (6 - secondsLeft) * 0.045f
    }.coerceIn(0.48f, 0.90f)
    val animatedBreathScale by animateFloatAsState(
        targetValue = targetBreathScale,
        animationSpec = if (reducedMotionEnabled) snap() else tween(durationMillis = 900),
        label = "refocus_breath_scale"
    )
    val ringColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Air,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(R.string.refocus_title),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.refocus_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                // Soft 10-second breathing countdown ring
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val strokePx = 8.dp.toPx()
                        val inset = strokePx / 2f
                        val radius = (size.minDimension - strokePx) / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        drawCircle(
                            color = ringColor.copy(alpha = 0.14f),
                            radius = radius * animatedBreathScale,
                            center = center
                        )
                        drawCircle(
                            color = trackColor,
                            radius = radius,
                            center = center,
                            style = Stroke(width = strokePx)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = if (secondsLeft > 0) "${secondsLeft}s" else "✓",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "RIGHT BACK TO THIS ONE STEP",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stepInstruction,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onResumeStep,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("refocus_return_button")
            ) {
                Text(stringResource(R.string.refocus_back_cta))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.refocus_stay_paused))
            }
        }
    )
}
