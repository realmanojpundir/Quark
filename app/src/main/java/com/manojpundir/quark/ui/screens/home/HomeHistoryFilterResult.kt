package com.manojpundir.quark.ui.screens.home

import com.manojpundir.quark.data.local.ContinueWatchingRule
import com.manojpundir.quark.data.local.VideoHistoryEntry
import com.manojpundir.quark.data.local.WatchedThreshold
import com.manojpundir.quark.data.local.dao.WatchProgress
import com.manojpundir.quark.data.local.isWatched
import com.manojpundir.quark.data.shorts.isShortComplete

internal data class HomeHistoryFilterResult(
    val watchedVideoIds: Set<String>,
    /** Newest first; the entries themselves are read for just these ids. */
    val continueWatchingIds: List<String>,
    /** Filters the Shorts shelf, under its own setting rather than the videos one. */
    val watchedShortIds: Set<String>,
    /** Every video the Continue watching shelf answers for, not only the newest it lists (#2563). */
    val startedVideoIds: Set<String> = emptySet(),
) {
    /** What the Home lanes leave out: watched videos, and started ones while the shelf carries them. */
    val hiddenFromFeedIds: Set<String> get() = watchedVideoIds + startedVideoIds
}

internal fun filterHomeHistory(
    history: List<WatchProgress>,
    hideWatchedVideos: Boolean,
    watchedThreshold: WatchedThreshold,
    continueWatchingEnabled: Boolean,
    hideWatchedShorts: Boolean,
    countImported: Boolean = false,
): HomeHistoryFilterResult {
    val watchedIds by lazy(LazyThreadSafetyMode.NONE) {
        history
            .asSequence()
            .filter { watchedThreshold.isWatched(it.position, it.duration, countImported) }
            .mapTo(HashSet()) { it.videoId }
    }
    val watchedVideoIds = if (hideWatchedVideos) watchedIds else emptySet()

    val started =
        if (continueWatchingEnabled) {
            history
                .asSequence()
                .filter { ContinueWatchingRule.isListed(it.isShort, it.position, it.duration, hideWatchedVideos, watchedThreshold) }
                .toList()
        } else {
            emptyList()
        }
    val continueWatchingIds = started.sortedByDescending { it.timestamp }.take(CONTINUE_WATCHING_LIMIT).map { it.videoId }

    return HomeHistoryFilterResult(
        watchedVideoIds = watchedVideoIds,
        continueWatchingIds = continueWatchingIds,
        startedVideoIds = started.mapTo(HashSet()) { it.videoId },
        watchedShortIds =
            if (hideWatchedShorts) {
                history.filter { isShortComplete(it.position, it.duration) }.mapTo(HashSet()) { it.videoId }
            } else {
                emptySet()
            },
    )
}

/** [entries] in the order of [ids], skipping any that history no longer holds. */
internal fun orderContinueWatching(
    ids: List<String>,
    entries: List<VideoHistoryEntry>,
): List<VideoHistoryEntry> {
    val byId = entries.associateBy { it.videoId }
    return ids.mapNotNull(byId::get)
}

private const val CONTINUE_WATCHING_LIMIT = 20
