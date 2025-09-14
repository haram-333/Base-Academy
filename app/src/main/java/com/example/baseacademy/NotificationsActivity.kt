package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class NotificationsActivity : AppCompatActivity() {
    
    private lateinit var notificationsContainer: LinearLayout
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)
        
        initializeViews()
        loadNotifications()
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
    
    private fun loadNotifications() {
        // Clear existing notifications
        notificationsContainer.removeAllViews()
        
        // Sample notifications data
        val notifications = listOf(
            NotificationItem(
                type = "discussions",
                title = "New Discussion Posted",
                subtitle = "General Discussions",
                time = "2h ago",
                icon = R.drawable.ic_discussions_notification,
                iconBg = R.drawable.bg_circle_blue
            ),
            NotificationItem(
                type = "assignment",
                title = "New Assignment: \"Basic Syntax Practice\"",
                subtitle = "Introduction to Programming",
                time = "4h ago",
                icon = R.drawable.ic_assignment_notification,
                iconBg = R.drawable.bg_circle_green
            ),
            NotificationItem(
                type = "module",
                title = "Module Updated: \"Programming Fundamentals\"",
                subtitle = "Introduction to Programming",
                time = "6h ago",
                icon = R.drawable.ic_module_notification,
                iconBg = R.drawable.bg_circle_orange
            ),
            NotificationItem(
                type = "assignment",
                title = "Assignment Due Soon: \"Data Types Exercise\"",
                subtitle = "Introduction to Programming",
                time = "1d ago",
                icon = R.drawable.ic_assignment_notification,
                iconBg = R.drawable.bg_circle_green
            ),
            NotificationItem(
                type = "discussions",
                title = "Discussion Updated",
                subtitle = "General Discussions",
                time = "2d ago",
                icon = R.drawable.ic_discussions_notification,
                iconBg = R.drawable.bg_circle_blue
            ),
            NotificationItem(
                type = "module",
                title = "New Module Added: \"Control Flow\"",
                subtitle = "Introduction to Programming",
                time = "3d ago",
                icon = R.drawable.ic_module_notification,
                iconBg = R.drawable.bg_circle_orange
            )
        )
        
        // Create notification views
        notifications.forEach { notification ->
            val notificationView = createNotificationView(notification)
            notificationsContainer.addView(notificationView)
        }
        
        // Show/hide clear all button based on notifications count
        val clearAllButton = findViewById<Button>(R.id.btn_clear_all)
        clearAllButton.visibility = if (notifications.isNotEmpty()) View.VISIBLE else View.GONE
    }
    
    private fun createNotificationView(notification: NotificationItem): LinearLayout {
        val notificationView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(64, 64, 64, 64)
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = resources.getDrawable(android.R.drawable.list_selector_background, theme)
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        
        // Icon container
        val iconContainer = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(192, 192)
            gravity = android.view.Gravity.CENTER
            background = resources.getDrawable(notification.iconBg, theme)
        }
        
        val iconView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(96, 96)
            setImageResource(notification.icon)
            setColorFilter(resources.getColor(android.R.color.white, theme))
        }
        
        iconContainer.addView(iconView)
        
        // Text content
        val textLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 48
            }
        }
        
        val titleText = TextView(this).apply {
            text = notification.title
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val subtitleText = TextView(this).apply {
            text = notification.subtitle
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = 8
            layoutParams = params
        }
        
        textLayout.addView(titleText)
        textLayout.addView(subtitleText)
        
        // Time
        val timeText = TextView(this).apply {
            text = notification.time
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        notificationView.addView(iconContainer)
        notificationView.addView(textLayout)
        notificationView.addView(timeText)
        
        // Set click listener based on notification type
        notificationView.setOnClickListener {
            handleNotificationClick(notification)
        }
        
        return notificationView
    }
    
    private fun handleNotificationClick(notification: NotificationItem) {
        when (notification.type) {
            "discussions" -> {
                val intent = Intent(this, DiscussionsActivity::class.java)
                startActivity(intent)
            }
            "assignment" -> {
                // Navigate to the specific assignment or assignment list
                val intent = Intent(this, TeacherAllCoursesActivity::class.java)
                startActivity(intent)
            }
            "module" -> {
                // Navigate to the specific module or course
                val intent = Intent(this, TeacherAllCoursesActivity::class.java)
                startActivity(intent)
            }
        }
    }
    
    private fun clearAllNotifications() {
        notificationsContainer.removeAllViews()
        val clearAllButton = findViewById<Button>(R.id.btn_clear_all)
        clearAllButton.visibility = View.GONE
        Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show()
    }
    
    private fun setupClickListeners() {
// No specific click listeners needed for this activity
    }
    
    private fun setupBottomNavigation() {
        val navDashboard = findViewById<LinearLayout>(R.id.nav_dashboard)
        val navCourses = findViewById<LinearLayout>(R.id.nav_courses)
        val navDiscussions = findViewById<LinearLayout>(R.id.nav_discussions)
        val navNotifications = findViewById<LinearLayout>(R.id.nav_notifications)
        val navProfile = findViewById<LinearLayout>(R.id.nav_profile)
        
        navDashboard.setOnClickListener {
            // Determine user type and navigate to appropriate dashboard
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navCourses.setOnClickListener {
            val intent = Intent(this, TeacherAllCoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navDiscussions.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navNotifications.setOnClickListener {
            // Already on notifications page
        }
        
        navProfile.setOnClickListener {
            val intent = Intent(this, TeacherProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }
    
    data class NotificationItem(
        val type: String, // "discussions", "assignment", "module"
        val title: String,
        val subtitle: String,
        val time: String,
        val icon: Int,
        val iconBg: Int
    )
}
