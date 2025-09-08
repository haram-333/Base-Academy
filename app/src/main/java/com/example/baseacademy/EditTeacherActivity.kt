package com.example.baseacademy

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.firestore.FirebaseFirestore

class EditTeacherActivity : AppCompatActivity() {
    private val db = FirebaseFirestore.getInstance()
    private lateinit var teacherId: String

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
        val genderGroup = findViewById<RadioGroup>(R.id.group_gender)
        val systemEmailText = findViewById<TextView>(R.id.text_system_email)

        db.collection("teachers").document(teacherId).get().addOnSuccessListener { doc ->
            nameField.setText(doc.getString("name") ?: "")
            personalEmail.setText(doc.getString("personalEmail") ?: "")
            val gender = (doc.getString("gender") ?: "Male").lowercase()
            genderGroup.check(if (gender == "female") R.id.radio_female else R.id.radio_male)
            systemEmailText.text = doc.getString("systemEmail") ?: "$teacherId@ba.edu.pk"
        }

        val container = findViewById<LinearLayout>(R.id.courses_container)
        db.collection("teachers").document(teacherId).collection("courses").get()
            .addOnSuccessListener { snap ->
                container.removeAllViews()
                if (snap.isEmpty) {
                    addCourseRow(container)
                } else {
                    val semesters = resources.getStringArray(R.array.semesters)
                    val years = resources.getStringArray(R.array.years)
                    snap.documents.forEach { d ->
                        val row = addCourseRow(container)
                        row.findViewById<EditText>(R.id.input_course_code).setText(d.getString("code") ?: "")
                        row.findViewById<EditText>(R.id.input_course_title).setText(d.getString("title") ?: "")

                        // Set spinners
                        val termSpinner = row.findViewById<Spinner>(R.id.input_term_spinner)
                        val yearSpinner = row.findViewById<Spinner>(R.id.input_year_spinner)
                        val term = d.getString("term") ?: "Fall"
                        val year = d.getString("year") ?: years.firstOrNull() ?: "2025"
                        termSpinner.setSelection(semesters.indexOfFirst { it.equals(term, true) }.coerceAtLeast(0))
                        yearSpinner.setSelection(years.indexOf(year).coerceAtLeast(0))
                    }
                }
            }
    }

    private fun saveChanges() {
        val root = findViewById<View>(android.R.id.content)
        val saveBtn = findViewById<Button>(R.id.btn_save_teacher)
        val name = findViewById<EditText>(R.id.input_name).text.toString().trim()
        val personalEmail = findViewById<EditText>(R.id.input_personal_email).text.toString().trim()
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
        if (name.isEmpty()) { Snackbar.make(root, "Name required", Snackbar.LENGTH_LONG).show(); return }
        if (personalEmail.isEmpty()) { Snackbar.make(root, "Personal email required", Snackbar.LENGTH_LONG).show(); return }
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
}


