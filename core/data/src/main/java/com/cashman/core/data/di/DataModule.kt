package com.cashman.core.data.di

import com.cashman.core.data.http.SessionTokenProvider
import com.cashman.core.data.outbox.OutboxSyncImpl
import com.cashman.core.data.outbox.WorkManagerOutboxTrigger
import com.cashman.core.data.repository.AccountBalanceRepositoryImpl
import com.cashman.core.data.repository.AuthRepositoryImpl
import com.cashman.core.data.repository.BudgetRepositoryImpl
import com.cashman.core.data.repository.GoalRepositoryImpl
import com.cashman.core.data.repository.LedgerSyncRepositoryImpl
import com.cashman.core.data.repository.TransactionRepositoryImpl
import com.cashman.core.data.sync.SyncScheduler
import com.cashman.core.data.sync.WorkManagerSyncScheduler
import com.cashman.core.datastore.SessionDataStore
import com.cashman.core.datastore.SessionStore
import com.cashman.core.datastore.SyncMetadataDataStore
import com.cashman.core.datastore.SyncMetadataStore
import com.cashman.core.domain.repository.AccountBalanceRepository
import com.cashman.core.domain.repository.AuthRepository
import com.cashman.core.domain.repository.BudgetRepository
import com.cashman.core.domain.repository.GoalRepository
import com.cashman.core.domain.repository.LedgerDirectory
import com.cashman.core.domain.repository.LedgerLookup
import com.cashman.core.domain.repository.LedgerSync
import com.cashman.core.domain.repository.OutboxSync
import com.cashman.core.domain.repository.OutboxTrigger
import com.cashman.core.domain.repository.TransactionRepository
import com.cashman.core.network.http.TokenProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(implementation: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSessionStore(implementation: SessionDataStore): SessionStore

    @Binds
    @Singleton
    abstract fun bindSyncMetadataStore(implementation: SyncMetadataDataStore): SyncMetadataStore

    @Binds
    @Singleton
    abstract fun bindLedgerSync(implementation: LedgerSyncRepositoryImpl): LedgerSync

    @Binds
    @Singleton
    abstract fun bindSyncScheduler(implementation: WorkManagerSyncScheduler): SyncScheduler

    @Binds
    @Singleton
    abstract fun bindOutboxSync(implementation: OutboxSyncImpl): OutboxSync

    @Binds
    abstract fun bindOutboxTrigger(implementation: WorkManagerOutboxTrigger): OutboxTrigger

    @Binds
    @Singleton
    abstract fun bindTokenProvider(implementation: SessionTokenProvider): TokenProvider

    @Binds
    @Singleton
    abstract fun bindTransactionRepository(implementation: TransactionRepositoryImpl): TransactionRepository

    @Binds
    @Singleton
    abstract fun bindBudgetRepository(implementation: BudgetRepositoryImpl): BudgetRepository

    @Binds
    @Singleton
    abstract fun bindGoalRepository(implementation: GoalRepositoryImpl): GoalRepository

    @Binds
    @Singleton
    abstract fun bindAccountBalanceRepository(
        implementation: AccountBalanceRepositoryImpl,
    ): AccountBalanceRepository

    @Binds
    @Singleton
    abstract fun bindLedgerLookup(implementation: TransactionRepositoryImpl): LedgerLookup

    @Binds
    @Singleton
    abstract fun bindLedgerDirectory(implementation: TransactionRepositoryImpl): LedgerDirectory
}
