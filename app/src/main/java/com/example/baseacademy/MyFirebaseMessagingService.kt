package com.example.baseacademy

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.firebase.firestore.FirebaseFirestore

class MyFirebaseMessagingService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "MyFirebaseMsgService"
        private const val CHANNEL_ID = "base_academy_notifications"
        private const val CHANNEL_NAME = "Base Academy Notifications"
        private const val CHANNEL_DESCRIPTION = "Notifications for new modules, assignments, and updates"
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        
        Log.d(TAG, "From: ${remoteMessage.from}")
        Log.d(TAG, "Message data payload: ${remoteMessage.data}")

        // Create notification channel (required for Android 8.0+)
        createNotificationChannel()

        // Handle data payload
        if (remoteMessage.data.isNotEmpty()) {
            Log.d(TAG, "Message data payload: ${remoteMessage.data}")
            handleDataMessage(remoteMessage.data)
        }

        // Handle notification payload
        remoteMessage.notification?.let { notification ->
            Log.d(TAG, "Message Notification Body: ${notification.body}")
            showGeneralNotification(notification.title ?: "Base Academy", notification.body ?: "")
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed token: $token")
        
        // Send token to server
        sendRegistrationToServer(token)
    }

    private fun handleDataMessage(data: Map<String, String>) {
        val title = data["title"] ?: "New Notification"
        val message = data["message"] ?: ""
        val type = data["type"] ?: "general"
        val courseId = data["courseId"]
        val teacherId = data["teacherId"]
        val moduleId = data["moduleId"]
        val courseName = data["courseName"] ?: ""

        Log.d(TAG, "Handling data message - Type: $type, Title: $title")

        when (type) {
            "module" -> {
                if (!courseId.isNullOrBlank() && !teacherId.isNullOrBlank() && !moduleId.isNullOrBlank()) {
                    showModuleNotification(title, message, courseId, teacherId, moduleId, courseName)
                } else {
                    showGeneralNotification(title, message)
                }
            }
            "assignment" -> {
                showAssignmentNotification(title, message, courseId, teacherId, courseName)
            }
            "test" -> {
                showTestNotification(title, message)
            }
            else -> {
                showGeneralNotification(title, message)
            }
        }
    }

    private fun showModuleNotification(
        title: String, 
        message: String, 
        courseId: String, 
        teacherId: String, 
        moduleId: String, 
        courseName: String
    ) {
        val intent = Intent(this, ModuleDetailsActivity::class.java).apply {
            putExtra("courseId", courseId)
            putExtra("teacherId", teacherId)
            putExtra("moduleId", moduleId)
            putExtra("courseName", courseName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setFullScreenIntent(pendingIntent, false)
            .setOngoing(false)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun showAssignmentNotification(
        title: String, 
        message: String, 
        courseId: String?, 
        teacherId: String?, 
        courseName: String
    ) {
        val intent = Intent(this, StudentNotificationsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 1, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setFullScreenIntent(pendingIntent, false)
            .setOngoing(false)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun showTestNotification(title: String, message: String) {
        val intent = Intent(this, StudentNotificationsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 2, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setFullScreenIntent(pendingIntent, false)
            .setOngoing(false)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun showGeneralNotification(title: String, message: String) {
        val intent = Intent(this, StudentNotificationsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            this, 3, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setFullScreenIntent(pendingIntent, false)
            .setOngoing(false)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun sendRegistrationToServer(token: String) {
        // Store FCM token in Firebase for this user
        val session = SessionManager(this)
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
                        .addOnFailureListener { e: Exception ->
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
                        .addOnFailureListener { e: Exception ->
                            Log.e(TAG, "Failed to store FCM token for teacher: ${e.message}")
                        }
                }
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESCRIPTION
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
            Log.d(TAG, "Notification channel created with HIGH importance")
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }
}