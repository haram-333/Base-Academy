package com.example.baseacademy

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.firestore.FirebaseFirestore
import com.google.gson.Gson
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

class EditTeacherActivity : AppCompatActivity() {
    private val db = FirebaseFirestore.getInstance()
    private lateinit var teacherId: String
    
    // Store original data to detect changes
    private var originalName = ""
    private var originalPersonalEmail = ""
    private var originalSystemEmail = ""
    private var originalPassword = ""
    private var originalGender = ""
    private var originalCourses = mutableListOf<Map<String, Any>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_teacher)

        teacherId = intent.getStringExtra("teacher_id") ?: run { finish(); return }

        // Update header & save button text
        findViewById<TextView>(R.id.header_title).text = "Edit Teacher"
        findViewById<Button>(R.id.btn_save_teacher).text = "Save Changes"

        // Prepare one empty course row; more will be added after loading
        val coursesContainer = findViewById<LinearLayout>(R.id.courses_container)
        coursesContainer.removeAllViews()

        // Add course row button
        findViewById<View>(R.id.btn_add_course_row).setOnClickListener {
            addCourseRow(coursesContainer)
        }

        // Save button
        findViewById<Button>(R.id.btn_save_teacher).setOnClickListener { saveChanges() }

        // Load existing data
        loadTeacher()
    }

    private fun addCourseRow(container: LinearLayout): View {
        val row = LayoutInflater.from(this).inflate(R.layout.item_course_input, container, false)
        row.findViewById<ImageView>(R.id.btn_remove_course).setOnClickListener {
            if (container.childCount > 1) container.removeView(row)
        }
        container.addView(row)
        return row
    }

    private fun loadTeacher() {
        val nameField = findViewById<EditText>(R.id.input_name)
        val personalEmail = findViewById<EditText>(R.id.input_personal_email)
        val systemEmail = findViewById<TextView>(R.id.text_system_email)
        val password = findViewById<TextView>(R.id.text_password)
        val genderGroup = findViewById<RadioGroup>(R.id.group_gender)

        db.collection("teachers").document(teacherId).get().addOnSuccessListener { doc ->
            // Debug: Log all available fields
            android.util.Log.d("EditTeacher", "Available fields: ${doc.data?.keys}")
            
            // Store original values for change detection
            originalName = doc.getString("name") ?: ""
            originalPersonalEmail = doc.getString("personalEmail") ?: ""
            originalSystemEmail = doc.getString("systemEmail") ?: ""
            originalPassword = doc.getString("password") ?: ""
            originalGender = doc.getString("gender") ?: "Male"
            
            nameField.setText(originalName)
            personalEmail.setText(originalPersonalEmail)
            systemEmail.text = originalSystemEmail
            password.text = originalPassword
            val gender = originalGender.lowercase()
            genderGroup.check(if (gender == "female") R.id.radio_female else R.id.radio_male)
        }

        val container = findViewById<LinearLayout>(R.id.courses_container)
        db.collection("teachers").document(teacherId).collection("courses").get()
            .addOnSuccessListener { snap ->
                container.removeAllViews()
                originalCourses.clear()
                
                if (snap.isEmpty) {
                    addCourseRow(container)
                } else {
                    val semesters = resources.getStringArray(R.array.semesters)
                    val years = resources.getStringArray(R.array.years)
                    snap.documents.forEach { d ->
                        // Store original course data
                        val courseData = mapOf(
                            "code" to (d.getString("code") ?: ""),
                            "title" to (d.getString("title") ?: ""),
                            "term" to (d.getString("term") ?: "Fall"),
                            "year" to (d.getString("year") ?: years.firstOrNull() ?: "2025")
                        )
                        originalCourses.add(courseData)
                        
                        val row = addCourseRow(container)
                        row.findViewById<EditText>(R.id.input_course_code).setText(courseData["code"] as String)
                        row.findViewById<EditText>(R.id.input_course_title).setText(courseData["title"] as String)

                        // Set spinners
                        val termSpinner = row.findViewById<Spinner>(R.id.input_term_spinner)
                        val yearSpinner = row.findViewById<Spinner>(R.id.input_year_spinner)
                        val term = courseData["term"] as String
                        val year = courseData["year"] as String
                        termSpinner.setSelection(semesters.indexOfFirst { it.equals(term, true) }.coerceAtLeast(0))
                        yearSpinner.setSelection(years.indexOf(year).coerceAtLeast(0))
                    }
                }
            }
    }
    
    private fun hasChanges(): Boolean {
        val currentName = findViewById<EditText>(R.id.input_name).text.toString().trim()
        val currentPersonalEmail = findViewById<EditText>(R.id.input_personal_email).text.toString().trim()
        val currentSystemEmail = findViewById<TextView>(R.id.text_system_email).text.toString().trim()
        val currentPassword = findViewById<TextView>(R.id.text_password).text.toString().trim()
        val currentGender = if (findViewById<RadioButton>(R.id.radio_female).isChecked) "Female" else "Male"
        
        // Check basic info changes
        val basicInfoChanged = currentName != originalName || 
                              currentPersonalEmail != originalPersonalEmail || 
                              currentSystemEmail != originalSystemEmail || 
                              currentPassword != originalPassword || 
                              currentGender != originalGender
        
        // Check course changes
        val container = findViewById<LinearLayout>(R.id.courses_container)
        val currentCourses = mutableListOf<Map<String, Any>>()
        for (i in 0 until container.childCount) {
            val row = container.getChildAt(i)
            val code = row.findViewById<EditText>(R.id.input_course_code)?.text?.toString()?.trim().orEmpty()
            val title = row.findViewById<EditText>(R.id.input_course_title)?.text?.toString()?.trim().orEmpty()
            val term = row.findViewById<Spinner>(R.id.input_term_spinner)?.selectedItem?.toString()?.trim().orEmpty()
            val year = row.findViewById<Spinner>(R.id.input_year_spinner)?.selectedItem?.toString()?.trim().orEmpty()
            if (code.isNotEmpty() || title.isNotEmpty()) {
                currentCourses.add(mapOf("code" to code, "title" to title, "term" to term, "year" to year))
            }
        }
        
        val coursesChanged = currentCourses != originalCourses
        
        return basicInfoChanged || coursesChanged
    }

    private fun saveChanges() {
        val root = findViewById<View>(android.R.id.content)
        val saveBtn = findViewById<Button>(R.id.btn_save_teacher)
        val name = findViewById<EditText>(R.id.input_name).text.toString().trim()
        val personalEmail = findViewById<EditText>(R.id.input_personal_email).text.toString().trim()
        val systemEmail = findViewById<TextView>(R.id.text_system_email).text.toString().trim()
        val password = findViewById<TextView>(R.id.text_password).text.toString().trim()
        val gender = if (findViewById<RadioButton>(R.id.radio_female).isChecked) "Female" else "Male"

        val container = findViewById<LinearLayout>(R.id.courses_container)
        val courses = mutableListOf<Map<String, Any>>()
        for (i in 0 until container.childCount) {
            val row = container.getChildAt(i)
            val code = row.findViewById<EditText>(R.id.input_course_code)?.text?.toString()?.trim().orEmpty()
            val title = row.findViewById<EditText>(R.id.input_course_title)?.text?.toString()?.trim().orEmpty()
            val term = row.findViewById<Spinner>(R.id.input_term_spinner)?.selectedItem?.toString()?.trim().orEmpty()
            val year = row.findViewById<Spinner>(R.id.input_year_spinner)?.selectedItem?.toString()?.trim().orEmpty()
            if (code.isNotEmpty() || title.isNotEmpty()) {
                if (code.isEmpty() || title.isEmpty() || term.isEmpty() || year.isEmpty()) {
                    Snackbar.make(root, "Please complete all course fields or remove the row", Snackbar.LENGTH_LONG).show()
                    return
                }
                courses.add(mapOf("code" to code, "title" to title, "term" to term, "year" to year))
            }
        }
        // Check if there are any changes
        if (!hasChanges()) {
            Snackbar.make(root, "No changes to save", Snackbar.LENGTH_LONG).show()
            return
        }
        
        if (name.isEmpty()) { Snackbar.make(root, "Name required", Snackbar.LENGTH_LONG).show(); return }
        if (personalEmail.isEmpty()) { Snackbar.make(root, "Personal email required", Snackbar.LENGTH_LONG).show(); return }
        if (systemEmail.isEmpty()) { Snackbar.make(root, "System email required", Snackbar.LENGTH_LONG).show(); return }
        if (password.isEmpty()) { Snackbar.make(root, "Password required", Snackbar.LENGTH_LONG).show(); return }
        if (courses.isEmpty()) { Snackbar.make(root, "Add at least one course", Snackbar.LENGTH_LONG).show(); return }

        saveBtn.isEnabled = false
        saveBtn.text = "Saving..."

        val teacherRef = db.collection("teachers").document(teacherId)
        // Load existing courses to delete, then write updates
        teacherRef.collection("courses").get().addOnSuccessListener { snap ->
            val batch = db.batch()
            // Delete old courses
            snap.documents.forEach { batch.delete(it.reference) }
            // Update teacher core fields
            batch.update(teacherRef, mapOf(
                "name" to name,
                "personalEmail" to personalEmail,
                "systemEmail" to systemEmail,
                "password" to password,
                "gender" to gender,
                "avatarColor" to if (gender.equals("Female", true)) "pink" else "blue",
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            ))
            // Add new courses
            courses.forEach { data ->
                val courseRef = teacherRef.collection("courses").document()
                batch.set(courseRef, data)
            }
            batch.commit().addOnSuccessListener {
                Snackbar.make(root, "Changes saved", Snackbar.LENGTH_LONG).show()
                
                // Email sending disabled by request
                // sendUpdateNotificationEmail(name, personalEmail, gender, courses)
                
                finish()
            }.addOnFailureListener { e ->
                Snackbar.make(root, "Failed: ${e.message}", Snackbar.LENGTH_LONG).show()
                saveBtn.isEnabled = true
                saveBtn.text = "Save Changes"
            }
        }.addOnFailureListener { e ->
            Snackbar.make(root, "Failed: ${e.message}", Snackbar.LENGTH_LONG).show()
            saveBtn.isEnabled = true
            saveBtn.text = "Save Changes"
        }
    }

    // private fun sendUpdateNotificationEmail(name: String, personalEmail: String, gender: String, courses: List<Map<String, Any>>) {
    //     // implementation disabled
    // }
    
}
