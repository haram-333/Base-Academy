package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AdminLoginActivity : AppCompatActivity() {
    
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var btnTogglePassword: ImageView
    private lateinit var adminRepository: AdminRepository
    private var isPasswordVisible = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_login)
        
        adminRepository = AdminRepository(this)
        initializeViews()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        etEmail = findViewById(R.id.adminId)
        etPassword = findViewById(R.id.adminPassword)
        btnLogin = findViewById(R.id.loginButton)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
    }
    
    private fun setupClickListeners() {
        btnLogin.setOnClickListener {
            performLogin()
        }
        
        btnTogglePassword.setOnClickListener {
            togglePasswordVisibility()
        }
    }
    
    private fun togglePasswordVisibility() {
        if (isPasswordVisible) {
            // Hide password
            etPassword.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            btnTogglePassword.setImageResource(R.drawable.ic_eye_off)
            isPasswordVisible = false
        } else {
            // Show password
            etPassword.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            btnTogglePassword.setImageResource(R.drawable.ic_eye)
            isPasswordVisible = true
        }
        
        // Move cursor to end of text
        etPassword.setSelection(etPassword.text.length)
    }
    
    private fun performLogin() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Check if it's a student email trying to login as admin
        if (email.matches(Regex("bas\\d{3}@ba\\.edu\\.pk"))) {
            etEmail.error = "This email is for students. Please go to Student Login."
            etEmail.requestFocus()
            return
        }
        
        // Check if it's a teacher email trying to login as admin
        if (email.matches(Regex("bat\\d{3}@ba\\.edu\\.pk"))) {
            etEmail.error = "This email is for teachers. Please go to Teacher Login."
            etEmail.requestFocus()
            return
        }
        
        // Show loading overlay
        val loadingOverlay = findViewById<LinearLayout>(R.id.loading_overlay)
        loadingOverlay.visibility = android.view.View.VISIBLE
        
        // Disable button
        btnLogin.isEnabled = false
        btnLogin.text = "Logging in..."
        
        // Login with new admin system
        android.util.Log.d("AdminLogin", "Attempting login with email: $email")
        adminRepository.loginAdmin(email, password) { admin ->
            // Hide loading overlay
            loadingOverlay.visibility = android.view.View.GONE
            
            if (admin != null) {
                // Save session data
                val sessionManager = SessionManager(this)
                sessionManager.saveSession("admin", admin.id, admin.name, admin.email)
                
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
                // Login failed - let's debug this
                android.util.Log.d("AdminLogin", "Login failed for email: $email")
                Toast.makeText(this, "Login failed: Invalid email or password", Toast.LENGTH_LONG).show()
                
                // Reset button
                btnLogin.isEnabled = true
                btnLogin.text = "Login"
            }
        }
    }
}
