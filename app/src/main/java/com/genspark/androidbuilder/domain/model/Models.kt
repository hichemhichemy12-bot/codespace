package com.genspark.androidbuilder.domain.model

/** A logged-in GitHub user. */
data class GitHubUser(
    val id: Long,
    val login: String,
    val name: String?,
    val email: String?,
    val avatarUrl: String,
)

/** A repository (subset of fields used by the UI). */
data class GitHubRepo(
    val id: Long,
    val name: String,
    val fullName: String,
    val description: String?,
    val isPrivate: Boolean,
    val htmlUrl: String,
    val defaultBranch: String,
    val updatedAt: String,
)

/** A Codespace on GitHub. */
data class Codespace(
    val id: String,
    val name: String,
    val state: String,
    val repositoryFullName: String,
    val webUrl: String,
    val machine: String,
    val createdAt: String,
    val lastUsedAt: String,
)

/** A single file or folder entry inside a repository path. */
data class RepoEntry(
    val name: String,
    val path: String,
    val sha: String,
    val size: Long,
    val type: EntryType,
    val downloadUrl: String?,
)

enum class EntryType { FILE, DIR }

/** Result wrapper for file content operations. */
sealed interface FileOpResult<out T> {
    data class Success<T>(val value: T) : FileOpResult<T>
    data class Failure(val code: Int, val message: String) : FileOpResult<Nothing>
}

/** Progress event emitted while a large file is uploading or downloading. */
data class ProgressEvent(
    val bytesTransferred: Long,
    val totalBytes: Long,
) {
    val fraction: Float
        get() = if (totalBytes <= 0) 0f else (bytesTransferred.toFloat() / totalBytes).coerceIn(0f, 1f)
}
