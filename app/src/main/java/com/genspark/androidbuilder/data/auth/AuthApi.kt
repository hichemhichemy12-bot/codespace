package com.genspark.androidbuilder.data.auth

import retrofit2.http.GET

interface AuthApi {
    /**
     * Returns the authenticated user. Used both at sign-in and to validate a
     * stored token on app launch.
     */
    @GET("user")
    suspend fun me(): CurrentUserDto
}
