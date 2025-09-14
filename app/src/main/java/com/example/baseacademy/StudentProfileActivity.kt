package com.example.baseacademy

import android.content.Intent
import com.google.firebase.firestore.FirebaseFirestore
import android.widget.TextView
import android.widget.ProgressBar
import java.text.SimpleDateFormat
import com.google.firebase.Timestamp
import java.util.Date
import java.util.Locale
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class StudentProfileActivity : AppCompatActivity() {
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_profile)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        loadStudentProfile()
        loadCoursesEnrolledCount()
        loadPendingAssignmentsCount()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    override fun onResume() {
        super.onResume()
        // Refresh courses count when returning to profile (e.g., after enrolling/unenrolling)
        loadCoursesEnrolledCount()
        loadPendingAssignmentsCount()
    }
    
    private fun setupClickListeners() {
        val logoutButton = findViewById<Button>(R.id.btn_logout)
        logoutButton.setOnClickListener {
            // Clear session data
            val sessionManager = SessionManager(this)
            sessionManager.clearSession()
            
            // Navigate back to role selection page and clear entire back stack
            val intent = Intent(this, RoleSelectionActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
        
        // Pending assignments card click listener
        val pendingAssignmentsCard = findViewById<LinearLayout>(R.id.pending_assignments_card)
        pendingAssignmentsCard.setOnClickListener {
            val intent = Intent(this, PendingAssignmentsActivity::class.java)
            startActivity(intent)
        }

    }

    
    private fun setupBottomNavigation() {
        val bottomNav = findViewById<LinearLayout>(R.id.footerNav)
        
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
            startActivity(intent)
        }
        
        // Notifications button
        val notificationsBtn = bottomNav.getChildAt(3) as LinearLayout
        notificationsBtn.setOnClickListener {
            val intent = Intent(this, StudentNotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        // Profile button (current activity - do nothing)
        val profileBtn = bottomNav.getChildAt(4) as LinearLayout
        // No action needed as we're already on profile page
    }

    private fun loadStudentProfile() {
        val nameView = findViewById<TextView>(R.id.tvName)
        val studentIdView = findViewById<TextView>(R.id.tvStudentId)
        val joinedView = findViewById<TextView>(R.id.tvJoined)
        val loading = findViewById<ProgressBar>(R.id.loading)
        val errorText = findViewById<TextView>(R.id.errorText)

        loading.visibility = android.view.View.VISIBLE
        errorText.visibility = android.view.View.GONE

        val session = SessionManager(this)
        val studentId = session.getUserId()

        if (studentId.isNullOrBlank()) {
            loading.visibility = android.view.View.GONE
            errorText.visibility = android.view.View.VISIBLE
            errorText.text = "Missing session. Please login again."
            return
        }

        // Set student ID from session immediately
        studentIdView.text = studentId

        db.collection("students").document(studentId).get()
            .addOnSuccessListener { doc ->
                loading.visibility = android.view.View.GONE
                if (doc != null && doc.exists()) {
                    val name = doc.getString("name") ?: session.getUserName() ?: "Student"
                    val createdAtAny = doc.get("createdAt")
                    val createdAtMs: Long? = when (createdAtAny) {
                        is Number -> createdAtAny.toLong()
                        is Timestamp -> createdAtAny.toDate().time
                        is String -> createdAtAny.toLongOrNull()
                        else -> null
                    }
                    val year = SimpleDateFormat("yyyy", Locale.getDefault()).format(Date(createdAtMs ?: System.currentTimeMillis()))
                    nameView.text = name
                    joinedView.text = "Joined $year"
                } else {
                    errorText.visibility = android.view.View.VISIBLE
                    errorText.text = "Profile not found."
                }
            }
            .addOnFailureListener { e ->
                loading.visibility = android.view.View.GONE
                errorText.visibility = android.view.View.VISIBLE
                errorText.text = e.message ?: "Failed to load profile"
            }
    }

    private fun loadCoursesEnrolledCount() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        val countView = findViewById<TextView>(R.id.tvCoursesEnrolledCount)
        val loadingView = findViewById<ProgressBar>(R.id.loading_courses_count)

        if (studentId.isNullOrBlank()) {
            countView.text = "0"
            loadingView.visibility = android.view.View.GONE
            return
        }

        // Show loading state
        loadingView.visibility = android.view.View.VISIBLE
        countView.text = "0"

        // Load enrollments count from Firestore
        db.collection("students").document(studentId)
            .collection("enrollments")
            .get()
            .addOnSuccessListener { snap ->
                loadingView.visibility = android.view.View.GONE
                val count = snap.size()
                countView.text = count.toString()
            }
            .addOnFailureListener {
                loadingView.visibility = android.view.View.GONE
                countView.text = "0"
            }
    }

    private fun loadPendingAssignmentsCount() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        val countView = findViewById<TextView>(R.id.tvPendingAssignmentsCount)
        val loadingView = findViewById<ProgressBar>(R.id.loading_assignments_count)

        if (studentId.isNullOrBlank()) {
            countView.text = "0"
            loadingView.visibility = android.view.View.GONE
            return
        }

        // Show loading state
        loadingView.visibility = android.view.View.VISIBLE
        countView.text = "0"

        // Load pending assignments count from Firestore
        // First get all enrolled courses, then get assignments for each course
        db.collection("students").document(studentId)
            .collection("enrollments")
            .get()
            .addOnSuccessListener { enrollmentsSnap ->
                if (enrollmentsSnap.isEmpty) {
                    loadingView.visibility = android.view.View.GONE
                    countView.text = "0"
                    return@addOnSuccessListener
                }

                var totalPendingAssignments = 0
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
                                                    var pendingForThisCourse = 0
                                                    
                                                    if (totalAssignments == 0) {
                                                        completedQueries++
                                                        if (completedQueries == totalQueries) {
                                                            loadingView.visibility = android.view.View.GONE
                                                            countView.text = totalPendingAssignments.toString()
                                                        }
                                                        return@addOnSuccessListener
                                                    }
                                                    
                                                    for (assignment in assignmentsSnap.documents) {
                                                        val assignmentIndex = assignmentsSnap.documents.indexOf(assignment)
                                                        
                                                        // Check if this assignment has been submitted by the current student
                                                        db.collection("assignmentSubmissions")
                                                            .whereEqualTo("studentId", studentId)
                                                            .whereEqualTo("teacherId", teacherId)
                                                            .whereEqualTo("courseId", courseId)
                                                            .whereEqualTo("assignmentIndex", assignmentIndex)
                                                            .get()
                                                            .addOnSuccessListener { submissionSnap ->
                                                                assignmentProcessed++
                                                                
                                                                // Only count assignment if NOT submitted
                                                                if (submissionSnap.isEmpty) {
                                                                    pendingForThisCourse++
                                                                }
                                                                
                                                                // Check if all assignments for this course are processed
                                                                if (assignmentProcessed == totalAssignments) {
                                                                    totalPendingAssignments += pendingForThisCourse
                                                                    completedQueries++
                                                                    if (completedQueries == totalQueries) {
                                                                        loadingView.visibility = android.view.View.GONE
                                                                        countView.text = totalPendingAssignments.toString()
                                                                    }
                                                                }
                                                            }
                                                            .addOnFailureListener {
                                                                assignmentProcessed++
                                                                // On failure, assume not submitted and count as pending
                                                                pendingForThisCourse++
                                                                
                                                                if (assignmentProcessed == totalAssignments) {
                                                                    totalPendingAssignments += pendingForThisCourse
                                                                    completedQueries++
                                                                    if (completedQueries == totalQueries) {
                                                                        loadingView.visibility = android.view.View.GONE
                                                                        countView.text = totalPendingAssignments.toString()
                                                                    }
                                                                }
                                                            }
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    completedQueries++
                                                    if (completedQueries == totalQueries) {
                                                        loadingView.visibility = android.view.View.GONE
                                                        countView.text = totalPendingAssignments.toString()
                                                    }
                                                }
                                        } else {
                                            completedQueries++
                                            if (completedQueries == totalQueries) {
                                                loadingView.visibility = android.view.View.GONE
                                                        countView.text = totalPendingAssignments.toString()
                                            }
                                        }
                                    }
                                    .addOnFailureListener {
                                        completedQueries++
                                        if (completedQueries == totalQueries) {
                                            loadingView.visibility = android.view.View.GONE
                                                        countView.text = totalPendingAssignments.toString()
                                        }
                                    }
                            } else {
                                completedQueries++
                                if (completedQueries == totalQueries) {
                                    loadingView.visibility = android.view.View.GONE
                                                        countView.text = totalPendingAssignments.toString()
                                }
                            }
                        }
                        .addOnFailureListener {
                            completedQueries++
                            if (completedQueries == totalQueries) {
                                loadingView.visibility = android.view.View.GONE
                                                        countView.text = totalPendingAssignments.toString()
                            }
                        }
                }
            }
            .addOnFailureListener {
                loadingView.visibility = android.view.View.GONE
                countView.text = "0"
            }
    }
}
