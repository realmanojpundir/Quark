package com.manojpundir.quark.data.engagement

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.manojpundir.quark.R
import com.manojpundir.quark.data.account.AccountActions
import com.manojpundir.quark.data.account.AccountWatchLater
import com.manojpundir.quark.data.local.PlaylistRepository
import com.manojpundir.quark.data.local.VideoHistoryEntry
import com.manojpundir.quark.data.local.ViewHistory
import com.manojpundir.quark.data.local.WatchLaterCleanup
import com.manojpundir.quark.data.local.entity.PlaylistVideoCrossRef
import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.data.model.VideoCollaborator
import com.manojpundir.quark.data.recommendation.BlockedChannelNames
import com.manojpundir.quark.data.recommendation.QuarkNeuroEngine
import com.manojpundir.quark.data.recommendation.InteractionType
import com.manojpundir.quark.data.repository.YouTubeRepository
import com.manojpundir.quark.data.stats.LedgerAction
import com.manojpundir.quark.data.stats.VideoStatsRecorder
import com.manojpundir.quark.utils.ThumbnailUrlResolver
import java.util.Optional
import javax.inject.Inject

/** A channel a block applied to, named as the viewer knows it. */
data class BlockedChannel(
    val channelId: String,
    val channelName: String,
)

/**
 * What a video's menu tells the recommendation engine and the library: Watch later, not interested,
 * more like this, watched, and hiding a channel. Each call does the writes and the learning signal
 * that belong together, and says nothing to the viewer; the caller decides how to confirm it.
 */
class VideoFeedbackUseCase
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val repository: YouTubeRepository,
        private val playlistRepository: PlaylistRepository,
        private val viewHistory: ViewHistory,
        private val videoStats: VideoStatsRecorder,
        private val watchLaterCleanup: WatchLaterCleanup,
        private val blockedNames: BlockedChannelNames,
        private val accountWatchLater: AccountWatchLater,
        accountActions: Optional<AccountActions> = Optional.empty(),
    ) {
        private val account = accountActions.orElse(null)

        /** Adds [video] to Watch later, or takes it out; returns whether it is saved afterwards. */
        suspend fun toggleWatchLater(video: Video): Boolean {
            if (saveToWatchLater(video)) return true
            playlistRepository.removeFromWatchLater(video.id)
            setOnAccount(video, saved = false)
            return false
        }

        /** Adds [video] to Watch later unless it is there already; returns whether it was added. */
        suspend fun saveToWatchLater(video: Video): Boolean {
            if (playlistRepository.isInWatchLater(video.id)) return false
            playlistRepository.addToWatchLater(video)
            setOnAccount(video, saved = true)
            videoStats.onAction(LedgerAction.SAVE)
            runCatching { QuarkNeuroEngine.onVideoInteraction(context, video, InteractionType.SAVED) }
            return true
        }

        suspend fun setWatchLater(
            video: Video,
            saved: Boolean,
        ) {
            if (saved) playlistRepository.addToWatchLater(video) else playlistRepository.removeFromWatchLater(video.id)
            setOnAccount(video, saved)
        }

        private fun setOnAccount(
            video: Video,
            saved: Boolean,
        ) = accountWatchLater.set(listOf(video.id), saved)

        /** Takes [videoId] out of Watch later; returns what left Quark's own list, or null when nothing was there to take out. */
        suspend fun takeFromWatchLater(videoId: String): List<PlaylistVideoCrossRef>? {
            val removed = playlistRepository.takeVideosFromPlaylist(PlaylistRepository.WATCH_LATER_ID, setOf(videoId))
            accountWatchLater.set(listOf(videoId), saved = false)
            return removed.takeIf { it.isNotEmpty() || accountWatchLater.mayHoldMore }
        }

        /** Puts back what a removal from a playlist took out, on the account too when it was Watch later. */
        suspend fun restorePlaylistVideos(entries: List<PlaylistVideoCrossRef>) {
            playlistRepository.restorePlaylistVideos(entries)
            accountWatchLater.putBack(entries.filter { it.playlistId == PlaylistRepository.WATCH_LATER_ID }.map { it.videoId })
        }

        /**
         * Hides [video]'s channel from every feed, or [collaborator] when the viewer picked one channel
         * of a collaboration, named as that channel rather than the whole byline. A live or premiere
         * entry can carry a handle instead of a channel id, so that case asks the watch page for the
         * real id first.
         */
        suspend fun blockChannel(
            video: Video,
            collaborator: VideoCollaborator? = null,
        ): BlockedChannel {
            val picked = collaborator?.takeIf { it.channelId.isNotBlank() }
            val metadata =
                if (picked != null || video.channelId.startsWith("UC")) null else repository.getLiveWatchMetadata(video.id)
            val channelId = picked?.channelId ?: metadata?.channelId.orEmpty().ifBlank { video.channelId }
            check(channelId.isNotBlank()) { context.getString(R.string.channel_metadata_unavailable) }
            val channelName = picked?.name?.ifBlank { null } ?: metadata?.channelName.orEmpty().ifBlank { video.channelName }
            QuarkNeuroEngine.blockChannel(context, channelId)
            blockedNames.remember(channelId, channelName)
            videoStats.onAction(LedgerAction.BLOCK_CHANNEL)
            FeedInvalidationBus.emit(FeedInvalidationBus.Event.ChannelBlocked(channelId, video.id))
            if (picked == null || channelId == video.channelId) account?.onChannelHidden(video.id, channelId)
            return BlockedChannel(channelId, channelName)
        }

        suspend fun unblockChannel(channelId: String) {
            QuarkNeuroEngine.unblockChannel(context, channelId)
            blockedNames.forget(channelId)
            account?.onChannelShown(channelId)
        }

        suspend fun markNotInterested(video: Video): FeedbackUndo {
            val brain = QuarkNeuroEngine.markNotInterested(context, video)
            videoStats.onAction(LedgerAction.NOT_INTERESTED)
            account?.onNotInterested(video.id)
            FeedInvalidationBus.emit(FeedInvalidationBus.Event.NotInterested(video.id, video.channelId))
            return FeedbackUndo(video, brain = brain, ledger = LedgerAction.NOT_INTERESTED, returnsToFeeds = true)
        }

        suspend fun markRepetitive(video: Video): RepetitiveFeedback {
            val marked = QuarkNeuroEngine.markRepetitive(context, video)
            FeedInvalidationBus.emit(FeedInvalidationBus.Event.Repetitive(video.id))
            return RepetitiveFeedback(FeedbackUndo(video, brain = marked.revision, returnsToFeeds = true), marked.subject)
        }

        suspend fun markInterested(video: Video): FeedbackUndo {
            val brain = QuarkNeuroEngine.onVideoInteraction(context, video, InteractionType.LIKED, percentWatched = 0f)
            return FeedbackUndo(video, brain = brain)
        }

        /**
         * Records [video] as watched to the end, so every card shows it full. The engine learns only
         * the part that was played, and only once: the action also dismisses videos nobody watched, and
         * a view it already learned from, or will when the view ends ([gradedAtEnd]), is not taught again.
         */
        suspend fun markWatched(
            video: Video,
            gradedAtEnd: Boolean = false,
        ): FeedbackUndo {
            val history = HistoryBefore(viewHistory.getEntries(listOf(video.id)).firstOrNull())
            val brain =
                playedFraction(history.entry?.position, history.entry?.duration)
                    ?.takeUnless { gradedAtEnd || QuarkNeuroEngine.hasLearnedWatch(context, video.id) }
                    ?.let { played -> QuarkNeuroEngine.onVideoInteraction(context, video, InteractionType.WATCHED, percentWatched = played) }
            val durationMs = if (video.duration > 0) video.duration * 1000L else 1000L
            tellPlayer(video.id, marked = true)
            try {
                viewHistory.savePlaybackPosition(
                    videoId = video.id,
                    position = durationMs,
                    duration = durationMs,
                    title = video.title,
                    thumbnailUrl = video.thumbnailUrl.ifEmpty { ThumbnailUrlResolver.buildHighQualityYoutubeThumbnail(video.id) },
                    channelName = video.channelName,
                    channelId = video.channelId,
                    isMusic = false,
                    isShort = video.isShort,
                )
            } catch (e: Exception) {
                tellPlayer(video.id, marked = false)
                throw e
            }
            // The row now reads as played to the end, which the engine must not take for a watch when it reads the history again.
            val noted =
                !video.isShort &&
                    runCatching { QuarkNeuroEngine.noteMarkedWatched(context, video.id, shareOf(history.entry), stillPlaying = gradedAtEnd) }
                        .getOrDefault(false)
            FeedInvalidationBus.emit(FeedInvalidationBus.Event.MarkedWatched(video.id))
            val watchLater = watchLaterCleanup.onFinished(video.id)
            return FeedbackUndo(
                video,
                brain = brain,
                history = history,
                watchLater = watchLater,
                returnsToFeeds = true,
                markedWatched = true,
                markNoted = noted,
            )
        }

        /**
         * Clears the progress that makes [video] read as watched. The history row stays, and the
         * recommendation signal from the earlier watched interaction is left as it was.
         */
        suspend fun markUnwatched(video: Video): FeedbackUndo {
            val history = HistoryBefore(viewHistory.getEntries(listOf(video.id)).firstOrNull())
            tellPlayer(video.id, marked = false)
            viewHistory.clearProgress(video.id)
            return FeedbackUndo(video, history = history, markedWatched = false)
        }

        /** Puts back everything [undo] recorded, newest change first. */
        suspend fun undo(undo: FeedbackUndo) {
            if (undo.watchLater.isNotEmpty()) restorePlaylistVideos(undo.watchLater)
            undo.markedWatched?.let { marked -> tellPlayer(undo.video.id, marked = !marked) }
            undo.history?.let { before ->
                val entry = before.entry
                if (entry == null) viewHistory.clearVideoHistory(undo.video.id) else viewHistory.restoreEntry(entry)
            }
            undo.ledger?.let(videoStats::onActionUndone)
            if (undo.ledger == LedgerAction.NOT_INTERESTED) account?.onNotInterested(undo.video.id, undone = true)
            undo.brain?.let { QuarkNeuroEngine.revert(context, it) }
            if (undo.markNoted) QuarkNeuroEngine.forgetMarkedWatched(context, undo.video.id)
            if (undo.returnsToFeeds) FeedInvalidationBus.emit(FeedInvalidationBus.Event.Restored(undo.video))
        }

        private fun shareOf(row: VideoHistoryEntry?): Float =
            if (row == null ||
                row.duration <= 0L
            ) {
                0f
            } else {
                row.position.toFloat() / row.duration
            }

        private fun tellPlayer(
            videoId: String,
            marked: Boolean,
        ) = FeedInvalidationBus.emit(FeedInvalidationBus.Event.WatchedMark(videoId, marked))
    }
