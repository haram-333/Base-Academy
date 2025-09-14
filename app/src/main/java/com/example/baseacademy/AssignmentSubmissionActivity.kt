package com.example.baseacademy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import com.example.baseacademy.FCMNotificationHelper
import java.util.*
import java.util.Calendar
import java.util.Date

class AssignmentSubmissionActivity : AppCompatActivity() {
    
    private lateinit var btnUploadFile: Button
    private lateinit var btnSubmit: Button
    private lateinit var uploadedFilesContainer: LinearLayout
    private lateinit var loadingOverlay: LinearLayout
    private lateinit var loadingProgress: ProgressBar
    private lateinit var loadingText: TextView
    
    private val uploadedFiles = mutableListOf<Pair<Uri, String>>()
    private var assignmentTitle: String = ""
    private var assignmentDueDate: String = ""
    private var courseName: String = ""
    private var assignmentIndex: Int = -1
    private var studentId: String = ""
    private var studentName: String = ""
    private var teacherId: String = ""
    private var courseId: String = ""
    
    // Edit mode variables
    private var isEditMode: Boolean = false
    private var submissionId: String = ""
    private var existingSubmissionTitle: String = ""
    private var existingFiles: List<String> = emptyList()
    
    // Assignment details from Firebase
    private var assignmentDescription: String = ""
    private var assignmentDueDateTimestamp: Timestamp? = null
    private var assignmentAttachments: List<String> = emptyList()
    
    private val db = FirebaseFirestore.getInstance()
    private val storedFileIds = mutableListOf<String>()
    
    companion object {
        private const val FILE_PICKER_REQUEST_CODE = 1001
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_assignment_submission)
        
        // Handle punch hole
        window.decorView.fitsSystemWindows = true
        
        // Get assignment data from intent
        assignmentTitle = intent.getStringExtra("assignment_title") ?: "Assignment"
        assignmentDueDate = intent.getStringExtra("assignment_due_date") ?: ""
        courseName = intent.getStringExtra("course_name") ?: ""
        assignmentIndex = intent.getIntExtra("assignment_index", -1)
        studentId = intent.getStringExtra("student_id") ?: ""
        studentName = intent.getStringExtra("student_name") ?: ""
        teacherId = intent.getStringExtra("teacher_id") ?: ""
        courseId = intent.getStringExtra("course_id") ?: ""
        
        // Get edit mode data
        isEditMode = intent.getBooleanExtra("is_edit_mode", false)
        submissionId = intent.getStringExtra("submission_id") ?: ""
        
        initializeViews()
        setupClickListeners()
        
        if (isEditMode) {
            loadExistingSubmission()
        } else {
            loadAssignmentDetails()
        }
    }
    
    private fun initializeViews() {
        btnUploadFile = findViewById(R.id.btn_upload_file)
        btnSubmit = findViewById(R.id.btn_submit)
        uploadedFilesContainer = findViewById(R.id.uploaded_files_container)
        loadingOverlay = findViewById(R.id.loading_overlay)
        loadingProgress = findViewById(R.id.loading_progress)
        loadingText = findViewById(R.id.loading_text)
        
        // Update submit button text and header for edit mode
        if (isEditMode) {
            btnSubmit.text = "Update Submission"
            btnUploadFile.text = "Add More Files"
            
            // Update header title
            val headerTitle = findViewById<TextView>(R.id.header_title)
            headerTitle.text = "Edit Submission"
        }
    }
    
    private fun setupClickListeners() {
        btnUploadFile.setOnClickListener {
            openFilePicker()
        }
        
        btnSubmit.setOnClickListener {
            submitAssignment()
        }
    }
    
    private fun loadExistingSubmission() {
        if (submissionId.isEmpty()) {
            loadAssignmentDetails()
            return
        }
        
        showLoadingOverlay("Loading your submission...")
        
        // Load existing submission data
        db.collection("assignmentSubmissions")
            .document(submissionId)
            .get()
            .addOnSuccessListener { submissionDoc ->
                if (submissionDoc.exists()) {
                    existingSubmissionTitle = submissionDoc.getString("submissionTitle") ?: ""
                    existingFiles = submissionDoc.get("files") as? List<String> ?: emptyList()
                    
                    // Display existing files
                    displayExistingFiles()
                    
                    // Load assignment details after loading submission
                    loadAssignmentDetails()
                } else {
                    hideLoadingOverlay()
                    Toast.makeText(this, "Submission not found", Toast.LENGTH_SHORT).show()
                    loadAssignmentDetails()
                }
            }
            .addOnFailureListener { e ->
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to load submission: ${e.message}", Toast.LENGTH_SHORT).show()
                loadAssignmentDetails()
            }
    }
    
    private fun displayExistingFiles() {
        // Clear existing views first
        uploadedFilesContainer.removeAllViews()
        
        if (existingFiles.isEmpty()) {
            // Hide the container if no files
            uploadedFilesContainer.visibility = android.view.View.GONE
            return
        }
        
        // Show the container since we have files
        uploadedFilesContainer.visibility = android.view.View.VISIBLE
        
        // Add separator
        val separator = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                2
            ).apply {
                setMargins(0, 16, 0, 16)
            }
            setBackgroundColor(resources.getColor(android.R.color.darker_gray, theme))
        }
        uploadedFilesContainer.addView(separator)
        
        // Add "Current Files" header
        val currentFilesHeader = TextView(this).apply {
            text = "Current Files:"
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 16, 0, 8)
        }
        uploadedFilesContainer.addView(currentFilesHeader)
        
        // Display each existing file
        existingFiles.forEachIndexed { index, fileRef ->
            val fileView = createExistingFileView("Loading...", 0) {
                // Remove file from existing files list by file reference, not index
                existingFiles = existingFiles.toMutableList().apply { remove(fileRef) }
                displayExistingFiles() // Refresh display
            }
            uploadedFilesContainer.addView(fileView)
            
            // Fetch actual file name and size asynchronously
            fetchFileDetailsAndUpdateView(fileRef, fileView)
        }
    }
    
    private fun createExistingFileView(fileName: String, fileSize: Long, onRemove: () -> Unit): LinearLayout {
        val fileView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(32, 16, 32, 16)
            background = resources.getDrawable(R.drawable.bg_existing_file, theme)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }

        val fileInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val nameText = TextView(this).apply {
            text = fileName
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val sizeText = TextView(this).apply {
            text = formatFileSize(fileSize)
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        }

        val statusText = TextView(this).apply {
            text = "Previously uploaded"
            textSize = 12f
            setTextColor(resources.getColor(android.R.color.holo_blue_dark, theme))
            setTypeface(null, android.graphics.Typeface.ITALIC)
        }

        fileInfo.addView(nameText)
        fileInfo.addView(sizeText)
        fileInfo.addView(statusText)

        val removeButton = TextView(this).apply {
            text = "✕"
            textSize = 18f
            setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
            setPadding(16, 16, 16, 16)
            setOnClickListener { onRemove() }
        }

        fileView.addView(fileInfo)
        fileView.addView(removeButton)

        return fileView
    }
    
    private fun getFileSizeFromAttachment(attachment: String): Long {
        return try {
            if (attachment.startsWith("STORED_FILE:")) {
                // For stored files, we'd need to fetch from fileStorage collection
                // For now, return a default size
                1024L // 1KB default
            } else {
                1024L // Default size
            }
        } catch (e: Exception) {
            1024L // Default size on error
        }
    }
    
    private fun loadAssignmentDetails() {
        if (teacherId.isEmpty() || courseId.isEmpty() || assignmentIndex < 0) {
            // Fallback to basic info if we don't have the required data
            updateAssignmentInfo()
            return
        }
        
        showLoadingOverlay("Loading assignment details...")
        
        // Load assignment details from Firebase
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    // Sort assignments by creation date (newest first) to ensure consistent ordering
                    val sortedDocs = snapshot.documents.sortedByDescending { doc ->
                        doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now()
                    }
                    
                    if (assignmentIndex < sortedDocs.size) {
                        val assignmentDoc = sortedDocs[assignmentIndex]
                        
                        // Extract assignment details
                        assignmentDescription = assignmentDoc.getString("description") ?: ""
                        assignmentDueDateTimestamp = assignmentDoc.getTimestamp("dueDate")
                        assignmentAttachments = assignmentDoc.get("attachments") as? List<String> ?: emptyList()
                        
                        // Update the UI with real assignment data
                        updateAssignmentInfo()
                    } else {
                        // Assignment not found, use fallback
                        updateAssignmentInfo()
                    }
                } else {
                    // Assignment not found, use fallback
                    updateAssignmentInfo()
                }
                hideLoadingOverlay()
            }
            .addOnFailureListener { e ->
                android.util.Log.e("AssignmentSubmission", "Failed to load assignment details: ${e.message}")
                // Use fallback data
                updateAssignmentInfo()
                hideLoadingOverlay()
        }
    }
    
    private fun updateAssignmentInfo() {
        // Don't set the assignment title in the editable field - that's for submission title
        // The assignment title will be displayed in the assignment details section
        
        // Update assignment details in the UI
        updateAssignmentDetailsUI()
    }
    
    private fun updateAssignmentDetailsUI() {
        // Find the assignment details section in the layout
        val assignmentDetailsContainer = findViewById<LinearLayout>(R.id.assignment_details_container)
        if (assignmentDetailsContainer != null) {
            assignmentDetailsContainer.removeAllViews()
            
            // Add assignment title
            val titleView = TextView(this).apply {
                text = assignmentTitle
                textSize = 20f
                setTextColor(resources.getColor(android.R.color.black, null))
                setTypeface(null, android.graphics.Typeface.BOLD)
                setPadding(0, 0, 0, 16)
            }
            assignmentDetailsContainer.addView(titleView)
            
            // Add assignment description
            if (assignmentDescription.isNotEmpty()) {
                val descriptionView = TextView(this).apply {
                    text = assignmentDescription
                    textSize = 16f
                    setTextColor(resources.getColor(android.R.color.black, null))
                    setPadding(0, 0, 0, 16)
                }
                assignmentDetailsContainer.addView(descriptionView)
            }
            
            // Add due date and time
            if (assignmentDueDateTimestamp != null) {
                val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                val dateStr = dateFormat.format(assignmentDueDateTimestamp!!.toDate())
                val timeStr = timeFormat.format(assignmentDueDateTimestamp!!.toDate())
                
                val dueDateView = TextView(this).apply {
                    text = "Due: $dateStr at $timeStr"
                    textSize = 16f
                    setTextColor(resources.getColor(android.R.color.holo_red_dark, null))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setPadding(0, 0, 0, 16)
                }
                assignmentDetailsContainer.addView(dueDateView)
            }
            
            // Add assignment attachments
            if (assignmentAttachments.isNotEmpty()) {
                val attachmentsLabel = TextView(this).apply {
                    text = "Assignment Resources:"
                    textSize = 16f
                    setTextColor(resources.getColor(android.R.color.black, null))
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setPadding(0, 16, 0, 8)
                }
                assignmentDetailsContainer.addView(attachmentsLabel)
                
                assignmentAttachments.forEach { attachment ->
                    val attachmentView = createAttachmentView(attachment)
                    assignmentDetailsContainer.addView(attachmentView)
                    
                    // Fetch actual file name for stored files
                    if (attachment.startsWith("STORED_FILE:")) {
                        fetchAttachmentFileName(attachment, attachmentView)
                    }
                }
            }
        }
    }
    
    private fun createAttachmentView(attachment: String): TextView {
        return TextView(this).apply {
            text = getFileNameFromAttachment(attachment)
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.holo_blue_dark, null))
            setPadding(16, 12, 16, 12)
            background = resources.getDrawable(R.drawable.clickable_resource_bg, null)
            isClickable = true
            isFocusable = true
            
            setOnClickListener {
                downloadAndOpenAttachment(attachment)
            }
        }
    }
    
    private fun getFileNameFromAttachment(attachment: String): String {
        return when {
            attachment.startsWith("STORED_FILE:") -> {
                // For stored files, we'll fetch the name asynchronously
                "Loading..."
            }
            else -> attachment.substringAfterLast("/", "Assignment File")
        }
    }
    
    private fun fetchFileDetailsAndUpdateView(fileRef: String, fileView: LinearLayout) {
        if (!fileRef.startsWith("STORED_FILE:")) {
            // Not a stored file, use the reference as filename
            updateFileView(fileView, fileRef.substringAfterLast("/", "Assignment File"), 0)
            return
        }
        
        val fileId = fileRef.substringAfter("STORED_FILE:")
        
        db.collection("fileStorage")
            .document(fileId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val fileName = document.getString("fileName") ?: "Unknown File"
                    val fileSize = document.getLong("fileSize") ?: 0L
                    updateFileView(fileView, fileName, fileSize)
                } else {
                    updateFileView(fileView, "File Not Found", 0)
                }
            }
            .addOnFailureListener { e ->
                updateFileView(fileView, "Error Loading File", 0)
            }
    }
    
    private fun updateFileView(fileView: LinearLayout, fileName: String, fileSize: Long) {
        // Find the TextView with file name and update it
        val fileInfo = fileView.getChildAt(0) as? LinearLayout
        if (fileInfo != null && fileInfo.childCount >= 2) {
            val nameText = fileInfo.getChildAt(0) as? TextView
            val sizeText = fileInfo.getChildAt(1) as? TextView
            
            nameText?.text = fileName
            sizeText?.text = formatFileSize(fileSize)
        }
    }
    
    private fun fetchAttachmentFileName(attachment: String, attachmentView: TextView) {
        if (!attachment.startsWith("STORED_FILE:")) {
            return
        }
        
        val fileId = attachment.substringAfter("STORED_FILE:")
        
        db.collection("fileStorage")
            .document(fileId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val fileName = document.getString("fileName") ?: "Unknown File"
                    attachmentView.text = fileName
                } else {
                    attachmentView.text = "File Not Found"
                }
            }
            .addOnFailureListener { e ->
                attachmentView.text = "Error Loading File"
            }
    }
    
    private fun downloadAndOpenAttachment(attachment: String) {
        if (attachment.startsWith("STORED_FILE:")) {
            val parts = attachment.split(":")
            if (parts.size >= 2) {
                val fileId = parts[1]
                downloadStoredFile(fileId)
            }
        } else {
            Toast.makeText(this, "Opening: ${getFileNameFromAttachment(attachment)}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun downloadStoredFile(fileId: String) {
        showLoadingOverlay("Downloading file...")
        
        db.collection("fileStorage")
            .document(fileId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val fileName = document.getString("fileName") ?: "Assignment File"
                    val base64Content = document.getString("base64Content") ?: ""
                    val mimeType = document.getString("mimeType") ?: getMimeTypeFromFileName(fileName)
                    
                    try {
                        val fileBytes = android.util.Base64.decode(base64Content, android.util.Base64.DEFAULT)
                        val file = java.io.File(getExternalFilesDir(null), fileName)
                        file.writeBytes(fileBytes)
                        
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            "${packageName}.fileprovider",
                            file
                        )
                        
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, mimeType)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        
                        // Check if there's an app that can handle this file type
                        if (intent.resolveActivity(packageManager) != null) {
                            startActivity(intent)
                        } else {
                            // Fallback: try to open with a generic file viewer
                            val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "*/*")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            
                            if (fallbackIntent.resolveActivity(packageManager) != null) {
                                startActivity(fallbackIntent)
                            } else {
                                // Last resort: share the file
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = mimeType
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                
                                if (shareIntent.resolveActivity(packageManager) != null) {
                                    startActivity(Intent.createChooser(shareIntent, "Open with"))
                                } else {
                                    Toast.makeText(this, "No app available to open this file type", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } catch (e: Exception) {
                        Toast.makeText(this, "Failed to open file: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "File not found", Toast.LENGTH_SHORT).show()
                }
                hideLoadingOverlay()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to download file: ${e.message}", Toast.LENGTH_SHORT).show()
                hideLoadingOverlay()
            }
    }
    
    private fun getMimeTypeFromFileName(fileName: String): String {
        return when (fileName.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "doc", "docx" -> "application/msword"
            "txt" -> "text/plain"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "zip" -> "application/zip"
            "csv" -> "text/csv"
            "xlsx", "xls" -> "application/vnd.ms-excel"
            "pptx", "ppt" -> "application/vnd.ms-powerpoint"
            else -> "application/octet-stream"
        }
    }
    
    private fun openFilePicker() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "*/*"
        intent.addCategory(Intent.CATEGORY_OPENABLE)
        startActivityForResult(Intent.createChooser(intent, "Select a file"), FILE_PICKER_REQUEST_CODE)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == FILE_PICKER_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                val fileName = getFileName(uri)
                uploadedFiles.add(Pair(uri, fileName))
                updateUploadButton()
                addFileToList(uri, fileName)
            }
        }
    }
    
    private fun getFileName(uri: Uri): String {
        val cursor = contentResolver.query(uri, null, null, null, null)
        return cursor?.use {
            val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            it.moveToFirst()
            it.getString(nameIndex) ?: "Unknown File"
        } ?: "Unknown File"
    }
    
    private fun updateUploadButton() {
        if (uploadedFiles.isNotEmpty()) {
            btnUploadFile.text = "Upload Another File"
            btnUploadFile.backgroundTintList = getColorStateList(android.R.color.holo_blue_dark)
        } else {
            btnUploadFile.text = "Upload File"
            btnUploadFile.backgroundTintList = getColorStateList(android.R.color.holo_blue_dark)
        }
    }
    
    private fun addFileToList(uri: Uri, fileName: String) {
        val inflater = LayoutInflater.from(this)
        val fileItemView = inflater.inflate(R.layout.item_uploaded_file, null) as LinearLayout
        
        val fileNameText = fileItemView.findViewById<TextView>(R.id.file_name)
        val removeButton = fileItemView.findViewById<Button>(R.id.btn_remove_file)
        
        fileNameText.text = fileName
        
        removeButton.setOnClickListener {
            uploadedFiles.removeAll { it.first == uri }
            uploadedFilesContainer.removeView(fileItemView)
            updateUploadButton()
            updateUploadedFilesVisibility()
        }
        
        uploadedFilesContainer.addView(fileItemView)
        updateUploadedFilesVisibility()
    }
    
    private fun updateUploadedFilesVisibility() {
        uploadedFilesContainer.visibility = if (uploadedFiles.isNotEmpty() || existingFiles.isNotEmpty()) {
            android.view.View.VISIBLE
        } else {
            android.view.View.GONE
        }
    }
    
    private fun submitAssignment() {
        // Use assignment title as submission title for now
        val submissionTitle = "Submission for $assignmentTitle"
        
        // For edit mode, allow submission even if no new files are uploaded (existing files might remain)
        if (!isEditMode && uploadedFiles.isEmpty()) {
            Toast.makeText(this, "Please select at least one file to upload", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (courseName.isEmpty() || assignmentIndex == -1 || studentId.isEmpty()) {
            Toast.makeText(this, "Missing assignment or student information", Toast.LENGTH_SHORT).show()
            return
        }
        
        val loadingMessage = if (isEditMode) "Updating submission..." else "Submitting assignment..."
        showLoadingOverlay(loadingMessage)
        
        if (uploadedFiles.isNotEmpty()) {
            storeFilesInFirestore(submissionTitle)
        } else {
            // No new files to upload, just update the submission record
            updateSubmissionRecord(submissionTitle)
        }
    }
    
    private fun showLoadingOverlay(message: String) {
        loadingText.text = message
        loadingOverlay.visibility = android.view.View.VISIBLE
        btnSubmit.isEnabled = false
    }
        
    private fun hideLoadingOverlay() {
        loadingOverlay.visibility = android.view.View.GONE
            btnSubmit.isEnabled = true
    }
    
    private fun storeFilesInFirestore(submissionTitle: String) {
        storedFileIds.clear()
        processAndStoreFiles(submissionTitle, 0)
    }
    
    private fun processAndStoreFiles(submissionTitle: String, fileIndex: Int) {
        if (fileIndex >= uploadedFiles.size) {
            // All files processed, now create the submission record
            createSubmissionRecord(submissionTitle)
            return
        }
        
        val (uri, fileName) = uploadedFiles[fileIndex]
        val fileId = "submission_${System.currentTimeMillis()}_${fileIndex}"
        
        try {
            val inputStream = contentResolver.openInputStream(uri)
            val fileBytes = inputStream?.readBytes()
            inputStream?.close()
            
            if (fileBytes != null) {
                val base64Content = android.util.Base64.encodeToString(fileBytes, android.util.Base64.DEFAULT)
                val mimeType = getMimeTypeFromFileName(fileName)
                
                val fileData = hashMapOf(
                    "fileName" to fileName,
                    "fileSize" to fileBytes.size,
                    "mimeType" to mimeType,
                    "base64Content" to base64Content,
                    "uploadedAt" to Timestamp.now(),
                    "uploadedBy" to studentId,
                    "uploadedByName" to studentName
                )
                
                db.collection("fileStorage")
                    .document(fileId)
                    .set(fileData)
                    .addOnSuccessListener {
                        storedFileIds.add(fileId)
                        processAndStoreFiles(submissionTitle, fileIndex + 1)
                    }
                    .addOnFailureListener { e ->
                        hideLoadingOverlay()
                        Toast.makeText(this, "Failed to store file: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            } else {
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to read file content", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            hideLoadingOverlay()
            Toast.makeText(this, "Error processing file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun createSubmissionRecord(submissionTitle: String) {
        val currentSubmissionId = if (isEditMode) submissionId else "submission_${System.currentTimeMillis()}"
        
        // Check if submission is late
        val currentTime = Timestamp.now()
        val isLate = checkIfSubmissionIsLate(currentTime)
        val status = if (isLate) "submitted_late" else "submitted"
        
        // Combine existing files with new files
        val allFiles = mutableListOf<String>()
        allFiles.addAll(existingFiles) // Add existing files
        allFiles.addAll(storedFileIds.map { "STORED_FILE:$it" }) // Add new files
        
        val submissionData = hashMapOf(
            "submissionId" to currentSubmissionId,
            "assignmentTitle" to assignmentTitle,
            "submissionTitle" to submissionTitle,
            "studentId" to studentId,
            "studentName" to studentName,
            "courseName" to courseName,
            "assignmentIndex" to assignmentIndex,
            "teacherId" to teacherId,
            "courseId" to courseId,
            "submittedAt" to currentTime,
            "files" to allFiles,
            "status" to status,
            "isLate" to isLate
        )
        
        // Add updatedAt field for edit mode
        if (isEditMode) {
            submissionData["updatedAt"] = currentTime
        }
        
        if (isEditMode && submissionId.isNotEmpty()) {
            // UPDATE existing submission
            val updateData = hashMapOf(
                "submissionTitle" to submissionTitle,
                "files" to allFiles,
                "updatedAt" to currentTime,
                "status" to status,
                "isLate" to isLate
            )
            
            db.collection("assignmentSubmissions")
                .document(submissionId)
                .update(updateData as Map<String, Any>)
                .addOnSuccessListener {
                    hideLoadingOverlay()
                    Toast.makeText(this, "Assignment updated successfully!", Toast.LENGTH_SHORT).show()
                    
                    // Send edit notification to teacher
                    sendEditNotificationToTeacher()
                    
                    finish()
                }
                .addOnFailureListener { e ->
                    hideLoadingOverlay()
                    Toast.makeText(this, "Failed to update assignment: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } else {
            // CREATE new submission
            db.collection("assignmentSubmissions")
                .document(currentSubmissionId)
                .set(submissionData)
                .addOnSuccessListener {
                    hideLoadingOverlay()
                    Toast.makeText(this, "Assignment submitted successfully!", Toast.LENGTH_SHORT).show()
                    
                    // Send FCM notification to teacher
                    sendSubmissionNotificationToTeacher()
                    
                    finish()
                }
                .addOnFailureListener { e ->
                    hideLoadingOverlay()
                    Toast.makeText(this, "Failed to submit assignment: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }
    
    private fun updateSubmissionRecord(submissionTitle: String) {
        if (!isEditMode || submissionId.isEmpty()) {
            createSubmissionRecord(submissionTitle)
            return
        }
        
        // Check if submission is late
        val currentTime = Timestamp.now()
        val isLate = checkIfSubmissionIsLate(currentTime)
        val status = if (isLate) "submitted_late" else "submitted"
        
        val updateData = hashMapOf(
            "submissionTitle" to submissionTitle,
            "files" to existingFiles, // Keep existing files only
            "updatedAt" to currentTime,
            "status" to status,
            "isLate" to isLate
        )
        
        db.collection("assignmentSubmissions")
            .document(submissionId)
            .update(updateData as Map<String, Any>)
            .addOnSuccessListener {
                hideLoadingOverlay()
                Toast.makeText(this, "Assignment updated successfully!", Toast.LENGTH_SHORT).show()
                // Send edit notification to teacher
                sendEditNotificationToTeacher()
            finish()
            }
            .addOnFailureListener { e ->
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to update assignment: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun checkIfSubmissionIsLate(currentTime: Timestamp): Boolean {
        // Check if submission is after the due date
        return if (assignmentDueDateTimestamp != null) {
            currentTime.toDate().after(assignmentDueDateTimestamp!!.toDate())
        } else {
            false // If no due date is set, it's not late
        }
    }
    
    
    
    private fun createFileView(fileName: String, fileSize: Long, isExisting: Boolean = false, onRemove: () -> Unit): LinearLayout {
        val fileView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(32, 16, 32, 16)
            background = resources.getDrawable(R.drawable.bg_rounded_light, theme)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }
        
        val fileInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        
        val nameText = TextView(this).apply {
            text = fileName
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val sizeText = TextView(this).apply {
            text = formatFileSize(fileSize)
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        fileInfo.addView(nameText)
        fileInfo.addView(sizeText)
        
        val removeButton = TextView(this).apply {
            text = "✕"
            textSize = 18f
            setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
            setPadding(16, 16, 16, 16)
            setOnClickListener { onRemove() }
        }
        
        fileView.addView(fileInfo)
        fileView.addView(removeButton)
        
        return fileView
    }
    
    private fun formatFileSize(bytes: Long): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            else -> "${bytes / (1024 * 1024)} MB"
        }
    }
    
    private fun sendSubmissionNotificationToTeacher() {
        android.util.Log.d("AssignmentSubmission", "sendSubmissionNotificationToTeacher called")
        android.util.Log.d("AssignmentSubmission", "teacherId: $teacherId")
        android.util.Log.d("AssignmentSubmission", "studentName: $studentName")
        android.util.Log.d("AssignmentSubmission", "assignmentTitle: $assignmentTitle")
        android.util.Log.d("AssignmentSubmission", "courseName: $courseName")
        
        if (teacherId.isEmpty()) {
            android.util.Log.e("AssignmentSubmission", "teacherId is empty, cannot send notification")
            return
        }
        
        // Send FCM notification to teacher
        FCMNotificationHelper.sendNotificationViaFirebase(
            teacherId = teacherId,
            title = "Assignment Submission",
            message = "$studentName submitted assignment: $assignmentTitle in $courseName",
            type = "assignment_submitted",
            courseId = courseId,
            moduleId = assignmentIndex.toString(),
            courseName = courseName
        )
        
        android.util.Log.d("AssignmentSubmission", "Assignment submission notification sent to teacher")
    }
    
    private fun sendEditNotificationToTeacher() {
        if (teacherId.isEmpty()) return
        
        // Send FCM notification to teacher
        FCMNotificationHelper.sendNotificationViaFirebase(
            teacherId = teacherId,
            title = "Assignment Submission Edited",
            message = "$studentName edited their submission for: $assignmentTitle in $courseName",
            type = "assignment_edited",
            courseId = courseId,
            moduleId = assignmentIndex.toString(),
            courseName = courseName
        )
        
        android.util.Log.d("AssignmentSubmission", "Assignment edit notification sent to teacher")
    }
    
}
