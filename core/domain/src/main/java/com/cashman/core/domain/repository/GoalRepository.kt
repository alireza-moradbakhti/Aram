package com.cashman.core.domain.repository

import com.cashman.core.domain.goal.ContributionDraft
import com.cashman.core.domain.goal.GoalDraft
import com.cashman.core.domain.goal.GoalProgress
import com.cashman.core.model.GoalContribution
import com.cashman.core.model.Outcome
import com.cashman.core.model.SavingsGoal
import kotlinx.coroutines.flow.Flow

/**
 * Goals and the money added toward them. Progress is derived from live
 * contributions, archived goals stay stored but disappear from active lists,
 * and every read/write is scoped to the signed-in user.
 */
interface GoalRepository {

    /** Active goals (archived excluded) with their contributed totals. */
    fun observeGoals(includeArchived: Boolean = false): Flow<List<GoalProgress>>

    fun observeGoal(id: String): Flow<GoalProgress?>

    /** Newest first. Empty when the goal belongs to another user. */
    fun observeContributions(goalId: String): Flow<List<GoalContribution>>

    suspend fun create(draft: GoalDraft): Outcome<SavingsGoal>

    /** Edits name/target/deadline/appearance; the currency cannot change. */
    suspend fun update(id: String, draft: GoalDraft): Outcome<SavingsGoal>

    suspend fun archive(id: String): Outcome<Unit>

    suspend fun addContribution(goalId: String, draft: ContributionDraft): Outcome<GoalContribution>

    /** Soft-deletes the deposit; progress drops accordingly. */
    suspend fun deleteContribution(id: String): Outcome<Unit>
}
