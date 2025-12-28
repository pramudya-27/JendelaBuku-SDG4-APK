package com.itpln.jendelabuku.activities

import android.app.Activity
import android.content.Intent
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.database.DatabaseHelper
import com.itpln.jendelabuku.activities.utils.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

class AiChatActivity : AppCompatActivity() {

    // --- CONFIG ---
    private val apiKey = "AIzaSyD__3m8Y0yXVJlCPoU30SANQzTaeidExLk"
    private val generativeModel = GenerativeModel(
        modelName = "gemini-2.5-flash",
        apiKey = apiKey
    )

    // --- COMPONENTS ---
    private lateinit var db: DatabaseHelper
    private lateinit var session: SessionManager
    private lateinit var drawerLayout: DrawerLayout

    // Chat Components
    private lateinit var rvChat: RecyclerView
    private lateinit var etMessage: EditText
    private lateinit var chatAdapter: ChatAdapter
    private val chatList = ArrayList<HashMap<String, String>>()
    private lateinit var tvQuotaInfo: TextView

    // History Components
    private lateinit var rvHistory: RecyclerView
    private lateinit var historyAdapter: HistoryAdapter
    private val historyList = ArrayList<HashMap<String, String>>()

    // Attachment
    private var selectedImageBitmap: Bitmap? = null
    private var selectedFileUri: Uri? = null
    private var selectedFileName: String? = null

    private lateinit var previewContainer: RelativeLayout
    private lateinit var imgPreview: ImageView
    private lateinit var tvFilePreview: TextView // Untuk menampilkan nama file

    private var currentSessionId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ai_chat)

        db = DatabaseHelper(this)
        session = SessionManager(this)

        initViews()
        setupListeners()
        loadHistorySidebar()
        updateQuotaUI()
    }

    private fun initViews() {
        drawerLayout = findViewById(R.id.drawerLayout)
        etMessage = findViewById(R.id.etMessage)
        previewContainer = findViewById(R.id.previewContainer)
        imgPreview = findViewById(R.id.imgPreview)
        tvFilePreview = findViewById(R.id.tvFilePreview) // Pastikan ID ini ada di XML nanti
        tvQuotaInfo = findViewById(R.id.tvQuotaInfo) // ID di sidebar atau header

        rvChat = findViewById(R.id.rvChat)
        rvChat.layoutManager = LinearLayoutManager(this)
        chatAdapter = ChatAdapter(chatList)
        rvChat.adapter = chatAdapter

        rvHistory = findViewById(R.id.rvHistory)
        rvHistory.layoutManager = LinearLayoutManager(this)
        historyAdapter = HistoryAdapter(historyList)
        rvHistory.adapter = historyAdapter
    }

    private fun setupListeners() {
        // Tombol Kembali (Back)
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish() // Kembali ke halaman sebelumnya
        }

        // Buka Menu History
        findViewById<ImageView>(R.id.btnMenu).setOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        // Chat Baru
        findViewById<ImageView>(R.id.btnNewChat).setOnClickListener {
            startNewChat()
        }

        // Tombol Attach (Klip) -> Muncul Pilihan
        findViewById<ImageView>(R.id.btnAttach).setOnClickListener {
            showAttachmentOptions()
        }

        // Hapus Preview Lampiran
        findViewById<ImageView>(R.id.btnClosePreview).setOnClickListener {
            clearAttachment()
        }

        // Kirim Pesan
        findViewById<ImageView>(R.id.btnSend).setOnClickListener {
            checkQuotaAndSend()
        }
    }

    // --- LOGIKA LAMPIRAN (GAMBAR / FILE) ---

    private fun showAttachmentOptions() {
        val options = arrayOf("Galeri Foto (Gambar)", "File Dokumen (PDF, Word, TXT, dll)")
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Pilih Lampiran")
        builder.setItems(options) { _, which ->
            when (which) {
                0 -> openImagePicker()
                1 -> openFilePicker()
            }
        }
        builder.show()
    }

    private fun openImagePicker() {
        val intent = Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        imagePickerLauncher.launch(intent)
    }

    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        // Mime types untuk dokumen umum
        intent.type = "*/*"
        val mimeTypes = arrayOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document", // Docx
            "text/plain",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation", // Pptx
            "application/epub+zip",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" // Xlsx
        )
        intent.putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
        filePickerLauncher.launch(intent)
    }

    // Launcher Gambar
    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data?.data != null) {
            val uri = result.data!!.data!!
            try {
                val inputStream: InputStream? = contentResolver.openInputStream(uri)
                selectedImageBitmap = BitmapFactory.decodeStream(inputStream)
                selectedFileUri = null // Reset file jika pilih gambar

                // Tampilkan Preview
                imgPreview.setImageBitmap(selectedImageBitmap)
                imgPreview.visibility = View.VISIBLE
                tvFilePreview.visibility = View.GONE
                previewContainer.visibility = View.VISIBLE
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal memuat gambar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Launcher File
    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data?.data != null) {
            val uri = result.data!!.data!!
            selectedFileUri = uri
            selectedImageBitmap = null // Reset gambar jika pilih file

            // Ambil Nama File
            selectedFileName = getFileName(uri)

            // Tampilkan Preview Nama File
            tvFilePreview.text = "\uD83D\uDCC4 $selectedFileName"
            tvFilePreview.visibility = View.VISIBLE
            imgPreview.visibility = View.GONE
            previewContainer.visibility = View.VISIBLE
        }
    }

    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
            try {
                if (cursor != null && cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if(index >= 0) result = cursor.getString(index)
                }
            } finally {
                cursor?.close()
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != null && cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result ?: "File tidak dikenal"
    }

    private fun clearAttachment() {
        selectedImageBitmap = null
        selectedFileUri = null
        previewContainer.visibility = View.GONE
    }

    // --- LOGIKA KUOTA & KIRIM ---

    private fun checkQuotaAndSend() {
        val userId = session.getUserId()
        val used = db.getAiUsage(userId)

        // 1. CEK KUOTA (Max 5)
        if (used >= 5) {
            showPremiumDialog()
            return
        }

        // 2. KIRIM PESAN
        val prompt = etMessage.text.toString().trim()
        if (prompt.isNotEmpty() || selectedImageBitmap != null || selectedFileUri != null) {
            sendMessage(prompt)
        } else {
            Toast.makeText(this, "Ketik pesan atau pilih lampiran", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showPremiumDialog() {
        AlertDialog.Builder(this)
            .setTitle("Kuota Habis! \uD83D\uDE22")
            .setMessage("Anda telah mencapai batas 5 pertanyaan gratis. Silakan hubungi Admin untuk upgrade akun agar bisa bertanya sepuasnya.")
            .setPositiveButton("Hubungi Admin (WA)") { _, _ ->
                val phoneNumber = "6285772516271"
                val url = "https://api.whatsapp.com/send?phone=$phoneNumber&text=Halo%20Admin%20JendelaBuku,%20saya%20ingin%20upgrade%20kuota%20AI."
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this, "WhatsApp tidak terinstall", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun sendMessage(prompt: String) {
        val userId = session.getUserId()

        // Buat Sesi Baru jika belum ada
        if (currentSessionId == -1) {
            val title = if(prompt.isNotEmpty()) prompt else "Attachment Query"
            currentSessionId = db.createChatSession(userId, title)
            loadHistorySidebar()
        }

        // --- SIAPKAN DATA PESAN ---
        val userMap = HashMap<String, String>()
        userMap["sender"] = "user"
        userMap["message"] = prompt

        // Cek Lampiran untuk Tampilan UI Chat
        var imageUriStr: String? = null
        if (selectedImageBitmap != null) {
            // Kita tidak simpan bitmap ke DB karena berat, simpan string penanda saja
            imageUriStr = "image_bitmap"
            userMap["image"] = "yes"
        } else if (selectedFileUri != null) {
            userMap["message"] = "$prompt\n[File Terlampir: $selectedFileName]"
        }

        // Update UI Chat
        chatList.add(userMap)
        chatAdapter.notifyItemInserted(chatList.size - 1)
        rvChat.scrollToPosition(chatList.size - 1)
        etMessage.setText("")

        // Simpan User Msg ke DB
        db.saveChatMessage(currentSessionId, "user", prompt)

        // --- PERSIAPAN KIRIM KE AI ---
        val bitmapToSend = selectedImageBitmap
        var textContentToSend = prompt

        // Jika ada file teks/dokumen, coba baca isinya (Sederhana)
        if (selectedFileUri != null) {
            try {
                // Baca isi file sebagai teks (jika txt/csv/log)
                val inputStream = contentResolver.openInputStream(selectedFileUri!!)
                val reader = BufferedReader(InputStreamReader(inputStream))
                val sb = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    sb.append(line).append("\n")
                }
                reader.close()

                // Tambahkan isi file ke prompt agar AI bisa baca
                // Batasi agar tidak terlalu panjang (misal 2000 karakter awal)
                val fileContent = sb.toString().take(5000)
                textContentToSend += "\n\n[Isi File '$selectedFileName':]\n$fileContent"
            } catch (e: Exception) {
                // Jika file binary (PDF/DOC) tidak bisa dibaca langsung stream text-nya
                textContentToSend += "\n\n[User melampirkan file: $selectedFileName. Tolong berikan jawaban umum terkait topik file ini karena saya belum bisa membaca isinya secara penuh.]"
            }
        }

        // Reset UI Lampiran
        clearAttachment()

        // UI Loading
        val loadingMap = HashMap<String, String>()
        loadingMap["sender"] = "ai"
        loadingMap["message"] = "Sedang berpikir..."
        chatList.add(loadingMap)
        val loadingIndex = chatList.size - 1
        chatAdapter.notifyItemInserted(loadingIndex)

        // --- PROSES API ---
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val inputContent = content {
                    if (bitmapToSend != null) {
                        image(bitmapToSend)
                    }
                    text(textContentToSend)
                }

                val response = generativeModel.generateContent(inputContent)
                val answer = response.text ?: "Maaf, saya tidak mengerti."

                withContext(Dispatchers.Main) {
                    chatList[loadingIndex]["message"] = answer
                    chatAdapter.notifyItemChanged(loadingIndex)

                    // Simpan & Update Kuota
                    db.saveChatMessage(currentSessionId, "ai", answer)
                    db.incrementAiUsage(userId)
                    updateQuotaUI()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    chatList[loadingIndex]["message"] = "Error: ${e.message}"
                    chatAdapter.notifyItemChanged(loadingIndex)
                }
            }
        }
    }

    private fun updateQuotaUI() {
        val used = db.getAiUsage(session.getUserId())
        val sisa = 5 - used
        tvQuotaInfo.text = "Sisa: ${if(sisa < 0) 0 else sisa}"
    }

    private fun loadHistorySidebar() {
        historyList.clear()
        historyList.addAll(db.getAllSessions(session.getUserId()))
        historyAdapter.notifyDataSetChanged()
    }

    private fun startNewChat() {
        currentSessionId = -1
        chatList.clear()
        chatAdapter.notifyDataSetChanged()
        drawerLayout.closeDrawer(GravityCompat.START)
    }

    private fun loadChatSession(sessionId: Int) {
        currentSessionId = sessionId
        chatList.clear()
        chatList.addAll(db.getMessagesBySession(sessionId))
        chatAdapter.notifyDataSetChanged()
        rvChat.scrollToPosition(chatList.size - 1)
        drawerLayout.closeDrawer(GravityCompat.START)
    }

    // --- ADAPTERS (SAMA SEPERTI SEBELUMNYA) ---
    inner class ChatAdapter(private val items: ArrayList<HashMap<String, String>>) : RecyclerView.Adapter<ChatAdapter.ViewHolder>() {
        inner class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvMsg: TextView = v.findViewById(R.id.tvMessageBody)
            val tvSender: TextView = v.findViewById(R.id.tvSenderName)
            val container: LinearLayout = v.findViewById(R.id.containerBubble)
            val img: ImageView = v.findViewById(R.id.imgChatAttachment)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_chat_bubble, parent, false))
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvMsg.text = item["message"]

            if (item["image"] == "yes") {
                holder.img.visibility = View.VISIBLE
                holder.img.setImageResource(R.drawable.ic_image) // Gambar placeholder atau bitmap asli
            } else {
                holder.img.visibility = View.GONE
            }

            if (item["sender"] == "user") {
                holder.tvSender.text = "Anda"
                holder.container.setBackgroundColor(android.graphics.Color.parseColor("#E3F2FD"))
                (holder.itemView as LinearLayout).gravity = android.view.Gravity.END
            } else {
                holder.tvSender.text = "Librarian AI"
                holder.container.setBackgroundColor(android.graphics.Color.WHITE)
                (holder.itemView as LinearLayout).gravity = android.view.Gravity.START
            }
        }
        override fun getItemCount() = items.size
    }

    inner class HistoryAdapter(private val items: ArrayList<HashMap<String, String>>) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {
        inner class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
            val tvTitle: TextView = v.findViewById(R.id.tvSessionTitle)
            val btnDel: ImageView = v.findViewById(R.id.btnDeleteSession)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_history_session, parent, false))
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.tvTitle.text = item["title"]
            holder.itemView.setOnClickListener { loadChatSession(item["id"]!!.toInt()) }
            holder.btnDel.setOnClickListener {
                db.deleteSession(item["id"]!!.toInt())
                loadHistorySidebar()
                if (currentSessionId == item["id"]!!.toInt()) startNewChat()
            }
        }
        override fun getItemCount() = items.size
    }
}