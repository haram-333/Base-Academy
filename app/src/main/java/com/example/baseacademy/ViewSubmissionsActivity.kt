package com.example.baseacademy

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class ViewSubmissionsActivity : AppCompatActivity() {
    
    private lateinit var submissionsContainer: LinearLayout
    private lateinit var loadingOverlay: LinearLayout
    private lateinit var loadingProgress: ProgressBar
    private lateinit var loadingText: TextView
    private lateinit var emptyStateContainer: LinearLayout
    private lateinit var emptyStateText: TextView
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    
    private val db = FirebaseFirestore.getInstance()
    private var courseName: String = ""
    private var assignmentIndex: Int = -1
    private var assignmentTitle: String = ""
    private var teacherId: String = ""
    private var courseId: String = ""
    private var assignmentDeadline: Timestamp? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_submissions)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get assignment data from intent
        courseName = intent.getStringExtra("course_name") ?: ""
        assignmentIndex = intent.getIntExtra("assignment_index", -1)
        assignmentTitle = intent.getStringExtra("assignment_title") ?: "Assignment"
        teacherId = intent.getStringExtra("teacher_id") ?: ""
        courseId = intent.getStringExtra("course_id") ?: ""
        
        initializeViews()
        
        // Initialize swipe refresh
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        swipeRefreshLayout.setOnRefreshListener {
            loadSubmissions()
        }
        
        setupClickListeners()
        loadSubmissions()
    }
    
    private fun initializeViews() {
        submissionsContainer = findViewById(R.id.submissions_container)
        loadingOverlay = findViewById(R.id.loading_overlay)
        loadingProgress = findViewById(R.id.loading_progress)
        loadingText = findViewById(R.id.loading_text)
        emptyStateContainer = findViewById(R.id.empty_state_container)
        emptyStateText = findViewById(R.id.empty_state_text)
    }
    
    private fun setupClickListeners() {
        // Back button
        findViewById<ImageView>(R.id.btn_back).setOnClickListener {
            finish()
        }
    }
    
    private fun loadSubmissions() {
        if (courseName.isEmpty() || assignmentTitle.isEmpty()) {
            Toast.makeText(this, "Missing assignment information", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        showLoadingOverlay("Loading assignment details...")
        
        // First load assignment details to get deadline
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .whereEqualTo("title", assignmentTitle)
            .get()
            .addOnSuccessListener { assignmentDocs ->
                if (!assignmentDocs.isEmpty) {
                    val assignmentDoc = assignmentDocs.documents[0]
                    assignmentDeadline = assignmentDoc.getTimestamp("dueDate")
                }
                
                // Now load submissions
                loadSubmissionsData()
            }
            .addOnFailureListener { e ->
                // Continue without deadline if assignment loading fails
                loadSubmissionsData()
            }
    }
    
    private fun loadSubmissionsData() {
        showLoadingOverlay("Loading submissions...")
        
        db.collection("assignmentSubmissions")
            .whereEqualTo("courseName", courseName)
            .whereEqualTo("teacherId", teacherId)
            .whereEqualTo("courseId", courseId)
            .whereEqualTo("assignmentTitle", assignmentTitle)
            .get()
            .addOnSuccessListener { documents ->
                hideLoadingOverlay()
                
                if (documents.isEmpty) {
                    showEmptyState()
                } else {
                    // Filter out duplicate submissions by keeping only the latest per student
                    val latestSubmissions = documents.documents
                        .groupBy { it.getString("studentId") ?: "" }
                        .mapValues { (_, submissions) ->
                            submissions.maxByOrNull { doc ->
                                val updatedAt = doc.getTimestamp("updatedAt")
                                val submittedAt = doc.getTimestamp("submittedAt")
                                (updatedAt ?: submittedAt)?.toDate()?.time ?: 0L
                            }
                        }
                        .values
                        .filterNotNull()
                    
                    displaySubmissions(latestSubmissions)
                }
            }
            .addOnFailureListener { e ->
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to load submissions: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun displaySubmissions(submissions: List<com.google.firebase.firestore.DocumentSnapshot>) {
        submissionsContainer.removeAllViews()
        
        submissions.forEach { document ->
            val submission = document.data
            val studentName = submission?.get("studentName") as? String ?: "Unknown Student"
            val submissionTitle = submission?.get("submissionTitle") as? String ?: "No Title"
            val submittedAt = submission?.get("submittedAt") as? Timestamp ?: Timestamp.now()
            val files = submission?.get("files") as? List<String> ?: emptyList()
            val status = submission?.get("status") as? String ?: "submitted"
            
            val submissionView = createSubmissionView(
                document = document,
                studentName = studentName,
                submissionTitle = submissionTitle,
                submittedAt = submittedAt,
                files = files,
                status = status,
                submissionId = document.id,
                studentId = submission?.get("studentId") as? String ?: ""
            )
            
            submissionsContainer.addView(submissionView)
        }
        
        emptyStateContainer.visibility = View.GONE
        submissionsContainer.visibility = View.VISIBLE
    }
    
    private fun createSubmissionView(
        document: com.google.firebase.firestore.DocumentSnapshot,
        studentName: String,
        submissionTitle: String,
        submittedAt: Timestamp,
        files: List<String>,
        status: String,
        submissionId: String,
        studentId: String
    ): View {
        val inflater = LayoutInflater.from(this)
        val submissionView = inflater.inflate(R.layout.item_submission, null) as LinearLayout
        
        // Set student name
        val studentNameText = submissionView.findViewById<TextView>(R.id.student_name)
        studentNameText.text = studentName
        
        // Set submission title
        val submissionTitleText = submissionView.findViewById<TextView>(R.id.submission_title)
        submissionTitleText.text = submissionTitle
        
        // Set submission date
        val submissionDateText = submissionView.findViewById<TextView>(R.id.submission_date)
        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' h:mm a", Locale.getDefault())
        submissionDateText.text = "Submitted: ${dateFormat.format(submittedAt.toDate())}"
        
        // Set status with dynamic late detection
        val statusText = submissionView.findViewById<TextView>(R.id.status_text)
        val statusDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val statusTimeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        val dateStr = statusDateFormat.format(submittedAt.toDate())
        val timeStr = statusTimeFormat.format(submittedAt.toDate())
        
        // Check if assignment was updated
        val updatedAt = document.getTimestamp("updatedAt")
        val statusTextContent = if (updatedAt != null) {
            val updatedDateStr = statusDateFormat.format(updatedAt.toDate())
            val updatedTimeStr = statusTimeFormat.format(updatedAt.toDate())
            "SUBMITTED - $updatedDateStr at $updatedTimeStr (edited)"
        } else {
            "SUBMITTED - $dateStr at $timeStr"
        }
        
        statusText.text = statusTextContent
        statusText.setTextColor(resources.getColor(android.R.color.white, theme))
        statusText.setBackgroundResource(R.drawable.status_submitted_bg)
        
        // Set file count
        val fileCountText = submissionView.findViewById<TextView>(R.id.file_count)
        val fileCount = files.size
        fileCountText.text = if (fileCount == 1) "1 file" else "$fileCount files"
        
        // Set up download button
        val downloadButton = submissionView.findViewById<Button>(R.id.btn_download)
        downloadButton.setOnClickListener {
            downloadSubmissionFiles(files, studentName)
        }
        
        
        return submissionView
    }
    
    private fun downloadSubmissionFiles(files: List<String>, studentName: String) {
        if (files.isEmpty()) {
            Toast.makeText(this, "No files to download", Toast.LENGTH_SHORT).show()
            return
        }
        
        showLoadingOverlay("Downloading files...")
        downloadFile(files, 0, studentName)
    }
    
    private fun downloadFile(files: List<String>, fileIndex: Int, studentName: String) {
        if (fileIndex >= files.size) {
            hideLoadingOverlay()
            Toast.makeText(this, "All files downloaded successfully!", Toast.LENGTH_SHORT).show()
            return
        }
        
        val fileReference = files[fileIndex]
        if (!fileReference.startsWith("STORED_FILE:")) {
            downloadFile(files, fileIndex + 1, studentName)
            return
        }
        
        val fileId = fileReference.substringAfter("STORED_FILE:")
        
        db.collection("fileStorage")
            .document(fileId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val data = document.data
                    val fileName = data?.get("fileName") as? String ?: "unknown_file"
                    val base64Content = data?.get("base64Content") as? String ?: ""
                    val mimeType = data?.get("mimeType") as? String ?: "application/octet-stream"
                    
                    try {
                        val fileBytes = android.util.Base64.decode(base64Content, android.util.Base64.DEFAULT)
                        val file = File(getExternalFilesDir(null), "submissions/$studentName/$fileName")
                        file.parentFile?.mkdirs()
                        
                        val fos = FileOutputStream(file)
                        fos.write(fileBytes)
                        fos.close()
                        
                        // Open the file
                        val uri = FileProvider.getUriForFile(
                            this,
                            "${packageName}.fileprovider",
                            file
                        )
                        
                        val intent = Intent(Intent.ACTION_VIEW)
                        intent.setDataAndType(uri, mimeType)
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        
                        try {
                            startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(this, "No app available to open this file type", Toast.LENGTH_SHORT).show()
                        }
                        
                        downloadFile(files, fileIndex + 1, studentName)
                        
                    } catch (e: Exception) {
                        hideLoadingOverlay()
                        Toast.makeText(this, "Failed to download file: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    downloadFile(files, fileIndex + 1, studentName)
                }
            }
            .addOnFailureListener { e ->
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to download file: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun showLoadingOverlay(message: String) {
        loadingText.text = message
        loadingOverlay.visibility = View.VISIBLE
    }
    
    private fun hideLoadingOverlay() {
        loadingOverlay.visibility = View.GONE
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun showEmptyState() {
        emptyStateText.text = "No submissions found for this assignment."
        emptyStateContainer.visibility = View.VISIBLE
        submissionsContainer.visibility = View.GONE
    }
}
