/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package com.manojpundir.quark.ui.screens.player

import com.google.common.truth.Truth.assertThat
import com.manojpundir.quark.R
import com.manojpundir.quark.data.local.VideoQuality
import com.manojpundir.quark.data.model.SponsorBlockSegment
import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.data.recommendation.QuarkNeuroEngine
import com.manojpundir.quark.data.recommendation.InteractionType
import com.manojpundir.quark.innertube.models.ResponseContext
import com.manojpundir.quark.innertube.models.Thumbnail
import com.manojpundir.quark.innertube.models.Thumbnails
import com.manojpundir.quark.innertube.models.YouTubeClient
import com.manojpundir.quark.innertube.models.response.PlayerResponse
import com.manojpundir.quark.player.GlobalPlayerState
import com.manojpundir.quark.player.stream.CaptionTrackResolver
import com.manojpundir.quark.player.stream.InnerTubeVideoStreamExtractor
import com.manojpundir.quark.player.stream.PlaybackBlock
import com.manojpundir.quark.player.stream.PlaybackBlockedException
import com.manojpundir.quark.player.stream.PlaybackFailure
import com.manojpundir.quark.player.stream.ResolvedPlayback
import com.manojpundir.quark.ui.screens.player.VideoPlayerViewModelHarness.Companion.video
import com.manojpundir.quark.ui.screens.player.state.VideoPlayerUiState
import com.manojpundir.quark.utils.NetworkState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** A video the player started by itself teaches the engine no click (#2563). */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackClickLearningTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var harness: VideoPlayerViewModelHarness
    private val uiState = MutableStateFlow(VideoPlayerUiState())
    private val playbackPreparer: PlaybackPreparer = mockk(relaxed = true)

    @Before
    fun setUp() {
        kotlinx.coroutines.Dispatchers.setMain(testDispatcher)
        harness = VideoPlayerViewModelHarness(testDispatcher)
        coEvery { playbackPreparer.applyAutoplayCandidates(any(), any()) } returns true
    }

    @After
    fun tearDown() {
        kotlinx.coroutines.Dispatchers.resetMain()
        harness.close()
    }

    private fun CoroutineScope.applier(): PlaybackSessionApplier =
        PlaybackSessionApplier(
            context = harness.context,
            uiState = uiState,
            isLoadCurrent = { true },
            playbackPreparer = playbackPreparer,
            streamPreparer = PlaybackStreamPreparer(),
            secondaryMetadata = mockk(relaxed = true),
            liveChat = mockk(relaxed = true),
            repository = harness.repository,
            viewHistory = harness.viewHistory,
            playerPreferences = harness.playerPreferences,
            sponsorBlockRepository = harness.sponsorBlockRepository,
            videoDownloadManager = harness.videoDownloadManager,
            offlineSubtitleStore = harness.offlineSubtitleStore,
            localSubtitles = harness.localSubtitles,
            playerManager = harness.playerManager,
            scope = this,
            networkDispatcher = testDispatcher,
            ioDispatcher = testDispatcher,
            enterUpcoming = { _, _, _, _, _ -> true },
            tryEnterUpcoming = { _, _, _ -> false },
        )

    @Test
    fun `a video the viewer picked teaches a click`() =
        runTest(testDispatcher) {
            applier().apply(vodStep(), LoadContext(VIDEO_ID, TOKEN))
            advanceUntilIdle()

            coVerify(exactly = 1) { QuarkNeuroEngine.onVideoInteraction(any(), match { it.id == VIDEO_ID }, InteractionType.CLICK, any()) }
        }

    @Test
    fun `a video the player started by itself teaches none and still plays`() =
        runTest(testDispatcher) {
            applier().apply(vodStep(), LoadContext(VIDEO_ID, TOKEN, viewerChose = false))
            advanceUntilIdle()

            coVerify(exactly = 0) { QuarkNeuroEngine.onVideoInteraction(any(), any(), InteractionType.CLICK, any()) }
            coVerify { playbackPreparer.prepareVodStreams(VIDEO_ID, any(), any(), 0L, any(), any()) }
            assertThat(uiState.value.isLoading).isFalse()
        }

    private fun vodStep(): ResolvedPlayback.VodFromInnerTube =
        ResolvedPlayback.VodFromInnerTube(
            result =
                InnerTubeVideoStreamExtractor.VideoExtractionResult(
                    videoFormats = fakeVideoFormats(),
                    audioFormats = fakeAudioFormats(),
                    playerResponse = playerResponse(),
                    usedClient = YouTubeClient.WEB,
                    sabrInfo = null,
                    isLive = false,
                    liveHlsUrl = null,
                    liveDashUrl = null,
                ),
            relatedVideos = emptyList(),
            preferredQuality = VideoQuality.Q_1080P,
            preferredAudioLanguage = "original",
            preferredCodecKey = "auto",
            preferredSubtitleLanguage = CaptionTrackResolver.NO_PREFERRED_LANGUAGE,
            resumePositionOverrideMs = null,
        )

    private fun playerResponse(): PlayerResponse =
        PlayerResponse(
            responseContext = ResponseContext(visitorData = null, serviceTrackingParams = null),
            playabilityStatus = PlayerResponse.PlayabilityStatus(status = "OK", reason = null),
            playerConfig = null,
            streamingData = null,
            videoDetails =
                PlayerResponse.VideoDetails(
                    videoId = VIDEO_ID,
                    title = "Invented title",
                    author = "Invented channel",
                    channelId = "UC_invented",
                    lengthSeconds = "300",
                    thumbnail = Thumbnails(listOf(Thumbnail(url = "https://example.invalid/it.jpg", width = 1280, height = 720))),
                ),
            playbackTracking = null,
        )

    private companion object {
        const val VIDEO_ID = "vid_click"
        const val TOKEN = 7L
    }
}
