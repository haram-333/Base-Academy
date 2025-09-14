package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.Timestamp
import java.util.*

class PendingAssignmentsActivity : AppCompatActivity() {
    
    private lateinit var db: FirebaseFirestore
    private lateinit var session: SessionManager
    private lateinit var inflater: LayoutInflater
    
    private lateinit var loadingContainer: LinearLayout
    private lateinit var emptyContainer: LinearLayout
    private lateinit var assignmentsContainer: LinearLayout
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pending_assignments)
        
        initializeViews()
        
        // Initialize swipe refresh
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        swipeRefreshLayout.setOnRefreshListener {
            loadPendingAssignments()
        }
        
        loadPendingAssignments()
    }
    
    private fun initializeViews() {
        db = FirebaseFirestore.getInstance()
        session = SessionManager(this)
        inflater = LayoutInflater.from(this)
        
        loadingContainer = findViewById(R.id.loading_container)
        emptyContainer = findViewById(R.id.empty_container)
        assignmentsContainer = findViewById(R.id.assignments_container)
    }
    
    
    private fun loadPendingAssignments() {
        val studentId = session.getUserId()
        
        if (studentId.isNullOrBlank()) {
            showEmptyState()
            return
        }
        
        showLoadingState()
        
        // Get all enrolled courses first
        db.collection("students").document(studentId)
            .collection("enrollments")
            .get()
            .addOnSuccessListener { enrollmentsSnap ->
                if (enrollmentsSnap.isEmpty) {
                    showEmptyState()
                    return@addOnSuccessListener
                }
                
                val assignments = mutableListOf<AssignmentData>()
                var completedQueries = 0
                val totalQueries = enrollmentsSnap.size()
                
                for (enrollment in enrollmentsSnap.documents) {
                    val courseName = enrollment.getString("courseName") ?: ""
                    val instructor = enrollment.getString("instructor") ?: ""
                    
                    // Find the teacher and get assignments for this course
                    db.collection("teachers")
                        .whereEqualTo("name", instructor)
                        .get()
                        .addOnSuccessListener { teachersSnap ->
                            if (!teachersSnap.isEmpty) {
                                val teacherDoc = teachersSnap.documents[0]
                                val teacherId = teacherDoc.id
                                
                                // Get assignments for this course
                                db.collection("teachers").document(teacherId)
                                    .collection("courses")
                                    .whereEqualTo("title", courseName)
                                    .get()
                                    .addOnSuccessListener { coursesSnap ->
                                        if (!coursesSnap.isEmpty) {
                                            val courseDoc = coursesSnap.documents[0]
                                            val courseId = courseDoc.id
                                            
                                            // Get assignments for this course
                                            db.collection("teachers").document(teacherId)
                                                .collection("courses").document(courseId)
                                                .collection("assignments")
                                                .get()
                                                .addOnSuccessListener { assignmentsSnap ->
                                                    // Check each assignment to see if student has already submitted
                                                    var assignmentProcessed = 0
                                                    val totalAssignments = assignmentsSnap.documents.size
                                                    
                                                    if (totalAssignments == 0) {
                                                        completedQueries++
                                                        if (completedQueries == totalQueries) {
                                                            if (assignments.isEmpty()) {
                                                                showEmptyState()
                                                            } else {
                                                                showAssignments(assignments)
                                                            }
                                                        }
                                                        return@addOnSuccessListener
                                                    }
                                                    
                                                    // Sort assignments by creation date (newest first) to match other activities
                                                    val sortedAssignments = assignmentsSnap.documents.sortedByDescending { doc ->
                                                        doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now()
                                                    }
                                                    
                                                    for (assignment in sortedAssignments) {
                                                        val title = assignment.getString("title") ?: "Untitled Assignment"
                                                        val description = assignment.getString("description") ?: "No description available"
                                                        val dueDateTimestamp = assignment.getTimestamp("dueDate")
                                                        val assignmentIndex = sortedAssignments.indexOf(assignment)
                                                        
                                                        // Check if this assignment has been submitted by the current student
                                                        db.collection("assignmentSubmissions")
                                                            .whereEqualTo("studentId", studentId)
                                                            .whereEqualTo("teacherId", teacherId)
                                                            .whereEqualTo("courseId", courseId)
                                                            .whereEqualTo("assignmentIndex", assignmentIndex)
                                                            .whereEqualTo("assignmentTitle", title)
                                                            .get()
                                                            .addOnSuccessListener { submissionSnap ->
                                                                assignmentProcessed++
                                                                
                                                                val dueDateString = if (dueDateTimestamp != null) {
                                                                    val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                                    val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                                                                    val dateStr = dateFormat.format(dueDateTimestamp.toDate())
                                                                    val timeStr = timeFormat.format(dueDateTimestamp.toDate())
                                                                    "$dateStr at $timeStr"
                                                                } else {
                                                                    "No due date"
                                                                }
                                                                
                                                                // Check if assignment is overdue (for unsubmitted assignments)
                                                                val isOverdue = submissionSnap.isEmpty && isAssignmentOverdue(dueDateTimestamp)
                                                                
                                                                // Determine submission status
                                                                val isSubmitted = !submissionSnap.isEmpty
                                                                val isLate = false // Not using late logic anymore
                                                                val submissionId = if (isSubmitted) submissionSnap.documents[0].id else ""
                                                                
                                                                // Get submission time if submitted
                                                                val submissionTime = if (isSubmitted) {
                                                                    val submittedAt = submissionSnap.documents[0].getTimestamp("submittedAt")
                                                                    if (submittedAt != null) {
                                                                        val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                                        val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                                                                        val dateStr = dateFormat.format(submittedAt.toDate())
                                                                        val timeStr = timeFormat.format(submittedAt.toDate())
                                                                        "$dateStr at $timeStr"
                                                                    } else {
                                                                        "Unknown"
                                                                    }
                                                                } else {
                                                                    dueDateString
                                                                }
                                                                
                                                                val assignmentData = AssignmentData(
                                                                    title = title,
                                                                    description = description,
                                                                    dueDate = if (isSubmitted) submissionTime else dueDateString,
                                                                    type = assignment.getString("type") ?: "Assignment",
                                                                    courseName = courseName,
                                                                    instructor = instructor,
                                                                    isOverdue = isOverdue,
                                                                    teacherId = teacherId,
                                                                    courseId = courseId,
                                                                    assignmentIndex = assignmentIndex,
                                                                    isSubmitted = isSubmitted,
                                                                    isLate = isLate,
                                                                    submissionId = submissionId,
                                                                    submissionTime = submissionTime
                                                                )
                                                                assignments.add(assignmentData)
                                                                
                                                                // Check if all assignments for this course are processed
                                                                if (assignmentProcessed == totalAssignments) {
                                                                    completedQueries++
                                                                    if (completedQueries == totalQueries) {
                                                                        if (assignments.isEmpty()) {
                                                                            showEmptyState()
                                                                        } else {
                                                                            showAssignments(assignments)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            .addOnFailureListener {
                                                                assignmentProcessed++
                                                                // On failure, assume not submitted and add the assignment
                                                                val dueDateString = if (dueDateTimestamp != null) {
                                                                    val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                                    val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                                                                    val dateStr = dateFormat.format(dueDateTimestamp.toDate())
                                                                    val timeStr = timeFormat.format(dueDateTimestamp.toDate())
                                                                    "$dateStr at $timeStr"
                                                                } else {
                                                                    "No due date"
                                                                }
                                                                
                                                                val isOverdue = isAssignmentOverdue(dueDateTimestamp)
                                                                
                                                                val assignmentData = AssignmentData(
                                                                    title = title,
                                                                    description = description,
                                                                    dueDate = dueDateString,
                                                                    type = assignment.getString("type") ?: "Assignment",
                                                                    courseName = courseName,
                                                                    instructor = instructor,
                                                                    isOverdue = isOverdue,
                                                                    teacherId = teacherId,
                                                                    courseId = courseId,
                                                                    assignmentIndex = assignmentIndex,
                                                                    isSubmitted = false,
                                                                    isLate = false,
                                                                    submissionId = "",
                                                                    submissionTime = dueDateString
                                                                )
                                                                assignments.add(assignmentData)
                                                                
                                                                if (assignmentProcessed == totalAssignments) {
                                                                    completedQueries++
                                                                    if (completedQueries == totalQueries) {
                                                                        if (assignments.isEmpty()) {
                                                                            showEmptyState()
                                                                        } else {
                                                                            showAssignments(assignments)
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    completedQueries++
                                                    if (completedQueries == totalQueries) {
                                                        if (assignments.isEmpty()) {
                                                            showEmptyState()
                                                        } else {
                                                            showAssignments(assignments)
                                                        }
                                                    }
                                                }
                                        } else {
                                            completedQueries++
                                            if (completedQueries == totalQueries) {
                                                if (assignments.isEmpty()) {
                                                    showEmptyState()
                                                } else {
                                                    showAssignments(assignments)
                                                }
                                            }
                                        }
                                    }
                                    .addOnFailureListener {
                                        completedQueries++
                                        if (completedQueries == totalQueries) {
                                            if (assignments.isEmpty()) {
                                                showEmptyState()
                                            } else {
                                                showAssignments(assignments)
                                            }
                                        }
                                    }
                            } else {
                                completedQueries++
                                if (completedQueries == totalQueries) {
                                    if (assignments.isEmpty()) {
                                        showEmptyState()
                                    } else {
                                        showAssignments(assignments)
                                    }
                                }
                            }
                        }
                        .addOnFailureListener {
                            completedQueries++
                            if (completedQueries == totalQueries) {
                                if (assignments.isEmpty()) {
                                    showEmptyState()
                                } else {
                                    showAssignments(assignments)
                                }
                            }
                        }
                }
            }
            .addOnFailureListener {
                showEmptyState()
            }
    }
    
    private fun showLoadingState() {
        loadingContainer.visibility = View.VISIBLE
        emptyContainer.visibility = View.GONE
        assignmentsContainer.visibility = View.GONE
    }
    
    private fun showEmptyState() {
        loadingContainer.visibility = View.GONE
        emptyContainer.visibility = View.VISIBLE
        assignmentsContainer.visibility = View.GONE
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun showAssignments(assignments: List<AssignmentData>) {
        loadingContainer.visibility = View.GONE
        emptyContainer.visibility = View.GONE
        assignmentsContainer.visibility = View.VISIBLE
        
        // Clear existing assignments
        assignmentsContainer.removeAllViews()
        
        // Add each assignment
        for (assignment in assignments) {
            val assignmentView = createAssignmentView(assignment)
            assignmentsContainer.addView(assignmentView)
        }
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun createAssignmentView(assignment: AssignmentData): View {
        val assignmentView = inflater.inflate(R.layout.assignment_item, null) as LinearLayout
        
        val titleView = assignmentView.findViewById<TextView>(R.id.assignment_title)
        val courseView = assignmentView.findViewById<TextView>(R.id.course_name)
        val dueDateView = assignmentView.findViewById<TextView>(R.id.due_date)
        val descriptionView = assignmentView.findViewById<TextView>(R.id.assignment_description)
        val instructorView = assignmentView.findViewById<TextView>(R.id.instructor_name)
        val typeView = assignmentView.findViewById<TextView>(R.id.assignment_type)
        
        titleView.text = assignment.title
        courseView.text = assignment.courseName
        descriptionView.text = assignment.description
        instructorView.text = "Instructor: ${assignment.instructor}"
        typeView.text = assignment.type
        
        // Set status indicators based on submission status
        if (assignment.isSubmitted) {
            dueDateView.text = "SUBMITTED - ${assignment.submissionTime}"
            dueDateView.setTextColor(resources.getColor(android.R.color.white, theme))
            dueDateView.setBackgroundResource(R.drawable.submitted_badge)
            dueDateView.setPadding(16, 8, 16, 8)
        } else {
            dueDateView.text = "NOT SUBMITTED"
            dueDateView.setTextColor(resources.getColor(android.R.color.white, theme))
            dueDateView.setBackgroundResource(R.drawable.overdue_badge)
            dueDateView.setPadding(16, 8, 16, 8)
        }
        
        // Add click listener to navigate to assignment submission
        assignmentView.setOnClickListener {
            val intent = Intent(this, AssignmentSubmissionActivity::class.java)
            intent.putExtra("assignment_title", assignment.title)
            intent.putExtra("assignment_due_date", assignment.dueDate)
            intent.putExtra("course_name", assignment.courseName)
            intent.putExtra("assignment_index", assignment.assignmentIndex)
            intent.putExtra("student_id", session.getUserId() ?: "")
            intent.putExtra("student_name", session.getUserName() ?: "")
            intent.putExtra("teacher_id", assignment.teacherId)
            intent.putExtra("course_id", assignment.courseId)
            
            if (assignment.isSubmitted) {
                // Assignment already submitted - open in edit mode
                intent.putExtra("is_edit_mode", true)
                intent.putExtra("submission_id", assignment.submissionId)
            } else {
                // New submission
                intent.putExtra("is_edit_mode", false)
            }
            
            startActivity(intent)
        }
        
        return assignmentView
    }
    
    private fun isAssignmentOverdue(dueDateTimestamp: Timestamp?): Boolean {
        if (dueDateTimestamp == null) return false
        
        val currentTime = Calendar.getInstance().time
        val dueTime = dueDateTimestamp.toDate()
        
        return currentTime.after(dueTime)
    }
    
    data class AssignmentData(
        val title: String,
        val description: String,
        val dueDate: String,
        val type: String,
        val courseName: String,
        val instructor: String,
        val isOverdue: Boolean = false,
        val teacherId: String = "",
        val courseId: String = "",
        val assignmentIndex: Int = 0,
        val isSubmitted: Boolean = false,
        val isLate: Boolean = false,
        val submissionId: String = "",
        val submissionTime: String = ""
    )
}
