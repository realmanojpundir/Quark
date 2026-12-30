package com.manojpundir.quark.ui.screens.music

import android.net.Uri
import com.manojpundir.quark.data.local.PlayerPreferences
import com.manojpundir.quark.data.local.PrivacyGate
import com.manojpundir.quark.data.local.ViewHistory
import com.manojpundir.quark.data.localmedia.LocalMediaIds
import com.manojpundir.quark.data.music.DownloadManager
import com.manojpundir.quark.data.music.PlaylistRepository
import com.manojpundir.quark.data.music.model.MusicTrack
import com.manojpundir.quark.player.MusicResumePolicy
import com.manojpundir.quark.player.MusicSkipPolicy
import com.manojpundir.quark.utils.PerformanceDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

/** What a tapped play reads from storage before it starts, and the history row it leaves behind. */
internal class MusicPlayStart(
    private val downloadManager: DownloadManager,
    private val viewHistory: ViewHistory,
    private val playerPreferences: PlayerPreferences,
    private val playlistRepository: PlaylistRepository,
    private val privacyGate: PrivacyGate,
) {
    /** Offline copies of [queue], so they play from the device instead of the network. */
    suspend fun downloadedUris(queue: List<MusicTrack>): Map<String, Uri> =
        withContext(PerformanceDispatcher.diskIO) {
            queue
                .mapNotNull { track ->
                    val path = downloadManager.getDownloadedTrackPath(track.videoId) ?: return@mapNotNull null
                    val uri = if (path.startsWith("content://")) Uri.parse(path) else Uri.fromFile(File(path))
                    track.videoId to uri
                }.toMap()
        }

    /** Where [track] should start: its saved place when it is an episode, or long with resuming on, else 0. */
    suspend fun resumePosition(track: MusicTrack): Long {
        val isEpisode = track.isPodcastEpisode || track.videoId in playerPreferences.musicPodcasts.first().episodes
        if (!isEpisode && !playerPreferences.musicResumeLongTracks.first()) return 0L
        return withContext(PerformanceDispatcher.diskIO) {
            val durationMs = track.duration * 1000L
            MusicResumePolicy.startPosition(
                savedPosition = viewHistory.getSavedPosition(track.videoId),
                durationMs = durationMs.takeIf { it > 0L } ?: viewHistory.getSavedDuration(track.videoId),
                isEpisode = isEpisode,
            )
        }
    }

    /** What a skip has to respect about the one song it goes to. */
    suspend fun skipStored(track: MusicTrack) =
        MusicSkipPolicy.Stored(
            downloadedFile = downloadedUris(listOf(track))[track.videoId],
            resumePositionMs = resumePosition(track),
        )

    /** The history a play of [track] leaves, tapped or reached by the player on its own. */
    suspend fun recordPlay(track: MusicTrack) {
        if (!LocalMediaIds.isLocal(track.videoId) && privacyGate.allowsListeningHistory()) playlistRepository.addToHistory(track)
        recordStart(track)
    }

    suspend fun recordStart(track: MusicTrack) {
        viewHistory.touchMusicEntry(
            videoId = track.videoId,
            duration = track.duration.toLong() * 1000,
            title = track.title,
            thumbnailUrl = track.thumbnailUrl,
            channelName = track.artist,
            channelId = track.channelId,
        )
    }
}
