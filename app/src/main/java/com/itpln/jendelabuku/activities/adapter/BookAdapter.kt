package com.itpln.jendelabuku.activities.adapter

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.DetailActivity
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.model.BookModel

class BookAdapter(private val context: Context, private var list: ArrayList<BookModel>) :
    RecyclerView.Adapter<BookAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitleBook)
        val tvAuthor: TextView = itemView.findViewById(R.id.tvAuthorBook)
        val imgIcon: ImageView = itemView.findViewById(R.id.imgIcon)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
        // Kita panggil btnEdit hanya untuk menyembunyikannya
        val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_book, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val book = list[position]

        holder.tvTitle.text = book.title
        holder.tvAuthor.text = book.author

        // [SOLUSI UTAMA]
        // Sembunyikan Tombol Edit di Menu Koleksi
        holder.btnEdit.visibility = View.GONE

        // 1. Logika Klik Badan Buku (Buka Detail)
        holder.itemView.setOnClickListener {
            val intent = Intent(context, DetailActivity::class.java)
            intent.putExtra("BOOK_DATA", book)
            context.startActivity(intent)
        }

        // 2. Logika Klik Tombol Sampah (Hapus Koleksi)
        holder.btnDelete.setOnClickListener {
            AlertDialog.Builder(context)
                .setTitle("Hapus Buku")
                .setMessage("Yakin ingin menghapus '${book.title}' dari koleksi?")
                .setPositiveButton("Hapus") { _, _ ->
                    // Hapus dari Database
                    val db = DatabaseHelper(context)
                    db.deleteBookPermanent(book.id) // Hapus Permanen

                    // Hapus dari Tampilan List
                    list.removeAt(position)
                    notifyItemRemoved(position)
                    notifyItemRangeChanged(position, list.size)

                    Toast.makeText(context, "Buku berhasil dihapus", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    override fun getItemCount(): Int = list.size
}