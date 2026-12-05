package com.cashman.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cashman.core.database.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(transactions: List<TransactionEntity>)

    @Query("SELECT * FROM transactions WHERE userId = :userId AND id IN (:ids)")
    suspend fun findByIds(userId: String, ids: List<String>): List<TransactionEntity>

    /**
     * Tombstones rows that the server no longer returns for a fully pulled
     * month. Rows awaiting push or edited after the pull started are spared.
     * Transfer legs are local-only (the API has no transfer kind), so the
     * sweep never considers them.
     */
    @Query(
        "UPDATE transactions SET deletedAt = :deletedAt, updatedAt = :deletedAt, pendingPush = 0 " +
            "WHERE userId = :userId AND deletedAt IS NULL AND pendingPush = 0 " +
            "AND transferGroupId IS NULL " +
            "AND occurredAt >= :fromInclusive AND occurredAt < :toExclusive " +
            "AND id NOT IN (:keepIds)",
    )
    suspend fun softDeleteMissing(
        userId: String,
        fromInclusive: Long,
        toExclusive: Long,
        keepIds: List<String>,
        deletedAt: Long,
    ): Int

    @Query(
        "UPDATE transactions SET deletedAt = :deletedAt, updatedAt = :deletedAt, pendingPush = 0 " +
            "WHERE userId = :userId AND deletedAt IS NULL AND pendingPush = 0 " +
            "AND transferGroupId IS NULL " +
            "AND occurredAt >= :fromInclusive AND occurredAt < :toExclusive",
    )
    suspend fun softDeleteAllInRange(
        userId: String,
        fromInclusive: Long,
        toExclusive: Long,
        deletedAt: Long,
    ): Int

    @Query(
        "SELECT * FROM transactions WHERE userId = :userId AND deletedAt IS NULL " +
            "AND occurredAt >= :fromInclusive AND occurredAt < :toExclusive " +
            "ORDER BY occurredAt DESC",
    )
    fun observeRange(
        userId: String,
        fromInclusive: Long,
        toExclusive: Long,
    ): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions WHERE userId = :userId AND deletedAt IS NULL " +
            "ORDER BY occurredAt DESC LIMIT :limit",
    )
    fun observeRecent(userId: String, limit: Int): Flow<List<TransactionEntity>>

    /**
     * Parameterized ledger search. Every criterion is optional and composes
     * with AND: [type] equals, [excludeType] differs, [categoryId] equals,
     * half-open occurredAt bounds, and a case-insensitive LIKE over [noteQuery]
     * (SQLite LIKE folds ASCII case). Deleted rows never match.
     */
    @Query(
        "SELECT * FROM transactions WHERE userId = :userId AND deletedAt IS NULL " +
            "AND (:type IS NULL OR type = :type) " +
            "AND (:excludeType IS NULL OR type != :excludeType) " +
            "AND (:categoryId IS NULL OR categoryId = :categoryId) " +
            "AND (:fromInclusive IS NULL OR occurredAt >= :fromInclusive) " +
            "AND (:toExclusive IS NULL OR occurredAt < :toExclusive) " +
            "AND (:noteQuery = '' OR note LIKE '%' || :noteQuery || '%') " +
            "ORDER BY occurredAt DESC",
    )
    fun search(
        userId: String,
        noteQuery: String,
        type: String?,
        excludeType: String?,
        categoryId: String?,
        fromInclusive: Long?,
        toExclusive: Long?,
    ): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions WHERE userId = :userId AND id = :id " +
            "AND deletedAt IS NULL",
    )
    fun observeById(userId: String, id: String): Flow<TransactionEntity?>

    @Query(
        "SELECT * FROM transactions WHERE userId = :userId AND id = :id " +
            "AND deletedAt IS NULL",
    )
    suspend fun findById(userId: String, id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE userId = :userId AND id = :id")
    suspend fun findByIdIncludingDeleted(userId: String, id: String): TransactionEntity?

    @Query(
        "UPDATE transactions SET accountId = :accountId, categoryId = :categoryId, " +
            "type = :type, amountMinor = :amountMinor, currencyCode = :currencyCode, " +
            "occurredAt = :occurredAt, note = :note, updatedAt = :updatedAt, pendingPush = 1 " +
            "WHERE userId = :userId AND id = :id AND deletedAt IS NULL",
    )
    suspend fun update(
        userId: String,
        id: String,
        accountId: String,
        categoryId: String?,
        type: String,
        amountMinor: Long,
        currencyCode: String,
        occurredAt: Long,
        note: String?,
        updatedAt: Long,
    ): Int

    @Query(
        "UPDATE transactions SET deletedAt = :deletedAt, updatedAt = :deletedAt, pendingPush = 1 " +
            "WHERE userId = :userId AND id = :id AND deletedAt IS NULL",
    )
    suspend fun softDelete(userId: String, id: String, deletedAt: Long): Int

    @Query(
        "UPDATE transactions SET deletedAt = NULL, updatedAt = :updatedAt, pendingPush = 1 " +
            "WHERE userId = :userId AND id = :id AND deletedAt IS NOT NULL",
    )
    suspend fun restore(userId: String, id: String, updatedAt: Long): Int

    @Query(
        "SELECT COALESCE(SUM(amountMinor), 0) FROM transactions " +
            "WHERE userId = :userId AND type = :type AND deletedAt IS NULL " +
            "AND occurredAt >= :fromInclusive AND occurredAt < :toExclusive",
    )
    fun observeTotal(userId: String, type: String, fromInclusive: Long, toExclusive: Long): Flow<Long>

    @Query("DELETE FROM transactions WHERE userId = :userId")
    suspend fun deleteByUser(userId: String)
}
