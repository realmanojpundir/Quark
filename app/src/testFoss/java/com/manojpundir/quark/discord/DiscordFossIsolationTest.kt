package com.manojpundir.quark.discord

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DiscordFossIsolationTest {
    @Test
    fun `foss classpath excludes functional Discord implementation`() {
        val forbiddenClasses = listOf(
            "com.manojpundir.quark.discord.DiscordTokenStore",
            "com.manojpundir.quark.discord.DiscordAuthTokens",
            "com.manojpundir.quark.discord.DiscordPlaybackSource",
            "com.manojpundir.quark.discord.DiscordPresenceCoordinator",
            "com.manojpundir.quark.discord.KizzyDiscordPresenceTransport",
            "com.manojpundir.quark.discord.KizzyGatewayProtocol",
        )

        forbiddenClasses.forEach { className ->
            assertThat(runCatching { Class.forName(className) }.isFailure).isTrue()
        }
    }

    @Test
    fun `foss runtime reports Discord unavailable`() {
        assertThat(DiscordPresenceRuntime.settingsState.value.isAvailable).isFalse()
        assertThat(DiscordPresenceRuntime.settingsState.value.isEnabled).isFalse()
        assertThat(DiscordPresenceRuntime.settingsState.value.summary)
            .isEqualTo(DiscordSettingsSummary.UNAVAILABLE)
    }
}
