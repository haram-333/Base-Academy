package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class StudentTeacherLoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_teacher_login)
        
        // Set up teacher login button click listener
        val teacherLoginButton = findViewById<Button>(R.id.btnTeacherLogin)
        teacherLoginButton.setOnClickListener {
            // Navigate to teacher login page
            val intent = Intent(this, TeacherLoginActivity::class.java)
            startActivity(intent)
        }
        
        // Set up student login button click listener
        val studentLoginButton = findViewById<Button>(R.id.btnStudentLogin)
        studentLoginButton.setOnClickListener {
            // Navigate to student login page
            val intent = Intent(this, StudentLoginActivity::class.java)
            startActivity(intent)
        }
    }
}
