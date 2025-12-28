package com.itpln.jendelabuku.activities.fragments

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.InputType
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.TutorialActivity
import com.itpln.jendelabuku.activities.auth.LoginActivity
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.utils.SessionManager
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.min

class ProfileFragment : Fragment() {

    private lateinit var session: SessionManager
    private lateinit var db: DatabaseHelper
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    // UI Components (Sesuai ID di XML Anda)
    private lateinit var cvProfileContainer: MaterialCardView
    private lateinit var imgProfile: ImageView

    // Casting TextView di XML menjadi EditText di Kode agar bisa diedit
    private lateinit var tvUsername: EditText
    private lateinit var tvEmail: EditText
    private lateinit var tvPassword: EditText

    private lateinit var tvLevelName: TextView
    private lateinit var tvBooksCount: TextView
    private lateinit var containerStars: LinearLayout

    private lateinit var btnEditProfile: TextView
    private lateinit var btnCancelEdit: TextView

    private lateinit var btnLogout: Button
    private lateinit var btnDownloadCert: Button
    private lateinit var btnReplayTutorial: Button
    private lateinit var btnContactWA: Button
    private lateinit var btnContactEmail: Button

    private var isEditMode = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        session = SessionManager(requireContext())
        db = DatabaseHelper(requireContext())
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // BINDING VIEW (SESUAI ID XML ANDA)
        cvProfileContainer = view.findViewById(R.id.cvProfileContainer)
        imgProfile = view.findViewById(R.id.imgProfile)

        // Di XML ID-nya tv...Profile, tapi tipenya EditText. Ini benar.
        tvUsername = view.findViewById(R.id.tvUsernameProfile)
        tvEmail = view.findViewById(R.id.tvEmailProfile)
        tvPassword = view.findViewById(R.id.tvPasswordProfile)

        tvLevelName = view.findViewById(R.id.tvLevelName)
        tvBooksCount = view.findViewById(R.id.tvBooksCount)
        containerStars = view.findViewById(R.id.containerStars)

        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        btnCancelEdit = view.findViewById(R.id.btnCancelEdit)

        btnLogout = view.findViewById(R.id.btnLogout)
        btnDownloadCert = view.findViewById(R.id.btnDownloadCert)
        btnReplayTutorial = view.findViewById(R.id.btnReplayTutorial)
        btnContactWA = view.findViewById(R.id.btnContactWA)
        btnContactEmail = view.findViewById(R.id.btnContactEmail)

        // Load Data
        loadUserData()
        updateGamificationStats() // Update Level & Warna Bintang
        loadProfileData()

        // --- LISTENER EDIT PROFIL ---
        btnEditProfile.setOnClickListener {
            if (!isEditMode) enableEditMode(true) else showConfirmPasswordDialog()
        }

        btnCancelEdit.setOnClickListener {
            enableEditMode(false)
            loadUserData()
        }

        // --- LISTENER GANTI FOTO ---
        imgProfile.setOnClickListener { showAvatarOptions() }

        // --- NAVIGASI ---
        btnLogout.setOnClickListener {
            session.logout()
            val intent = Intent(requireContext(), LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
        btnReplayTutorial.setOnClickListener { startActivity(Intent(requireContext(), TutorialActivity::class.java)) }
        btnContactWA.setOnClickListener {
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=6285772516271"))) }
            catch(e:Exception){ Toast.makeText(context, "WA error", Toast.LENGTH_SHORT).show() }
        }
        btnContactEmail.setOnClickListener {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf("diopramudya73@gmail.com"))
            }
            try { startActivity(intent) } catch (e: Exception) {}
        }
        btnDownloadCert.setOnClickListener { generateCertificatePdf() }

        return view
    }

    // --- UPDATE LEVEL & WARNA BINTANG ---
    private fun updateGamificationStats() {
        val userId = session.getUserId()
        val finishedCount = db.getGamificationCount(userId)
        val totalQuizScore = db.getTotalQuizScore(userId)
        val currentXP = (finishedCount * 10) + totalQuizScore

        tvBooksCount.text = "$finishedCount Buku Selesai | $currentXP XP"

        var rankName = ""
        var rankColor = 0
        var borderColor = 0
        var starCount = 1
        var isLegendary = false

        // LOGIKA LEVEL (Sesuai Kode Anda)
        when {
            currentXP <= 200 -> {
                rankName = "New Visitor"
                rankColor = Color.parseColor("#808080") // Abu-abu
                borderColor = Color.TRANSPARENT
                starCount = 1
            }
            currentXP in 201..500 -> {
                rankName = "Bookworm"
                rankColor = Color.parseColor("#CD7F32") // Perunggu
                borderColor = Color.TRANSPARENT
                starCount = 2
            }
            currentXP in 501..1000 -> {
                rankName = "Librarian"
                rankColor = Color.parseColor("#C0C0C0") // Perak
                borderColor = Color.parseColor("#1976D2")
                starCount = 3
            }
            currentXP in 1001..2000 -> {
                rankName = "Literacy Kurator"
                rankColor = Color.parseColor("#FFD700") // Emas
                borderColor = Color.parseColor("#FFD700")
                starCount = 4
            }
            else -> {
                rankName = "Sastrawan Legendaris"
                rankColor = Color.parseColor("#00E5FF") // Biru Berlian
                borderColor = Color.parseColor("#00E5FF")
                starCount = 5
                isLegendary = true
            }
        }

        // Set Teks & Background Level
        tvLevelName.text = rankName
        val bg = tvLevelName.background
        if (bg is GradientDrawable) {
            bg.setColor(rankColor)
        } else {
            tvLevelName.setBackgroundColor(rankColor)
        }

        // Set Border Foto
        cvProfileContainer.strokeColor = borderColor
        cvProfileContainer.strokeWidth = if (borderColor != Color.TRANSPARENT) (4 * resources.displayMetrics.density).toInt() else 0

        // Set Bintang & WARNA BINTANG SESUAI RANK
        containerStars.removeAllViews()
        val starSize = (24 * resources.displayMetrics.density).toInt()
        for (i in 1..starCount) {
            val star = ImageView(context)
            star.setImageResource(R.drawable.ic_star) // Pastikan Anda punya ic_star di drawable

            // [FIX] Warna Bintang Mengikuti rankColor (Abu, Perunggu, Perak, Emas, Biru)
            star.setColorFilter(rankColor)

            val params = LinearLayout.LayoutParams(starSize, starSize)
            star.layoutParams = params
            containerStars.addView(star)
        }
        btnDownloadCert.visibility = if (isLegendary) View.VISIBLE else View.GONE
    }

    // --- POPUP PILIHAN AVATAR (HAPUS/KAMERA/GALERI) ---
    private fun showAvatarOptions() {
        val options = arrayOf("Ambil Foto (Kamera)", "Pilih dari Galeri", "Hapus Foto (Default)")
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Ganti Foto Profil")
        builder.setItems(options) { _, which ->
            when (which) {
                0 -> checkCameraPermission()
                1 -> openGallery()
                2 -> deleteProfilePhoto()
            }
        }
        builder.show()
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private val requestCameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) openCamera() else Toast.makeText(context, "Izin kamera diperlukan", Toast.LENGTH_SHORT).show()
    }

    private fun openCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        try { cameraLauncher.launch(intent) } catch (e: Exception) {
            Toast.makeText(context, "Gagal membuka kamera", Toast.LENGTH_SHORT).show()
        }
    }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val bitmap = result.data?.extras?.get("data") as? Bitmap
            if (bitmap != null) processAndSaveBitmap(bitmap)
        }
    }

    private fun openGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        galleryLauncher.launch(intent)
    }

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data?.data != null) {
            try {
                val inputStream = requireContext().contentResolver.openInputStream(result.data!!.data!!)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                processAndSaveBitmap(bitmap)
            } catch (e: Exception) { }
        }
    }

    private fun deleteProfilePhoto() {
        session.saveProfilePhoto("")
        imgProfile.setImageResource(R.drawable.ic_person)
        Toast.makeText(context, "Foto profil dihapus (Kembali ke Default)", Toast.LENGTH_SHORT).show()
    }

    private fun processAndSaveBitmap(original: Bitmap) {
        val dimension = min(original.width, original.height)
        val xOffset = (original.width - dimension) / 2
        val yOffset = (original.height - dimension) / 2
        val squareBitmap = Bitmap.createBitmap(original, xOffset, yOffset, dimension, dimension)
        val resizedBitmap = Bitmap.createScaledBitmap(squareBitmap, 250, 250, true)

        imgProfile.setImageBitmap(resizedBitmap)
        saveImageToSession(resizedBitmap)
    }

    private fun saveImageToSession(bitmap: Bitmap) {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, stream)
        val str = Base64.encodeToString(stream.toByteArray(), Base64.DEFAULT)
        session.saveProfilePhoto(str)
        Toast.makeText(context, "Foto Tersimpan", Toast.LENGTH_SHORT).show()
    }

    // --- MODE EDIT & SIMPAN DATA ---
    private fun enableEditMode(enable: Boolean) {
        isEditMode = enable
        tvUsername.isEnabled = enable
        tvEmail.isEnabled = enable
        tvPassword.isEnabled = enable

        if (enable) {
            btnEditProfile.text = "Simpan"
            btnEditProfile.setTextColor(Color.GREEN) // Indikator Simpan
            btnCancelEdit.visibility = View.VISIBLE

            // Password kosongkan biar user isi baru
            tvPassword.setText("")
            tvPassword.hint = "Isi password baru (Opsional)"
        } else {
            btnEditProfile.text = "Edit"
            btnEditProfile.setTextColor(Color.parseColor("#00796B")) // Warna Primary
            btnCancelEdit.visibility = View.GONE
            tvPassword.hint = ""
        }
    }

    private fun showConfirmPasswordDialog() {
        val input = EditText(requireContext())
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        input.hint = "Masukkan Password Lama"
        AlertDialog.Builder(requireContext())
            .setTitle("Verifikasi Keamanan")
            .setMessage("Masukkan password saat ini untuk menyimpan perubahan.")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->
                if (input.text.isNotEmpty()) performUpdate(input.text.toString())
                else Toast.makeText(context, "Password diperlukan!", Toast.LENGTH_SHORT).show()
            }.setNegativeButton("Batal", null).show()
    }

    private fun performUpdate(currentPass: String) {
        val newU = tvUsername.text.toString().trim()
        val newE = tvEmail.text.toString().trim()
        val newP = tvPassword.text.toString().trim()

        val user = auth.currentUser
        if (user != null && user.email != null) {
            val cred = EmailAuthProvider.getCredential(user.email!!, currentPass)
            user.reauthenticate(cred).addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    if (newE != user.email) user.verifyBeforeUpdateEmail(newE)
                    if (newP.isNotEmpty()) user.updatePassword(newP)

                    saveData(newU, newE, if(newP.isNotEmpty()) newP else currentPass)
                } else Toast.makeText(context, "Password Lama Salah!", Toast.LENGTH_SHORT).show()
            }
        } else {
            // Offline Mode (Tanpa Firebase)
            saveData(newU, newE, if(newP.isNotEmpty()) newP else session.getPassword())
        }
    }

    private fun saveData(u: String, e: String, p: String) {
        // Update SQLite & Session agar data tetap tersimpan saat login ulang
        db.updateUserProfile(session.getUserId(), u, e, p)
        session.updateSession(u, e, p)

        val uid = auth.currentUser?.uid
        if (uid != null) firestore.collection("users").document(uid).update(mapOf("username" to u, "email" to e))

        Toast.makeText(context, "Profil Berhasil Diupdate!", Toast.LENGTH_SHORT).show()
        enableEditMode(false)
        loadUserData()
    }

    private fun loadUserData() {
        tvUsername.setText(session.getUsername())
        tvEmail.setText(session.getEmail())
        val p = session.getPassword()
        tvPassword.setText(if (p.isNotEmpty()) "•".repeat(p.length) else "••••••")
    }

    private fun loadProfileData() {
        val str = session.getProfilePhoto()
        if (!str.isNullOrEmpty()) {
            val bytes = Base64.decode(str, Base64.DEFAULT)
            imgProfile.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
        } else {
            imgProfile.setImageResource(R.drawable.ic_person)
        }
    }

    private fun generateCertificatePdf() { Toast.makeText(context, "Download Sertifikat...", Toast.LENGTH_SHORT).show() }
}