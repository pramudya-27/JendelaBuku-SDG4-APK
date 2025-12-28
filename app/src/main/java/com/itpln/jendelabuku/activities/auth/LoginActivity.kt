package com.itpln.jendelabuku.activities.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.MainActivity
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.utils.FirebaseSyncHelper
import com.itpln.jendelabuku.activities.utils.SessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var session: SessionManager
    private lateinit var db: DatabaseHelper
    private lateinit var auth: FirebaseAuth
    private lateinit var firebaseSync: FirebaseSyncHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        session = SessionManager(this)
        db = DatabaseHelper(this)
        auth = FirebaseAuth.getInstance()
        firebaseSync = FirebaseSyncHelper(this)

        if (session.isLoggedIn()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_login)

        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvGoToRegister = findViewById<TextView>(R.id.tvGoToRegister)

        // Ubah hint jadi Email karena login pakai email
        etUsername.hint = "Email"

        btnLogin.setOnClickListener {
            var inputLogin = etUsername.text.toString().trim() // Bisa Email/Username
            val password = etPassword.text.toString().trim()

            if (inputLogin.isNotEmpty() && password.isNotEmpty()) {

                // 1. CEK: Apakah inputnya Username? Jika ya, cari emailnya.
                if (!android.util.Patterns.EMAIL_ADDRESS.matcher(inputLogin).matches()) {
                    val emailFromDb = db.getEmailByUsername(inputLogin)
                    if (emailFromDb != null) {
                        inputLogin = emailFromDb // Pakai email untuk login Firebase
                    } else {
                        Toast.makeText(this, "Username tidak ditemukan!", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                }

                // 2. Login ke Firebase
                auth.signInWithEmailAndPassword(inputLogin, password)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            val firebaseUser = auth.currentUser
                            val email = firebaseUser?.email ?: inputLogin

                            // 3. AMBIL DATA TERBARU DARI DB (FIX BUG DATA LAMA MUNCUL)
                            var localId = db.getUserIdByEmail(email)
                            val realUsername = db.getUsernameByEmail(email) // Ambil username yg sudah diedit

                            if (localId == -1) {
                                localId = db.addUserFromFirebase(email, realUsername)
                            }

                            // Simpan ke session
                            session.createLoginSession(realUsername, email, localId, password)

                            firebaseSync.restoreDataFromCloud {
                                val intent = Intent(this, MainActivity::class.java)
                                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                startActivity(intent)
                                finish()
                            }
                        } else {
                            Toast.makeText(this, "Login Gagal: Password/Email salah", Toast.LENGTH_SHORT).show()
                        }
                    }
            } else {
                Toast.makeText(this, "Isi kolom login!", Toast.LENGTH_SHORT).show()
            }
        }

        tvGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}