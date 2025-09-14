package com.example.baseacademy

import android.content.Context
import android.widget.Toast
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object NotificationSender {
    
    private const val FCM_SERVER_KEY = "YOUR_FCM_SERVER_KEY_HERE" // Replace with actual server key
    private const val FCM_URL = "https://fcm.googleapis.com/fcm/send"
    
    /**
     * Send push notification to enrolled students when a module is created
     */
    fun sendModuleNotification(
        context: Context,
        courseId: String,
        courseName: String,
        moduleId: String,
        moduleTitle: String,
        teacherId: String
    ) {
        // Get enrolled students' FCM tokens
        getEnrolledStudentsTokens(teacherId, courseId) { tokens ->
            if (tokens.isNotEmpty()) {
                sendPushNotification(
                    tokens = tokens,
                    title = "New Module Available",
                    message = "A new module '$moduleTitle' has been added to $courseName",
                    data = mapOf(
                        "type" to "module",
                        "courseId" to courseId,
                        "courseName" to courseName,
                        "moduleId" to moduleId
                    )
                )
            }
        }
    }
    
    /**
     * Send push notification to enrolled students when an assignment is created
     */
    fun sendAssignmentNotification(
        context: Context,
        courseId: String,
        courseName: String,
        assignmentId: String,
        assignmentTitle: String,
        teacherId: String
    ) {
        // Get enrolled students' FCM tokens
        getEnrolledStudentsTokens(teacherId, courseId) { tokens ->
            if (tokens.isNotEmpty()) {
                sendPushNotification(
                    tokens = tokens,
                    title = "New Assignment Available",
                    message = "A new assignment '$assignmentTitle' has been added to $courseName",
                    data = mapOf(
                        "type" to "assignment",
                        "courseId" to courseId,
                        "courseName" to courseName,
                        "assignmentId" to assignmentId
                    )
                )
            }
        }
    }
    
    /**
     * Get FCM tokens of enrolled students
     */
    private fun getEnrolledStudentsTokens(
        teacherId: String,
        courseId: String,
        callback: (List<String>) -> Unit
    ) {
        val db = FirebaseFirestore.getInstance()
        val tokens = mutableListOf<String>()
        
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("enrolledStudents")
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    callback(emptyList())
                    return@addOnSuccessListener
                }
                
                var completedQueries = 0
                val totalStudents = snapshot.size()
                
                snapshot.documents.forEach { studentDoc ->
                    val studentId = studentDoc.getString("studentId") ?: return@forEach
                    
                    // Get student's FCM token
                    db.collection("students")
                        .document(studentId)
                        .get()
                        .addOnSuccessListener { studentSnapshot ->
                            val fcmToken = studentSnapshot.getString("fcmToken")
                            if (!fcmToken.isNullOrEmpty()) {
                                tokens.add(fcmToken)
                            }
                            
                            completedQueries++
                            if (completedQueries == totalStudents) {
                                callback(tokens)
                            }
                        }
                        .addOnFailureListener {
                            completedQueries++
                            if (completedQueries == totalStudents) {
                                callback(tokens)
                            }
                        }
                }
            }
            .addOnFailureListener {
                callback(emptyList())
            }
    }
    
    /**
     * Send push notification using FCM HTTP API
     */
    private fun sendPushNotification(
        tokens: List<String>,
        title: String,
        message: String,
        data: Map<String, String>
    ) {
        if (FCM_SERVER_KEY == "YOUR_FCM_SERVER_KEY_HERE") {
            // Server key not configured, skip sending
            return
        }
        
        try {
            val url = URL(FCM_URL)
            val connection = url.openConnection() as HttpURLConnection
            
            connection.requestMethod = "POST"
            connection.setRequestProperty("Authorization", "key=$FCM_SERVER_KEY")
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            
            val jsonObject = JSONObject().apply {
                put("registration_ids", JSONObject().apply {
                    tokens.forEach { token ->
                        put(token, token)
                    }
                })
                put("notification", JSONObject().apply {
                    put("title", title)
                    put("body", message)
                    put("icon", "ic_notification")
                    put("sound", "default")
                })
                put("data", JSONObject().apply {
                    data.forEach { (key, value) ->
                        put(key, value)
                    }
                })
            }
            
            val outputStream = connection.outputStream
            val writer = OutputStreamWriter(outputStream)
            writer.write(jsonObject.toString())
            writer.flush()
            writer.close()
            
            val responseCode = connection.responseCode
            if (responseCode == 200) {
                // Notification sent successfully
            } else {
                // Handle error
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * Request notification permission (for Android 13+)
     */
    fun requestNotificationPermission(context: Context) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (!notificationManager.areNotificationsEnabled()) {
                // Show permission request dialog
                val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
                context.startActivity(intent)
            }
        }
    }
}
