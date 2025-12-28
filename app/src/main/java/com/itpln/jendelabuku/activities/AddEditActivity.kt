package com.itpln.jendelabuku.activities

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.model.BookModel

class AddEditActivity : AppCompatActivity() {

    private lateinit var etTitle: EditText
    private lateinit var etAuthor: EditText
    private lateinit var etSummary: EditText
    private lateinit var btnSave: Button
    private lateinit var db: DatabaseHelper

    private var isEdit = false
    private var bookData: BookModel? = null
    private var isManualSummary = false // Penanda apakah ini Ringkasan Manual

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_edit) // Pastikan layout ini ada

        db = DatabaseHelper(this)

        etTitle = findViewById(R.id.etTitle)
        etAuthor = findViewById(R.id.etAuthor)
        etSummary = findViewById(R.id.etSummary)
        btnSave = findViewById(R.id.btnSave)

        // Cek Intent
        isEdit = intent.getBooleanExtra("is_edit", false)
        isManualSummary = intent.getBooleanExtra("is_manual_summary", false) // Dikirim dari FAB MainActivity

        if (isEdit) {
            bookData = intent.getSerializableExtra("BOOK_DATA") as BookModel
            etTitle.setText(bookData?.title)
            etAuthor.setText(bookData?.author)
            etSummary.setText(bookData?.summary)
            btnSave.text = "Update Data"
        } else if (isManualSummary) {
            btnSave.text = "Simpan Ringkasan"
            supportActionBar?.title = "Tambah Ringkasan Baru"
        }

        btnSave.setOnClickListener {
            saveData()
        }
    }

    private fun saveData() {
        val title = etTitle.text.toString().trim()
        val author = etAuthor.text.toString().trim()
        val summary = etSummary.text.toString().trim()

        if (title.isEmpty()) {
            etTitle.error = "Judul wajib diisi"
            return
        }

        if (isEdit) {
            // Update Data Existing
            bookData?.title = title
            bookData?.author = author
            bookData?.summary = summary
            // Status TIDAK BERUBAH saat edit (tetap di kamarnya masing-masing)

            db.updateBook(bookData!!)
            Toast.makeText(this, "Data berhasil diupdate", Toast.LENGTH_SHORT).show()
        } else {
            // Data Baru
            val status = if (isManualSummary) 2 else 0
            // Kalau dari Ringkasan -> Status 2 (Ringkasan Only)
            // Kalau Default -> Status 0 (Koleksi)

            val newBook = BookModel(
                title = title,
                author = author,
                summary = summary,
                status = status // <--- INI KUNCINYA
            )
            val userId = com.itpln.jendelabuku.activities.utils.SessionManager(this).getUserId()
            val result = db.addBook(newBook, userId)
            if (result > 0) {
                val msg = if (isManualSummary) "Ringkasan ditambahkan (Tidak masuk koleksi)" else "Buku ditambahkan ke Koleksi"
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Gagal menyimpan", Toast.LENGTH_SHORT).show()
            }
        }
        finish()
    }
}