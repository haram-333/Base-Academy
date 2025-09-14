package com.example.baseacademy

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class DashboardActivity : AppCompatActivity() {
    
    private val db = FirebaseFirestore.getInstance()
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)
        
        // Clear any existing system tray notifications to prevent duplicates
        clearSystemTrayNotifications()
        
        // Initialize swipe refresh
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        swipeRefreshLayout.setOnRefreshListener {
            loadUpcomingAssignments()
        }
        
        // Set up click listeners for navigation
        setupClickListeners()
        
        // Load student name, courses, and assignments
        loadStudentInfo()
        loadDashboardCourses()
        loadUpcomingAssignments()
        
        // Setup real-time notification listener for system tray notifications
        setupRealtimeNotificationListener()
        
        // Initialize FCM token for push notifications
        FCMNotificationHelper.getAndStoreFCMToken(this)
    }
    
    override fun onResume() {
        super.onResume()
        // Refresh courses and assignments when returning to dashboard (e.g., after unenrolling)
        loadDashboardCourses()
        loadUpcomingAssignments()
    }
    
    override fun onBackPressed() {
        // Navigate to RoleSelectionActivity and clear entire back stack
        val intent = Intent(this, RoleSelectionActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    private fun clearSystemTrayNotifications() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.cancelAll()
        android.util.Log.d("DashboardActivity", "Cleared all system tray notifications")
    }
    
    private fun setupClickListeners() {
        // Set up "My Courses" section click listener
        val myCoursesSection = findViewById<LinearLayout>(R.id.my_courses_section)
        myCoursesSection.setOnClickListener {
            val intent = Intent(this, CoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        
        // Set up bottom navigation click listeners
        setupBottomNavigation()
    }
    
    private fun loadStudentInfo() {
        val session = SessionManager(this)
        val studentName = session.getUserName()
        val nameView = findViewById<TextView>(R.id.student_name)
        nameView.text = studentName ?: "Student"
    }
    
    private fun loadDashboardCourses() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            showEmptyCourses()
            return
        }
        
        // Show loading state
        showLoadingCourses()
        
        // Load enrollments from Firestore
        db.collection("students").document(studentId)
            .collection("enrollments")
            .get()
            .addOnSuccessListener { snap ->
                if (snap.isEmpty) {
                    showEmptyCourses()
                } else {
                    showDashboardCourses(snap.documents)
                }
            }
            .addOnFailureListener {
                showEmptyCourses()
            }
    }
    
    private fun showLoadingCourses() {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_courses_container)
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_courses_container)
        val horizontalScrollView = findViewById<HorizontalScrollView>(R.id.horizontal_scroll_view)
        
        loadingContainer.visibility = View.VISIBLE
        coursesContainer.visibility = View.GONE
        emptyContainer.visibility = View.GONE
        horizontalScrollView.visibility = View.GONE
    }
    
    private fun showEmptyCourses() {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_courses_container)
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_courses_container)
        val horizontalScrollView = findViewById<HorizontalScrollView>(R.id.horizontal_scroll_view)
        
        loadingContainer.visibility = View.GONE
        coursesContainer.visibility = View.GONE
        emptyContainer.visibility = View.VISIBLE
        horizontalScrollView.visibility = View.GONE
    }
    
    private fun showDashboardCourses(enrollments: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_courses_container)
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_courses_container)
        val horizontalScrollView = findViewById<HorizontalScrollView>(R.id.horizontal_scroll_view)
        
        loadingContainer.visibility = View.GONE
        coursesContainer.visibility = View.VISIBLE
        emptyContainer.visibility = View.GONE
        horizontalScrollView.visibility = View.VISIBLE
        
        // Clear existing courses
        coursesContainer.removeAllViews()
        
        // Add each enrolled course
        enrollments.forEach { enrollment ->
            val courseName = enrollment.getString("courseName") ?: ""
            val courseCode = enrollment.getString("courseCode") ?: ""
            val instructor = enrollment.getString("instructor") ?: ""
            val semester = enrollment.getString("semester") ?: ""
            
            val courseCard = createDashboardCourseCard(courseName, courseCode, instructor, semester)
            coursesContainer.addView(courseCard)
        }
        
        // Add "View All" button
        val viewAllButton = createViewAllButton()
        coursesContainer.addView(viewAllButton)
    }
    
    private fun createDashboardCourseCard(courseName: String, courseCode: String, instructor: String, semester: String): View {
        val inflater = LayoutInflater.from(this)
        val courseCard = inflater.inflate(R.layout.dashboard_course_card, null) as FrameLayout
        
        // Set proper dimensions like the original cards (250dp x 160dp)
        val layoutParams = LinearLayout.LayoutParams(
            (250 * resources.displayMetrics.density).toInt(), // 250dp
            (160 * resources.displayMetrics.density).toInt()  // 160dp
        )
        layoutParams.setMargins(0, 0, (12 * resources.displayMetrics.density).toInt(), 0) // 12dp margin
        courseCard.layoutParams = layoutParams
        
        // Get course color for overlay
        val courseColor = CourseColorUtils.getCourseColor(courseName)
        val textColor = CourseColorUtils.getContrastTextColor(courseColor)
        
        // Set overlay color instead of background color
        val overlayView = courseCard.findViewById<View>(R.id.overlay_view)
        if (overlayView != null) {
            overlayView.setBackgroundColor(CourseColorUtils.getMediumColor(courseColor))
        }
        
        // Set course details
        val nameView = courseCard.findViewById<TextView>(R.id.course_name)
        
        nameView.text = courseName
        nameView.setTextColor(textColor)
        
        // Set click listener
        courseCard.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("course_code", courseCode)
            intent.putExtra("instructor", instructor)
            intent.putExtra("semester", semester)
            startActivity(intent)
        }
        
        return courseCard
    }
    
    private fun createViewAllButton(): View {
        val inflater = LayoutInflater.from(this)
        val viewAllButton = inflater.inflate(R.layout.view_all_courses_button, null) as LinearLayout
        
        // Set proper dimensions like the original button (120dp x 160dp)
        val layoutParams = LinearLayout.LayoutParams(
            (120 * resources.displayMetrics.density).toInt(), // 120dp
            (160 * resources.displayMetrics.density).toInt()  // 160dp
        )
        layoutParams.setMargins(0, 0, (12 * resources.displayMetrics.density).toInt(), 0) // 12dp margin
        viewAllButton.layoutParams = layoutParams
        
        viewAllButton.setOnClickListener {
            val intent = Intent(this, CoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        return viewAllButton
    }
    
    
    private fun setupBottomNavigation() {
        // Find bottom navigation items and set click listeners
        val bottomNav = findViewById<LinearLayout>(R.id.bottom_nav)
        
        // Dashboard button (already on dashboard, so no action needed)
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            // Already on dashboard, do nothing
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
            startActivity(intent)
        }
        
        // Notifications button
        val notificationsBtn = bottomNav.getChildAt(3) as LinearLayout
        notificationsBtn.setOnClickListener {
            val intent = Intent(this, StudentNotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        // Profile button
        val profileBtn = bottomNav.getChildAt(4) as LinearLayout
        profileBtn.setOnClickListener {
            val intent = Intent(this, StudentProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
    }

    private fun loadUpcomingAssignments() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            showEmptyAssignments()
            return
        }
        
        showLoadingAssignments()
        
        // Get all enrolled courses first
        db.collection("students").document(studentId)
            .collection("enrollments")
            .get()
            .addOnSuccessListener { enrollmentsSnap ->
                if (enrollmentsSnap.isEmpty) {
                    showEmptyAssignments()
                    return@addOnSuccessListener
                }
                
                val assignments = mutableListOf<DashboardAssignmentData>()
                var completedQueries = 0
                val totalQueries = enrollmentsSnap.size()
                
                for (enrollment in enrollmentsSnap.documents) {
                    val courseName = enrollment.getString("courseName") ?: ""
                    val instructor = enrollment.getString("instructor") ?: ""
                    
                    // Find the teacher and get assignments for this course
                    db.collection("teachers")
                        .whereEqualTo("name", instructor)
                        .get()
                        .addOnSuccessListener { teachersSnap ->
                            if (!teachersSnap.isEmpty) {
                                val teacherDoc = teachersSnap.documents[0]
                                val teacherId = teacherDoc.id
                                
                                // Get assignments for this course
                                db.collection("teachers").document(teacherId)
                                    .collection("courses")
                                    .whereEqualTo("title", courseName)
                                    .get()
                                    .addOnSuccessListener { coursesSnap ->
                                        if (!coursesSnap.isEmpty) {
                                            val courseDoc = coursesSnap.documents[0]
                                            val courseId = courseDoc.id
                                            
                                            // Get assignments for this course
                                            db.collection("teachers").document(teacherId)
                                                .collection("courses").document(courseId)
                                                .collection("assignments")
                                                .get()
                                                .addOnSuccessListener { assignmentsSnap ->
                                                    // Check each assignment to see if student has already submitted
                                                    var assignmentProcessed = 0
                                                    val totalAssignments = assignmentsSnap.documents.size
                                                    
                                                    if (totalAssignments == 0) {
                                                        completedQueries++
                                                        if (completedQueries == totalQueries) {
                                                            if (assignments.isEmpty()) {
                                                                showEmptyAssignments()
                                                            } else {
                                                                showAssignments(assignments)
                                                            }
                                                        }
                                                        return@addOnSuccessListener
                                                    }
                                                    
                                                    // Sort assignments by creation date (newest first) to match other activities
                                                    val sortedAssignments = assignmentsSnap.documents.sortedByDescending { doc ->
                                                        doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now()
                                                    }
                                                    
                                                    for (assignment in sortedAssignments) {
                                                        val title = assignment.getString("title") ?: "Untitled Assignment"
                                                        val dueDateTimestamp = assignment.getTimestamp("dueDate")
                                                        val assignmentIndex = sortedAssignments.indexOf(assignment)
                                                        
                                                        // Check if this assignment has been submitted by the current student
                                                        db.collection("assignmentSubmissions")
                                                            .whereEqualTo("studentId", studentId)
                                                            .whereEqualTo("teacherId", teacherId)
                                                            .whereEqualTo("courseId", courseId)
                                                            .whereEqualTo("assignmentIndex", assignmentIndex)
                                                            .whereEqualTo("assignmentTitle", title)
                                                            .get()
                                                            .addOnSuccessListener { submissionSnap ->
                                                                assignmentProcessed++
                                                                
                                                                // Only add assignment if NOT submitted (upcoming assignments only)
                                                                if (submissionSnap.isEmpty) {
                                                                    val dueDateString = if (dueDateTimestamp != null) {
                                                                        val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                                        val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                                                                        val dateStr = dateFormat.format(dueDateTimestamp.toDate())
                                                                        val timeStr = timeFormat.format(dueDateTimestamp.toDate())
                                                                        "$dateStr at $timeStr"
                                                                    } else {
                                                                        "No due date"
                                                                    }
                                                                    
                                                                    val assignmentData = DashboardAssignmentData(
                                                                        title = title,
                                                                        dueDate = dueDateString,
                                                                        courseName = courseName,
                                                                        teacherId = teacherId,
                                                                        courseId = courseId,
                                                                        assignmentIndex = assignmentIndex
                                                                    )
                                                                    assignments.add(assignmentData)
                                                                }
                                                                
                                                                // Check if all assignments for this course are processed
                                                                if (assignmentProcessed == totalAssignments) {
                                                                    completedQueries++
                                                                    if (completedQueries == totalQueries) {
                                                                        if (assignments.isEmpty()) {
                                                                            showEmptyAssignments()
                                                                        } else {
                                                                            showAssignments(assignments)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            .addOnFailureListener {
                                                                assignmentProcessed++
                                                                // On failure, assume not submitted and add the assignment
                                                                val dueDateString = if (dueDateTimestamp != null) {
                                                                    val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                                    val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                                                                    val dateStr = dateFormat.format(dueDateTimestamp.toDate())
                                                                    val timeStr = timeFormat.format(dueDateTimestamp.toDate())
                                                                    "$dateStr at $timeStr"
                                                                } else {
                                                                    "No due date"
                                                                }
                                                                
                                                                val assignmentData = DashboardAssignmentData(
                                                                    title = title,
                                                                    dueDate = dueDateString,
                                                                    courseName = courseName,
                                                                    teacherId = teacherId,
                                                                    courseId = courseId,
                                                                    assignmentIndex = assignmentIndex
                                                                )
                                                                assignments.add(assignmentData)
                                                                
                                                                if (assignmentProcessed == totalAssignments) {
                                                                    completedQueries++
                                                                    if (completedQueries == totalQueries) {
                                                                        if (assignments.isEmpty()) {
                                                                            showEmptyAssignments()
                                                                        } else {
                                                                            showAssignments(assignments)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    completedQueries++
                                                    if (completedQueries == totalQueries) {
                                                        if (assignments.isEmpty()) {
                                                            showEmptyAssignments()
                                                        } else {
                                                            showAssignments(assignments)
                                                        }
                                                    }
                                                }
                                        } else {
                                            completedQueries++
                                            if (completedQueries == totalQueries) {
                                                if (assignments.isEmpty()) {
                                                    showEmptyAssignments()
                                                } else {
                                                    showAssignments(assignments)
                                                }
                                            }
                                        }
                                    }
                                    .addOnFailureListener {
                                        completedQueries++
                                        if (completedQueries == totalQueries) {
                                            if (assignments.isEmpty()) {
                                                showEmptyAssignments()
                                            } else {
                                                showAssignments(assignments)
                                            }
                                        }
                                    }
                            } else {
                                completedQueries++
                                if (completedQueries == totalQueries) {
                                    if (assignments.isEmpty()) {
                                        showEmptyAssignments()
                                    } else {
                                        showAssignments(assignments)
                                    }
                                }
                            }
                        }
                        .addOnFailureListener {
                            completedQueries++
                            if (completedQueries == totalQueries) {
                                if (assignments.isEmpty()) {
                                    showEmptyAssignments()
                                } else {
                                    showAssignments(assignments)
                                }
                            }
                        }
                }
            }
            .addOnFailureListener {
                showEmptyAssignments()
            }
    }
    
    private fun showLoadingAssignments() {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_assignments_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_assignments_container)
        val assignmentsContainer = findViewById<LinearLayout>(R.id.assignments_container)
        
        loadingContainer.visibility = View.VISIBLE
        emptyContainer.visibility = View.GONE
        assignmentsContainer.visibility = View.GONE
    }
    
    private fun showEmptyAssignments() {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_assignments_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_assignments_container)
        val assignmentsContainer = findViewById<LinearLayout>(R.id.assignments_container)
        
        loadingContainer.visibility = View.GONE
        emptyContainer.visibility = View.VISIBLE
        assignmentsContainer.visibility = View.GONE
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun showAssignments(assignments: List<DashboardAssignmentData>) {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_assignments_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_assignments_container)
        val assignmentsContainer = findViewById<LinearLayout>(R.id.assignments_container)
        
        loadingContainer.visibility = View.GONE
        emptyContainer.visibility = View.GONE
        assignmentsContainer.visibility = View.VISIBLE
        
        // Clear existing assignments
        assignmentsContainer.removeAllViews()
        
        // Add each assignment (limit to 3 for dashboard)
        val limitedAssignments = assignments.take(3)
        for (assignment in limitedAssignments) {
            val assignmentView = createDashboardAssignmentView(assignment)
            assignmentsContainer.addView(assignmentView)
        }
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun createDashboardAssignmentView(assignment: DashboardAssignmentData): View {
        val inflater = LayoutInflater.from(this)
        val assignmentView = inflater.inflate(R.layout.dashboard_assignment_item, null) as LinearLayout
        
        val titleView = assignmentView.findViewById<TextView>(R.id.assignment_title)
        val dueDateView = assignmentView.findViewById<TextView>(R.id.assignment_due_date)
        val courseView = assignmentView.findViewById<TextView>(R.id.assignment_course)
        
        titleView.text = assignment.title
        dueDateView.text = "Due: ${assignment.dueDate}"
        courseView.text = assignment.courseName
        
        // Add click listener to navigate to assignment submission
        assignmentView.setOnClickListener {
            val intent = Intent(this, AssignmentSubmissionActivity::class.java)
            intent.putExtra("assignment_title", assignment.title)
            intent.putExtra("assignment_due_date", assignment.dueDate)
            intent.putExtra("course_name", assignment.courseName)
            intent.putExtra("assignment_index", assignment.assignmentIndex)
            
            // Get student information from session
            val session = SessionManager(this)
            intent.putExtra("student_id", session.getUserId() ?: "")
            intent.putExtra("student_name", session.getUserName() ?: "")
            
            // Pass teacherId and courseId for proper assignment submission
            intent.putExtra("teacher_id", assignment.teacherId)
            intent.putExtra("course_id", assignment.courseId)
            
            startActivity(intent)
        }
        
        return assignmentView
    }
    
    data class DashboardAssignmentData(
        val title: String,
        val dueDate: String,
        val courseName: String,
        val teacherId: String = "",
        val courseId: String = "",
        val assignmentIndex: Int = 0
    )
    
    private fun setupRealtimeNotificationListener() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            return
        }
        
        // Listen for new notifications in real-time
        db.collection("students")
            .document(studentId)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1) // Only listen for the most recent notification
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    android.util.Log.e("DashboardActivity", "Error listening for notifications: ${error.message}")
                    return@addSnapshotListener
                }
                
                if (snapshot != null && !snapshot.isEmpty) {
                    val latestNotification = snapshot.documents[0]
                    val createdAt = latestNotification.getTimestamp("createdAt")
                    
                    // Check if this is a new notification (created within the last 30 seconds)
                    if (createdAt != null) {
                        val now = com.google.firebase.Timestamp.now()
                        val timeDiff = now.seconds - createdAt.seconds
                        
                        if (timeDiff <= 30) { // New notification (within 30 seconds)
                            android.util.Log.d("DashboardActivity", "New notification detected, showing system notification")
                            showSystemNotificationForNotification(latestNotification)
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
}
