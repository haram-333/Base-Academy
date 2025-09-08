package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AddStudentActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)
        
        // Get user type from intent (student or teacher)
        val userType = intent.getStringExtra("user_type") ?: "student"
        
        // Update title based on user type
        val headerTitle = findViewById<TextView>(R.id.header_title)
        val addButton = findViewById<Button>(R.id.btn_add_student)
        
        if (userType == "teacher") {
            headerTitle.text = "Add Teacher"
            addButton.text = "Add Teacher"
        } else {
            headerTitle.text = "Add Student"
            addButton.text = "Add Student"
        }
        
        // Set up add button click listener
        addButton.setOnClickListener {
            // TODO: Implement add student/teacher functionality
            // Get form data and save to database
            finish() // Close activity for now
        }
        
        // Set up bottom navigation
        setupBottomNavigation()
    }
    
    private fun setupBottomNavigation() {
        val navDashboard = findViewById<LinearLayout>(R.id.nav_dashboard)
        val navDiscussions = findViewById<LinearLayout>(R.id.nav_discussions)
        val navProfile = findViewById<LinearLayout>(R.id.nav_profile)
        
        navDashboard.setOnClickListener {
            val intent = Intent(this, AdminDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navDiscussions.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navProfile.setOnClickListener {
            val intent = Intent(this, AdminProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }
}
