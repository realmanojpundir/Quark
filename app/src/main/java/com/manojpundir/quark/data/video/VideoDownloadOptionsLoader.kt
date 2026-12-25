package com.manojpundir.quark.data.video

import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.data.video.downloader.resolve.RecentExtractions
import com.manojpundir.quark.innertube.models.response.PlayerResponse
import com.manojpundir.quark.player.state.SubtitleOption
import com.manojpundir.quark.player.stream.CaptionTrackResolver
import com.manojpundir.quark.player.stream.InnerTubeVideoStreamExtractor
import com.manojpundir.quark.player.stream.StreamProcessor
import com.manojpundir.quark.player.stream.StreamSizeEstimator
import com.manojpundir.quark.player.stream.durationMs
import com.manojpundir.quark.player.stream.playableAudioFormats
import com.manojpundir.quark.player.stream.playableVideoFormats
import com.manojpundir.quark.utils.PerformanceDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

private const val EXTRACT_TIMEOUT_MS = 8_000L

/** Everything the download dialogs need to offer one video: its formats and each choice's size. */
data class VideoDownloadOptions(
    val video: Video,
    val videoFormats: List<PlayerResponse.StreamingData.Format>,
    val audioFormats: List<PlayerResponse.StreamingData.Format>,
    val streamSizes: Map<String, Long>,
    val subtitles: List<SubtitleOption> = emptyList(),
)

/**
 * Loads the formats for a video that is not playing, so a card can open the same download dialog
 * the player and Shorts open, with the same quality, codec and style settings applied.
 */
class VideoDownloadOptionsLoader
    @Inject
    constructor(
        private val recent: RecentExtractions,
    ) {
        suspend fun load(video: Video): VideoDownloadOptions? =
            withContext(PerformanceDispatcher.networkIO) {
                val result =
                    withTimeoutOrNull(EXTRACT_TIMEOUT_MS) {
                        runCatching { InnerTubeVideoStreamExtractor.extract(video.id, sabrPlayable = false) }.getOrNull()
                    } ?: return@withContext null
                recent.remember(video.id, result)
                val videoFormats = result.playableVideoFormats()
                if (videoFormats.isEmpty()) return@withContext null
                val audioFormats = result.playableAudioFormats()
                VideoDownloadOptions(
                    video = video,
                    videoFormats = videoFormats,
                    audioFormats = audioFormats,
                    streamSizes = StreamSizeEstimator.fromInnerTubeFormats(videoFormats, audioFormats, result.durationMs() ?: 0L),
                    subtitles =
                        StreamProcessor.toSubtitleOptions(
                            StreamProcessor.processCaptions(CaptionTrackResolver.resolve(result.playerResponse)),
                        ),
                )
            }
    }
