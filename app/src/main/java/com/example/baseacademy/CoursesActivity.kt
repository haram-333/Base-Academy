package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.firestore.FirebaseFirestore

class CoursesActivity : AppCompatActivity() {
    
    private val db = FirebaseFirestore.getInstance()
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_courses)
        
        // Initialize swipe refresh
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        swipeRefreshLayout.setOnRefreshListener {
            loadEnrolledCourses()
        }
        
        // Set up bottom navigation click listeners
        setupBottomNavigation()
        
        // Load enrolled courses
        loadEnrolledCourses()
    }
    
    private fun loadEnrolledCourses() {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            showEmptyState()
            return
        }
        
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_container)
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        
        // Show loading state
        loadingContainer.visibility = View.VISIBLE
        emptyContainer.visibility = View.GONE
        coursesContainer.visibility = View.GONE
        
        // Load enrollments from Firestore
        db.collection("students").document(studentId)
            .collection("enrollments")
            .get()
            .addOnSuccessListener { snap ->
                loadingContainer.visibility = View.GONE
                
                if (snap.isEmpty) {
                    showEmptyState()
                } else {
                    showCourses(snap.documents)
                }
            }
            .addOnFailureListener {
                loadingContainer.visibility = View.GONE
                showEmptyState()
            }
    }
    
    private fun showEmptyState() {
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_container)
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        
        emptyContainer.visibility = View.VISIBLE
        coursesContainer.visibility = View.GONE
        
        // Set up enroll button for empty state
        setupEnrollButton()
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun showCourses(enrollments: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_container)
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        
        emptyContainer.visibility = View.GONE
        coursesContainer.visibility = View.VISIBLE
        
        // Clear existing courses
        coursesContainer.removeAllViews()
        
        // Add each enrolled course
        enrollments.forEach { enrollment ->
            val courseName = enrollment.getString("courseName") ?: ""
            val courseCode = enrollment.getString("courseCode") ?: ""
            val instructor = enrollment.getString("instructor") ?: ""
            val semester = enrollment.getString("semester") ?: ""
            val courseId = enrollment.getString("courseId") ?: ""
            val teacherId = enrollment.getString("teacherId") ?: ""
            
            val courseCard = createCourseCard(courseName, courseCode, instructor, semester, courseId, teacherId)
            
            // Set layout parameters to ensure proper spacing
            val layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            layoutParams.setMargins(0, 0, 0, (16 * resources.displayMetrics.density).toInt())
            courseCard.layoutParams = layoutParams
            
            coursesContainer.addView(courseCard)
        }
        
        // Set up enroll button for courses state
        setupEnrollButton()
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun createCourseCard(courseName: String, courseCode: String, instructor: String, semester: String, courseId: String, teacherId: String): View {
        val inflater = LayoutInflater.from(this)
        val courseCard = inflater.inflate(R.layout.course_card_item, null) as LinearLayout
        
        // Get course color for the icon
        val courseColor = CourseColorUtils.getCourseColor(courseName)
        
        // Set course details
        val courseImageView = courseCard.findViewById<ImageView>(R.id.course_image)
        val nameView = courseCard.findViewById<TextView>(R.id.course_name)
        val instructorView = courseCard.findViewById<TextView>(R.id.course_instructor)
        val codeView = courseCard.findViewById<TextView>(R.id.course_code)
        val semesterView = courseCard.findViewById<TextView>(R.id.course_semester)
        val unenrollButton = courseCard.findViewById<Button>(R.id.unenroll_button)
        
        // Set overlay color using the same logic as dashboard
        val overlayView = courseCard.findViewById<View>(R.id.overlay_view)
        if (overlayView != null) {
            overlayView.setBackgroundColor(CourseColorUtils.getMediumColor(courseColor))
        }
        
        nameView.text = courseName
        nameView.setTextColor(resources.getColor(android.R.color.black, theme)) // Keep course names black
        instructorView.text = instructor
        codeView.text = courseCode
        semesterView.text = semester
        
        
        // Set unenroll button click listener
        unenrollButton.setOnClickListener {
            showUnenrollDialog(courseName, courseCode, instructor, semester)
        }
        
        // Set click listener for course card (excluding unenroll button)
        courseCard.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("course_code", courseCode)
            intent.putExtra("instructor", instructor)
            intent.putExtra("semester", semester)
            intent.putExtra("courseId", courseId)
            intent.putExtra("teacherId", teacherId)
            
            // Log what we're passing
            android.util.Log.d("CoursesActivity", "Navigating to course: $courseName")
            android.util.Log.d("CoursesActivity", "CourseId: $courseId, TeacherId: $teacherId")
            
            startActivity(intent)
        }
        
        return courseCard
    }
    
    private fun showUnenrollDialog(courseName: String, courseCode: String, instructor: String, semester: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Unenroll from Course")
            .setMessage("Are you sure you want to unenroll from \"$courseName\"?")
            .setPositiveButton("Yes, Unenroll") { _, _ ->
                unenrollFromCourse(courseName, courseCode, instructor, semester)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun unenrollFromCourse(courseName: String, courseCode: String, instructor: String, semester: String) {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            android.widget.Toast.makeText(this, "Session expired. Please login again.", android.widget.Toast.LENGTH_LONG).show()
            return
        }
        
        // Find and delete the enrollment document
        db.collection("students").document(studentId)
            .collection("enrollments")
            .whereEqualTo("courseName", courseName)
            .whereEqualTo("courseCode", courseCode)
            .whereEqualTo("instructor", instructor)
            .whereEqualTo("semester", semester)
            .get()
            .addOnSuccessListener { snap ->
                if (!snap.isEmpty) {
                    val enrollmentDoc = snap.documents[0]
                    enrollmentDoc.reference.delete()
                        .addOnSuccessListener {
                            // Decrement teacher's course student count
                            decrementTeacherCourseCount(courseCode, courseName, instructor)
                            
                            android.widget.Toast.makeText(this, "Successfully unenrolled from $courseName", android.widget.Toast.LENGTH_LONG).show()
                            
                            // Refresh the courses list
                            loadEnrolledCourses()
                            
                            // Notify dashboard to refresh (if it's in the back stack)
                            setResult(RESULT_OK)
                        }
                        .addOnFailureListener { e ->
                            android.widget.Toast.makeText(this, "Failed to unenroll: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                } else {
                    android.widget.Toast.makeText(this, "Enrollment not found", android.widget.Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { e ->
                android.widget.Toast.makeText(this, "Failed to unenroll: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            }
    }
    
    private fun decrementTeacherCourseCount(courseCode: String, courseName: String, instructor: String) {
        val session = SessionManager(this)
        val studentId = session.getUserId()
        val studentName = session.getUserName()
        
        // Find the teacher and decrement their course student count
        db.collection("teachers")
            .whereEqualTo("name", instructor)
            .get()
            .addOnSuccessListener { teacherSnap ->
                if (!teacherSnap.isEmpty) {
                    val teacherDoc = teacherSnap.documents[0]
                    val teacherId = teacherDoc.id
                    
                    db.collection("teachers").document(teacherId)
                        .collection("courses")
                        .whereEqualTo("code", courseCode)
                        .whereEqualTo("title", courseName)
                        .get()
                        .addOnSuccessListener { courseSnap ->
                            if (!courseSnap.isEmpty) {
                                val courseDoc = courseSnap.documents[0]
                                val courseRef = courseDoc.reference
                                
                                // Remove student from enrolledStudents collection
                                val enrolledStudentRef = courseRef.collection("enrolledStudents").document(studentId ?: "")
                                enrolledStudentRef.delete()
                                    .addOnSuccessListener {
                                        // Count actual enrolled students and update studentsCount
                                        courseRef.collection("enrolledStudents").get()
                                            .addOnSuccessListener { enrolledSnap ->
                                                val actualCount = enrolledSnap.size()
                                                courseRef.update("studentsCount", actualCount)
                                            }
                                            .addOnFailureListener { e ->
                                                // If counting fails, set to 0 as fallback
                                                courseRef.update("studentsCount", 0)
                                            }
                                    }
                                    .addOnFailureListener { e ->
                                        // If deletion fails, still try to count
                                        courseRef.collection("enrolledStudents").get()
                                            .addOnSuccessListener { enrolledSnap ->
                                                val actualCount = enrolledSnap.size()
                                                courseRef.update("studentsCount", actualCount)
                                            }
                                    }
                            }
                        }
                }
        }
    }
    
    private fun setupBottomNavigation() {
        // Find bottom navigation items and set click listeners
        val bottomNav = findViewById<LinearLayout>(R.id.bottomNav)
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Courses button (already on courses page, so no action needed)
        val coursesBtn = bottomNav.getChildAt(1) as LinearLayout
        coursesBtn.setOnClickListener {
            // Already on courses page, do nothing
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
    
    private fun setupEnrollButton() {
        val enrollButton = findViewById<Button>(R.id.enroll_button)
        enrollButton?.setOnClickListener {
            val intent = Intent(this, EnrollCourseActivity::class.java)
            startActivityForResult(intent, ENROLL_REQUEST_CODE)
        }
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == ENROLL_REQUEST_CODE && resultCode == RESULT_OK) {
            // Refresh the courses list after successful enrollment
            loadEnrolledCourses()
        }
    }
    
    companion object {
        private const val ENROLL_REQUEST_CODE = 1001
    }
}
