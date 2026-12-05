package com.cashman.app.di

import android.content.Context
import com.cashman.app.BuildConfig
import com.cashman.core.datastore.InMemorySessionTokenStore
import com.cashman.core.datastore.KeystoreSessionTokenStore
import com.cashman.core.datastore.SessionTokenStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SessionModule {

    /**
     * Alpha demos keep the token in memory so mock installs never touch the
     * Keystore; beta and production encrypt it at rest.
     */
    @Provides
    @Singleton
    fun provideSessionTokenStore(
        @ApplicationContext context: Context,
    ): SessionTokenStore = if (BuildConfig.BUILD_STAGE == "alpha") {
        InMemorySessionTokenStore()
    } else {
        KeystoreSessionTokenStore(context)
    }
}
