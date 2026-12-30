package com.manojpundir.quark.ui.components.musicplayer.lyrics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.manojpundir.quark.R
import com.manojpundir.quark.ui.components.shared.QuarkAlertDialog

@Composable
internal fun LyricsEditDialog(
    initialText: String,
    onApply: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val textState = rememberTextFieldState(initialText)
    QuarkAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lyrics_edit)) },
        text = {
            OutlinedTextField(
                state = textState,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                textStyle = MaterialTheme.typography.bodySmall,
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onApply(textState.text.toString())
                    onDismiss()
                },
                enabled = textState.text.isNotBlank(),
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
internal fun LyricsTranslationDialog(
    translatedText: String?,
    host: String?,
    isLoading: Boolean,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    QuarkAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lyrics_translate)) },
        text = {
            if (isLoading) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(R.string.translation_in_progress),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val scrollState = rememberScrollState()
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!host.isNullOrBlank()) {
                        Text(
                            text = stringResource(R.string.translation_by_host, host),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = translatedText.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
        confirmButton = {
            if (!isLoading && !translatedText.isNullOrBlank()) {
                TextButton(onClick = { onCopy(translatedText) }) {
                    Text(stringResource(R.string.lyrics_copy))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}
