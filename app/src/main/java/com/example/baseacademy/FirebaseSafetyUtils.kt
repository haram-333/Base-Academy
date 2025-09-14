package com.example.baseacademy

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import java.io.File

/**
 * Utility class to prevent SQLiteBlobTooBigException and ensure safe Firebase operations
 */
object FirebaseSafetyUtils {
    
    private const val TAG = "FirebaseSafety"
    private const val MAX_BASE64_SIZE = 1024 * 1024 // 1MB limit for Base64 storage
    private const val MAX_FIREBASE_DOCUMENT_SIZE = 1024 * 1024 // 1MB limit for Firestore documents
    
    /**
     * Configure Firebase Firestore with safety settings
     */
    fun configureFirestoreSafety() {
        try {
            val db = FirebaseFirestore.getInstance()
            
            // Configure Firestore settings to prevent SQLiteBlobTooBigException
            val settings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false) // Disable local persistence completely
                .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                .build()
            
            db.firestoreSettings = settings
            
            // Clear any existing corrupted cache
            db.clearPersistence().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Firestore cache cleared successfully")
                } else {
                    Log.w(TAG, "Failed to clear Firestore cache: ${task.exception?.message}")
                }
            }
            
            Log.d(TAG, "Firestore configured with safety settings")
        } catch (e: Exception) {
            Log.e(TAG, "Error configuring Firestore safety: ${e.message}")
        }
    }
    
    /**
     * Check if a file is safe to store as Base64
     */
    fun isSafeForBase64Storage(fileSize: Long): Boolean {
        return fileSize <= MAX_BASE64_SIZE
    }
    
    /**
     * Check if a document is safe to store in Firestore
     */
    fun isSafeForFirestoreStorage(documentSize: Long): Boolean {
        return documentSize <= MAX_FIREBASE_DOCUMENT_SIZE
    }
    
    /**
     * Get the maximum safe file size for Base64 storage
     */
    fun getMaxBase64Size(): Long = MAX_BASE64_SIZE.toLong()
    
    /**
     * Get the maximum safe document size for Firestore
     */
    fun getMaxFirestoreSize(): Long = MAX_FIREBASE_DOCUMENT_SIZE.toLong()
    
    /**
     * Clear Firebase cache safely
     */
    fun clearFirebaseCache() {
        try {
            val db = FirebaseFirestore.getInstance()
            db.clearPersistence().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Firebase cache cleared successfully")
                } else {
                    Log.w(TAG, "Failed to clear Firebase cache: ${task.exception?.message}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing Firebase cache: ${e.message}")
        }
    }
    
    /**
     * Clear app cache directory to free up space
     */
    fun clearAppCache(context: Context) {
        try {
            val cacheDir = context.cacheDir
            if (cacheDir.exists()) {
                val files = cacheDir.listFiles()
                files?.forEach { file ->
                    if (file.isFile) {
                        file.delete()
                    }
                }
                Log.d(TAG, "App cache cleared successfully")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing app cache: ${e.message}")
        }
    }
    
    /**
     * Get cache size in bytes
     */
    fun getCacheSize(context: Context): Long {
        return try {
            val cacheDir = context.cacheDir
            if (cacheDir.exists()) {
                cacheDir.walkTopDown().sumOf { it.length() }
            } else {
                0L
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting cache size: ${e.message}")
            0L
        }
    }
    
    /**
     * Format file size for display
     */
    fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }
    
    /**
     * Check if Firebase is properly configured
     */
    fun isFirebaseConfigured(): Boolean {
        return try {
            val db = FirebaseFirestore.getInstance()
            val settings = db.firestoreSettings
            !settings.isPersistenceEnabled
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Firebase configuration: ${e.message}")
            false
        }
    }
}
