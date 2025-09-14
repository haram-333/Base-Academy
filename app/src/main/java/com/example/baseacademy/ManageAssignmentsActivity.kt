package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class ManageAssignmentsActivity : AppCompatActivity() {
    
    private lateinit var btnBack: ImageButton
    private lateinit var headerTitle: TextView
    private lateinit var courseName: TextView
    private lateinit var assignmentsCount: TextView
    private lateinit var loadingContainer: LinearLayout
    private lateinit var emptyContainer: LinearLayout
    private lateinit var assignmentsListContainer: LinearLayout
    
    private val db = FirebaseFirestore.getInstance()
    private var courseId: String = ""
    private var teacherId: String = ""
    private var courseNameText: String = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_assignments)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get course information from intent
        courseId = intent.getStringExtra("courseId") ?: ""
        teacherId = intent.getStringExtra("teacherId") ?: ""
        courseNameText = intent.getStringExtra("courseName") ?: ""
        
        if (courseId.isEmpty() || teacherId.isEmpty()) {
            Toast.makeText(this, "Course information not available", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        setupClickListeners()
        loadAssignments()
    }
    
    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        headerTitle = findViewById(R.id.headerTitle)
        courseName = findViewById(R.id.courseName)
        assignmentsCount = findViewById(R.id.assignmentsCount)
        loadingContainer = findViewById(R.id.loading_container)
        emptyContainer = findViewById(R.id.empty_container)
        assignmentsListContainer = findViewById(R.id.assignments_list_container)
        
        courseName.text = courseNameText
    }
    
    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }
    }
    
    private fun loadAssignments() {
        showLoadingState()
        
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                hideLoadingState()
                
                if (snapshot.isEmpty) {
                    showEmptyState()
                } else {
                    showAssignments(snapshot.documents)
                }
            }
            .addOnFailureListener { e ->
                hideLoadingState()
                showEmptyState()
                Toast.makeText(this, "Failed to load assignments: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun showLoadingState() {
        loadingContainer.visibility = View.VISIBLE
        emptyContainer.visibility = View.GONE
        assignmentsListContainer.visibility = View.GONE
    }
    
    private fun hideLoadingState() {
        loadingContainer.visibility = View.GONE
    }
    
    private fun showEmptyState() {
        emptyContainer.visibility = View.VISIBLE
        assignmentsListContainer.visibility = View.GONE
        assignmentsCount.text = "0 assignments"
    }
    
    private fun showAssignments(assignments: List<com.google.firebase.firestore.DocumentSnapshot>) {
        emptyContainer.visibility = View.GONE
        assignmentsListContainer.visibility = View.VISIBLE
        assignmentsCount.text = "${assignments.size} assignment${if (assignments.size != 1) "s" else ""}"
        
        assignmentsListContainer.removeAllViews()
        
        assignments.forEachIndexed { index, assignmentDoc ->
            val assignmentView = createAssignmentView(assignmentDoc)
            assignmentsListContainer.addView(assignmentView)
            
            // Add spacing between assignments
            if (index < assignments.size - 1) {
                val spacing = View(this)
                spacing.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    resources.getDimensionPixelSize(R.dimen.module_spacing)
                )
                assignmentsListContainer.addView(spacing)
            }
        }
    }
    
    private fun createAssignmentView(assignmentDoc: com.google.firebase.firestore.DocumentSnapshot): LinearLayout {
        val inflater = LayoutInflater.from(this)
        val assignmentView = inflater.inflate(R.layout.item_manage_assignment, null) as LinearLayout
        
        val assignmentId = assignmentDoc.id
        val title = assignmentDoc.getString("title") ?: "Untitled Assignment"
        val description = assignmentDoc.getString("description") ?: "No description"
        val dueDate = assignmentDoc.getTimestamp("dueDate")
        val createdAt = assignmentDoc.getTimestamp("createdAt")
        
        // Update assignment title
        val titleText = assignmentView.findViewById<TextView>(R.id.assignment_title)
        titleText.text = title
        
        // Update assignment description
        val descriptionText = assignmentView.findViewById<TextView>(R.id.assignment_description)
        descriptionText.text = description
        
        // Update due date
        val dueDateText = assignmentView.findViewById<TextView>(R.id.assignment_due_date)
        dueDateText.text = if (dueDate != null) {
            val date = dueDate.toDate()
            val formatter = java.text.SimpleDateFormat("MMM dd, yyyy 'at' h:mm a", java.util.Locale.getDefault())
            "Due: ${formatter.format(date)}"
        } else {
            "Due: No due date"
        }
        
        // Update creation date
        val dateText = assignmentView.findViewById<TextView>(R.id.assignment_date)
        dateText.text = if (createdAt != null) {
            val date = createdAt.toDate()
            val formatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            "Created: ${formatter.format(date)}"
        } else {
            "Created: Unknown"
        }
        
        // Set up edit button
        val editButton = assignmentView.findViewById<Button>(R.id.btn_edit_assignment)
        editButton.setOnClickListener {
            editAssignment(assignmentId, title, description, dueDate)
        }
        
        // Set up delete button
        val deleteButton = assignmentView.findViewById<Button>(R.id.btn_delete_assignment)
        deleteButton.setOnClickListener {
            deleteAssignment(assignmentId, title)
        }
        
        // Set up view submissions button
        val viewSubmissionsButton = assignmentView.findViewById<Button>(R.id.btn_view_submissions)
        viewSubmissionsButton.setOnClickListener {
            viewSubmissions(assignmentId, title)
        }
        
        return assignmentView
    }
    
    private fun editAssignment(assignmentId: String, currentTitle: String, currentDescription: String, dueDate: com.google.firebase.Timestamp?) {
        val intent = Intent(this, EditAssignmentActivity::class.java)
        intent.putExtra("courseId", courseId)
        intent.putExtra("teacherId", teacherId)
        intent.putExtra("assignmentId", assignmentId)
        intent.putExtra("courseName", courseNameText)
        intent.putExtra("currentTitle", currentTitle)
        intent.putExtra("currentDescription", currentDescription)
        if (dueDate != null) {
            intent.putExtra("currentDueDate", dueDate.toDate().time)
        }
        startActivity(intent)
    }
    
    private fun viewSubmissions(assignmentId: String, assignmentTitle: String) {
        val intent = Intent(this, ViewSubmissionsActivity::class.java)
        intent.putExtra("courseId", courseId)
        intent.putExtra("teacherId", teacherId)
        intent.putExtra("courseName", courseNameText)
        intent.putExtra("assignmentTitle", assignmentTitle)
        startActivity(intent)
    }
    
    private fun deleteAssignment(assignmentId: String, assignmentTitle: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Assignment")
            .setMessage("Are you sure you want to delete \"$assignmentTitle\"? This action cannot be undone and will also delete all student submissions.")
            .setPositiveButton("Delete") { _, _ ->
                performDeleteAssignment(assignmentId, assignmentTitle)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun performDeleteAssignment(assignmentId: String, assignmentTitle: String) {
        // Show loading
        Toast.makeText(this, "Deleting assignment...", Toast.LENGTH_SHORT).show()
        
        // Delete assignment from Firebase
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .document(assignmentId)
            .delete()
            .addOnSuccessListener {
                // Also delete all submissions for this assignment
                deleteAssignmentSubmissions(assignmentId, assignmentTitle)
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to delete assignment: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun deleteAssignmentSubmissions(assignmentId: String, assignmentTitle: String) {
        // Delete all submissions for this assignment
        db.collection("assignmentSubmissions")
            .whereEqualTo("assignmentId", assignmentId)
            .get()
            .addOnSuccessListener { submissions ->
                if (submissions.isEmpty) {
                    // No submissions to delete, just show success message
                    Toast.makeText(this, "Assignment \"$assignmentTitle\" deleted successfully", Toast.LENGTH_SHORT).show()
                    loadAssignments()
                } else {
                    // Delete all submissions
                    val batch = db.batch()
                    for (submission in submissions) {
                        batch.delete(submission.reference)
                    }
                    batch.commit()
                        .addOnSuccessListener {
                            Toast.makeText(this, "Assignment \"$assignmentTitle\" and all submissions deleted successfully", Toast.LENGTH_SHORT).show()
                            loadAssignments()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Assignment deleted but failed to delete some submissions: ${e.message}", Toast.LENGTH_SHORT).show()
                            loadAssignments()
                        }
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Assignment deleted but failed to delete submissions: ${e.message}", Toast.LENGTH_SHORT).show()
                loadAssignments()
            }
    }
    
    override fun onResume() {
        super.onResume()
        // Reload assignments when returning from edit activity
        loadAssignments()
    }
}
