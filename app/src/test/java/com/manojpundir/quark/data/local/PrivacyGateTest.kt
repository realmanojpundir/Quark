package com.manojpundir.quark.data.local

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class PrivacyGateTest {
    private fun gate(
        DeepQuark: Boolean,
        historyPaused: Boolean = false,
        scrobbleDuringDeepQuark: Boolean = false,
    ) = PrivacyGate(
        DeepQuarkActive = { DeepQuark },
        watchHistoryPaused = { historyPaused },
        scrobbleDuringDeepQuark = { scrobbleDuringDeepQuark },
    )

    @Test
    fun `scrobbling runs while Deep Flow is off`() =
        runTest {
            assertThat(gate(DeepQuark = false).allowsScrobbling()).isTrue()
        }

    @Test
    fun `Deep Flow stops scrobbling by default`() =
        runTest {
            assertThat(gate(DeepQuark = true).allowsScrobbling()).isFalse()
        }

    @Test
    fun `Deep Flow scrobbles when the user chose to`() =
        runTest {
            assertThat(gate(DeepQuark = true, scrobbleDuringDeepQuark = true).allowsScrobbling()).isTrue()
        }

    @Test
    fun `searches are saved while Deep Flow is off`() =
        runTest {
            assertThat(gate(DeepQuark = false).allowsSearchHistory()).isTrue()
        }

    @Test
    fun `Deep Flow keeps searches out of history`() =
        runTest {
            assertThat(gate(DeepQuark = true).allowsSearchHistory()).isFalse()
        }

    @Test
    fun `paused watch history does not change what Deep Flow does to searches`() =
        runTest {
            assertThat(gate(DeepQuark = false, historyPaused = true).allowsSearchHistory()).isTrue()
            assertThat(gate(DeepQuark = true, historyPaused = true).allowsSearchHistory()).isFalse()
        }

    @Test
    fun `the gate reports both settings as they are`() =
        runTest {
            val gate = gate(DeepQuark = true, historyPaused = true)

            assertThat(gate.isDeepQuarkActive()).isTrue()
            assertThat(gate.isWatchHistoryPaused()).isTrue()
        }

    @Test
    fun `songs join the listening history only with Deep Flow off and history running`() =
        runTest {
            assertThat(gate(DeepQuark = false).allowsListeningHistory()).isTrue()
            assertThat(gate(DeepQuark = true).allowsListeningHistory()).isFalse()
            assertThat(gate(DeepQuark = false, historyPaused = true).allowsListeningHistory()).isFalse()
            assertThat(gate(DeepQuark = true, historyPaused = true).allowsListeningHistory()).isFalse()
        }
}
