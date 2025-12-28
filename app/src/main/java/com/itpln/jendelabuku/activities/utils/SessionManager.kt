package com.itpln.jendelabuku.activities.utils

import android.content.Context
import android.content.SharedPreferences

class SessionManager(context: Context) {
    private var pref: SharedPreferences = context.getSharedPreferences("JendelaBukuSession", Context.MODE_PRIVATE)
    private var editor: SharedPreferences.Editor = pref.edit()

    companion object {
        private const val IS_LOGIN = "IsLoggedIn"
        private const val KEY_USERNAME = "username"
        private const val KEY_EMAIL = "email"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_PASSWORD = "password" // Key Password
        private const val KEY_PHOTO = "profile_photo"

        // Key untuk Tutorial (Agar tidak error di MainActivity)
        private const val KEY_IS_TUTORIAL_FINISHED = "is_tutorial_finished"
        private const val KEY_JUST_REGISTERED = "is_just_registered"
    }

    // Update Session tanpa logout
    fun updateSession(username: String, email: String, password: String) {
        editor.putString(KEY_USERNAME, username)
        editor.putString(KEY_EMAIL, email)
        editor.putString(KEY_PASSWORD, password)
        editor.commit()
    }

    // Login Session (4 Parameter)
    fun createLoginSession(username: String, email: String, userId: Int, password: String) {
        editor.putBoolean(IS_LOGIN, true)
        editor.putString(KEY_USERNAME, username)
        editor.putString(KEY_EMAIL, email)
        editor.putInt(KEY_USER_ID, userId)
        editor.putString(KEY_PASSWORD, password)
        editor.commit()
    }

    fun isLoggedIn(): Boolean = pref.getBoolean(IS_LOGIN, false)

    fun getUsername(): String = pref.getString(KEY_USERNAME, "User") ?: "User"
    fun getEmail(): String = pref.getString(KEY_EMAIL, "") ?: ""
    fun getUserId(): Int = pref.getInt(KEY_USER_ID, -1)
    fun getPassword(): String = pref.getString(KEY_PASSWORD, "") ?: ""

    fun saveProfilePhoto(photoString: String) {
        editor.putString(KEY_PHOTO, photoString)
        editor.commit()
    }

    fun getProfilePhoto(): String? = pref.getString(KEY_PHOTO, null)

    fun logout() {
        editor.clear()
        editor.commit()
    }

    // --- FUNGSI TUTORIAL (YANG SEBELUMNYA ERROR) ---
    fun setTutorialFinished(isFinished: Boolean) {
        editor.putBoolean(KEY_IS_TUTORIAL_FINISHED, isFinished)
        editor.apply()
    }

    fun isTutorialFinished(): Boolean {
        return pref.getBoolean(KEY_IS_TUTORIAL_FINISHED, false)
    }

    fun setJustRegistered(status: Boolean) {
        editor.putBoolean(KEY_JUST_REGISTERED, status)
        editor.apply()
    }

    fun isJustRegistered(): Boolean {
        return pref.getBoolean(KEY_JUST_REGISTERED, false)
    }
}