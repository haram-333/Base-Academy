package com.example.baseacademy

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Base activity class that provides Firebase safety configuration for all activities
 * that use Firebase Firestore. This prevents SQLiteBlobTooBigException issues.
 */
abstract class BaseFirebaseActivity : AppCompatActivity() {
    
    protected lateinit var db: FirebaseFirestore
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Configure Firebase with safety settings
        configureFirebaseSafety()
    }
    
    private fun configureFirebaseSafety() {
        try {
            Log.d("BaseFirebaseActivity", "Configuring Firebase safety for ${this.javaClass.simpleName}")
            
            // Use FirebaseSafetyUtils for safe initialization
            FirebaseSafetyUtils.configureFirestoreSafety()
            
            // Initialize Firestore instance
            db = FirebaseFirestore.getInstance()
            
            // Log safety status
            val isConfigured = FirebaseSafetyUtils.isFirebaseConfigured()
            Log.d("BaseFirebaseActivity", "Firebase safety configured: $isConfigured")
            
            if (!isConfigured) {
                Log.w("BaseFirebaseActivity", "Firebase safety configuration failed!")
            }
            
        } catch (e: Exception) {
            Log.e("BaseFirebaseActivity", "Error configuring Firebase safety: ${e.message}")
            e.printStackTrace()
        }
    }
    
    override fun onResume() {
        super.onResume()
        
        // Clear cache periodically to prevent accumulation
        try {
            FirebaseSafetyUtils.clearFirebaseCache()
            FirebaseSafetyUtils.clearAppCache(this)
        } catch (e: Exception) {
            Log.e("BaseFirebaseActivity", "Error clearing cache: ${e.message}")
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        
        // Clean up resources
        try {
            // Clear any temporary cache files
            FirebaseSafetyUtils.clearAppCache(this)
        } catch (e: Exception) {
            Log.e("BaseFirebaseActivity", "Error cleaning up: ${e.message}")
        }
    }
}
