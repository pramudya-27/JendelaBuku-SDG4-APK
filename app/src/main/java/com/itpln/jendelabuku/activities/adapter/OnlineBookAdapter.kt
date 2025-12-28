package com.itpln.jendelabuku.activities.adapter

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.ReadOnlineActivity
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.model.BookItem
import com.itpln.jendelabuku.activities.model.BookModel

class OnlineBookAdapter(private val context: Context, private var list: List<BookItem>) :
    RecyclerView.Adapter<OnlineBookAdapter.ViewHolder>() {

    private val db = DatabaseHelper(context)

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvOnlineTitle)
        val tvAuthor: TextView = itemView.findViewById(R.id.tvOnlineAuthor)
        val btnAdd: Button = itemView.findViewById(R.id.btnReadNow)
        val btnPreview: Button = itemView.findViewById(R.id.btnPreview)
        // [ID BARU]
        val tvSource: TextView = itemView.findViewById(R.id.tvSource)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_online_book, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val bookOnline = list[position]
        val authorName = if (bookOnline.authors.isNotEmpty()) bookOnline.authors[0].name else "Penulis Tidak Diketahui"

        holder.tvTitle.text = bookOnline.title
        holder.tvAuthor.text = authorName

        // --- CEK LINK UNTUK MENENTUKAN SUMBER ---
        val htmlFormat = bookOnline.formats.entries.find { it.key.contains("text/html") }?.value
        val txtFormat = bookOnline.formats.entries.find { it.key.contains("text/plain") }?.value
        var finalLink = htmlFormat ?: txtFormat ?: ""

        // Logika Pembeda Sumber
        if (finalLink.contains("google", ignoreCase = true)) {
            holder.tvSource.text = "Sumber: Google Play Books"
            holder.tvSource.setTextColor(Color.parseColor("#1976D2")) // Warna Biru
            holder.tvSource.setBackgroundColor(Color.parseColor("#E3F2FD"))
        } else {
            holder.tvSource.text = "Sumber: Gutendex (Public Domain)"
            holder.tvSource.setTextColor(Color.parseColor("#E65100")) // Warna Oranye
            holder.tvSource.setBackgroundColor(Color.parseColor("#FFF3E0"))
        }

        // --- LOGIKA TOMBOL SEPERTI BIASA ---
        val userId = com.itpln.jendelabuku.activities.utils.SessionManager(context).getUserId()
        val status = db.checkBookStatus(bookOnline.title, authorName, userId)

        when (status) {
            0 -> {
                holder.btnAdd.text = "DI KOLEKSI"
                holder.btnAdd.isEnabled = false
                holder.btnAdd.setBackgroundColor(Color.GRAY)
            }
            1 -> {
                holder.btnAdd.text = "SUDAH SELESAI"
                holder.btnAdd.isEnabled = false
                holder.btnAdd.setBackgroundColor(ContextCompat.getColor(context, R.color.secondary))
            }
            else -> {
                holder.btnAdd.text = "TAMBAH KE KOLEKSI"
                holder.btnAdd.isEnabled = true
                holder.btnAdd.setBackgroundColor(ContextCompat.getColor(context, R.color.primary))
                holder.btnAdd.setOnClickListener {
                    addBookToCollection(bookOnline, authorName, holder, finalLink)
                }
            }
        }

        // Tombol Preview
        holder.btnPreview.setOnClickListener {
            if (finalLink.startsWith("http://")) finalLink = finalLink.replace("http://", "https://")

            if (finalLink.isNotEmpty()) {
                val intent = Intent(context, ReadOnlineActivity::class.java)
                intent.putExtra("URL", finalLink)
                intent.putExtra("IS_PREVIEW", true) // Preview Mode (Timer Mati)
                intent.putExtra("BOOK_ID", 0)
                context.startActivity(intent)
            } else {
                Toast.makeText(context, "Link preview tidak tersedia", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun addBookToCollection(bookOnline: BookItem, authorName: String, holder: ViewHolder, finalLink: String) {
        var link = finalLink
        if (link.startsWith("http://")) link = link.replace("http://", "https://")

        val source = if (link.contains("google")) "Google Play Books" else "Gutendex"
        val subjects = if (bookOnline.subjects.isNotEmpty()) bookOnline.subjects.take(3).joinToString(", ") else "Umum"
        val languages = bookOnline.languages.joinToString(", ").uppercase()

        val autoSummary = "Buku ini bersumber dari $source. Judul: \"${bookOnline.title}\", Penulis: $authorName. " +
                "Kategori: $subjects. Bahasa: $languages. Simpan ke koleksi untuk membaca sekarang."

        val newBook = BookModel(
            title = bookOnline.title,
            author = authorName,
            summary = autoSummary,
            status = 0,
            bookLink = link,
            quizScore = 0,
            isReadFinished = 0,
            isQuizPassed = 0
        )
        val userId = com.itpln.jendelabuku.activities.utils.SessionManager(context).getUserId()
        val result = db.addBook(newBook, userId)

        if (result > 0) {
            Toast.makeText(context, "Berhasil ditambahkan!", Toast.LENGTH_SHORT).show()
            holder.btnAdd.text = "DI KOLEKSI"
            holder.btnAdd.isEnabled = false
            holder.btnAdd.setBackgroundColor(Color.GRAY)
        } else {
            Toast.makeText(context, "Gagal menambah buku", Toast.LENGTH_SHORT).show()
        }
    }

    override fun getItemCount(): Int = list.size
}