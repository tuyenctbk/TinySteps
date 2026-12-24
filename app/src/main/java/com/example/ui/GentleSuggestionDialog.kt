package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engagement.PendingSuggestion
import com.example.engagement.SuggestionType

@Composable
fun GentleSuggestionDialog(
    suggestion: PendingSuggestion,
    onAccept: () -> Unit,
    onLater: () -> Unit,
    onDontAskAgain: () -> Unit
) {
    val icon = when (suggestion.type) {
        SuggestionType.UPDATE_APP -> Icons.Filled.SystemUpdate
        SuggestionType.RATE_APP -> Icons.Filled.Star
        SuggestionType.SHARE_APP -> Icons.Filled.Share
    }
    val titleRes = when (suggestion.type) {
        SuggestionType.UPDATE_APP -> R.string.suggestion_update_title
        SuggestionType.RATE_APP -> R.string.suggestion_rate_title
        SuggestionType.SHARE_APP -> R.string.suggestion_share_title
    }
    val bodyRes = when (suggestion.type) {
        SuggestionType.UPDATE_APP -> R.string.suggestion_update_body
        SuggestionType.RATE_APP -> R.string.suggestion_rate_body
        SuggestionType.SHARE_APP -> R.string.suggestion_share_body
    }
    val ctaRes = when (suggestion.type) {
        SuggestionType.UPDATE_APP -> R.string.suggestion_update_cta
        SuggestionType.RATE_APP -> R.string.suggestion_rate_cta
        SuggestionType.SHARE_APP -> R.string.suggestion_share_cta
    }

    AlertDialog(
        onDismissRequest = onLater,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                TextButton(
                    onClick = onDontAskAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("suggestion_dont_ask_button")
                ) {
                    Text(
                        text = stringResource(R.string.suggestion_dont_ask),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("suggestion_accept_button")
            ) {
                Text(
                    text = stringResource(ctaRes),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLater,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("suggestion_later_button")
            ) {
                Text(
                    text = stringResource(R.string.suggestion_later),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    )
}
