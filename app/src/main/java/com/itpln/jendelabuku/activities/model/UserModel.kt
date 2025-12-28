package com.itpln.jendelabuku.activities.model

data class UserModel(
    var id: Int = 0,
    var username: String = "",
    var email: String = "", // [BARU]
    var password: String = ""
)