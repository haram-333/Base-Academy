package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.baseacademy.R

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login) // your login layout

        // Make sure the button ID matches your XML!
        val btnStudentTeacher = findViewById<Button>(R.id.btnLogin)
        btnStudentTeacher.setOnClickListener {
            val intent = Intent(this, StudentTeacherLoginActivity::class.java)
            startActivity(intent)
        }
        val adminLogin = findViewById<TextView>(R.id.adminLogin)
        adminLogin.setOnClickListener {
            val intent = Intent(this, AdminLoginActivity::class.java)
            startActivity(intent)
        }

    }
}
