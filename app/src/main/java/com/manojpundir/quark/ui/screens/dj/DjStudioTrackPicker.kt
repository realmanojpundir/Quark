package com.manojpundir.quark.ui.screens.dj

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.manojpundir.quark.R
import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.ui.theme.DjStudioColors

@Composable
internal fun MainTrackPickerCard(
    searchQuery: String,
    searchResults: List<Video>,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    localSearchQuery: String,
    localTracks: List<Video>,
    isLoadingLocal: Boolean,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    disk1Queue: List<Video>,
    disk2Queue: List<Video>,
    onQueryChange: (String) -> Unit,
    onLoadMore: () -> Unit,
    onLocalQueryChange: (String) -> Unit,
    onScanDevice: () -> Unit,
    onToggleDisk1: (Video) -> Unit,
    onToggleDisk2: (Video) -> Unit,
    onPlayToPausedDeck: (Video) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isLocalMode by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val filteredLocalTracks =
        remember(localSearchQuery, localTracks) {
            if (localSearchQuery.isBlank()) {
                localTracks
            } else {
                localTracks.filter {
                    it.title.contains(localSearchQuery, ignoreCase = true) ||
                        it.channelName.contains(localSearchQuery, ignoreCase = true)
                }
            }
        }

    Card(
        modifier = modifier,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text =
                        if (isLocalMode) {
                            stringResource(R.string.dj_local_playlist_title)
                        } else {
                            stringResource(R.string.dj_main_playlist_title)
                        },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = { isLocalMode = false },
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor =
                                    if (!isLocalMode) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                contentColor =
                                    if (!isLocalMode) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = stringResource(R.string.dj_source_youtube),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Button(
                        onClick = { isLocalMode = true },
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor =
                                    if (isLocalMode) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                contentColor =
                                    if (isLocalMode) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = stringResource(R.string.dj_source_local),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (isLocalMode) {
                        IconButton(
                            onClick = onScanDevice,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.dj_scan_cd),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            if (!isLocalMode) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text(stringResource(R.string.dj_search_youtube_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.dj_clear_cd))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
            } else {
                OutlinedTextField(
                    value = localSearchQuery,
                    onValueChange = onLocalQueryChange,
                    placeholder = { Text(stringResource(R.string.dj_search_local_hint)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (localSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { onLocalQueryChange("") }) {
                                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.dj_clear_cd))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
            }

            if (!isLocalMode) {
                if (isLoading) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (searchResults.isEmpty()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.dj_no_tracks_found),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                } else {
                    Box(modifier = Modifier.weight(1f)) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(searchResults, key = { index, video -> "${video.id}_$index" }) { _, video ->
                                TrackRowItem(
                                    video = video,
                                    inDisk1 = disk1Queue.any { it.id == video.id },
                                    inDisk2 = disk2Queue.any { it.id == video.id },
                                    onToggleDisk1 = { onToggleDisk1(video) },
                                    onToggleDisk2 = { onToggleDisk2(video) },
                                    onPlayToPausedDeck = { onPlayToPausedDeck(video) },
                                )
                            }

                            if (isLoadingMore) {
                                item {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.5.dp,
                                        )
                                    }
                                }
                            }
                        }

                        DjInfiniteScrollEffect(
                            listState = listState,
                            buffer = 5,
                            enabled = !isLoading && !isLoadingMore && hasMore,
                            onLoadMore = onLoadMore,
                        )
                    }
                }
            } else {
                if (!hasPermission) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(20.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = stringResource(R.string.dj_storage_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.dj_storage_permission_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Button(onClick = onRequestPermission, shape = MaterialTheme.shapes.medium) {
                                Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.dj_grant_permission_scan), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (isLoadingLocal) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(R.string.dj_scanning_local),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (filteredLocalTracks.isEmpty()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text =
                                    if (localTracks.isEmpty()) {
                                        stringResource(R.string.dj_no_local_found)
                                    } else {
                                        stringResource(R.string.dj_no_matching_local)
                                    },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                            Button(onClick = onScanDevice, shape = MaterialTheme.shapes.small) {
                                Text(
                                    text = stringResource(R.string.dj_scan_storage_now),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.weight(1f)) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(filteredLocalTracks, key = { index, video -> "${video.id}_$index" }) { _, video ->
                                TrackRowItem(
                                    video = video,
                                    inDisk1 = disk1Queue.any { it.id == video.id },
                                    inDisk2 = disk2Queue.any { it.id == video.id },
                                    onToggleDisk1 = { onToggleDisk1(video) },
                                    onToggleDisk2 = { onToggleDisk2(video) },
                                    onPlayToPausedDeck = { onPlayToPausedDeck(video) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackRowItem(
    video: Video,
    inDisk1: Boolean,
    inDisk2: Boolean,
    onToggleDisk1: () -> Unit,
    onToggleDisk2: () -> Unit,
    onPlayToPausedDeck: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(onClick = onPlayToPausedDeck),
                contentAlignment = Alignment.Center,
            ) {
                if (video.thumbnailUrl.isNotEmpty()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Box(
                    modifier =
                        Modifier
                            .size(24.dp)
                            .background(DjStudioColors.ConsoleBlack.copy(alpha = 0.6f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.dj_play_cd),
                        tint = DjStudioColors.ConsoleWhite,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = video.channelName.ifEmpty { stringResource(R.string.dj_unknown_artist) },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onToggleDisk1,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor =
                                if (inDisk1) {
                                    DjStudioColors.Deck1Accent.copy(alpha = 0.25f)
                                } else {
                                    DjStudioColors.Deck1Accent
                                },
                            contentColor =
                                if (inDisk1) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    DjStudioColors.ConsoleBlack
                                },
                        ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp),
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        text = if (inDisk1) stringResource(R.string.dj_d1_added) else stringResource(R.string.dj_d1_add),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Button(
                    onClick = onToggleDisk2,
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor =
                                if (inDisk2) {
                                    DjStudioColors.Deck2Accent.copy(alpha = 0.25f)
                                } else {
                                    DjStudioColors.Deck2Accent
                                },
                            contentColor =
                                if (inDisk2) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    DjStudioColors.ConsoleWhite
                                },
                        ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp),
                    shape = MaterialTheme.shapes.extraSmall,
                ) {
                    Text(
                        text = if (inDisk2) stringResource(R.string.dj_d2_added) else stringResource(R.string.dj_d2_add),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainTrackPickerBottomSheet(
    searchQuery: String,
    searchResults: List<Video>,
    isLoading: Boolean,
    disk1Queue: List<Video>,
    disk2Queue: List<Video>,
    onQueryChange: (String) -> Unit,
    onToggleDisk1: (Video) -> Unit,
    onToggleDisk2: (Video) -> Unit,
    onPlayToPausedDeck: (Video) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.dj_main_playlist_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.dj_search_youtube_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.dj_clear_cd))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )

            if (isLoading) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (searchResults.isEmpty()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.dj_no_tracks_short),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(searchResults, key = { index, video -> "${video.id}_$index" }) { _, video ->
                        TrackRowItem(
                            video = video,
                            inDisk1 = disk1Queue.any { it.id == video.id },
                            inDisk2 = disk2Queue.any { it.id == video.id },
                            onToggleDisk1 = { onToggleDisk1(video) },
                            onToggleDisk2 = { onToggleDisk2(video) },
                            onPlayToPausedDeck = { onPlayToPausedDeck(video) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrackOptionsMenuBottomSheet(
    deckNumber: Int,
    index: Int,
    queueSize: Int,
    video: Video,
    onPlay: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSendToOtherDeck: () -> Unit,
    onDelete: () -> Unit,
    onDownloadAudio: () -> Unit,
    onDismiss: () -> Unit,
) {
    val otherDeckNumber = if (deckNumber == 1) 2 else 1
    val targetColor = if (deckNumber == 1) DjStudioColors.Deck2Accent else DjStudioColors.Deck1Accent

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                AsyncImage(
                    model = video.thumbnailUrl.ifBlank { null },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(44.dp)
                            .clip(MaterialTheme.shapes.small),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.dj_track_option_subtitle, deckNumber, index + 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            ListItem(
                headlineContent = { Text(stringResource(R.string.dj_play_track_now), fontWeight = FontWeight.Bold) },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                modifier =
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            onPlay()
                            onDismiss()
                        },
            )

            if (index > 0) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.dj_move_up_queue), fontWeight = FontWeight.Bold) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.ArrowDropUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                onMoveUp()
                                onDismiss()
                            },
                )
            }

            if (index < queueSize - 1) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.dj_move_down_queue), fontWeight = FontWeight.Bold) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    },
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                onMoveDown()
                                onDismiss()
                            },
                )
            }

            ListItem(
                headlineContent = {
                    Text(
                        text = stringResource(R.string.dj_send_to_deck_queue, otherDeckNumber),
                        fontWeight = FontWeight.Bold,
                        color = targetColor,
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = targetColor,
                    )
                },
                modifier =
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            onSendToOtherDeck()
                            onDismiss()
                        },
            )

            if (!video.id.startsWith("local_")) {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.dj_save_audio_title), fontWeight = FontWeight.Bold) },
                    supportingContent = { Text(stringResource(R.string.dj_save_audio_subtitle)) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    modifier =
                        Modifier
                            .clip(MaterialTheme.shapes.small)
                            .clickable {
                                onDownloadAudio()
                                onDismiss()
                            },
                )
            }

            ListItem(
                headlineContent = {
                    Text(
                        text = stringResource(R.string.dj_delete_from_deck_queue, deckNumber),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
                modifier =
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            onDelete()
                            onDismiss()
                        },
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DjInfiniteScrollEffect(
    listState: LazyListState,
    buffer: Int = 5,
    enabled: Boolean = true,
    onLoadMore: () -> Unit,
) {
    val loadMoreTrigger =
        remember(listState, enabled) {
            derivedStateOf {
                val layoutInfo = listState.layoutInfo
                val totalItemsNumber = layoutInfo.totalItemsCount
                val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
                enabled && totalItemsNumber > 0 && lastVisibleItemIndex > (totalItemsNumber - buffer)
            }
        }

    LaunchedEffect(loadMoreTrigger.value) {
        if (loadMoreTrigger.value) {
            onLoadMore()
        }
    }
}
