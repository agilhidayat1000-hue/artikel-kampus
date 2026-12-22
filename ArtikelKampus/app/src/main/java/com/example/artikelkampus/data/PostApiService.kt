package com.example.artikelkampus.data

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PostApiService {
    @GET("posts")
    suspend fun getPosts(
        @Query("q") query: String? = null,
        @Query("category") category: String? = null,
        @Query("userId") userId: Int? = null,
        @Query("_limit") limit: Int = 50
    ): List<PostDto>

    @GET("posts/{id}")
    suspend fun getPost(@Path("id") id: Int): PostDto

    @POST("posts")
    suspend fun createPost(@Body request: CreatePostRequest): PostDto

    @PUT("posts/{id}")
    suspend fun updatePost(
        @Path("id") id: Int,
        @Body request: UpdatePostRequest
    ): PostDto

    /** Response kosong (HTTP 204 No Content) — pakai ResponseBody agar converter JSON tidak error. */
    @DELETE("posts/{id}")
    suspend fun deletePost(@Path("id") id: Int): Response<ResponseBody>
}
