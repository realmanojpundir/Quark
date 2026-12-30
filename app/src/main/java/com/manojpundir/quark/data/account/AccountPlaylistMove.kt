package com.manojpundir.quark.data.account

import com.manojpundir.quark.data.local.PlaylistRepository
import com.manojpundir.quark.data.localmedia.LocalMediaIds
import com.manojpundir.quark.data.model.PlaylistInfo
import kotlinx.coroutines.flow.first

/**
 * Makes Quark's [playlist] on the account, YouTube Music for [music] and YouTube otherwise, with the same name,
 * description and songs in their order, then takes them out of Flow. Songs from the device stay in Quark's copy, as
 * YouTube cannot hold them; a copy with none is deleted. False when YouTube refused or there was nothing it could hold.
 */
suspend fun AccountPlaylists.moveFromFlow(
    repository: PlaylistRepository,
    playlist: PlaylistInfo,
    music: Boolean,
): Boolean {
    val (onDevice, online) = repository.getPlaylistVideosFlow(playlist.id).first().partition { LocalMediaIds.isLocal(it.id) }
    if (online.isEmpty() && onDevice.isNotEmpty()) return false
    create(playlist.name, playlist.description, music, online.map { it.id }) ?: return false
    if (onDevice.isEmpty()) {
        repository.deletePlaylist(playlist.id)
    } else {
        online.forEach { repository.removeVideoFromPlaylist(playlist.id, it.id) }
    }
    return true
}
