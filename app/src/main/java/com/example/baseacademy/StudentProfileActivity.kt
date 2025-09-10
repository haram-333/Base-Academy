package com.example.baseacademy

import android.content.Intent
import com.google.firebase.firestore.FirebaseFirestore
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
        
        setupClickListeners()
        setupBottomNavigation()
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
            val intent = Intent(this, NotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        // Profile button (current activity - do nothing)
        val profileBtn = bottomNav.getChildAt(4) as LinearLayout
        // No action needed as we're already on profile page
    }
}
