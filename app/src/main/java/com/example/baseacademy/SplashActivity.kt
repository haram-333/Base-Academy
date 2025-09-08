package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Wait 2 seconds then check for admin setup
        Handler(Looper.getMainLooper()).postDelayed({
            checkAdminSetup()
        }, 2000)
    }
    
    private fun checkAdminSetup() {
        // Always go to role selection first
        startActivity(Intent(this@SplashActivity, RoleSelectionActivity::class.java))
        finish()
    }
}
