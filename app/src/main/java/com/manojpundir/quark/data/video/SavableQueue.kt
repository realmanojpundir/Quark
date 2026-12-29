package com.manojpundir.quark.data.video

import com.manojpundir.quark.data.localmedia.LocalMediaIds
import com.manojpundir.quark.data.model.Video

/** The queue as a playlist can hold it: each video once, without files that exist only on this phone. */
internal fun savableQueue(queue: List<Video>): List<Video> = queue.filterNot { LocalMediaIds.isLocal(it.id) }.distinctBy(Video::id)
