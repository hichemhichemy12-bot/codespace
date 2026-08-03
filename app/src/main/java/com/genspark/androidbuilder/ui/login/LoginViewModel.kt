package com.genspark.androidbuilder.ui.login

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genspark.androidbuilder.core.storage.SecureTokenStorage
import com.genspark.androidbuilder.data.auth.GitHubDeviceAuthManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authManager: GitHubDeviceAuthManager,
    private val tokenStorage: SecureTokenStorage,
) : ViewModel() {

    data class UiState(
        val busy: Boolean = false,
        val userCode: String? = null,
        val verifyUrl: String? = null,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun beginDeviceFlow() {
        viewModelScope.launch {
            try {
                _state.update { it.copy(busy = true, error = null) }
                val code = authManager.requestDeviceCode(
                    scopes = listOf("repo", "codespace", "user", "workflow")
                )
                _state.update {
                    it.copy(busy = true, userCode = code.userCode, verifyUrl = code.verificationUri)
                }
                poll(code)
            } catch (t: Throwable) {
                Timber.e(t, "Device flow failed")
                _state.update { it.copy(busy = false, error = t.localizedMessage ?: "Sign-in failed") }
            }
        }
    }

    private suspend fun poll(code: GitHubDeviceAuthManager.DeviceCode) {
        val maxAttempts = code.expiresIn / code.interval
        repeat(maxAttempts.coerceAtLeast(1)) {
            delay(code.interval * 1000L)
            try {
                when (val r = authManager.pollForToken(code.deviceCode)) {
                    is GitHubDeviceAuthManager.PollResult.Success -> {
                        tokenStorage.saveAccessToken(r.accessToken)
                        _state.update { it.copy(busy = false, userCode = null, verifyUrl = null) }
                        return
                    }
                    is GitHubDeviceAuthManager.PollResult.Pending -> Unit
                    is GitHubDeviceAuthManager.PollResult.Failure -> {
                        _state.update { it.copy(error = "User denied authorization.") }
                        return
                    }
                }
            } catch (t: Throwable) {
                Timber.w(t, "Poll failed (will retry)")
            }
        }
        _state.update { it.copy(busy = false, error = "Device code expired. Try again.") }
    }

    fun signOut() {
        viewModelScope.launch { tokenStorage.clear() }
    }
}
