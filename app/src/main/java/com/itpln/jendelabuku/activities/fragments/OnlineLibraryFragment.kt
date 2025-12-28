package com.itpln.jendelabuku.activities.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.adapter.OnlineBookAdapter
import com.itpln.jendelabuku.activities.model.Author
import com.itpln.jendelabuku.activities.model.BookItem
import com.itpln.jendelabuku.activities.model.GoogleBooksResponse
import com.itpln.jendelabuku.activities.utils.GoogleRetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class OnlineLibraryFragment : Fragment() {

    // [PENTING] Masukkan API Key Anda di sini
    private val GOOGLE_API_KEY = "AIzaSyBV1onMoQ0NDrT_lWoFR95br4Ccj7lImF0"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_online_library, container, false)

        val etSearch = view.findViewById<EditText>(R.id.etSearchOnline)
        val btnSearch = view.findViewById<Button>(R.id.btnSearchOnline)
        val progressBar = view.findViewById<ProgressBar>(R.id.progressBar)
        val recyclerView = view.findViewById<RecyclerView>(R.id.rvOnlineBooks)

        recyclerView.layoutManager = LinearLayoutManager(context)

        btnSearch.setOnClickListener {
            val query = etSearch.text.toString().trim()
            if (query.isNotEmpty()) {
                searchGoogleBooks(query, recyclerView, progressBar)
            } else {
                Toast.makeText(context, "Masukkan kata kunci judul buku", Toast.LENGTH_SHORT).show()
            }
        }
        return view
    }

    private fun searchGoogleBooks(query: String, recyclerView: RecyclerView, progressBar: ProgressBar) {
        progressBar.visibility = View.VISIBLE

        // [UPDATE] Masukkan GOOGLE_API_KEY di parameter ketiga
        GoogleRetrofitClient.instance.searchBooks(query, 20, GOOGLE_API_KEY).enqueue(object : Callback<GoogleBooksResponse> {
            override fun onResponse(
                call: Call<GoogleBooksResponse>,
                response: Response<GoogleBooksResponse>
            ) {
                progressBar.visibility = View.GONE
                if (response.isSuccessful) {
                    val googleItems = response.body()?.items

                    if (googleItems != null) {
                        val convertedList = ArrayList<BookItem>()

                        for (gItem in googleItems) {
                            val info = gItem.volumeInfo

                            // 1. Ambil Penulis
                            val authorsList = ArrayList<Author>()

                            info.authors?.forEach { name ->
                                authorsList.add(Author(name = name, birth_year = null, death_year = null))
                            }

                            if (authorsList.isEmpty()) {
                                authorsList.add(Author(name = "Penulis Tidak Diketahui", birth_year = null, death_year = null))
                            }

                            // 2. Link & Kategori
                            val link = info.previewLink ?: info.infoLink ?: ""
                            val formatsMap = mapOf("text/html" to link)
                            val subjectsList = info.categories ?: listOf("Umum")

                            val bookItem = BookItem(
                                id = gItem.id.hashCode(),
                                title = info.title,
                                authors = authorsList,
                                subjects = subjectsList,
                                languages = listOf(info.language ?: "en"),
                                download_count = 0,
                                formats = formatsMap
                            )

                            convertedList.add(bookItem)
                        }

                        recyclerView.adapter = OnlineBookAdapter(requireContext(), convertedList)

                    } else {
                        Toast.makeText(context, "Buku tidak ditemukan", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    // Tampilkan pesan error jika API Key salah atau kuota habis
                    Toast.makeText(context, "Gagal: ${response.message()} (Cek API Key)", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<GoogleBooksResponse>, t: Throwable) {
                progressBar.visibility = View.GONE
                Toast.makeText(context, "Error Koneksi", Toast.LENGTH_SHORT).show()
            }
        })
    }
}