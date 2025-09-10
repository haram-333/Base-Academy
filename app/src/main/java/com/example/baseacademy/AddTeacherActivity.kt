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
        val saveBtn = findViewById<Button>(R.id.btn_save_teacher)
        val systemEmailText = findViewById<TextView>(R.id.text_system_email)
        val passwordText = findViewById<TextView>(R.id.text_password)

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

        // Generate password (8 chars)
        val password = generatePassword().take(8)
        passwordText.text = password

        db.runTransaction { txn ->
            val metaRef = db.collection("meta").document("counters")
            val snap = txn.get(metaRef)
            val current = (snap.getLong("teacherCounter") ?: 0L)
            val next = current + 1
            // Use set with merge to create the doc if it doesn't exist
            txn.set(metaRef, mapOf("teacherCounter" to next), com.google.firebase.firestore.SetOptions.merge())

            val teacherId = "bat" + String.format("%03d", next)
            val systemEmail = "$teacherId@ba.edu.pk"

            val teacherRef = db.collection("teachers").document(teacherId)
            val teacherData = hashMapOf<String, Any>(
                "teacherId" to teacherId,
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
            txn.set(teacherRef, teacherData)

            // Write courses as subcollection
            courses.forEach { course ->
                val courseRef = teacherRef.collection("courses").document()
                txn.set(courseRef, course)
            }

            // Update UI info inside transaction scope result
            Pair(teacherId, systemEmail)
        }.addOnSuccessListener { (teacherId, systemEmail) ->
            showMessage("Teacher $teacherId added")
            systemEmailText.text = systemEmail
            
            // Send teacher welcome email (only for creation)
            sendTeacherWelcomeEmail(
                name = name,
                toEmail = personalEmail,
                systemEmail = systemEmail,
                password = password,
                teacherId = teacherId,
                gender = gender,
                courses = courses
            )
            
            // Navigate back to Teacher Management
            val intent = android.content.Intent(this, TeacherManagementActivity::class.java)
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
            
            // Email sending disabled by request
            // sendWelcomeEmail(name, personalEmail, systemEmail, password, courses)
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

    private fun sendTeacherWelcomeEmail(
        name: String,
        toEmail: String,
        systemEmail: String,
        password: String,
        teacherId: String,
        gender: String,
        courses: List<Map<String, Any>>
    ) {
        try {
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .addHeader("Content-Type", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .build()

            // Remove braces, brackets, parens, and angle brackets to avoid template injection
            fun String.sanitize() = this.trim().replace(Regex("""[{}\[\]\(\)<>]"""), "")

            val templateParams = mutableMapOf<String, Any>(
                "to_name" to name.sanitize(),
                "name" to name.sanitize(),
                "to_email" to toEmail.sanitize(),
                "personal_email" to toEmail.sanitize(),
                "title" to "Teacher Onboarding",
                "teacher_id" to teacherId.sanitize(),
                "gender" to gender.sanitize(),
                "system_email" to systemEmail.sanitize(),
                "password" to password.sanitize(),
                "from_name" to "BaseAcademy",
                "courses_count" to courses.size.toString()
            )

            // Fill up to 5 courses
            for (i in 1..5) {
                val idx = i - 1
                val course = if (idx < courses.size) courses[idx] else null
                templateParams["course${i}_code"] = (course?.get("code") as? String)?.sanitize() ?: ""
                templateParams["course${i}_title"] = (course?.get("title") as? String)?.sanitize() ?: ""
                templateParams["course${i}_term"] = (course?.get("term") as? String)?.sanitize() ?: ""
                templateParams["course${i}_year"] = (course?.get("year") as? String)?.sanitize() ?: ""
            }

            val payload = mapOf(
                "service_id" to "service_bela0wq",
                "template_id" to "template_z1idd8m",
                "user_id" to "Ed25UdS7n4R96Re0H",
                "template_params" to templateParams
            )

            val json = Gson().toJson(payload)
            val body = json.toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url("https://api.emailjs.com/api/v1.0/email/send")
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Origin", "https://dashboard.emailjs.com")
                .addHeader("Referer", "https://dashboard.emailjs.com")
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .build()

            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    android.util.Log.e("EmailJS", "Teacher welcome email failed: ${e.message}")
                }

                override fun onResponse(call: Call, response: Response) {
                    android.util.Log.d("EmailJS", "Teacher welcome email code: ${response.code}")
                    response.close()
                }
            })
        } catch (e: Exception) {
            android.util.Log.e("EmailJS", "Teacher welcome email exception: ${e.message}")
        }
    }
    
    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("Teacher Credentials", text)
        clipboard.setPrimaryClip(clip)
    }
}
