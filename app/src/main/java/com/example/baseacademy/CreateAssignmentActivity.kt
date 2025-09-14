package com.example.baseacademy

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class CreateAssignmentActivity : AppCompatActivity() {
    
    private lateinit var inputAssignmentTitle: TextInputEditText
    private lateinit var inputAssignmentDescription: TextInputEditText
    private lateinit var selectedDueDate: TextView
    private lateinit var selectedDueTime: TextView
    private lateinit var attachmentsContainer: LinearLayout
    private lateinit var btnCreateAssignment: Button
    private lateinit var loadingOverlay: LinearLayout
    private lateinit var loadingProgress: ProgressBar
    private lateinit var loadingText: TextView
    
    private var selectedDate: Calendar = Calendar.getInstance()
    private var selectedTime: Calendar = Calendar.getInstance()
    private val attachedFiles = mutableListOf<Pair<Uri, String>>()
    
    private val db = FirebaseFirestore.getInstance()
    
    private var courseId: String = ""
    private var teacherId: String = ""
    private var courseName: String = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_assignment)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get course information from intent
        courseId = intent.getStringExtra("courseId") ?: ""
        teacherId = intent.getStringExtra("teacherId") ?: ""
        courseName = intent.getStringExtra("courseName") ?: ""
        
        // Get teacher ID from session if not provided
        if (teacherId.isEmpty()) {
            val session = SessionManager(this)
            teacherId = session.getUserId() ?: ""
        }
        
        initializeViews()
        setupClickListeners()
        setupDefaultDate()
    }
    
    private fun initializeViews() {
        inputAssignmentTitle = findViewById(R.id.inputAssignmentTitle)
        inputAssignmentDescription = findViewById(R.id.inputAssignmentDescription)
        selectedDueDate = findViewById(R.id.selected_due_date)
        selectedDueTime = findViewById(R.id.selected_due_time)
        attachmentsContainer = findViewById(R.id.attachments_container)
        btnCreateAssignment = findViewById(R.id.btn_create_assignment)
        loadingOverlay = findViewById(R.id.loading_overlay)
        loadingProgress = findViewById(R.id.loading_progress)
        loadingText = findViewById(R.id.loading_text)
    }
    
    private fun setupClickListeners() {
        val btnCreateAssignment = findViewById<Button>(R.id.btn_create_assignment)
        val btnAttachFiles = findViewById<Button>(R.id.btn_attach_files)
        val dueDateSection = findViewById<LinearLayout>(R.id.due_date_section)
        val dueTimeSection = findViewById<LinearLayout>(R.id.due_time_section)
        
        btnCreateAssignment.setOnClickListener {
            createAssignment()
        }
        
        btnAttachFiles.setOnClickListener {
            openFileChooser()
        }
        
        dueDateSection.setOnClickListener {
            showDatePicker()
        }
        
        dueTimeSection.setOnClickListener {
            showTimePicker()
        }
    }
    
    private fun setupDefaultDate() {
        // Set default due date to 7 days from now
        selectedDate.add(Calendar.DAY_OF_MONTH, 7)
        // Set default time to 11:59 PM
        selectedTime.set(Calendar.HOUR_OF_DAY, 23)
        selectedTime.set(Calendar.MINUTE, 59)
        updateDateDisplay()
        updateTimeDisplay()
    }
    
    private fun showDatePicker() {
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedDate.set(year, month, dayOfMonth)
                updateDateDisplay()
            },
            selectedDate.get(Calendar.YEAR),
            selectedDate.get(Calendar.MONTH),
            selectedDate.get(Calendar.DAY_OF_MONTH)
        )
        
        // Set minimum date to today
        datePickerDialog.datePicker.minDate = System.currentTimeMillis()
        datePickerDialog.show()
    }
    
    private fun showTimePicker() {
        val timePickerDialog = TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                selectedTime.set(Calendar.HOUR_OF_DAY, hourOfDay)
                selectedTime.set(Calendar.MINUTE, minute)
                updateTimeDisplay()
            },
            selectedTime.get(Calendar.HOUR_OF_DAY),
            selectedTime.get(Calendar.MINUTE),
            false // 12-hour format
        )
        timePickerDialog.show()
    }
    
    private fun updateDateDisplay() {
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        selectedDueDate.text = dateFormat.format(selectedDate.time)
    }
    
    private fun updateTimeDisplay() {
        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
        selectedDueTime.text = timeFormat.format(selectedTime.time)
    }
    
    private fun openFileChooser() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "*/*"
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            startActivityForResult(Intent.createChooser(intent, "Select File for Assignment"), 300)
        } catch (e: Exception) {
            Toast.makeText(this, "File picker not available", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun createAssignment() {
        val title = inputAssignmentTitle.text.toString().trim()
        val description = inputAssignmentDescription.text.toString().trim()
        
        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter assignment title", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (description.isEmpty()) {
            Toast.makeText(this, "Please enter assignment description", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (courseId.isEmpty() || teacherId.isEmpty()) {
            Toast.makeText(this, "Course information not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading overlay
        showLoadingOverlay("Creating assignment...")
        
        // Create assignment data
        val assignmentId = UUID.randomUUID().toString()
        val dueDateTime = Calendar.getInstance().apply {
            set(selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH),
                selectedTime.get(Calendar.HOUR_OF_DAY), selectedTime.get(Calendar.MINUTE), 0)
        }
        
        val assignmentData = hashMapOf(
            "id" to assignmentId,
            "title" to title,
            "description" to description,
            "dueDate" to com.google.firebase.Timestamp(dueDateTime.time),
            "attachments" to mutableListOf<String>(),
            "createdAt" to com.google.firebase.Timestamp.now(),
            "updatedAt" to com.google.firebase.Timestamp.now()
        )
        
        // Upload files first, then save assignment
        uploadAttachmentsAndSaveAssignment(assignmentId, assignmentData)
    }
    
    private fun uploadAttachmentsAndSaveAssignment(assignmentId: String, assignmentData: HashMap<String, Any>) {
        if (attachedFiles.isEmpty()) {
            // No files to upload, save assignment directly
            saveAssignmentToFirebase(assignmentId, assignmentData, emptyList())
            return
        }
        
        // Store files in Firestore and get file references
        storeFilesInFirestore(assignmentId, assignmentData)
    }
    
    private fun storeFilesInFirestore(assignmentId: String, assignmentData: HashMap<String, Any>) {
        val storedFileIds = mutableListOf<String>()
        processAndStoreFiles(assignmentId, assignmentData, storedFileIds, 0)
    }
    
    private fun processAndStoreFiles(
        assignmentId: String, 
        assignmentData: HashMap<String, Any>, 
        storedFileIds: MutableList<String>, 
        fileIndex: Int
    ) {
        if (fileIndex >= attachedFiles.size) {
            // All files processed, save assignment with file references
            val fileReferences = storedFileIds.map { "STORED_FILE:$it" }
            saveAssignmentToFirebase(assignmentId, assignmentData, fileReferences)
            return
        }
        
        val (uri, fileName) = attachedFiles[fileIndex]
        val fileId = "assignment_${System.currentTimeMillis()}_${fileIndex}"
        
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
                    "uploadedAt" to com.google.firebase.Timestamp.now(),
                    "uploadedBy" to teacherId,
                    "assignmentId" to assignmentId
                )
                
                db.collection("fileStorage")
                    .document(fileId)
                    .set(fileData)
                    .addOnSuccessListener {
                        storedFileIds.add(fileId)
                        processAndStoreFiles(assignmentId, assignmentData, storedFileIds, fileIndex + 1)
                    }
                    .addOnFailureListener { e ->
                        hideLoadingOverlay()
                        Toast.makeText(this, "Failed to store file: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            } else {
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to read file: $fileName", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            hideLoadingOverlay()
            Toast.makeText(this, "Error processing file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun saveAssignmentToFirebase(assignmentId: String, assignmentData: HashMap<String, Any>, fileReferences: List<String>) {
        // Update assignment data with file references
        assignmentData["attachments"] = fileReferences
        
        // Save to Firebase
        val assignmentRef = db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .document(assignmentId)
        
        assignmentRef.set(assignmentData)
            .addOnSuccessListener {
                // Send notifications to enrolled students
                sendAssignmentNotification(assignmentId, assignmentData["title"] as String)
                
                hideLoadingOverlay()
                Toast.makeText(this, "Assignment '${assignmentData["title"]}' created successfully!", Toast.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener { e ->
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to create assignment: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
    
    private fun sendAssignmentNotification(assignmentId: String, assignmentTitle: String) {
        // Send push notification
        NotificationSender.sendAssignmentNotification(
            context = this,
            courseId = courseId,
            courseName = courseName,
            assignmentId = assignmentId,
            assignmentTitle = assignmentTitle,
            teacherId = teacherId
        )
        
        // Also save to Firebase for in-app notifications
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("enrolledStudents")
            .get()
            .addOnSuccessListener { snapshot ->
                snapshot.documents.forEach { studentDoc ->
                    val studentId = studentDoc.getString("studentId") ?: return@forEach
                    
                    // Create notification
                    val notificationData = hashMapOf(
                        "id" to UUID.randomUUID().toString(),
                        "title" to "New Assignment Available",
                        "message" to "A new assignment '$assignmentTitle' has been added to $courseName",
                        "type" to "assignment",
                        "courseId" to courseId,
                        "courseName" to courseName,
                        "assignmentId" to assignmentId,
                        "createdAt" to com.google.firebase.Timestamp.now(),
                        "read" to false
                    )
                    
                    // Send notification via FCM (which also saves to Firebase)
                    showSystemNotification(studentId, assignmentTitle, courseName, courseId, teacherId, assignmentId)
                }
            }
    }
    
    private fun showSystemNotification(
        studentId: String,
        assignmentTitle: String,
        courseName: String,
        courseId: String,
        teacherId: String,
        assignmentId: String
    ) {
        // Only show system notification if the app is in background or student is not current user
        val session = SessionManager(this)
        val currentUserId = session.getUserId()
        
        // Send FCM push notification (works when app is closed)
        FCMNotificationHelper.sendNotificationViaFirebase(
            studentId = studentId,
            title = "New Assignment Available",
            message = "A new assignment '$assignmentTitle' has been added to $courseName",
            type = "assignment",
            courseId = courseId,
            teacherId = teacherId,
            moduleId = assignmentId, // Using assignmentId as moduleId for FCM
            courseName = courseName
        )
    }
    
    private fun isAppInBackground(): Boolean {
        // Simple check - in a real app you might want more sophisticated background detection
        return !isTaskRoot
    }
    
    private fun showLoadingOverlay(message: String) {
        loadingText.text = message
        loadingOverlay.visibility = View.VISIBLE
        btnCreateAssignment.isEnabled = false
    }
    
    private fun hideLoadingOverlay() {
        loadingOverlay.visibility = View.GONE
        btnCreateAssignment.isEnabled = true
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == 300 && resultCode == RESULT_OK && data != null) {
            val uri = data.data
            if (uri != null) {
                try {
                    val fileName = getFileName(uri)
                    attachedFiles.add(Pair(uri, fileName))
                    addFileToAttachmentsList(uri, fileName)
                    Toast.makeText(this, "File attached: $fileName", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Error attaching file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun addFileToAttachmentsList(uri: Uri, fileName: String) {
        val fileItemView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            background = resources.getDrawable(R.drawable.rounded_white_box, theme)
            setPadding(32, 32, 32, 32)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
            tag = uri // Store URI as tag for easy removal
        }
        
        // File icon container
        val iconContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        
        val iconFrame = android.widget.FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(120, 120)
            background = resources.getDrawable(R.drawable.circle_blue, theme)
        }
        
        val fileIcon = android.widget.ImageView(this).apply {
            layoutParams = android.widget.FrameLayout.LayoutParams(72, 72).apply {
                gravity = android.view.Gravity.CENTER
            }
            setImageResource(getFileTypeIcon(fileName))
            setColorFilter(resources.getColor(android.R.color.holo_blue_bright, theme))
        }
        
        iconFrame.addView(fileIcon)
        iconContainer.addView(iconFrame)
        
        // File info
        val fileInfoLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 32
            }
        }
        
        val fileNameText = TextView(this).apply {
            text = fileName
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val fileSizeText = TextView(this).apply {
            text = "File attached"
            textSize = 12f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        fileInfoLayout.addView(fileNameText)
        fileInfoLayout.addView(fileSizeText)
        
        // Remove button
        val removeButton = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(96, 96)
            background = resources.getDrawable(android.R.drawable.btn_default, theme)
            setImageResource(R.drawable.ic_close)
            setColorFilter(resources.getColor(android.R.color.darker_gray, theme))
            setOnClickListener {
                removeFileFromAttachments(uri, fileItemView)
            }
        }
        
        fileItemView.addView(iconContainer)
        fileItemView.addView(fileInfoLayout)
        fileItemView.addView(removeButton)
        
        attachmentsContainer.addView(fileItemView)
    }
    
    private fun removeFileFromAttachments(uri: Uri, fileItemView: LinearLayout) {
        // Remove from the list
        attachedFiles.removeAll { it.first == uri }
        
        // Remove from UI
        attachmentsContainer.removeView(fileItemView)
        
        // Show confirmation
        Toast.makeText(this, "File removed", Toast.LENGTH_SHORT).show()
    }
    
    private fun getFileTypeIcon(fileName: String): Int {
        return when {
            fileName.endsWith(".pdf", true) -> R.drawable.ic_pdf
            fileName.endsWith(".doc", true) || fileName.endsWith(".docx", true) -> R.drawable.ic_doc
            fileName.endsWith(".txt", true) -> R.drawable.ic_file
            fileName.endsWith(".jpg", true) || fileName.endsWith(".png", true) -> R.drawable.ic_image
            fileName.endsWith(".mp4", true) || fileName.endsWith(".avi", true) -> R.drawable.ic_video
            else -> R.drawable.ic_file
        }
    }
    
    private fun getFileName(uri: Uri): String {
        var fileName = "Unknown File"
        try {
            val cursor = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        fileName = it.getString(nameIndex) ?: "Unknown File"
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return fileName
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
}
