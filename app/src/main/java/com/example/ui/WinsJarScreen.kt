package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.POST_WIN_MOOD_OPTIONS
import com.example.data.WinRecordEntity
import com.example.data.WinsRhythmInsight
import com.example.ui.theme.PebbleCream
import com.example.ui.theme.PebbleHoney
import com.example.ui.theme.PebbleOlive
import com.example.ui.theme.PebbleRose
import com.example.ui.theme.PebbleSage
import com.example.ui.theme.PebbleTerracotta
import com.example.ui.theme.SanctuaryPalette
import com.example.viewmodel.TinyStepsUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

@Composable
fun WinsJarScreen(
    uiState: TinyStepsUiState,
    onRepeatTask: (String) -> Unit,
    onDeleteWin: (Long) -> Unit,
    onSelectPalette: (SanctuaryPalette) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectMoodFilter: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onShareWinCard: () -> Unit = {},
    onShareMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cardColors = MaterialTheme.colorScheme.toWinCardColors()
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    var pendingDeleteWin by remember { mutableStateOf<WinRecordEntity?>(null) }
    val totalSteps = remember(uiState.wins) { uiState.wins.sumOf { it.completedSteps } }
    val totalFocusLabel = remember(uiState.wins, totalSteps) {
        val totalFocusedSeconds = uiState.wins.sumOf { it.focusedSeconds }
        when {
            totalFocusedSeconds >= 60 -> "${totalFocusedSeconds / 60}m"
            totalFocusedSeconds > 0 || totalSteps > 0 -> "<1m"
            else -> "0m"
        }
    }
    val winsInsight = remember(uiState.wins) { uiState.winsInsight }
    val shownWins = remember(uiState.wins, uiState.winsSearchQuery, uiState.selectedWinsMoodFilter) {
        uiState.filteredWins
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val useTwoColumns = maxWidth >= 700.dp
        val maxContentWidth = if (useTwoColumns) 960.dp else 680.dp
        val winRows = remember(shownWins, useTwoColumns) {
            if (useTwoColumns) shownWins.chunked(2) else shownWins.map { listOf(it) }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.wins_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.wins_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Visual Pebble Jar Hero Card
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_wins_jar_hero_1798044006026),
                                contentDescription = stringResource(R.string.cd_wins_jar_art),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                if (isDarkSurface) {
                                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.44f)
                                                } else {
                                                    Color.Transparent
                                                },
                                                MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkSurface) 0.72f else 0.56f),
                                                MaterialTheme.colorScheme.surface.copy(alpha = if (isDarkSurface) 0.96f else 0.95f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (totalSteps == 1) {
                                            "1 Tiny Win Banked"
                                        } else {
                                            "$totalSteps Tiny Wins Banked"
                                        },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "No broken streaks. Only kept pebbles.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LivePebbleJarBadge(pebbleCount = totalSteps)
                            }
                        }

                        // Kind Stats Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatPill(
                                value = "${uiState.wins.size}",
                                label = if (uiState.wins.size == 1) "Session" else "Sessions",
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                value = "$totalSteps",
                                label = if (totalSteps == 1) "Pebble" else "Pebbles",
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                value = totalFocusLabel,
                                label = "Calm Focus",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Unlockable Sanctuary Palettes Section
            item {
                SanctuaryPalettesSection(
                    totalPebbles = totalSteps,
                    activePalette = uiState.settings.selectedPalette,
                    onSelectPalette = onSelectPalette
                )
            }

            // Gentle Rhythm Insights Card (Best time-of-day, strongest energy mode, 7-day pebble rhythm)
            winsInsight?.let { insight ->
                item {
                    WinsRhythmInsightCard(insight = insight)
                }
            }

            if (uiState.wins.isEmpty()) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Spa,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = stringResource(R.string.wins_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.wins_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Wins Jar Search & Mood Filter Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = uiState.winsSearchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text(stringResource(R.string.wins_search_hint)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                if (uiState.winsSearchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") },
                                        modifier = Modifier.testTag("wins_clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.cd_clear_input)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wins_search_input")
                        )

                        val moodCounts = winsInsight?.moodCounts.orEmpty()
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = uiState.selectedWinsMoodFilter == null,
                                    onClick = { onSelectMoodFilter(null) },
                                    label = { Text("${stringResource(R.string.wins_filter_all)} (${uiState.wins.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    modifier = Modifier.testTag("wins_filter_mood_all")
                                )
                            }
                            items(POST_WIN_MOOD_OPTIONS) { mood ->
                                val count = moodCounts[mood] ?: 0
                                val selected = uiState.selectedWinsMoodFilter == mood
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectMoodFilter(mood) },
                                    label = {
                                        Text(if (count > 0) "$mood ($count)" else mood)
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ),
                                    modifier = Modifier.testTag(
                                        "wins_filter_mood_${mood.lowercase().replace(" ", "_")}"
                                    )
                                )
                            }
                        }
                    }
                }

                if (shownWins.isEmpty()) {
                    item {
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No banked wins match that filter yet.",
                                    style = MaterialTheme.typography.titleSmall,
                                    textAlign = TextAlign.Center
                                )
                                TextButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier.testTag("wins_clear_filters_button")
                                ) {
                                    Text("Clear filters")
                                }
                            }
                        }
                    }
                } else {
                    items(winRows, key = { row -> "winrow_${row.joinToString("_") { it.id.toString() }}" }) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            row.forEach { win ->
                                Box(modifier = Modifier.weight(1f)) {
                                    WinHistoryCard(
                                        record = win,
                                        onRepeat = { onRepeatTask(win.taskTitle) },
                                        onShare = {
                                            scope.launch {
                                                val res = WinCardShareHelper.shareWinCard(
                                                    context = context,
                                                    payload = win.toWinCardPayload(),
                                                    colors = cardColors
                                                )
                                                if (res.isSuccess) {
                                                    onShareWinCard()
                                                } else {
                                                    onShareMessage("Couldn't create the share card right now — try again in a moment.")
                                                }
                                            }
                                        },
                                        onDelete = { pendingDeleteWin = win }
                                    )
                                }
                            }
                            if (useTwoColumns && row.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    pendingDeleteWin?.let { winToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteWin = null },
            title = { Text("Remove this banked win?") },
            text = {
                Text("\"${winToDelete.taskTitle}\" will be removed from your Wins Jar.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWin(winToDelete.id)
                        pendingDeleteWin = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWin = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SanctuaryPalettesSection(
    totalPebbles: Int,
    activePalette: SanctuaryPalette,
    onSelectPalette: (SanctuaryPalette) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = stringResource(R.string.palettes_section_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.palettes_section_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(SanctuaryPalette.entries) { palette ->
                val isUnlocked = palette.isUnlocked(totalPebbles)
                val isActive = palette == activePalette

                Card(
                    onClick = { onSelectPalette(palette) },
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier
                        .width(172.dp)
                        .testTag("palette_card_${palette.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(
                                    palette.swatchPrimary,
                                    palette.swatchSecondary,
                                    palette.swatchTertiary
                                ).forEach { swatch ->
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                }
                            }
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Active palette",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else if (!isUnlocked) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Locked palette",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = palette.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = palette.tagline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = when {
                                isActive -> MaterialTheme.colorScheme.primary
                                isUnlocked -> MaterialTheme.colorScheme.surfaceContainerHigh
                                else -> MaterialTheme.colorScheme.tertiaryContainer
                            }
                        ) {
                            Text(
                                text = when {
                                    isActive -> "Active"
                                    isUnlocked -> "Unlocked • Tap"
                                    else -> "${palette.requiredPebbles} pebbles"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isActive -> MaterialTheme.colorScheme.onPrimary
                                    isUnlocked -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WinsRhythmInsightCard(
    insight: WinsRhythmInsight
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wins_rhythm_insight_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.wins_rhythm_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Sweetest Flow",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = insight.bestTimeWindow,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (insight.bestTimePebbles == 1) {
                                "1 pebble"
                            } else {
                                "${insight.bestTimePebbles} pebbles"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Strongest Mode",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = "${insight.strongestEnergyLabel} energy",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (insight.strongestEnergyPebbles == 1) {
                                "1 pebble"
                            } else {
                                "${insight.strongestEnergyPebbles} pebbles"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            // Soft 7-day pebble rhythm dots (no streak guilt!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Last 7 days • resting days are welcome",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val dotSize = if (maxWidth < 300.dp) 28.dp else 32.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        insight.last7Days.forEach { dot ->
                            val hasPebbles = dot.pebbles > 0
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (hasPebbles) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = if (hasPebbles) {
                                        null
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                    modifier = Modifier.size(dotSize)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (hasPebbles) "${dot.pebbles}" else "·",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (hasPebbles) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (hasPebbles) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = dot.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Mood-Linked Insight Tile (shown once user logs at least one post-win mood)
            if (!insight.topMoodLabel.isNullOrBlank() && !insight.moodInsightLine.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.50f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wins_mood_insight_tile")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mood,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "${stringResource(R.string.wins_mood_glow_title)} • ${insight.topMoodLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = insight.moodInsightLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            Text(
                text = insight.gentleTakeaway,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LivePebbleJarBadge(pebbleCount: Int) {
    val outlineColor = MaterialTheme.colorScheme.primary
    val palette = listOf(PebbleSage, PebbleTerracotta, PebbleHoney, PebbleRose, PebbleOlive, PebbleCream)

    Canvas(modifier = Modifier.size(60.dp)) {
        val w = size.width
        val h = size.height
        val neckRadius = 3.dp.toPx()
        val bodyRadius = 8.dp.toPx()
        // Jar neck
        drawRoundRect(
            color = outlineColor.copy(alpha = 0.25f),
            topLeft = Offset(w * 0.30f, h * 0.08f),
            size = Size(w * 0.40f, h * 0.14f),
            cornerRadius = CornerRadius(neckRadius, neckRadius)
        )
        // Jar body
        val bodyTop = h * 0.22f
        val bodyHeight = h * 0.72f
        drawRoundRect(
            color = outlineColor.copy(alpha = 0.10f),
            topLeft = Offset(w * 0.14f, bodyTop),
            size = Size(w * 0.72f, bodyHeight),
            cornerRadius = CornerRadius(bodyRadius, bodyRadius)
        )
        // Draw pebbles stacked softly inside the jar (up to 18 visible)
        val shown = pebbleCount.coerceAtMost(18)
        for (i in 0 until shown) {
            val row = i / 4
            val col = i % 4
            val px = w * (0.26f + col * 0.16f + (sin(i * 1.7f) * 0.02f))
            val py = h * (0.84f - row * 0.13f)
            drawCircle(
                color = palette[i % palette.size],
                radius = w * 0.085f,
                center = Offset(px, py)
            )
        }
        // Glass rim stroke
        drawRoundRect(
            color = outlineColor.copy(alpha = 0.55f),
            topLeft = Offset(w * 0.14f, bodyTop),
            size = Size(w * 0.72f, bodyHeight),
            cornerRadius = CornerRadius(bodyRadius, bodyRadius),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

@Composable
private fun StatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WinHistoryCard(
    record: WinRecordEntity,
    onRepeat: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val pct = ((record.completedSteps.toFloat() / record.totalSteps.coerceAtLeast(1)) * 100).toInt().coerceIn(1, 100)
    val isFull = record.completedSteps >= record.totalSteps
    val formattedDate = remember(record.timestampMillis) {
        SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(record.timestampMillis))
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("win_record_${record.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (isFull) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = if (isFull) "100% Finished" else "$pct% Banked Win",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isFull) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (record.moodTag.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.testTag("win_mood_${record.id}")
                    ) {
                        Text(
                            text = "Felt: ${record.moodTag}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            Text(
                text = record.taskTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${record.completedSteps} of ${record.totalSteps} tiny steps • ${record.energyLevelName} energy • ${record.sourceLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onRepeat,
                    modifier = Modifier.testTag("repeat_win_${record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Do Again")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.testTag("share_win_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.cd_share_win_card),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_win_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove win entry",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
