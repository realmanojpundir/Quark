package com.manojpundir.quark.ui.components.layout.navigation

import com.manojpundir.quark.data.local.DEFAULT_NAV_TAB_ORDER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuarkTabTest {
    @Test
    fun hiddenHomeFallsBackToFirstVisibleDestination() {
        val visibility = NavigationVisibility(home = false, shorts = false, music = false)

        val resolved =
            resolveDefaultQuarkTab(
                preferredId = QuarkTab.Home.id,
                order = listOf(0, 4, 3, 1, 2, 5, 6),
                visibility = visibility,
            )

        assertEquals(QuarkTab.Library, resolved)
        assertFalse(visibleQuarkTabs(listOf(0, 4, 3), visibility).contains(QuarkTab.Home))
    }

    @Test
    fun reEnabledHomeRestoresAHomeDefault() {
        val resolved =
            resolveDefaultQuarkTab(
                preferredId = QuarkTab.Home.id,
                order = listOf(3, 0, 4),
                visibility = NavigationVisibility(home = true),
            )

        assertEquals(QuarkTab.Home, resolved)
    }

    @Test
    fun tabsFollowTheSavedOrder() {
        val tabs =
            visibleQuarkTabs(
                order = listOf(4, 3, 2, 1, 0),
                visibility = NavigationVisibility(),
            )

        assertEquals(
            listOf(QuarkTab.Library, QuarkTab.Subscriptions, QuarkTab.Music, QuarkTab.Shorts, QuarkTab.Home),
            tabs,
        )
    }

    @Test
    fun aSavedOrderMissingNewerTabsAppendsThemInDefaultOrder() {
        val tabs =
            visibleQuarkTabs(
                order = listOf(3, 0),
                visibility = NavigationVisibility(search = true, categories = true),
            )

        assertEquals(
            listOf(
                QuarkTab.Subscriptions,
                QuarkTab.Home,
                QuarkTab.Shorts,
                QuarkTab.Music,
                QuarkTab.DjStudio,
                QuarkTab.Library,
                QuarkTab.Search,
                QuarkTab.Explore,
            ),
            tabs,
        )
    }

    @Test
    fun unknownPersistedIdsAreIgnored() {
        val tabs = visibleQuarkTabs(order = listOf(42, 4, -1, 3), visibility = NavigationVisibility())

        assertEquals(QuarkTab.Library, tabs.first())
        assertEquals(tabs.distinct(), tabs)
    }

    @Test
    fun persistedIdsNeverChange() {
        assertEquals(DEFAULT_NAV_TAB_ORDER, QuarkTab.entries.map(QuarkTab::id))
        QuarkTab.entries.forEach { tab -> assertEquals(tab, QuarkTab.fromId(tab.id)) }
    }

    /**
     * Settings and Notifications live in the top bar of every root destination, which only works if
     * a root destination always exists. Subscriptions and Library are unconditional in
     * [visibleQuarkTabs]; this pins that down so hiding tabs can never orphan those screens.
     */
    @Test
    fun everyVisibilityCombinationKeepsAnUnhideableRootDestination() {
        val orders =
            listOf(
                DEFAULT_NAV_TAB_ORDER,
                listOf(6, 5, 4, 3, 2, 1, 0),
                listOf(4, 3),
                emptyList(),
            )

        for (bits in 0 until 32) {
            val visibility =
                NavigationVisibility(
                    home = bits and 1 != 0,
                    shorts = bits and 2 != 0,
                    music = bits and 4 != 0,
                    search = bits and 8 != 0,
                    categories = bits and 16 != 0,
                )

            for (order in orders) {
                val visible = visibleQuarkTabs(order, visibility)
                assertTrue(
                    "no unhideable root destination for $visibility / $order",
                    visible.contains(QuarkTab.Subscriptions) || visible.contains(QuarkTab.Library),
                )

                val resolved = resolveDefaultQuarkTab(QuarkTab.Home.id, order, visibility)
                assertTrue(
                    "resolved default $resolved is not visible for $visibility / $order",
                    visible.contains(resolved),
                )
            }
        }
    }

    @Test
    fun theDownloadsTabIsOffUntilTurnedOn() {
        assertFalse(QuarkTab.Downloads in visibleQuarkTabs(DEFAULT_NAV_TAB_ORDER, NavigationVisibility()))
        assertEquals(
            QuarkTab.Downloads,
            visibleQuarkTabs(listOf(3, 0), NavigationVisibility(downloads = true)).last(),
        )
    }

    @Test
    fun theLocalMediaTabJoinsAnOldSavedOrderAtTheEndOnlyWhenTurnedOn() {
        val savedBeforeTheTab = listOf(7, 6, 5, 4, 3, 2, 1, 0)

        assertFalse(QuarkTab.LocalMedia in visibleQuarkTabs(savedBeforeTheTab, NavigationVisibility()))
        assertEquals(
            QuarkTab.LocalMedia,
            visibleQuarkTabs(savedBeforeTheTab, NavigationVisibility(localMedia = true)).last(),
        )
    }

    @Test
    fun topBarSearchHidesOnlyWhenAskedAndSearchIsATab() {
        val withSearch = listOf(QuarkTab.Home, QuarkTab.Subscriptions, QuarkTab.Search)
        val withoutSearch = listOf(QuarkTab.Home, QuarkTab.Subscriptions)

        assertFalse(topBarSearchVisible(withSearch, hide = true))
        assertTrue(topBarSearchVisible(withSearch, hide = false))
        assertTrue(topBarSearchVisible(withoutSearch, hide = true))
        assertTrue(topBarSearchVisible(withoutSearch, hide = false))
    }

    @Test
    fun theDjStudioTabIsOnByDefaultBetweenMusicAndSubscriptions() {
        val visible = visibleQuarkTabs(DEFAULT_NAV_TAB_ORDER, NavigationVisibility())

        assertEquals(
            listOf(
                QuarkTab.Home,
                QuarkTab.Shorts,
                QuarkTab.Music,
                QuarkTab.DjStudio,
                QuarkTab.Subscriptions,
                QuarkTab.Library,
            ),
            visible,
        )
        assertFalse(QuarkTab.DjStudio in visibleQuarkTabs(DEFAULT_NAV_TAB_ORDER, NavigationVisibility(djStudio = false)))
    }

    @Test
    fun aSearchTabBehindMoreStillHidesTheTopBarSearch() {
        val tabs = QuarkTab.entries.toList()
        val (shown, overflow) = splitTabsForOverflow(tabs, capacity = 6)

        assertFalse(QuarkTab.Search in shown)
        assertTrue(QuarkTab.Search in overflow)
        assertFalse(topBarSearchVisible(tabs, hide = true))
    }
}
