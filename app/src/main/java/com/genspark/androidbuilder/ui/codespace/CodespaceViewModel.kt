package com.genspark.androidbuilder.ui.codespace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genspark.androidbuilder.core.util.AppResult
import com.genspark.androidbuilder.core.util.safeCall
import com.genspark.androidbuilder.domain.model.Codespace
import com.genspark.androidbuilder.domain.model.RepoEntry
import com.genspark.androidbuilder.data.repo.GitHubRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CodespaceViewModel @Inject constructor(
    private val repo: GitHubRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val entries: List<RepoEntry> = emptyList(),
        val codespaces: List<Codespace> = emptyList(),
        val openInProgress: Boolean = false,
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun load(owner: String, repo: String, ref: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val result = safeCall { repo.listContents(owner, repo, "", ref) }
            val codespaces = safeCall { repo.listCodespaces() }
            when (val r = result) {
                is AppResult.Ok -> _state.update {
                    it.copy(
                        loading = false,
                        entries = r.value,
                        codespaces = (codespaces as? AppResult.Ok)?.value ?: emptyList(),
                    )
                }
                is AppResult.Err -> _state.update { it.copy(loading = false, error = r.error.message) }
            }
        }
    }

    fun startCodespace(owner: String, repo: String, ref: String) {
        viewModelScope.launch {
            _state.update { it.copy(openInProgress = true, error = null) }
            val r = safeCall { repo.createCodespace(owner, repo, ref) }
            _state.update {
                when (r) {
                    is AppResult.Ok -> it.copy(openInProgress = false, codespaces = it.codespaces + r.value)
                    is AppResult.Err -> it.copy(openInProgress = false, error = r.error.message)
                }
            }
        }
    }

    fun stopCodespace(name: String) {
        viewModelScope.launch {
            safeCall { repo.stopCodespace(name) }
            _state.update { it.copy(codespaces = it.codespaces.filterNot { c -> c.name == name }) }
        }
    }
}
