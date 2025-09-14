package com.example.baseacademy

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class FCMNotificationHelper {
    
    companion object {
        private const val TAG = "FCMNotificationHelper"
        private const val FCM_SERVER_KEY = "YOUR_FCM_SERVER_KEY_HERE" // You'll need to get this from Firebase Console
        
        // For testing, we'll use a simple HTTP request to FCM
        // In production, you should use Firebase Admin SDK on a server
        suspend fun sendNotificationToStudent(
            studentId: String,
            title: String,
            message: String,
            type: String = "general",
            courseId: String? = null,
            teacherId: String? = null,
            moduleId: String? = null,
            courseName: String? = null
        ) {
            try {
                // Get student's FCM token
                val studentToken = getStudentFCMToken(studentId)
                if (studentToken.isNullOrBlank()) {
                    Log.w(TAG, "No FCM token found for student: $studentId")
                    return
                }
                
                // Send FCM notification
                sendFCMNotification(
                    token = studentToken,
                    title = title,
                    message = message,
                    type = type,
                    courseId = courseId,
                    teacherId = teacherId,
                    moduleId = moduleId,
                    courseName = courseName
                )
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send FCM notification to student $studentId: ${e.message}")
            }
        }
        
        private suspend fun getStudentFCMToken(studentId: String): String? {
            return try {
                val document = FirebaseFirestore.getInstance()
                    .collection("students")
                    .document(studentId)
                    .get()
                    .await()
                
                document.getString("fcmToken")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to get FCM token for student $studentId: ${e.message}")
                null
            }
        }
        
        private suspend fun sendFCMNotification(
            token: String,
            title: String,
            message: String,
            type: String,
            courseId: String?,
            teacherId: String?,
            moduleId: String?,
            courseName: String?
        ) {
            try {
                val url = URL("https://fcm.googleapis.com/fcm/send")
                val connection = url.openConnection() as HttpURLConnection
                
                connection.requestMethod = "POST"
                connection.setRequestProperty("Content-Type", "application/json")
                connection.setRequestProperty("Authorization", "key=$FCM_SERVER_KEY")
                connection.doOutput = true
                
                val notificationData = JSONObject().apply {
                    put("to", token)
                    put("priority", "high")
                    
                    val data = JSONObject().apply {
                        put("title", title)
                        put("message", message)
                        put("type", type)
                        courseId?.let { put("courseId", it) }
                        teacherId?.let { put("teacherId", it) }
                        moduleId?.let { put("moduleId", it) }
                        courseName?.let { put("courseName", it) }
                    }
                    put("data", data)
                    
                    val notification = JSONObject().apply {
                        put("title", title)
                        put("body", message)
                        put("sound", "default")
                    }
                    put("notification", notification)
                }
                
                val outputStream = connection.outputStream
                outputStream.write(notificationData.toString().toByteArray())
                outputStream.flush()
                outputStream.close()
                
                val responseCode = connection.responseCode
                if (responseCode == 200) {
                    Log.d(TAG, "FCM notification sent successfully to token: $token")
                } else {
                    Log.e(TAG, "FCM notification failed with response code: $responseCode")
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send FCM notification: ${e.message}")
            }
        }
        
        // For testing without server key - store notification in Firebase for real-time listener
        fun sendNotificationViaFirebase(
            studentId: String? = null,
            teacherId: String? = null,
            title: String,
            message: String,
            type: String = "general",
            courseId: String? = null,
            moduleId: String? = null,
            courseName: String? = null
        ) {
            Log.d(TAG, "sendNotificationViaFirebase called")
            Log.d(TAG, "studentId: $studentId")
            Log.d(TAG, "teacherId: $teacherId")
            Log.d(TAG, "title: $title")
            Log.d(TAG, "message: $message")
            Log.d(TAG, "type: $type")
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val notificationData = hashMapOf(
                        "title" to title,
                        "message" to message,
                        "type" to type,
                        "createdAt" to com.google.firebase.Timestamp.now(),
                        "read" to false
                    )
                    
                    // Add optional fields
                    courseId?.let { notificationData["courseId"] = it }
                    teacherId?.let { notificationData["teacherId"] = it }
                    moduleId?.let { notificationData["moduleId"] = it }
                    courseName?.let { notificationData["courseName"] = it }
                    
                    val db = FirebaseFirestore.getInstance()
                    
                    // Send to student if studentId is provided
                    studentId?.let { id ->
                        Log.d(TAG, "Sending notification to student: $id")
                        db.collection("students")
                            .document(id)
                            .collection("notifications")
                            .add(notificationData)
                            .await()
                        Log.d(TAG, "Notification sent to student successfully")
                    }
                    
                    // Send to teacher if teacherId is provided
                    teacherId?.let { id ->
                        Log.d(TAG, "Sending notification to teacher: $id")
                        db.collection("teachers")
                            .document(id)
                            .collection("notifications")
                            .add(notificationData)
                            .await()
                        Log.d(TAG, "Notification sent to teacher successfully")
                    }
                    
                    Log.d(TAG, "Notification stored in Firebase")
                    
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to store notification in Firebase: ${e.message}")
                    e.printStackTrace()
                }
            }
        }
        
        // Get FCM token for current user and store it
        fun getAndStoreFCMToken(context: android.content.Context) {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Log.w(TAG, "Fetching FCM registration token failed", task.exception)
                    return@addOnCompleteListener
                }
                
                // Get new FCM registration token
                val token = task.result
                Log.d(TAG, "FCM Registration Token: $token")
                
                // Store token in Firebase
                val session = SessionManager(context)
                val userId = session.getUserId()
                val userType = session.getUserType()
                
                if (!userId.isNullOrBlank()) {
                    val tokenData = hashMapOf(
                        "fcmToken" to token,
                        "lastUpdated" to com.google.firebase.Timestamp.now(),
                        "platform" to "android"
                    )
                    
                    when (userType) {
                        "student" -> {
                            FirebaseFirestore.getInstance()
                                .collection("students")
                                .document(userId)
                                .update("fcmToken", token, "lastUpdated", com.google.firebase.Timestamp.now())
                                .addOnSuccessListener {
                                    Log.d(TAG, "FCM token stored for student: $userId")
                                }
                                .addOnFailureListener { e ->
                                    Log.e(TAG, "Failed to store FCM token for student: ${e.message}")
                                }
                        }
                        "teacher" -> {
                            FirebaseFirestore.getInstance()
                                .collection("teachers")
                                .document(userId)
                                .update("fcmToken", token, "lastUpdated", com.google.firebase.Timestamp.now())
                                .addOnSuccessListener {
                                    Log.d(TAG, "FCM token stored for teacher: $userId")
                                }
                                .addOnFailureListener { e ->
                                    Log.e(TAG, "Failed to store FCM token for teacher: ${e.message}")
                                }
                        }
                    }
                }
            }
        }
        
        
        fun sendDueDateReminderNotification(
            studentId: String,
            assignmentTitle: String,
            courseName: String,
            dueDate: String
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    // Get student's FCM token
                    val db = FirebaseFirestore.getInstance()
                    val studentDoc = db.collection("students")
                        .document(studentId)
                        .get()
                        .await()
                    
                    if (studentDoc.exists()) {
                        val fcmToken = studentDoc.getString("fcmToken")
                        if (!fcmToken.isNullOrEmpty()) {
                            val title = "Assignment Due Soon: $assignmentTitle"
                            val body = "Your assignment in $courseName is due on $dueDate. Don't forget to submit it!"
                            
                            sendNotificationViaFirebase(studentId, title, body, "due_date_reminder")
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error sending due date reminder: ${e.message}")
                }
            }
        }
    }
}
