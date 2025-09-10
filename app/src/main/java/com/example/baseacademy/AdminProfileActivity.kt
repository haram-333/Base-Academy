package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class AdminProfileActivity : AppCompatActivity() {
    
    private lateinit var profileName: TextView
    private lateinit var profileRole: TextView
    private lateinit var profileJoinDate: TextView
    private lateinit var profileEmail: TextView
    private lateinit var logoutButton: Button
    private lateinit var adminRepository: AdminRepository
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_profile)
        
        adminRepository = AdminRepository(this)
        initializeViews()
        setupClickListeners()
        setupBottomNavigation()
        loadAdminData()
    }
    
    private fun initializeViews() {
        profileName = findViewById(R.id.profileName)
        profileRole = findViewById(R.id.profileRole)
        profileJoinDate = findViewById(R.id.profileJoinDate)
        profileEmail = findViewById(R.id.profileEmail)
        logoutButton = findViewById(R.id.logoutButton)
    }
    
    private fun setupClickListeners() {
        logoutButton.setOnClickListener {
            // Clear session data
            val sessionManager = SessionManager(this)
            sessionManager.clearSession()
            
            // Navigate back to role selection and clear entire back stack
            val intent = Intent(this, RoleSelectionActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
    
    private fun loadAdminData() {
        // Get the current admin's email from SharedPreferences (stored during login)
        val prefs = getSharedPreferences("auth_prefs", MODE_PRIVATE)
        val currentAdminEmail = prefs.getString("current_admin_email", null)
        
        if (currentAdminEmail != null) {
            adminRepository.getAdminByEmail(currentAdminEmail) { admin ->
                if (admin != null) {
                    // Set dynamic data
                    profileName.text = admin.name
                    profileRole.text = "Administrator"
                    profileEmail.text = admin.email
                    
                    // Format join date
                    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    profileJoinDate.text = "Joined: ${dateFormat.format(Date(admin.createdAt))}"
                } else {
                    // Fallback if admin not found
                    showFallbackData()
                }
            }
        } else {
            // Fallback if no current admin email
            showFallbackData()
        }
    }
    
    private fun showFallbackData() {
        profileName.text = "Admin User"
        profileRole.text = "Administrator"
        profileEmail.text = "admin@example.com"
        profileJoinDate.text = "Joined: ${SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())}"
    }
    
    private fun setupBottomNavigation() {
        val navDashboard = findViewById<LinearLayout>(R.id.nav_dashboard)
        val navDiscussions = findViewById<LinearLayout>(R.id.nav_discussions)
        val navProfile = findViewById<LinearLayout>(R.id.nav_profile)
        
        navDashboard.setOnClickListener {
            val intent = Intent(this, AdminDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navDiscussions.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navProfile.setOnClickListener {
            // Already on profile page, do nothing
        }
    }
}
