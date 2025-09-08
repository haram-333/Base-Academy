package com.example.baseacademy

import android.content.Context
import android.content.SharedPreferences

class SimpleAuthRepository(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
    
    // Simple admin check using SharedPreferences
    fun hasAdmin(): Boolean {
        return prefs.getBoolean("admin_exists", false)
    }
    
    // Create admin (simple version)
    fun createAdmin(email: String, password: String, name: String): Boolean {
        return try {
            // Store admin info in SharedPreferences
            prefs.edit().apply {
                putBoolean("admin_exists", true)
                putString("admin_email", email)
                putString("admin_name", name)
                putString("admin_password", password) // In real app, this should be hashed
                apply()
            }
            true
        } catch (e: Exception) {
            false
        }
    }
    
    // Simple admin login
    fun adminLogin(email: String, password: String): Boolean {
        val storedEmail = prefs.getString("admin_email", "")
        val storedPassword = prefs.getString("admin_password", "")
        return email == storedEmail && password == storedPassword
    }
    
    // Get admin name
    fun getAdminName(): String {
        return prefs.getString("admin_name", "Admin") ?: "Admin"
    }
}
