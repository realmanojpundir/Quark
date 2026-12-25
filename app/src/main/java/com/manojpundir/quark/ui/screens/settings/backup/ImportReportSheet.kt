package com.manojpundir.quark.ui.screens.settings.backup

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.manojpundir.quark.R
import com.manojpundir.quark.data.backup.ImportMiss
import com.manojpundir.quark.data.backup.ImportReport
import com.manojpundir.quark.ui.components.layout.navigation.LocalMediaNavigator
import com.manojpundir.quark.ui.components.shared.QuarkSheetHeader
import com.manojpundir.quark.ui.components.shared.rememberQuarkSheetState
import kotlinx.coroutines.launch

/**
 * The songs the last playlist import couldn't find, each with a music search for it. The sheet steps
 * aside for the search and is there again on the way back, since the report outlives this page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImportReportSheet(
    report: ImportReport,
    onDismiss: () -> Unit,
) {
    val navigator = LocalMediaNavigator.current
    val sheetState = rememberQuarkSheetState(skipPartiallyExpanded = false)
    val scope = rememberCoroutineScope()
    val count = report.misses.size
    val search: ((ImportMiss) -> Unit)? =
        if (navigator.opensMusicSearch) {
            { miss -> scope.launch { sheetState.hide() }.invokeOnCompletion { navigator.openMusicSearch("${miss.title} ${miss.artist}") } }
        } else {
            null
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        QuarkSheetHeader(
            title = stringResource(R.string.import_report_title),
            subtitle = pluralStringResource(R.plurals.import_report_count, count, count),
            onClose = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
            showDragHandle = false,
        )
        LazyColumn {
            items(report.misses, key = { "${it.title}\n${it.artist}" }) { miss -> MissRow(miss, search) }
        }
    }
}

@Composable
private fun MissRow(
    miss: ImportMiss,
    onSearch: ((ImportMiss) -> Unit)?,
) {
    ListItem(
        headlineContent = { Text(miss.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Text(
                if (miss.artist.isBlank()) {
                    miss.playlist
                } else {
                    stringResource(
                        R.string.import_report_song_source,
                        miss.artist,
                        miss.playlist,
                    )
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent =
            onSearch?.let { search ->
                {
                    IconButton(onClick = { search(miss) }) {
                        Icon(Icons.Outlined.Search, contentDescription = stringResource(R.string.import_report_search, miss.title))
                    }
                }
            },
    )
}
