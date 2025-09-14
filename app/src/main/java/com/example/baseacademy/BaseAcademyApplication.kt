package com.example.baseacademy

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings

/**
 * Application class that ensures Firebase is configured safely across the entire app
 * to prevent SQLiteBlobTooBigException issues.
 */
class BaseAcademyApplication : Application() {
    
    companion object {
        private const val TAG = "BaseAcademyApp"
    }
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Firebase
        FirebaseApp.initializeApp(this)
        
        // Configure Firebase Firestore with safety settings
        configureFirebaseSafety()
        
        Log.d(TAG, "BaseAcademyApplication initialized with Firebase safety configuration")
    }
    
    private fun configureFirebaseSafety() {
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
            
            Log.d(TAG, "Firebase Firestore configured with safety settings")
        } catch (e: Exception) {
            Log.e(TAG, "Error configuring Firebase safety: ${e.message}")
        }
    }
}
