package com.itpln.jendelabuku.activities.utils

import com.itpln.jendelabuku.activities.model.GutendexResponse
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface ApiService {
    // Mencari buku berdasarkan kata kunci
    @GET("books")
    fun searchBooks(@Query("search") query: String): Call<GutendexResponse>
}

object RetrofitClient {
    private const val BASE_URL = "https://gutendex.com/"

    val instance: ApiService by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        retrofit.create(ApiService::class.java)
    }
}