package com.genspark.androidbuilder.core.util

/**
 * A discriminated union that carries either a successful [T] or an [AppError].
 * Higher layers reduce this to a sealed `UiState` (Loading / Error / Success).
 */
sealed interface AppResult<out T> {
    data class Ok<T>(val value: T) : AppResult<T>
    data class Err(val error: AppError) : AppResult<Nothing>
}

sealed class AppError(open val message: String) {
    data class Network(override val message: String) : AppError(message)
    data class Http(val code: Int, override val message: String) : AppError(message)
    data class Unauthorized(override val message: String = "Sign-in required") : AppError(message)
    data class RateLimited(override val message: String = "GitHub rate limit reached") : AppError(message)
    data class Unknown(override val message: String) : AppError(message)
}

inline fun <T> safeCall(block: () -> T): AppResult<T> = try {
    AppResult.Ok(block())
} catch (e: java.io.IOException) {
    AppResult.Err(AppError.Network(e.localizedMessage ?: "Network error"))
} catch (e: retrofit2.HttpException) {
    val code = e.code()
    val parsed = when (code) {
        401 -> AppError.Unauthorized()
        403 -> AppError.RateLimited()
        else -> AppError.Http(code, e.message ?: "Request failed")
    }
    AppResult.Err(parsed)
} catch (e: Throwable) {
    AppResult.Err(AppError.Unknown(e.localizedMessage ?: "Unknown error"))
}
