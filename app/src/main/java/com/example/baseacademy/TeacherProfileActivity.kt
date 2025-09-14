package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ProgressBar
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.appcompat.app.AppCompatActivity

class TeacherProfileActivity : AppCompatActivity() {
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    private var coursesListener: ListenerRegistration? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_profile)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        loadTeacherProfile()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun setupClickListeners() {
        val logoutButton = findViewById<Button>(R.id.btn_logout)
        logoutButton.setOnClickListener {
            // Clear session data
            val sessionManager = SessionManager(this)
            sessionManager.clearSession()
            
            // Navigate back to role selection page and clear entire back stack
            val intent = Intent(this, RoleSelectionActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
        
        // Set up students enrolled card click listener
        val studentsEnrolledCard = findViewById<LinearLayout>(R.id.students_enrolled_card)
        studentsEnrolledCard.setOnClickListener {
            showAllEnrolledStudentsPopup()
        }
    }
    
    private fun setupBottomNavigation() {
        val bottomNav = findViewById<LinearLayout>(R.id.bottom_nav)
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Courses button
        val coursesBtn = bottomNav.getChildAt(1) as LinearLayout
        coursesBtn.setOnClickListener {
            val intent = Intent(this, TeacherAllCoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Discussions button
        val discussionsBtn = bottomNav.getChildAt(2) as LinearLayout
        discussionsBtn.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            startActivity(intent)
        }
        
        // Notifications button
        val notificationsBtn = bottomNav.getChildAt(3) as LinearLayout
        notificationsBtn.setOnClickListener {
            val intent = Intent(this, TeacherNotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        // Profile button (current activity - do nothing)
        val profileBtn = bottomNav.getChildAt(4) as LinearLayout
        // No action needed as we're already on profile page
    }

    private fun loadTeacherProfile() {
        val nameView = findViewById<TextView>(R.id.tvName)
        val teacherIdView = findViewById<TextView>(R.id.tvTeacherId)
        val joinedView = findViewById<TextView>(R.id.tvJoined)
        val loading = findViewById<ProgressBar>(R.id.loading)
        val errorText = findViewById<TextView>(R.id.errorText)

        loading.visibility = android.view.View.VISIBLE
        errorText.visibility = android.view.View.GONE

        val session = SessionManager(this)
        val teacherId = session.getUserId()

        if (teacherId.isNullOrBlank()) {
            loading.visibility = android.view.View.GONE
            errorText.visibility = android.view.View.VISIBLE
            errorText.text = "Missing session. Please login again."
            return
        }

        // Set teacher ID from session immediately
        teacherIdView.text = teacherId

        val teacherRef = db.collection("teachers").document(teacherId)
        teacherRef.get()
            .addOnSuccessListener { doc ->
                loading.visibility = android.view.View.GONE
                if (doc != null && doc.exists()) {
                    val name = doc.getString("name") ?: session.getUserName() ?: "Teacher"
                    val createdAtAny = doc.get("createdAt")
                    val createdAtMs: Long? = when (createdAtAny) {
                        is Number -> createdAtAny.toLong()
                        is Timestamp -> createdAtAny.toDate().time
                        is String -> createdAtAny.toLongOrNull()
                        else -> null
                    }
                    val year = SimpleDateFormat("yyyy", Locale.getDefault()).format(Date(createdAtMs ?: System.currentTimeMillis()))
                    nameView.text = name
                    joinedView.text = "Joined $year"
                } else {
                    errorText.visibility = android.view.View.VISIBLE
                    errorText.text = "Profile not found."
                }
            }
            .addOnFailureListener { e ->
                loading.visibility = android.view.View.GONE
                errorText.visibility = android.view.View.VISIBLE
                errorText.text = e.message ?: "Failed to load profile"
            }

        // Listen for dynamic courses count
        val coursesCountView = findViewById<TextView>(R.id.tvCoursesCount)
        coursesListener?.remove()
        coursesListener = teacherRef.collection("courses")
            .addSnapshotListener { snap, _ ->
                val count = snap?.size() ?: 0
                coursesCountView.text = count.toString()
                
                // Also load students enrolled count when courses change
                loadStudentsEnrolledCount(teacherId)
            }
        
        // Load students enrolled count
        loadStudentsEnrolledCount(teacherId)
    }
    
    private fun loadStudentsEnrolledCount(teacherId: String) {
        val studentsCountView = findViewById<TextView>(R.id.tvStudentsEnrolledCount)
        val loadingIndicator = findViewById<ProgressBar>(R.id.loading_students_count)
        
        // Show loading indicator
        loadingIndicator.visibility = android.view.View.VISIBLE
        
        // Get all courses for this teacher and sum up the studentsCount
        db.collection("teachers").document(teacherId)
            .collection("courses")
            .get()
            .addOnSuccessListener { snap ->
                var totalStudents = 0
                snap?.documents?.forEach { courseDoc ->
                    val studentsCount = courseDoc.getLong("studentsCount") ?: 0
                    totalStudents += studentsCount.toInt()
                }
                
                // Hide loading indicator and update count
                loadingIndicator.visibility = android.view.View.GONE
                studentsCountView.text = totalStudents.toString()
            }
            .addOnFailureListener {
                // Hide loading indicator and show error
                loadingIndicator.visibility = android.view.View.GONE
                studentsCountView.text = "0"
            }
    }

    private fun showAllEnrolledStudentsPopup() {
        val session = SessionManager(this)
        val teacherId = session.getUserId()
        
        if (teacherId.isNullOrBlank()) {
            android.widget.Toast.makeText(this, "Teacher data not available", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        
        val popupView = LayoutInflater.from(this).inflate(R.layout.popup_all_enrolled_students, null)
        val popup = android.widget.PopupWindow(
            popupView,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            true
        )
        
        // Set up popup components
        val loadingContainer = popupView.findViewById<LinearLayout>(R.id.loading_container)
        val emptyContainer = popupView.findViewById<LinearLayout>(R.id.empty_container)
        val studentsContainer = popupView.findViewById<LinearLayout>(R.id.students_container)
        val closeButton = popupView.findViewById<ImageView>(R.id.close_button)
        
        // Close button listener
        closeButton.setOnClickListener {
            popup.dismiss()
        }
        
        // Show popup
        popup.showAtLocation(findViewById(android.R.id.content), android.view.Gravity.CENTER, 0, 0)
        
        // Load all enrolled students
        loadAllEnrolledStudents(teacherId, loadingContainer, emptyContainer, studentsContainer, popup)
    }
    
    private fun loadAllEnrolledStudents(
        teacherId: String,
        loadingContainer: LinearLayout,
        emptyContainer: LinearLayout,
        studentsContainer: LinearLayout,
        popup: android.widget.PopupWindow
    ) {
        loadingContainer.visibility = android.view.View.VISIBLE
        emptyContainer.visibility = android.view.View.GONE
        studentsContainer.visibility = android.view.View.GONE
        
        // Get all courses for this teacher
        db.collection("teachers").document(teacherId)
            .collection("courses")
            .get()
            .addOnSuccessListener { coursesSnap ->
                if (coursesSnap.isEmpty) {
                    showEmptyState(loadingContainer, emptyContainer, studentsContainer)
                    return@addOnSuccessListener
                }
                
                val allStudents = mutableListOf<Pair<com.google.firebase.firestore.DocumentSnapshot, String>>()
                var completedQueries = 0
                val totalCourses = coursesSnap.size()
                
                coursesSnap.documents.forEach { courseDoc ->
                    val courseName = courseDoc.getString("title") ?: "Unknown Course"
                    courseDoc.reference.collection("enrolledStudents")
                        .get()
                        .addOnSuccessListener { studentsSnap ->
                            studentsSnap.documents.forEach { studentDoc ->
                                allStudents.add(Pair(studentDoc, courseName))
                            }
                            completedQueries++
                            
                            if (completedQueries == totalCourses) {
                                showStudentsList(allStudents, loadingContainer, emptyContainer, studentsContainer, popup)
                            }
                        }
                        .addOnFailureListener {
                            completedQueries++
                            if (completedQueries == totalCourses) {
                                showStudentsList(allStudents, loadingContainer, emptyContainer, studentsContainer, popup)
                            }
                        }
                }
            }
            .addOnFailureListener {
                showEmptyState(loadingContainer, emptyContainer, studentsContainer)
            }
    }
    
    private fun showEmptyState(
        loadingContainer: LinearLayout,
        emptyContainer: LinearLayout,
        studentsContainer: LinearLayout
    ) {
        loadingContainer.visibility = android.view.View.GONE
        emptyContainer.visibility = android.view.View.VISIBLE
        studentsContainer.visibility = android.view.View.GONE
    }
    
    private fun showStudentsList(
        students: List<Pair<com.google.firebase.firestore.DocumentSnapshot, String>>,
        loadingContainer: LinearLayout,
        emptyContainer: LinearLayout,
        studentsContainer: LinearLayout,
        popup: android.widget.PopupWindow
    ) {
        loadingContainer.visibility = android.view.View.GONE
        emptyContainer.visibility = android.view.View.GONE
        studentsContainer.visibility = android.view.View.VISIBLE
        
        // Clear existing views
        studentsContainer.removeAllViews()
        
        if (students.isEmpty()) {
            showEmptyState(loadingContainer, emptyContainer, studentsContainer)
            return
        }
        
        // Add student items
        students.forEach { (studentDoc, courseName) ->
            val studentItem = createStudentItemWithCourse(studentDoc, courseName, popup)
            studentsContainer.addView(studentItem)
        }
    }
    
    private fun createStudentItemWithCourse(
        studentDoc: com.google.firebase.firestore.DocumentSnapshot,
        courseName: String,
        popup: android.widget.PopupWindow
    ): View {
        val inflater = LayoutInflater.from(this)
        val studentItem = inflater.inflate(R.layout.student_item_with_course, null)
        
        val studentName = studentDoc.getString("studentName") ?: "Unknown"
        val studentId = studentDoc.getString("studentId") ?: "Unknown"
        val enrolledAt = studentDoc.getTimestamp("enrolledAt")
        
        // Set student info
        studentItem.findViewById<TextView>(R.id.student_name).text = studentName
        studentItem.findViewById<TextView>(R.id.student_id).text = studentId
        studentItem.findViewById<TextView>(R.id.course_name).text = courseName
        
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
            showRemoveConfirmation(studentName, studentId, studentDoc.id, courseName, popup)
        }
        
        return studentItem
    }
    
    private fun showRemoveConfirmation(
        studentName: String,
        studentId: String,
        enrolledStudentDocId: String,
        courseName: String,
        popup: android.widget.PopupWindow
    ) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Remove Student")
            .setMessage("Are you sure you want to remove $studentName from $courseName?")
            .setPositiveButton("Remove") { _, _ ->
                removeStudentFromCourse(studentId, enrolledStudentDocId, courseName, popup)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun removeStudentFromCourse(
        studentId: String,
        enrolledStudentDocId: String,
        courseName: String,
        popup: android.widget.PopupWindow
    ) {
        val session = SessionManager(this)
        val teacherId = session.getUserId() ?: ""
        
        // Find the course document
        db.collection("teachers").document(teacherId)
            .collection("courses")
            .whereEqualTo("title", courseName)
            .get()
            .addOnSuccessListener { courseSnap ->
                if (!courseSnap.isEmpty) {
                    val courseDoc = courseSnap.documents[0]
                    val courseRef = courseDoc.reference
                    
                    // Remove from teacher's enrolledStudents collection
                    courseRef.collection("enrolledStudents").document(enrolledStudentDocId)
                        .delete()
                        .addOnSuccessListener {
                            // Remove from student's enrollments collection
                            db.collection("students").document(studentId)
                                .collection("enrollments")
                                .whereEqualTo("courseName", courseName)
                                .whereEqualTo("status", "current")
                                .get()
                                .addOnSuccessListener { enrollmentSnap ->
                                    if (!enrollmentSnap.isEmpty) {
                                        val enrollmentDoc = enrollmentSnap.documents[0]
                                        enrollmentDoc.reference.delete()
                                            .addOnSuccessListener {
                                                android.widget.Toast.makeText(this, "Student removed successfully", android.widget.Toast.LENGTH_SHORT).show()
                                                // Refresh the popup
                                                popup.dismiss()
                                                showAllEnrolledStudentsPopup()
                                                // Update the count on the main page
                                                loadStudentsEnrolledCount(teacherId)
                                            }
                                            .addOnFailureListener { e ->
                                                android.widget.Toast.makeText(this, "Failed to remove from student's enrollments: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                                            }
                                    }
                                }
                                .addOnFailureListener { e ->
                                    android.widget.Toast.makeText(this, "Failed to find student enrollment: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                                }
                        }
                        .addOnFailureListener { e ->
                            android.widget.Toast.makeText(this, "Failed to remove student: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
                        }
                }
            }
            .addOnFailureListener { e ->
                android.widget.Toast.makeText(this, "Failed to find course: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            }
    }

    override fun onStop() {
        super.onStop()
        coursesListener?.remove()
        coursesListener = null
    }
}
