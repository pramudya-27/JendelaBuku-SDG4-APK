package com.itpln.jendelabuku.activities

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.model.BookModel
import com.itpln.jendelabuku.activities.utils.FirebaseSyncHelper
import com.itpln.jendelabuku.activities.utils.SessionManager

class DetailActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var session: SessionManager
    private lateinit var firebaseSync: FirebaseSyncHelper
    private lateinit var bookModel: BookModel
    private var bookId: Int = 0

    // UI Components
    private lateinit var btnQuiz: Button
    private lateinit var btnMarkComplete: Button
    private lateinit var tvQuizScoreStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        db = DatabaseHelper(this)
        session = SessionManager(this)
        firebaseSync = FirebaseSyncHelper(this)

        if (intent.hasExtra("BOOK_DATA")) {
            bookModel = intent.getSerializableExtra("BOOK_DATA") as BookModel
            bookId = bookModel.id
        } else {
            finish()
            return
        }

        // Init Views
        val tvTitle = findViewById<TextView>(R.id.tvDetailTitle)
        val tvAuthor = findViewById<TextView>(R.id.tvDetailAuthor)
        val tvSummary = findViewById<TextView>(R.id.tvDetailSummary)
        val btnReadOnline = findViewById<Button>(R.id.btnReadOnline)
        val btnShare = findViewById<Button>(R.id.btnShare)
        val btnSearch = findViewById<Button>(R.id.btnSearch)

        btnQuiz = findViewById(R.id.btnQuiz)
        btnMarkComplete = findViewById(R.id.btnMarkComplete)
        tvQuizScoreStatus = findViewById(R.id.tvQuizScoreStatus)

        // Set Data Text
        tvTitle.text = bookModel.title
        tvAuthor.text = bookModel.author
        tvSummary.text = if (bookModel.summary.isNotEmpty()) bookModel.summary else "Tidak ada ringkasan."

        // Logika Tombol Baca
        if (bookModel.bookLink.isNotEmpty()) {
            btnReadOnline.visibility = View.VISIBLE
            btnReadOnline.setOnClickListener {
                val intent = Intent(this, ReadOnlineActivity::class.java)
                intent.putExtra("URL", bookModel.bookLink)
                intent.putExtra("BOOK_ID", bookId)
                intent.putExtra("IS_PREVIEW", false)
                startActivity(intent)
            }
        }

        btnShare.setOnClickListener {
            val shareText = "Ayo baca buku \"${bookModel.title}\" karya ${bookModel.author} di aplikasi JendelaBuku!"
            val shareIntent = Intent(Intent.ACTION_SEND)
            shareIntent.type = "text/plain"
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareText)
            startActivity(Intent.createChooser(shareIntent, "Bagikan lewat"))
        }

        btnSearch.setOnClickListener {
            val query = "${bookModel.title} ${bookModel.author} book"
            val url = "https://www.google.com/search?q=$query"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        }

        // Tombol Quiz (Pindah ke Activity Quiz)
        btnQuiz.setOnClickListener {
            val intent = Intent(this, QuizActivity::class.java)
            intent.putExtra("BOOK_DATA", bookModel)
            quizLauncher.launch(intent)
        }

        // Tombol Klaim Reward (Selesai Baca)
        btnMarkComplete.setOnClickListener {
            if (bookModel.status == 0) {
                // Cek Syarat: Sudah Baca 1 Menit DAN Lulus Quiz (Nilai >= 80)
                if (bookModel.isReadFinished == 1 && bookModel.quizScore >= 80) {

                    // Pindah ke Riwayat
                    db.updateBookStatus(bookId, 1)
                    bookModel.status = 1

                    // Sync ke Firebase
                    firebaseSync.saveBookToCloud(bookModel)

                    Toast.makeText(this, "Selamat! Buku selesai & Poin didapatkan.", Toast.LENGTH_LONG).show()
                    finish() // Kembali ke Menu Utama
                } else {
                    Toast.makeText(this, "Syarat belum terpenuhi! (Baca & Quiz Min 80)", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Cek Status Awal
        checkMissionStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshBookData()
    }

    private fun refreshBookData() {
        val userId = session.getUserId()
        // Cek di koleksi atau riwayat
        val listReading = db.getAllBooks(0, userId)
        val listHistory = db.getAllBooks(1, userId)

        var updatedBook = listReading.find { it.id == bookId }
        if (updatedBook == null) {
            updatedBook = listHistory.find { it.id == bookId }
        }

        if (updatedBook != null) {
            bookModel = updatedBook
            checkMissionStatus()
        }
    }

    // Menerima Hasil Quiz
    private val quizLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val newScore = result.data?.getIntExtra("SCORE", 0) ?: 0
            val isPassed = result.data?.getBooleanExtra("IS_PASSED", false) ?: false
            val passedInt = if(isPassed) 1 else 0

            // Selalu update score tertinggi
            if (newScore > bookModel.quizScore) {
                bookModel.quizScore = newScore
                bookModel.isQuizPassed = passedInt

                // Simpan ke DB Lokal
                db.updateQuizScore(bookId, newScore, passedInt)

                // Sync Firebase
                firebaseSync.saveBookToCloud(bookModel)
            }

            checkMissionStatus() // Refresh UI agar tombol Reward menyala jika lulus
        }
    }

    private fun checkMissionStatus() {
        // Tampilkan Status Score
        if (bookModel.quizScore > 0) {
            tvQuizScoreStatus.visibility = View.VISIBLE
            if (bookModel.quizScore >= 80) {
                tvQuizScoreStatus.text = "LULUS (Score: ${bookModel.quizScore})"
                tvQuizScoreStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
            } else {
                tvQuizScoreStatus.text = "BELUM LULUS (Score: ${bookModel.quizScore})"
                tvQuizScoreStatus.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
            }
        } else {
            tvQuizScoreStatus.visibility = View.GONE
        }

        // Jika Buku Sudah Selesai (Riwayat)
        if (bookModel.status == 1) {
            btnMarkComplete.visibility = View.GONE
            btnQuiz.visibility = View.GONE
            tvQuizScoreStatus.text = "Buku Selesai - Score Akhir: ${bookModel.quizScore}"
            tvQuizScoreStatus.setTextColor(ContextCompat.getColor(this, R.color.primary))
            return
        }

        // Jika Masih di Koleksi (Status 0)

        // 1. Tombol Quiz: Hanya aktif jika SUDAH BACA
        if (bookModel.isReadFinished == 1) {
            btnQuiz.isEnabled = true
            btnQuiz.text = if (bookModel.quizScore > 0) "Ulang Quiz" else "Mulai Quiz"
            btnQuiz.backgroundTintList = ContextCompat.getColorStateList(this, R.color.primary)
        } else {
            btnQuiz.isEnabled = false
            btnQuiz.text = "Terkunci (Baca Dulu)"
            btnQuiz.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)
        }

        // 2. Tombol Klaim Reward: Hanya aktif jika SUDAH BACA + LULUS QUIZ
        if (bookModel.isReadFinished == 1 && bookModel.quizScore >= 80) {
            btnMarkComplete.isEnabled = true
            btnMarkComplete.text = "KLAIM REWARD (Selesai)"
            btnMarkComplete.backgroundTintList = ContextCompat.getColorStateList(this, R.color.secondary)
        } else {
            btnMarkComplete.isEnabled = false
            btnMarkComplete.backgroundTintList = ContextCompat.getColorStateList(this, android.R.color.darker_gray)

            if (bookModel.isReadFinished == 0) {
                btnMarkComplete.text = "Terkunci: Baca Buku 1 Menit"
            } else if (bookModel.quizScore < 80) {
                btnMarkComplete.text = "Terkunci: Quiz Min 80"
            }
        }
    }
}