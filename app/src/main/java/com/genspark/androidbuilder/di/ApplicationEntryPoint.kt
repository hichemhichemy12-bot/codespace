package com.genspark.androidbuilder.di

import android.content.Context
import com.genspark.androidbuilder.core.network.ProgressBus
import com.genspark.androidbuilder.core.storage.SecureTokenStorage
import com.genspark.androidbuilder.data.auth.GitHubDeviceAuthManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Lets Compose / Activity call sites reach application-scoped singletons
 * without needing @Inject constructors themselves.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ApplicationEntryPoint {
    fun tokenStorage(): SecureTokenStorage
    fun progressBus(): ProgressBus
    fun deviceAuthManager(): GitHubDeviceAuthManager

    companion object {
        fun from(context: Context): ApplicationEntryPoint =
            EntryPointAccessors.fromApplication(context.applicationContext, ApplicationEntryPoint::class.java)
    }
}
