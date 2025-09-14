package com.example.baseacademy

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class StudentNotificationsActivity : AppCompatActivity() {
    
    private lateinit var notificationsContainer: LinearLayout
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)
        
        // Clear any existing system tray notifications to prevent duplicates
        clearSystemTrayNotifications()
        
        initializeViews()
        loadStudentNotifications()
        setupRealtimeNotificationListener() // Listen for new notifications in real-time
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun initializeViews() {
        notificationsContainer = findViewById(R.id.notifications_container)
        
        // Setup clear all button
        val btnClearAll = findViewById<Button>(R.id.btn_clear_all)
        btnClearAll.setOnClickListener {
            clearAllNotifications()
        }
    }
    
    private fun clearSystemTrayNotifications() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.cancelAll()
        android.util.Log.d("StudentNotificationsActivity", "Cleared all system tray notifications")
    }
    
    private fun loadStudentNotifications() {
        // Show loading state
        showLoadingNotifications()
        
        // Get current student ID
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            showEmptyNotifications()
            return
        }
        
        // Load notifications from Firebase
        db.collection("students")
            .document(studentId)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    showEmptyNotifications()
                } else {
                    showNotifications(snapshot.documents)
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("StudentNotificationsActivity", "Failed to load notifications: ${e.message}")
                showEmptyNotifications()
            }
    }
    
    private fun setupRealtimeNotificationListener() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            return
        }
        
        // Store the timestamp when the activity was created to avoid showing old notifications
        val activityCreatedTime = System.currentTimeMillis()
        
        // Listen for new notifications in real-time
        db.collection("students")
            .document(studentId)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1) // Only listen for the most recent notification
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("StudentNotificationsActivity", "Error listening for notifications: ${error.message}")
                    return@addSnapshotListener
                }
                
                if (snapshot != null && !snapshot.isEmpty) {
                    val latestNotification = snapshot.documents[0]
                    val createdAt = latestNotification.getTimestamp("createdAt")
                    
                    // Only show system notification if:
                    // 1. The notification was created AFTER this activity was opened
                    // 2. The notification is truly new (within last 10 seconds)
                    if (createdAt != null) {
                        val notificationTime = createdAt.toDate().time
                        val now = System.currentTimeMillis()
                        val timeDiff = now - notificationTime
                        
                        // Only show if notification is newer than when activity was created AND very recent
                        if (notificationTime > activityCreatedTime && timeDiff <= 10000) { // 10 seconds
                            android.util.Log.d("StudentNotificationsActivity", "New notification detected, showing system notification")
                            showSystemNotificationForNotification(latestNotification)
                        } else {
                            android.util.Log.d("StudentNotificationsActivity", "Skipping notification - not new enough or already seen")
                        }
                    }
                }
            }
    }
    
    private fun showSystemNotificationForNotification(notification: com.google.firebase.firestore.DocumentSnapshot) {
        val title = notification.getString("title") ?: "New Notification"
        val message = notification.getString("message") ?: ""
        val type = notification.getString("type") ?: "general"
        val courseId = notification.getString("courseId")
        val teacherId = notification.getString("teacherId")
        val moduleId = notification.getString("moduleId")
        val courseName = notification.getString("courseName") ?: ""
        
        // Show system notification
        val notificationHelper = NotificationHelper(this)
        
        when (type) {
            "module" -> {
                if (!courseId.isNullOrBlank() && !teacherId.isNullOrBlank() && !moduleId.isNullOrBlank()) {
                    notificationHelper.showModuleNotification(
                        title = title,
                        message = message,
                        courseId = courseId,
                        teacherId = teacherId,
                        moduleId = moduleId,
                        courseName = courseName
                    )
                }
            }
            "test" -> {
                notificationHelper.showGeneralNotification(
                    title = title,
                    message = message,
                    targetActivity = StudentNotificationsActivity::class.java
                )
            }
            else -> {
                notificationHelper.showGeneralNotification(
                    title = title,
                    message = message,
                    targetActivity = StudentNotificationsActivity::class.java
                )
            }
        }
    }
    
    private fun showLoadingNotifications() {
        notificationsContainer.removeAllViews()
        
        // Hide clear all button during loading
        val btnClearAll = findViewById<Button>(R.id.btn_clear_all)
        btnClearAll.visibility = android.view.View.GONE
        
        val loadingView = createLoadingView()
        notificationsContainer.addView(loadingView)
    }
    
    private fun showEmptyNotifications() {
        notificationsContainer.removeAllViews()
        
        // Hide clear all button when no notifications
        val btnClearAll = findViewById<Button>(R.id.btn_clear_all)
        btnClearAll.visibility = android.view.View.GONE
        
        val emptyView = createEmptyNotificationsView()
        notificationsContainer.addView(emptyView)
    }
    
    private fun showNotifications(notifications: List<com.google.firebase.firestore.DocumentSnapshot>) {
        notificationsContainer.removeAllViews()
        
        // Show clear all button if there are notifications
        val btnClearAll = findViewById<Button>(R.id.btn_clear_all)
        btnClearAll.visibility = if (notifications.isNotEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        
        notifications.forEach { notificationDoc ->
            val notificationView = createNotificationView(notificationDoc)
            notificationsContainer.addView(notificationView)
        }
    }
    
    private fun createLoadingView(): View {
        val loadingView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding(32, 64, 32, 64)
        }
        
        val progressBar = ProgressBar(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        
        val loadingText = TextView(this).apply {
            text = "Loading notifications..."
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            setPadding(0, 16, 0, 0)
        }
        
        loadingView.addView(progressBar)
        loadingView.addView(loadingText)
        
        return loadingView
    }
    
    private fun createEmptyNotificationsView(): View {
        val emptyView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding(32, 64, 32, 64)
        }
        
        val iconText = TextView(this).apply {
            text = "🔔"
            textSize = 48f
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }
        
        val titleText = TextView(this).apply {
            text = "No Notifications"
            textSize = 20f
            setTextColor(resources.getColor(android.R.color.black, null))
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 8
            }
        }
        
        val subtitleText = TextView(this).apply {
            text = "You'll see important updates and announcements here"
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        
        emptyView.addView(iconText)
        emptyView.addView(titleText)
        emptyView.addView(subtitleText)
        
        return emptyView
    }
    
    private fun createNotificationView(notificationDoc: com.google.firebase.firestore.DocumentSnapshot): View {
        val notificationView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 16, 16, 16)
            setBackgroundColor(resources.getColor(android.R.color.white, null))
            elevation = 2f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(16, 8, 16, 8)
            }
        }
        
        val title = notificationDoc.getString("title") ?: "Notification"
        val message = notificationDoc.getString("message") ?: "No message"
        val timestamp = notificationDoc.getTimestamp("createdAt")?.toDate()
        val type = notificationDoc.getString("type") ?: "general"
        val courseId = notificationDoc.getString("courseId")
        val teacherId = notificationDoc.getString("teacherId")
        val moduleId = notificationDoc.getString("moduleId")
        val moduleTitle = notificationDoc.getString("moduleTitle") // Get actual module title
        
        val titleText = TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, null))
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 4
            }
        }
        
        val messageText = TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 8
            }
        }
        
        val timeText = TextView(this).apply {
            text = if (timestamp != null) {
                val now = java.util.Date()
                val diff = now.time - timestamp.time
                when {
                    diff < 60000 -> "Just now"
                    diff < 3600000 -> "${diff / 60000}m ago"
                    diff < 86400000 -> "${diff / 3600000}h ago"
                    else -> "${diff / 86400000}d ago"
                }
            } else {
                "Unknown time"
            }
            textSize = 12f
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        
        notificationView.addView(titleText)
        notificationView.addView(messageText)
        notificationView.addView(timeText)
        
        // Add click listener for navigation - use moduleTitle for search if available
        notificationView.setOnClickListener {
            val searchTitle = if (type == "module" && !moduleTitle.isNullOrBlank()) {
                moduleTitle
            } else {
                title
            }
            handleNotificationClick(type, courseId, teacherId, moduleId, searchTitle)
        }
        
        return notificationView
    }
    
    private fun handleNotificationClick(type: String, courseId: String?, teacherId: String?, moduleId: String?, title: String) {
        android.util.Log.d("StudentNotificationsActivity", "Notification clicked - Type: $type, CourseId: $courseId, TeacherId: $teacherId, ModuleId: $moduleId")
        
        when (type) {
            "module" -> {
                if (!courseId.isNullOrBlank() && !teacherId.isNullOrBlank() && !moduleId.isNullOrBlank()) {
                    // Navigate to specific module
                    android.util.Log.d("StudentNotificationsActivity", "Navigating to module: $moduleId")
                    val intent = Intent(this, ModuleDetailsActivity::class.java)
                    intent.putExtra("course_name", title)
                    intent.putExtra("course_id", courseId)
                    intent.putExtra("teacher_id", teacherId)
                    intent.putExtra("module_id", moduleId)
                    startActivity(intent)
                } else {
                    android.util.Log.e("StudentNotificationsActivity", "Missing module data - CourseId: $courseId, TeacherId: $teacherId, ModuleId: $moduleId")
                    // Try to find the module by searching through enrolled courses
                    findModuleInEnrolledCourses(title)
                }
            }
            "course" -> {
                if (!courseId.isNullOrBlank() && !teacherId.isNullOrBlank()) {
                    // Navigate to course details
                    android.util.Log.d("StudentNotificationsActivity", "Navigating to course: $courseId")
                    val intent = Intent(this, CourseDetailsActivity::class.java)
                    intent.putExtra("course_name", title)
                    intent.putExtra("courseId", courseId)
                    intent.putExtra("teacherId", teacherId)
                    startActivity(intent)
                } else {
                    android.util.Log.e("StudentNotificationsActivity", "Missing course data - CourseId: $courseId, TeacherId: $teacherId")
                    Toast.makeText(this, "Course information not available. Missing: ${getMissingFields(courseId, teacherId, null)}", Toast.LENGTH_LONG).show()
                }
            }
            "assignment" -> {
                // Navigate to assignments or courses page
                val intent = Intent(this, CoursesActivity::class.java)
                startActivity(intent)
                Toast.makeText(this, "Check your courses for assignment details", Toast.LENGTH_SHORT).show()
            }
            else -> {
                // General notification - no specific action
                Toast.makeText(this, "Notification: $title", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun getMissingFields(courseId: String?, teacherId: String?, moduleId: String?): String {
        val missing = mutableListOf<String>()
        if (courseId.isNullOrBlank()) missing.add("CourseId")
        if (teacherId.isNullOrBlank()) missing.add("TeacherId")
        if (moduleId != null && moduleId.isBlank()) missing.add("ModuleId")
        return missing.joinToString(", ")
    }
    
    private fun findModuleInEnrolledCourses(moduleTitle: String) {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading dialog
        showSearchLoadingDialog()
        
        android.util.Log.d("StudentNotificationsActivity", "Searching for module '$moduleTitle' in enrolled courses")
        
        // First try to get enrollments with proper structure
        db.collection("students")
            .document(studentId)
            .collection("enrollments")
            .get()
            .addOnSuccessListener { enrollmentSnapshot ->
                if (enrollmentSnapshot.isEmpty) {
                    // If no enrollments found, try alternative approach
                    searchAllCoursesForModule(moduleTitle)
                    return@addOnSuccessListener
                }
                
                var searchCompleted = 0
                var moduleFound = false
                val totalEnrollments = enrollmentSnapshot.size()
                
                enrollmentSnapshot.documents.forEach { enrollment ->
                    val courseId = enrollment.getString("courseId")
                    val teacherId = enrollment.getString("teacherId")
                    
                    if (!courseId.isNullOrBlank() && !teacherId.isNullOrBlank()) {
                        // Get all modules in this course and search for matches
                        db.collection("teachers")
                            .document(teacherId)
                            .collection("courses")
                            .document(courseId)
                            .collection("modules")
                            .get()
                            .addOnSuccessListener { allModulesSnapshot ->
                                searchCompleted++
                                
                                if (!moduleFound && !allModulesSnapshot.isEmpty) {
                                    // Search through all modules for matches
                                    for (moduleDoc in allModulesSnapshot.documents) {
                                        val moduleTitleFromDb = moduleDoc.getString("title") ?: ""
                                        
                                        // Try different matching strategies
                                        if (moduleTitleFromDb.equals(moduleTitle, ignoreCase = true) ||
                                            moduleTitleFromDb.contains(moduleTitle, ignoreCase = true) ||
                                            moduleTitle.contains(moduleTitleFromDb, ignoreCase = true) ||
                                            // For "New Module Available" notifications, try to extract module name from message
                                            (moduleTitle == "New Module Available" && moduleTitleFromDb.isNotEmpty())) {
                                            
                                            moduleFound = true
                                            android.util.Log.d("StudentNotificationsActivity", "Found module: $moduleTitleFromDb in course: $courseId")
                                            
                                            // Navigate to the found module
                                            val intent = Intent(this, ModuleDetailsActivity::class.java)
                                            intent.putExtra("course_name", enrollment.getString("courseName") ?: "")
                                            intent.putExtra("course_id", courseId)
                                            intent.putExtra("teacher_id", teacherId)
                                            intent.putExtra("module_id", moduleDoc.id)
                                            hideSearchLoadingDialog()
                                            startActivity(intent)
                                            return@addOnSuccessListener
                                        }
                                    }
                                }
                                
                                if (searchCompleted == totalEnrollments && !moduleFound) {
                                    // If no specific module found, try alternative search
                                    searchAllCoursesForModule(moduleTitle)
                                }
                            }
                            .addOnFailureListener { e ->
                                searchCompleted++
                                android.util.Log.e("StudentNotificationsActivity", "Failed to search modules in course $courseId: ${e.message}")
                                
                                if (searchCompleted == totalEnrollments && !moduleFound) {
                                    searchAllCoursesForModule(moduleTitle)
                                }
                            }
                    } else {
                        searchCompleted++
                        if (searchCompleted == totalEnrollments && !moduleFound) {
                            searchAllCoursesForModule(moduleTitle)
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("StudentNotificationsActivity", "Failed to load enrollments: ${e.message}")
                // Try alternative search approach
                searchAllCoursesForModule(moduleTitle)
            }
    }
    
    private fun searchAllCoursesForModule(moduleTitle: String) {
        android.util.Log.d("StudentNotificationsActivity", "Trying alternative search for module '$moduleTitle'")
        
        // Search through all teachers and courses to find the module - limit to recent courses for speed
        db.collectionGroup("courses")
            .limit(10) // Limit to 10 most recent courses for faster search
            .get()
            .addOnSuccessListener { coursesSnapshot ->
                if (coursesSnapshot.isEmpty) {
                    hideSearchLoadingDialog()
                    Toast.makeText(this, "No courses found. Please check your enrollment.", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }
                
                var searchCompleted = 0
                var moduleFound = false
                val totalCourses = coursesSnapshot.size()
                
                coursesSnapshot.documents.forEach { courseDoc ->
                    val courseId = courseDoc.id
                    val teacherId = courseDoc.reference.parent.parent?.id
                    
                    if (!teacherId.isNullOrBlank()) {
                        // Get all modules in this course
                        db.collection("teachers")
                            .document(teacherId)
                            .collection("courses")
                            .document(courseId)
                            .collection("modules")
                            .get()
                            .addOnSuccessListener { modulesSnapshot ->
                                searchCompleted++
                                
                                if (!moduleFound && !modulesSnapshot.isEmpty) {
                                    // Search through all modules for matches
                                    for (moduleDoc in modulesSnapshot.documents) {
                                        val moduleTitleFromDb = moduleDoc.getString("title") ?: ""
                                        
                                        // Try different matching strategies
                                        if (moduleTitleFromDb.equals(moduleTitle, ignoreCase = true) ||
                                            moduleTitleFromDb.contains(moduleTitle, ignoreCase = true) ||
                                            moduleTitle.contains(moduleTitleFromDb, ignoreCase = true) ||
                                            // For "New Module Available" notifications, try to extract module name from message
                                            (moduleTitle == "New Module Available" && moduleTitleFromDb.isNotEmpty())) {
                                            
                                            moduleFound = true
                                            android.util.Log.d("StudentNotificationsActivity", "Found module: $moduleTitleFromDb in course: $courseId")
                                            
                                            // Navigate to the found module
                                            val intent = Intent(this, ModuleDetailsActivity::class.java)
                                            intent.putExtra("course_name", courseDoc.getString("name") ?: "")
                                            intent.putExtra("course_id", courseId)
                                            intent.putExtra("teacher_id", teacherId)
                                            intent.putExtra("module_id", moduleDoc.id)
                                            hideSearchLoadingDialog()
                                            startActivity(intent)
                                            return@addOnSuccessListener
                                        }
                                    }
                                }
                                
                                if (searchCompleted == totalCourses && !moduleFound) {
                                    // If still no match, show most recent module
                                    showMostRecentModule()
                                }
                            }
                            .addOnFailureListener { e ->
                                searchCompleted++
                                android.util.Log.e("StudentNotificationsActivity", "Failed to search modules in course $courseId: ${e.message}")
                                
                                if (searchCompleted == totalCourses && !moduleFound) {
                                    showMostRecentModule()
                                }
                            }
                    } else {
                        searchCompleted++
                        if (searchCompleted == totalCourses && !moduleFound) {
                            showMostRecentModule()
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("StudentNotificationsActivity", "Failed to search all courses: ${e.message}")
                hideSearchLoadingDialog()
                showMostRecentModule()
            }
    }
    
    private fun showMostRecentModule() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            return
        }
        
        android.util.Log.d("StudentNotificationsActivity", "Showing most recent module as fallback")
        
        // Get student's enrollments and find the most recent module
        db.collection("students")
            .document(studentId)
            .collection("enrollments")
            .get()
            .addOnSuccessListener { enrollmentSnapshot ->
                if (enrollmentSnapshot.isEmpty) {
                    hideSearchLoadingDialog()
                    Toast.makeText(this, "No enrolled courses found", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                
                var searchCompleted = 0
                var mostRecentModule: Triple<String, String, String>? = null // courseId, teacherId, moduleId
                var mostRecentTime: Long = 0
                val totalEnrollments = enrollmentSnapshot.size()
                
                enrollmentSnapshot.documents.forEach { enrollment ->
                    val courseId = enrollment.getString("courseId")
                    val teacherId = enrollment.getString("teacherId")
                    
                    if (!courseId.isNullOrBlank() && !teacherId.isNullOrBlank()) {
                        // Get all modules in this course
                        db.collection("teachers")
                            .document(teacherId)
                            .collection("courses")
                            .document(courseId)
                            .collection("modules")
                            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                            .limit(1)
                            .get()
                            .addOnSuccessListener { moduleSnapshot ->
                                searchCompleted++
                                
                                if (!moduleSnapshot.isEmpty) {
                                    val moduleDoc = moduleSnapshot.documents[0]
                                    val createdAt = moduleDoc.getTimestamp("createdAt")?.seconds ?: 0
                                    
                                    if (createdAt > mostRecentTime) {
                                        mostRecentTime = createdAt
                                        mostRecentModule = Triple(courseId, teacherId, moduleDoc.id)
                                    }
                                }
                                
                                if (searchCompleted == totalEnrollments) {
                                    if (mostRecentModule != null) {
                                        val (courseId, teacherId, moduleId) = mostRecentModule!!
                                        android.util.Log.d("StudentNotificationsActivity", "Navigating to most recent module: $moduleId")
                                        
                                        val intent = Intent(this, ModuleDetailsActivity::class.java)
                                        intent.putExtra("course_name", "Recent Module")
                                        intent.putExtra("course_id", courseId)
                                        intent.putExtra("teacher_id", teacherId)
                                        intent.putExtra("module_id", moduleId)
                                        hideSearchLoadingDialog()
                                        startActivity(intent)
                                    } else {
                                        hideSearchLoadingDialog()
                                        Toast.makeText(this, "No modules found in your enrolled courses", Toast.LENGTH_LONG).show()
                                    }
                                }
                            }
                            .addOnFailureListener { e ->
                                searchCompleted++
                                android.util.Log.e("StudentNotificationsActivity", "Failed to get recent module: ${e.message}")
                                
                                if (searchCompleted == totalEnrollments) {
                                    hideSearchLoadingDialog()
                                    Toast.makeText(this, "Failed to find recent module: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                    } else {
                        searchCompleted++
                        if (searchCompleted == totalEnrollments) {
                            Toast.makeText(this, "No modules found in your enrolled courses", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("StudentNotificationsActivity", "Failed to load enrollments: ${e.message}")
                hideSearchLoadingDialog()
                Toast.makeText(this, "Failed to load enrolled courses: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private var searchLoadingDialog: android.app.AlertDialog? = null
    
    private fun showSearchLoadingDialog() {
        val builder = android.app.AlertDialog.Builder(this)
        builder.setMessage("Searching for module...")
        builder.setCancelable(false)
        
        searchLoadingDialog = builder.create()
        searchLoadingDialog?.show()
    }
    
    private fun hideSearchLoadingDialog() {
        searchLoadingDialog?.dismiss()
        searchLoadingDialog = null
    }
    
    
    
    private fun setupClickListeners() {
        // Handle any specific click listeners for student notifications
    }
    
    private fun clearAllNotifications() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show confirmation dialog
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Clear All Notifications")
            .setMessage("Are you sure you want to clear all notifications? This action cannot be undone.")
            .setPositiveButton("Clear All") { _, _ ->
                // Delete all notifications from Firebase
                db.collection("students")
                    .document(studentId)
                    .collection("notifications")
                    .get()
                    .addOnSuccessListener { snapshot ->
                        val batch = db.batch()
                        snapshot.documents.forEach { doc ->
                            batch.delete(doc.reference)
                        }
                        batch.commit()
                            .addOnSuccessListener {
                                Toast.makeText(this, "All notifications cleared", Toast.LENGTH_SHORT).show()
                                loadStudentNotifications() // Reload to show empty state
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Failed to clear notifications: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to load notifications: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun setupBottomNavigation() {
        val bottomNav = findViewById<LinearLayout>(R.id.footer)
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Courses button
        val coursesBtn = bottomNav.getChildAt(1) as LinearLayout
        coursesBtn.setOnClickListener {
            val intent = Intent(this, CoursesActivity::class.java)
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
            val intent = Intent(this, StudentProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
    }
    
}
