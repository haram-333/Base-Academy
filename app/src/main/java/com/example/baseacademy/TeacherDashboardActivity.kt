package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView

class TeacherDashboardActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_dashboard)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        setupClickListeners()
        setupBottomNavigation()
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
        
        // Set up course cards click listeners
        setupCourseCards()
    }
    
    private fun setupCourseCards() {
        // Set up course card 1 click listener
        val courseCard1 = findViewById<CardView>(R.id.course_card_1)
        courseCard1.setOnClickListener {
            val intent = Intent(this, TeacherCoursesActivity::class.java)
            intent.putExtra("course_name", "Introduction to Programming")
            intent.putExtra("course_description", "Learn the fundamentals of programming")
            startActivity(intent)
        }
        
        // Set up course card 2 click listener
        val courseCard2 = findViewById<CardView>(R.id.course_card_2)
        courseCard2.setOnClickListener {
            val intent = Intent(this, TeacherCoursesActivity::class.java)
            intent.putExtra("course_name", "Data Structures & Algorithms")
            intent.putExtra("course_description", "Master data structures and algorithms")
            startActivity(intent)
        }
        
        // Set up course card 3 click listener
        val courseCard3 = findViewById<CardView>(R.id.course_card_3)
        courseCard3.setOnClickListener {
            val intent = Intent(this, TeacherCoursesActivity::class.java)
            intent.putExtra("course_name", "Web Development")
            intent.putExtra("course_description", "Build modern web applications")
            startActivity(intent)
        }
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
