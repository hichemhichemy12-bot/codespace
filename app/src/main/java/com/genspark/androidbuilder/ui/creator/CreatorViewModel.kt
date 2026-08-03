package com.genspark.androidbuilder.ui.creator

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.genspark.androidbuilder.core.util.AppResult
import com.genspark.androidbuilder.core.util.safeCall
import com.genspark.androidbuilder.data.repo.GitHubRepository
import com.genspark.androidbuilder.data.template.AndroidProjectBuilder
import com.genspark.androidbuilder.data.template.ProjectArchiver
import com.genspark.androidbuilder.domain.model.NewProjectSpec
import com.genspark.androidbuilder.domain.model.ProjectTemplate
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class CreatorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: GitHubRepository,
) : ViewModel() {

    data class UiState(
        val name: String = "MyApp",
        val packageName: String = "com.example.myapp",
        val template: ProjectTemplate = ProjectTemplate.COMPOSE_EMPTY,
        val description: String = "",
        val minSdk: Int = 24,
        val targetSdk: Int = 34,
        val pushToGitHub: Boolean = true,
        val createCodespace: Boolean = false,
        val busy: Boolean = false,
        val archivePath: String? = null,
        val error: String? = null,
        val done: Boolean = false,
    )

    sealed interface Event {
        data class RepoCreated(val fullName: String) : Event
        data class ArchiveReady(val path: String) : Event
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 4)
    val events: SharedFlow<Event> = _events.asSharedFlow()

    fun setName(value: String) = _state.update { it.copy(name = value.trim(), error = null) }
    fun setPackage(value: String) = _state.update { it.copy(packageName = value.trim(), error = null) }
    fun setDescription(value: String) = _state.update { it.copy(description = value) }
    fun setTemplate(value: ProjectTemplate) = _state.update { it.copy(template = value) }
    fun setMinSdk(value: Int) = _state.update { it.copy(minSdk = value.coerceIn(21, _state.value.targetSdk)) }
    fun setTargetSdk(value: Int) = _state.update { it.copy(targetSdk = value.coerceIn(_state.value.minSdk, 35)) }
    fun setPush(value: Boolean) = _state.update { it.copy(pushToGitHub = value) }
    fun setCreateCodespace(value: Boolean) = _state.update { it.copy(createCodespace = value) }

    fun create() {
        val s = _state.value
        if (s.name.isBlank()) { _state.update { it.copy(error = "Project name required") }; return }
        if (!s.packageName.matches(Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$"))) {
            _state.update { it.copy(error = "Invalid package name (e.g. com.example.app)") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            val spec = NewProjectSpec(
                name = s.name,
                packageName = s.packageName,
                template = s.template,
                description = s.description,
                minSdk = s.minSdk,
                targetSdk = s.targetSdk,
                pushToGitHub = s.pushToGitHub,
                createCodespace = s.createCodespace,
            )
            val archiveFile = buildArchive(spec)

            if (s.pushToGitHub) {
                val result = withContext(Dispatchers.IO) { safeCall { repo.createRepo(s.name, s.description, isPrivate = false) } }
                when (result) {
                    is AppResult.Ok -> {
                        pushGeneratedFilesToGitHub(result.value.fullName.substringBefore("/"), result.value.name, spec)
                        _events.emit(Event.RepoCreated(result.value.fullName))
                    }
                    is AppResult.Err -> _state.update { it.copy(busy = false, error = "Repo: ${result.error.message}") }
                }
            }

            _state.update {
                it.copy(busy = false, archivePath = archiveFile?.absolutePath, done = true)
            }
            archiveFile?.let { _events.emit(Event.ArchiveReady(it.absolutePath)) }
        }
    }

    private suspend fun buildArchive(spec: NewProjectSpec): File? = withContext(Dispatchers.IO) {
        val files = AndroidProjectBuilder.build(spec)
        var last: File? = null
        ProjectArchiver.archive(context, spec.name, files).collect { (event, file) ->
            last = file
        }
        last
    }

    private suspend fun pushGeneratedFilesToGitHub(owner: String, repo: String, spec: NewProjectSpec) {
        val files = AndroidProjectBuilder.build(spec)
        for (file in files) {
            val res = withContext(Dispatchers.IO) {
                safeCall { repo.uploadFile(owner, repo, file.path.replace('\\', '/'), file.bytes, "Initial commit via Android Builder") }
            }
            if (res is AppResult.Err) {
                _state.update { it.copy(error = "Upload failed for ${file.path}: ${res.error.message}") }
                return
            }
        }
    }
}
