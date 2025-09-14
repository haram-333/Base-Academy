package com.example.baseacademy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.io.File
import java.io.FileOutputStream
import java.util.*

class AddModuleActivity : AppCompatActivity() {
    
    private lateinit var inputModuleTitle: EditText
    private lateinit var inputModuleDescription: EditText
    private lateinit var externalLinksContainer: LinearLayout
    private lateinit var attachmentsContainer: LinearLayout
    private lateinit var btnAddModule: Button
    private lateinit var loadingOverlay: LinearLayout
    private lateinit var loadingProgress: ProgressBar
    private lateinit var loadingText: TextView
    
    private val attachedFiles = mutableListOf<Pair<Uri, String>>()
    private val attachedVideos = mutableListOf<Pair<Uri, String>>()
    private val externalLinks = mutableListOf<String>()
    
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    
    private var courseId: String = ""
    private var teacherId: String = ""
    private var courseName: String = ""
    private var currentModuleId: String? = null
    private var isModuleCreationInProgress = false
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_module)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get course information from intent
        courseId = intent.getStringExtra("courseId") ?: ""
        teacherId = intent.getStringExtra("teacherId") ?: ""
        courseName = intent.getStringExtra("courseName") ?: ""
        
        // Check if teacher ID is provided
        if (teacherId.isEmpty()) {
            Toast.makeText(this, "Teacher information not available", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        inputModuleTitle = findViewById(R.id.inputModuleTitle)
        inputModuleDescription = findViewById(R.id.inputModuleDescription)
        externalLinksContainer = findViewById(R.id.external_links_container)
        attachmentsContainer = findViewById(R.id.attachments_container)
        btnAddModule = findViewById(R.id.btnAddModule)
        loadingOverlay = findViewById(R.id.loading_overlay)
        loadingProgress = findViewById(R.id.loading_progress)
        loadingText = findViewById(R.id.loading_text)
    }
    
    private fun setupClickListeners() {
        val btnClose = findViewById<ImageButton>(R.id.btnClose)
        
        // Attach files button
        val btnAttachFiles = findViewById<Button>(R.id.btn_attach_files)
        
        // Add link button
        val btnAddLink = findViewById<Button>(R.id.btn_add_link)
        
        btnClose.setOnClickListener {
            finish()
        }
        
        btnAddModule.setOnClickListener {
            addModule()
        }
        
        
        
        btnAttachFiles.setOnClickListener {
            openFileChooser()
        }
        
        btnAddLink.setOnClickListener {
            showAddLinkDialog()
        }
        
        // Text input field click listeners
        inputModuleTitle.setOnClickListener {
            openTextEditor("title", inputModuleTitle.text.toString(), "Module Title", 200)
        }
        
        inputModuleDescription.setOnClickListener {
            openTextEditor("description", inputModuleDescription.text.toString(), "Module Description", 1000)
        }
    }
    
    private fun openTextEditor(fieldType: String, currentText: String, fieldLabel: String, maxLength: Int) {
        val intent = Intent(this, TextEditorActivity::class.java)
        intent.putExtra(TextEditorActivity.EXTRA_FIELD_TYPE, fieldType)
        intent.putExtra(TextEditorActivity.EXTRA_CURRENT_TEXT, currentText)
        intent.putExtra(TextEditorActivity.EXTRA_FIELD_LABEL, fieldLabel)
        intent.putExtra(TextEditorActivity.EXTRA_MAX_LENGTH, maxLength)
        
        // Debug logging
        android.util.Log.d("AddModuleActivity", "Opening text editor: fieldType=$fieldType, currentText='$currentText'")
        
        startActivityForResult(intent, 100)
    }
    
     override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        when (requestCode) {
            100 -> {
                // Text editor result
                if (resultCode == Activity.RESULT_OK) {
                    val resultText = data?.getStringExtra(TextEditorActivity.RESULT_TEXT) ?: ""
                    val fieldType = data?.getStringExtra(TextEditorActivity.EXTRA_FIELD_TYPE) ?: ""
                    
                    // Debug logging
                    android.util.Log.d("AddModuleActivity", "Received result: fieldType=$fieldType, text='$resultText'")
                    
                    when (fieldType) {
                        "title" -> {
                            // Temporarily make focusable to ensure setText works
                            inputModuleTitle.isFocusable = true
                            inputModuleTitle.setText(resultText)
                            inputModuleTitle.isFocusable = false
                            inputModuleTitle.hint = if (resultText.isEmpty()) "e.g., Introduction to Algebra" else ""
                            android.util.Log.d("AddModuleActivity", "Updated title field with: '$resultText'")
                        }
                        "description" -> {
                            // Temporarily make focusable to ensure setText works
                            inputModuleDescription.isFocusable = true
                            inputModuleDescription.setText(resultText)
                            inputModuleDescription.isFocusable = false
                            inputModuleDescription.hint = if (resultText.isEmpty()) "Provide a brief overview of the module..." else ""
                            android.util.Log.d("AddModuleActivity", "Updated description field with: '$resultText'")
                        }
                    }
                }
            }
            200 -> {
                // File attachment result
                if (resultCode == RESULT_OK && data != null) {
                    val uri = data.data
                    if (uri != null) {
                        try {
                            val fileName = getFileName(uri)
                            // Determine if it's a video/image or regular file
                            val isMedia = isVideoOrImage(fileName)
                            if (isMedia) {
                                attachedVideos.add(Pair(uri, fileName))
                                addFileToAttachmentsList(uri, fileName, true)
                            } else {
                                attachedFiles.add(Pair(uri, fileName))
                                addFileToAttachmentsList(uri, fileName, false)
                            }
                            Toast.makeText(this, "File attached: $fileName", Toast.LENGTH_SHORT).show()
                        } catch (e: Exception) {
                            Toast.makeText(this, "Error attaching file", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }
    
    private fun showAddLinkDialog() {
        val editText = EditText(this).apply {
            hint = "https://example.com"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_URI
            setPadding(32, 32, 32, 32)
        }
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Add External Link")
            .setMessage("Enter the URL:")
            .setView(editText)
            .setPositiveButton("Add") { _, _ ->
                val url = editText.text.toString().trim()
                if (url.isNotEmpty()) {
                    if (isValidUrl(url)) {
                        addExternalLink(url)
                    } else {
                        Toast.makeText(this, "Please enter a valid URL", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun isValidUrl(url: String): Boolean {
        return try {
            val pattern = android.util.Patterns.WEB_URL
            pattern.matcher(url).matches()
        } catch (e: Exception) {
            false
        }
    }
    
    private fun addExternalLink(url: String) {
        externalLinks.add(url)
        addLinkToContainer(url)
    }
    
    private fun addLinkToContainer(url: String) {
        val linkView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(resources.getColor(android.R.color.white, null))
            elevation = 2f
        }
        
        val linkIcon = TextView(this).apply {
            text = "🔗"
            textSize = 16f
            setPadding(0, 0, 12, 0)
        }
        
        val linkText = TextView(this).apply {
            text = url
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.holo_blue_dark, null))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        
        val removeButton = ImageButton(this).apply {
            setImageResource(R.drawable.ic_close)
            background = resources.getDrawable(android.R.drawable.btn_default, theme)
            setPadding(8, 8, 8, 8)
            setOnClickListener {
                externalLinks.remove(url)
                externalLinksContainer.removeView(linkView)
            }
        }
        
        linkView.addView(linkIcon)
        linkView.addView(linkText)
        linkView.addView(removeButton)
        
        // Insert before the "Add External Link" button
        val addButtonIndex = externalLinksContainer.childCount - 1
        externalLinksContainer.addView(linkView, addButtonIndex)
    }
    
    private fun addModule() {
        val title = inputModuleTitle.text.toString().trim()
        val description = inputModuleDescription.text.toString().trim()
        
        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter module title", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (description.isEmpty()) {
            Toast.makeText(this, "Please enter module description", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Validate external links if provided
        for (link in externalLinks) {
            if (!isValidUrl(link)) {
                Toast.makeText(this, "Please enter valid URLs for all external links", Toast.LENGTH_SHORT).show()
                return
            }
        }
        
        if (courseId.isEmpty() || teacherId.isEmpty()) {
            Toast.makeText(this, "Course information not available", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading overlay
        showLoadingOverlay("Creating module...")
        
        // Create module data
        val moduleId = UUID.randomUUID().toString()
        currentModuleId = moduleId
        isModuleCreationInProgress = true
        
        val moduleData = hashMapOf(
            "id" to moduleId,
            "title" to title,
            "description" to description,
            "externalLinks" to externalLinks.toList(),
            "attachments" to mutableListOf<String>(),
            "status" to "draft", // Mark as draft initially
            "createdAt" to com.google.firebase.Timestamp.now(),
            "updatedAt" to com.google.firebase.Timestamp.now()
        )
        
        
        // Upload files first, then save module
        uploadAttachmentsAndSaveModule(moduleId, moduleData)
    }
    
    private fun uploadAttachmentsAndSaveModule(moduleId: String, moduleData: HashMap<String, Any>) {
        val allAttachments = attachedFiles + attachedVideos
        val uploadedUrls = mutableListOf<String>()
        var completedUploads = 0
        
        if (allAttachments.isEmpty()) {
            // No files to upload, save module directly
            android.util.Log.d("AddModuleActivity", "No files to upload, saving module without attachments")
            saveModuleToFirebase(moduleId, moduleData, uploadedUrls)
            return
        }
        
        // Check if Firebase Storage is available
        checkFirebaseStorageAvailability(moduleId, moduleData, allAttachments, uploadedUrls)
    }
    
    private fun checkFirebaseStorageAvailability(moduleId: String, moduleData: HashMap<String, Any>, allAttachments: List<Pair<Uri, String>>, uploadedUrls: MutableList<String>) {
        android.util.Log.d("AddModuleActivity", "=== CHECKING FIREBASE STORAGE AVAILABILITY ===")
        android.util.Log.d("AddModuleActivity", "Storage bucket: ${storage.app.options.storageBucket}")
        
        // Try a simpler approach - just attempt to upload directly
        // If it fails, we'll use the fallback
        uploadFilesToStorage(moduleId, moduleData, allAttachments, uploadedUrls)
    }
    
    private fun uploadFilesToStorage(moduleId: String, moduleData: HashMap<String, Any>, allAttachments: List<Pair<Uri, String>>, uploadedUrls: MutableList<String>) {
        android.util.Log.d("AddModuleActivity", "=== UPLOADING FILES TO STORAGE ===")
        
        var completedUploads = 0
        
        // Upload each file
        allAttachments.forEach { (uri, fileName) ->
            try {
                // Validate file URI before upload
                val inputStream = contentResolver.openInputStream(uri)
                if (inputStream == null) {
                    // File is not accessible, use fallback
                    android.util.Log.w("AddModuleActivity", "File '$fileName' is not accessible, using fallback")
                    uploadedUrls.add("FILE: $fileName")
                    completedUploads++
                    
                    android.util.Log.d("AddModuleActivity", "Added fallback for inaccessible '$fileName', completed: $completedUploads/${allAttachments.size}")
                    
                    if (completedUploads == allAttachments.size) {
                        // All files processed, save module with any successful uploads or fallbacks
                        android.util.Log.d("AddModuleActivity", "All uploads processed, saving module with ${uploadedUrls.size} attachments")
                        saveModuleToFirebase(moduleId, moduleData, uploadedUrls)
                    }
                    return@forEach
                }
                inputStream.close()
                
                // Use a simpler path structure to avoid potential issues
                val storageRef = storage.reference
                    .child("uploads")
                    .child(moduleId)
                    .child(fileName)
                
                android.util.Log.d("AddModuleActivity", "=== UPLOADING FILE ===")
                android.util.Log.d("AddModuleActivity", "File: $fileName")
                android.util.Log.d("AddModuleActivity", "Storage path: uploads/$moduleId/$fileName")
                android.util.Log.d("AddModuleActivity", "URI: $uri")
                
                storageRef.putFile(uri)
                    .addOnSuccessListener { taskSnapshot ->
                        android.util.Log.d("AddModuleActivity", "File upload successful: $fileName")
                        taskSnapshot.storage.downloadUrl.addOnSuccessListener { downloadUrl ->
                            android.util.Log.d("AddModuleActivity", "Download URL: $downloadUrl")
                            uploadedUrls.add(downloadUrl.toString())
                            completedUploads++
                            
                            android.util.Log.d("AddModuleActivity", "Completed uploads: $completedUploads/${allAttachments.size}")
                            
                            if (completedUploads == allAttachments.size) {
                                // All files processed, save module
                                android.util.Log.d("AddModuleActivity", "All uploads complete, saving module")
                                saveModuleToFirebase(moduleId, moduleData, uploadedUrls)
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.e("AddModuleActivity", "Failed to upload file '$fileName': ${e.message}")
                        android.util.Log.e("AddModuleActivity", "Error details: ${e.message}")
                        
                        // Try to save file locally and create a local URL
                        try {
                            val localFileUrl = saveFileLocally(uri, fileName)
                            if (localFileUrl != null) {
                                uploadedUrls.add(localFileUrl)
                                android.util.Log.d("AddModuleActivity", "Saved file locally: $localFileUrl")
                            } else {
                                uploadedUrls.add("FILE: $fileName")
                                android.util.Log.d("AddModuleActivity", "Local save failed, using fallback for '$fileName'")
                            }
                        } catch (e: Exception) {
                            uploadedUrls.add("FILE: $fileName")
                            android.util.Log.e("AddModuleActivity", "Local save exception for '$fileName': ${e.message}")
                        }
                        
                        completedUploads++
                        android.util.Log.d("AddModuleActivity", "Completed uploads: $completedUploads/${allAttachments.size}")
                        
                        if (completedUploads == allAttachments.size) {
                            // All files processed, save module with any successful uploads or fallbacks
                            android.util.Log.d("AddModuleActivity", "All uploads processed, saving module with ${uploadedUrls.size} attachments")
                            saveModuleToFirebase(moduleId, moduleData, uploadedUrls)
                        }
                    }
            } catch (e: Exception) {
                android.util.Log.e("AddModuleActivity", "Error accessing file '$fileName': ${e.message}")
                
                // Add fallback file name instead of URL
                uploadedUrls.add("FILE: $fileName")
                completedUploads++
                
                android.util.Log.d("AddModuleActivity", "Added fallback for '$fileName' due to exception, completed: $completedUploads/${allAttachments.size}")
                
                if (completedUploads == allAttachments.size) {
                    // All files processed, save module with any successful uploads or fallbacks
                    android.util.Log.d("AddModuleActivity", "All uploads processed, saving module with ${uploadedUrls.size} attachments")
                    saveModuleToFirebase(moduleId, moduleData, uploadedUrls)
                }
            }
        }
    }
    
    private fun saveFileLocally(uri: Uri, fileName: String): String? {
        return try {
            android.util.Log.d("AddModuleActivity", "Attempting to save file locally: $fileName")
            
            // Create a local file in the app's external files directory
            val localFile = File(getExternalFilesDir(null), "module_files/$fileName")
            localFile.parentFile?.mkdirs()
            
            // Copy the file from URI to local storage
            val inputStream = contentResolver.openInputStream(uri)
            val outputStream = FileOutputStream(localFile)
            
            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            
            // Create a file:// URL that can be used to access the file
            val localUrl = "file://${localFile.absolutePath}"
            android.util.Log.d("AddModuleActivity", "File saved locally at: $localUrl")
            localUrl
            
        } catch (e: Exception) {
            android.util.Log.e("AddModuleActivity", "Failed to save file locally: ${e.message}")
            null
        }
    }
    
    private fun saveModuleToFirebase(moduleId: String, moduleData: HashMap<String, Any>, uploadedUrls: List<String>) {
        // Update module data with uploaded file URLs
        // Ensure attachments is always a proper list
        val finalAttachments = mutableListOf<String>()
        
        // Add any existing attachments
        val existingAttachments = moduleData["attachments"]
        when (existingAttachments) {
            is List<*> -> {
                existingAttachments.forEach { item ->
                    if (item is String && item.isNotBlank()) {
                        finalAttachments.add(item)
                    }
                }
            }
            is String -> {
                if (existingAttachments.isNotBlank()) {
                    finalAttachments.add(existingAttachments)
                }
            }
        }
        
        // Add new uploaded URLs
        finalAttachments.addAll(uploadedUrls.filter { it.isNotBlank() })
        
        // Set the final attachments list
        moduleData["attachments"] = finalAttachments
        
        // Mark module as complete and ready for publication
        moduleData["status"] = "published"
        moduleData["completedAt"] = com.google.firebase.Timestamp.now()
        
        // Generate module number (will be set after counting existing modules)
        moduleData["moduleNumber"] = 0 // Temporary, will be updated
        
        // Debug logging
        android.util.Log.d("AddModuleActivity", "=== SAVING MODULE ===")
        android.util.Log.d("AddModuleActivity", "Module ID: $moduleId")
        android.util.Log.d("AddModuleActivity", "Uploaded URLs: $uploadedUrls")
        android.util.Log.d("AddModuleActivity", "URLs count: ${uploadedUrls.size}")
        android.util.Log.d("AddModuleActivity", "Final attachments: $finalAttachments")
        android.util.Log.d("AddModuleActivity", "Final attachments count: ${finalAttachments.size}")
        android.util.Log.d("AddModuleActivity", "Module data: $moduleData")
        
        // Save to Firebase using a transaction to ensure atomicity
        val moduleRef = db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .document(moduleId)
        
        // First, get the count of existing modules to generate module number
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .whereEqualTo("status", "published")
            .get()
            .addOnSuccessListener { snapshot ->
                // Generate module number (next number after existing modules)
                val moduleNumber = snapshot.size() + 1
                moduleData["moduleNumber"] = moduleNumber
                
                // Use transaction to ensure the module is saved completely or not at all
                db.runTransaction { transaction ->
                    // Set the module data
                    transaction.set(moduleRef, moduleData)
                    null // Transaction must return null
                }
                .addOnSuccessListener {
                    // Mark module creation as completed
                    isModuleCreationInProgress = false
                    currentModuleId = null
                    
                    // Send notifications to enrolled students
                    sendModuleNotification(moduleId, moduleData["title"] as String)
                    
                    hideLoadingOverlay()
                    Toast.makeText(this, "Module '${moduleData["title"]}' created successfully!", Toast.LENGTH_LONG).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    // Mark module creation as failed and cleanup
                    isModuleCreationInProgress = false
                    cleanupFailedModule(moduleId)
                    currentModuleId = null
                    
                    hideLoadingOverlay()
                    Toast.makeText(this, "Failed to create module: ${e.message}", Toast.LENGTH_LONG).show()
                    android.util.Log.e("AddModuleActivity", "Failed to save module: ${e.message}")
                }
            }
    }
    
    private fun sendModuleNotification(moduleId: String, moduleTitle: String) {
        // Send push notification
        NotificationSender.sendModuleNotification(
            context = this,
            courseId = courseId,
            courseName = courseName,
            moduleId = moduleId,
            moduleTitle = moduleTitle,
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
                        "title" to "New Module Available",
                        "message" to "A new module '$moduleTitle' has been added to $courseName",
                        "type" to "module",
                        "courseId" to courseId,
                        "teacherId" to teacherId,
                        "courseName" to courseName,
                        "moduleId" to moduleId,
                        "moduleTitle" to moduleTitle,
                        "createdAt" to com.google.firebase.Timestamp.now(),
                        "read" to false
                    )
                    
                    // Save notification to student's notifications
                    // Send notification via FCM (which also saves to Firebase)
                    showSystemNotification(studentId, moduleTitle, courseName, courseId, teacherId, moduleId)
                }
            }
    }
    
    private fun showSystemNotification(
        studentId: String,
        moduleTitle: String,
        courseName: String,
        courseId: String,
        teacherId: String,
        moduleId: String
    ) {
        android.util.Log.d("AddModuleActivity", "showSystemNotification called")
        android.util.Log.d("AddModuleActivity", "studentId: $studentId, moduleTitle: $moduleTitle")
        
        // Always send FCM notification for push notifications (works when app is closed)
        FCMNotificationHelper.sendNotificationViaFirebase(
            studentId = studentId,
            title = "New Module Added",
            message = "A new module '$moduleTitle' has been added to $courseName",
            type = "module",
            courseId = courseId,
            teacherId = teacherId,
            moduleId = moduleId,
            courseName = courseName
        )
        
        android.util.Log.d("AddModuleActivity", "FCM notification sent")
    }
    
    
    private fun isAppInBackground(): Boolean {
        // Simple check - in a real app you might want more sophisticated background detection
        return !isTaskRoot
    }
    
    
    
    private fun showLoadingOverlay(message: String) {
        loadingText.text = message
        loadingOverlay.visibility = View.VISIBLE
        btnAddModule.isEnabled = false
    }
    
    private fun hideLoadingOverlay() {
        loadingOverlay.visibility = View.GONE
        btnAddModule.isEnabled = true
    }
    
    override fun onDestroy() {
        super.onDestroy()
        // Cleanup any incomplete module creation
        if (isModuleCreationInProgress && currentModuleId != null) {
            cleanupFailedModule(currentModuleId!!)
        }
    }
    
    override fun onBackPressed() {
        // Cleanup any incomplete module creation before going back
        if (isModuleCreationInProgress && currentModuleId != null) {
            cleanupFailedModule(currentModuleId!!)
        }
        super.onBackPressed()
    }
    
    private fun cleanupFailedModule(moduleId: String) {
        // Remove any incomplete module from Firebase
        val moduleRef = db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .document(moduleId)
        
        moduleRef.delete()
            .addOnSuccessListener {
                android.util.Log.d("AddModuleActivity", "Cleaned up incomplete module: $moduleId")
            }
            .addOnFailureListener { e ->
                android.util.Log.e("AddModuleActivity", "Failed to cleanup module $moduleId: ${e.message}")
            }
    }
    
    
    private fun openFileChooser() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            // Allow all file types
            intent.type = "*/*"
            intent.addCategory(Intent.CATEGORY_OPENABLE)
            startActivityForResult(Intent.createChooser(intent, "Select Any File"), 200)
        } catch (e: Exception) {
            Toast.makeText(this, "File picker not available", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun addFileToAttachmentsList(uri: Uri, fileName: String, isVideo: Boolean = false) {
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
            setImageResource(if (isVideo) R.drawable.ic_video else getFileTypeIcon(fileName))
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
            text = if (isVideo) "Media attached" else "File attached"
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
                removeFileFromAttachments(uri, fileItemView, isVideo)
            }
        }
        
        fileItemView.addView(iconContainer)
        fileItemView.addView(fileInfoLayout)
        fileItemView.addView(removeButton)
        
        attachmentsContainer.addView(fileItemView)
    }
    
    private fun removeFileFromAttachments(uri: Uri, fileItemView: LinearLayout, isVideo: Boolean = false) {
        // Remove from the appropriate list
        if (isVideo) {
            attachedVideos.removeAll { it.first == uri }
        } else {
            attachedFiles.removeAll { it.first == uri }
        }
        
        // Remove from UI
        attachmentsContainer.removeView(fileItemView)
        
        // Show confirmation
        Toast.makeText(this, if (isVideo) "Media removed" else "File removed", Toast.LENGTH_SHORT).show()
    }
    
    private fun isVideoOrImage(fileName: String): Boolean {
        return fileName.endsWith(".mp4", true) || fileName.endsWith(".avi", true) || 
               fileName.endsWith(".mov", true) || fileName.endsWith(".wmv", true) ||
               fileName.endsWith(".jpg", true) || fileName.endsWith(".jpeg", true) ||
               fileName.endsWith(".png", true) || fileName.endsWith(".gif", true) ||
               fileName.endsWith(".bmp", true) || fileName.endsWith(".webp", true)
    }
    
    private fun getFileTypeIcon(fileName: String): Int {
        return when {
            fileName.endsWith(".pdf", true) -> R.drawable.ic_pdf
            fileName.endsWith(".doc", true) || fileName.endsWith(".docx", true) -> R.drawable.ic_doc
            fileName.endsWith(".txt", true) -> R.drawable.ic_file
            fileName.endsWith(".jpg", true) || fileName.endsWith(".png", true) -> R.drawable.ic_image
            fileName.endsWith(".mp4", true) || fileName.endsWith(".avi", true) -> R.drawable.ic_video
            fileName.endsWith(".mp3", true) || fileName.endsWith(".wav", true) -> R.drawable.ic_audio
            else -> R.drawable.ic_file
        }
    }
    
    private fun getFileName(uri: android.net.Uri): String {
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
}
