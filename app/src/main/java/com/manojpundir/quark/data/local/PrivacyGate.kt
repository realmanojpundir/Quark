package com.manojpundir.quark.data.local

import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What Deep Quark and paused watch history allow to be recorded. Writers ask here instead of reading
 * the preferences themselves, so every one of them follows the same rules.
 */
@Singleton
class PrivacyGate internal constructor(
    private val DeepQuarkActive: suspend () -> Boolean,
    private val watchHistoryPaused: suspend () -> Boolean,
    private val scrobbleDuringDeepQuark: suspend () -> Boolean,
) {
    @Inject
    constructor(preferences: PlayerPreferences) : this(
        DeepQuarkActive = preferences::isDeepQuarkCurrentlyActive,
        watchHistoryPaused = { preferences.watchHistoryPaused.first() },
        scrobbleDuringDeepQuark = { preferences.DeepQuarkScrobble.first() },
    )

    /** Deep Quark is on and its timer has not run out. */
    suspend fun isDeepQuarkActive(): Boolean = DeepQuarkActive()

    suspend fun isWatchHistoryPaused(): Boolean = watchHistoryPaused()

    /** Listens go to scrobbling services unless Deep Quark is on and the user kept them private. */
    suspend fun allowsScrobbling(): Boolean = !DeepQuarkActive() || scrobbleDuringDeepQuark()

    /**
     * Songs go into the recently played list that music recommendations read only while Deep Quark is
     * off and watch history runs. "Save to watch history" in Deep Quark keeps history without teaching
     * recommendations, so it does not open this list.
     */
    suspend fun allowsListeningHistory(): Boolean = !DeepQuarkActive() && !watchHistoryPaused()

    /** Searches stay out of history during Deep Quark, whatever the watch history switch says. */
    suspend fun allowsSearchHistory(): Boolean = !DeepQuarkActive()
}
