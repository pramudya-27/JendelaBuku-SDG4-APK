package com.itpln.jendelabuku.activities.database

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.itpln.jendelabuku.activities.model.BookModel
import com.itpln.jendelabuku.activities.model.UserModel

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "JendelaBuku.db"
        private const val DATABASE_VERSION = 10 // [NAIK VERSI] Tambah user_id

        // Table User
        private const val TABLE_USER = "users"
        private const val COL_USER_ID = "id"
        private const val COL_USERNAME = "username"
        private const val COL_EMAIL = "email"
        private const val COL_PASSWORD = "password"

        //AI
        // [BARU] Tabel History Sesi Chat (Untuk Menu Samping)
        private const val TABLE_SESSIONS = "chat_sessions"
        private const val COL_SESSION_ID = "session_id"
        private const val COL_SESSION_TITLE = "title" // Judul chat (biasanya prompt pertama)
        private const val COL_SESSION_TIME = "timestamp"

        // [BARU] Tabel Isi Pesan (Chat Bubble)
        private const val TABLE_MESSAGES = "chat_messages"
        private const val COL_MSG_ID = "msg_id"
        private const val COL_MSG_SESSION_ID = "session_id_fk"
        private const val COL_MSG_SENDER = "sender" // 'user' atau 'ai'
        private const val COL_MSG_TEXT = "message"
        private const val COL_MSG_IMAGE = "image_uri" // Path gambar jika ada

        // Table Book
        private const val TABLE_BOOK = "books"
        private const val COL_BOOK_ID = "id"
        private const val COL_BOOK_USER_ID = "user_id" // [BARU] ID Pemilik Buku
        private const val COL_TITLE = "title"
        private const val COL_AUTHOR = "author"
        private const val COL_SUMMARY = "summary"
        private const val COL_STATUS = "status"
        private const val COL_LINK = "book_link"
        private const val COL_HIDDEN = "is_hidden"

        // Kolom Misi
        private const val COL_READ_FINISHED = "is_read_finished"
        private const val COL_QUIZ_PASSED = "is_quiz_passed"
        private const val COL_QUIZ_SCORE = "quiz_score"

        //Kolom kuota AI
        private const val COL_AI_USAGE = "ai_usage"
    }

    override fun onCreate(db: SQLiteDatabase?) {

        // Buat Tabel Sesi
        val createSession = ("CREATE TABLE $TABLE_SESSIONS (" +
                "$COL_SESSION_ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$COL_USER_ID INTEGER," + // Relasi ke user
                "$COL_SESSION_TITLE TEXT," +
                "$COL_SESSION_TIME LONG)")

        // Buat Tabel Pesan
        val createMsg = ("CREATE TABLE $TABLE_MESSAGES (" +
                "$COL_MSG_ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$COL_MSG_SESSION_ID INTEGER," +
                "$COL_MSG_SENDER TEXT," +
                "$COL_MSG_TEXT TEXT," +
                "$COL_MSG_IMAGE TEXT)")

        db?.execSQL(createSession)
        db?.execSQL(createMsg)

        // Buat Tabel User
        // [PERBAIKAN] Saya tambahkan koma (,) sebelum COL_AI_USAGE
        val createUserTable = ("CREATE TABLE $TABLE_USER (" +
                "$COL_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$COL_USERNAME TEXT," +
                "$COL_EMAIL TEXT," +
                "$COL_PASSWORD TEXT," + // <--- PENAMBAHAN KOMA DISINI PENTING
                "$COL_AI_USAGE INTEGER DEFAULT 0)")

        // [UPDATE] Tambah kolom user_id
        val createBookTable = ("CREATE TABLE $TABLE_BOOK (" +
                "$COL_BOOK_ID INTEGER PRIMARY KEY AUTOINCREMENT," +
                "$COL_BOOK_USER_ID INTEGER," +
                "$COL_TITLE TEXT," +
                "$COL_AUTHOR TEXT," +
                "$COL_SUMMARY TEXT," +
                "$COL_STATUS INTEGER," +
                "$COL_LINK TEXT," +
                "$COL_HIDDEN INTEGER DEFAULT 0," +
                "$COL_READ_FINISHED INTEGER DEFAULT 0," +
                "$COL_QUIZ_PASSED INTEGER DEFAULT 0," +
                "$COL_QUIZ_SCORE INTEGER DEFAULT 0)")

        db?.execSQL(createUserTable)
        db?.execSQL(createBookTable)
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        // [PERBAIKAN] Ubah logika upgrade agar mengecek versi di bawah 10
        if (oldVersion < 10) {
            try {
                // 1. Tambah kolom ai_usage ke tabel users jika belum ada
                db?.execSQL("ALTER TABLE $TABLE_USER ADD COLUMN $COL_AI_USAGE INTEGER DEFAULT 0")
            } catch (e: Exception) {
                // Abaikan jika kolom sudah ada
            }

            try {
                // 2. Tambah tabel baru chat jika belum ada
                db?.execSQL("CREATE TABLE IF NOT EXISTS $TABLE_SESSIONS ($COL_SESSION_ID INTEGER PRIMARY KEY AUTOINCREMENT, $COL_USER_ID INTEGER, $COL_SESSION_TITLE TEXT, $COL_SESSION_TIME LONG)")
                db?.execSQL("CREATE TABLE IF NOT EXISTS $TABLE_MESSAGES ($COL_MSG_ID INTEGER PRIMARY KEY AUTOINCREMENT, $COL_MSG_SESSION_ID INTEGER, $COL_MSG_SENDER TEXT, $COL_MSG_TEXT TEXT, $COL_MSG_IMAGE TEXT)")
            } catch (e: Exception) { }
        }
    }

    //Chat session
    fun createChatSession(userId: Int, firstPrompt: String): Int {
        val db = this.writableDatabase
        val cv = ContentValues()
        cv.put(COL_USER_ID, userId)
        // Ambil 30 karakter pertama sebagai judul
        cv.put(COL_SESSION_TITLE, if (firstPrompt.length > 30) firstPrompt.substring(0, 30) + "..." else firstPrompt)
        cv.put(COL_SESSION_TIME, System.currentTimeMillis())
        val id = db.insert(TABLE_SESSIONS, null, cv)
        db.close()
        return id.toInt()
    }

    // 2. Simpan Pesan (User atau AI)
    fun saveChatMessage(sessionId: Int, sender: String, message: String, imageUri: String? = null) {
        val db = this.writableDatabase
        val cv = ContentValues()
        cv.put(COL_MSG_SESSION_ID, sessionId)
        cv.put(COL_MSG_SENDER, sender)
        cv.put(COL_MSG_TEXT, message)
        if (imageUri != null) cv.put(COL_MSG_IMAGE, imageUri)
        db.insert(TABLE_MESSAGES, null, cv)
        db.close()
    }

    // 3. Ambil Semua History Sesi User
    fun getAllSessions(userId: Int): ArrayList<HashMap<String, String>> {
        val list = ArrayList<HashMap<String, String>>()
        val db = this.readableDatabase
        val c = db.rawQuery("SELECT * FROM $TABLE_SESSIONS WHERE $COL_USER_ID = $userId ORDER BY $COL_SESSION_ID DESC", null)
        if (c.moveToFirst()) {
            do {
                val map = HashMap<String, String>()
                map["id"] = c.getString(c.getColumnIndexOrThrow(COL_SESSION_ID))
                map["title"] = c.getString(c.getColumnIndexOrThrow(COL_SESSION_TITLE))
                list.add(map)
            } while (c.moveToNext())
        }
        c.close()
        return list
    }

    // 4. Ambil Isi Chat dalam 1 Sesi
    fun getMessagesBySession(sessionId: Int): ArrayList<HashMap<String, String>> {
        val list = ArrayList<HashMap<String, String>>()
        val db = this.readableDatabase
        val c = db.rawQuery("SELECT * FROM $TABLE_MESSAGES WHERE $COL_MSG_SESSION_ID = $sessionId ORDER BY $COL_MSG_ID ASC", null)
        if (c.moveToFirst()) {
            do {
                val map = HashMap<String, String>()
                map["sender"] = c.getString(c.getColumnIndexOrThrow(COL_MSG_SENDER))
                map["message"] = c.getString(c.getColumnIndexOrThrow(COL_MSG_TEXT))
                map["image"] = c.getString(c.getColumnIndexOrThrow(COL_MSG_IMAGE)) ?: ""
                list.add(map)
            } while (c.moveToNext())
        }
        c.close()
        return list
    }

    // 5. Hapus Sesi History
    fun deleteSession(sessionId: Int) {
        val db = this.writableDatabase
        db.delete(TABLE_MESSAGES, "$COL_MSG_SESSION_ID=?", arrayOf(sessionId.toString()))
        db.delete(TABLE_SESSIONS, "$COL_SESSION_ID=?", arrayOf(sessionId.toString()))
        db.close()
    }

    // --- USER METHODS ---

    fun getAiUsage(userId: Int): Int {
        val db = this.readableDatabase
        var count = 0
        try {
            val cursor = db.rawQuery("SELECT $COL_AI_USAGE FROM $TABLE_USER WHERE $COL_USER_ID = ?", arrayOf(userId.toString()))
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0)
            }
            cursor.close()
        } catch (e: Exception) {
            // Jika kolom belum ada (kasus langka), return 0
            count = 0
        }
        return count
    }

    // Tambah pemakaian (+1)
    fun incrementAiUsage(userId: Int) {
        val current = getAiUsage(userId)
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_AI_USAGE, current + 1)
        db.update(TABLE_USER, values, "$COL_USER_ID=?", arrayOf(userId.toString()))
        db.close()
    }

    fun addUser(user: UserModel): Long {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_USERNAME, user.username)
        values.put(COL_EMAIL, user.email)
        values.put(COL_PASSWORD, user.password)
        val success = db.insert(TABLE_USER, null, values)
        db.close()
        return success
    }

    fun checkUser(username: String, password: String): Boolean {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT * FROM $TABLE_USER WHERE $COL_USERNAME=? AND $COL_PASSWORD=?", arrayOf(username, password))
        val exists = cursor.count > 0
        cursor.close()
        db.close()
        return exists
    }

    fun getUserEmail(username: String): String {
        val db = this.readableDatabase
        var email = ""
        val cursor = db.rawQuery("SELECT $COL_EMAIL FROM $TABLE_USER WHERE $COL_USERNAME=?", arrayOf(username))
        if (cursor.moveToFirst()) {
            email = cursor.getString(0)
        }
        cursor.close()
        db.close()
        return email
    }

    // [BARU] Ambil ID User berdasarkan username (dipakai saat login)
    fun getUserId(username: String): Int {
        val db = this.readableDatabase
        var id = -1
        val cursor = db.rawQuery("SELECT $COL_USER_ID FROM $TABLE_USER WHERE $COL_USERNAME=?", arrayOf(username))
        if (cursor.moveToFirst()) {
            id = cursor.getInt(0)
        }
        cursor.close()
        db.close()
        return id
    }

    // --- BOOK METHODS (DIPERBARUI DENGAN FILTER USER ID) ---

    // [UPDATE] Tambah parameter userId
    fun addBook(book: BookModel, userId: Int): Long {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_BOOK_USER_ID, userId) // Simpan siapa pemiliknya
        values.put(COL_TITLE, book.title)
        values.put(COL_AUTHOR, book.author)
        values.put(COL_SUMMARY, book.summary)
        values.put(COL_STATUS, book.status)
        values.put(COL_LINK, book.bookLink)
        values.put(COL_HIDDEN, 0)
        values.put(COL_READ_FINISHED, 0)
        values.put(COL_QUIZ_PASSED, 0)
        values.put(COL_QUIZ_SCORE, 0)

        val success = db.insert(TABLE_BOOK, null, values)
        db.close()
        return success
    }

    // [UPDATE] Filter buku berdasarkan userId
    fun getAllBooks(status: Int, userId: Int): ArrayList<BookModel> {
        val bookList = ArrayList<BookModel>()
        val db = this.readableDatabase
        // Tambahkan WHERE user_id = ?
        val selectQuery = "SELECT * FROM $TABLE_BOOK WHERE $COL_STATUS = $status AND $COL_BOOK_USER_ID = $userId AND $COL_HIDDEN = 0 ORDER BY $COL_BOOK_ID DESC"
        val cursor = db.rawQuery(selectQuery, null)

        if (cursor.moveToFirst()) {
            do {
                val book = BookModel()
                book.id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_BOOK_ID))
                book.title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE))
                book.author = cursor.getString(cursor.getColumnIndexOrThrow(COL_AUTHOR))
                book.summary = cursor.getString(cursor.getColumnIndexOrThrow(COL_SUMMARY))
                book.status = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STATUS))
                book.bookLink = cursor.getString(cursor.getColumnIndexOrThrow(COL_LINK)) ?: ""
                book.isReadFinished = cursor.getInt(cursor.getColumnIndexOrThrow(COL_READ_FINISHED))
                book.isQuizPassed = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUIZ_PASSED))
                book.quizScore = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUIZ_SCORE))
                bookList.add(book)
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return bookList
    }

    // [UPDATE] Search di koleksi user tertentu
    fun searchBooks(keyword: String, userId: Int): ArrayList<BookModel> {
        val bookList = ArrayList<BookModel>()
        val db = this.readableDatabase
        val selectQuery = "SELECT * FROM $TABLE_BOOK WHERE $COL_STATUS = 0 AND $COL_BOOK_USER_ID = $userId AND $COL_HIDDEN = 0 AND $COL_TITLE LIKE '%$keyword%' ORDER BY $COL_BOOK_ID DESC"
        val cursor = db.rawQuery(selectQuery, null)
        if (cursor.moveToFirst()) {
            do {
                val book = BookModel()
                book.id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_BOOK_ID))
                book.title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE))
                book.author = cursor.getString(cursor.getColumnIndexOrThrow(COL_AUTHOR))
                book.summary = cursor.getString(cursor.getColumnIndexOrThrow(COL_SUMMARY))
                book.status = cursor.getInt(cursor.getColumnIndexOrThrow(COL_STATUS))
                book.bookLink = cursor.getString(cursor.getColumnIndexOrThrow(COL_LINK)) ?: ""
                book.isReadFinished = cursor.getInt(cursor.getColumnIndexOrThrow(COL_READ_FINISHED))
                book.isQuizPassed = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUIZ_PASSED))
                book.quizScore = cursor.getInt(cursor.getColumnIndexOrThrow(COL_QUIZ_SCORE))
                bookList.add(book)
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        return bookList
    }

    // [UPDATE] Cek status buku milik user tertentu (agar tidak konflik antar user)
    fun checkBookStatus(title: String, author: String, userId: Int): Int {
        val db = this.readableDatabase
        var status = -1
        val cursor = db.rawQuery(
            "SELECT $COL_STATUS FROM $TABLE_BOOK WHERE $COL_TITLE=? AND $COL_AUTHOR=? AND $COL_BOOK_USER_ID=?",
            arrayOf(title, author, userId.toString())
        )

        if (cursor.moveToFirst()) {
            status = cursor.getInt(0)
        }
        cursor.close()
        db.close()
        return status
    }

    // [UPDATE] Hitung jumlah buku tamat milik user ini
    fun getGamificationCount(userId: Int): Int {
        val db = this.readableDatabase
        val countQuery = "SELECT COUNT(*) FROM $TABLE_BOOK WHERE $COL_STATUS = 1 AND $COL_BOOK_USER_ID = $userId"
        val cursor = db.rawQuery(countQuery, null)
        var count = 0
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0)
        }
        cursor.close()
        db.close()
        return count
    }

    // [UPDATE] Hitung XP user ini
    fun getTotalQuizScore(userId: Int): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery("SELECT SUM($COL_QUIZ_SCORE) FROM $TABLE_BOOK WHERE $COL_STATUS = 1 AND $COL_BOOK_USER_ID = $userId", null)
        var totalScore = 0
        if (cursor.moveToFirst()) {
            totalScore = cursor.getInt(0)
        }
        cursor.close()
        db.close()
        return totalScore
    }

    // --- Update Buku (Tidak perlu user ID karena ID buku sudah unik) ---
    fun updateBook(book: BookModel): Int {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_TITLE, book.title)
        values.put(COL_AUTHOR, book.author)
        values.put(COL_SUMMARY, book.summary)
        val success = db.update(TABLE_BOOK, values, "$COL_BOOK_ID=?", arrayOf(book.id.toString()))
        db.close()
        return success
    }

    fun updateBookStatus(id: Int, newStatus: Int): Int {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_STATUS, newStatus)
        val success = db.update(TABLE_BOOK, values, "$COL_BOOK_ID=?", arrayOf(id.toString()))
        db.close()
        return success
    }

    fun updateMissionStatus(id: Int, isRead: Int, isQuiz: Int): Int {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_READ_FINISHED, isRead)
        values.put(COL_QUIZ_PASSED, isQuiz)
        val success = db.update(TABLE_BOOK, values, "$COL_BOOK_ID=?", arrayOf(id.toString()))
        db.close()
        return success
    }

    fun updateQuizScore(id: Int, score: Int, isPassed: Int): Int {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_QUIZ_SCORE, score)
        values.put(COL_QUIZ_PASSED, isPassed)
        val success = db.update(TABLE_BOOK, values, "$COL_BOOK_ID=?", arrayOf(id.toString()))
        db.close()
        return success
    }

    fun deleteBookPermanent(id: Int): Int {
        val db = this.writableDatabase
        val success = db.delete(TABLE_BOOK, "$COL_BOOK_ID=?", arrayOf(id.toString()))
        db.close()
        return success
    }

    fun getUserIdByEmail(email: String): Int {
        val db = this.readableDatabase
        var userId = -1
        val cursor = db.rawQuery("SELECT $COL_USER_ID FROM $TABLE_USER WHERE $COL_EMAIL = ?", arrayOf(email))
        if (cursor.moveToFirst()) {
            userId = cursor.getInt(0)
        }
        cursor.close()
        return userId
    }

    // 2. Buat User Lokal Baru otomatis jika login pakai akun Firebase baru
    fun addUserFromFirebase(email: String, username: String): Int {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_USERNAME, username)
        values.put(COL_EMAIL, email)
        values.put(COL_PASSWORD, "firebase_login") // Password dummy untuk user cloud

        val id = db.insert(TABLE_USER, null, values)
        db.close()
        return id.toInt()
    }
    fun updateUserProfile(userId: Int, username: String, email: String, password: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put(COL_USERNAME, username)
        values.put(COL_EMAIL, email)
        values.put(COL_PASSWORD, password)

        // Update baris dimana ID user cocok
        val result = db.update(TABLE_USER, values, "$COL_USER_ID=?", arrayOf(userId.toString()))
        db.close()
        return result > 0
    }
    fun getEmailByUsername(username: String): String? {
        val db = this.readableDatabase
        var email: String? = null
        val cursor = db.rawQuery("SELECT $COL_EMAIL FROM $TABLE_USER WHERE $COL_USERNAME=?", arrayOf(username))
        if (cursor.moveToFirst()) {
            email = cursor.getString(0)
        }
        cursor.close()
        return email
    }

    // [FITUR BARU] Cari Username Asli dari Email (Agar data update setelah login)
    fun getUsernameByEmail(email: String): String {
        val db = this.readableDatabase
        var username = ""
        val cursor = db.rawQuery("SELECT $COL_USERNAME FROM $TABLE_USER WHERE $COL_EMAIL=?", arrayOf(email))
        if (cursor.moveToFirst()) {
            username = cursor.getString(0)
        }
        cursor.close()
        return if (username.isNotEmpty()) username else email.substringBefore("@")
    }

}