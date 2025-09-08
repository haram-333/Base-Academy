package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddAdminActivity : AppCompatActivity() {
    
    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnAddAdmin: Button
    private lateinit var adminRepository: AdminRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_admin)
        
        adminRepository = AdminRepository(this)
        initializeViews()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        etName = findViewById(R.id.et_name)
        etEmail = findViewById(R.id.et_email)
        etPassword = findViewById(R.id.et_password)
        btnAddAdmin = findViewById(R.id.btn_add_admin)
    }
    
    private fun setupClickListeners() {
        btnAddAdmin.setOnClickListener {
            addAdmin()
        }
    }
    
    private fun addAdmin() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString().trim()
        
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill in all fields", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (password.length < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Please enter a valid email address", Toast.LENGTH_SHORT).show()
            return
        }
        
        btnAddAdmin.isEnabled = false
        btnAddAdmin.text = "Adding Admin..."
        
        val newAdmin = Admin(
            id = adminRepository.generateAdminId(),
            name = name,
            email = email,
            password = password
        )
        
        val success = adminRepository.addAdmin(newAdmin)
        
        if (success) {
            Toast.makeText(this, "Admin added successfully!", Toast.LENGTH_SHORT).show()
            
            // If this is the first admin ever, set session and go to dashboard
            val allAdmins = adminRepository.getAllAdmins()
            if (allAdmins.size == 1) {
                getSharedPreferences("auth_prefs", MODE_PRIVATE)
                    .edit()
                    .putString("current_admin_email", newAdmin.email)
                    .apply()
                val intent = Intent(this, AdminDashboardActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                // Go back to admin management for subsequent admins
                val intent = Intent(this, AdminManagementActivity::class.java)
                startActivity(intent)
                finish()
            }
        } else {
            Toast.makeText(this, "Error: Admin with this email already exists", Toast.LENGTH_LONG).show()
            btnAddAdmin.isEnabled = true
            btnAddAdmin.text = "Add Admin"
        }
    }
}
