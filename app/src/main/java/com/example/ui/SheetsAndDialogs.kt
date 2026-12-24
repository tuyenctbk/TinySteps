package com.example.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundscapeType
import com.example.data.BodyDoubleBuddy
import com.example.data.CoachTone
import com.example.data.MicroStep
import com.example.data.QuotaStatus
import com.example.data.SavedCustomPack
import com.example.data.UserSettings
import com.example.reminder.DailyCheckInScheduler
import com.example.ui.theme.ThemeMode
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotaOptionsBottomSheet(
    quota: QuotaStatus,
    hasActiveSession: Boolean,
    onDismiss: () -> Unit,
    onUseSmartOfflineSplit: () -> Unit,
    onBrowseChorePacks: () -> Unit,
    onOpenManualChop: () -> Unit,
    onRetryCloudAi: () -> Unit,
    onClaimGraceCredits: () -> Unit,
    onToggleEcoLiteMode: (Boolean) -> Unit,
    onToggleOfflineFirst: (Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val resetCountdown = formatCountdownTo(quota.resetTimestampMillis)
    val totalUsedBreakdown = quota.textSplitsToday + quota.photoSplitsToday + quota.voiceSortsToday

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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.quota_options_title),
                style = MaterialTheme.typography.headlineSmall
            )

            // Live Quota Status, Personal Value Receipt & Reset Countdown Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (quota.ecoLiteMode) "Daily Splits • Eco Lite" else "Daily Smart Splits",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "${quota.remaining} of ${quota.effectiveLimit} left",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }

                    if (totalUsedBreakdown > 0) {
                        Text(
                            text = "Today's receipt: ${quota.textSplitsToday} task splits • ${quota.photoSplitsToday} photos • ${quota.voiceSortsToday} sorted dumps",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.92f),
                            modifier = Modifier.testTag("quota_value_receipt")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Refreshes in $resetCountdown. Chore Packs, Instant Local Splits, Write Steps, and timers stay unlimited.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // Recovery Suggestion 1: One-Time Daily Grace Credits (+3)
            if (quota.canClaimGraceCredits) {
                QuotaOptionRow(
                    icon = Icons.Filled.Bolt,
                    title = "Claim +3 Free Grace Credits",
                    subtitle = "Mid-task right now? Unlock 3 extra Smart Splits once today so you finish calmly.",
                    badge = "Free Today",
                    onClick = onClaimGraceCredits,
                    testTag = "quota_option_claim_grace"
                )
            }

            // Recovery Suggestion 2: Retry online Smart Split
            if (hasActiveSession && !quota.isExhausted) {
                QuotaOptionRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = if (quota.ecoLiteMode) "Try Fast Eco Lite Split" else "Try Smart Split Again",
                    subtitle = "Creates a fresh custom breakdown tailored to your task.",
                    badge = "${quota.remaining} left",
                    onClick = onRetryCloudAi,
                    testTag = "quota_option_retry_ai"
                )
            }

            // Recovery Suggestion 3: Instant Local Split (Unlimited)
            QuotaOptionRow(
                icon = Icons.Filled.OfflineBolt,
                title = "Use Instant Local Split",
                subtitle = "Quick 2-minute step list right on your phone — works even without internet.",
                badge = "Always Unlimited",
                onClick = onUseSmartOfflineSplit,
                testTag = "quota_option_offline_split"
            )

            // Recovery Suggestion 4: Chore Packs Library
            QuotaOptionRow(
                icon = Icons.Filled.LibraryBooks,
                title = "Browse 18 Chore Packs",
                subtitle = "Ready-made step lists for dishes, showers, emails, laundry, and more.",
                badge = "Instant",
                onClick = onBrowseChorePacks,
                testTag = "quota_option_chore_packs"
            )

            // Recovery Suggestion 5: Write Your Own Steps
            QuotaOptionRow(
                icon = Icons.Filled.ContentCut,
                title = "Write Your Own Steps",
                subtitle = "Tap quick starter phrases or paste a list — each line becomes one simple card.",
                badge = "Simple",
                onClick = onOpenManualChop,
                testTag = "quota_option_manual_chop"
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Eco Lite Mode Toggle (Tier 2 high-efficiency routing)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Eco Lite Mode",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Use the lighter, faster model tier to stretch your free daily allowance further.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = quota.ecoLiteMode,
                    onCheckedChange = onToggleEcoLiteMode,
                    modifier = Modifier.testTag("eco_lite_switch")
                )
            }

            // Prefer Instant Local Splits toggle (Tier 3 always-local)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Prefer Instant Local Splits",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Keep your daily Smart Splits saved until you want a custom breakdown.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = quota.preferOfflineFirst,
                    onCheckedChange = onToggleOfflineFirst,
                    modifier = Modifier.testTag("offline_first_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun QuotaOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManualChopBottomSheet(
    initialTitle: String,
    onDismiss: () -> Unit,
    onStartManualPlan: (String, List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var stepsText by remember { mutableStateOf("") }

    val quickChips = listOf(
        "Stand up and take one slow breath",
        "Open just the 1 app, folder, or tab needed",
        "Gather essentials into one spot",
        "Set a 2-min timer and do just 3 items",
        "Write 2 messy bullet points (no editing)",
        "Pause and bank this win!"
    )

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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Quick Manual Chop",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Tap starter chips or paste lines below — every line becomes one calm 2-minute focus card.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task Name") },
                placeholder = { Text("e.g. Tidy desk corner") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_chop_title_input")
            )

            Text(
                text = "Tap to add instant 2-minute chips:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickChips.forEach { chip ->
                    FilterChip(
                        selected = false,
                        onClick = {
                            stepsText = if (stepsText.isBlank()) chip else "$stepsText\n$chip"
                        },
                        label = { Text("+ $chip", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = stepsText,
                onValueChange = { stepsText = it },
                label = { Text("One tiny step per line") },
                placeholder = { Text("Grab a trash bag\nPick up 3 items\nWipe the counter") },
                minLines = 4,
                maxLines = 7,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_chop_steps_input")
            )

            val parsedLines = stepsText
                .lines()
                .map { it.trim().removePrefix("-").removePrefix("•").trim() }
                .filter { it.isNotBlank() }

            Button(
                onClick = { onStartManualPlan(title, parsedLines) },
                enabled = parsedLines.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("manual_chop_start_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Focus Shield (${parsedLines.size} steps)")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onToggleOfflineFirst: (Boolean) -> Unit,
    onSelectDefaultSoundscape: (SoundscapeType) -> Unit,
    onToggleTimerChime: (Boolean) -> Unit,
    onToggleTimerHalfwayCues: (Boolean) -> Unit,
    onUpdateDailyReminder: (Boolean, Int, Int) -> Unit,
    onToggleVoiceReadAloud: (Boolean) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onToggleGentleHaptics: (Boolean) -> Unit,
    onSelectDefaultStepMinutes: (Int) -> Unit,
    onToggleAutoStartNextStep: (Boolean) -> Unit,
    onSelectCoachTone: (CoachTone) -> Unit,
    onToggleCalmLargeText: (Boolean) -> Unit,
    onSelectBodyDoubleBuddy: (BodyDoubleBuddy) -> Unit,
    onReplaySensorySetup: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onOpenQuotaSheet: () -> Unit,
    onClearLocalCache: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showMoreOptions by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateDailyReminder(true, settings.dailyReminderHour, settings.dailyReminderMinute)
        } else {
            onUpdateDailyReminder(false, settings.dailyReminderHour, settings.dailyReminderMinute)
        }
    }
    val openReminderTimePicker: () -> Unit = {
        TimePickerDialog(
            context,
            { _, hourOfDay, minuteOfHour ->
                onUpdateDailyReminder(true, hourOfDay, minuteOfHour)
            },
            settings.dailyReminderHour,
            settings.dailyReminderMinute,
            false
        ).show()
    }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = stringResource(R.string.settings_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ── EVERYDAY COMFORT ─────────────────────────────────────────────
            Text(
                text = stringResource(R.string.settings_everyday_comfort),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            // Theme selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_appearance),
                    style = MaterialTheme.typography.titleSmall
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ThemeMode.entries.size
                            ),
                            onClick = { onSelectTheme(mode) },
                            selected = settings.themeMode == mode,
                            label = {
                                Text(
                                    text = when (mode) {
                                        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_auto)
                                        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                                        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            // Default Step Timer (1m / 2m / 3m / 5m)
            val timerMinuteOptions = listOf(1, 2, 3, 5)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_default_timer_title),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(R.string.settings_default_timer_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    timerMinuteOptions.forEachIndexed { index, mins ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = timerMinuteOptions.size
                            ),
                            onClick = { onSelectDefaultStepMinutes(mins) },
                            selected = settings.defaultStepMinutes == mins,
                            label = { Text("${mins}m", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("settings_timer_${mins}m")
                        )
                    }
                }
            }

            // Coach Tone selector (Warm / Calm / Playful)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_coach_tone_title),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = settings.coachTone.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            label = { Text(tone.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("settings_tone_${tone.name.lowercase()}")
                        )
                    }
                }
            }

            // Default Focus Soundscape selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_bg_sound),
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = stringResource(R.string.settings_bg_sound_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            label = { Text(sound.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("settings_soundscape_${sound.name.lowercase()}")
                        )
                    }
                }
            }

            // Quiet Body Double Buddy selector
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
                            label = { Text(buddy.shortLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("settings_buddy_${buddy.name.lowercase()}")
                        )
                    }
                }
            }

            SettingsToggleRow(
                title = stringResource(R.string.settings_calm_large_text_title),
                subtitle = stringResource(R.string.settings_calm_large_text_subtitle),
                checked = settings.calmLargeTextEnabled,
                onCheckedChange = onToggleCalmLargeText,
                testTag = "settings_calm_large_text_switch"
            )

            // Replay First-Run Calm Sensory Setup
            OutlinedButton(
                onClick = onReplaySensorySetup,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_replay_sensory_setup")
            ) {
                Icon(
                    imageVector = Icons.Filled.Spa,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_replay_sensory_setup))
            }

            // Optional Gentle Daily Check-In Reminder (Zero guilt, easy pause toggle)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_daily_reminder_title),
                        subtitle = stringResource(R.string.settings_daily_reminder_subtitle),
                        checked = settings.dailyReminderEnabled,
                        onCheckedChange = { wantEnabled ->
                            if (!wantEnabled) {
                                onUpdateDailyReminder(false, settings.dailyReminderHour, settings.dailyReminderMinute)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onUpdateDailyReminder(true, settings.dailyReminderHour, settings.dailyReminderMinute)
                            }
                        },
                        testTag = "settings_daily_reminder_switch"
                    )
                    if (settings.dailyReminderEnabled) {
                        OutlinedButton(
                            onClick = openReminderTimePicker,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_daily_reminder_time_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Quiet time: ${DailyCheckInScheduler.formatTime(settings.dailyReminderHour, settings.dailyReminderMinute)}"
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ── MORE OPTIONS (COLLAPSIBLE FOR CLEANER UX) ────────────────────
            Surface(
                onClick = { showMoreOptions = !showMoreOptions },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_more_options_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_more_options),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings_more_options_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = if (showMoreOptions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(
                visible = showMoreOptions,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsToggleRow(
                        title = stringResource(R.string.settings_auto_start_title),
                        subtitle = stringResource(R.string.settings_auto_start_subtitle),
                        checked = settings.autoStartNextStep,
                        onCheckedChange = onToggleAutoStartNextStep,
                        testTag = "settings_auto_start_switch"
                    )

                    SettingsToggleRow(
                        title = "Soft Timer Chime",
                        subtitle = "Play a gentle bell sound when each step timer finishes.",
                        checked = settings.timerChimeEnabled,
                        onCheckedChange = onToggleTimerChime,
                        testTag = "settings_timer_chime_switch"
                    )

                    SettingsToggleRow(
                        title = stringResource(R.string.settings_timer_cues_title),
                        subtitle = stringResource(R.string.settings_timer_cues_subtitle),
                        checked = settings.timerHalfwayCuesEnabled,
                        onCheckedChange = onToggleTimerHalfwayCues,
                        testTag = "settings_timer_cues_switch"
                    )

                    SettingsToggleRow(
                        title = "Read Steps Aloud",
                        subtitle = "Have your phone calmly speak each step as you move forward.",
                        checked = settings.voiceReadAloudEnabled,
                        onCheckedChange = onToggleVoiceReadAloud,
                        testTag = "settings_read_aloud_switch"
                    )

                    SettingsToggleRow(
                        title = stringResource(R.string.settings_reduced_motion_title),
                        subtitle = stringResource(R.string.settings_reduced_motion_subtitle),
                        checked = settings.reducedMotionEnabled,
                        onCheckedChange = onToggleReducedMotion,
                        testTag = "settings_reduced_motion_switch"
                    )

                    SettingsToggleRow(
                        title = stringResource(R.string.settings_gentle_haptics_title),
                        subtitle = stringResource(R.string.settings_gentle_haptics_subtitle),
                        checked = settings.gentleHapticsEnabled,
                        onCheckedChange = onToggleGentleHaptics,
                        testTag = "settings_gentle_haptics_switch"
                    )

                    SettingsToggleRow(
                        title = "Prefer Instant Local Splits",
                        subtitle = "Always use fast local steps first to save your online Smart Splits.",
                        checked = settings.quotaStatus.preferOfflineFirst,
                        onCheckedChange = onToggleOfflineFirst,
                        testTag = "settings_offline_first_switch"
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Backup & Restore (zero login, private local file)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.settings_backup_title),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = stringResource(R.string.settings_backup_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportBackupLauncher.launch("tinysteps-backup.json") },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("export_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Upload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_save_backup),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    importBackupLauncher.launch(
                                        arrayOf("application/json", "text/plain", "*/*")
                                    )
                                },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("import_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_restore),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Daily Smart Splits & Saved Splits Cleanup
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(onClick = {
                            onDismiss()
                            onOpenQuotaSheet()
                        }) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Smart Splits (${settings.quotaStatus.remaining}/${settings.quotaStatus.dailyLimit})",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        TextButton(onClick = onClearLocalCache) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.settings_clear_splits),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditCustomPackBottomSheet(
    pack: SavedCustomPack,
    onDismiss: () -> Unit,
    onSave: (Long, String, List<MicroStep>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(pack.id) { mutableStateOf(pack.title) }
    val editableSteps = remember(pack.id) {
        mutableStateListOf<MicroStep>().apply { addAll(pack.steps) }
    }
    val durationPresets = listOf(30, 60, 90, 120, 180, 300)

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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (pack.id == 0L) "Create Custom Chore Pack" else "Edit Saved Chore Pack",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Customize titles, reorder steps, and tap timer pills to adjust step durations — stored 100% locally on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Pack Name") },
                placeholder = { Text("e.g. Evening Kitchen Reset") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_pack_title_input")
            )

            editableSteps.forEachIndexed { index, step ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = step.instruction,
                            onValueChange = { updated ->
                                editableSteps[index] = step.copy(
                                    instruction = updated,
                                    originalInstruction = updated
                                )
                            },
                            label = { Text("Step ${index + 1}") },
                            minLines = 1,
                            maxLines = 3,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_pack_step_input_$index")
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = true,
                                onClick = {
                                    val curIdx = durationPresets.indexOf(step.estimatedSeconds)
                                    val nextSecs = durationPresets[(curIdx + 1) % durationPresets.size]
                                    editableSteps[index] = step.copy(estimatedSeconds = nextSecs)
                                },
                                label = { Text("Timer: ${formatStepSeconds(step.estimatedSeconds)}") },
                                modifier = Modifier.testTag("edit_pack_step_timer_$index")
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val item = editableSteps.removeAt(index)
                                            editableSteps.add(index - 1, item)
                                        }
                                    },
                                    enabled = index > 0,
                                    modifier = Modifier.testTag("edit_pack_move_up_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowUp,
                                        contentDescription = stringResource(R.string.cd_move_step_up)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (index < editableSteps.lastIndex) {
                                            val item = editableSteps.removeAt(index)
                                            editableSteps.add(index + 1, item)
                                        }
                                    },
                                    enabled = index < editableSteps.lastIndex,
                                    modifier = Modifier.testTag("edit_pack_move_down_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.cd_move_step_down)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (editableSteps.size > 1) {
                                            editableSteps.removeAt(index)
                                        }
                                    },
                                    enabled = editableSteps.size > 1,
                                    modifier = Modifier.testTag("edit_pack_delete_step_$index")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_step),
                                        tint = if (editableSteps.size > 1) {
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

            OutlinedButton(
                onClick = {
                    editableSteps.add(MicroStep(instruction = "", estimatedSeconds = 120))
                },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("edit_pack_add_step_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Tiny Step")
            }

            val validSteps = editableSteps.filter { it.instruction.isNotBlank() }
            Button(
                onClick = { onSave(pack.id, title, validSteps) },
                enabled = validSteps.isNotEmpty(),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("edit_pack_save_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Chore Pack (${validSteps.size} steps)")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun formatStepSeconds(seconds: Int): String {
    val mins = seconds / 60
    val rem = seconds % 60
    return when {
        mins == 0 -> "${rem}s"
        rem == 0 -> "${mins}m"
        else -> "${mins}m ${rem}s"
    }
}

private fun formatCountdownTo(targetMillis: Long): String {
    val diff = (targetMillis - System.currentTimeMillis()).coerceAtLeast(60_000L)
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}
