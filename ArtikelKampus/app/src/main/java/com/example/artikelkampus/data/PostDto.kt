package com.example.artikelkampus.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

val KATEGORI_ARTIKEL = listOf("Umum", "Akademik", "Teknologi", "Organisasi", "Event")
val KATEGORI_FILTER = listOf("Semua") + KATEGORI_ARTIKEL

@Serializable
data class PostDto(
    val id: Int = 0,
    @SerialName("user_id") val userId: Int = 1,
    val title: String,
    val body: String = "",
    val category: String = "Umum",
    val author: String = "Mahasiswa",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
data class CreatePostRequest(
    val title: String,
    val body: String,
    val category: String = "Umum",
    val author: String = "Mahasiswa",
    @SerialName("user_id") val userId: Int = 1
)

@Serializable
data class UpdatePostRequest(
    val title: String,
    val body: String,
    val category: String = "Umum",
    val author: String = "Mahasiswa",
    @SerialName("user_id") val userId: Int = 1
)

@Serializable
data class ApiErrorResponse(
    val error: String? = null
)
