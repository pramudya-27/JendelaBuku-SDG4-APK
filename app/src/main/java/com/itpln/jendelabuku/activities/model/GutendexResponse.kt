package com.itpln.jendelabuku.activities.model // Sesuaikan dengan package kamu

import com.google.gson.annotations.SerializedName
import java.io.Serializable

// 1. Wrapper Response Utama
data class GutendexResponse(
    val count: Int,
    val next: String?,
    val previous: String?,
    val results: List<BookItem>
)

// 2. [UPDATE] Item Buku (Tambahkan subjects & languages)
data class BookItem(
    val id: Int,
    val title: String,

    // List Penulis
    val authors: List<Author>,

    // [BARU] Tambahkan ini agar tidak merah di Adapter
    val subjects: List<String> = emptyList(),
    val languages: List<String> = emptyList(),

    // Format Link Download
    val formats: Map<String, String>,

    // Jumlah Download
    val download_count: Int
) : Serializable

// 3. Item Penulis
data class Author(
    val name: String,
    val birth_year: Int?,
    val death_year: Int?
) : Serializable