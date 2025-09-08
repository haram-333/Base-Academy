package com.example.baseacademy

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class AdminRepository(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("admin_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    
    // Get all admins
    fun getAllAdmins(): List<Admin> {
        val adminsJson = prefs.getString("admins_list", "[]")
        val type = object : TypeToken<List<Admin>>() {}.type
        return gson.fromJson(adminsJson, type) ?: emptyList()
    }
    
    // Add new admin
    fun addAdmin(admin: Admin): Boolean {
        return try {
            val admins = getAllAdmins().toMutableList()
            
            // Check if admin with same email already exists
            if (admins.any { it.email == admin.email }) {
                return false // Admin with this email already exists
            }
            
            // Add new admin
            admins.add(admin)
            
            // Save back to preferences
            val adminsJson = gson.toJson(admins)
            prefs.edit().putString("admins_list", adminsJson).apply()
            true
        } catch (e: Exception) {
            false
        }
    }
    
    // Update admin
    fun updateAdmin(admin: Admin): Boolean {
        return try {
            val admins = getAllAdmins().toMutableList()
            val index = admins.indexOfFirst { it.id == admin.id }
            
            if (index != -1) {
                admins[index] = admin
                val adminsJson = gson.toJson(admins)
                prefs.edit().putString("admins_list", adminsJson).apply()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
    
    // Delete admin
    fun deleteAdmin(adminId: String): Boolean {
        return try {
            val admins = getAllAdmins().toMutableList()
            val index = admins.indexOfFirst { it.id == adminId }
            
            if (index != -1) {
                admins.removeAt(index)
                val adminsJson = gson.toJson(admins)
                prefs.edit().putString("admins_list", adminsJson).apply()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }
    
    // Login admin
    fun loginAdmin(email: String, password: String): Admin? {
        val admins = getAllAdmins()
        return admins.find { it.email == email && it.password == password && it.isActive }
    }
    
    // Check if any admin exists
    fun hasAnyAdmin(): Boolean {
        return getAllAdmins().isNotEmpty()
    }
    
    // Get admin by email
    fun getAdminByEmail(email: String): Admin? {
        return getAllAdmins().find { it.email == email }
    }
    
    // Generate unique ID
    fun generateAdminId(): String {
        return "ADMIN_${System.currentTimeMillis()}"
    }
}
