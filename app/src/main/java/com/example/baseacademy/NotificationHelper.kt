package com.example.baseacademy

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class NotificationHelper(private val context: Context) {
    
    companion object {
        private const val CHANNEL_ID = "base_academy_notifications"
        private const val CHANNEL_NAME = "Base Academy Notifications"
        private const val CHANNEL_DESCRIPTION = "Notifications for new modules, assignments, and course updates"
    }
    
    init {
        createNotificationChannel()
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESCRIPTION
                enableVibration(true)
                enableLights(true)
            }
            
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    fun showModuleNotification(
        title: String,
        message: String,
        courseId: String,
        teacherId: String,
        moduleId: String,
        courseName: String
    ) {
        android.util.Log.d("NotificationHelper", "showModuleNotification called")
        android.util.Log.d("NotificationHelper", "title: $title, message: $message")
        // Create intent to open the specific module
        val intent = Intent(context, ModuleDetailsActivity::class.java).apply {
            putExtra("course_name", courseName)
            putExtra("course_id", courseId)
            putExtra("teacher_id", teacherId)
            putExtra("module_id", moduleId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            moduleId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications) // Use your app's notification icon
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()
        
        with(NotificationManagerCompat.from(context)) {
            android.util.Log.d("NotificationHelper", "About to show notification with ID: ${moduleId.hashCode()}")
            notify(moduleId.hashCode(), notification)
            android.util.Log.d("NotificationHelper", "Notification shown successfully")
        }
    }
    
    fun showAssignmentNotification(
        title: String,
        message: String,
        courseId: String,
        teacherId: String,
        assignmentId: String,
        courseName: String
    ) {
        // Create intent to open the specific assignment or course
        val intent = Intent(context, CourseDetailsActivity::class.java).apply {
            putExtra("course_name", courseName)
            putExtra("courseId", courseId)
            putExtra("teacherId", teacherId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            assignmentId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_assignment_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()
        
        with(NotificationManagerCompat.from(context)) {
            notify(assignmentId.hashCode(), notification)
        }
    }
    
    fun showGeneralNotification(
        title: String,
        message: String,
        targetActivity: Class<*>
    ) {
        val intent = Intent(context, targetActivity).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            title.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()
        
        with(NotificationManagerCompat.from(context)) {
            notify(title.hashCode(), notification)
        }
    }
    
    fun showTestNotification() {
        android.util.Log.d("NotificationHelper", "showTestNotification called")
        
        val intent = Intent(context, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            9999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notifications)
            .setContentTitle("Test Notification")
            .setContentText("This is a test notification to verify notifications work")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .build()
        
        with(NotificationManagerCompat.from(context)) {
            android.util.Log.d("NotificationHelper", "About to show test notification")
            notify(9999, notification)
            android.util.Log.d("NotificationHelper", "Test notification shown")
        }
    }
}
