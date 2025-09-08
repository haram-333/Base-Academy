package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class CoursesActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_courses)
        
        // Set up course cards click listeners
        setupCourseCards()
        
        // Set up bottom navigation click listeners
        setupBottomNavigation()
    }
    
    private fun setupCourseCards() {
        // Set up course card 1 click listener
        val courseCard1 = findViewById<LinearLayout>(R.id.course_card_1)
        courseCard1.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", "Introduction to Programming")
            intent.putExtra("course_description", "Learn the fundamentals of programming")
            startActivity(intent)
        }
        
        // Set up course card 2 click listener
        val courseCard2 = findViewById<LinearLayout>(R.id.course_card_2)
        courseCard2.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", "Data Structures & Algorithms")
            intent.putExtra("course_description", "Master data structures and algorithms")
            startActivity(intent)
        }
        
        // Set up course card 3 click listener
        val courseCard3 = findViewById<LinearLayout>(R.id.course_card_3)
        courseCard3.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", "Web Development")
            intent.putExtra("course_description", "Build modern web applications")
            startActivity(intent)
        }
        
        // Set up course card 4 click listener
        val courseCard4 = findViewById<LinearLayout>(R.id.course_card_4)
        courseCard4.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", "Database Management")
            intent.putExtra("course_description", "Learn database design and management")
            startActivity(intent)
        }
        
        // Set up course card 5 click listener
        val courseCard5 = findViewById<LinearLayout>(R.id.course_card_5)
        courseCard5.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", "Mobile App Development")
            intent.putExtra("course_description", "Create mobile applications for Android and iOS")
            startActivity(intent)
        }
        
        // Set up enroll button click listener
        val enrollButton = findViewById<Button>(R.id.enroll_button)
        enrollButton?.setOnClickListener {
            val intent = Intent(this, EnrollCourseActivity::class.java)
            startActivity(intent)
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
