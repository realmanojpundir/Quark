package com.manojpundir.quark.ui.screens.dj

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import com.manojpundir.quark.data.local.safePreferencesDataStore
import com.manojpundir.quark.data.profile.StoreScope
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject
import javax.inject.Singleton

private val Context.djStudioDataStore: DataStore<Preferences> by
    safePreferencesDataStore(name = "dj_studio_prefs", scope = StoreScope.PROFILE_LIBRARY)

@Singleton
class DjStudioStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val dataStore = context.applicationContext.djStudioDataStore

        suspend fun getDisk1QueueJson(): String? = dataStore.data.firstOrNull()?.get(KEY_DISK1_QUEUE)

        suspend fun getDisk2QueueJson(): String? = dataStore.data.firstOrNull()?.get(KEY_DISK2_QUEUE)

        suspend fun saveQueues(
            disk1Json: String,
            disk2Json: String,
        ) {
            dataStore.edit { prefs ->
                prefs[KEY_DISK1_QUEUE] = disk1Json
                prefs[KEY_DISK2_QUEUE] = disk2Json
            }
        }

        suspend fun getCustomFxJson(): String? = dataStore.data.firstOrNull()?.get(KEY_CUSTOM_FX)

        suspend fun saveCustomFxJson(json: String) {
            dataStore.edit { prefs ->
                prefs[KEY_CUSTOM_FX] = json
            }
        }

        private companion object {
            val KEY_DISK1_QUEUE = stringPreferencesKey("disk1_queue_json")
            val KEY_DISK2_QUEUE = stringPreferencesKey("disk2_queue_json")
            val KEY_CUSTOM_FX = stringPreferencesKey("custom_fx_json")
        }
    }
