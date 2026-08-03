package com.genspark.androidbuilder.di

import android.content.Context
import com.genspark.androidbuilder.core.network.ProgressBus
import com.genspark.androidbuilder.data.auth.GitHubDeviceAuthManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import javax.inject.Singleton

/**
 * Complements the network module with the binding for the Device Auth manager,
 * which is constructed from the application's primary context.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideDeviceAuthManager(
        @ApplicationContext context: Context,
        json: Json,
        okHttpClient: OkHttpClient,
    ): GitHubDeviceAuthManager = GitHubDeviceAuthManager(context, json, okHttpClient)

    @Provides @Singleton
    fun provideProgressBus(): ProgressBus = ProgressBus()
}
