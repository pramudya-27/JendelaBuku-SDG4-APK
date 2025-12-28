package com.itpln.jendelabuku.activities.model

import java.io.Serializable

data class BookModel(
    var id: Int = 0,
    var title: String = "",
    var author: String = "",
    var summary: String = "",
    var status: Int = 0,
    var bookLink: String = "",
    var isHidden: Int = 0,
    // Status Misi
    var isReadFinished: Int = 0,
    var isQuizPassed: Int = 0,
    // [BARU] Simpan Nilai Angka
    var quizScore: Int = 0
) : Serializable