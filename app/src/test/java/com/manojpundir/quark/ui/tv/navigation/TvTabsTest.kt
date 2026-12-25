package com.manojpundir.quark.ui.tv.navigation

import com.google.common.truth.Truth.assertThat
import com.manojpundir.quark.ui.components.layout.navigation.QuarkTab
import com.manojpundir.quark.ui.components.layout.navigation.NavigationVisibility
import org.junit.Test

class TvTabsTest {
    private val allOn = NavigationVisibility(home = true, shorts = true, music = true, search = true, categories = true)

    @Test
    fun `follows the user's order and leaves Shorts and Explore off`() {
        val order = listOf(QuarkTab.Library, QuarkTab.Shorts, QuarkTab.Music, QuarkTab.Explore, QuarkTab.Home).map(QuarkTab::id)

        val tabs = tvNavigation(order, defaultTabId = QuarkTab.Home.id, visibility = allOn).tabs

        assertThat(tabs.take(3)).containsExactly(QuarkTab.Library, QuarkTab.Music, QuarkTab.Home).inOrder()
        assertThat(tabs).containsNoneOf(QuarkTab.Shorts, QuarkTab.Explore, QuarkTab.DjStudio)
    }

    @Test
    fun `always shows Search, which TV has nowhere else to put`() {
        val tabs = tvNavigation(emptyList(), QuarkTab.Home.id, NavigationVisibility(search = false)).tabs

        assertThat(tabs).contains(QuarkTab.Search)
    }

    @Test
    fun `hides the tabs the user hid`() {
        val tabs = tvNavigation(emptyList(), QuarkTab.Home.id, NavigationVisibility(home = false, music = false)).tabs

        assertThat(tabs).containsNoneOf(QuarkTab.Home, QuarkTab.Music)
    }

    @Test
    fun `opens on the user's default tab, or the first tab when TV leaves it off`() {
        assertThat(tvNavigation(emptyList(), QuarkTab.Library.id, allOn).startTab).isEqualTo(QuarkTab.Library)

        val fromShorts = tvNavigation(emptyList(), QuarkTab.Shorts.id, allOn)
        assertThat(fromShorts.startTab).isEqualTo(fromShorts.tabs.first())
    }

    @Test
    fun `roots are the tabs plus Settings`() {
        val navigation = tvNavigation(emptyList(), QuarkTab.Home.id, allOn)

        assertThat(navigation.rootRoutes).containsExactlyElementsIn(navigation.tabs.map(QuarkTab::route) + TV_SETTINGS_ROUTE)
    }

    private val navigation = TvNavigation(listOf(QuarkTab.Home, QuarkTab.Music, QuarkTab.Library), startTab = QuarkTab.Home)

    @Test
    fun `a root brought back with a page on top still owns the rail`() {
        val channel = "channel/{channelId}"

        assertThat(navigation.ownerRoot(listOf(null, QuarkTab.Home.route, QuarkTab.Music.route, channel))).isEqualTo(QuarkTab.Music.route)
        assertThat(navigation.ownerRoot(listOf(null, QuarkTab.Home.route, channel))).isEqualTo(QuarkTab.Home.route)
        assertThat(navigation.ownerRoot(listOf(QuarkTab.Home.route, TV_SETTINGS_ROUTE, "settings/page"))).isEqualTo(TV_SETTINGS_ROUTE)
    }

    @Test
    fun `a stack with no root belongs to the start tab`() {
        assertThat(navigation.ownerRoot(listOf(null, "channel/{channelId}"))).isEqualTo(QuarkTab.Home.route)
    }
}
