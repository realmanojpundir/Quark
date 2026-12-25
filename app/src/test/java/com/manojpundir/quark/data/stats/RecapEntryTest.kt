package com.manojpundir.quark.data.stats

import com.google.common.truth.Truth.assertThat
import com.manojpundir.quark.data.local.PrivacyGate
import kotlinx.coroutines.test.runTest
import org.junit.Test

class RecapEntryTest {
    private fun gate(
        DeepQuark: Boolean,
        historyPaused: Boolean,
    ) = PrivacyGate(
        DeepQuarkActive = { DeepQuark },
        watchHistoryPaused = { historyPaused },
        scrobbleDuringDeepQuark = { false },
    )

    @Test
    fun `everything is recorded when nothing is paused`() =
        runTest {
            RecapEntry.entries.forEach { assertThat(it.allowed(gate(DeepQuark = false, historyPaused = false))).isTrue() }
        }

    @Test
    fun `Deep Flow keeps searches, actions and views out`() =
        runTest {
            val gate = gate(DeepQuark = true, historyPaused = false)

            assertThat(RecapEntry.ACTIVITY.allowed(gate)).isFalse()
            assertThat(RecapEntry.VIEW.allowed(gate)).isFalse()
        }

    @Test
    fun `paused watch history keeps views out but still counts searches`() =
        runTest {
            val gate = gate(DeepQuark = false, historyPaused = true)

            assertThat(RecapEntry.VIEW.allowed(gate)).isFalse()
            assertThat(RecapEntry.ACTIVITY.allowed(gate)).isTrue()
        }

    @Test
    fun `forgetting stored data always goes through`() =
        runTest {
            assertThat(RecapEntry.FORGET.allowed(gate(DeepQuark = true, historyPaused = true))).isTrue()
        }
}
