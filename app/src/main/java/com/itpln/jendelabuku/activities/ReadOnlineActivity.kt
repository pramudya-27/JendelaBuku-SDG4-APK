package com.itpln.jendelabuku.activities

import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.utils.FirebaseSyncHelper
import com.itpln.jendelabuku.activities.utils.SessionManager

class ReadOnlineActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var session: SessionManager
    private lateinit var firebaseSync: FirebaseSyncHelper

    private var bookId: Int = 0
    private lateinit var btnFinishRead: Button
    private var isPreviewMode: Boolean = false
    private var isAlreadyRead: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_read_online)

        db = DatabaseHelper(this)
        session = SessionManager(this)
        firebaseSync = FirebaseSyncHelper(this)

        val url = intent.getStringExtra("URL")
        bookId = intent.getIntExtra("BOOK_ID", 0)
        isPreviewMode = intent.getBooleanExtra("IS_PREVIEW", false)

        // [PERBAIKAN LOGIKA] Cek status buku di Database (Baik Koleksi maupun Riwayat)
        if (!isPreviewMode && bookId != 0) {
            val userId = session.getUserId()

            // 1. Cek dulu di Koleksi (Status 0)
            var currentBook = db.getAllBooks(0, userId).find { it.id == bookId }

            // 2. Jika tidak ketemu di koleksi, Cek di Riwayat (Status 1)
            if (currentBook == null) {
                currentBook = db.getAllBooks(1, userId).find { it.id == bookId }
            }

            // 3. Tentukan apakah sudah pernah baca
            if (currentBook != null) {
                // Jika Statusnya 1 (Riwayat) ATAU isReadFinished-nya 1 -> Anggap Selesai
                if (currentBook.status == 1 || currentBook.isReadFinished == 1) {
                    isAlreadyRead = true
                }
            }
        }

        val webView = findViewById<WebView>(R.id.webView)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        btnFinishRead = findViewById(R.id.btnFinishRead)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                progressBar.visibility = View.VISIBLE
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE

                // LOGIKA TIMER
                if (!isPreviewMode && !isAlreadyRead) {
                    // Hanya mulai timer jika BELUM pernah selesai
                    startReadingTimer()
                } else if (isAlreadyRead && !isPreviewMode) {
                    // Jika sudah riwayat, tampilkan pesan saja, timer JANGAN jalan
                    Toast.makeText(this@ReadOnlineActivity, "Mode Baca Ulang (Misi Selesai)", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Setting WebView (Full View & Zoom)
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.builtInZoomControls = true
        settings.displayZoomControls = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

        if (url != null) webView.loadUrl(url) else finish()

        btnFinishRead.setOnClickListener {
            finishMission()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun startReadingTimer() {
        Toast.makeText(this, "Misi Dimulai: Baca 1 Menit...", Toast.LENGTH_SHORT).show()

        Handler(Looper.getMainLooper()).postDelayed({
            if (!isFinishing) {
                btnFinishRead.visibility = View.VISIBLE
                Toast.makeText(this, "Waktu tercapai! Klik tombol untuk selesaikan misi baca.", Toast.LENGTH_LONG).show()
            }
        }, 15000) // 1 Menit
    }

    private fun finishMission() {
        if (!isPreviewMode && bookId != 0) {
            val userId = session.getUserId()

            // Cari buku (bisa di status 0 atau 1) untuk update
            var currentBook = db.getAllBooks(0, userId).find { it.id == bookId }
            if (currentBook == null) {
                currentBook = db.getAllBooks(1, userId).find { it.id == bookId }
            }

            // Jika buku ditemukan, update progress
            val currentQuizStatus = currentBook?.isQuizPassed ?: 0

            // Update Misi Baca = 1
            db.updateMissionStatus(bookId, 1, currentQuizStatus)

            // Sync ke Firebase
            if (currentBook != null) {
                currentBook.isReadFinished = 1
                firebaseSync.saveBookToCloud(currentBook)
            }

            Toast.makeText(this, "Misi Baca Selesai! Quiz Terbuka.", Toast.LENGTH_LONG).show()
            finish()
        }
    }
}