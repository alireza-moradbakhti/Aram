package com.aram.core.datastore

import kotlinx.coroutines.flow.Flow

/** Ids of notifications the user has already opened. */
interface NotificationReadStore {

    fun observeReadIds(): Flow<Set<String>>

    suspend fun markRead(id: String)

    suspend fun markAllRead(ids: Set<String>)

    suspend fun clear()
}
