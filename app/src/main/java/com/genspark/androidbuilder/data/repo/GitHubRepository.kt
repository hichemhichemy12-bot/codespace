package com.genspark.androidbuilder.data.repo

import com.genspark.androidbuilder.domain.model.Codespace
import com.genspark.androidbuilder.domain.model.GitHubRepo
import com.genspark.androidbuilder.domain.model.GitHubUser
import com.genspark.androidbuilder.domain.model.RepoEntry
import com.genspark.androidbuilder.domain.model.EntryType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Domain-style façade over the raw Retrofit APIs.
 *
 * Pages through user repos, translates DTOs to domain models, and exposes
 * the data the ViewModels actually need.
 */
@Singleton
class GitHubRepository @Inject constructor(
    private val repoApi: RepoApi,
    private val contentsApi: RepoContentsApi,
    private val codespaceApi: com.genspark.androidbuilder.data.codespace.CodespaceApi,
    private val authApi: com.genspark.androidbuilder.data.auth.AuthApi,
) {

    suspend fun me(): GitHubUser {
        val dto = authApi.me()
        return GitHubUser(
            id = dto.id,
            login = dto.login,
            name = dto.name,
            email = dto.email,
            avatarUrl = dto.avatarUrl,
        )
    }

    suspend fun listMyRepos(): List<GitHubRepo> = repoApi.listMyRepos().map { it.toDomain() }

    suspend fun createRepo(
        name: String,
        description: String?,
        isPrivate: Boolean,
    ): GitHubRepo {
        val dto = repoApi.createRepo(
            CreateRepoRequest(
                name = name,
                description = description,
                isPrivate = isPrivate,
                auto_init = true,
            )
        )
        return dto.toDomain()
    }

    suspend fun listContents(
        owner: String,
        repo: String,
        path: String,
        ref: String? = null,
    ): List<RepoEntry> = contentsApi.listContents(owner, repo, path, ref).map { it.toDomain() }

    suspend fun uploadFile(
        owner: String,
        repo: String,
        path: String,
        bytes: ByteArray,
        commitMessage: String,
        branch: String? = null,
    ) {
        contentsApi.createOrUpdateFile(
            owner = owner,
            repo = repo,
            path = path,
            request = CreateFileRequest(
                message = commitMessage,
                content = com.genspark.androidbuilder.core.util.Base64.encodeBytes(bytes),
                branch = branch,
            ),
        )
    }

    suspend fun updateTextFile(
        owner: String,
        repo: String,
        path: String,
        newContent: String,
        previousSha: String,
        commitMessage: String,
        branch: String? = null,
    ) {
        contentsApi.createOrUpdateFile(
            owner = owner,
            repo = repo,
            path = path,
            request = CreateFileRequest(
                message = commitMessage,
                content = com.genspark.androidbuilder.core.util.Base64.encodeUtf8(newContent),
                branch = branch,
                sha = previousSha,
            ),
        )
    }

    suspend fun deleteFile(
        owner: String,
        repo: String,
        path: String,
        sha: String,
        message: String,
    ) {
        contentsApi.deleteFile(
            owner = owner,
            repo = repo,
            path = path,
            request = DeleteFileRequest(message = message, sha = sha, branch = null),
        )
    }

    suspend fun downloadFile(downloadUrl: String): ByteArray {
        val body = contentsApi.downloadRaw(downloadUrl)
        return body.use { it.bytes() }
    }

    suspend fun listCodespaces(): List<Codespace> = codespaceApi.listMyCodespaces().map { it.toDomain() }

    suspend fun createCodespace(
        owner: String,
        repo: String,
        ref: String,
        machine: String = "basicLinux32gb",
    ): Codespace {
        val dto = codespaceApi.createForRepo(
            owner = owner,
            repo = repo,
            request = com.genspark.androidbuilder.data.codespace.CreateCodespaceRequest(
                ref = ref,
                machine = machine,
            )
        )
        return dto.toDomain()
    }

    suspend fun stopCodespace(name: String) { codespaceApi.stop(name) }

    private fun RepoDto.toDomain() = GitHubRepo(
        id = id,
        name = name,
        fullName = fullName,
        description = description,
        isPrivate = private,
        htmlUrl = htmlUrl,
        defaultBranch = defaultBranch,
        updatedAt = updatedAt,
    )

    private fun ContentsEntryDto.toDomain() = RepoEntry(
        name = name,
        path = path,
        sha = sha,
        size = size,
        type = if (type == "dir") EntryType.DIR else EntryType.FILE,
        downloadUrl = downloadUrl,
    )

    private fun com.genspark.androidbuilder.data.codespace.CodespaceDto.toDomain() = Codespace(
        id = id,
        name = name,
        state = state,
        repositoryFullName = repository.fullName,
        webUrl = webUrl,
        machine = machine,
        createdAt = createdAt,
        lastUsedAt = lastUsedAt,
    )
}
