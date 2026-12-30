package com.manojpundir.quark.auth.sync

import com.manojpundir.quark.auth.account.AccountSettings
import com.manojpundir.quark.auth.account.SignedResult
import com.manojpundir.quark.auth.account.YouTubeAccounts
import com.manojpundir.quark.auth.account.accountKey
import com.manojpundir.quark.auth.signing.CallPurpose
import com.manojpundir.quark.data.local.PlaylistRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.putJsonArray
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Takes out of Quark's own Watch later what the viewer took out of the account's in YouTube's apps, as
 * [planWatchLaterSync] lays out. The rest of the account's list is shown beside Quark's own without being copied. Runs
 * only while the account page's sync switch is on.
 */
@Singleton
class WatchLaterSync
    @Inject
    constructor(
        private val accounts: YouTubeAccounts,
        private val settings: AccountSettings,
        private val playlists: PlaylistRepository,
        private val state: WatchLaterSyncState,
    ) {
        private val running = Mutex()

        /** The videos taken out of Quark's list. */
        suspend fun run(): Set<String> {
            if (!running.tryLock()) return emptySet()
            try {
                return sync()
            } finally {
                running.unlock()
            }
        }

        private suspend fun sync(): Set<String> {
            if (!settings.mirrorActions.first()) return emptySet()
            accounts.ensureRestoring()
            accounts.awaitRestored()
            val account = accounts.current?.accountKey ?: return emptySet()
            val own = playlists.savedAt(PlaylistRepository.WATCH_LATER_ID)
            if (own.isEmpty()) return emptySet()
            val record = state.read(account)
            val held = HashMap<String, Boolean>()
            for (videoId in watchLaterToAsk(own, record, MAX_QUESTIONS)) held[videoId] = ask(videoId) ?: break
            val now = System.currentTimeMillis()
            val plan = planWatchLaterSync(own, held, record, now)
            plan.remove.forEach { playlists.removeFromWatchLater(it) }
            val askedAt = record?.askedAt.orEmpty().filterKeys { it in own && it !in plan.remove } + held.keys.associateWith { now }
            state.write(account) { WatchLaterSyncRecord(plan.seen, askedAt - plan.remove) }
            return plan.remove
        }

        private suspend fun ask(videoId: String): Boolean? {
            val fields = buildJsonObject { putJsonArray("videoIds") { add(videoId) } }
            val result = accounts.call("playlist/get_add_to_playlist", fields, CallPurpose.PERSONAL)
            return (result as? SignedResult.Ok)?.body?.let(::watchLaterHeld)
        }

        private companion object {
            const val MAX_QUESTIONS = 12
        }
    }
