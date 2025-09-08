package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ProfileActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)
        
        // Get data from intent
        val userName = intent.getStringExtra("user_name") ?: "Unknown User"
        val userEmail = intent.getStringExtra("user_email") ?: "unknown@example.com"
        val userType = intent.getStringExtra("user_type") ?: "student"
        val userId = intent.getStringExtra("user_id") ?: "ID-00000"
        
        // Update UI with user data
        updateProfileData(userName, userEmail, userType, userId)
        
        // Set up bottom navigation
        setupBottomNavigation()
    }
    
    private fun updateProfileData(name: String, email: String, type: String, id: String) {
        // Update profile picture based on gender (assuming name contains gender info)
        val profileImage = findViewById<ImageView>(R.id.profile_image)
        val isMale = name.contains("Dr.", ignoreCase = true) || 
                    name.contains("Michael", ignoreCase = true) || 
                    name.contains("Robert", ignoreCase = true) || 
                    name.contains("James", ignoreCase = true) ||
                    name.contains("Ethan", ignoreCase = true) ||
                    name.contains("Ava", ignoreCase = true) ||
                    name.contains("Isabella", ignoreCase = true) ||
                    name.contains("Lucas", ignoreCase = true)
        
        profileImage.setImageResource(if (isMale) R.drawable.ic_male_profile else R.drawable.ic_female_profile)
        
        // Update form fields
        findViewById<EditText>(R.id.full_name_input).setText(name)
        findViewById<EditText>(R.id.email_input).setText(email)
        findViewById<EditText>(R.id.id_input).setText(id)
        
        // Update header title based on user type
        val headerTitle = findViewById<TextView>(R.id.header_title)
        headerTitle.text = if (type == "teacher") "Edit Teacher" else "Edit Student"
        
        // Update labels and placeholders based on user type
        val idLabel = findViewById<TextView>(R.id.id_label)
        val idInput = findViewById<EditText>(R.id.id_input)
        val dateLabel = findViewById<TextView>(R.id.date_label)
        val dateInput = findViewById<EditText>(R.id.date_input)
        
        if (type == "teacher") {
            idLabel.text = "Teacher ID"
            idInput.hint = "Enter teacher ID"
            dateLabel.text = "Hiring Date"
            dateInput.hint = "Select hiring date"
        } else {
            idLabel.text = "Student ID"
            idInput.hint = "Enter student ID"
            dateLabel.text = "Enrollment Date"
            dateInput.hint = "Select enrollment date"
        }
        
        // Update button text based on user type
        val deleteButton = findViewById<android.widget.Button>(R.id.delete_button)
        deleteButton.text = if (type == "teacher") "Delete Teacher" else "Delete Student"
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