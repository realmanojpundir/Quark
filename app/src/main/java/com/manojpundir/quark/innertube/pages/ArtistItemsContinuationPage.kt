package com.manojpundir.quark.innertube.pages

import com.manojpundir.quark.innertube.models.YTItem

data class ArtistItemsContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)
