package com.itpln.jendelabuku.activities

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.utils.SessionManager

class TutorialActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var btnNext: Button
    private lateinit var tvIndicator: TextView
    private lateinit var session: SessionManager

    // Data Tutorial
    private val tutorialData = listOf(
        Triple("Baca & Misi", "Baca buku pilihanmu dan baca selama 1 menit untuk menyelesaikan misi baca.", R.drawable.ic_book),
        Triple("Quiz Otomatis", "Selesaikan Quiz yang dibuat otomatis dari isi buku. Raih nilai minimal 80!", R.drawable.ic_quiz), // Pastikan icon ada
        Triple("Naik Level", "Kumpulkan XP, naikkan Rank dari Newbie hingga Sastrawan Legendaris.", R.drawable.ic_person),
        Triple("Reward Eksklusif", "Dapatkan bingkai foto eksklusif dan Sertifikat Digital saat mencapai level tertinggi.", R.drawable.ic_star)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tutorial)

        session = SessionManager(this)

        viewPager = findViewById(R.id.viewPagerTutorial)
        btnNext = findViewById(R.id.btnNextTutorial)
        tvIndicator = findViewById(R.id.tvIndicator)

        // Set Adapter
        viewPager.adapter = TutorialAdapter(tutorialData)

        // Listener saat slide berubah
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateUI(position)
            }
        })

        // Tombol Next
        btnNext.setOnClickListener {
            val current = viewPager.currentItem
            if (current < tutorialData.size - 1) {
                viewPager.currentItem = current + 1
            } else {
                finishTutorial()
            }
        }
    }

    private fun updateUI(position: Int) {
        tvIndicator.text = "${position + 1}/${tutorialData.size}"

        if (position == tutorialData.size - 1) {
            btnNext.text = "Mulai Sekarang!"
        } else {
            btnNext.text = "Lanjut"
        }
    }

    private fun finishTutorial() {
        // Tandai sudah selesai
        session.setTutorialFinished(true)

        // Pindah ke MainActivity
        val intent = Intent(this, MainActivity::class.java)
        // Clear task agar user tidak bisa back ke tutorial
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    // --- INNER CLASS ADAPTER ---
    inner class TutorialAdapter(private val items: List<Triple<String, String, Int>>) :
        RecyclerView.Adapter<TutorialAdapter.ViewHolder>() {

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val img: ImageView = view.findViewById(R.id.imgTutorial)
            val title: TextView = view.findViewById(R.id.tvTutorialTitle)
            val desc: TextView = view.findViewById(R.id.tvTutorialDesc)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_tutorial, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.title.text = item.first
            holder.desc.text = item.second
            holder.img.setImageResource(item.third)
        }

        override fun getItemCount(): Int = items.size
    }
}