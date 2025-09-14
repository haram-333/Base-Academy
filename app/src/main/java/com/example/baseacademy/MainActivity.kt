// app/src/main/java/com/example/baseacademy/MainActivity.kt

package com.example.baseacademy

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
// KTX imports removed; use non-KTX APIs

class MainActivity : ComponentActivity() {
    private lateinit var firebaseAnalytics: FirebaseAnalytics
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Firebase
        FirebaseApp.initializeApp(this)
        firebaseAnalytics = FirebaseAnalytics.getInstance(this)
        
        // Configure Firebase Firestore to prevent SQLiteBlobTooBigException
        configureFirebaseFirestore()
        
        // Check if Firebase is initialized
        val firebaseApp = FirebaseApp.getInstance()
        Log.d("Firebase", "Firebase initialized: ${firebaseApp.name}")
        Log.d("Firebase", "Project ID: ${firebaseApp.options.projectId}")
        
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FirebaseStatusScreen()
                }
            }
        }
    }
    
    private fun configureFirebaseFirestore() {
        try {
            val db = FirebaseFirestore.getInstance()
            
            // Configure Firestore settings to prevent SQLiteBlobTooBigException
            val settings = FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(false) // Disable local persistence completely
                .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED) // Allow unlimited cache
                .build()
            
            db.firestoreSettings = settings
            
            // Clear any existing corrupted cache
            db.clearPersistence().addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d("Firebase", "Firestore cache cleared successfully")
                } else {
                    Log.w("Firebase", "Failed to clear Firestore cache: ${task.exception?.message}")
                }
            }
            
            Log.d("Firebase", "Firestore configured with persistence disabled")
        } catch (e: Exception) {
            Log.e("Firebase", "Error configuring Firestore: ${e.message}")
        }
    }
}

@Composable
fun FirebaseStatusScreen() {
    var firebaseStatus by remember { mutableStateOf("Checking Firebase connection...") }
    
    LaunchedEffect(Unit) {
        try {
            val app = FirebaseApp.getInstance()
            firebaseStatus = """
                ✅ Firebase Connected!
                
                Project ID: ${app.options.projectId}
                App ID: ${app.options.applicationId}
                API Key: ${app.options.apiKey?.take(10)}...
            """.trimIndent()
        } catch (e: Exception) {
            firebaseStatus = "❌ Firebase not initialized: ${e.message}"
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Firebase Connection Status",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = firebaseStatus,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}