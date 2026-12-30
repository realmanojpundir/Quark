package com.manojpundir.quark.auth.sync

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.manojpundir.quark.auth.account.AccountRecordStore
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/** What each account's Watch later held of Quark's own, in no-backup storage that signing out deletes. */
@Singleton
class WatchLaterSyncState
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val store = AccountRecordStore({ File(context.noBackupFilesDir, FOLDER) }, WatchLaterSyncRecord.serializer())

        internal suspend fun read(account: String): WatchLaterSyncRecord? = store.read(account)

        internal suspend fun write(
            account: String,
            change: (WatchLaterSyncRecord?) -> WatchLaterSyncRecord,
        ) = store.write(account, change)

        suspend fun clear() = store.clear()

        private companion object {
            const val FOLDER = "account_watch_later_sync"
        }
    }
