package com.itpln.jendelabuku.activities.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.model.UserModel
import com.itpln.jendelabuku.activities.utils.SessionManager

class RegisterActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var session: SessionManager

    // [BARU] Firebase
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        db = DatabaseHelper(this)
        session = SessionManager(this)
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvGoToLogin = findViewById<TextView>(R.id.tvGoToLogin)

        btnRegister.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            // 1. Validasi Input
            if (email.isEmpty() || username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Mohon isi semua data!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (password.length < 6) {
                Toast.makeText(this, "Password minimal 6 karakter", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Cek Username di Firestore (Cloud)
            btnRegister.isEnabled = false
            btnRegister.text = "Mengecek..."

            firestore.collection("users")
                .whereEqualTo("username", username)
                .get()
                .addOnSuccessListener { documents ->
                    if (!documents.isEmpty) {
                        Toast.makeText(this, "Username sudah dipakai, cari yang lain!", Toast.LENGTH_SHORT).show()
                        btnRegister.isEnabled = true
                        btnRegister.text = "Daftar"
                    } else {
                        // Username Aman -> Lanjut Register Firebase Auth
                        registerToFirebase(email, username, password)
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Gagal cek username (Cek Internet)", Toast.LENGTH_SHORT).show()
                    btnRegister.isEnabled = true
                    btnRegister.text = "Daftar"
                }
        }

        tvGoToLogin.setOnClickListener { finish() }
    }

    private fun registerToFirebase(email: String, username: String, pass: String) {
        auth.createUserWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val firebaseUid = auth.currentUser?.uid

                    // Simpan data user ke Firestore
                    val userMap = hashMapOf("username" to username, "email" to email)
                    if (firebaseUid != null) {
                        firestore.collection("users").document(firebaseUid).set(userMap)
                    }

                    // Simpan juga ke SQLite Lokal (Backup Offline)
                    val userLocal = UserModel(username = username, email = email, password = pass)
                    db.addUser(userLocal)

                    Toast.makeText(this, "Registrasi Berhasil!", Toast.LENGTH_SHORT).show()

                    // Langsung arahkan ke Login
                    val intent = Intent(this, LoginActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this, "Gagal: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                    val btnRegister = findViewById<Button>(R.id.btnRegister)
                    btnRegister.isEnabled = true
                    btnRegister.text = "Daftar"
                }
            }
    }
}