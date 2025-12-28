package com.itpln.jendelabuku.activities.fragments

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.itpln.jendelabuku.R
import com.itpln.jendelabuku.activities.adapter.BookAdapter
import com.itpln.jendelabuku.activities.database.DatabaseHelper

class ReadingFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: BookAdapter
    private lateinit var db: DatabaseHelper
    private lateinit var etSearch: EditText

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_reading, container, false)

        db = DatabaseHelper(requireContext())
        recyclerView = view.findViewById(R.id.recyclerViewReading)
        etSearch = view.findViewById(R.id.etSearchLocal)

        // HAPUS KODE TOMBOL BTNOPENLIBRARY DARI SINI

        recyclerView.layoutManager = LinearLayoutManager(context)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchData(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        return view
    }

    override fun onResume() {
        super.onResume()
        loadData()
    }

    private fun loadData() {
        val userId = com.itpln.jendelabuku.activities.utils.SessionManager(requireContext()).getUserId()
        val listBooks = db.getAllBooks(0, userId) // Hanya status 0
        adapter = BookAdapter(requireContext(), listBooks)
        recyclerView.adapter = adapter
    }

    private fun searchData(keyword: String) {
        val userId = com.itpln.jendelabuku.activities.utils.SessionManager(requireContext()).getUserId()
        val listBooks = db.searchBooks(keyword, userId)
        adapter = BookAdapter(requireContext(), listBooks)
        recyclerView.adapter = adapter
    }
}