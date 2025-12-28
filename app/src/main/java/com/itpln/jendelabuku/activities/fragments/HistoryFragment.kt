package com.itpln.jendelabuku.activities.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.adapter.BookAdapter
import com.itpln.jendelabuku.activities.database.DatabaseHelper

class HistoryFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var db: DatabaseHelper

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        // [PERBAIKAN UTAMA]
        // Ganti R.layout.fragment_reading menjadi R.layout.fragment_history
        // (Pastikan nama file XML kamu adalah fragment_history.xml)
        val view = inflater.inflate(R.layout.fragment_history, container, false)

        // Sambungkan dengan ID RecyclerView yang baru (recyclerViewHistory)
        recyclerView = view.findViewById(R.id.recyclerViewHistory)
        recyclerView.layoutManager = LinearLayoutManager(context)

        db = DatabaseHelper(requireContext())

        return view
    }

    override fun onResume() {
        super.onResume()
        loadHistory()
    }

    private fun loadHistory() {
        // Ambil data buku dengan status 1 (Selesai / Riwayat)
        val userId = com.itpln.jendelabuku.activities.utils.SessionManager(requireContext()).getUserId()
        val list = db.getAllBooks(1, userId)

        // Kita bisa gunakan BookAdapter yang sama karena item layout-nya sama
        // Atau buat adapter khusus jika butuh tampilan beda
        recyclerView.adapter = BookAdapter(requireContext(), list)
    }
}