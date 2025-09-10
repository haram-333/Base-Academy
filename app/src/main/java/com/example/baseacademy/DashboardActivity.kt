package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class DashboardActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)
        
        // Set up click listeners for navigation
        setupClickListeners()
    }
    
    override fun onBackPressed() {
        // Navigate to RoleSelectionActivity and clear entire back stack
        val intent = Intent(this, RoleSelectionActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    private fun setupClickListeners() {
        // Set up "My Courses" section click listener
        val myCoursesSection = findViewById<LinearLayout>(R.id.my_courses_section)
        myCoursesSection.setOnClickListener {
            val intent = Intent(this, CoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Set up "View All Courses" button click listener
        val viewAllCoursesBtn = findViewById<LinearLayout>(R.id.view_all_courses_btn)
        viewAllCoursesBtn.setOnClickListener {
            val intent = Intent(this, CoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Set up course cards click listeners
        setupCourseCards()
        
        // Set up assignment cards click listeners
        setupAssignmentCards()
        
        // Set up bottom navigation click listeners
        setupBottomNavigation()
    }
    
    private fun setupCourseCards() {
        // Set up course card 1 click listener
        val courseCard1 = findViewById<FrameLayout>(R.id.course_card_1)
        courseCard1.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", "Introduction to Programming")
            intent.putExtra("course_description", "Learn the fundamentals of programming")
            startActivity(intent)
        }
        
        // Set up course card 2 click listener
        val courseCard2 = findViewById<FrameLayout>(R.id.course_card_2)
        courseCard2.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", "Data Structures & Algorithms")
            intent.putExtra("course_description", "Master data structures and algorithms")
            startActivity(intent)
        }
        
        // Set up course card 3 click listener
        val courseCard3 = findViewById<FrameLayout>(R.id.course_card_3)
        courseCard3.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", "Web Development")
            intent.putExtra("course_description", "Build modern web applications")
            startActivity(intent)
        }
    }
    
    private fun setupAssignmentCards() {
        // Set up assignment card 1 click listener
        val assignmentCard1 = findViewById<LinearLayout>(R.id.assignment_card_1)
        assignmentCard1.setOnClickListener {
            val intent = Intent(this, AssignmentSubmissionActivity::class.java)
            intent.putExtra("assignment_title", "Programming Assignment 1")
            intent.putExtra("assignment_due_date", "May 15, 2024")
            startActivity(intent)
        }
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
            val intent = Intent(this, NotificationsActivity::class.java)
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
}
