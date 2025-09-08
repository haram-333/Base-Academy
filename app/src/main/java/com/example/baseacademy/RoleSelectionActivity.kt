package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class RoleSelectionActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_role_selection)
        
        setupClickListeners()
    }
    
    private fun setupClickListeners() {
        // Admin button
        val adminBtn = findViewById<LinearLayout>(R.id.admin_btn)
        adminBtn.setOnClickListener {
            val intent = Intent(this, AdminLoginActivity::class.java)
            startActivity(intent)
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
}
