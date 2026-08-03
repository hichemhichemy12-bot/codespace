package com.genspark.androidbuilder.data.codespace

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

@Serializable
data class CodespaceDto(
    val id: String,
    val name: String,
    val state: String,
    @SerialName("repository") val repository: RepositoryLiteDto,
    @SerialName("web_url") val webUrl: String,
    val machine: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("last_used_at") val lastUsedAt: String,
)

@Serializable
data class RepositoryLiteDto(
    @SerialName("full_name") val fullName: String,
)

@Serializable
data class CreateCodespaceRequest(
    val ref: String,
    val machine: String = "basicLinux32gb",
    @SerialName("devcontainer_path") val devcontainerPath: String? = null,
)

@Serializable
data class CodespaceMachineLiteDto(
    val name: String,
    val display_name: String,
)

interface CodespaceApi {

    @GET("user/codespaces")
    suspend fun listMyCodespaces(
        @Query("per_page") perPage: Int = 30,
    ): List<CodespaceDto>

    @GET("repos/{owner}/{repo}/codespaces")
    suspend fun listForRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): List<CodespaceDto>

    @POST("repos/{owner}/{repo}/codespaces")
    suspend fun createForRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateCodespaceRequest,
    ): CodespaceDto

    @GET("user/codespaces/{name}")
    suspend fun get(@Path("name") name: String): CodespaceDto

    @DELETE("user/codespaces/{name}")
    suspend fun stop(@Path("name") name: String)

    @POST("user/codespaces/{name}/start")
    suspend fun start(@Path("name") name: String): CodespaceDto
}

private val retrofit2_QueryAnnotation = Unit
private val Query = retrofit2.http.Query::class.java
