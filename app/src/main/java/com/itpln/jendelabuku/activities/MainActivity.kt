package com.itpln.jendelabuku.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.fragments.HistoryFragment
import com.itpln.jendelabuku.activities.fragments.OnlineLibraryFragment
import com.itpln.jendelabuku.activities.fragments.ProfileFragment
import com.itpln.jendelabuku.activities.fragments.ReadingFragment
import com.itpln.jendelabuku.activities.fragments.SummaryFragment
import com.itpln.jendelabuku.activities.utils.SessionManager

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // [LOGIKA BARU - CEK TUTORIAL DI AWAL]
        val session = SessionManager(this)

        // Hanya munculkan tutorial jika user BARU SAJA REGISTER
        if (session.isJustRegistered()) {

            // 1. Matikan penanda agar saat login berikutnya tidak muncul lagi
            session.setJustRegistered(false)

            // 2. Tandai tutorial selesai secara sistem
            session.setTutorialFinished(true)

            // 3. Buka Tutorial Activity
            val intent = Intent(this, TutorialActivity::class.java)
            startActivity(intent)
            finish() // Tutup MainActivity agar tidak numpuk
            return // Stop eksekusi kode di bawah
        }

        // --- Inisialisasi View & Navigasi ---
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAddSummary)
        val fabAi = findViewById<FloatingActionButton>(R.id.fabAiChat)


        // Default Load
        loadFragment(ReadingFragment())

        // Logic FAB Klik
        fabAdd.setOnClickListener {
            val intent = Intent(this, AddEditActivity::class.java)
            intent.putExtra("is_manual_summary", true)
            startActivity(intent)
        }

        fabAi.setOnClickListener {
            startActivity(Intent(this, AiChatActivity::class.java))
        }

        bottomNav.setOnItemSelectedListener { item ->
            var selectedFragment: Fragment? = null

            when (item.itemId) {
                R.id.navigation_reading -> {
                    selectedFragment = ReadingFragment()
                    fabAdd.visibility = View.GONE
                    fabAi.visibility = View.VISIBLE
                }
                R.id.navigation_online -> {
                    selectedFragment = OnlineLibraryFragment()
                    fabAdd.visibility = View.GONE
                    fabAi.visibility = View.VISIBLE
                }
                R.id.navigation_summary -> {
                    selectedFragment = SummaryFragment()
                    fabAdd.visibility = View.VISIBLE
                    fabAi.visibility = View.VISIBLE
                }
                R.id.navigation_history -> {
                    selectedFragment = HistoryFragment()
                    fabAdd.visibility = View.GONE
                    fabAi.visibility = View.VISIBLE
                }
                R.id.navigation_profile -> {
                    selectedFragment = ProfileFragment()
                    fabAdd.visibility = View.GONE
                    fabAi.visibility = View.VISIBLE
                }
            }
            if (selectedFragment != null) {
                loadFragment(selectedFragment)
            }
            true
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
}