package com.manojpundir.quark.innertube.models.body

import com.manojpundir.quark.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class ResolveUrlBody(
    val context: Context,
    val url: String,
)
