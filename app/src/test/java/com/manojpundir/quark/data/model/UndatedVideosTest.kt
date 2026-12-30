package com.manojpundir.quark.data.model

import com.google.common.truth.Truth.assertWithMessage
import com.manojpundir.quark.data.comments.SavedCommentTarget
import com.manojpundir.quark.data.comments.SavedCommentTargetKind
import com.manojpundir.quark.data.local.LikedVideoInfo
import com.manojpundir.quark.data.local.VideoHistoryEntry
import com.manojpundir.quark.data.music.model.MusicTrack
import com.manojpundir.quark.data.music.model.toVideo
import com.manojpundir.quark.data.notes.Note
import com.manojpundir.quark.data.notes.NoteKind
import com.manojpundir.quark.ui.linkedVideo
import com.manojpundir.quark.ui.screens.home.toResumeVideo
import com.manojpundir.quark.ui.screens.notes.toVideo
import com.manojpundir.quark.ui.screens.player.state.blankVideo
import com.manojpundir.quark.ui.screens.savedcomments.toVideo
import org.junit.Test

/** What nothing knows the upload date of says so, or saving it stores the moment it was saved, watched or liked. */
class UndatedVideosTest {
    private val watched = VideoHistoryEntry("a", 1L, 2L, timestamp = 1_700_000_000_000L, title = "A", thumbnailUrl = "")

    @Test
    fun `a video without a known upload date carries none`() {
        val videos =
            mapOf(
                "history" to watched.toVideo(),
                "continue watching" to watched.toResumeVideo(),
                "liked" to LikedVideoInfo("a", "A", "", "Channel", likedAt = 1_700_000_000_000L).toVideo(),
                "link" to linkedVideo("a"),
                "player" to blankVideo("a", cached = null),
                "song" to MusicTrack("a", "A", "Artist", "", 10).toVideo(),
                "note" to Note("a", NoteKind.Video, "text", updatedAt = 1_700_000_000_000L).toVideo(),
                "saved comment" to SavedCommentTarget("a", SavedCommentTargetKind.Video).toVideo(),
            )

        videos.forEach { (source, video) -> assertWithMessage(source).that(video.timestamp).isEqualTo(0L) }
    }
}
