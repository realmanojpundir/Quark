package com.manojpundir.quark.ui.screens.library

import com.manojpundir.quark.data.account.AccountListRead
import com.manojpundir.quark.data.account.mergedCount
import com.manojpundir.quark.data.account.withAccountHistory
import com.manojpundir.quark.data.account.withAccountItems
import com.manojpundir.quark.data.local.LikedVideoInfo
import com.manojpundir.quark.data.local.VideoHistoryEntry
import com.manojpundir.quark.data.model.Video
import com.manojpundir.quark.data.model.toVideo
import com.manojpundir.quark.data.music.model.toMusicTrack
import com.manojpundir.quark.ui.components.library.LibraryMediaItem
import com.manojpundir.quark.ui.components.library.toLibraryMediaItem

/** One Library list with the account's items after Quark's own, and the whole list's length for its count. */
internal data class LibraryList<T>(
    val items: List<T>,
    val count: Int,
)

internal fun mergedVideos(
    own: List<Video>,
    account: AccountListRead,
): LibraryList<Video> {
    val merged = own.withAccountItems(account.videos, Video::id)
    return LibraryList(merged, mergedCount(merged.size, account))
}

internal fun mergedLikedVideos(
    liked: List<LikedVideoInfo>,
    account: AccountListRead,
): LibraryList<Video> = mergedVideos(liked.filterNot { it.isMusic }.map { it.toVideo() }, account)

internal fun mergedLikedMusic(
    liked: List<LikedVideoInfo>,
    account: AccountListRead,
): LibraryList<LibraryMediaItem> {
    val own = liked.filter { it.isMusic }.map { it.toLibraryMediaItem() }
    val merged = own.withAccountItems(account.videos.map { LibraryMediaItem.MusicItem(it.toMusicTrack()) }, LibraryMediaItem::key)
    return LibraryList(merged, mergedCount(merged.size, account))
}

/** Quark's recent history with the account's, newest first, as the Library shelf shows it. */
internal fun mergedRecentHistory(
    recent: List<VideoHistoryEntry>,
    account: AccountListRead,
    limit: Int,
    nowMs: Long,
): List<VideoHistoryEntry> {
    if (account.videos.isEmpty()) return recent
    return withAccountHistory(recent, account.videos, nowMs, account.days, positions = account.positions)
        .sortedByDescending { it.timestamp }
        .take(limit)
}
