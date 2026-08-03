package com.genspark.androidbuilder.data.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.genspark.androidbuilder.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Implements the GitHub OAuth Device Flow.
 *
 * Native apps cannot safely embed a client secret. The Device Flow is the
 * GitHub-recommended mechanism for getting a token from a CLI/headless user
 * agent: the app asks GitHub for a short user code, the user visits
 * https://github.com/login/device and types the code, then the app polls GitHub
 * until the user completes the prompt.
 *
 * Reference: https://docs.github.com/en/apps/oauth-apps/building-oauth-apps/authorizing-oauth-apps#device-flow
 */
class GitHubDeviceAuthManager(
    private val context: Context,
    private val json: Json,
    private val httpClient: OkHttpClient,
) {

    data class DeviceCode(
        val deviceCode: String,
        val userCode: String,
        val verificationUri: String,
        val expiresIn: Int,
        val interval: Int,
    )

    sealed interface PollResult {
        data class Success(val accessToken: String) : PollResult
        data object Pending : PollResult
        data class Failure(val error: String) : PollResult
    }

    /** Requests a fresh device + user code from GitHub. */
    suspend fun requestDeviceCode(scopes: List<String>): DeviceCode = withContext(Dispatchers.IO) {
        val body = JsonObject(
            mapOf(
                "client_id" to JsonPrimitive(BuildConfig.GITHUB_OAUTH_CLIENT_ID),
                "scope" to JsonPrimitive(scopes.joinToString(" ")),
            )
        ).toString().toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("${BuildConfig.GITHUB_DEVICES_URL}/login/device/code")
            .post(body)
            .header("Accept", "application/json")
            .build()
        val response = httpClient.newCall(request).execute()
        response.use { r ->
            val text = r.body?.string().orEmpty()
            val obj: JsonObject = json.parseToJsonElement(text).jsonObject
            DeviceCode(
                deviceCode = obj["device_code"]!!.jsonPrimitive.content,
                userCode = obj["user_code"]!!.jsonPrimitive.content,
                verificationUri = obj["verification_uri"]!!.jsonPrimitive.content,
                expiresIn = obj["expires_in"]!!.jsonPrimitive.content.toInt(),
                interval = obj["interval"]!!.jsonPrimitive.content.toInt(),
            )
        }
    }

    /** Builds a browser intent pointing at the verification URI. */
    fun openVerificationPage(code: DeviceCode): Intent {
        val uri = if (BuildConfig.GITHUB_DEVICE_VERIFY_URL.isNotBlank()) {
            Uri.parse("${BuildConfig.GITHUB_DEVICE_VERIFY_URL}").buildUpon().also { b ->
                // GitHub will display the user_code the device handed us.
            }.build()
        } else {
            Uri.parse(code.verificationUri)
        }
        return Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Polls GitHub for the user completing the device prompt. */
    suspend fun pollForToken(deviceCode: String): PollResult = withContext(Dispatchers.IO) {
        val body = JsonObject(
            mapOf(
                "client_id" to JsonPrimitive(BuildConfig.GITHUB_OAUTH_CLIENT_ID),
                "device_code" to JsonPrimitive(deviceCode),
                "grant_type" to JsonPrimitive("urn:ietf:params:oauth:grant-type:device_code"),
            )
        ).toString().toRequestBody("application/json".toMediaType())

        val request = Request.Builder()
            .url("${BuildConfig.GITHUB_DEVICES_URL}/login/oauth/access_token")
            .post(body)
            .header("Accept", "application/json")
            .build()

        httpClient.newCall(request).execute().use { r ->
            val text = r.body?.string().orEmpty()
            parseTokenResult(text)
        }
    }

    private fun parseTokenResult(text: String): PollResult {
        val element: JsonElement = json.parseToJsonElement(text)
        val obj = element as? JsonObject ?: return PollResult.Failure("Unexpected payload")
        val error = obj["error"]?.jsonPrimitive?.contentOrNull
        if (error == "authorization_pending") return PollResult.Pending
        if (error != null) return PollResult.Failure(error)
        val token = obj["access_token"]?.jsonPrimitive?.contentOrNull
            ?: return PollResult.Failure("Missing access_token")
        return PollResult.Success(token)
    }

    private val JsonElement.jsonObject: JsonObject get() = this as JsonObject
}
