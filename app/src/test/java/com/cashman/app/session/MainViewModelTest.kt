package com.cashman.app.session

import com.cashman.core.data.sync.SyncScheduler
import com.cashman.core.designsystem.state.UiState
import com.cashman.core.domain.repository.AuthRepository
import com.cashman.core.model.AppError
import com.cashman.core.model.CalendarSystem
import com.cashman.core.model.Outcome
import com.cashman.core.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `starts loading then becomes empty when logged out`() = runTest(dispatcher) {
        val viewModel = MainViewModel(FakeAuthRepository(Outcome.Success(null)), FakeSyncScheduler())

        assertEquals(UiState.Loading, viewModel.session.value)

        advanceUntilIdle()

        assertEquals(UiState.Empty, viewModel.session.value)
    }

    @Test
    fun `session with a profile becomes content`() = runTest(dispatcher) {
        val viewModel = MainViewModel(FakeAuthRepository(Outcome.Success(profile)), FakeSyncScheduler())

        advanceUntilIdle()

        assertEquals(UiState.Content(profile), viewModel.session.value)
    }

    @Test
    fun `repository failure becomes an error state`() = runTest(dispatcher) {
        val error = AppError.Server(requestId = "req-1")
        val viewModel = MainViewModel(FakeAuthRepository(Outcome.Failure(error)), FakeSyncScheduler())

        advanceUntilIdle()

        assertEquals(UiState.Error(error), viewModel.session.value)
    }

    @Test
    fun `retry re-subscribes and recovers from a failure`() = runTest(dispatcher) {
        val repository = FakeAuthRepository(Outcome.Failure(AppError.Storage()))
        val viewModel = MainViewModel(repository, FakeSyncScheduler())

        advanceUntilIdle()
        assertTrue(viewModel.session.value is UiState.Error)

        repository.session.value = Outcome.Success(profile)
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(UiState.Content(profile), viewModel.session.value)
        assertEquals(2, repository.subscriptions)
    }

    @Test
    fun `signing in after a guest session pulls the ledger`() = runTest(dispatcher) {
        val repository = FakeAuthRepository(Outcome.Success(null))
        val scheduler = FakeSyncScheduler()
        val viewModel = MainViewModel(repository, scheduler)

        advanceUntilIdle()
        assertEquals(UiState.Empty, viewModel.session.value)
        assertEquals(0, scheduler.syncNowCalls)

        repository.session.value = Outcome.Success(profile)
        advanceUntilIdle()

        assertEquals(UiState.Content(profile), viewModel.session.value)
        assertEquals(1, scheduler.syncNowCalls)
    }

    @Test
    fun `a restored session at cold start does not double sync`() = runTest(dispatcher) {
        val scheduler = FakeSyncScheduler()
        MainViewModel(FakeAuthRepository(Outcome.Success(profile)), scheduler)

        advanceUntilIdle()

        assertEquals(0, scheduler.syncNowCalls)
    }

    private class FakeSyncScheduler : SyncScheduler {

        var syncNowCalls = 0

        override fun schedulePeriodic() = Unit

        override fun syncNow() {
            syncNowCalls++
        }
    }

    private class FakeAuthRepository(
        initial: Outcome<UserProfile?>,
    ) : AuthRepository {

        val session = MutableStateFlow(initial)
        var subscriptions = 0

        override fun observeSession(): Flow<Outcome<UserProfile?>> {
            subscriptions++
            return session
        }

        override suspend fun createLocalProfile(displayName: String): Outcome<UserProfile> =
            Outcome.Failure(AppError.Unknown())

        override suspend fun register(
            displayName: String,
            email: String,
            password: String,
        ): Outcome<UserProfile> = Outcome.Failure(AppError.Unknown())

        override suspend fun signIn(email: String, password: String): Outcome<UserProfile> =
            Outcome.Failure(AppError.Unknown())

        override suspend fun updateProfile(displayName: String): Outcome<UserProfile> =
            Outcome.Failure(AppError.Unknown())

        override suspend fun signOut(): Outcome<Unit> = Outcome.Success(Unit)
    }

    private companion object {
        val profile = UserProfile(
            id = "user-1",
            displayName = "Cash-man",
            defaultCurrency = "IRR",
            calendarSystem = CalendarSystem.GREGORIAN,
            createdAt = 1L,
        )
    }
}
