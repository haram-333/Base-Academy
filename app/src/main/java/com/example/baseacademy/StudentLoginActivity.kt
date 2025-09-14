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

class StudentLoginActivity : AppCompatActivity() {
    
    private lateinit var emailInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var loginButton: Button
    private lateinit var btnTogglePassword: ImageView
    private lateinit var db: FirebaseFirestore
    private var isPasswordVisible = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_login)
        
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
                authenticateStudent(email, password)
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
        
        // Check if it's a teacher email trying to login as student
        if (email.matches(Regex("bat\\d{3}@ba\\.edu\\.pk"))) {
            emailInput.error = "This email is for teachers. Please go to Teacher Login."
            emailInput.requestFocus()
            return false
        }
        
        // Validate student email format (bas###@ba.edu.pk)
        if (!email.matches(Regex("bas\\d{3}@ba\\.edu\\.pk"))) {
            emailInput.error = "Invalid student email format. Use bas###@ba.edu.pk"
            emailInput.requestFocus()
            return false
        }
        
        return true
    }
    
    private fun authenticateStudent(email: String, password: String) {
        // Show loading overlay
        val loadingOverlay = findViewById<LinearLayout>(R.id.loading_overlay)
        loadingOverlay.visibility = android.view.View.VISIBLE
        
        loginButton.isEnabled = false
        loginButton.text = "Logging in..."
        
        // Query students collection for matching email
        db.collection("students")
            .whereEqualTo("systemEmail", email)
            .get()
            .addOnSuccessListener { documents ->
                // Hide loading overlay
                loadingOverlay.visibility = android.view.View.GONE
                
                if (documents.isEmpty) {
                    showError("Student not found. Please check your email or contact admin.")
                    resetLoginButton()
                    return@addOnSuccessListener
                }
                
                val studentDoc = documents.documents[0]
                val storedPassword = studentDoc.getString("password")
                
                if (storedPassword == password) {
                    // Save session data
                    val sessionManager = SessionManager(this)
                    sessionManager.saveSession(
                        "student",
                        studentDoc.getString("studentId") ?: "",
                        studentDoc.getString("name") ?: "",
                        email
                    )
                    
                    // Register FCM token for push notifications
                    registerFCMToken(studentDoc.getString("studentId") ?: "")
                    
                    // Login successful
                    val intent = Intent(this, DashboardActivity::class.java)
                    intent.putExtra("studentId", studentDoc.getString("studentId"))
                    intent.putExtra("studentName", studentDoc.getString("name"))
                    intent.putExtra("studentEmail", email)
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
    
    private fun registerFCMToken(studentId: String) {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (!task.isSuccessful) {
                return@addOnCompleteListener
            }
            
            // Get new FCM registration token
            val token = task.result
            
            // Save token to student's document
            db.collection("students")
                .document(studentId)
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
