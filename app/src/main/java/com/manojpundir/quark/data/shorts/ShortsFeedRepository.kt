package com.manojpundir.quark.data.shorts

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import com.manojpundir.quark.data.contentfilter.aislist.AiListRepository
import com.manojpundir.quark.data.local.CachedHomeVideo
import com.manojpundir.quark.data.local.HomeFeedCacheFilters
import com.manojpundir.quark.data.local.HomeFeedCacheRepository
import com.manojpundir.quark.data.local.LikedVideosRepository
import com.manojpundir.quark.data.local.PlayerPreferences
import com.manojpundir.quark.data.local.PlaylistRepository
import com.manojpundir.quark.data.local.SubscriptionRepository
import com.manojpundir.quark.data.local.VideoHistoryEntry
import com.manojpundir.quark.data.local.ViewHistory
import com.manojpundir.quark.data.model.ShortVideo
import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.data.model.toShortVideo
import com.manojpundir.quark.data.model.toVideo
import com.manojpundir.quark.data.recommendation.FeedExclusions
import com.manojpundir.quark.data.recommendation.QuarkNeuroEngine
import com.manojpundir.quark.data.recommendation.ShortsSeedInput
import com.manojpundir.quark.data.recommendation.ShortsSeedSource
import com.manojpundir.quark.data.shorts.feed.InnerTubeShortsFeedSources
import com.manojpundir.quark.data.shorts.feed.ShortsFeedContext
import com.manojpundir.quark.data.shorts.feed.ShortsFeedEngine
import com.manojpundir.quark.data.shorts.feed.ShortsFeedFilters
import com.manojpundir.quark.data.shorts.feed.ShortsFeedLane
import com.manojpundir.quark.data.shorts.feed.ShortsFeedPager
import com.manojpundir.quark.data.shorts.feed.ShortsFeedProfile
import com.manojpundir.quark.data.shorts.feed.ShortsLaneItem
import com.manojpundir.quark.data.shorts.log.ShortsReelLog
import com.manojpundir.quark.utils.PerformanceDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

internal fun VideoHistoryEntry.toShortsSeed() =
    ShortsSeedInput(videoId, channelId, ShortsSeedSource.WATCHED, timestamp, progressPercentage.toDouble(), lengthMs = duration)

/**
 * The algorithmic reel feed. One [ShortsFeedPager] lives as long as it is fresh, so reopening the
 * tab continues the same feed without a request; a cold open seeds the lanes from the persistent
 * reserve so the first page is on screen while the opening round runs.
 */
@Singleton
class ShortsFeedRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val sources: InnerTubeShortsFeedSources,
        private val subscriptionRepository: SubscriptionRepository,
        private val viewHistory: ViewHistory,
        private val likedVideosRepository: LikedVideosRepository,
        private val playlistRepository: PlaylistRepository,
        private val playerPreferences: PlayerPreferences,
        private val homeFeedCache: HomeFeedCacheRepository,
        private val aiList: AiListRepository,
        private val reelLog: ShortsReelLog,
    ) {
        private val lock = Mutex()
        private var pager: ShortsFeedPager? = null
        private var openedAtMillis = 0L
        private var openedForAccount: String? = null
        private val scope = CoroutineScope(SupervisorJob() + PerformanceDispatcher.diskIO)

        val isExhausted: Boolean
            get() = false

        /** The first page. A fresh pager is reused on a seedless open, so a return visit costs nothing. */
        suspend fun openFeed(seedVideoId: String?): List<ShortVideo> =
            withContext(PerformanceDispatcher.networkIO) {
                QuarkNeuroEngine.initialize(context)
                lock.withLock {
                    val account = sources.accountShortsKey()
                    if (account != openedForAccount) {
                        pager = null
                        openedForAccount = account
                    }
                    val existing = pager
                    if (seedVideoId == null && existing != null && System.currentTimeMillis() - openedAtMillis < FEED_TTL_MS) {
                        val page = existing.nextPage()
                        if (page.isNotEmpty()) return@withLock page
                    }
                    val fresh =
                        ShortsFeedPager(
                            sources = sources,
                            engine = engine,
                            context = feedContext,
                            roundScope = CoroutineScope(scope.coroutineContext + PerformanceDispatcher.networkIO),
                            onServed = reelLog::served,
                        )
                    fresh.restoreReserve(loadReserve())
                    pager = fresh
                    openedAtMillis = System.currentTimeMillis()
                    fresh.open(seedVideoId).also { saveReserve(fresh) }
                }
            }

        suspend fun nextPage(): List<ShortVideo> =
            withContext(PerformanceDispatcher.networkIO) {
                val current = lock.withLock { pager } ?: return@withContext openFeed(null)
                current.nextPage().also { saveReserve(current) }
            }

        /** "Want more like this": a chain from [short], returned for the queue to interleave. */
        suspend fun chainFrom(short: ShortVideo): List<ShortVideo> =
            withContext(PerformanceDispatcher.networkIO) {
                lock.withLock { pager }?.chainFrom(short).orEmpty()
            }

        fun noteDwell(short: ShortVideo) {
            pager?.noteDwell(short)
        }

        /** The viewer left [reelId]; returns the reels of a related chain that this skip has ended. */
        fun noteLeft(
            reelId: String,
            skipped: Boolean,
        ): Set<String> = pager?.noteLeft(reelId, skipped).orEmpty()

        suspend fun recordShown(videoId: String) {
            if (videoId.isBlank()) return
            runCatching {
                QuarkNeuroEngine.initialize(context)
                QuarkNeuroEngine.recordSeenShorts(listOf(videoId))
            }.onFailure { Log.w(TAG, "Failed to record shown Short $videoId", it) }
        }

        fun clearCaches() {
            pager = null
            openedAtMillis = 0L
        }

        /** Drops a channel from every lane pool and from the persisted reserve. */
        fun evictChannel(channelId: String) {
            if (channelId.isBlank()) return
            pager?.evictChannel(channelId)
            scope.launch { runCatching { homeFeedCache.deleteChannel(channelId) } }
        }

        /**
         * Whether a reel that has just been named must leave the queue: sequence reels carry no
         * channel or title until `/player` answers, so the page filters could not judge them.
         */
        suspend fun isBlocked(
            channelId: String,
            title: String,
            channelName: String,
        ): Boolean {
            if (channelId.isNotBlank() && channelId in excludedChannelIds()) return true
            if (aiList.currentMatcher().blocksChannel(channelId, channelName)) return true
            return blockedTextMatcher()(title, channelName)
        }

        private fun saveReserve(pager: ShortsFeedPager) {
            val tail = pager.reserveTail(RESERVE_MAX)
            scope.launch {
                runCatching {
                    homeFeedCache.saveShortsReserve(tail.map { CachedHomeVideo(it.short.toVideo(), it.lane.name, it.seedId) })
                }.onFailure { Log.w(TAG, "Failed to save the reel reserve", it) }
            }
        }

        private suspend fun loadReserve(): List<ShortsLaneItem> =
            runCatching {
                homeFeedCache
                    .loadShortsReserve(HomeFeedCacheFilters(watchedVideoIds = watchedReelIds(), exclusions = feedExclusions()))
                    .mapNotNull { cached ->
                        ShortsFeedLane.entries
                            .firstOrNull { it.name == cached.source }
                            ?.let { lane -> ShortsLaneItem(cached.video.toShortVideo(), lane, cached.relatedSeedId) }
                    }
            }.getOrElse { emptyList() }

        private suspend fun excludedChannelIds(): Set<String> =
            runCatching { QuarkNeuroEngine.getExcludedChannelIds() }.getOrDefault(emptySet())

        private suspend fun feedExclusions(): FeedExclusions =
            runCatching { QuarkNeuroEngine.feedExclusions() }.getOrDefault(FeedExclusions.NONE)

        private suspend fun blockedTextMatcher(): (String, String) -> Boolean =
            runCatching { QuarkNeuroEngine.blockedContentMatcher() }.getOrElse { { _, _ -> false } }

        private suspend fun watchedReelIds(): Set<String> {
            if (!playerPreferences.hideWatchedShorts.first()) return emptySet()
            return runCatching { viewHistory.getShortProgress().finishedShortIds() }.getOrDefault(emptySet())
        }

        private val engine =
            object : ShortsFeedEngine {
                override suspend fun rank(
                    videos: List<Video>,
                    subscribedChannelIds: Set<String>,
                ): List<Video> = runCatching { QuarkNeuroEngine.rank(videos, subscribedChannelIds) }.getOrDefault(videos)

                override suspend fun discoveryQueries(resetDepth: Boolean): List<String> =
                    runCatching { QuarkNeuroEngine.generateDiscoveryQueries(resetDepth) }.getOrDefault(emptyList())

                override suspend fun selectSeeds(
                    candidates: List<ShortsSeedInput>,
                    maxSeeds: Int,
                ): List<String> = runCatching { QuarkNeuroEngine.selectShortsSeeds(candidates, maxSeeds) }.getOrDefault(emptyList())

                override suspend fun reportQueryNovelty(
                    query: String,
                    novelRatio: Double,
                ) {
                    runCatching { QuarkNeuroEngine.reportQueryResultNovelty(query, novelRatio) }
                }

                override suspend fun recentlyShownIds(): Set<String> =
                    runCatching { QuarkNeuroEngine.getRecentlyShownVideoIds() }.getOrDefault(emptySet())
            }

        private val feedContext =
            object : ShortsFeedContext {
                override suspend fun profile(): ShortsFeedProfile {
                    val interactions = runCatching { QuarkNeuroEngine.getBrainSnapshot().totalInteractions }.getOrDefault(0)
                    return ShortsFeedProfile(
                        subscribedChannelIds = subscriptionRepository.getAllSubscriptionIds(),
                        isColdStart = interactions < COLD_START_INTERACTIONS,
                        evenLanes = reelLog.isRecording(),
                    )
                }

                override suspend fun filters(): ShortsFeedFilters {
                    val brain = runCatching { QuarkNeuroEngine.getBrainSnapshot() }.getOrNull()
                    val aiMatcher = aiList.currentMatcher()
                    return ShortsFeedFilters(
                        watchedIds = watchedReelIds(),
                        seenIds = runCatching { QuarkNeuroEngine.getRecentlySeenShorts() }.getOrDefault(emptySet()),
                        suppressedIds = brain?.suppressedVideoIds?.keys.orEmpty(),
                        excludedChannelIds = excludedChannelIds(),
                        isBlockedText = blockedTextMatcher(),
                        isAiBlocked = aiMatcher::blocksChannel,
                    )
                }

                override suspend fun seedInputs(): List<ShortsSeedInput> {
                    val likedVideos = runCatching { likedVideosRepository.getLikedVideosFlow().first() }.getOrDefault(emptyList())
                    val likedShorts =
                        runCatching { viewHistory.getShortEntries(likedVideos.map { it.videoId }) }
                            .getOrDefault(emptyList())
                            .associateBy { it.videoId }
                    val liked =
                        likedVideos.mapNotNull { video ->
                            likedShorts[video.videoId]?.let { row ->
                                ShortsSeedInput(video.videoId, row.channelId, ShortsSeedSource.LIKED, video.likedAt)
                            }
                        }
                    val saved =
                        runCatching { playlistRepository.getSavedShortsFlow().first() }
                            .getOrDefault(emptyList())
                            .map { ShortsSeedInput(it.id, it.channelId, ShortsSeedSource.SAVED, it.timestamp) }
                    val watched =
                        runCatching { viewHistory.getRecentShorts(SEED_HISTORY_MAX) }
                            .getOrDefault(emptyList())
                            .map { it.toShortsSeed() }
                    return liked.take(SEED_SOURCE_MAX) + saved.take(SEED_SOURCE_MAX) + watched
                }
            }

        private companion object {
            const val TAG = "ShortsFeedRepository"
            const val FEED_TTL_MS = 30L * 60L * 1000L
            const val RESERVE_MAX = 120
            const val COLD_START_INTERACTIONS = 30
            const val SEED_HISTORY_MAX = 40
            const val SEED_SOURCE_MAX = 40
        }
    }
