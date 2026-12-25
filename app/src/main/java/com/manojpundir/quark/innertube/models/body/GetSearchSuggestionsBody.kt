package com.manojpundir.quark.innertube.models.body

import com.manojpundir.quark.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class GetSearchSuggestionsBody(
    val context: Context,
    val input: String,
)
