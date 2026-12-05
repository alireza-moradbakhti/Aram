package com.aram.core.domain.repository

import com.aram.core.model.AppNotification
import kotlinx.coroutines.flow.Flow

/**
 * Local-only notification feed. Rows are derived from the ledger (budget
 * thresholds, weekly recap, last sync) and read state is stored on-device.
 */
interface NotificationRepository {

    fun observeNotifications(): Flow<List<AppNotification>>

    suspend fun markRead(id: String)

    suspend fun markAllRead()
}
