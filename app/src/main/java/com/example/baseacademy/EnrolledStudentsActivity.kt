package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class EnrolledStudentsActivity : AppCompatActivity() {
    
    private val db = FirebaseFirestore.getInstance()
    private lateinit var courseId: String
    private lateinit var teacherId: String
    private lateinit var courseName: String
    private lateinit var courseCode: String
    
    private lateinit var loadingContainer: LinearLayout
    private lateinit var emptyContainer: LinearLayout
    private lateinit var studentsContainer: LinearLayout
    private lateinit var studentsCountView: TextView
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_enrolled_students)
        
        // Get course data from intent
        courseId = intent.getStringExtra("courseId") ?: ""
        teacherId = intent.getStringExtra("teacherId") ?: ""
        courseName = intent.getStringExtra("courseName") ?: ""
        courseCode = intent.getStringExtra("courseCode") ?: ""
        
        if (courseId.isEmpty() || teacherId.isEmpty()) {
            Toast.makeText(this, "Invalid course data", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        
        setupViews()
        setupClickListeners()
        loadEnrolledStudents()
    }
    
    private fun setupViews() {
        loadingContainer = findViewById(R.id.loading_container)
        emptyContainer = findViewById(R.id.empty_container)
        studentsContainer = findViewById(R.id.students_container)
        studentsCountView = findViewById(R.id.students_count)
        
        // Set course info
        findViewById<TextView>(R.id.course_name).text = courseName
        findViewById<TextView>(R.id.course_code).text = courseCode
    }
    
    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.back_button).setOnClickListener {
            finish()
        }
    }
    
    private fun loadEnrolledStudents() {
        showLoadingState()
        
        val courseRef = db.collection("teachers").document(teacherId)
            .collection("courses").document(courseId)
        
        // Listen to enrolled students collection
        courseRef.collection("enrolledStudents")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    showErrorState("Failed to load students: ${e.message}")
                    return@addSnapshotListener
                }
                
                if (snapshot != null) {
                    val students = snapshot.documents
                    updateStudentsCount(students.size)
                    
                    if (students.isEmpty()) {
                        showEmptyState()
                    } else {
                        showStudents(students)
                    }
                }
            }
    }
    
    private fun showLoadingState() {
        loadingContainer.visibility = View.VISIBLE
        emptyContainer.visibility = View.GONE
        studentsContainer.visibility = View.GONE
    }
    
    private fun showEmptyState() {
        loadingContainer.visibility = View.GONE
        emptyContainer.visibility = View.VISIBLE
        studentsContainer.visibility = View.GONE
    }
    
    private fun showErrorState(message: String) {
        loadingContainer.visibility = View.GONE
        emptyContainer.visibility = View.VISIBLE
        studentsContainer.visibility = View.GONE
        
        // Update empty state message to show error
        findViewById<TextView>(R.id.empty_container).findViewById<TextView>(android.R.id.text1)?.text = message
    }
    
    private fun showStudents(students: List<com.google.firebase.firestore.DocumentSnapshot>) {
        loadingContainer.visibility = View.GONE
        emptyContainer.visibility = View.GONE
        studentsContainer.visibility = View.VISIBLE
        
        // Clear existing views
        studentsContainer.removeAllViews()
        
        // Add student items
        students.forEach { studentDoc ->
            val studentItem = createStudentItem(studentDoc)
            studentsContainer.addView(studentItem)
        }
    }
    
    private fun createStudentItem(studentDoc: com.google.firebase.firestore.DocumentSnapshot): View {
        val inflater = LayoutInflater.from(this)
        val studentItem = inflater.inflate(R.layout.student_item, null)
        
        val studentName = studentDoc.getString("studentName") ?: "Unknown"
        val studentId = studentDoc.getString("studentId") ?: "Unknown"
        val enrolledAt = studentDoc.getTimestamp("enrolledAt")
        
        // Set student info
        studentItem.findViewById<TextView>(R.id.student_name).text = studentName
        studentItem.findViewById<TextView>(R.id.student_id).text = studentId
        
        // Format enrolled date
        val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        val enrolledDate = if (enrolledAt != null) {
            dateFormat.format(enrolledAt.toDate())
        } else {
            "Unknown"
        }
        studentItem.findViewById<TextView>(R.id.enrolled_date).text = "Enrolled: $enrolledDate"
        
        // Set up remove button
        val removeButton = studentItem.findViewById<Button>(R.id.remove_button)
        removeButton.setOnClickListener {
            showRemoveConfirmation(studentName, studentId, studentDoc.id)
        }
        
        return studentItem
    }
    
    private fun showRemoveConfirmation(studentName: String, studentId: String, enrolledStudentDocId: String) {
        AlertDialog.Builder(this)
            .setTitle("Remove Student")
            .setMessage("Are you sure you want to remove $studentName from this course?")
            .setPositiveButton("Remove") { _, _ ->
                removeStudent(studentId, enrolledStudentDocId)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun removeStudent(studentId: String, enrolledStudentDocId: String) {
        val courseRef = db.collection("teachers").document(teacherId)
            .collection("courses").document(courseId)
        
        // Remove from teacher's enrolledStudents collection
        courseRef.collection("enrolledStudents").document(enrolledStudentDocId)
            .delete()
            .addOnSuccessListener {
                // Remove from student's enrollments collection
                db.collection("students").document(studentId)
                    .collection("enrollments")
                    .whereEqualTo("courseCode", courseCode)
                    .whereEqualTo("status", "current")
                    .get()
                    .addOnSuccessListener { enrollmentSnap ->
                        if (!enrollmentSnap.isEmpty) {
                            val enrollmentDoc = enrollmentSnap.documents[0]
                            enrollmentDoc.reference.delete()
                                .addOnSuccessListener {
                                    Toast.makeText(this, "Student removed successfully", Toast.LENGTH_SHORT).show()
                                }
                                .addOnFailureListener { e ->
                                    Toast.makeText(this, "Failed to remove from student's enrollments: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                        }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to find student enrollment: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to remove student: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
    
    private fun updateStudentsCount(count: Int) {
        studentsCountView.text = "$count Student${if (count != 1) "s" else ""} Enrolled"
    }
}
