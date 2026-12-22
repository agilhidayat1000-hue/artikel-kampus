package com.example.artikelkampus.data

import retrofit2.HttpException
import java.io.IOException

class PostRepository(
    private val api: PostApiService = RetrofitClient.apiService
) {
    suspend fun ambilPosts(
        query: String? = null,
        category: String? = null,
        userId: Int? = null
    ): Result<List<PostDto>> = runCatchingApi {
        val cleanQuery = query?.trim()?.takeIf { it.isNotEmpty() }
        val cleanCategory = category?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals("Semua", ignoreCase = true)
        }
        api.getPosts(
            query = cleanQuery,
            category = cleanCategory,
            userId = userId
        )
    }

    suspend fun tambahPost(
        judul: String,
        isi: String,
        kategori: String,
        penulis: String
    ): Result<PostDto> = runCatchingApi {
        api.createPost(
            CreatePostRequest(
                title = judul,
                body = isi,
                category = kategori,
                author = penulis
            )
        )
    }

    suspend fun ubahPost(
        id: Int,
        judul: String,
        isi: String,
        kategori: String,
        penulis: String,
        userId: Int = 1
    ): Result<PostDto> = runCatchingApi {
        api.updatePost(
            id = id,
            request = UpdatePostRequest(
                title = judul,
                body = isi,
                category = kategori,
                author = penulis,
                userId = userId
            )
        )
    }

    suspend fun hapusPost(id: Int): Result<Unit> = runCatchingApi {
        val response = api.deletePost(id)
        if (!response.isSuccessful) {
            throw HttpException(response)
        }
        response.body()?.close()
        Unit
    }

    private suspend inline fun <T> runCatchingApi(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: IOException) {
        Result.failure(
            Exception(
                "Tidak ada koneksi internet atau server Vercel tidak dapat dijangkau. " +
                    "Periksa Wi-Fi/data seluler Anda lalu tekan Coba Lagi."
            )
        )
    } catch (e: HttpException) {
        val rawBody = e.response()?.errorBody()?.string()?.takeIf { it.isNotBlank() }
        val parsedMessage = rawBody?.let { body ->
            runCatching {
                RetrofitClient.json.decodeFromString<ApiErrorResponse>(body).error
            }.getOrNull()
        }?.takeIf { it.isNotBlank() }

        val detail = parsedMessage ?: rawBody
        Result.failure(
            Exception("Server error HTTP ${e.code()}" + (detail?.let { ": $it" } ?: ""))
        )
    } catch (e: Exception) {
        Result.failure(Exception(e.message ?: "Terjadi kesalahan saat memproses data."))
    }
}
