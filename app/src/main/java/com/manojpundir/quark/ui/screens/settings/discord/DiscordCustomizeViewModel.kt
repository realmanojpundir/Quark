package com.manojpundir.quark.ui.screens.settings.discord

import dagger.hilt.android.lifecycle.HiltViewModel
import com.manojpundir.quark.discord.DiscordCustomization
import com.manojpundir.quark.discord.DiscordPresenceController
import com.manojpundir.quark.ui.screens.settings.SettingsViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class DiscordCustomizeViewModel
    @Inject
    constructor(
        private val discord: DiscordPresenceController,
    ) : SettingsViewModel() {
        val customization: StateFlow<DiscordCustomization> = discord.customization

        fun update(transform: (DiscordCustomization) -> DiscordCustomization) = write { discord.updateCustomization(transform) }
    }
