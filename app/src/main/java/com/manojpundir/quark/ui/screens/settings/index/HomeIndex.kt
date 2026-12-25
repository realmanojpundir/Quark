package com.manojpundir.quark.ui.screens.settings.index

import com.manojpundir.quark.R
import com.manojpundir.quark.ui.components.settings.SettingAvailability
import com.manojpundir.quark.ui.components.settings.SettingEntry
import com.manojpundir.quark.ui.components.settings.SettingsDestination

/** Options that live directly on the settings list rather than on a page of their own. */
internal object HomeIndex {
    private val home = SettingsDestination.HOME

    val persona =
        SettingEntry(
            key = "home.persona",
            title = R.string.taste_title,
            summary = R.string.taste_summary,
            section = R.string.settings_quark_engine_header,
            destination = home,
        )
    val DeepQuark =
        SettingEntry(
            key = "home.deep_quark",
            title = R.string.deep_quark_mode_title,
            summary = R.string.deep_quark_mode_subtitle,
            section = R.string.settings_quark_engine_header,
            destination = home,
        )
    val DeepQuarkDuration =
        SettingEntry(
            key = "home.deep_quark_duration",
            title = R.string.deep_quark_expire_duration_title,
            section = R.string.settings_quark_engine_header,
            destination = home,
        )
    val DeepQuarkHistory =
        SettingEntry(
            key = "home.deep_quark_history",
            title = R.string.deep_quark_save_history_title,
            summary = R.string.deep_quark_save_history_subtitle,
            section = R.string.settings_quark_engine_header,
            destination = home,
        )
    val DeepQuarkScrobble =
        SettingEntry(
            key = "home.deep_quark_scrobble",
            title = R.string.deep_quark_scrobble_title,
            summary = R.string.deep_quark_scrobble_subtitle,
            section = R.string.settings_quark_engine_header,
            destination = home,
        )
    val DeepQuarkOnSearch =
        SettingEntry(
            key = "home.deep_quark_on_search",
            title = R.string.deep_quark_on_search_title,
            summary = R.string.deep_quark_on_search_subtitle,
            section = R.string.settings_quark_engine_header,
            destination = home,
        )
    val checkForUpdates =
        SettingEntry(
            key = "home.updates",
            title = R.string.check_for_updates,
            summary = R.string.check_for_updates_subtitle,
            section = R.string.settings_header_about,
            destination = home,
            availability = SettingAvailability.GithubOnly,
        )
    val support =
        SettingEntry(
            key = "home.support",
            title = R.string.settings_item_support,
            summary = R.string.settings_item_support_subtitle,
            section = R.string.settings_header_about,
            destination = home,
        )

    /** The persona card is found through Your taste's own destination entry, not listed twice. */
    val all = listOf(DeepQuark, DeepQuarkDuration, DeepQuarkHistory, DeepQuarkScrobble, DeepQuarkOnSearch, checkForUpdates, support)
}
