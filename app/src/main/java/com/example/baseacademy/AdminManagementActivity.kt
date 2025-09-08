package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AdminManagementActivity : AppCompatActivity() {
    
    private lateinit var adminsContainer: LinearLayout
    private lateinit var btnAddAdmin: Button
    private lateinit var adminRepository: AdminRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_management)
        
        adminRepository = AdminRepository(this)
        initializeViews()
        setupClickListeners()
        loadAdmins()
    }
    
    private fun initializeViews() {
        adminsContainer = findViewById(R.id.admins_container)
        btnAddAdmin = findViewById(R.id.btn_add_admin)
    }
    
    private fun setupClickListeners() {
        btnAddAdmin.setOnClickListener {
            val intent = Intent(this, AddAdminActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun loadAdmins() {
        adminsContainer.removeAllViews()
        
        val admins = adminRepository.getAllAdmins()
        
        if (admins.isEmpty()) {
            showEmptyState()
        } else {
            admins.forEach { admin ->
                createAdminView(admin)
            }
        }
    }
    
    private fun showEmptyState() {
        val emptyView = LayoutInflater.from(this).inflate(R.layout.item_empty_state, null)
        val emptyText = emptyView.findViewById<TextView>(R.id.empty_text)
        emptyText.text = "No admins found. Add the first admin to get started."
        adminsContainer.addView(emptyView)
    }
    
    private fun createAdminView(admin: Admin) {
        val adminView = LayoutInflater.from(this).inflate(R.layout.item_admin, null)
        
        val nameText = adminView.findViewById<TextView>(R.id.admin_name)
        val emailText = adminView.findViewById<TextView>(R.id.admin_email)
        val dateText = adminView.findViewById<TextView>(R.id.admin_date)
        val deleteBtn = adminView.findViewById<Button>(R.id.btn_delete_admin)
        
        nameText.text = admin.name
        emailText.text = admin.email
        dateText.text = "Created: ${android.text.format.DateFormat.format("MMM dd, yyyy", admin.createdAt)}"
        
        deleteBtn.setOnClickListener {
            deleteAdmin(admin)
        }
        
        adminsContainer.addView(adminView)
    }
    
    private fun deleteAdmin(admin: Admin) {
        val success = adminRepository.deleteAdmin(admin.id)
        
        if (success) {
            Toast.makeText(this, "Admin deleted successfully", Toast.LENGTH_SHORT).show()
            loadAdmins() // Refresh the list

            // If no admins remain, clear session and redirect to Login
            if (!adminRepository.hasAnyAdmin()) {
                // Clear any stored admin auth/session info
                getSharedPreferences("auth_prefs", MODE_PRIVATE)
                    .edit()
                    .clear()
                    .apply()

                // Navigate to the login screen and clear back stack
                val intent = Intent(this, RoleSelectionActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        } else {
            Toast.makeText(this, "Error deleting admin", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onResume() {
        super.onResume()
        loadAdmins() // Refresh when returning from AddAdminActivity
    }
}
