package com.genspark.androidbuilder.core.network

import com.genspark.androidbuilder.data.auth.AuthApi
import com.genspark.androidbuilder.data.codespace.CodespaceApi
import com.genspark.androidbuilder.data.repo.RepoApi
import com.genspark.androidbuilder.data.repo.RepoContentsApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Provides the GitHub REST clients.
 *
 * The Json instance is configured to ignore unknown keys (forward-compatibility)
 * and to be lenient with payloads from real GitHub responses.
 */
@Module
@InstallIn(SingletonComponent::class)
object GitHubApi {

    @Provides @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        isLenient = true
    }

    @Provides @Singleton
    fun provideOkHttpClient(
        tokenProvider: com.genspark.androidbuilder.core.storage.SecureTokenStorage,
        progressBus: ProgressBus,
    ): OkHttpClient {
        val auth = AuthInterceptor { tokenProvider.tokenStateFlow.value }
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .retryOnConnectionFailure(true)
            .addInterceptor(auth)
            .addInterceptor(ProgressInterceptor(progressBus))
            .build()
    }

    @Provides @Singleton
    fun provideRetrofit(json: Json, client: OkHttpClient): Retrofit {
        val mediaType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(com.genspark.androidbuilder.BuildConfig.GITHUB_API_BASE_URL + "/")
            .client(client)
            .addConverterFactory(json.asConverterFactory(mediaType))
            .build()
    }

    @Provides fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)
    @Provides fun provideRepoApi(retrofit: Retrofit): RepoApi = retrofit.create(RepoApi::class.java)
    @Provides fun provideContentsApi(retrofit: Retrofit): RepoContentsApi = retrofit.create(RepoContentsApi::class.java)
    @Provides fun provideCodespaceApi(retrofit: Retrofit): CodespaceApi = retrofit.create(CodespaceApi::class.java)
}
