package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.firestore.FirebaseFirestore

class TeacherAllCoursesActivity : AppCompatActivity() {
    
    private val db = FirebaseFirestore.getInstance()
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_all_courses)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Initialize swipe refresh
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        swipeRefreshLayout.setOnRefreshListener {
            loadTeacherCourses()
        }
        
        setupBottomNavigation()
        loadTeacherCourses()
    }
    
    override fun onBackPressed() {
        // Navigate to TeacherDashboardActivity instead of going back through stack
        val intent = Intent(this, TeacherDashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(intent)
        finish()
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
        
        loadingContainer.visibility = View.VISIBLE
        coursesContainer.visibility = View.GONE
        emptyContainer.visibility = View.GONE
    }
    
    private fun showEmptyCourses() {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_courses_container)
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_courses_container)
        
        loadingContainer.visibility = View.GONE
        coursesContainer.visibility = View.GONE
        emptyContainer.visibility = View.VISIBLE
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun showCourses(courses: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val loadingContainer = findViewById<LinearLayout>(R.id.loading_courses_container)
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        val emptyContainer = findViewById<LinearLayout>(R.id.empty_courses_container)
        
        loadingContainer.visibility = View.GONE
        coursesContainer.visibility = View.VISIBLE
        emptyContainer.visibility = View.GONE
        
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
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun createCourseCard(courseName: String, courseCode: String, studentsCount: Int): LinearLayout {
        val inflater = LayoutInflater.from(this)
        val courseCard = inflater.inflate(R.layout.course_card_item, null) as LinearLayout
        
        // Set course data
        val titleView = courseCard.findViewById<TextView>(R.id.course_name)
        val instructorView = courseCard.findViewById<TextView>(R.id.course_instructor)
        val codeView = courseCard.findViewById<TextView>(R.id.course_code)
        val semesterView = courseCard.findViewById<TextView>(R.id.course_semester)
        
        titleView.text = courseName
        instructorView.text = "$studentsCount Students"
        codeView.text = courseCode
        semesterView.text = "Current Semester"
        
        // Hide the unenroll button for teacher view
        val unenrollButton = courseCard.findViewById<Button>(R.id.unenroll_button)
        unenrollButton.visibility = View.GONE
        
        // Set click listener
        courseCard.setOnClickListener {
            val intent = Intent(this, TeacherCoursesActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("course_description", courseCode)
            startActivity(intent)
        }
        
        return courseCard
    }
    
    private fun setupBottomNavigation() {
        val bottomNav = findViewById<LinearLayout>(R.id.bottom_nav)
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, TeacherDashboardActivity::class.java)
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
            val intent = Intent(this, NotificationsActivity::class.java)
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
