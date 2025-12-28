package com.itpln.jendelabuku.activities.utils

import com.itpln.jendelabuku.activities.model.GoogleBooksResponse
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface GoogleBooksApiService {
    @GET("volumes")
    fun searchBooks(
        @Query("q") query: String,
        @Query("maxResults") maxResults: Int = 20,
        @Query("key") apiKey: String // [BARU] Tambahkan parameter ini
    ): Call<GoogleBooksResponse>
}

object GoogleRetrofitClient {
    private const val BASE_URL = "https://www.googleapis.com/books/v1/"

    val instance: GoogleBooksApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GoogleBooksApiService::class.java)
    }
}