package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class TeacherLoginActivity : AppCompatActivity() {
    
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var loginButton: Button
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_login)
        
        initializeViews()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        loginButton = findViewById(R.id.btnLogin)
    }
    
    private fun setupClickListeners() {
        loginButton.setOnClickListener {
            // For testing purposes, allow access without filling details
            // In a real app, you would validate credentials here
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
