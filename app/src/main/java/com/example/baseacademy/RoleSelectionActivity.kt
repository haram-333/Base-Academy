package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class RoleSelectionActivity : AppCompatActivity() {
    
    private lateinit var adminRepository: AdminRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_role_selection)
        
        adminRepository = AdminRepository(this)
        setupClickListeners()
    }
    
    private fun setupClickListeners() {
        // Admin button
        val adminBtn = findViewById<LinearLayout>(R.id.admin_btn)
        adminBtn.setOnClickListener {
            checkAdminAndNavigate()
        }
        
        // Student button
        val studentBtn = findViewById<LinearLayout>(R.id.student_btn)
        studentBtn.setOnClickListener {
            val intent = Intent(this, StudentLoginActivity::class.java)
            startActivity(intent)
        }
        
        // Teacher button
        val teacherBtn = findViewById<LinearLayout>(R.id.teacher_btn)
        teacherBtn.setOnClickListener {
            val intent = Intent(this, TeacherLoginActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun checkAdminAndNavigate() {
        // Show loading overlay
        val loadingOverlay = findViewById<LinearLayout>(R.id.loading_overlay)
        loadingOverlay.visibility = android.view.View.VISIBLE
        
        adminRepository.hasAnyAdmin { hasAdmin ->
            // Hide loading overlay
            loadingOverlay.visibility = android.view.View.GONE
            
            if (hasAdmin) {
                // Admin exists, go to login
                val intent = Intent(this, AdminLoginActivity::class.java)
                startActivity(intent)
            } else {
                // No admin exists, go to setup
                val intent = Intent(this, SetupActivity::class.java)
                startActivity(intent)
            }
        }
    }
}
