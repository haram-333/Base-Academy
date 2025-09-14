package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import androidx.appcompat.app.AppCompatActivity
import java.util.*
import com.google.firebase.firestore.FirebaseFirestore
import com.example.baseacademy.FCMNotificationHelper

class EnrollCourseActivity : AppCompatActivity() {
    
    private lateinit var courseNameInput: EditText
    private lateinit var courseCodeInput: EditText
    private lateinit var instructorInput: EditText
    private lateinit var instituteEmailInput: EditText
    private lateinit var semesterSpinner: Spinner
    private lateinit var yearSpinner: Spinner
    private lateinit var cancelButton: Button
    private lateinit var enrollButton: Button
    
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_enroll_course)
        
        initializeViews()
        setupClickListeners()
        loadStudentInfo()
        loadAvailableCourses()
    }
    
    private fun initializeViews() {
        courseNameInput = findViewById(R.id.course_name_input)
        courseCodeInput = findViewById(R.id.course_code_input)
        instructorInput = findViewById(R.id.instructor_input)
        instituteEmailInput = findViewById(R.id.institute_email_input)
        semesterSpinner = findViewById(R.id.semester_spinner)
        yearSpinner = findViewById(R.id.year_spinner)
        cancelButton = findViewById(R.id.btn_cancel)
        enrollButton = findViewById(R.id.btn_enroll)
        
        setupSpinners()
    }
    
    private fun setupSpinners() {
        // Setup semester spinner
        val semesterOptions = arrayOf("Spring", "Fall", "Summer")
        val semesterAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, semesterOptions)
        semesterAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        semesterSpinner.adapter = semesterAdapter
        
        // Setup year spinner
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val yearOptions = (currentYear..currentYear + 5).map { it.toString() }.toTypedArray()
        val yearAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, yearOptions)
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        yearSpinner.adapter = yearAdapter
    }
    
    private fun setupClickListeners() {
        // Cancel button
        cancelButton.setOnClickListener {
            finish()
        }
        
        // Enroll button
        enrollButton.setOnClickListener {
            validateAndEnroll()
        }
    }
    
    private fun loadStudentInfo() {
        val nameView = findViewById<android.widget.TextView>(R.id.student_name)
        val idView = findViewById<android.widget.TextView>(R.id.student_id)
        val nameLoading = findViewById<android.widget.ProgressBar>(R.id.student_name_loading)
        val idLoading = findViewById<android.widget.ProgressBar>(R.id.student_id_loading)
        val errorView = findViewById<android.widget.TextView>(R.id.student_error)

        nameLoading.visibility = android.view.View.VISIBLE
        idLoading.visibility = android.view.View.VISIBLE
        errorView.visibility = android.view.View.GONE
        nameView.text = ""
        idView.text = ""

        val session = SessionManager(this)
        val userType = session.getUserType()
        val studentId = session.getUserId()

        if (userType != "student" || studentId.isNullOrBlank()) {
            nameLoading.visibility = android.view.View.GONE
            idLoading.visibility = android.view.View.GONE
            nameView.text = session.getUserName() ?: "Student"
            idView.text = studentId ?: ""
            return
        }

        // Load from Firestore
        db.collection("students").document(studentId).get()
            .addOnSuccessListener { doc ->
                nameLoading.visibility = android.view.View.GONE
                idLoading.visibility = android.view.View.GONE
                if (doc != null && doc.exists()) {
                    nameView.text = doc.getString("name") ?: session.getUserName() ?: "Student"
                    idView.text = doc.getString("studentId") ?: studentId
                } else {
                    errorView.visibility = android.view.View.VISIBLE
                    errorView.text = "Student not found"
                    nameView.text = session.getUserName() ?: "Student"
                    idView.text = studentId
                }
            }
            .addOnFailureListener {
                nameLoading.visibility = android.view.View.GONE
                idLoading.visibility = android.view.View.GONE
                errorView.visibility = android.view.View.VISIBLE
                errorView.text = "Failed to load student"
                nameView.text = session.getUserName() ?: "Student"
                idView.text = studentId
            }
    }
    
    private fun validateAndEnroll() {
        val courseName = courseNameInput.text.toString().trim()
        val courseCode = courseCodeInput.text.toString().trim()
        val instructor = instructorInput.text.toString().trim()
        val instituteEmail = instituteEmailInput.text.toString().trim()
        val semester = semesterSpinner.selectedItem.toString()
        val year = yearSpinner.selectedItem.toString()
        
        // Validate inputs
        if (courseName.isEmpty()) {
            Toast.makeText(this, "Please enter course name", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (courseCode.isEmpty()) {
            Toast.makeText(this, "Please enter course code", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (instructor.isEmpty()) {
            Toast.makeText(this, "Please enter instructor name", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (instituteEmail.isEmpty()) {
            Toast.makeText(this, "Please enter institute email", Toast.LENGTH_SHORT).show()
            return
        }

        // Disable enroll button during validation
        enrollButton.isEnabled = false
        enrollButton.text = "Validating..."

        // Create course object
        val course = Course(courseName, courseCode, instructor, instituteEmail)
        
        // First, check if teacher exists by institute email
        db.collection("teachers")
            .whereEqualTo("systemEmail", instituteEmail)
            .get()
            .addOnSuccessListener { teacherSnap ->
                if (teacherSnap.isEmpty) {
                    enrollButton.isEnabled = true
                    enrollButton.text = "Enroll"
                    Toast.makeText(this, "Teacher with email '$instituteEmail' not found in database", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }
                
                // Teacher exists, now check if course exists under this teacher
                val teacherDoc = teacherSnap.documents[0]
                val teacherId = teacherDoc.id
                
                db.collection("teachers").document(teacherId)
                    .collection("courses")
                    .whereEqualTo("code", course.code)
                    .whereEqualTo("title", course.name)
                    .get()
                    .addOnSuccessListener { courseSnap ->
                        if (courseSnap.isEmpty) {
                            enrollButton.isEnabled = true
                            enrollButton.text = "Enroll"
                            Toast.makeText(this, "Course '${course.name}' (${course.code}) not found under teacher with email '$instituteEmail'. Please check the available courses list below for correct course details.", Toast.LENGTH_LONG).show()
                            return@addOnSuccessListener
                        }
                        
                        // Both teacher and course exist, proceed with enrollment
                        enrollInCourse(course, semester, year)
                    }
                    .addOnFailureListener { e ->
                        enrollButton.isEnabled = true
                        enrollButton.text = "Enroll"
                        Toast.makeText(this, "Validation failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .addOnFailureListener { e ->
                enrollButton.isEnabled = true
                enrollButton.text = "Enroll"
                Toast.makeText(this, "Validation failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun enrollInCourse(course: Course, semester: String, year: String) {

        val session = SessionManager(this)
        val studentId = session.getUserId()
        val studentName = session.getUserName()
        if (studentId.isNullOrBlank()) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_LONG).show()
            return
        }
        
        // Disable enroll button during operation
        enrollButton.isEnabled = false
        enrollButton.text = "Enrolling..."

        val fullSemester = "$semester $year"

        // First, check if student is already enrolled in this course
        val studentRef = db.collection("students").document(studentId)
        studentRef.collection("enrollments")
            .whereEqualTo("courseCode", course.code)
            .whereEqualTo("status", "current")
            .get()
            .addOnSuccessListener { enrollmentSnap ->
                if (!enrollmentSnap.isEmpty) {
                    // Student is already enrolled in this course
                    enrollButton.isEnabled = true
                    enrollButton.text = "Enroll"
                    Toast.makeText(this, "You are already enrolled in ${course.name}!", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }
                
                // Student is not enrolled, proceed with enrollment checks
                checkEnrollmentLimitAndProceed(course, fullSemester, studentId, studentName)
            }
            .addOnFailureListener { e ->
                enrollButton.isEnabled = true
                enrollButton.text = "Enroll"
                Toast.makeText(this, "Failed to check existing enrollment: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
    
    private fun checkEnrollmentLimitAndProceed(course: Course, fullSemester: String, studentId: String, studentName: String?) {
        // Check if the course has reached the enrollment limit (50 students)
        // Find the teacher first, then check their course
        db.collection("teachers")
            .whereEqualTo("systemEmail", course.instituteEmail)
            .get()
            .addOnSuccessListener { teacherSnap ->
                if (!teacherSnap.isEmpty) {
                    val teacherDoc = teacherSnap.documents[0]
                    val teacherId = teacherDoc.id
                    
                    // Check the specific teacher's course
                    db.collection("teachers").document(teacherId)
                        .collection("courses")
                        .whereEqualTo("code", course.code)
                        .get()
                        .addOnSuccessListener { courseSnap ->
                            if (!courseSnap.isEmpty) {
                                // Check if course has reached the limit
                                val courseDoc = courseSnap.documents[0]
                                val currentCount = courseDoc.getLong("studentsCount") ?: 0
                                
                                if (currentCount >= 50) {
                                    enrollButton.isEnabled = true
                                    enrollButton.text = "Enroll"
                                    Toast.makeText(this, "Course enrollment is full (50 students maximum). Please try another course.", Toast.LENGTH_LONG).show()
                                    return@addOnSuccessListener
                                }
                                
                                // Proceed with enrollment if under limit
                                proceedWithEnrollment(course, fullSemester, studentId, studentName, courseSnap)
                            } else {
                                // No matching course found; still allow enrollment
                                proceedWithEnrollment(course, fullSemester, studentId, studentName, null)
                            }
                        }
                        .addOnFailureListener { e ->
                            enrollButton.isEnabled = true
                            enrollButton.text = "Enroll"
                            Toast.makeText(this, "Failed to check enrollment limit: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                } else {
                    // No matching teacher found; still allow enrollment
                    proceedWithEnrollment(course, fullSemester, studentId, studentName, null)
                }
            }
            .addOnFailureListener { e ->
                enrollButton.isEnabled = true
                enrollButton.text = "Enroll"
                Toast.makeText(this, "Failed to check enrollment limit: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
    
    private fun proceedWithEnrollment(course: Course, fullSemester: String, studentId: String, studentName: String?, courseSnapshots: com.google.firebase.firestore.QuerySnapshot?) {
        val studentRef = db.collection("students").document(studentId)
        val enrollmentRef = studentRef.collection("enrollments").document()

        // Extract courseId and teacherId from the course document
        val courseId = if (courseSnapshots != null && !courseSnapshots.isEmpty) {
            courseSnapshots.documents[0].id
        } else {
            ""
        }
        
        val teacherId = if (courseSnapshots != null && !courseSnapshots.isEmpty) {
            // Extract teacherId from the course document path
            val courseDocPath = courseSnapshots.documents[0].reference.path
            courseDocPath.split("/")[1] // Path is: teachers/{teacherId}/courses/{courseId}
        } else {
            ""
        }

        val enrollmentData = hashMapOf(
            "studentId" to studentId,
            "studentName" to (studentName ?: ""),
            "courseCode" to course.code,
            "courseName" to course.name,
            "instructor" to course.instructor,
            "instituteEmail" to course.instituteEmail,
            "semester" to fullSemester,
            "status" to "current",
            "courseId" to courseId,
            "teacherId" to teacherId,
            "enrolledAt" to FieldValue.serverTimestamp()
        )

        // 1) Write enrollment under the student
        enrollmentRef.set(enrollmentData)
            .addOnSuccessListener {
                // 2) Create enrolled student document in teacher's course
                if (courseSnapshots != null && !courseSnapshots.isEmpty) {
                    val courseDoc = courseSnapshots.documents[0]
                    val courseRef = courseDoc.reference
                    
                    // Create enrolled student document in teacher's course
                    val enrolledStudentRef = courseRef.collection("enrolledStudents").document(studentId)
                    val enrolledStudentData = hashMapOf(
                        "studentId" to studentId,
                        "studentName" to (studentName ?: ""),
                        "enrolledAt" to FieldValue.serverTimestamp(),
                        "semester" to fullSemester,
                        "status" to "active"
                    )
                    
                    enrolledStudentRef.set(enrolledStudentData)
                        .addOnSuccessListener {
                            // Count actual enrolled students and update studentsCount
                            courseRef.collection("enrolledStudents").get()
                                .addOnSuccessListener { enrolledSnap ->
                                    val actualCount = enrolledSnap.size()
                                    courseRef.update("studentsCount", actualCount)
                                        .addOnSuccessListener {
                                            Toast.makeText(this, "Successfully enrolled in ${course.name}!", Toast.LENGTH_LONG).show()
                                            
                                            // Send enrollment notification to teacher
                                            sendEnrollmentNotificationToTeacher(teacherId, studentName ?: "Unknown Student", course.name, course.code)
                                            
                                            navigateAfterEnroll()
                                        }
                                        .addOnFailureListener { e ->
                                            Toast.makeText(this, "Enrollment saved but failed to update count: ${e.message}", Toast.LENGTH_LONG).show()
                                            navigateAfterEnroll()
                                        }
                                }
                                .addOnFailureListener { e ->
                                    Toast.makeText(this, "Enrollment saved but failed to count students: ${e.message}", Toast.LENGTH_LONG).show()
                                    navigateAfterEnroll()
                                }
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Failed to create enrolled student record: ${e.message}", Toast.LENGTH_LONG).show()
                            navigateAfterEnroll()
                        }
                } else {
                    Toast.makeText(this, "Warning: No teacher course found for ${course.name}. Enrollment saved but teacher data not updated.", Toast.LENGTH_LONG).show()
                    navigateAfterEnroll()
                }
            }
            .addOnFailureListener { e ->
                enrollButton.isEnabled = true
                enrollButton.text = "Enroll"
                Toast.makeText(this, "Enrollment failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun navigateAfterEnroll() {
        enrollButton.isEnabled = true
        enrollButton.text = "Enroll"
        setResult(RESULT_OK) // Signal that enrollment was successful
        finish()
    }

    private fun loadAvailableCourses() {
        val coursesList = findViewById<android.widget.TextView>(R.id.available_courses_list)
        val loading = findViewById<android.widget.ProgressBar>(R.id.courses_loading)
        
        loading.visibility = android.view.View.VISIBLE
        
        // Get all teachers and their courses
        db.collection("teachers").get()
            .addOnSuccessListener { teachersSnap ->
                val coursesText = StringBuilder()
                
                if (teachersSnap.isEmpty) {
                    coursesList.text = "No courses available"
                    loading.visibility = android.view.View.GONE
                    return@addOnSuccessListener
                }
                
                var teacherCount = 0
                val totalTeachers = teachersSnap.size()
                
                teachersSnap.documents.forEach { teacherDoc ->
                    val teacherName = teacherDoc.getString("name") ?: "Unknown"
                    val teacherEmail = teacherDoc.getString("systemEmail") ?: ""
                    
                    db.collection("teachers").document(teacherDoc.id)
                        .collection("courses")
                        .get()
                        .addOnSuccessListener { coursesSnap ->
                            if (!coursesSnap.isEmpty) {
                                coursesText.append("$teacherName ($teacherEmail):\n")
                                coursesSnap.documents.forEach { courseDoc ->
                                    val courseName = courseDoc.getString("title") ?: ""
                                    val courseCode = courseDoc.getString("code") ?: ""
                                    
                                    // Get term and year separately, then combine them
                                    val term = courseDoc.getString("term") ?: ""
                                    val year = courseDoc.getString("year") ?: ""
                                    
                                    val semesterInfo = if (term.isNotBlank() && year.isNotBlank()) {
                                        "$term $year"
                                    } else if (term.isNotBlank()) {
                                        term
                                    } else {
                                        "Current"
                                    }
                                    
                                    coursesText.append("  • $courseName ($courseCode) - $semesterInfo\n")
                                }
                                coursesText.append("\n")
                            }
                            
                            teacherCount++
                            if (teacherCount == totalTeachers) {
                                loading.visibility = android.view.View.GONE
                                if (coursesText.isEmpty()) {
                                    coursesList.text = "No courses available"
                                } else {
                                    coursesList.text = coursesText.toString()
                                }
                            }
                        }
                        .addOnFailureListener {
                            teacherCount++
                            if (teacherCount == totalTeachers) {
                                loading.visibility = android.view.View.GONE
                                coursesList.text = "Failed to load courses"
                            }
                        }
                }
            }
            .addOnFailureListener {
                loading.visibility = android.view.View.GONE
                coursesList.text = "Failed to load available courses"
            }
    }
    
    private fun sendEnrollmentNotificationToTeacher(teacherId: String, studentName: String, courseName: String, courseCode: String) {
        if (teacherId.isEmpty()) return
        
        // Send FCM notification to teacher
        FCMNotificationHelper.sendNotificationViaFirebase(
            teacherId = teacherId,
            title = "New Student Enrollment",
            message = "$studentName enrolled in $courseName ($courseCode)",
            type = "student_enrolled",
            courseName = courseName
        )
        
        android.util.Log.d("EnrollCourse", "Student enrollment notification sent to teacher")
    }
    
    data class Course(
        val name: String,
        val code: String,
        val instructor: String,
        val instituteEmail: String
    )
}
