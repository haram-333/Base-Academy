package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    private lateinit var sessionManager: SessionManager
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        
        sessionManager = SessionManager(this)

        // Wait 2 seconds then check for existing session or admin setup
        Handler(Looper.getMainLooper()).postDelayed({
            checkSessionOrAdminSetup()
        }, 2000)
    }
    
    private fun checkSessionOrAdminSetup() {
        // Check if user is already logged in
        if (sessionManager.isLoggedIn()) {
            val sessionData = sessionManager.getSessionData()
            if (sessionData != null) {
                // Navigate to appropriate dashboard based on user type
                when (sessionData.userType) {
                    "admin" -> {
                        val intent = Intent(this, AdminDashboardActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                        return
                    }
                    "teacher" -> {
                        val intent = Intent(this, TeacherDashboardActivity::class.java)
                        intent.putExtra("teacherId", sessionData.userId)
                        intent.putExtra("teacherName", sessionData.userName)
                        intent.putExtra("teacherEmail", sessionData.userEmail)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                        return
                    }
                    "student" -> {
                        val intent = Intent(this, DashboardActivity::class.java)
                        intent.putExtra("studentId", sessionData.userId)
                        intent.putExtra("studentName", sessionData.userName)
                        intent.putExtra("studentEmail", sessionData.userEmail)
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                        return
                    }
                }
            }
        }
        
        // No valid session, go to role selection
        startActivity(Intent(this@SplashActivity, RoleSelectionActivity::class.java))
        finish()
    }
}
