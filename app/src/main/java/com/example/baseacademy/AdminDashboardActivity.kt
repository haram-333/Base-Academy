package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class AdminDashboardActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        // Find the manage admins card and set click listener
        val manageAdminsCard = findViewById<LinearLayout>(R.id.manage_admins_card)
        manageAdminsCard.setOnClickListener {
            val intent = Intent(this, AdminManagementActivity::class.java)
            startActivity(intent)
        }

        // Find the manage students card and set click listener
        val manageStudentsCard = findViewById<LinearLayout>(R.id.manage_students_card)
        manageStudentsCard.setOnClickListener {
            val intent = Intent(this, StudentManagementActivity::class.java)
            startActivity(intent)
        }

        // Find the manage teachers card and set click listener
        val manageTeachersCard = findViewById<LinearLayout>(R.id.manage_teachers_card)
        manageTeachersCard.setOnClickListener {
            val intent = Intent(this, TeacherManagementActivity::class.java)
            startActivity(intent)
        }
        
        // Set up bottom navigation click listeners
        setupBottomNavigation()
    }
    
    private fun setupBottomNavigation() {
        // Find bottom navigation items and set click listeners
        val bottomNav = findViewById<LinearLayout>(R.id.bottom_nav)
        
        // Dashboard button (already on dashboard, so no action needed)
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            // Already on dashboard, do nothing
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
