package com.genspark.androidbuilder.data.repo

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface RepoApi {

    @GET("user/repos")
    suspend fun listMyRepos(
        @Query("per_page") perPage: Int = 50,
        @Query("sort") sort: String = "updated",
        @Query("page") page: Int = 1,
    ): List<RepoDto>

    @GET("users/{user}/repos")
    suspend fun listUserRepos(
        @Path("user") user: String,
        @Query("per_page") perPage: Int = 50,
        @Query("sort") sort: String = "updated",
        @Query("page") page: Int = 1,
    ): List<RepoDto>

    @GET("repos/{owner}/{repo}")
    suspend fun getRepo(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): RepoDto

    @PUT("user/repos")
    suspend fun createRepo(@Body request: CreateRepoRequest): RepoDto

    @GET("repos/{owner}/{repo}/branches/{branch}")
    suspend fun getBranchSha(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("branch") branch: String,
    ): BranchDto

    @POST("repos/{owner}/{repo}/git/refs")
    suspend fun createBranch(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Body request: CreateBranchRequest,
    )
}

interface RepoContentsApi {

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun listContents(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path") path: String,
        @Query("ref") ref: String? = null,
    ): List<ContentsEntryDto>

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path") path: String,
        @Query("ref") ref: String? = null,
    ): ContentsEntryDto

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun createOrUpdateFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path") path: String,
        @Body request: CreateFileRequest,
    ): CreateFileResponse

    @DELETE("repos/{owner}/{repo}/contents/{path}")
    suspend fun deleteFile(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("path") path: String,
        @Body request: DeleteFileRequest,
    ): DeleteFileResponse

    @GET
    suspend fun downloadRaw(@Url url: String): okhttp3.ResponseBody
}
