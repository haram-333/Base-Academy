package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class StudentManagementActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_management)
        
        // Set up click listeners for student items
        setupStudentClickListeners()
        
        // Set up add student button
        setupAddStudentButton()
        
        // Set up bottom navigation click listeners
        setupBottomNavigation()
    }
    
    private fun setupStudentClickListeners() {
        // Sample student data - in real app, this would come from a database
        val students = listOf(
            Triple("Ethan Harper", "ethan.harper@example.com", "male"),
            Triple("Olivia Davis", "olivia.davis@example.com", "female"),
            Triple("Ava Foster", "ava.foster@example.com", "male"),
            Triple("James Miller", "james.miller@example.com", "female"),
            Triple("Isabella Wilson", "isabella.wilson@example.com", "male"),
            Triple("Lucas Moore", "lucas.moore@example.com", "female")
        )
        
        // Find student items and set click listeners
        for (i in 1..6) {
            val studentItemId = resources.getIdentifier("student_item_$i", "id", packageName)
            if (studentItemId != 0) {
                val studentItem = findViewById<LinearLayout>(studentItemId)
                if (studentItem != null) {
                    val student = students[i - 1]
                    studentItem.setOnClickListener {
                        openProfile(student.first, student.second, "student", "STU-${10000 + i}")
                    }
                }
            }
        }
    }
    
    private fun setupAddStudentButton() {
        val addStudentButton = findViewById<Button>(R.id.add_student_button)
        addStudentButton.setOnClickListener {
            val intent = Intent(this, AddStudentActivity::class.java)
            intent.putExtra("user_type", "student")
            startActivity(intent)
        }
    }
    
    private fun openProfile(name: String, email: String, type: String, id: String) {
        val intent = Intent(this, ProfileActivity::class.java)
        intent.putExtra("user_name", name)
        intent.putExtra("user_email", email)
        intent.putExtra("user_type", type)
        intent.putExtra("user_id", id)
        startActivity(intent)
    }
    
    private fun setupBottomNavigation() {
        // Find bottom navigation items and set click listeners
        val bottomNavContainer = findViewById<LinearLayout>(R.id.bottom_navigation_container)
        val bottomNav = bottomNavContainer.getChildAt(0) as LinearLayout
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, AdminDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Discussions button
        val discussionsBtn = bottomNav.getChildAt(1) as LinearLayout
        discussionsBtn.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            startActivity(intent)
        }
        
        // Profile button
        val profileBtn = bottomNav.getChildAt(2) as LinearLayout
        profileBtn.setOnClickListener {
            val intent = Intent(this, AdminProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }
}
