package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.gson.Gson
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class AddStudentActivity : AppCompatActivity() {
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)
        
        // Update header title
        findViewById<TextView>(R.id.header_title).text = "Add Student"
        
        // Set up save button
        findViewById<Button>(R.id.btn_save_student).setOnClickListener { saveStudent() }
        
        // Set up bottom navigation
        setupBottomNavigation()
    }
    
    private fun saveStudent() {
        val root = findViewById<View>(android.R.id.content)
        val saveBtn = findViewById<Button>(R.id.btn_save_student)
        val nameField = findViewById<EditText>(R.id.input_name)
        val emailField = findViewById<EditText>(R.id.input_personal_email)
        val systemEmailText = findViewById<TextView>(R.id.text_system_email)
        val passwordText = findViewById<TextView>(R.id.text_password)
        
        val name = nameField.text.toString().trim()
        val personalEmail = emailField.text.toString().trim()
        val gender = if (findViewById<RadioButton>(R.id.radio_female).isChecked) "Female" else "Male"
        
        // Simple validations
        if (name.isEmpty()) { nameField.error = "Required"; return }
        if (personalEmail.isEmpty()) { emailField.error = "Required"; return }
        
        // Disable save
        saveBtn.isEnabled = false
        saveBtn.text = "Saving..."
        
        // Generate password (8 strong chars)
        val password = generatePassword()
        passwordText.text = password
        
        // Save to Firebase with transaction for atomic student ID generation
        db.runTransaction { txn ->
            val metaRef = db.collection("meta").document("counters")
            val snap = txn.get(metaRef)
            val current = (snap.getLong("studentCounter") ?: 0L)
            val next = current + 1
            txn.update(metaRef, mapOf("studentCounter" to next))
            
            val studentId = "bas" + String.format("%03d", next)
            val systemEmail = "$studentId@ba.edu.pk"
            
            val studentRef = db.collection("students").document(studentId)
            val studentData = hashMapOf<String, Any>(
                "studentId" to studentId,
                "name" to name,
                "personalEmail" to personalEmail,
                "systemEmail" to systemEmail,
                "password" to password,
                "gender" to gender,
                "status" to "active",
                "avatarColor" to if (gender.equals("Female", true)) "pink" else "blue",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            txn.set(studentRef, studentData)
            
            Pair(studentId, systemEmail)
        }.addOnSuccessListener { (studentId, systemEmail) ->
            systemEmailText.text = systemEmail
            showMessage("Student $studentId added")
            
            // Send student welcome email
            sendStudentWelcomeEmail(
                name = name,
                toEmail = personalEmail,
                personalEmail = personalEmail,
                systemEmail = systemEmail,
                password = password,
                studentId = studentId,
                gender = gender
            )
            
            // Navigate back to Student Management
            val intent = Intent(this, StudentManagementActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
            
        }.addOnFailureListener { e ->
            showMessage("Failed: ${e.message}")
            saveBtn.isEnabled = true
            saveBtn.text = "Save"
        }
    }
    
    private fun generatePassword(): String {
        val upper = (('A'..'Z') - listOf('O', 'I')).joinToString("")
        val lower = (('a'..'z') - listOf('l')).joinToString("")
        val digits = (('0'..'9') - listOf('0', '1')).joinToString("")
        val special = "@"
        val all = upper + lower + digits + special
        val req = listOf(
            upper.random(), lower.random(), digits.random(), special.random()
        )
        val rest = MutableList(4) { all.random() }
        val chars = (req + rest).shuffled()
        return chars.joinToString("")
    }
    
    private fun showMessage(msg: String) {
        val root = findViewById<View>(android.R.id.content)
        Snackbar.make(root, msg, Snackbar.LENGTH_LONG).show()
    }
    
    private fun sendStudentWelcomeEmail(
        name: String,
        toEmail: String,
        personalEmail: String,
        systemEmail: String,
        password: String,
        studentId: String,
        gender: String
    ) {
        try {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Origin", "https://dashboard.emailjs.com")
                        .addHeader("Referer", "https://dashboard.emailjs.com")
                        .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .build()
                    chain.proceed(request)
                }
                .build()

            fun String.sanitize() = this.trim().replace(Regex("""[{}\[\]\(\)<>]"""), "")

            val templateParams = mapOf(
                "to_name" to name.sanitize(),
                "name" to name.sanitize(),
                "to_email" to toEmail.sanitize(),
                "personal_email" to personalEmail.sanitize(),
                "student_id" to studentId.sanitize(),
                "gender" to gender.sanitize(),
                "system_email" to systemEmail.sanitize(),
                "password" to password.sanitize(),
                "from_name" to "BaseAcademy",
                "title" to "Student Onboarding"
            )

            val payload = mapOf(
                "service_id" to "service_bela0wq",
                "template_id" to "template_4t395nb",
                "user_id" to "Ed25UdS7n4R96Re0H",
                "template_params" to templateParams
            )

            val body = Gson().toJson(payload).toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("https://api.emailjs.com/api/v1.0/email/send")
                .post(body)
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    android.util.Log.e("EmailJS", "Student welcome email failed: ${e.message}")
                }

                override fun onResponse(call: Call, response: Response) {
                    android.util.Log.d("EmailJS", "Student welcome email code: ${response.code}")
                    response.close()
                }
            })
        } catch (e: Exception) {
            android.util.Log.e("EmailJS", "Student welcome email exception: ${e.message}")
        }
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
            val intent = Intent(this, AdminProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }
}
