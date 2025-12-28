package com.itpln.jendelabuku.activities

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.model.BookModel

class DetailSummaryActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_summary)

        val tvTitle = findViewById<TextView>(R.id.tvFullTitle)
        val tvAuthor = findViewById<TextView>(R.id.tvFullAuthor)
        val tvSummary = findViewById<TextView>(R.id.tvFullSummary)

        // Ambil data yang dikirim dari Adapter
        if (intent.hasExtra("BOOK_DATA")) {
            val book = intent.getSerializableExtra("BOOK_DATA") as BookModel
            tvTitle.text = book.title
            tvAuthor.text = book.author
            tvSummary.text = book.summary
        } else {
            finish()
        }
    }
}