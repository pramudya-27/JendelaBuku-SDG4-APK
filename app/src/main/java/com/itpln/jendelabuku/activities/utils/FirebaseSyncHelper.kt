package com.itpln.jendelabuku.activities.utils

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.model.BookModel

class FirebaseSyncHelper(private val context: Context) {

    private val db = DatabaseHelper(context)
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    // [SOLUSI] Tambahkan SessionManager untuk mengambil ID INT
    private val session = SessionManager(context)

    // 1. RESTORE: Ambil dari Cloud -> Simpan ke SQLite
    fun restoreDataFromCloud(onComplete: (Boolean) -> Unit) {
        val firebaseUser = auth.currentUser
        val firebaseUid = firebaseUser?.uid // ID String (Cloud)

        // [KUNCI PERBAIKAN] Ambil ID Lokal (Int) agar addBook TIDAK ERROR
        val localUserId = session.getUserId()

        if (firebaseUid == null) {
            onComplete(false)
            return
        }

        firestore.collection("users").document(firebaseUid).collection("books")
            .get()
            .addOnSuccessListener { documents ->
                for (doc in documents) {
                    val book = BookModel()
                    // Set data manual karena BookModel mungkin tidak punya empty constructor yang pas
                    book.title = doc.getString("title") ?: ""
                    book.author = doc.getString("author") ?: ""
                    book.summary = doc.getString("summary") ?: ""
                    book.status = doc.getLong("status")?.toInt() ?: 0
                    book.bookLink = doc.getString("bookLink") ?: ""
                    book.quizScore = doc.getLong("quizScore")?.toInt() ?: 0
                    book.isReadFinished = doc.getLong("isReadFinished")?.toInt() ?: 0
                    book.isQuizPassed = doc.getLong("isQuizPassed")?.toInt() ?: 0

                    // Cek biar tidak duplikat
                    val existingStatus = db.checkBookStatus(book.title, book.author, localUserId)
                    if (existingStatus == -1) {
                        // [FIX] Gunakan localUserId (INT), bukan firebaseUid (STRING)
                        db.addBook(book, localUserId)
                    }
                }
                onComplete(true)
            }
            .addOnFailureListener {
                onComplete(false)
            }
    }

    // 2. BACKUP: Simpan data ke Cloud saat progress berubah
    fun saveBookToCloud(book: BookModel) {
        val firebaseUid = auth.currentUser?.uid ?: return // Butuh ID String untuk path Firestore

        // Bersihkan judul agar aman jadi nama dokumen
        val docId = book.title.replace("[^a-zA-Z0-9]".toRegex(), "_")

        val bookData = hashMapOf(
            "title" to book.title,
            "author" to book.author,
            "summary" to book.summary,
            "status" to book.status,
            "bookLink" to book.bookLink,
            "quizScore" to book.quizScore,
            "isReadFinished" to book.isReadFinished,
            "isQuizPassed" to book.isQuizPassed,
            "last_updated" to System.currentTimeMillis()
        )

        firestore.collection("users").document(firebaseUid)
            .collection("books").document(docId)
            .set(bookData)
    }
}