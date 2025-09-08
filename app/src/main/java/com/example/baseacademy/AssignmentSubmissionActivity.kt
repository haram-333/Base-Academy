package com.example.baseacademy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AssignmentSubmissionActivity : AppCompatActivity() {
    
    private lateinit var etTitle: EditText
    private lateinit var btnUploadFile: Button
    private lateinit var btnSubmit: Button
    private lateinit var resource1: TextView
    private lateinit var resource2: TextView
    private lateinit var uploadedFilesContainer: LinearLayout
    
    private val uploadedFiles = mutableListOf<Pair<Uri, String>>()
    private var assignmentTitle: String = ""
    private var assignmentDueDate: String = ""
    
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
        
        initializeViews()
        setupClickListeners()
        updateAssignmentInfo()
    }
    
    private fun initializeViews() {
        etTitle = findViewById(R.id.et_title)
        btnUploadFile = findViewById(R.id.btn_upload_file)
        btnSubmit = findViewById(R.id.btn_submit)
        resource1 = findViewById(R.id.resource1)
        resource2 = findViewById(R.id.resource2)
        uploadedFilesContainer = findViewById(R.id.uploaded_files_container)
    }
    
    private fun setupClickListeners() {
        btnUploadFile.setOnClickListener {
            openFilePicker()
        }
        
        btnSubmit.setOnClickListener {
            submitAssignment()
        }
        
        resource1.setOnClickListener {
            Toast.makeText(this, "Opening assignment_brief.pdf", Toast.LENGTH_SHORT).show()
        }
        
        resource2.setOnClickListener {
            Toast.makeText(this, "Opening style_guide.docx", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun updateAssignmentInfo() {
        // Update the title with assignment name
        etTitle.setText(assignmentTitle)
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
        uploadedFilesContainer.visibility = if (uploadedFiles.isNotEmpty()) {
            android.view.View.VISIBLE
        } else {
            android.view.View.GONE
        }
    }
    
    private fun submitAssignment() {
        val title = etTitle.text.toString().trim()
        
        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter a title for your submission", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (uploadedFiles.isEmpty()) {
            Toast.makeText(this, "Please select at least one file to upload", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Simulate submission process
        btnSubmit.isEnabled = false
        btnSubmit.text = "Submitting..."
        
        // Simulate network delay
        btnSubmit.postDelayed({
            // Reset button
            btnSubmit.isEnabled = true
            btnSubmit.text = "Submit"
            
            // Show success message with file count
            val fileCount = uploadedFiles.size
            val message = if (fileCount == 1) {
                "Assignment submitted successfully with 1 file!"
            } else {
                "Assignment submitted successfully with $fileCount files!"
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            
            // Close activity
            finish()
        }, 2000)
    }
}
