package com.cashman.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cashman.core.database.entity.GoalContributionEntity
import com.cashman.core.database.entity.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow

/** Contributed total per goal, for list screens. */
data class GoalContributionTotal(
    val goalId: String,
    val totalMinor: Long,
)

@Dao
interface SavingsGoalDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: SavingsGoalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContribution(contribution: GoalContributionEntity)

    @Query(
        "SELECT * FROM savings_goals WHERE userId = :userId AND deletedAt IS NULL " +
            "AND status != 'ARCHIVED' ORDER BY createdAt ASC",
    )
    fun observeActiveGoals(userId: String): Flow<List<SavingsGoalEntity>>

    @Query(
        "SELECT * FROM savings_goals WHERE userId = :userId AND deletedAt IS NULL " +
            "ORDER BY createdAt ASC",
    )
    fun observeAllGoals(userId: String): Flow<List<SavingsGoalEntity>>

    @Query(
        "SELECT * FROM savings_goals WHERE userId = :userId AND id = :id " +
            "AND deletedAt IS NULL",
    )
    fun observeGoal(userId: String, id: String): Flow<SavingsGoalEntity?>

    @Query("SELECT * FROM savings_goals WHERE userId = :userId AND id = :id AND deletedAt IS NULL")
    suspend fun findGoal(userId: String, id: String): SavingsGoalEntity?

    @Query(
        "UPDATE savings_goals SET status = :status, updatedAt = :updatedAt " +
            "WHERE userId = :userId AND id = :id AND deletedAt IS NULL",
    )
    suspend fun updateStatus(userId: String, id: String, status: String, updatedAt: Long): Int

    @Query(
        "UPDATE savings_goals SET status = 'ARCHIVED', updatedAt = :updatedAt " +
            "WHERE userId = :userId AND id = :id AND deletedAt IS NULL",
    )
    suspend fun archive(userId: String, id: String, updatedAt: Long): Int

    @Query(
        "SELECT * FROM goal_contributions WHERE userId = :userId AND goalId = :goalId " +
            "AND deletedAt IS NULL ORDER BY contributedAt DESC, createdAt DESC",
    )
    fun observeContributions(userId: String, goalId: String): Flow<List<GoalContributionEntity>>

    @Query(
        "SELECT COALESCE(SUM(amountMinor), 0) FROM goal_contributions " +
            "WHERE userId = :userId AND goalId = :goalId AND deletedAt IS NULL",
    )
    fun observeContributedTotalForGoal(userId: String, goalId: String): Flow<Long>

    @Query(
        "SELECT COALESCE(SUM(amountMinor), 0) FROM goal_contributions " +
            "WHERE userId = :userId AND goalId = :goalId AND deletedAt IS NULL",
    )
    suspend fun contributedTotal(userId: String, goalId: String): Long

    @Query(
        "SELECT goalId, SUM(amountMinor) AS totalMinor FROM goal_contributions " +
            "WHERE userId = :userId AND deletedAt IS NULL GROUP BY goalId",
    )
    fun observeTotals(userId: String): Flow<List<GoalContributionTotal>>

    @Query("SELECT * FROM goal_contributions WHERE userId = :userId AND id = :id")
    suspend fun findContribution(userId: String, id: String): GoalContributionEntity?

    @Query(
        "UPDATE goal_contributions SET deletedAt = :deletedAt, updatedAt = :deletedAt " +
            "WHERE userId = :userId AND id = :id AND deletedAt IS NULL",
    )
    suspend fun softDeleteContribution(userId: String, id: String, deletedAt: Long): Int

    @Query("DELETE FROM savings_goals WHERE userId = :userId")
    suspend fun deleteGoalsByUser(userId: String)

    @Query("DELETE FROM goal_contributions WHERE userId = :userId")
    suspend fun deleteContributionsByUser(userId: String)
}
