package com.example.baseacademy

import android.content.Context
import android.content.SharedPreferences

class SessionManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("session_prefs", Context.MODE_PRIVATE)
    
    companion object {
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_TYPE = "user_type"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
    }
    
    // Save session data
    fun saveSession(userType: String, userId: String, userName: String, userEmail: String) {
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_USER_TYPE, userType)
            putString(KEY_USER_ID, userId)
            putString(KEY_USER_NAME, userName)
            putString(KEY_USER_EMAIL, userEmail)
            apply()
        }
    }
    
    // Check if user is logged in
    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }
    
    // Get user type
    fun getUserType(): String? {
        return prefs.getString(KEY_USER_TYPE, null)
    }
    
    // Get user ID
    fun getUserId(): String? {
        return prefs.getString(KEY_USER_ID, null)
    }
    
    // Get user name
    fun getUserName(): String? {
        return prefs.getString(KEY_USER_NAME, null)
    }
    
    // Get user email
    fun getUserEmail(): String? {
        return prefs.getString(KEY_USER_EMAIL, null)
    }
    
    // Clear session (logout)
    fun clearSession() {
        prefs.edit().clear().apply()
    }
    
    // Get all session data
    fun getSessionData(): SessionData? {
        return if (isLoggedIn()) {
            SessionData(
                userType = getUserType() ?: "",
                userId = getUserId() ?: "",
                userName = getUserName() ?: "",
                userEmail = getUserEmail() ?: ""
            )
        } else {
            null
        }
    }
}

data class SessionData(
    val userType: String,
    val userId: String,
    val userName: String,
    val userEmail: String
)
