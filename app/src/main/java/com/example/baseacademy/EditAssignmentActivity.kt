package com.example.baseacademy

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*

class EditAssignmentActivity : AppCompatActivity() {
    
    private lateinit var inputAssignmentTitle: EditText
    private lateinit var inputAssignmentDescription: EditText
    private lateinit var selectedDueDate: TextView
    private lateinit var selectedDueTime: TextView
    private lateinit var attachmentsContainer: LinearLayout
    private lateinit var btnAddAttachment: Button
    private lateinit var btnCancel: Button
    private lateinit var btnSaveChanges: Button
    private lateinit var dueDateSection: LinearLayout
    private lateinit var dueTimeSection: LinearLayout
    private lateinit var loadingOverlay: LinearLayout
    private lateinit var loadingProgress: ProgressBar
    private lateinit var loadingText: TextView
    
    private lateinit var courseName: String
    private var assignmentIndex: Int = -1
    private lateinit var teacherId: String
    private lateinit var courseId: String
    private var selectedDate: Calendar = Calendar.getInstance()
    private var selectedTime: Calendar = Calendar.getInstance()
    private val attachedFiles = mutableListOf<Pair<Uri, String>>()
    private val storedFileIds = mutableListOf<String>()
    
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_assignment)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        courseName = intent.getStringExtra("course_name") ?: ""
        assignmentIndex = intent.getIntExtra("assignment_index", -1)
        teacherId = intent.getStringExtra("teacher_id") ?: ""
        courseId = intent.getStringExtra("course_id") ?: ""
        
        if (courseName.isEmpty() || assignmentIndex == -1 || teacherId.isEmpty() || courseId.isEmpty()) {
            Toast.makeText(this, "Assignment details not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        loadAssignmentFromFirebase()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun initializeViews() {
        inputAssignmentTitle = findViewById(R.id.input_assignment_title)
        inputAssignmentDescription = findViewById(R.id.input_assignment_description)
        selectedDueDate = findViewById(R.id.selected_due_date)
        selectedDueTime = findViewById(R.id.selected_due_time)
        attachmentsContainer = findViewById(R.id.attachments_container)
        btnAddAttachment = findViewById(R.id.btn_add_attachment)
        btnCancel = findViewById(R.id.btn_cancel)
        btnSaveChanges = findViewById(R.id.btn_save_changes)
        dueDateSection = findViewById(R.id.due_date_section)
        dueTimeSection = findViewById(R.id.due_time_section)
        loadingOverlay = findViewById(R.id.loading_overlay)
        loadingProgress = findViewById(R.id.loading_progress)
        loadingText = findViewById(R.id.loading_text)
        
        // Set default time to 11:59 PM
        selectedTime.set(Calendar.HOUR_OF_DAY, 23)
        selectedTime.set(Calendar.MINUTE, 59)
        updateTimeDisplay()
    }
    
    private fun loadAssignmentFromFirebase() {
        showLoadingOverlay("Loading assignment...")
        
        // Use the provided teacher_id and course_id to load assignment
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .get()
            .addOnSuccessListener { documents ->
                hideLoadingOverlay()
                
                if (documents.isEmpty) {
                    Toast.makeText(this, "Assignment not found", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }
                
                // Get assignment by index
                val sortedDocs = documents.documents.sortedByDescending { doc ->
                    doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now()
                }
                
                if (assignmentIndex < sortedDocs.size) {
                    val assignmentDoc = sortedDocs[assignmentIndex]
                    val assignmentData = assignmentDoc.data
                    
                    if (assignmentData != null) {
                        loadAssignmentData(assignmentData)
                    } else {
                        Toast.makeText(this, "Assignment data not found", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                } else {
                    Toast.makeText(this, "Assignment index out of range", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                hideLoadingOverlay()
                Toast.makeText(this, "Error loading assignment: ${e.message}", Toast.LENGTH_SHORT).show()
                finish()
            }
    }
    
    private fun loadAssignmentData(assignmentData: Map<String, Any>) {
        try {
            // Populate the form with assignment data
            inputAssignmentTitle.setText(assignmentData["title"] as? String ?: "")
            inputAssignmentDescription.setText(assignmentData["description"] as? String ?: "")
            
            // Parse and set due date
            val dueDate = assignmentData["dueDate"] as? Timestamp
            if (dueDate != null) {
                selectedDate.time = dueDate.toDate()
                updateDateDisplay()
            }
            
            // Parse and set due time
            val dueTime = assignmentData["dueTime"] as? Timestamp
            if (dueTime != null) {
                selectedTime.time = dueTime.toDate()
                updateTimeDisplay()
            }
            
            // Load attachments
            val attachments = assignmentData["attachments"] as? List<String> ?: emptyList()
            loadAttachments(attachments)
            
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading assignment details", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun loadAttachments(attachments: List<String>) {
        attachmentsContainer.removeAllViews()
        
        attachments.forEachIndexed { index, attachment ->
            val attachmentView = createAttachmentView(attachment, index)
            attachmentsContainer.addView(attachmentView)
        }
    }
    
    private fun createAttachmentView(attachment: String, index: Int): LinearLayout {
        val attachmentView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(32, 32, 32, 32)
            background = resources.getDrawable(R.drawable.bg_rounded_light, theme)
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }
        
        // File name
        val fileNameText = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = attachment
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        // Delete button
        val deleteButton = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(80, 80)
            background = resources.getDrawable(android.R.drawable.btn_default, theme)
            setImageResource(R.drawable.ic_delete)
            setColorFilter(resources.getColor(android.R.color.darker_gray, theme))
            setOnClickListener {
                removeAttachment(index, attachmentView)
            }
        }
        
        attachmentView.addView(fileNameText)
        attachmentView.addView(deleteButton)
        
        return attachmentView
    }
    
    private fun removeAttachment(index: Int, attachmentView: LinearLayout) {
        // Remove from UI
        attachmentsContainer.removeView(attachmentView)
        Toast.makeText(this, "Attachment removed", Toast.LENGTH_SHORT).show()
    }
    
    private fun setupClickListeners() {
        dueDateSection.setOnClickListener {
            showDatePicker()
        }
        
        dueTimeSection.setOnClickListener {
            showTimePicker()
        }
        
        btnAddAttachment.setOnClickListener {
            openFileChooser()
        }
        
        btnCancel.setOnClickListener {
            finish()
        }
        
        btnSaveChanges.setOnClickListener {
            saveChanges()
        }
    }
    
    private fun showDatePicker() {
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, monthOfYear, dayOfMonth ->
                selectedDate.set(Calendar.YEAR, year)
                selectedDate.set(Calendar.MONTH, monthOfYear)
                selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth)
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
        val dateFormat = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault())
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
            startActivityForResult(Intent.createChooser(intent, "Select File"), 100)
        } catch (e: Exception) {
            Toast.makeText(this, "File picker not available", Toast.LENGTH_SHORT).show()
        }
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (resultCode == RESULT_OK && data != null) {
            val uri = data.data
            if (uri != null) {
                try {
                    val fileName = getFileName(uri)
                    when (requestCode) {
                        100 -> {
                            attachedFiles.add(Pair(uri, fileName))
                            addFileToAttachmentsList(uri, fileName)
                            Toast.makeText(this, "File attached: $fileName", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Error attaching file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun addFileToAttachmentsList(uri: Uri, fileName: String) {
        val fileItemView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(32, 32, 32, 32)
            background = resources.getDrawable(R.drawable.bg_rounded_light, theme)
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }
        
        // File name
        val fileNameText = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = fileName
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        // Delete button
        val deleteButton = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(80, 80)
            background = resources.getDrawable(android.R.drawable.btn_default, theme)
            setImageResource(R.drawable.ic_delete)
            setColorFilter(resources.getColor(android.R.color.darker_gray, theme))
            setOnClickListener {
                removeFileFromAttachments(uri, fileItemView)
            }
        }
        
        fileItemView.addView(fileNameText)
        fileItemView.addView(deleteButton)
        
        // Store URI as tag for removal
        fileItemView.tag = uri
        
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
    
    private fun getFileName(uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1) {
                        result = it.getString(index)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != -1) {
                result = result?.substring(cut!! + 1)
            }
        }
        return result ?: "Unknown File"
    }
    
    private fun saveChanges() {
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
        
        showLoadingOverlay("Saving changes...")
        
        // Update assignment in Firebase using teacher_id and course_id
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    hideLoadingOverlay()
                    Toast.makeText(this, "Assignment not found", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                
                // Get assignment by index
                val sortedDocs = documents.documents.sortedByDescending { doc ->
                    doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now()
                }
                
                if (assignmentIndex < sortedDocs.size) {
                    val assignmentDoc = sortedDocs[assignmentIndex]
                    val updateData = hashMapOf<String, Any>(
                        "title" to title,
                        "description" to description,
                        "dueDate" to Timestamp(selectedDate.time),
                        "dueTime" to Timestamp(selectedTime.time),
                        "updatedAt" to Timestamp.now()
                    )
                    
                    assignmentDoc.reference.update(updateData)
                        .addOnSuccessListener {
                            hideLoadingOverlay()
                            Toast.makeText(this, "Assignment updated successfully!", Toast.LENGTH_LONG).show()
                            finish()
                        }
                        .addOnFailureListener { e ->
                            hideLoadingOverlay()
                            Toast.makeText(this, "Error updating assignment: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    hideLoadingOverlay()
                    Toast.makeText(this, "Assignment index out of range", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                hideLoadingOverlay()
                Toast.makeText(this, "Error finding assignment: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun showLoadingOverlay(message: String) {
        loadingText.text = message
        loadingOverlay.visibility = android.view.View.VISIBLE
    }
    
    private fun hideLoadingOverlay() {
        loadingOverlay.visibility = android.view.View.GONE
    }
    
    private fun setupBottomNavigation() {
        val navDashboard = findViewById<LinearLayout>(R.id.nav_dashboard)
        val navCourses = findViewById<LinearLayout>(R.id.nav_courses)
        val navDiscussions = findViewById<LinearLayout>(R.id.nav_discussions)
        val navNotifications = findViewById<LinearLayout>(R.id.nav_notifications)
        val navProfile = findViewById<LinearLayout>(R.id.nav_profile)
        
        navDashboard.setOnClickListener {
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navCourses.setOnClickListener {
            val intent = Intent(this, TeacherAllCoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navDiscussions.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navNotifications.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navProfile.setOnClickListener {
            val intent = Intent(this, TeacherProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }
}
