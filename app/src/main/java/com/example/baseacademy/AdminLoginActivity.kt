package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AdminLoginActivity : AppCompatActivity() {
    
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var adminRepository: AdminRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_login)
        
        adminRepository = AdminRepository(this)
        initializeViews()
        setupClickListeners()
        checkAdminSetup()
    }
    
    private fun checkAdminSetup() {
        if (!adminRepository.hasAnyAdmin()) {
            // No admin exists, go to setup
            val intent = Intent(this, SetupActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
    
    private fun initializeViews() {
        etEmail = findViewById(R.id.adminId)
        etPassword = findViewById(R.id.adminPassword)
        btnLogin = findViewById(R.id.loginButton)
    }
    
    private fun setupClickListeners() {
        btnLogin.setOnClickListener {
            performLogin()
        }
    }
    
    private fun performLogin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading
        btnLogin.isEnabled = false
        btnLogin.text = "Logging in..."
        
        // Login with new admin system
        val admin = adminRepository.loginAdmin(email, password)
        
        if (admin != null) {
            // Store current admin email for profile display
            val prefs = getSharedPreferences("auth_prefs", MODE_PRIVATE)
            prefs.edit().putString("current_admin_email", admin.email).apply()
            
            // Login successful
            Toast.makeText(this, "Welcome, ${admin.name}!", Toast.LENGTH_SHORT).show()
            
            // Navigate to admin dashboard
            val intent = Intent(this, AdminDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        } else {
            // Login failed
            Toast.makeText(this, "Login failed: Invalid email or password", Toast.LENGTH_LONG).show()
            
            // Reset button
            btnLogin.isEnabled = true
            btnLogin.text = "Login"
        }
    }
}
