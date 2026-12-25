package com.manojpundir.quark.ui.screens.settings.index

import com.manojpundir.quark.R
import com.manojpundir.quark.ui.components.settings.SettingEntry
import com.manojpundir.quark.ui.components.settings.SettingsDestination
import com.manojpundir.quark.widget.core.QuarkWidgetEntry
import com.manojpundir.quark.widget.core.QuarkWidgets

internal object WidgetsIndex {
    fun entryFor(widget: QuarkWidgetEntry) =
        SettingEntry(
            key = "widgets.${widget.id}",
            title = widget.label,
            summary = widget.description,
            section = R.string.settings_widgets_add_header,
            keywords = R.string.settings_keywords_widgets,
            destination = SettingsDestination.WIDGETS,
        )

    val all = QuarkWidgets.catalog.map(::entryFor)
}
