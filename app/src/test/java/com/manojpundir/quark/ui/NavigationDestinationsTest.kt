package com.manojpundir.quark.ui

import com.manojpundir.quark.ui.components.layout.navigation.QuarkTab
import com.manojpundir.quark.ui.components.layout.navigation.NavigationVisibility
import com.manojpundir.quark.ui.components.layout.navigation.visibleQuarkTabs
import com.manojpundir.quark.ui.screens.update.UPDATE_ROUTE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationDestinationsTest {
    @Test
    fun tabRootsMapToTheirTab() {
        QuarkTab.entries.filter { it != QuarkTab.Shorts }.forEach { tab ->
            assertEquals(tab, quarkTabForDestination(tab.route, shortsSourceArg = null))
        }
    }

    @Test
    fun onlyTheShortsFeedIsTheShortsTab() {
        assertEquals(QuarkTab.Shorts, quarkTabForDestination(SHORTS_ROUTE_PATTERN, shortsSourceArg = null))
        assertEquals(QuarkTab.Shorts, quarkTabForDestination(SHORTS_ROUTE_PATTERN, shortsSourceArg = "feed"))
        assertNull(quarkTabForDestination(SHORTS_ROUTE_PATTERN, shortsSourceArg = "feed:dQw4w9WgXcQ"))
        assertNull(quarkTabForDestination(SHORTS_ROUTE_PATTERN, shortsSourceArg = "saved:"))
    }

    @Test
    fun aVideoOpenedFromShortsPlaysOverTheFirstOtherTab() {
        assertEquals(QuarkTab.Music, exitTab(listOf(QuarkTab.Shorts, QuarkTab.Music, QuarkTab.Library), QuarkTab.Shorts))
        assertEquals(QuarkTab.Home, exitTab(listOf(QuarkTab.Home, QuarkTab.Shorts), QuarkTab.Shorts))
        assertEquals(QuarkTab.Home, exitTab(listOf(QuarkTab.Shorts), QuarkTab.Shorts))
        assertEquals(QuarkTab.Home, exitTab(emptyList(), QuarkTab.Shorts))
    }

    @Test
    fun backFromSearchAsTheOpeningTabLandsOnAVisibleTab() {
        val homeHidden =
            visibleQuarkTabs(listOf(5, 0, 3, 4), NavigationVisibility(home = false, shorts = false, music = false, search = true))
        assertEquals(QuarkTab.Search, homeHidden.first())
        assertEquals(QuarkTab.Subscriptions, exitTab(homeHidden, QuarkTab.Search))
    }

    @Test
    fun detailScreensAreNotTabRoots() {
        listOf("settings", "settings/content", "playlists", "playlist/{playlistId}", "onboarding", null).forEach { route ->
            assertNull(quarkTabForDestination(route, shortsSourceArg = null))
        }
    }

    @Test
    fun routesFromOutsideTheGraphResolveToTheirTab() {
        assertEquals(QuarkTab.Search, quarkTabForRoute("search", downloadsTab = false))
        assertEquals(QuarkTab.Music, quarkTabForRoute("music", downloadsTab = false))
        listOf("downloads", "history", "musicRecognize", "musicPlayer/abc", "settings").forEach { route ->
            assertNull(quarkTabForRoute(route, downloadsTab = false))
        }
    }

    @Test
    fun theDownloadsPageOpensAsTheTabOnlyWhenTheBarHasIt() {
        assertEquals(QuarkTab.Downloads, quarkTabForRoute("downloads", downloadsTab = true))
        assertNull(quarkTabForRoute("downloads", downloadsTab = false))
        assertNull(quarkTabForDestination("downloads", shortsSourceArg = null))
    }

    @Test
    fun theLocalMediaPageOpensAsTheTabOnlyWhenTheBarHasIt() {
        assertEquals(QuarkTab.LocalMedia, quarkTabForRoute("localMedia", downloadsTab = false, localMediaTab = true))
        assertNull(quarkTabForRoute("localMedia", downloadsTab = true, localMediaTab = false))
        assertEquals(QuarkTab.LocalMedia, quarkTabForDestination("localMediaTab", shortsSourceArg = null))
        assertNull(quarkTabForDestination("localMedia", shortsSourceArg = null))
    }

    @Test
    fun searchIsTheOnlyTabWithoutTheBar() {
        QuarkTab.entries.forEach { tab -> assertEquals(tab != QuarkTab.Search, tab.showsNavigationBar()) }
        assertFalse((null as QuarkTab?).showsNavigationBar())
        assertTrue(QuarkTab.Home.showsNavigationBar())
    }

    @Test
    fun theSwitchPutsTheBarOnSearchOnly() {
        QuarkTab.entries.forEach { tab -> assertTrue(tab.showsNavigationBar(onSearch = true)) }
        assertFalse((null as QuarkTab?).showsNavigationBar(onSearch = true))
    }

    @Test
    fun onlyChannelIdsAreBrowsedDirectly() {
        assertEquals("UCXuqSBlHAE6Xw-yeJA0Tunw", youtubeChannelBrowseId("UCXuqSBlHAE6Xw-yeJA0Tunw"))
        assertEquals("UCXuqSBlHAE6Xw-yeJA0Tunw", youtubeChannelBrowseId("https://m.youtube.com/channel/UCXuqSBlHAE6Xw-yeJA0Tunw?si=abc"))
        assertNull(youtubeChannelBrowseId("@LinusTechTips"))
        assertNull(youtubeChannelBrowseId("https://www.youtube.com/@LinusTechTips"))
        assertNull(youtubeChannelBrowseId("https://www.youtube.com/c/LinusTechTips"))
        assertNull(youtubeChannelBrowseId(" "))
    }

    @Test
    fun channelHandlesUseHandleUrls() {
        assertEquals("https://www.youtube.com/@flow", youtubeChannelUrl("@flow"))
        assertEquals("https://www.youtube.com/@flow", youtubeChannelUrl("flow"))
        assertEquals(
            "https://www.youtube.com/channel/UC123",
            youtubeChannelUrl("UC123"),
        )
    }

    @Test
    fun malformedHandleChannelUrlsAreRepaired() {
        assertEquals(
            "https://www.youtube.com/@flow",
            youtubeChannelUrl("https://youtube.com/channel/@flow"),
        )
        assertEquals(
            "https://www.youtube.com/@flow",
            youtubeChannelUrl("https://m.youtube.com/@flow/videos"),
        )
    }

    @Test
    fun channelRoutesEncodeCanonicalUrls() {
        assertEquals(
            "channel?url=https%3A%2F%2Fwww.youtube.com%2F%40flow",
            youtubeChannelRoute("@flow"),
        )
    }

    @Test
    fun aTabTappedOnSearchOpenedAsAPageLeavesSearchFirst() {
        QuarkTab.entries.filter { it != QuarkTab.Search }.forEach { tapped ->
            assertEquals(
                TabTap.LEAVE_SEARCH,
                tabTapAction(tapped, QuarkTab.Search, ownerTab = QuarkTab.Home, searchIsTab = false, startTab = QuarkTab.Home),
            )
        }
    }

    @Test
    fun withASearchTabInTheBarOtherTabsSwitchAndKeepItsResults() {
        assertEquals(
            TabTap.SWITCH,
            tabTapAction(QuarkTab.Music, QuarkTab.Search, ownerTab = QuarkTab.Search, searchIsTab = true, startTab = QuarkTab.Home),
        )
        assertEquals(
            TabTap.SCROLL_TO_TOP,
            tabTapAction(QuarkTab.Search, QuarkTab.Search, ownerTab = QuarkTab.Search, searchIsTab = true, startTab = QuarkTab.Home),
        )
    }

    @Test
    fun theStartTabLeavesTheSearchTabLikeBack() {
        assertEquals(
            TabTap.LEAVE_SEARCH,
            tabTapAction(QuarkTab.Home, QuarkTab.Search, ownerTab = QuarkTab.Search, searchIsTab = true, startTab = QuarkTab.Home),
        )
        assertEquals(
            TabTap.LEAVE_SEARCH,
            tabTapAction(QuarkTab.Music, QuarkTab.Search, ownerTab = QuarkTab.Search, searchIsTab = true, startTab = QuarkTab.Music),
        )
        assertEquals(
            TabTap.SCROLL_TO_TOP,
            tabTapAction(QuarkTab.Search, QuarkTab.Search, ownerTab = QuarkTab.Search, searchIsTab = true, startTab = QuarkTab.Search),
        )
    }

    @Test
    fun theTabAlreadyOnItsFirstScreenScrollsToTheTop() {
        assertEquals(
            TabTap.SCROLL_TO_TOP,
            tabTapAction(QuarkTab.Home, QuarkTab.Home, ownerTab = QuarkTab.Home, searchIsTab = false, startTab = QuarkTab.Home),
        )
        assertEquals(
            TabTap.SCROLL_TO_TOP,
            tabTapAction(QuarkTab.Music, QuarkTab.Music, ownerTab = QuarkTab.Music, searchIsTab = true, startTab = QuarkTab.Home),
        )
    }

    @Test
    fun theOwningTabOnAPageInsideItGoesBackToItsFirstScreen() {
        assertEquals(
            TabTap.POP_TO_ROOT,
            tabTapAction(QuarkTab.Home, currentTab = null, ownerTab = QuarkTab.Home, searchIsTab = false, startTab = QuarkTab.Home),
        )
        assertEquals(
            TabTap.SWITCH,
            tabTapAction(QuarkTab.Music, currentTab = null, ownerTab = QuarkTab.Home, searchIsTab = false, startTab = QuarkTab.Home),
        )
    }

    @Test
    fun anotherTabSwitches() {
        assertEquals(
            TabTap.SWITCH,
            tabTapAction(QuarkTab.Music, QuarkTab.Home, ownerTab = QuarkTab.Home, searchIsTab = false, startTab = QuarkTab.Home),
        )
    }

    @Test
    fun innerPagesKeepTheBarOnlyWhenAskedFor() {
        assertTrue(navigationBarShown(null, "channel?url={channelUrl}", onSearch = false, onInnerPages = true))
        assertTrue(navigationBarShown(null, MUSIC_ARTIST_ROUTE_PATTERN, onSearch = false, onInnerPages = true))
        assertFalse(navigationBarShown(null, "channel?url={channelUrl}", onSearch = false, onInnerPages = false))
    }

    @Test
    fun settingsPlayersAndFullScreenFlowsNeverGetTheBar() {
        listOf("settings?target={target}", EQUALIZER_ROUTE, UPDATE_ROUTE, MUSIC_PLAYER_ROUTE_PATTERN, "player/{videoId}", "onboarding")
            .forEach { route -> assertFalse(route, navigationBarShown(null, route, onSearch = true, onInnerPages = true)) }
    }

    @Test
    fun tabRootsAndSearchKeepTheirOwnRules() {
        assertTrue(navigationBarShown(QuarkTab.Home, "home", onSearch = false, onInnerPages = false))
        assertFalse(navigationBarShown(QuarkTab.Search, "search", onSearch = false, onInnerPages = true))
        assertTrue(navigationBarShown(QuarkTab.Search, "search", onSearch = true, onInnerPages = false))
    }

    @Test
    fun everySearchPageIsTheSearchTab() {
        assertEquals(
            QuarkTab.Search,
            quarkTabForDestination(com.manojpundir.quark.ui.screens.search.SEARCH_ROUTE_PATTERN, shortsSourceArg = null),
        )
    }

    @Test
    fun aTabBroughtBackWithAPageOnTopStillOwnsIt() {
        val tabs = listOf(QuarkTab.Home, QuarkTab.Explore, QuarkTab.Music)
        val homeRoute = quarkTabForDestination(QuarkTab.Home.route, null)
        val exploreRoute = quarkTabForDestination(QuarkTab.Explore.route, null)
        val channel = quarkTabForDestination("channel?url={channelUrl}", null)

        assertEquals(QuarkTab.Home, ownerTab(listOf(homeRoute, channel), tabs))
        assertEquals(QuarkTab.Explore, ownerTab(listOf(homeRoute, exploreRoute, channel), tabs))
        assertEquals(QuarkTab.Explore, ownerTab(listOf(homeRoute, exploreRoute, channel, channel), tabs))
    }

    @Test
    fun aSearchPageBelongsToTheTabUnderItUnlessSearchIsATab() {
        val stack = listOf(QuarkTab.Home, QuarkTab.Explore, QuarkTab.Search)

        assertEquals(QuarkTab.Explore, ownerTab(stack, listOf(QuarkTab.Home, QuarkTab.Explore)))
        assertEquals(QuarkTab.Search, ownerTab(stack, listOf(QuarkTab.Home, QuarkTab.Explore, QuarkTab.Search)))
    }

    @Test
    fun aStackWithNoVisibleTabHasNoOwner() {
        assertNull(ownerTab(listOf(null, QuarkTab.Home), listOf(QuarkTab.Music)))
    }

    @Test
    fun tappingTheOpenTabOnAPageStaysThereWhenGoingBackIsOff() {
        fun tap(
            tapped: QuarkTab,
            currentTab: QuarkTab?,
        ) = tabTapAction(tapped, currentTab, QuarkTab.Home, searchIsTab = false, startTab = QuarkTab.Home, popsToRoot = false)

        assertEquals(TabTap.STAY, tap(QuarkTab.Home, currentTab = null))
        assertEquals(TabTap.SWITCH, tap(QuarkTab.Music, currentTab = null))
        assertEquals(TabTap.SCROLL_TO_TOP, tap(QuarkTab.Home, currentTab = QuarkTab.Home))
        assertEquals(TabTap.LEAVE_SEARCH, tap(QuarkTab.Home, currentTab = QuarkTab.Search))
    }

    @Test
    fun tappingTheOwnerOnARestoredPageGoesToItsFirstScreen() {
        val owner = ownerTab(listOf(QuarkTab.Home, null), listOf(QuarkTab.Home, QuarkTab.Explore)) ?: QuarkTab.Home

        assertEquals(
            TabTap.POP_TO_ROOT,
            tabTapAction(QuarkTab.Home, currentTab = null, ownerTab = owner, searchIsTab = false, startTab = QuarkTab.Home),
        )
    }
}
