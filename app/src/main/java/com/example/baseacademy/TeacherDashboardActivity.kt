package com.example.baseacademy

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
import androidx.cardview.widget.CardView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*

class TeacherDashboardActivity : AppCompatActivity() {
    
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_dashboard)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        setupClickListeners()
        setupBottomNavigation()
        loadTeacherName()
        loadTeacherCourses()
        loadRecentSubmissions()
        
        // Initialize FCM token for push notifications
        FCMNotificationHelper.getAndStoreFCMToken(this)
    }
    
    override fun onBackPressed() {
        // Navigate to RoleSelectionActivity and clear entire back stack
        val intent = Intent(this, RoleSelectionActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    private fun setupClickListeners() {
        // Set up "See All" courses click listener
        val seeAllCourses = findViewById<TextView>(R.id.see_all_courses)
        seeAllCourses.setOnClickListener {
            val intent = Intent(this, TeacherAllCoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
    }
    
    private fun loadTeacherName() {
        val session = SessionManager(this)
        val teacherId = session.getUserId()
        
        if (teacherId.isNullOrBlank()) {
            hideLoadingAndShowDefault()
            return
        }
        
        val teacherNameView = findViewById<TextView>(R.id.tvTeacherName)
        val loadingIndicator = findViewById<ProgressBar>(R.id.loading_teacher_name)
        
        // Show loading indicator
        loadingIndicator.visibility = View.VISIBLE
        teacherNameView.text = ""
        
        db.collection("teachers").document(teacherId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val name = document.getString("name") ?: "Teacher"
                    teacherNameView.text = name
                } else {
                    teacherNameView.text = "Teacher"
                }
                // Hide loading indicator
                loadingIndicator.visibility = View.GONE
            }
            .addOnFailureListener {
                // Show default name and hide loading indicator
                hideLoadingAndShowDefault()
            }
    }
    
    private fun hideLoadingAndShowDefault() {
        val teacherNameView = findViewById<TextView>(R.id.tvTeacherName)
        val loadingIndicator = findViewById<ProgressBar>(R.id.loading_teacher_name)
        
        loadingIndicator.visibility = View.GONE
        teacherNameView.text = "Teacher"
    }
    
    private fun loadTeacherCourses() {
        val session = SessionManager(this)
        val teacherId = session.getUserId()
        
        if (teacherId.isNullOrBlank()) {
            showEmptyCourses()
            return
        }
        
        // Show loading state
        showLoadingCourses()
        
        // Load courses from Firebase
        db.collection("teachers").document(teacherId)
            .collection("courses")
            .get()
            .addOnSuccessListener { snap ->
                if (snap.isEmpty) {
                    showEmptyCourses()
                } else {
                    showCourses(snap.documents)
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
    
    private fun showCourses(courses: List<com.google.firebase.firestore.DocumentSnapshot>) {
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
        
        // Add each course
        courses.forEach { courseDoc ->
            val courseName = courseDoc.getString("title") ?: ""
            val courseCode = courseDoc.getString("code") ?: ""
            val studentsCount = courseDoc.getLong("studentsCount") ?: 0
            
            val courseCard = createCourseCard(courseName, courseCode, studentsCount.toInt())
            coursesContainer.addView(courseCard)
        }
    }
    
    private fun createCourseCard(courseName: String, courseCode: String, studentsCount: Int): FrameLayout {
        val inflater = LayoutInflater.from(this)
        val courseCard = inflater.inflate(R.layout.dashboard_course_card, null) as FrameLayout
        
        // Set original dimensions (250dp width x 160dp height)
        val layoutParams = LinearLayout.LayoutParams(
            (250 * resources.displayMetrics.density).toInt(), // 250dp in pixels
            (160 * resources.displayMetrics.density).toInt()  // 160dp in pixels
        )
        layoutParams.setMargins(0, 0, (12 * resources.displayMetrics.density).toInt(), 0) // 12dp end margin
        courseCard.layoutParams = layoutParams
        
        // Set course data
        val titleView = courseCard.findViewById<TextView>(R.id.course_name)
        titleView.text = courseName
        
        // Add student count as a second line
        val contentLayout = titleView.parent as LinearLayout
        val studentsView = TextView(this).apply {
            text = "$studentsCount Students"
            setTextColor(resources.getColor(android.R.color.white, theme))
            textSize = 12f
        }
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.topMargin = 4
        studentsView.layoutParams = params
        contentLayout.addView(studentsView)
        
        // Set click listener
        courseCard.setOnClickListener {
            val intent = Intent(this, TeacherCoursesActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("course_description", courseCode)
            startActivity(intent)
        }
        
        return courseCard
    }
    
    private fun loadRecentSubmissions() {
        val session = SessionManager(this)
        val teacherId = session.getUserId()
        
        android.util.Log.d("TeacherDashboard", "loadRecentSubmissions called")
        android.util.Log.d("TeacherDashboard", "teacherId: $teacherId")
        
        if (teacherId.isNullOrEmpty()) {
            android.util.Log.e("TeacherDashboard", "teacherId is null or empty")
            showEmptySubmissions()
            return
        }
        
        showLoadingSubmissions()
        
        // Load recent submissions for this teacher (last 5 submissions)
        android.util.Log.d("TeacherDashboard", "Querying assignmentSubmissions collection...")
        
        // First try to get all submissions to see if there are any
        db.collection("assignmentSubmissions")
            .limit(10)
            .get()
            .addOnSuccessListener { allDocs ->
                android.util.Log.d("TeacherDashboard", "Total submissions in database: ${allDocs.size()}")
                for (doc in allDocs) {
                    android.util.Log.d("TeacherDashboard", "Submission doc: ${doc.id}, teacherId: ${doc.getString("teacherId")}, studentName: ${doc.getString("studentName")}")
                }
                
                // Now query for this specific teacher - try without orderBy first
                db.collection("assignmentSubmissions")
                    .whereEqualTo("teacherId", teacherId)
                    .limit(5)
                    .get()
                    .addOnSuccessListener { documents ->
                        android.util.Log.d("TeacherDashboard", "Query successful, found ${documents.size()} documents for teacher $teacherId")
                        if (documents.isEmpty) {
                            android.util.Log.d("TeacherDashboard", "No submissions found for this teacher, showing empty state")
                            showEmptySubmissions()
                        } else {
                            android.util.Log.d("TeacherDashboard", "Displaying ${documents.size()} submissions")
                            // Sort manually by submittedAt since we can't use orderBy with whereEqualTo
                            val sortedDocs = documents.documents.sortedByDescending { 
                                it.getTimestamp("submittedAt")?.toDate() ?: Date(0)
                            }
                            displayRecentSubmissions(sortedDocs)
                        }
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.e("TeacherDashboard", "Failed to load recent submissions: ${e.message}")
                        e.printStackTrace()
                        showEmptySubmissions()
                    }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("TeacherDashboard", "Failed to load all submissions: ${e.message}")
                e.printStackTrace()
                showEmptySubmissions()
            }
    }
    
    private fun showLoadingSubmissions() {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_submissions_container)
        val submissionsContainer = findViewById<LinearLayout>(R.id.submissions_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_submissions_container)
        
        loadingContainer.visibility = View.VISIBLE
        submissionsContainer.visibility = View.GONE
        emptyContainer.visibility = View.GONE
    }
    
    private fun showEmptySubmissions() {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_submissions_container)
        val submissionsContainer = findViewById<LinearLayout>(R.id.submissions_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_submissions_container)
        
        loadingContainer.visibility = View.GONE
        submissionsContainer.visibility = View.GONE
        emptyContainer.visibility = View.VISIBLE
    }
    
    private fun displayRecentSubmissions(submissions: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_submissions_container)
        val submissionsContainer = findViewById<LinearLayout>(R.id.submissions_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_submissions_container)
        
        loadingContainer.visibility = View.GONE
        emptyContainer.visibility = View.GONE
        submissionsContainer.visibility = View.VISIBLE
        
        submissionsContainer.removeAllViews()
        
        // Create a simple text list of recent submissions
        val textList = createRecentSubmissionsTextList(submissions)
        submissionsContainer.addView(textList)
    }
    
    private fun createRecentSubmissionsTextList(submissions: List<com.google.firebase.firestore.DocumentSnapshot>): TextView {
        val textView = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(16, 16, 16, 16)
            }
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setLineSpacing(8f, 1.2f)
        }
        
        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' h:mm a", Locale.getDefault())
        val submissionTexts = mutableListOf<String>()
        
        for (submission in submissions) {
            val studentName = submission.getString("studentName") ?: "Unknown Student"
            val assignmentTitle = submission.getString("assignmentTitle") ?: "Unknown Assignment"
            val courseName = submission.getString("courseName") ?: "Unknown Course"
            val submittedAt = submission.getTimestamp("submittedAt") ?: Timestamp.now()
            val isLate = submission.getBoolean("isLate") ?: false
            
            val dateTime = dateFormat.format(submittedAt.toDate())
            val lateIndicator = if (isLate) " (LATE)" else ""
            
            val submissionText = "• $studentName submitted '$assignmentTitle' in $courseName on $dateTime$lateIndicator"
            submissionTexts.add(submissionText)
        }
        
        textView.text = submissionTexts.joinToString("\n")
        return textView
    }
    
    private fun createRecentSubmissionView(submission: com.google.firebase.firestore.DocumentSnapshot): View {
        val inflater = LayoutInflater.from(this)
        val submissionView = inflater.inflate(R.layout.item_recent_submission, null)
        
        val studentName = submission.getString("studentName") ?: "Unknown Student"
        val assignmentTitle = submission.getString("assignmentTitle") ?: "Unknown Assignment"
        val courseName = submission.getString("courseName") ?: "Unknown Course"
        val submittedAt = submission.getTimestamp("submittedAt") ?: Timestamp.now()
        val status = submission.getString("status") ?: "submitted"
        val isLate = submission.getBoolean("isLate") ?: false
        
        // Set student name
        val studentNameText = submissionView.findViewById<TextView>(R.id.student_name)
        studentNameText.text = studentName
        
        // Set assignment title
        val assignmentTitleText = submissionView.findViewById<TextView>(R.id.assignment_title)
        assignmentTitleText.text = assignmentTitle
        
        // Set course name
        val courseNameText = submissionView.findViewById<TextView>(R.id.course_name)
        courseNameText.text = courseName
        
        // Set submission time
        val submissionTimeText = submissionView.findViewById<TextView>(R.id.submission_time)
        val timeFormat = SimpleDateFormat("MMM dd, h:mm a", Locale.getDefault())
        submissionTimeText.text = timeFormat.format(submittedAt.toDate())
        
        // Set status badge with late indicator
        val statusBadge = submissionView.findViewById<TextView>(R.id.status_badge)
        if (isLate || status == "submitted_late") {
            statusBadge.text = "LATE"
            statusBadge.setTextColor(resources.getColor(android.R.color.white, theme))
            statusBadge.setBackgroundResource(R.drawable.submitted_late_badge)
        } else {
            statusBadge.text = "ON TIME"
            statusBadge.setTextColor(resources.getColor(android.R.color.white, theme))
            statusBadge.setBackgroundResource(R.drawable.submitted_badge)
        }
        
        // Set click listener to navigate to submission details
        submissionView.setOnClickListener {
            val intent = Intent(this, ViewSubmissionsActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("assignment_index", submission.getLong("assignmentIndex")?.toInt() ?: 0)
            intent.putExtra("assignment_title", assignmentTitle)
            intent.putExtra("teacher_id", submission.getString("teacherId") ?: "")
            intent.putExtra("course_id", submission.getString("courseId") ?: "")
            startActivity(intent)
        }
        
        return submissionView
    }
    
    private fun setupBottomNavigation() {
        val bottomNav = findViewById<LinearLayout>(R.id.bottom_nav)
        
        // Dashboard button (already on dashboard, so no action needed)
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            // Already on dashboard, do nothing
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
            startActivity(intent)
        }
        
        // Notifications button
        val notificationsBtn = bottomNav.getChildAt(3) as LinearLayout
        notificationsBtn.setOnClickListener {
            val intent = Intent(this, TeacherNotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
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
