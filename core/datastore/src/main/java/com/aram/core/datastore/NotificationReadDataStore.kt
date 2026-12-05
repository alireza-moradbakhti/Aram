package com.aram.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.notificationPreferences: DataStore<Preferences> by preferencesDataStore(
    name = "notification_read",
)

@Singleton
class NotificationReadDataStore @Inject constructor(
    @ApplicationContext context: Context,
) : NotificationReadStore {

    private val dataStore = context.notificationPreferences

    override fun observeReadIds(): Flow<Set<String>> =
        dataStore.data.map { preferences -> preferences[Keys.ReadIds].orEmpty() }

    override suspend fun markRead(id: String) {
        dataStore.edit { preferences ->
            preferences[Keys.ReadIds] = preferences[Keys.ReadIds].orEmpty() + id
        }
    }

    override suspend fun markAllRead(ids: Set<String>) {
        if (ids.isEmpty()) return
        dataStore.edit { preferences ->
            preferences[Keys.ReadIds] = preferences[Keys.ReadIds].orEmpty() + ids
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences -> preferences.clear() }
    }

    private object Keys {
        val ReadIds = stringSetPreferencesKey("read_notification_ids")
    }
}
