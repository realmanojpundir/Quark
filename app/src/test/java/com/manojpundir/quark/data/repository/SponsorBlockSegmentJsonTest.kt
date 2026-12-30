package com.manojpundir.quark.data.repository

import com.google.common.truth.Truth.assertThat
import com.manojpundir.quark.data.model.SponsorBlockSegment
import org.junit.Test

/**
 * The stored-payload half of [SponsorBlockRepository]: the download store writes segments with
 * [SponsorBlockRepository.serializeSegments] and offline playback reads them back with
 * [SponsorBlockRepository.parseSegments], so the two have to agree.
 */
class SponsorBlockSegmentJsonTest {
    private val repository = SponsorBlockRepository()

    @Test
    fun `a serialized list reads back unchanged`() {
        val segments =
            listOf(
                SponsorBlockSegment(
                    category = "sponsor",
                    segment = listOf(1.5f, 12.25f),
                    uuid = "uuid-1",
                    actionType = "skip",
                ),
                SponsorBlockSegment(
                    category = "intro",
                    segment = listOf(0f, 4f),
                    uuid = "uuid-2",
                    actionType = "skip",
                ),
            )

        assertThat(repository.parseSegments(repository.serializeSegments(segments))).isEqualTo(segments)
    }

    @Test
    fun `an empty list round trips as an empty list rather than null`() {
        assertThat(repository.parseSegments(repository.serializeSegments(emptyList()))).isEmpty()
    }

    @Test
    fun `absent and unreadable payloads read as null`() {
        assertThat(repository.parseSegments(null)).isNull()
        assertThat(repository.parseSegments("")).isNull()
        assertThat(repository.parseSegments("   ")).isNull()
        assertThat(repository.parseSegments("{not json")).isNull()
        assertThat(repository.parseSegments("null")).isNull()
    }

    @Test
    fun `legacy stored json with UUID and unknown fields decodes cleanly`() {
        val legacyJson =
            """[{"category":"sponsor","segment":[2.0,9.5],"UUID":"legacy-uuid","actionType":"skip","extra":true}]"""

        val parsed = repository.parseSegments(legacyJson)

        assertThat(parsed).containsExactly(
            SponsorBlockSegment(
                category = "sponsor",
                segment = listOf(2.0f, 9.5f),
                uuid = "legacy-uuid",
                actionType = "skip",
            ),
        )
        assertThat(repository.serializeSegments(parsed.orEmpty())).contains("\"UUID\":\"legacy-uuid\"")
    }
}
