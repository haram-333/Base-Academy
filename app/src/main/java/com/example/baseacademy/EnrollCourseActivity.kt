package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.*

class EnrollCourseActivity : AppCompatActivity() {
    
    private lateinit var courseNameInput: EditText
    private lateinit var courseCodeInput: EditText
    private lateinit var instructorInput: EditText
    private lateinit var semesterInput: EditText
    private lateinit var cancelButton: Button
    private lateinit var enrollButton: Button
    
    // Sample courses data
    private val availableCourses = listOf(
        Course("Introduction to Programming", "CS101", "Dr. Smith"),
        Course("Data Structures", "CS201", "Prof. Johnson"),
        Course("Database Systems", "CS301", "Dr. Williams"),
        Course("Web Development", "CS401", "Prof. Brown"),
        Course("Mobile App Development", "CS501", "Dr. Davis"),
        Course("Machine Learning", "CS601", "Prof. Wilson")
    )
    
    private val semesters = listOf(
        "Fall 2024",
        "Spring 2025", 
        "Summer 2025",
        "Fall 2025"
    )
    
    private var selectedCourse: Course? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_enroll_course)
        
        initializeViews()
        setupClickListeners()
        loadStudentInfo()
    }
    
    private fun initializeViews() {
        courseNameInput = findViewById(R.id.course_name_input)
        courseCodeInput = findViewById(R.id.course_code_input)
        instructorInput = findViewById(R.id.instructor_input)
        semesterInput = findViewById(R.id.semester_input)
        cancelButton = findViewById(R.id.btn_cancel)
        enrollButton = findViewById(R.id.btn_enroll)
    }
    
    private fun setupClickListeners() {
        // Course name selection
        courseNameInput.setOnClickListener {
            showCourseSelectionDialog()
        }
        
        // Semester selection
        semesterInput.setOnClickListener {
            showSemesterSelectionDialog()
        }
        
        // Cancel button
        cancelButton.setOnClickListener {
            finish()
        }
        
        // Enroll button
        enrollButton.setOnClickListener {
            enrollInCourse()
        }
    }
    
    private fun loadStudentInfo() {
        // In a real app, this would come from user session/database
        val studentName = findViewById<android.widget.TextView>(R.id.student_name)
        val studentId = findViewById<android.widget.TextView>(R.id.student_id)
        
        studentName.text = "John Doe"
        studentId.text = "STU-2024-001"
    }
    
    private fun showCourseSelectionDialog() {
        val courseNames = availableCourses.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, courseNames)
        
        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        builder.setTitle("Select Course")
        builder.setAdapter(adapter) { _, which ->
            selectedCourse = availableCourses[which]
            updateCourseFields()
        }
        builder.show()
    }
    
    private fun showSemesterSelectionDialog() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, semesters)
        
        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        builder.setTitle("Select Semester")
        builder.setAdapter(adapter) { _, which ->
            semesterInput.setText(semesters[which])
        }
        builder.show()
    }
    
    private fun updateCourseFields() {
        selectedCourse?.let { course ->
            courseNameInput.setText(course.name)
            courseCodeInput.setText(course.code)
            instructorInput.setText(course.instructor)
        }
    }
    
    private fun enrollInCourse() {
        if (selectedCourse == null) {
            Toast.makeText(this, "Please select a course", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (semesterInput.text.toString().isEmpty()) {
            Toast.makeText(this, "Please select a semester", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Simulate enrollment process
        Toast.makeText(this, "Successfully enrolled in ${selectedCourse?.name}!", Toast.LENGTH_LONG).show()
        
        // Go back to courses page
        val intent = Intent(this, CoursesActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(intent)
        finish()
    }
    
    data class Course(
        val name: String,
        val code: String,
        val instructor: String
    )
}
