package com.aram.feature.budgets.presentation

import androidx.lifecycle.SavedStateHandle
import com.aram.core.designsystem.state.SubmitState
import com.aram.core.domain.budget.BudgetDraft
import com.aram.core.domain.budget.BudgetProgress
import com.aram.core.domain.repository.BudgetRepository
import com.aram.core.domain.repository.LedgerDirectory
import com.aram.core.model.Account
import com.aram.core.model.AppError
import com.aram.core.model.Budget
import com.aram.core.model.Category
import com.aram.core.model.CategoryKind
import com.aram.core.model.Outcome
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BudgetEditorViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val november = YearMonth.of(2026, 11)
    private val periodStart = november.atDay(1).toEpochDay()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `create prefills the first category and its existing limit`() = runTest(dispatcher) {
        val repository = FakeBudgetRepository(
            progress = listOf(
                progress("groceries", "Groceries", limit = 6_000_000, spent = 4_120_000),
                progress("dining", "Dining out", limit = 2_000_000, spent = 1_760_000),
            ),
        )
        val viewModel = viewModel(repository)

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isEditing)
        assertTrue(state.optionsLoaded)
        assertEquals(listOf("groceries", "dining"), state.categories.map { it.id })
        assertEquals("groceries", state.selectedCategoryId)
        assertEquals("6000000", state.amountInput)
        assertEquals(6_000_000L, state.existingLimitMinor)
    }

    @Test
    fun `picking a budgeted category loads its limit and saving updates the same month`() =
        runTest(dispatcher) {
            val repository = FakeBudgetRepository(
                progress = listOf(
                    progress("groceries", "Groceries", limit = 6_000_000, spent = 4_120_000),
                    progress("dining", "Dining out", limit = 2_000_000, spent = 1_760_000),
                ),
            )
            val viewModel = viewModel(repository)
            advanceUntilIdle()

            viewModel.onCategorySelected("dining")
            assertEquals("2000000", viewModel.uiState.value.amountInput)

            viewModel.onAmountChange("2500000")
            viewModel.onSave()
            advanceUntilIdle()

            assertEquals(
                listOf(BudgetDraft("dining", november, 2_500_000, "IRR")),
                repository.upserts,
            )
            assertTrue(viewModel.uiState.value.saved)
        }

    @Test
    fun `unbudgeted category clears the field and a zero limit is rejected`() = runTest(dispatcher) {
        val repository = FakeBudgetRepository(
            progress = listOf(progress("groceries", "Groceries", limit = 6_000_000, spent = 0)),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onCategorySelected("dining")
        assertEquals("", viewModel.uiState.value.amountInput)
        assertNull(viewModel.uiState.value.existingLimitMinor)

        viewModel.onAmountChange("0")
        viewModel.onSave()
        advanceUntilIdle()

        assertEquals(BudgetAmountError.Zero, viewModel.uiState.value.amountError)
        assertTrue(repository.upserts.isEmpty())
        assertFalse(viewModel.uiState.value.saved)
    }

    @Test
    fun `threshold preview only appears at eighty percent and above`() = runTest(dispatcher) {
        val repository = FakeBudgetRepository(
            progress = listOf(progress("groceries", "Groceries", limit = 6_000_000, spent = 4_120_000)),
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("6000000")
        assertNull(viewModel.uiState.value.threshold)

        viewModel.onAmountChange("5000000")
        val near = viewModel.uiState.value.threshold
        assertEquals(BudgetThresholdState.NEAR_LIMIT, near?.state)
        assertEquals(82, near?.percent)

        viewModel.onAmountChange("4000000")
        val over = viewModel.uiState.value.threshold
        assertEquals(BudgetThresholdState.OVER, over?.state)
        assertEquals(103, over?.percent)
    }

    @Test
    fun `editing prefills the stored budget and delete removes it`() = runTest(dispatcher) {
        val repository = FakeBudgetRepository(
            progress = listOf(
                progress("groceries", "Groceries", limit = 6_000_000, spent = 4_120_000),
                progress("dining", "Dining out", limit = 2_000_000, spent = 1_760_000, id = "b2"),
            ),
        )
        val viewModel = viewModel(repository, budgetId = "b2")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertEquals("dining", state.selectedCategoryId)
        assertEquals("2000000", state.amountInput)
        assertEquals(2_000_000L, state.editingLimitMinor)
        assertEquals(BudgetThresholdState.NEAR_LIMIT, state.threshold?.state)

        viewModel.onCategorySelected("groceries")
        assertEquals("dining", viewModel.uiState.value.selectedCategoryId)

        viewModel.onDelete()
        advanceUntilIdle()

        assertEquals(listOf("b2"), repository.deletes)
        assertTrue(viewModel.uiState.value.deleted)
    }

    @Test
    fun `save failure stays on the form`() = runTest(dispatcher) {
        val repository = FakeBudgetRepository(
            progress = listOf(progress("groceries", "Groceries", limit = 6_000_000, spent = 0)),
            failWrites = true,
        )
        val viewModel = viewModel(repository)
        advanceUntilIdle()

        viewModel.onAmountChange("3000000")
        viewModel.onSave()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.submitState is SubmitState.Failed)
        assertFalse(viewModel.uiState.value.saved)
    }

    private fun viewModel(
        repository: FakeBudgetRepository,
        budgetId: String? = null,
    ): BudgetEditorViewModel {
        val args = buildMap {
            put(BUDGET_MONTH_ARG, november.toString())
            if (budgetId != null) put(BUDGET_ID_ARG, budgetId)
        }
        return BudgetEditorViewModel(
            repository = repository,
            directory = FakeDirectory(
                listOf(
                    category("groceries", "Groceries", "groceries"),
                    category("dining", "Dining out", "food"),
                    category("salary", "Salary", "salary", CategoryKind.INCOME),
                    category("old", "Old", "wallet", archived = true),
                ),
            ),
            savedStateHandle = SavedStateHandle(args),
        )
    }

    private fun progress(
        categoryId: String,
        name: String,
        limit: Long,
        spent: Long,
        id: String = "budget-$categoryId",
    ) = BudgetProgress(
        budget = Budget(
            id = id,
            categoryId = categoryId,
            periodStartEpochDay = periodStart,
            limitMinor = limit,
            currencyCode = "IRR",
        ),
        category = category(categoryId, name, categoryId),
        spentMinor = spent,
    )

    private fun category(
        id: String,
        name: String,
        iconKey: String,
        kind: CategoryKind = CategoryKind.EXPENSE,
        archived: Boolean = false,
    ) = Category(
        id = id,
        name = name,
        kind = kind,
        parentId = null,
        colorArgb = 0,
        iconKey = iconKey,
        archived = archived,
    )

    private class FakeDirectory(private val categories: List<Category>) : LedgerDirectory {
        override fun observeAccounts(): Flow<List<Account>> = flowOf(emptyList())

        override fun observeCategories(): Flow<List<Category>> = flowOf(categories)
    }

    private class FakeBudgetRepository(
        progress: List<BudgetProgress>,
        private val failWrites: Boolean = false,
    ) : BudgetRepository {
        val progressRows = MutableStateFlow(progress)
        val upserts = mutableListOf<BudgetDraft>()
        val deletes = mutableListOf<String>()

        override fun observeProgress(month: YearMonth): Flow<List<BudgetProgress>> = progressRows

        override suspend fun upsert(draft: BudgetDraft): Outcome<Budget> {
            if (failWrites) return Outcome.Failure(AppError.Offline)
            upserts += draft
            return Outcome.Success(
                Budget(
                    id = "budget-${draft.categoryId}",
                    categoryId = draft.categoryId,
                    periodStartEpochDay = draft.month.atDay(1).toEpochDay(),
                    limitMinor = draft.limitMinor,
                    currencyCode = draft.currencyCode,
                ),
            )
        }

        override suspend fun delete(id: String): Outcome<Unit> {
            if (failWrites) return Outcome.Failure(AppError.Offline)
            deletes += id
            return Outcome.Success(Unit)
        }
    }
}
