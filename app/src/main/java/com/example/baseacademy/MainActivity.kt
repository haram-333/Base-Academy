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
// KTX imports removed; use non-KTX APIs

class MainActivity : ComponentActivity() {
    private lateinit var firebaseAnalytics: FirebaseAnalytics
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Firebase
        FirebaseApp.initializeApp(this)
        firebaseAnalytics = FirebaseAnalytics.getInstance(this)
        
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