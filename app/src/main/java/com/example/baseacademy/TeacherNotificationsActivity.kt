package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

class TeacherNotificationsActivity : AppCompatActivity() {
    
    private lateinit var notificationsContainer: LinearLayout
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)
        
        initializeViews()
        loadTeacherNotifications()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun initializeViews() {
        notificationsContainer = findViewById(R.id.notifications_container)
        
        // Set up clear all button
        val clearAllButton = findViewById<Button>(R.id.btn_clear_all)
        clearAllButton.setOnClickListener {
            clearAllNotifications()
        }
    }
    
    private fun loadTeacherNotifications() {
        // Show loading state
        showLoadingNotifications()
        
        // Get teacher ID from session
        val session = SessionManager(this)
        val teacherId = session.getUserId()
        
        if (teacherId.isNullOrEmpty()) {
            showEmptyNotifications()
            return
        }
        
        // Load notifications from Firebase
        db.collection("teachers")
            .document(teacherId)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    showEmptyNotifications()
                } else {
                    displayNotifications(documents.documents)
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("TeacherNotifications", "Failed to load notifications: ${e.message}")
                showEmptyNotifications()
            }
    }
    
    private fun showLoadingNotifications() {
        notificationsContainer.removeAllViews()
        
        val loadingView = layoutInflater.inflate(R.layout.item_empty_state, null)
        val emptyText = loadingView.findViewById<TextView>(R.id.empty_text)
        emptyText.text = "Loading notifications..."
        notificationsContainer.addView(loadingView)
    }
    
    private fun showEmptyNotifications() {
        notificationsContainer.removeAllViews()
        
        val emptyView = layoutInflater.inflate(R.layout.item_empty_state, null)
        val emptyText = emptyView.findViewById<TextView>(R.id.empty_text)
        emptyText.text = "No notifications yet"
        notificationsContainer.addView(emptyView)
    }
    
    private fun displayNotifications(notifications: List<com.google.firebase.firestore.DocumentSnapshot>) {
        notificationsContainer.removeAllViews()
        
        for (notification in notifications) {
            val notificationView = createNotificationView(notification)
            notificationsContainer.addView(notificationView)
        }
        
        // Show/hide clear all button based on notifications count
        val clearAllButton = findViewById<Button>(R.id.btn_clear_all)
        clearAllButton.visibility = if (notifications.isNotEmpty()) View.VISIBLE else View.GONE
    }
    
    private fun createNotificationView(notification: com.google.firebase.firestore.DocumentSnapshot): LinearLayout {
        val notificationView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
            background = resources.getDrawable(R.drawable.bg_rounded_light, theme)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 24
            }
        }
        
        val title = notification.getString("title") ?: "Notification"
        val message = notification.getString("message") ?: ""
        val timestamp = notification.getTimestamp("createdAt")
        val isRead = notification.getBoolean("read") ?: false
        val type = notification.getString("type") ?: ""
        
        // Title
        val titleText = TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        // Message
        val messageText = TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
            setPadding(0, 16, 0, 16)
        }
        
        // Timestamp
        val timeText = TextView(this).apply {
            text = formatTimestamp(timestamp)
            textSize = 12f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        // Add visual indicator for unread notifications
        if (!isRead) {
            notificationView.background = resources.getDrawable(R.drawable.bg_notification_unread, theme)
        }
        
        notificationView.addView(titleText)
        notificationView.addView(messageText)
        notificationView.addView(timeText)
        
        // Add click listener based on notification type
        notificationView.setOnClickListener {
            handleNotificationClick(notification)
        }
        
        return notificationView
    }
    
    private fun formatTimestamp(timestamp: com.google.firebase.Timestamp?): String {
        if (timestamp == null) return ""
        
        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' h:mm a", Locale.getDefault())
        return dateFormat.format(timestamp.toDate())
    }
    
    private fun handleNotificationClick(notification: com.google.firebase.firestore.DocumentSnapshot) {
        val type = notification.getString("type") ?: ""
        
        when (type) {
            "assignment_submitted", "assignment_edited" -> {
                // Navigate to submissions view for this assignment
                val courseName = notification.getString("courseName") ?: ""
                val assignmentIndex = notification.getLong("assignmentIndex")?.toInt() ?: 0
                val teacherId = notification.getString("teacherId") ?: ""
                val courseId = notification.getString("courseId") ?: ""
                val assignmentTitle = notification.getString("assignmentTitle") ?: ""
                
                val intent = Intent(this, ViewSubmissionsActivity::class.java)
                intent.putExtra("course_name", courseName)
                intent.putExtra("assignment_index", assignmentIndex)
                intent.putExtra("assignment_title", assignmentTitle)
                intent.putExtra("teacher_id", teacherId)
                intent.putExtra("course_id", courseId)
                startActivity(intent)
            }
            "student_enrolled" -> {
                // Navigate to course details or student management
                val courseName = notification.getString("courseName") ?: ""
                val intent = Intent(this, TeacherAllCoursesActivity::class.java)
                startActivity(intent)
            }
            // Add more notification types as needed
            else -> {
                Toast.makeText(this, "Notification opened", Toast.LENGTH_SHORT).show()
            }
        }
        
        // Mark notification as read
        markNotificationAsRead(notification.id)
    }
    
    private fun markNotificationAsRead(notificationId: String) {
        val session = SessionManager(this)
        val teacherId = session.getUserId() ?: return
        
        db.collection("teachers")
            .document(teacherId)
            .collection("notifications")
            .document(notificationId)
            .update("read", true)
            .addOnSuccessListener {
                // Optionally refresh the notifications to update visual state
                loadTeacherNotifications()
            }
    }
    
    private fun clearAllNotifications() {
        val session = SessionManager(this)
        val teacherId = session.getUserId() ?: return
        
        // Delete all notifications from Firebase
        db.collection("teachers")
            .document(teacherId)
            .collection("notifications")
            .get()
            .addOnSuccessListener { documents ->
                val batch = db.batch()
                for (document in documents) {
                    batch.delete(document.reference)
                }
                batch.commit()
                    .addOnSuccessListener {
                        // Clear UI and show empty state
                        notificationsContainer.removeAllViews()
                        val clearAllButton = findViewById<Button>(R.id.btn_clear_all)
                        clearAllButton.visibility = View.GONE
                        showEmptyNotifications()
                        Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to clear notifications: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to clear notifications: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    
    private fun setupClickListeners() {
        // Handle any specific click listeners for teacher notifications
    }
    
    private fun setupBottomNavigation() {
        val bottomNav = findViewById<LinearLayout>(R.id.footer)
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Courses button
        val coursesBtn = bottomNav.getChildAt(1) as LinearLayout
        coursesBtn.setOnClickListener {
            val intent = Intent(this, TeacherAllCoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Discussions button
        val discussionsBtn = bottomNav.getChildAt(2) as LinearLayout
        discussionsBtn.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Notifications button (already on notifications page, so no action needed)
        val notificationsBtn = bottomNav.getChildAt(3) as LinearLayout
        notificationsBtn.setOnClickListener {
            // Already on notifications page, do nothing
        }
        
        // Profile button
        val profileBtn = bottomNav.getChildAt(4) as LinearLayout
        profileBtn.setOnClickListener {
            val intent = Intent(this, TeacherProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
    }
    
}
