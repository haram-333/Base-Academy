package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging

class TeacherLoginActivity : AppCompatActivity() {
    
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var loginButton: Button
    private lateinit var btnTogglePassword: ImageView
    private lateinit var db: FirebaseFirestore
    private var isPasswordVisible = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_login)
        
        db = FirebaseFirestore.getInstance()
        initializeViews()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        emailInput = findViewById(R.id.emailInput)
        passwordInput = findViewById(R.id.passwordInput)
        loginButton = findViewById(R.id.btnLogin)
        btnTogglePassword = findViewById(R.id.btnTogglePassword)
    }
    
    private fun setupClickListeners() {
        loginButton.setOnClickListener {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString().trim()
            
            if (validateInput(email, password)) {
                authenticateTeacher(email, password)
            }
        }
        
        btnTogglePassword.setOnClickListener {
            togglePasswordVisibility()
        }
    }
    
    private fun togglePasswordVisibility() {
        if (isPasswordVisible) {
            // Hide password
            passwordInput.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            btnTogglePassword.setImageResource(R.drawable.ic_eye_off)
            isPasswordVisible = false
        } else {
            // Show password
            passwordInput.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            btnTogglePassword.setImageResource(R.drawable.ic_eye)
            isPasswordVisible = true
        }
        
        // Move cursor to end of text
        passwordInput.setSelection(passwordInput.text.length)
    }
    
    private fun validateInput(email: String, password: String): Boolean {
        if (email.isEmpty()) {
            emailInput.error = "Email is required"
            emailInput.requestFocus()
            return false
        }
        
        if (password.isEmpty()) {
            passwordInput.error = "Password is required"
            passwordInput.requestFocus()
            return false
        }
        
        // Check if it's a student email trying to login as teacher
        if (email.matches(Regex("bas\\d{3}@ba\\.edu\\.pk"))) {
            emailInput.error = "This email is for students. Please go to Student Login."
            emailInput.requestFocus()
            return false
        }
        
        // Validate teacher email format (bat###@ba.edu.pk)
        if (!email.matches(Regex("bat\\d{3}@ba\\.edu\\.pk"))) {
            emailInput.error = "Invalid teacher email format. Use bat###@ba.edu.pk"
            emailInput.requestFocus()
            return false
        }
        
        return true
    }
    
    private fun authenticateTeacher(email: String, password: String) {
        // Show loading overlay
        val loadingOverlay = findViewById<LinearLayout>(R.id.loading_overlay)
        loadingOverlay.visibility = android.view.View.VISIBLE
        
        loginButton.isEnabled = false
        loginButton.text = "Logging in..."
        
        // Query teachers collection for matching email
        db.collection("teachers")
            .whereEqualTo("systemEmail", email)
            .get()
            .addOnSuccessListener { documents ->
                // Hide loading overlay
                loadingOverlay.visibility = android.view.View.GONE
                
                if (documents.isEmpty) {
                    showError("Teacher not found. Please check your email or contact admin.")
                    resetLoginButton()
                    return@addOnSuccessListener
                }
                
                val teacherDoc = documents.documents[0]
                val storedPassword = teacherDoc.getString("password")
                
                if (storedPassword == password) {
                    // Save session data
                    val sessionManager = SessionManager(this)
                    sessionManager.saveSession(
                        "teacher",
                        teacherDoc.getString("teacherId") ?: "",
                        teacherDoc.getString("name") ?: "",
                        email
                    )
                    
                    // Register FCM token for push notifications
                    registerFCMToken(teacherDoc.getString("teacherId") ?: "")
                    
                    // Login successful
                    val intent = Intent(this, TeacherDashboardActivity::class.java)
                    intent.putExtra("teacherId", teacherDoc.getString("teacherId"))
                    intent.putExtra("teacherName", teacherDoc.getString("name"))
                    intent.putExtra("teacherEmail", email)
                    startActivity(intent)
                    finish()
                } else {
                    showError("Invalid password")
                    resetLoginButton()
                }
            }
            .addOnFailureListener { exception ->
                // Hide loading overlay
                loadingOverlay.visibility = android.view.View.GONE
                showError("Login failed: ${exception.message}")
                resetLoginButton()
            }
    }
    
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
    
    private fun resetLoginButton() {
        loginButton.isEnabled = true
        loginButton.text = "Login"
    }
    
    private fun registerFCMToken(teacherId: String) {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                return@addOnCompleteListener
            }
            
            // Get new FCM registration token
            val token = task.result
            
            // Save token to teacher's document
            db.collection("teachers")
                .document(teacherId)
                .update("fcmToken", token)
                .addOnSuccessListener {
                    // Token saved successfully
                }
                .addOnFailureListener { e ->
                    // Handle error
                    e.printStackTrace()
                }
        }
    }
}
