package com.genspark.androidbuilder.ui.repos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genspark.androidbuilder.core.util.AppResult
import com.genspark.androidbuilder.core.util.safeCall
import com.genspark.androidbuilder.domain.model.GitHubRepo
import com.genspark.androidbuilder.domain.model.GitHubUser
import com.genspark.androidbuilder.data.repo.GitHubRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ReposViewModel @Inject constructor(
    private val repo: GitHubRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = false,
        val user: GitHubUser? = null,
        val repos: List<GitHubRepo> = emptyList(),
        val query: String = "",
        val error: String? = null,
    )

    private val _state = MutableStateFlow(UiState(loading = true))
    val state: StateFlow<UiState> = _state.asStateFlow()

    init { reload() }

    fun reload() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val userResult = safeCall { repo.me() }
            val reposResult = safeCall { repo.listMyRepos() }
            when {
                userResult is AppResult.Err && reposResult is AppResult.Err ->
                    _state.update { it.copy(loading = false, error = userResult.error.message) }
                else -> {
                    val user = (userResult as? AppResult.Ok)?.value ?: _state.value.user
                    val repos = (reposResult as? AppResult.Ok)?.value ?: emptyList()
                    _state.update { it.copy(loading = false, user = user, repos = repos) }
                }
            }
        }
    }

    fun setQuery(value: String) {
        _state.update { it.copy(query = value) }
    }

    fun filtered(): List<GitHubRepo> {
        val q = _state.value.query.trim().lowercase()
        if (q.isEmpty()) return _state.value.repos
        return _state.value.repos.filter { it.fullName.lowercase().contains(q) }
    }
}
