package com.genspark.androidbuilder.ui.editor

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genspark.androidbuilder.core.util.AppResult
import com.genspark.androidbuilder.core.util.safeCall
import com.genspark.androidbuilder.data.repo.GitHubRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class EditorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: GitHubRepository,
    private val handle: SavedStateHandle,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val content: String = "",
        val sha: String? = null,
        val progress: Float = 0f,
        val inProgress: Boolean = false,
        val error: String? = null,
        val message: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun load(owner: String, repoName: String, ref: String, path: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val res = safeCall { repo.listContents(owner, repoName, path, ref) }
            when (res) {
                is AppResult.Ok -> {
                    val entry = res.value.firstOrNull()
                    val bytes = entry?.downloadUrl?.let { url ->
                        safeCall { repo.downloadFile(url) }
                    }
                    when (bytes) {
                        is AppResult.Ok -> _state.update {
                            it.copy(loading = false, content = String(bytes.value), sha = entry?.sha)
                        }
                        is AppResult.Err -> _state.update { it.copy(loading = false, content = "") }
                        null -> _state.update { it.copy(loading = false, error = "Empty file") }
                    }
                }
                is AppResult.Err -> _state.update { it.copy(loading = false, error = res.error.message) }
            }
        }
    }

    fun commit(owner: String, repoName: String, ref: String, path: String, message: String) {
        viewModelScope.launch {
            _state.update { it.copy(inProgress = true, error = null) }
            val res = withContext(Dispatchers.IO) {
                val content = _state.value.content
                safeCall { repo.updateTextFile(owner, repoName, path, content, _state.value.sha ?: "", message, ref) }
            }
            when (res) {
                is AppResult.Ok -> _state.update { it.copy(inProgress = false, message = "Committed.") }
                is AppResult.Err -> _state.update { it.copy(inProgress = false, error = res.error.message) }
            }
        }
    }

    fun onContentChange(value: String) {
        _state.update { it.copy(content = value) }
    }

    /** Upload a local file from disk (selected via SAF or attached via another path). */
    fun uploadLocalFile(owner: String, repoName: String, ref: String, path: String, file: File, message: String) {
        viewModelScope.launch {
            _state.update { it.copy(inProgress = true, progress = 0f, error = null) }
            val bytes = withContext(Dispatchers.IO) { file.readBytes() }
            val result = withContext(Dispatchers.IO) {
                safeCall { repo.uploadFile(owner, repoName, path, bytes, message, ref) }
            }
            when (result) {
                is AppResult.Ok -> _state.update { it.copy(inProgress = false, progress = 1f, message = "Uploaded.") }
                is AppResult.Err -> _state.update { it.copy(inProgress = false, error = result.error.message) }
            }
        }
    }

    fun consumeError() = _state.update { it.copy(error = null) }
    fun consumeMessage() = _state.update { it.copy(message = null) }
}
