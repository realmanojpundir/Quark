package com.manojpundir.quark.innertube.pages

import com.manojpundir.quark.innertube.models.SongItem

data class PlaylistContinuationPage(
    val songs: List<SongItem>,
    val continuation: String?,
)
