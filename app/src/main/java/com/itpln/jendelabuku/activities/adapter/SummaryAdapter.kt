package com.itpln.jendelabuku.activities.adapter

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.AddEditActivity
import com.itpln.jendelabuku.activities.DetailSummaryActivity // Activity Baru
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.model.BookModel

class SummaryAdapter(private val context: Context, private var list: ArrayList<BookModel>) :
    RecyclerView.Adapter<SummaryAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitleBook)
        val tvAuthor: TextView = itemView.findViewById(R.id.tvAuthorBook)
        val btnDelete: ImageButton = itemView.findViewById(R.id.btnDelete)
        // [BARU] Tombol Edit
        val btnEdit: ImageButton = itemView.findViewById(R.id.btnEdit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_book, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val book = list[position]
        holder.tvTitle.text = book.title
        // Tampilkan potongan ringkasan di list
        holder.tvAuthor.text = if (book.summary.length > 50) "${book.summary.substring(0, 50)}..." else book.summary

        // 1. Klik Tombol EDIT (Ikon Pensil) -> Buka AddEditActivity
        holder.btnEdit.setOnClickListener {
            val intent = Intent(context, AddEditActivity::class.java)
            intent.putExtra("is_edit", true)
            intent.putExtra("BOOK_DATA", book)
            context.startActivity(intent)
        }

        // 2. Klik BADAN KARTU -> Buka Detail Bacaan (DetailSummaryActivity)
        holder.itemView.setOnClickListener {
            val intent = Intent(context, DetailSummaryActivity::class.java)
            intent.putExtra("BOOK_DATA", book)
            context.startActivity(intent)
        }

        // 3. Klik Tombol HAPUS (Ikon Sampah) -> Hapus Permanen
        holder.btnDelete.setOnClickListener {
            AlertDialog.Builder(context)
                .setTitle("Hapus Ringkasan")
                .setMessage("Yakin hapus ringkasan ini?")
                .setPositiveButton("Hapus") { _, _ ->
                    val db = DatabaseHelper(context)
                    db.deleteBookPermanent(book.id) // Hapus dari database

                    list.removeAt(position)
                    notifyItemRemoved(position)
                    notifyItemRangeChanged(position, list.size)
                    Toast.makeText(context, "Ringkasan dihapus", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    override fun getItemCount(): Int = list.size
}