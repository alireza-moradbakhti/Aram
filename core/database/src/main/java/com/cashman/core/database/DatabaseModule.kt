package com.cashman.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CashmanDatabase =
        Room.databaseBuilder(context, CashmanDatabase::class.java, CashmanDatabase.NAME)
            .addMigrations(*CashmanDatabase.MIGRATIONS)
            .build()

    @Provides
    fun provideUserDao(database: CashmanDatabase) = database.userDao()

    @Provides
    fun provideAccountDao(database: CashmanDatabase) = database.accountDao()

    @Provides
    fun provideCategoryDao(database: CashmanDatabase) = database.categoryDao()

    @Provides
    fun provideTransactionDao(database: CashmanDatabase) = database.transactionDao()

    @Provides
    fun provideBudgetDao(database: CashmanDatabase) = database.budgetDao()

    @Provides
    fun provideSavingsGoalDao(database: CashmanDatabase) = database.savingsGoalDao()

    @Provides
    fun provideRecurringRuleDao(database: CashmanDatabase) = database.recurringRuleDao()

    @Provides
    fun provideSyncOutboxDao(database: CashmanDatabase) = database.syncOutboxDao()

    @Provides
    fun provideLedgerWriteDao(database: CashmanDatabase) = database.ledgerWriteDao()
}
