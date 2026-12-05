package com.cashman.app.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cashman.core.data.sync.SyncScheduler
import com.cashman.core.designsystem.state.UiState
import com.cashman.core.domain.repository.AuthRepository
import com.cashman.core.model.Outcome
import com.cashman.core.model.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val syncScheduler: SyncScheduler,
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val session: StateFlow<UiState<UserProfile>> = retryTrigger
        .flatMapLatest {
            authRepository.observeSession().map<Outcome<UserProfile?>, UiState<UserProfile>> { outcome ->
                when (outcome) {
                    is Outcome.Success -> outcome.value
                        ?.let { UiState.Content(it) }
                        ?: UiState.Empty

                    is Outcome.Failure -> UiState.Error(outcome.error)
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UiState.Loading,
        )

    init {
        // The app syncs once at cold start with whatever token exists; a later
        // sign-in must pull the account's ledger without waiting for a restart.
        viewModelScope.launch {
            var previous: UiState<UserProfile> = UiState.Loading
            session.collect { state ->
                if (state is UiState.Content) {
                    val previousId = (previous as? UiState.Content)?.data?.id
                    val sessionChanged = previous is UiState.Empty ||
                        (previousId != null && previousId != state.data.id)
                    if (sessionChanged) syncScheduler.syncNow()
                }
                previous = state
            }
        }
    }

    fun retry() {
        retryTrigger.update { it + 1 }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }
}
