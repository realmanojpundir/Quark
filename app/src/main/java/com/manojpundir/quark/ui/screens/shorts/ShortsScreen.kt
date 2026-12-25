package com.manojpundir.quark.ui.screens.shorts

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.manojpundir.quark.R
import com.manojpundir.quark.data.local.PlayerPreferences
import com.manojpundir.quark.data.model.toVideo
import com.manojpundir.quark.data.shorts.queue.ShortsQueueSource
import com.manojpundir.quark.player.GlobalPlayerState
import com.manojpundir.quark.player.shorts.ShortsPlayerPool
import com.manojpundir.quark.ui.components.shared.CommentSortFilter
import com.manojpundir.quark.ui.components.shared.QuarkDescriptionBottomSheet
import com.manojpundir.quark.ui.components.shared.QuarkErrorState
import com.manojpundir.quark.ui.components.shared.QuarkLoadingIndicator
import com.manojpundir.quark.ui.components.shared.MediaSheetSlot
import com.manojpundir.quark.ui.components.shared.defaultSheetExpandedHeight
import com.manojpundir.quark.ui.components.shared.rememberVideoShareAction
import com.manojpundir.quark.ui.components.shared.savedcomments.OpenOnSavedCommentsEffect
import com.manojpundir.quark.ui.components.shorts.SHORTS_SHEET_HEIGHT_FRACTION
import com.manojpundir.quark.ui.components.shorts.ShortsDownloadSheet
import com.manojpundir.quark.ui.components.shorts.ShortsReelActions
import com.manojpundir.quark.ui.components.shorts.ShortsReelPage
import com.manojpundir.quark.ui.components.shorts.ShortsSettingsSheet
import com.manojpundir.quark.ui.components.shorts.ShortsSettingsSheetState
import com.manojpundir.quark.ui.components.shorts.ShortsTopBar
import com.manojpundir.quark.ui.components.shorts.rememberShortsReelSettings
import com.manojpundir.quark.ui.components.shorts.rememberShortsSheetInsetState
import com.manojpundir.quark.ui.theme.PlayerScrim
import com.manojpundir.quark.ui.utils.rememberIsOnWifi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.math.abs

private val SnackbarBottomPadding = 80.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShortsScreen(
    source: ShortsQueueSource,
    onBack: () -> Unit,
    onChannelClick: (String) -> Unit,
    bottomNavOverlayPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    onSearch: (() -> Unit)? = null,
    viewModel: ShortsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val playerPreferences = remember(context) { PlayerPreferences(context) }
    val reelSettings = rememberShortsReelSettings(playerPreferences)
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val shareVideo = rememberVideoShareAction()

    val isInPip by GlobalPlayerState.isInPipMode.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsState()
    val undoLabel = stringResource(R.string.undo)
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { message ->
            val result =
                snackbarHostState.showSnackbar(
                    message = message.text,
                    actionLabel = message.undo?.let { undoLabel },
                    duration = SnackbarDuration.Short,
                )
            if (result == SnackbarResult.ActionPerformed) message.undo?.invoke()
            viewModel.clearSnackbar()
        }
    }

    val isWifi = rememberIsOnWifi()
    // Null until DataStore has actually emitted. Resolving against a placeholder height would key
    // the playback-stream cache differently from the ViewModel's prefetch (which reads the real
    // preference), guaranteeing a miss — and the correction would then re-resolve and reload all
    // three pooled players on every entry to the screen.
    val shortsQualityPair by remember(playerPreferences) {
        playerPreferences.shortsQualityWifi.combine(playerPreferences.shortsQualityCellular, ::Pair)
    }.collectAsState(initial = null)
    val shortsTargetHeight by remember(isWifi, shortsQualityPair) {
        derivedStateOf { shortsQualityPair?.let { (wifi, cellular) -> shortsTargetHeight(isWifi, wifi, cellular) } }
    }

    var showCommentsSheet by remember { mutableStateOf(false) }
    var commentsOpenOn by remember { mutableStateOf(CommentSortFilter.TOP) }
    var showDescriptionSheet by remember { mutableStateOf(false) }
    var keyHoldActive by remember { mutableStateOf(false) }
    val settingsSheet = remember { ShortsSettingsSheetState() }
    val descriptionPages by viewModel.shortDescriptionPages.collectAsState()

    LaunchedEffect(source) { viewModel.load(source) }

    // Release the pool on the way out — unless a later Shorts screen has claimed it in the meantime.
    // An external /shorts/ link arriving while the Shorts tab is open pushes a second destination,
    // and the outgoing screen's dispose runs after the incoming one has already prepared its players.
    DisposableEffect(Unit) {
        val playerPool = ShortsPlayerPool.getInstance()
        val hostToken = playerPool.acquireHost()
        viewModel.onScreenVisible()
        onDispose {
            viewModel.onScreenHidden()
            playerPool.releaseIfHost(hostToken)
        }
    }

    val sheetInsets = rememberShortsSheetInsetState()
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize()
                .background(PlayerScrim),
    ) {
        val canShrinkReel = maxHeight > maxWidth
        val sheetExpandedHeight = (maxHeight * SHORTS_SHEET_HEIGHT_FRACTION).takeIf { canShrinkReel }
        val sheetExpandedHeightPx = with(density) { (sheetExpandedHeight ?: 0.dp).toPx() }
        SideEffect {
            sheetInsets.containerHeightPx = constraints.maxHeight.toFloat()
            sheetInsets.shrinkEnabled = canShrinkReel
        }
        val screenSheetOpen = showCommentsSheet || showDescriptionSheet || settingsSheet.isOpen || settingsSheet.downloadVideo != null

        when {
            uiState.isLoading && uiState.shorts.isEmpty() -> {
                QuarkLoadingIndicator()
            }

            uiState.error != null && uiState.shorts.isEmpty() -> {
                QuarkErrorState(
                    error = uiState.error ?: stringResource(R.string.error_short_load),
                    onRetry = { viewModel.retry(source) },
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            uiState.shorts.isNotEmpty() -> {
                val pagerState = rememberPagerState(initialPage = uiState.currentIndex, pageCount = { uiState.shorts.size })
                ShortsPipActionEffect(pagerState = pagerState, isInPip = isInPip)

                LaunchedEffect(pagerState.currentPage) { viewModel.updateCurrentIndex(pagerState.currentPage) }
                LaunchedEffect(pagerState) { viewModel.restoredPage.collect { pagerState.scrollToPage(it) } }
                LaunchedEffect(pagerState.settledPage) {
                    if (settingsSheet.isOpen && settingsSheet.targetIndex != pagerState.settledPage) settingsSheet.close()
                }

                val playPage by rememberShortsPlayPage(pagerState)
                ShortsPagerPlaybackEffects(
                    playPage = playPage,
                    shorts = uiState.shorts,
                    targetHeight = shortsTargetHeight,
                    isWifi = isWifi,
                    playerPreferences = playerPreferences,
                    viewModel = viewModel,
                )

                VerticalPager(
                    state = pagerState,
                    modifier =
                        Modifier.fillMaxSize().shortsKeyboardShortcuts(
                            enabled = !screenSheetOpen && !isInPip,
                            pagerState = pagerState,
                            shortIdAt = { uiState.shorts.getOrNull(it)?.id },
                            playerPreferences = playerPreferences,
                            onHoldChange = { keyHoldActive = it },
                        ),
                    beyondViewportPageCount = 1,
                    key = { uiState.shorts[it].id },
                ) { page ->
                    val short = uiState.shorts[page]
                    ShortsReelPage(
                        short = short,
                        isActive = page == playPage,
                        attachSurface = abs(page - playPage) <= 1,
                        pageIndex = page,
                        viewModel = viewModel,
                        settings = reelSettings,
                        sheetInsets = sheetInsets,
                        screenSheetOpen = screenSheetOpen,
                        bottomNavOverlayPadding = bottomNavOverlayPadding,
                        keyHoldActive = keyHoldActive && page == playPage,
                        actions =
                            ShortsReelActions(
                                onChannelClick = { onChannelClick(short.channelId) },
                                onCommentsClick = {
                                    commentsOpenOn = CommentSortFilter.TOP
                                    viewModel.loadComments(short.id)
                                    showCommentsSheet = true
                                },
                                onDescriptionClick = {
                                    viewModel.loadShortDescription(short.id)
                                    showDescriptionSheet = true
                                },
                                onShareClick = { shareVideo(short.id, short.title, true) },
                                onMoreClick = { settingsSheet.open(page, short.id) },
                                onVideoEnded = {
                                    scope.launch {
                                        if (page < pagerState.pageCount - 1) pagerState.animateScrollToPage(page + 1)
                                    }
                                },
                            ),
                    )
                }

                if (uiState.isLoadingMore && !isInPip) {
                    LinearProgressIndicator(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                    )
                }
            }
        }

        val commentedShort = uiState.shorts.getOrNull(uiState.currentIndex)
        OpenOnSavedCommentsEffect(commentedShort?.id) {
            commentsOpenOn = CommentSortFilter.SAVED
            commentedShort?.id?.let(viewModel::loadComments)
            showCommentsSheet = true
        }
        if (showCommentsSheet && commentedShort != null) {
            DisposableEffect(Unit) { onDispose { sheetInsets.release() } }
            ShortsCommentsSheet(
                short = commentedShort,
                viewModel = viewModel,
                onAuthorClick = { authorChannelRef ->
                    showCommentsSheet = false
                    onChannelClick(authorChannelRef)
                },
                expandedHeight = sheetExpandedHeight,
                onSheetProgressChange = { progress -> sheetInsets.follow(sheetExpandedHeightPx * progress) },
                onDismiss = { showCommentsSheet = false },
                openOn = commentsOpenOn,
            )
        }

        if (showDescriptionSheet && uiState.shorts.isNotEmpty()) {
            DisposableEffect(Unit) { onDispose { sheetInsets.release() } }
            val safeIndex = uiState.currentIndex.coerceIn(0, uiState.shorts.size - 1)
            val short = uiState.shorts[safeIndex]
            QuarkDescriptionBottomSheet(
                video = short.toVideo(),
                descriptionPage = descriptionPages[short.id],
                expandedHeight = sheetExpandedHeight,
                onSheetProgressChange = { progress -> sheetInsets.follow(sheetExpandedHeightPx * progress) },
                dismissOnOutsideTap = true,
                onDismiss = { showDescriptionSheet = false },
            )
        }

        val settingsShort = settingsSheet.targetId?.let { id -> uiState.shorts.firstOrNull { it.id == id } }
        if (settingsShort != null) {
            DisposableEffect(Unit) { onDispose { sheetInsets.release() } }
            ShortsSettingsSheet(
                short = settingsShort,
                settings = reelSettings,
                state = settingsSheet,
                playerPool = ShortsPlayerPool.getInstance(),
                viewModel = viewModel,
                playerPreferences = playerPreferences,
                onWantMore = { viewModel.wantMoreLikeThis(settingsShort) },
                onNotInterested = { viewModel.notInterested(settingsShort) },
                onBlockChannel = { viewModel.blockChannel(settingsShort) },
                onDownload = { scope.launch { settingsSheet.prepareDownload(settingsShort, viewModel) } },
                onDescription = {
                    viewModel.loadShortDescription(settingsShort.id)
                    showDescriptionSheet = true
                },
                onDismiss = settingsSheet::close,
                expandedHeight = sheetExpandedHeight,
                onSheetProgressChange = { progress -> sheetInsets.follow(sheetExpandedHeightPx * progress) },
                bottomContentPadding = bottomNavOverlayPadding,
            )
        }
        if (settingsSheet.downloadVideo != null) {
            DisposableEffect(Unit) { onDispose { sheetInsets.release() } }
            ShortsDownloadSheet(
                state = settingsSheet,
                slot =
                    MediaSheetSlot(
                        expandedHeight = sheetExpandedHeight ?: defaultSheetExpandedHeight(),
                        bottomPadding = bottomNavOverlayPadding,
                        onProgressChange = { progress -> sheetInsets.follow(sheetExpandedHeightPx * progress) },
                    ),
            )
        }

        ShortsTopBar(
            visible = uiState.shorts.isNotEmpty() && !isInPip,
            showBackButton = source != ShortsQueueSource.Feed,
            onBack = onBack,
            modifier = Modifier.align(Alignment.TopCenter),
            onSearch = onSearch,
        )

        if (isInPip) return@BoxWithConstraints
        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = SnackbarBottomPadding),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = MaterialTheme.shapes.medium,
            )
        }
    }
}
