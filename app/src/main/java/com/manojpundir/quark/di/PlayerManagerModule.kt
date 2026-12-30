package com.manojpundir.quark.di

import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.manojpundir.quark.data.account.AccountWatch
import com.manojpundir.quark.data.account.resumePosition
import com.manojpundir.quark.data.local.SubscriptionRepository
import com.manojpundir.quark.data.local.ViewHistory
import com.manojpundir.quark.data.localmedia.LocalMediaIds
import com.manojpundir.quark.data.localmedia.LocalSubtitles
import com.manojpundir.quark.data.recommendation.QuarkNeuroEngine
import com.manojpundir.quark.data.video.OfflineSubtitleStore
import com.manojpundir.quark.data.video.VideoDownloadManager
import com.manojpundir.quark.player.EnhancedPlayerManager
import com.manojpundir.quark.player.LocalCaptionSource
import com.manojpundir.quark.player.LocalCaptions
import com.manojpundir.quark.player.LocalCopySource
import com.manojpundir.quark.player.PlaybackResumePolicy
import com.manojpundir.quark.player.ResumePositionSource
import com.manojpundir.quark.player.WatchedSuggestions
import com.manojpundir.quark.player.WatchedSuggestionsSource
import com.manojpundir.quark.player.dlna.StreamProxyServer
import com.manojpundir.quark.player.followedChannelsExclusions
import com.manojpundir.quark.player.shorts.ShortsPlayerPool
import com.manojpundir.quark.utils.PerformanceDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import java.util.Optional
import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NetworkIoDispatcher

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/**
 * Transitional providers around the player-path singletons so consumers can inject them instead of
 * reaching for the static accessors. Every provider delegates to the existing singleton, so object
 * identity and first-creation timing are unchanged (see CLAUDE.md, DI rule 10).
 */
@Module
@InstallIn(SingletonComponent::class)
object PlayerManagerModule {
    @Provides
    fun provideEnhancedPlayerManager(
        videoDownloadManager: VideoDownloadManager,
        neuroEngine: Lazy<QuarkNeuroEngine>,
        subscriptionRepository: Lazy<SubscriptionRepository>,
        localSubtitles: Lazy<LocalSubtitles>,
        offlineSubtitleStore: Lazy<OfflineSubtitleStore>,
        watchedSuggestions: Lazy<WatchedSuggestions>,
        viewHistory: Lazy<ViewHistory>,
        accountWatch: Optional<Lazy<AccountWatch>>,
    ): EnhancedPlayerManager =
        EnhancedPlayerManager.getInstance().also {
            it.localCopySource =
                LocalCopySource { videoId ->
                    LocalMediaIds.videoUri(videoId)?.toString() ?: videoDownloadManager.localCopyPath(videoId)
                }
            it.localCaptionSource =
                LocalCaptionSource { videoId, path ->
                    val subtitles = localSubtitles.get()
                    val own =
                        if (LocalMediaIds.isLocal(videoId)) subtitles.beside(path) else offlineSubtitleStore.get().load(videoId)
                    LocalCaptions(own + subtitles.picked(videoId), subtitles.offsetMs(videoId))
                }
            it.feedExclusionsSource =
                followedChannelsExclusions(
                    exclusions = { neuroEngine.get().feedExclusions() },
                    subscribed = { subscriptionRepository.get().getAllSubscriptionIds() },
                )
            it.watchedSuggestionsSource = WatchedSuggestionsSource { videos -> watchedSuggestions.get().watchedAmong(videos) }
            it.resumePositionSource =
                ResumePositionSource { videoId ->
                    val history = viewHistory.get()
                    PlaybackResumePolicy.resolveStartPosition(
                        savedPosition =
                            accountWatch.orElse(null)?.let { history.resumePosition(videoId, it.get()) }
                                ?: history.getSavedPosition(videoId),
                        durationMs = history.getSavedDuration(videoId),
                        resumeAllowed = true,
                    )
                }
        }

    @Provides
    fun provideShortsPlayerPool(): ShortsPlayerPool = ShortsPlayerPool.getInstance()

    /** Transitional: the cast proxy is still a legacy singleton, shared with DLNA casting. */
    @Provides
    fun provideStreamProxyServer(): StreamProxyServer = StreamProxyServer.getInstance()

    @Provides
    @NetworkIoDispatcher
    fun provideNetworkIoDispatcher(): CoroutineDispatcher = PerformanceDispatcher.networkIO

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = PerformanceDispatcher.diskIO
}
