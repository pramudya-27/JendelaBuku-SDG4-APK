package com.itpln.jendelabuku.activities.model

import com.google.gson.annotations.SerializedName

// 1. Response Utama
data class GoogleBooksResponse(
    @SerializedName("items")
    val items: List<GoogleBookItem>? = null
)

// 2. Item Buku
data class GoogleBookItem(
    val id: String,
    val volumeInfo: VolumeInfo
)

// 3. Info Detail Buku
data class VolumeInfo(
    val title: String,
    val authors: List<String>? = null, // Penulis di Google itu List String
    val description: String? = null,
    val imageLinks: ImageLinks? = null,
    val previewLink: String? = null, // Link baca/preview
    val infoLink: String? = null,
    val language: String? = null,
    val categories: List<String>? = null
)

// 4. Gambar Cover
data class ImageLinks(
    val thumbnail: String? = null,
    val smallThumbnail: String? = null
)