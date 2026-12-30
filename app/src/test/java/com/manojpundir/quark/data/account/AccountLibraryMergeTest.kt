package com.manojpundir.quark.data.account

import com.google.common.truth.Truth.assertThat
import com.manojpundir.quark.data.model.Video
import org.junit.Test

class AccountLibraryMergeTest {
    @Test
    fun `Quark's own items come first and the account adds only what Quark lacks`() {
        assertThat(listOf("a", "b").withAccountItems(listOf("c", "b", "d")) { it }).containsExactly("a", "b", "c", "d").inOrder()
        assertThat(listOf("a").withAccountItems(emptyList()) { it }).containsExactly("a")
    }

    @Test
    fun `account videos not read yet are counted unless Quark's own list holds them all`() {
        val video = Video("a", "", "", "", "", duration = 0, viewCount = 0L, uploadDate = "")
        val firstPage = AccountListRead(listOf(video), total = 5_000, hasMore = true)

        assertThat(mergedCount(mergedSize = 3, firstPage)).isEqualTo(5_002)
        assertThat(mergedCount(mergedSize = 4_442, firstPage.copy(heldByFlow = true))).isEqualTo(4_442)
    }
}
