package com.manojpundir.quark.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.manojpundir.quark.data.local.PlayerPreferences
import com.manojpundir.quark.ui.components.layout.navigation.NavigationVisibility

/** The bar's tab switches as they change; until each one loads it reads as its default. */
@Composable
internal fun PlayerPreferences.rememberNavigationVisibility(): NavigationVisibility {
    val home by homeNavigationEnabled.collectAsState(initial = true)
    val shorts by effectiveShortsNavigationEnabled.collectAsState(initial = true)
    val music by musicNavigationEnabled.collectAsState(initial = true)
    val djStudio by djStudioNavigationEnabled.collectAsState(initial = true)
    val search by searchNavigationEnabled.collectAsState(initial = false)
    val categories by categoriesNavigationEnabled.collectAsState(initial = false)
    val downloads by downloadsNavigationEnabled.collectAsState(initial = false)
    val localMedia by localMediaNavigationEnabled.collectAsState(initial = false)
    return NavigationVisibility(
        home = home,
        shorts = shorts,
        music = music,
        djStudio = djStudio,
        search = search,
        categories = categories,
        downloads = downloads,
        localMedia = localMedia,
    )
}
