package com.manojpundir.quark.ui.screens.dj

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.manojpundir.quark.R
import com.manojpundir.quark.ui.theme.DjStudioColors
import kotlinx.coroutines.launch

@Composable
fun DjStudioScreen(
    onBackClick: () -> Unit,
    viewModel: DjStudioViewModel = hiltViewModel(),
) {
    MaterialTheme(colorScheme = darkColorScheme()) {
        var showTrackPickerSheet by remember { mutableStateOf(false) }
        var showExitConfirmationDialog by remember { mutableStateOf(false) }
        val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
        val coroutineScope = rememberCoroutineScope()
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        val snackbarHostState = remember { SnackbarHostState() }
        var selectedTrackForOptions by remember { mutableStateOf<TrackOptionTarget?>(null) }

        val snackbarMessage = viewModel.snackbarMessage.value
        LaunchedEffect(snackbarMessage) {
            if (snackbarMessage != null) {
                snackbarHostState.showSnackbar(snackbarMessage)
                viewModel.clearSnackbar()
            }
        }

        LaunchedEffect(pagerState.currentPage) {
            if (pagerState.currentPage != 0) {
                keyboardController?.hide()
                focusManager.clearFocus()
            }
        }

        val context = LocalContext.current

        val audioPermission =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_AUDIO
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }

        var hasAudioPermission by remember {
            mutableStateOf(
                ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED,
            )
        }

        val permissionDeniedMessage = stringResource(R.string.dj_storage_permission_toast)
        val permissionLauncher =
            rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                hasAudioPermission = granted
                if (granted) {
                    viewModel.scanDeviceTracks()
                } else {
                    viewModel.snackbarMessage.value = permissionDeniedMessage
                }
            }

        LaunchedEffect(hasAudioPermission) {
            if (hasAudioPermission) {
                viewModel.scanDeviceTracks()
            }
        }

        DisposableEffect(Unit) {
            val activity = context.findActivity()
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            onDispose {
                activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        val audioPickerLauncher =
            rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument(),
            ) { uri ->
                uri?.let { viewModel.addCustomFx(context, it) }
            }

        BackHandler(enabled = true) {
            showExitConfirmationDialog = true
        }

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .background(
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        MaterialTheme.colorScheme.surface,
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    ),
                            ),
                        ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.dj_studio_title),
                            style =
                                MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.5).sp,
                                ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    if (pagerState.currentPage != 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            DiskDeckCard(
                                deckNumber = 1,
                                queue = viewModel.disk1Queue,
                                currentIndex = viewModel.currentDisk1Index.intValue,
                                isPlaying = viewModel.isPlayingDisk1.value,
                                isLoading = viewModel.isLoadingDisk1.value,
                                currentPosition = viewModel.currentPositionDisk1.longValue,
                                duration = viewModel.durationDisk1.longValue,
                                cueA = viewModel.cueADisk1.value,
                                cueB = viewModel.cueBDisk1.value,
                                peakLevel = viewModel.audioPeakDisk1.floatValue * viewModel.volume1.floatValue,
                                volume = viewModel.volume1.floatValue,
                                onVolumeChange = { viewModel.setVolume1(it) },
                                bass = viewModel.bassDisk1.floatValue,
                                onBassChange = { viewModel.setEqDisk1(it, viewModel.midDisk1.floatValue, viewModel.trebleDisk1.floatValue) },
                                mid = viewModel.midDisk1.floatValue,
                                onMidChange = { viewModel.setEqDisk1(viewModel.bassDisk1.floatValue, it, viewModel.trebleDisk1.floatValue) },
                                treble = viewModel.trebleDisk1.floatValue,
                                onTrebleChange = { viewModel.setEqDisk1(viewModel.bassDisk1.floatValue, viewModel.midDisk1.floatValue, it) },
                                filter = viewModel.filterDisk1.floatValue,
                                onFilterChange = { viewModel.setFilterDisk1(it) },
                                pitch = viewModel.pitchDisk1.floatValue,
                                onPitchChange = { viewModel.setPitchDisk1(it) },
                                bpm = viewModel.getBpmDisk1(),
                                onSyncDeck = { viewModel.syncDeck1ToDeck2() },
                                onBeatJump = { beats -> viewModel.beatJumpDisk1(beats) },
                                onTogglePlay = { viewModel.togglePlayDisk1() },
                                onSeekTo = { pos -> viewModel.seekToDisk1(pos) },
                                onSetCueA = { viewModel.setHotCueA(1) },
                                onSetCueB = { viewModel.setHotCueB(1) },
                                onJumpCueA = { viewModel.jumpToCueA(1) },
                                onJumpCueB = { viewModel.jumpToCueB(1) },
                                onResetCueA = { viewModel.resetHotCueA(1) },
                                onResetCueB = { viewModel.resetHotCueB(1) },
                                onPitchSpinDown = { viewModel.applyPitchSpinDown(1) },
                                onPitchSpinUp = { viewModel.applyPitchSpinUp(1) },
                                accentColor = DjStudioColors.Deck1Accent,
                                modifier = Modifier.weight(1f),
                            )

                            DiskDeckCard(
                                deckNumber = 2,
                                queue = viewModel.disk2Queue,
                                currentIndex = viewModel.currentDisk2Index.intValue,
                                isPlaying = viewModel.isPlayingDisk2.value,
                                isLoading = viewModel.isLoadingDisk2.value,
                                currentPosition = viewModel.currentPositionDisk2.longValue,
                                duration = viewModel.durationDisk2.longValue,
                                cueA = viewModel.cueADisk2.value,
                                cueB = viewModel.cueBDisk2.value,
                                peakLevel = viewModel.audioPeakDisk2.floatValue * viewModel.volume2.floatValue,
                                volume = viewModel.volume2.floatValue,
                                onVolumeChange = { viewModel.setVolume2(it) },
                                bass = viewModel.bassDisk2.floatValue,
                                onBassChange = { viewModel.setEqDisk2(it, viewModel.midDisk2.floatValue, viewModel.trebleDisk2.floatValue) },
                                mid = viewModel.midDisk2.floatValue,
                                onMidChange = { viewModel.setEqDisk2(viewModel.bassDisk2.floatValue, it, viewModel.trebleDisk2.floatValue) },
                                treble = viewModel.trebleDisk2.floatValue,
                                onTrebleChange = { viewModel.setEqDisk2(viewModel.bassDisk2.floatValue, viewModel.midDisk2.floatValue, it) },
                                filter = viewModel.filterDisk2.floatValue,
                                onFilterChange = { viewModel.setFilterDisk2(it) },
                                pitch = viewModel.pitchDisk2.floatValue,
                                onPitchChange = { viewModel.setPitchDisk2(it) },
                                bpm = viewModel.getBpmDisk2(),
                                onSyncDeck = { viewModel.syncDeck2ToDeck1() },
                                onBeatJump = { beats -> viewModel.beatJumpDisk2(beats) },
                                onTogglePlay = { viewModel.togglePlayDisk2() },
                                onSeekTo = { pos -> viewModel.seekToDisk2(pos) },
                                onSetCueA = { viewModel.setHotCueA(2) },
                                onSetCueB = { viewModel.setHotCueB(2) },
                                onJumpCueA = { viewModel.jumpToCueA(2) },
                                onJumpCueB = { viewModel.jumpToCueB(2) },
                                onResetCueA = { viewModel.resetHotCueA(2) },
                                onResetCueB = { viewModel.resetHotCueB(2) },
                                onPitchSpinDown = { viewModel.applyPitchSpinDown(2) },
                                onPitchSpinUp = { viewModel.applyPitchSpinUp(2) },
                                accentColor = DjStudioColors.Deck2Accent,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        MasterCrossfaderConsoleCard(
                            masterVolume = viewModel.masterVolume.floatValue,
                            crossfader = viewModel.crossfader.floatValue,
                            masterPeak = viewModel.masterAudioPeak.floatValue,
                            onMasterVolumeChange = { viewModel.setMasterVolume(it) },
                            onCrossfaderChange = { viewModel.setCrossfader(it) },
                            isMasterMuted = viewModel.isMasterMuted.value,
                            onToggleMasterMute = { viewModel.toggleMasterMute() },
                            isAutomixActive = viewModel.isAutomixActive.value,
                            onToggleAutomix = { viewModel.toggleAutomix() },
                            isAutoCrossfading = viewModel.isAutoCrossfading.value,
                            onTriggerAutoCrossfade = { viewModel.triggerManualAutoCrossfade() },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                    ) { page ->
                        when (page) {
                            0 -> {
                                MainTrackPickerCard(
                                    searchQuery = viewModel.searchQuery.value,
                                    searchResults = viewModel.searchResults,
                                    isLoading = viewModel.isLoadingSearch.value,
                                    isLoadingMore = viewModel.isLoadingMoreSearch.value,
                                    hasMore = viewModel.hasMoreSearchResults,
                                    localSearchQuery = viewModel.localSearchQuery.value,
                                    localTracks = viewModel.localTracks,
                                    isLoadingLocal = viewModel.isLoadingLocalTracks.value,
                                    hasPermission = hasAudioPermission,
                                    onRequestPermission = { permissionLauncher.launch(audioPermission) },
                                    disk1Queue = viewModel.disk1Queue,
                                    disk2Queue = viewModel.disk2Queue,
                                    onQueryChange = { viewModel.onSearchQueryChanged(it) },
                                    onLoadMore = { viewModel.loadMoreSearch() },
                                    onLocalQueryChange = { viewModel.onLocalSearchQueryChanged(it) },
                                    onScanDevice = { viewModel.scanDeviceTracks() },
                                    onToggleDisk1 = { video -> viewModel.toggleDisk1(video) },
                                    onToggleDisk2 = { video -> viewModel.toggleDisk2(video) },
                                    onPlayToPausedDeck = { video ->
                                        viewModel.loadAndPlayTrackToDeck(video)
                                        keyboardController?.hide()
                                        focusManager.clearFocus()
                                        coroutineScope.launch { pagerState.animateScrollToPage(1) }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            1 -> {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    DeckQueueCard(
                                        deckNumber = 1,
                                        queue = viewModel.disk1Queue,
                                        currentIndex = viewModel.currentDisk1Index.intValue,
                                        isTrackDownloading = { id -> viewModel.isTrackDownloading(id) },
                                        onPlayTrack = { index -> viewModel.loadAndPlayDisk1(index) },
                                        onLongClickTrack = { index ->
                                            selectedTrackForOptions = TrackOptionTarget(1, index, viewModel.disk1Queue[index])
                                        },
                                        onClearQueue = { viewModel.clearQueue(1) },
                                        accentColor = DjStudioColors.Deck1Accent,
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                    )

                                    DeckQueueCard(
                                        deckNumber = 2,
                                        queue = viewModel.disk2Queue,
                                        currentIndex = viewModel.currentDisk2Index.intValue,
                                        isTrackDownloading = { id -> viewModel.isTrackDownloading(id) },
                                        onPlayTrack = { index -> viewModel.loadAndPlayDisk2(index) },
                                        onLongClickTrack = { index ->
                                            selectedTrackForOptions = TrackOptionTarget(2, index, viewModel.disk2Queue[index])
                                        },
                                        onClearQueue = { viewModel.clearQueue(2) },
                                        accentColor = DjStudioColors.Deck2Accent,
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                    )
                                }
                            }

                            2 -> {
                                PresetsAndFxCard(
                                    fxVolume = viewModel.fxVolume.floatValue,
                                    onFxVolumeChange = { viewModel.setFxVolume(it) },
                                    selectedTrendingPreset = viewModel.selectedTrendingPreset.value,
                                    onApplyTrendingPreset = { viewModel.applyTrendingPreset(it) },
                                    selectedEqPreset = viewModel.selectedEqPreset.value,
                                    onApplyEqPreset = { name, b, m, t -> viewModel.applyEqPreset(name, b, m, t) },
                                    customFxList = viewModel.customFxList,
                                    onAddCustomFx = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                    onPlayCustomFx = { customFx -> viewModel.playCustomFx(context, customFx) },
                                    onDeleteCustomFx = { id -> viewModel.deleteCustomFx(id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showExitConfirmationDialog) {
            AlertDialog(
                onDismissRequest = { showExitConfirmationDialog = false },
                icon = {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp),
                    )
                },
                title = {
                    Text(
                        text = stringResource(R.string.dj_exit_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.dj_exit_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitConfirmationDialog = false
                            onBackClick()
                        },
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                            ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(stringResource(R.string.dj_exit_confirm), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showExitConfirmationDialog = false },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(stringResource(R.string.dj_exit_cancel), fontWeight = FontWeight.Bold)
                    }
                },
                shape = RoundedCornerShape(20.dp),
            )
        }

        if (showTrackPickerSheet) {
            MainTrackPickerBottomSheet(
                searchQuery = viewModel.searchQuery.value,
                searchResults = viewModel.searchResults,
                isLoading = viewModel.isLoadingSearch.value,
                disk1Queue = viewModel.disk1Queue,
                disk2Queue = viewModel.disk2Queue,
                onQueryChange = { viewModel.onSearchQueryChanged(it) },
                onToggleDisk1 = { video -> viewModel.toggleDisk1(video) },
                onToggleDisk2 = { video -> viewModel.toggleDisk2(video) },
                onPlayToPausedDeck = { video ->
                    viewModel.loadAndPlayTrackToDeck(video)
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    showTrackPickerSheet = false
                    coroutineScope.launch { pagerState.animateScrollToPage(1) }
                },
                onDismiss = { showTrackPickerSheet = false },
            )
        }

        selectedTrackForOptions?.let { target ->
            TrackOptionsMenuBottomSheet(
                deckNumber = target.deckNumber,
                index = target.index,
                queueSize = if (target.deckNumber == 1) viewModel.disk1Queue.size else viewModel.disk2Queue.size,
                video = target.video,
                onPlay = {
                    if (target.deckNumber == 1) {
                        viewModel.loadAndPlayDisk1(target.index)
                    } else {
                        viewModel.loadAndPlayDisk2(target.index)
                    }
                },
                onMoveUp = {
                    if (target.deckNumber == 1) {
                        viewModel.moveUpDisk1(target.index)
                    } else {
                        viewModel.moveUpDisk2(target.index)
                    }
                },
                onMoveDown = {
                    if (target.deckNumber == 1) {
                        viewModel.moveDownDisk1(target.index)
                    } else {
                        viewModel.moveDownDisk2(target.index)
                    }
                },
                onSendToOtherDeck = {
                    if (target.deckNumber == 1) {
                        viewModel.moveTrackFromDeck1ToDeck2(target.index)
                    } else {
                        viewModel.moveTrackFromDeck2ToDeck1(target.index)
                    }
                },
                onDelete = {
                    if (target.deckNumber == 1) {
                        viewModel.removeFromDisk1(target.index)
                    } else {
                        viewModel.removeFromDisk2(target.index)
                    }
                },
                onDownloadAudio = {
                    viewModel.triggerPermanentDownload(target.video)
                },
                onDismiss = { selectedTrackForOptions = null },
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
