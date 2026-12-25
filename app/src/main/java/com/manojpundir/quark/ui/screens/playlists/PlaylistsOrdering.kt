package com.manojpundir.quark.ui.screens.playlists

import com.manojpundir.quark.data.model.PlaylistInfo
import com.manojpundir.quark.data.playlist.PlaylistListOrder
import com.manojpundir.quark.data.playlist.sortedFor
import com.manojpundir.quark.ui.components.library.PlaylistOwnershipFilter

/**
 * Owned playlists lead saved ones in every order except [PlaylistListOrder.CUSTOM], where the
 * viewer's own arrangement decides.
 */
internal fun orderedPlaylists(
    owned: List<PlaylistInfo>,
    saved: List<PlaylistInfo>,
    filter: PlaylistOwnershipFilter,
    order: PlaylistListOrder,
): List<PlaylistInfo> =
    if (order == PlaylistListOrder.CUSTOM) {
        filter.select(owned, saved).sortedFor(order)
    } else {
        filter.select(owned.sortedFor(order), saved.sortedFor(order))
    }
