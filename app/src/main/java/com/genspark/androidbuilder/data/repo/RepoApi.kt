package com.genspark.androidbuilder.data.repo

import com.genspark.androidbuilder.data.auth.CurrentUserDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RepoDto(
    val id: Long,
    val name: String,
    @SerialName("full_name") val fullName: String,
    val description: String? = null,
    val private: Boolean,
    @SerialName("html_url") val htmlUrl: String,
    @SerialName("default_branch") val defaultBranch: String,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class CreateRepoRequest(
    val name: String,
    val description: String? = null,
    @SerialName("private") val isPrivate: Boolean = false,
    val auto_init: Boolean = true,
)

@Serializable
data class ContentsEntryDto(
    val name: String,
    val path: String,
    val sha: String,
    val size: Long,
    val type: String,
    @SerialName("download_url") val downloadUrl: String? = null,
)

@Serializable
data class CreateFileRequest(
    val message: String,
    val content: String,
    val branch: String? = null,
    val sha: String? = null,
)

@Serializable
data class CreateFileResponse(
    val content: ContentsEntryDto? = null,
    val commit: CommitDto? = null,
)

@Serializable
data class DeleteFileRequest(
    val message: String,
    val sha: String,
    val branch: String? = null,
)

@Serializable
data class DeleteFileResponse(
    val commit: CommitDto? = null,
)

@Serializable
data class CommitDto(
    val sha: String,
    val message: String,
)

@Serializable
data class BranchDto(
    val name: String,
    val protected: Boolean = false,
)

@Serializable
data class CreateBranchRequest(
    val ref: String,
    val sha: String,
)

@Serializable
data class ErrorBody(
    val message: String = "Unknown error",
    val documentation_url: String? = null,
)
