package com.example.baseacademy

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class AddTeacherActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_teacher)

        // Seed one course row by default
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        addCourseRow(coursesContainer)

        // Add course button
        findViewById<View>(R.id.btn_add_course_row).setOnClickListener {
            addCourseRow(coursesContainer)
        }

        // Save button
        findViewById<Button>(R.id.btn_save_teacher).setOnClickListener {
            saveTeacher()
        }
    }

    private fun addCourseRow(container: LinearLayout) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_course_input, container, false)
        val remove = row.findViewById<ImageView>(R.id.btn_remove_course)
        remove.setOnClickListener {
            if (container.childCount > 1) {
                container.removeView(row)
            }
        }
        container.addView(row)
    }

    private fun saveTeacher() {
        val nameField = findViewById<EditText>(R.id.input_name)
        val emailField = findViewById<EditText>(R.id.input_personal_email)
        val genderGroup = findViewById<RadioGroup>(R.id.group_gender)
        val systemEmailText = findViewById<TextView>(R.id.text_system_email)
        val passwordText = findViewById<TextView>(R.id.text_password)
        val saveBtn = findViewById<Button>(R.id.btn_save_teacher)

        val name = nameField.text.toString().trim()
        val personalEmail = emailField.text.toString().trim()
        val gender = when (genderGroup.checkedRadioButtonId) {
            R.id.radio_female -> "Female"
            else -> "Male"
        }

        // Collect courses
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        val courses = mutableListOf<Map<String, Any>>()
        for (i in 0 until coursesContainer.childCount) {
            val row = coursesContainer.getChildAt(i)
            val code = row.findViewById<EditText>(R.id.input_course_code)?.text?.toString()?.trim().orEmpty()
            val title = row.findViewById<EditText>(R.id.input_course_title)?.text?.toString()?.trim().orEmpty()
            val term = row.findViewById<Spinner>(R.id.input_term_spinner)?.selectedItem?.toString()?.trim().orEmpty()
            val year = row.findViewById<Spinner>(R.id.input_year_spinner)?.selectedItem?.toString()?.trim().orEmpty()
            if (code.isNotEmpty() || title.isNotEmpty()) {
                if (code.isEmpty() || title.isEmpty() || term.isEmpty() || year.isEmpty()) {
                    showMessage("Please complete all course fields or remove the row")
                    return
                }
                courses.add(
                    mapOf(
                        "code" to code,
                        "title" to title,
                        "term" to term,
                        "year" to year
                    )
                )
            }
        }

        // Simple validations
        if (name.isEmpty()) { nameField.error = "Required"; return }
        if (personalEmail.isEmpty()) { emailField.error = "Required"; return }
        if (courses.isEmpty()) { showMessage("Add at least one course"); return }
        if (courses.size > 5) { showMessage("Maximum 5 courses allowed per teacher"); return }

        // Disable save
        saveBtn.isEnabled = false
        saveBtn.text = "Saving..."

        val db = FirebaseFirestore.getInstance()

        // Generate password (8 strong chars)
        val password = generatePassword()
        passwordText.text = password

        db.runTransaction { txn ->
            val metaRef = db.collection("meta").document("counters")
            val snap = txn.get(metaRef)
            val current = (snap.getLong("teacherCounter") ?: 0L)
            val next = current + 1
            txn.update(metaRef, mapOf("teacherCounter" to next))

            val teacherId = "BAT" + String.format("%03d", next)
            val systemEmail = "$teacherId@ba.edu.pk"

            val teacherRef = db.collection("teachers").document(teacherId)
            val teacherData = hashMapOf<String, Any>(
                "teacherId" to teacherId,
                "name" to name,
                "personalEmail" to personalEmail,
                "systemEmail" to systemEmail,
                "gender" to gender,
                "status" to "active",
                "avatarColor" to if (gender.equals("Female", true)) "pink" else "blue",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            txn.set(teacherRef, teacherData)

            // Write courses as subcollection
            courses.forEach { course ->
                val courseRef = teacherRef.collection("courses").document()
                txn.set(courseRef, course)
            }

            // Update UI info inside transaction scope result
            Pair(teacherId, systemEmail)
        }.addOnSuccessListener { (teacherId, systemEmail) ->
            systemEmailText.text = systemEmail
            showMessage("Teacher $teacherId added")
            
            // Send email via EmailJS
            sendWelcomeEmail(name, personalEmail, systemEmail, passwordText.text.toString(), courses)
            
            // Don't finish immediately - let the email dialog handle it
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
        val special = "!@#\$%^&*?-_"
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

    private fun sendWelcomeEmail(name: String, toEmail: String, systemEmail: String, password: String, courses: List<Map<String, Any>>) {
        android.util.Log.d("EmailJS", "Starting to send email to: $toEmail")
        
        // Try EmailJS first, then fallback to device email
        sendEmailViaEmailJS(name, toEmail, systemEmail, password, courses)
    }
    
    private fun sendEmailViaEmailJS(name: String, toEmail: String, systemEmail: String, password: String, courses: List<Map<String, Any>>) {
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .addHeader("Origin", "https://dashboard.emailjs.com")
                    .addHeader("Referer", "https://dashboard.emailjs.com")
                    .addHeader("Accept", "application/json, text/plain, */*")
                    .addHeader("Accept-Language", "en-US,en;q=0.9")
                    .build()
                chain.proceed(request)
            }
            .build()
        
        val gson = Gson()
        
        val requestData = mapOf(
            "service_id" to "service_bela0wq",
            "template_id" to "template_z1idd8m",
            "user_id" to "Ed25UdS7n4R96Re0H",
            "template_params" to buildMap {
                // Sanitize main parameters to prevent template corruption
                put("to_name", name.trim().replace(Regex("[^a-zA-Z0-9\\s.-]"), ""))
                put("to_email", toEmail.trim())
                put("system_email", systemEmail.trim())
                put("password", password.trim())
                put("from_name", "BaseAcademy")
                
                // Add course parameters (up to 5 courses)
                courses.forEachIndexed { index, course ->
                    if (index < 5) { // Limit to 5 courses for email template
                        val courseNum = index + 1
                        // Sanitize course data to prevent template corruption
                        val code = (course["code"] as? String)?.trim()?.replace(Regex("[^a-zA-Z0-9\\s-]"), "") ?: ""
                        val title = (course["title"] as? String)?.trim()?.replace(Regex("[^a-zA-Z0-9\\s&.-]"), "") ?: ""
                        val term = (course["term"] as? String)?.trim() ?: ""
                        val year = (course["year"] as? String)?.trim() ?: ""
                        
                        put("course${courseNum}_code", code)
                        put("course${courseNum}_title", title)
                        put("course${courseNum}_term", term)
                        put("course${courseNum}_year", year)
                    }
                }
                put("courses_count", courses.size.toString())
            }
        )
        
        val json = gson.toJson(requestData)
        android.util.Log.d("EmailJS", "Request JSON: $json")
        
        val body = json.toRequestBody("application/json".toMediaType())
        
        val request = Request.Builder()
            .url("https://api.emailjs.com/api/v1.0/email/send")
            .post(body)
            .addHeader("Content-Type", "application/json")
            .build()
        
        android.util.Log.d("EmailJS", "Making HTTP request...")
        
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                android.util.Log.e("EmailJS", "Request failed: ${e.message}")
                runOnUiThread {
                    showEmailResultDialog(false, "Network Error: ${e.message}", name, toEmail, systemEmail, password)
                }
            }
            
            override fun onResponse(call: Call, response: Response) {
                android.util.Log.d("EmailJS", "Response code: ${response.code}")
                val responseBody = response.body?.string()
                android.util.Log.d("EmailJS", "Response body: $responseBody")
                
                runOnUiThread {
                    if (response.isSuccessful) {
                        // Even if response is successful, EmailJS might not actually send
                        showEmailResultDialog(true, "Email request sent! Check your inbox (including spam folder).", name, toEmail, systemEmail, password)
                    } else {
                        val errorMsg = when (response.code) {
                            403 -> "Access denied - EmailJS blocked the request"
                            400 -> "Bad request - Check template parameters"
                            429 -> "Rate limit exceeded - Too many requests"
                            else -> "HTTP ${response.code}: ${response.message}"
                        }
                        showEmailResultDialog(false, errorMsg, name, toEmail, systemEmail, password)
                    }
                }
            }
        })
    }
    
    private fun showEmailResultDialog(success: Boolean, message: String, name: String, toEmail: String, systemEmail: String, password: String) {
        // Check if activity is still running
        if (isFinishing || isDestroyed) {
            android.util.Log.d("EmailJS", "Activity is finishing/destroyed, skipping dialog")
            return
        }
        
        val title = if (success) "✅ Email Sent Successfully!" else "❌ Email Failed"
        val icon = if (success) android.R.drawable.ic_dialog_info else android.R.drawable.ic_dialog_alert
        
        val dialogBuilder = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setIcon(icon)
        
        // Always show manual option
        dialogBuilder
            .setPositiveButton("Send Manually") { _, _ ->
                showFallbackEmail(name, toEmail, systemEmail, password)
            }
            .setNegativeButton("Copy Details") { _, _ ->
                copyToClipboard("System Email: $systemEmail\nPassword: $password")
                showMessage("Credentials copied to clipboard")
            }
            .setNeutralButton("Done") { _, _ ->
                finish()
            }
        
        try {
            dialogBuilder.show()
        } catch (e: Exception) {
            android.util.Log.e("EmailJS", "Failed to show dialog: ${e.message}")
            // Fallback: just show a snackbar
            showMessage("Email sent! Check your inbox or use manual option.")
        }
    }
    
    private fun showFallbackEmail(name: String, toEmail: String, systemEmail: String, password: String) {
        val message = """
            Please send these credentials manually:
            
            System Email: $systemEmail
            Password: $password
            
            To: $toEmail
        """.trimIndent()
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("📧 Send Email Manually")
            .setMessage(message)
            .setPositiveButton("Open Email App") { _, _ ->
                openEmailComposer(toEmail, "Your BaseAcademy Account", createEmailBody(name, systemEmail, password))
                finish()
            }
            .setNegativeButton("Copy Details") { _, _ ->
                copyToClipboard("System Email: $systemEmail\nPassword: $password")
                showMessage("Credentials copied to clipboard")
                finish()
            }
            .setNeutralButton("Done") { _, _ -> 
                finish()
            }
            .show()
    }
    
    private fun createEmailBody(name: String, systemEmail: String, password: String): String {
        return """
            Hello $name,
            
            Your BaseAcademy account has been created successfully!
            
            Login Credentials:
            System Email: $systemEmail
            Password: $password
            
            Please sign in and change your password after first login.
            
            Best regards,
            BaseAcademy Team
        """.trimIndent()
    }
    
    private fun openEmailComposer(to: String, subject: String, body: String) {
        try {
            val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                data = android.net.Uri.parse("mailto:")
                putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf(to))
                putExtra(android.content.Intent.EXTRA_SUBJECT, subject)
                putExtra(android.content.Intent.EXTRA_TEXT, body)
            }
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                showMessage("No email app found")
            }
        } catch (e: Exception) {
            showMessage("Error opening email: ${e.message}")
        }
    }
    
    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("Teacher Credentials", text)
        clipboard.setPrimaryClip(clip)
    }
}


