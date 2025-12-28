package com.itpln.jendelabuku.activities

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.adapter.OnlineBookAdapter
import com.itpln.jendelabuku.activities.model.Author
import com.itpln.jendelabuku.activities.model.BookItem
import com.itpln.jendelabuku.activities.model.GoogleBooksResponse
import com.itpln.jendelabuku.activities.model.GutendexResponse
import com.itpln.jendelabuku.activities.utils.GoogleRetrofitClient
import com.itpln.jendelabuku.activities.utils.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class OnlineLibraryActivity : AppCompatActivity() {

    // [PENTING] Ganti dengan API Key Google Anda yang valid
    private val GOOGLE_API_KEY = "GANTI_DENGAN_API_KEY_ANDA_DISINI"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_online_library)

        val etSearch = findViewById<EditText>(R.id.etSearchOnline)
        val btnSearch = findViewById<Button>(R.id.btnSearchOnline)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        val recyclerView = findViewById<RecyclerView>(R.id.rvOnlineBooks)

        recyclerView.layoutManager = LinearLayoutManager(this)

        btnSearch.setOnClickListener {
            val query = etSearch.text.toString().trim()
            if (query.isNotEmpty()) {
                progressBar.visibility = View.VISIBLE
                // Panggil fungsi pencarian gabungan
                searchMixedBooks(query, recyclerView, progressBar)
            } else {
                Toast.makeText(this, "Ketik judul buku dulu...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun searchMixedBooks(query: String, recyclerView: RecyclerView, progressBar: ProgressBar) {
        val combinedList = ArrayList<BookItem>()

        // TAHAP 1: Cari ke Google Books
        GoogleRetrofitClient.instance.searchBooks(query, 10, GOOGLE_API_KEY).enqueue(object : Callback<GoogleBooksResponse> {
            override fun onResponse(call: Call<GoogleBooksResponse>, response: Response<GoogleBooksResponse>) {

                if (response.isSuccessful) {
                    val googleItems = response.body()?.items
                    if (googleItems != null) {
                        // Ubah format Google jadi BookItem agar seragam
                        for (gItem in googleItems) {
                            val info = gItem.volumeInfo

                            val authorsList = ArrayList<Author>()
                            info.authors?.forEach { name ->
                                authorsList.add(Author(name, null, null))
                            }
                            if (authorsList.isEmpty()) authorsList.add(Author("Penulis Tidak Diketahui", null, null))

                            val link = info.previewLink ?: info.infoLink ?: ""
                            val formatsMap = mapOf("text/html" to link)
                            val subjectsList = info.categories ?: listOf("Umum")

                            combinedList.add(BookItem(
                                id = gItem.id.hashCode(),
                                title = info.title,
                                authors = authorsList,
                                subjects = subjectsList,
                                languages = listOf(info.language ?: "en"),
                                download_count = 0,
                                formats = formatsMap
                            ))
                        }
                    }
                }
                // Lanjut ke Tahap 2 (apapun hasil Google)
                searchGutendex(query, combinedList, recyclerView, progressBar)
            }

            override fun onFailure(call: Call<GoogleBooksResponse>, t: Throwable) {
                // Jika Google error, jangan berhenti. Tetap cari ke Gutendex.
                searchGutendex(query, combinedList, recyclerView, progressBar)
            }
        })
    }

    // TAHAP 2: Cari ke Gutendex
    private fun searchGutendex(query: String, currentList: ArrayList<BookItem>, recyclerView: RecyclerView, progressBar: ProgressBar) {
        RetrofitClient.instance.searchBooks(query).enqueue(object : Callback<GutendexResponse> {
            override fun onResponse(call: Call<GutendexResponse>, response: Response<GutendexResponse>) {
                progressBar.visibility = View.GONE

                if (response.isSuccessful) {
                    val gutendexBooks = response.body()?.results ?: emptyList()
                    // Gabungkan hasil Gutendex ke list yang sudah berisi data Google
                    currentList.addAll(gutendexBooks)
                }

                // Tampilkan Semua Data
                if (currentList.isNotEmpty()) {
                    recyclerView.adapter = OnlineBookAdapter(this@OnlineLibraryActivity, currentList)
                    Toast.makeText(this@OnlineLibraryActivity, "Menampilkan ${currentList.size} buku gabungan", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@OnlineLibraryActivity, "Buku tidak ditemukan di kedua sumber", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GutendexResponse>, t: Throwable) {
                progressBar.visibility = View.GONE
                // Jika Gutendex gagal, tampilkan saja apa yang didapat dari Google tadi
                if (currentList.isNotEmpty()) {
                    recyclerView.adapter = OnlineBookAdapter(this@OnlineLibraryActivity, currentList)
                } else {
                    Toast.makeText(this@OnlineLibraryActivity, "Gagal memuat data", Toast.LENGTH_SHORT).show()
                }
            }
        })
    }
}