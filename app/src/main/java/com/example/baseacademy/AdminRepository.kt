package com.example.baseacademy

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class AdminRepository(private val context: Context) {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val adminsCollection = "admins"
    
    // Add new admin
    fun addAdmin(admin: Admin, callback: (Boolean) -> Unit) {
        db.collection(adminsCollection)
            .whereEqualTo("email", admin.email)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    // No admin with this email exists, add new admin
                    db.collection(adminsCollection)
                        .add(admin)
                        .addOnSuccessListener {
                            callback(true)
                        }
                        .addOnFailureListener {
                            callback(false)
                        }
                } else {
                    // Admin with this email already exists
                    callback(false)
                }
            }
            .addOnFailureListener {
                callback(false)
            }
    }
    
    // Update admin
    fun updateAdmin(admin: Admin, callback: (Boolean) -> Unit) {
        db.collection(adminsCollection)
            .whereEqualTo("id", admin.id)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val docId = documents.documents[0].id
                    db.collection(adminsCollection)
                        .document(docId)
                        .set(admin)
                        .addOnSuccessListener {
                            callback(true)
                        }
                        .addOnFailureListener {
                            callback(false)
                        }
                } else {
                    callback(false)
                }
            }
            .addOnFailureListener {
                callback(false)
            }
    }
    
    // Delete admin
    fun deleteAdmin(adminId: String, callback: (Boolean) -> Unit) {
        db.collection(adminsCollection)
            .whereEqualTo("id", adminId)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val docId = documents.documents[0].id
                    db.collection(adminsCollection)
                        .document(docId)
                        .delete()
                        .addOnSuccessListener {
                            callback(true)
                        }
                        .addOnFailureListener {
                            callback(false)
                        }
                } else {
                    callback(false)
                }
            }
            .addOnFailureListener {
                callback(false)
            }
    }
    
    // Login admin
    fun loginAdmin(email: String, password: String, callback: (Admin?) -> Unit) {
        db.collection(adminsCollection)
            .whereEqualTo("email", email)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val adminDoc = documents.documents[0]
                    val storedPassword = adminDoc.getString("password")
                    val isActive = adminDoc.getBoolean("isActive") ?: true
                    
                    // Check password and active status
                    if (storedPassword == password && isActive) {
                        val admin = Admin(
                            id = adminDoc.getString("id") ?: "",
                            name = adminDoc.getString("name") ?: "",
                            email = adminDoc.getString("email") ?: "",
                            password = storedPassword ?: "",
                            isActive = isActive,
                            createdAt = adminDoc.getLong("createdAt") ?: System.currentTimeMillis()
                        )
                        callback(admin)
                    } else {
                        callback(null)
                    }
                } else {
                    callback(null)
                }
            }
            .addOnFailureListener { exception ->
                // Log the error for debugging
                android.util.Log.e("AdminRepository", "Login failed: ${exception.message}")
                callback(null)
            }
    }
    
    // Check if any admin exists
    fun hasAnyAdmin(callback: (Boolean) -> Unit) {
        db.collection(adminsCollection)
            .limit(1)
            .get()
            .addOnSuccessListener { documents ->
                callback(!documents.isEmpty)
            }
            .addOnFailureListener {
                callback(false)
            }
    }
    
    // Get admin by email
    fun getAdminByEmail(email: String, callback: (Admin?) -> Unit) {
        db.collection(adminsCollection)
            .whereEqualTo("email", email)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    val adminDoc = documents.documents[0]
                    val admin = Admin(
                        id = adminDoc.getString("id") ?: "",
                        name = adminDoc.getString("name") ?: "",
                        email = adminDoc.getString("email") ?: "",
                        password = adminDoc.getString("password") ?: "",
                        isActive = adminDoc.getBoolean("isActive") ?: true,
                        createdAt = adminDoc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                    callback(admin)
                } else {
                    callback(null)
                }
            }
            .addOnFailureListener {
                callback(null)
            }
    }
    
    // Get all admins
    fun getAllAdmins(callback: (List<Admin>) -> Unit) {
        db.collection(adminsCollection)
            .get()
            .addOnSuccessListener { documents ->
                val admins = documents.mapNotNull { doc ->
                    try {
                        Admin(
                            id = doc.getString("id") ?: "",
                            name = doc.getString("name") ?: "",
                            email = doc.getString("email") ?: "",
                            password = doc.getString("password") ?: "",
                            isActive = doc.getBoolean("isActive") ?: true,
                            createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                callback(admins)
            }
            .addOnFailureListener {
                callback(emptyList())
            }
    }
    
    // Generate unique ID
    fun generateAdminId(): String {
        return "ADMIN_${System.currentTimeMillis()}"
    }
}
