package com.example.baseacademy

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import org.json.JSONArray
import java.io.InputStream
import java.nio.charset.Charset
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
    
    private lateinit var courseName: String
    private var assignmentIndex: Int = -1
    private var courseData: JSONObject? = null
    private var selectedDate: Calendar = Calendar.getInstance()
    private var selectedTime: Calendar = Calendar.getInstance()
    private val attachedFiles = mutableListOf<Pair<Uri, String>>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_assignment)
        
        courseName = intent.getStringExtra("course_name") ?: ""
        assignmentIndex = intent.getIntExtra("assignment_index", -1)
        
        if (courseName.isEmpty() || assignmentIndex == -1) {
            Toast.makeText(this, "Assignment details not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        loadCourseData()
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
        
        // Set default time to 11:59 PM
        selectedTime.set(Calendar.HOUR_OF_DAY, 23)
        selectedTime.set(Calendar.MINUTE, 59)
        updateTimeDisplay()
    }
    
    private fun loadCourseData() {
        try {
            val inputStream: InputStream = assets.open("course_data.json")
            val size: Int = inputStream.available()
            val buffer = ByteArray(size)
            inputStream.read(buffer)
            inputStream.close()
            val jsonString = String(buffer, Charset.defaultCharset())
            courseData = JSONObject(jsonString)
            updateAssignmentDetails()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading course data", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun updateAssignmentDetails() {
        try {
            val courses = courseData?.getJSONArray("courses")
            if (courses != null) {
                for (i in 0 until courses.length()) {
                    val course = courses.getJSONObject(i)
                    if (course.getString("name") == courseName) {
                        val assignments = course.getJSONArray("assignments")
                        if (assignmentIndex < assignments.length()) {
                            val assignment = assignments.getJSONObject(assignmentIndex)
                            
                            // Update input fields
                            inputAssignmentTitle.setText(assignment.getString("title"))
                            inputAssignmentDescription.setText(assignment.getString("description"))
                            
                            // Update due date and time
                            val dueDate = assignment.optString("dueDate", "")
                            val dueTime = assignment.optString("dueTime", "11:59 PM")
                            selectedDueDate.text = dueDate
                            selectedDueTime.text = dueTime
                            
                            // Load attachments
                            loadAttachments(assignment.optJSONArray("attachments"))
                        }
                        break
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading assignment details", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun loadAttachments(attachments: JSONArray?) {
        attachmentsContainer.removeAllViews()
        
        if (attachments != null) {
            for (i in 0 until attachments.length()) {
                val attachment = attachments.getJSONObject(i)
                val attachmentView = createAttachmentView(attachment, i)
                attachmentsContainer.addView(attachmentView)
            }
        }
    }
    
    private fun createAttachmentView(attachment: JSONObject, index: Int): LinearLayout {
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
            text = attachment.getString("name")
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
        
        // TODO: Remove from JSON data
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
        
        // TODO: Save changes to JSON/database
        Toast.makeText(this, "Assignment updated successfully!", Toast.LENGTH_LONG).show()
        
        // Return to previous page
        finish()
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
