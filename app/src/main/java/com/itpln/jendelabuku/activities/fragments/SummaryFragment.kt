package com.itpln.jendelabuku.activities.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.adapter.SummaryAdapter
import com.itpln.jendelabuku.activities.database.DatabaseHelper

class SummaryFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var db: DatabaseHelper

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        // [PERBAIKAN] Gunakan layout khusus summary yg baru dibuat
        val view = inflater.inflate(R.layout.fragment_summary, container, false)

        // Tidak perlu lagi menyembunyikan search bar dsb, karena di layout ini memang tidak ada.

        // Sambungkan ke ID RecyclerView yang baru
        recyclerView = view.findViewById(R.id.recyclerViewSummary)
        recyclerView.layoutManager = LinearLayoutManager(context)

        db = DatabaseHelper(requireContext())

        return view
    }

    override fun onResume() {
        super.onResume()
        loadSummaries()
    }

    private fun loadSummaries() {
        // HANYA MUAT STATUS 2 (RINGKASAN MANUAL)
        val userId = com.itpln.jendelabuku.activities.utils.SessionManager(requireContext()).getUserId()
        val list = db.getAllBooks(2, userId)
        recyclerView.adapter = SummaryAdapter(requireContext(), list)
    }
}