package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SetupActivity : AppCompatActivity() {
    
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etName: EditText
    private lateinit var btnCreateAdmin: Button
    private lateinit var adminRepository: AdminRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)
        
        adminRepository = AdminRepository(this)
        initializeViews()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        etEmail = findViewById(R.id.et_email)
        etPassword = findViewById(R.id.et_password)
        etName = findViewById(R.id.et_name)
        btnCreateAdmin = findViewById(R.id.btn_create_admin)
    }
    
    private fun setupClickListeners() {
        btnCreateAdmin.setOnClickListener {
            createAdminUser()
        }
    }
    
    private fun createAdminUser() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        val name = etName.text.toString().trim()
        
        if (email.isEmpty() || password.isEmpty() || name.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }
        
        btnCreateAdmin.isEnabled = false
        btnCreateAdmin.text = "Creating Admin..."
        
        // Create admin with new system
        val newAdmin = Admin(
            id = adminRepository.generateAdminId(),
            name = name,
            email = email,
            password = password
        )
        
        adminRepository.addAdmin(newAdmin) { success ->
            if (success) {
                Toast.makeText(this, "Admin created successfully!", Toast.LENGTH_SHORT).show()
                
                // Persist current admin session so profile shows real data immediately
                getSharedPreferences("auth_prefs", MODE_PRIVATE)
                    .edit()
                    .putString("current_admin_email", newAdmin.email)
                    .apply()

                // Navigate to admin dashboard
                val intent = Intent(this, AdminDashboardActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Error creating admin account", Toast.LENGTH_LONG).show()
                btnCreateAdmin.isEnabled = true
                btnCreateAdmin.text = "Create Admin"
            }
        }
    }
}
