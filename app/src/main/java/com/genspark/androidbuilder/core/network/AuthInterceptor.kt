package com.genspark.androidbuilder.core.network

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the `Authorization: Bearer <token>` header to every outgoing request
 * when a token is present. The token is held in memory (memory-only) and
 * retrieved fresh on each call so that rotation is picked up immediately.
 */
class AuthInterceptor(
    private val tokenProvider: () -> String?,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenProvider()
        val builder = chain.request().newBuilder()
        if (!token.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $token")
        }
        builder.header("Accept", "application/vnd.github+json")
        builder.header("X-GitHub-Api-Version", "2022-11-28")
        return chain.proceed(builder.build())
    }
}
