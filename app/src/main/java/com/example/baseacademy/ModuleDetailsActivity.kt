package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONObject
import java.io.File

class ModuleDetailsActivity : AppCompatActivity() {
    
    private lateinit var moduleTitle: TextView
    private lateinit var moduleNumber: TextView
    private lateinit var moduleDescription: TextView
    private lateinit var materialsContainer: LinearLayout
    private lateinit var loadingMaterials: LinearLayout
    
    // Store current module data for editing
    private var currentModuleTitle: String = ""
    private var currentModuleDescription: String = ""
    private var moduleData: JSONObject? = null
    private var courseName: String = ""
    private var courseId: String = ""
    private var teacherId: String = ""
    private var moduleId: String = ""
    
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_module_details)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get module data from intent
        courseName = intent.getStringExtra("course_name") ?: ""
        courseId = intent.getStringExtra("course_id") ?: ""
        teacherId = intent.getStringExtra("teacher_id") ?: ""
        moduleId = intent.getStringExtra("module_id") ?: ""
        
        initializeViews()
        setupClickListeners()
        loadModuleData()
    }
    
    private fun initializeViews() {
        moduleTitle = findViewById(R.id.module_title)
        moduleNumber = findViewById(R.id.module_number)
        moduleDescription = findViewById(R.id.module_description)
        materialsContainer = findViewById(R.id.materials_container)
        loadingMaterials = findViewById(R.id.loading_materials)
    }
    
    private fun setupClickListeners() {
        val btnEditModule = findViewById<Button>(R.id.btn_edit_module)
        
        // Check if user is a teacher or student
        val session = SessionManager(this)
        val userType = session.getUserType()
        
        if (userType == "student") {
            // Hide edit button for students
            btnEditModule.visibility = android.view.View.GONE
        } else {
            // Show edit button for teachers
            btnEditModule.visibility = android.view.View.VISIBLE
        
        btnEditModule.setOnClickListener {
            val intent = Intent(this, EditModuleActivity::class.java)
                intent.putExtra("courseName", courseName)
                intent.putExtra("courseId", courseId)
                intent.putExtra("teacherId", teacherId)
                intent.putExtra("moduleId", moduleId)
                intent.putExtra("currentTitle", currentModuleTitle)
                intent.putExtra("currentDescription", currentModuleDescription)
                startActivityForResult(intent, 100)
            }
        }
        
        setupBottomNavigation()
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == 100 && resultCode == RESULT_OK) {
            // Module was updated, get the new data
            val updated = data?.getBooleanExtra("updated", false) ?: false
            if (updated) {
                val newTitle = data?.getStringExtra("newTitle") ?: currentModuleTitle
                val newDescription = data?.getStringExtra("newDescription") ?: currentModuleDescription
                
                // Update the stored data
                currentModuleTitle = newTitle
                currentModuleDescription = newDescription
                
                // Update the UI immediately
                moduleTitle.text = newTitle
                moduleDescription.text = newDescription
                
                // Show success message
                Toast.makeText(this, "Module updated successfully!", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun setupBottomNavigation() {
        val navDashboard = findViewById<LinearLayout>(R.id.nav_dashboard)
        val navCourses = findViewById<LinearLayout>(R.id.nav_courses)
        val navDiscussions = findViewById<LinearLayout>(R.id.nav_discussions)
        val navNotifications = findViewById<LinearLayout>(R.id.nav_notifications)
        val navProfile = findViewById<LinearLayout>(R.id.nav_profile)
        
        navDashboard.setOnClickListener {
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        navCourses.setOnClickListener {
            val intent = Intent(this, TeacherAllCoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        navDiscussions.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            startActivity(intent)
        }
        
        navNotifications.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navProfile.setOnClickListener {
            val intent = Intent(this, TeacherProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
    }
    
    private fun loadModuleData() {
        if (moduleId.isEmpty() || teacherId.isEmpty()) {
            Toast.makeText(this, "Module information not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        android.util.Log.d("ModuleDetailsActivity", "=== STARTING MODULE DATA LOAD ===")
        android.util.Log.d("ModuleDetailsActivity", "Teacher ID: $teacherId")
        android.util.Log.d("ModuleDetailsActivity", "Course ID: $courseId")
        android.util.Log.d("ModuleDetailsActivity", "Module ID: $moduleId")
        
        // Try multiple approaches to get the module data
        loadModuleDataWithRetry(0)
    }
    
    private fun loadModuleDataWithRetry(attempt: Int) {
        android.util.Log.d("ModuleDetailsActivity", "=== ATTEMPT ${attempt + 1} ===")
        
        val moduleRef = db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .document(moduleId)
        
        moduleRef.get()
            .addOnSuccessListener { document ->
                android.util.Log.d("ModuleDetailsActivity", "Document exists: ${document.exists()}")
                
                if (document.exists()) {
                    val data = document.data ?: emptyMap()
                    android.util.Log.d("ModuleDetailsActivity", "Raw document data: $data")
                    
                    // Extract all possible data
                    val title = extractString(data, "title") ?: "Untitled Module"
                    val description = extractString(data, "description") ?: "No description available"
                    
                    android.util.Log.d("ModuleDetailsActivity", "Extracted title: $title")
                    android.util.Log.d("ModuleDetailsActivity", "Extracted description: $description")
                    
                    // Extract attachments using multiple methods
                    val attachments = extractAttachments(data)
                    android.util.Log.d("ModuleDetailsActivity", "Extracted attachments: $attachments")
                    android.util.Log.d("ModuleDetailsActivity", "Attachments count: ${attachments.size}")
                    
                    // Extract external links
                    val externalLinks = extractExternalLinks(data)
                    android.util.Log.d("ModuleDetailsActivity", "Extracted external links: $externalLinks")
                    
                    // Store current module data for editing
                    currentModuleTitle = title
                    currentModuleDescription = description
                    
                    // Update UI
                    runOnUiThread {
                        moduleTitle.text = title
                        moduleNumber.text = "Module Details"
                        moduleDescription.text = description
                        loadingMaterials.visibility = android.view.View.GONE
                        loadMaterials(attachments, externalLinks)
                    }
                } else {
                    android.util.Log.e("ModuleDetailsActivity", "Document does not exist")
                    runOnUiThread {
                        loadingMaterials.visibility = android.view.View.GONE
                        Toast.makeText(this, "Module not found", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("ModuleDetailsActivity", "Error loading module: ${e.message}")
                
                if (attempt < 2) {
                    // Retry up to 3 times
                    android.util.Log.d("ModuleDetailsActivity", "Retrying in 1 second...")
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        loadModuleDataWithRetry(attempt + 1)
                    }, 1000)
                } else {
                    runOnUiThread {
                        loadingMaterials.visibility = android.view.View.GONE
                        Toast.makeText(this, "Error loading module: ${e.message}", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }
    }
    
    
    private fun loadMaterials(attachments: List<String>, externalLinks: List<String>) {
        materialsContainer.removeAllViews()
        
        // Debug logging
        android.util.Log.d("ModuleDetailsActivity", "=== LOADING MATERIALS ===")
        android.util.Log.d("ModuleDetailsActivity", "Attachments: $attachments")
        android.util.Log.d("ModuleDetailsActivity", "External Links: $externalLinks")
        android.util.Log.d("ModuleDetailsActivity", "Attachments count: ${attachments.size}")
        android.util.Log.d("ModuleDetailsActivity", "External Links count: ${externalLinks.size}")
        
        var hasAnyMaterials = false
        
        // Add external links if available
        externalLinks.forEach { link ->
            if (link.isNotBlank()) {
                android.util.Log.d("ModuleDetailsActivity", "Adding external link: $link")
                val linkView = createLinkView(link)
                materialsContainer.addView(linkView)
                hasAnyMaterials = true
            }
        }
        
        // Add attachments - handle both List<String> and other formats
        attachments.forEach { attachment ->
            android.util.Log.d("ModuleDetailsActivity", "Processing attachment: $attachment (type: ${attachment.javaClass.simpleName})")
            
            when (attachment) {
                is String -> {
                    if (attachment.isNotBlank()) {
                        android.util.Log.d("ModuleDetailsActivity", "Adding string attachment: $attachment")
                        
                        // Check if this is a stored file reference
                        if (attachment.startsWith("STORED_FILE:")) {
                            val parts = attachment.split(":")
                            if (parts.size >= 3) {
                                val fileId = parts[1]
                                val fileName = parts[2]
                                val materialView = createStoredFileView(fileId, fileName)
                                materialsContainer.addView(materialView)
                                hasAnyMaterials = true
                            }
                        } else {
                            val materialView = createAttachmentView(attachment)
                            materialsContainer.addView(materialView)
                            hasAnyMaterials = true
                        }
                    }
                }
                else -> {
                    android.util.Log.d("ModuleDetailsActivity", "Converting attachment to string: $attachment")
                    val attachmentStr = attachment.toString()
                    if (attachmentStr.isNotBlank()) {
                        if (attachmentStr.startsWith("STORED_FILE:")) {
                            val parts = attachmentStr.split(":")
                            if (parts.size >= 3) {
                                val fileId = parts[1]
                                val fileName = parts[2]
                                val materialView = createStoredFileView(fileId, fileName)
                                materialsContainer.addView(materialView)
                                hasAnyMaterials = true
                            }
                        } else {
                            val materialView = createAttachmentView(attachmentStr)
                            materialsContainer.addView(materialView)
                            hasAnyMaterials = true
                        }
                    }
                }
            }
        }
        
        // Show message if no materials
        if (!hasAnyMaterials) {
            android.util.Log.d("ModuleDetailsActivity", "No materials found, showing empty message")
            val noMaterialsView = createNoMaterialsView()
            materialsContainer.addView(noMaterialsView)
        } else {
            android.util.Log.d("ModuleDetailsActivity", "Materials found and displayed successfully")
        }
    }
    
    private fun createNoMaterialsView(): TextView {
        return TextView(this).apply {
            text = "No materials available for this module"
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            setPadding(16, 16, 16, 16)
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(16, 16, 16, 16)
            }
        }
    }
    
    private fun getMimeTypeFromFileName(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "txt" -> "text/plain"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "bmp" -> "image/bmp"
            "mp4" -> "video/mp4"
            "avi" -> "video/x-msvideo"
            "mov" -> "video/quicktime"
            "wmv" -> "video/x-ms-wmv"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "aac" -> "audio/aac"
            "zip" -> "application/zip"
            "rar" -> "application/x-rar-compressed"
            "7z" -> "application/x-7z-compressed"
            "html", "htm" -> "text/html"
            "css" -> "text/css"
            "js" -> "application/javascript"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "csv" -> "text/csv"
            else -> "application/octet-stream"
        }
    }
    
    private fun getAlternativeMimeType(fileName: String): String? {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "docx" -> "application/msword" // Try older Word format
            "xlsx" -> "application/vnd.ms-excel" // Try older Excel format
            "pptx" -> "application/vnd.ms-powerpoint" // Try older PowerPoint format
            else -> null
        }
    }
    
    private fun showFileTypeSpecificError(fileName: String) {
        val extension = fileName.substringAfterLast('.', "").uppercase()
        val appSuggestion = when (extension.lowercase()) {
            "docx", "doc" -> "Microsoft Word, Google Docs, or WPS Office"
            "xlsx", "xls" -> "Microsoft Excel, Google Sheets, or WPS Office"
            "pptx", "ppt" -> "Microsoft PowerPoint, Google Slides, or WPS Office"
            "pdf" -> "Adobe Acrobat Reader, Google PDF Viewer, or any PDF reader"
            "txt" -> "Any text editor"
            "jpg", "jpeg", "png", "gif" -> "Gallery app or any image viewer"
            "mp4", "avi", "mov" -> "Video player app"
            "mp3", "wav" -> "Music player app"
            else -> "an app that can open $extension files"
        }
        
        Toast.makeText(this, "No app available to open $fileName. Please install $appSuggestion.", Toast.LENGTH_LONG).show()
    }
    
    private fun openFileWithFallbacks(file: java.io.File, fileName: String, mimeType: String) {
        val uri = androidx.core.content.FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            file
        )
        
        // Strategy 1: Try with exact MIME type
        if (tryOpenFile(uri, mimeType, fileName)) {
            return
        }
        
        // Strategy 2: Try with alternative MIME types for Office documents
        val alternativeMimeType = getAlternativeMimeType(fileName)
        if (alternativeMimeType != null && tryOpenFile(uri, alternativeMimeType, fileName)) {
            return
        }
        
        // Strategy 3: Try with generic MIME type
        if (tryOpenFile(uri, "*/*", fileName)) {
            return
        }
        
        // Strategy 4: Try with common fallback MIME types
        val fallbackMimeTypes = getFallbackMimeTypes(fileName)
        for (fallbackMimeType in fallbackMimeTypes) {
            if (tryOpenFile(uri, fallbackMimeType, fileName)) {
                return
            }
        }
        
        // Strategy 5: Try with ACTION_SEND intent (share the file)
        if (tryShareFile(uri, fileName)) {
            return
        }
        
        // All strategies failed
        showFileTypeSpecificError(fileName)
    }
    
    private fun tryOpenFile(uri: android.net.Uri, mimeType: String, fileName: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            val resolveInfo = packageManager.queryIntentActivities(intent, 0)
            if (resolveInfo.isNotEmpty()) {
                startActivity(intent)
                Toast.makeText(this, "File opened: $fileName", Toast.LENGTH_SHORT).show()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("ModuleDetailsActivity", "Error trying to open file with MIME type $mimeType: ${e.message}")
            false
        }
    }
    
    private fun tryShareFile(uri: android.net.Uri, fileName: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            
            val resolveInfo = packageManager.queryIntentActivities(intent, 0)
            if (resolveInfo.isNotEmpty()) {
                startActivity(Intent.createChooser(intent, "Open $fileName with:"))
                Toast.makeText(this, "File shared: $fileName", Toast.LENGTH_SHORT).show()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("ModuleDetailsActivity", "Error trying to share file: ${e.message}")
            false
        }
    }
    
    private fun getFallbackMimeTypes(fileName: String): List<String> {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "docx" -> listOf("application/octet-stream", "application/zip")
            "xlsx" -> listOf("application/octet-stream", "application/zip")
            "pptx" -> listOf("application/octet-stream", "application/zip")
            "doc" -> listOf("application/octet-stream")
            "xls" -> listOf("application/octet-stream")
            "ppt" -> listOf("application/octet-stream")
            "pdf" -> listOf("application/octet-stream")
            "txt" -> listOf("text/plain", "application/octet-stream")
            "jpg", "jpeg", "png", "gif" -> listOf("image/*", "application/octet-stream")
            "mp4", "avi", "mov" -> listOf("video/*", "application/octet-stream")
            "mp3", "wav" -> listOf("audio/*", "application/octet-stream")
            else -> listOf("application/octet-stream")
        }
    }
    
    private fun extractString(data: Map<String, Any>, fieldName: String): String? {
        val value = data[fieldName]
        android.util.Log.d("ModuleDetailsActivity", "Extracting string $fieldName: $value (type: ${value?.javaClass?.simpleName})")
        
        return when (value) {
            is String -> if (value.isNotBlank()) value else null
            null -> null
            else -> {
                val stringValue = value.toString()
                if (stringValue.isNotBlank()) stringValue else null
            }
        }
    }
    
    private fun extractAttachments(data: Map<String, Any>): List<String> {
        android.util.Log.d("ModuleDetailsActivity", "=== EXTRACTING ATTACHMENTS ===")
        
        // Try multiple field names
        val possibleFields = listOf("attachments", "files", "materials", "documents")
        val allAttachments = mutableListOf<String>()
        
        possibleFields.forEach { fieldName ->
            val fieldValue = data[fieldName]
            android.util.Log.d("ModuleDetailsActivity", "Checking field '$fieldName': $fieldValue (type: ${fieldValue?.javaClass?.simpleName})")
            
            when (fieldValue) {
                is List<*> -> {
                    android.util.Log.d("ModuleDetailsActivity", "Field '$fieldName' is List with ${fieldValue.size} items")
                    fieldValue.forEach { item ->
                        when (item) {
                            is String -> {
                                if (item.isNotBlank()) {
                                    android.util.Log.d("ModuleDetailsActivity", "Adding attachment: $item")
                                    allAttachments.add(item)
                                }
                            }
                            null -> {
                                android.util.Log.d("ModuleDetailsActivity", "Skipping null item in $fieldName")
                            }
                            else -> {
                                val stringValue = item.toString()
                                if (stringValue.isNotBlank()) {
                                    android.util.Log.d("ModuleDetailsActivity", "Converting and adding attachment: $stringValue")
                                    allAttachments.add(stringValue)
                                }
                            }
                        }
                    }
                }
                is String -> {
                    if (fieldValue.isNotBlank()) {
                        android.util.Log.d("ModuleDetailsActivity", "Field '$fieldName' is single string: $fieldValue")
                        allAttachments.add(fieldValue)
                    }
                }
                null -> {
                    android.util.Log.d("ModuleDetailsActivity", "Field '$fieldName' is null")
                }
                else -> {
                    val stringValue = fieldValue.toString()
                    if (stringValue.isNotBlank()) {
                        android.util.Log.d("ModuleDetailsActivity", "Field '$fieldName' converted to string: $stringValue")
                        allAttachments.add(stringValue)
                    }
                }
            }
        }
        
        // Remove duplicates
        val uniqueAttachments = allAttachments.distinct()
        android.util.Log.d("ModuleDetailsActivity", "Final attachments: $uniqueAttachments")
        return uniqueAttachments
    }
    
    private fun extractExternalLinks(data: Map<String, Any>): List<String> {
        android.util.Log.d("ModuleDetailsActivity", "=== EXTRACTING EXTERNAL LINKS ===")
        
        val possibleFields = listOf("externalLinks", "links", "urls", "references")
        val allLinks = mutableListOf<String>()
        
        possibleFields.forEach { fieldName ->
            val fieldValue = data[fieldName]
            android.util.Log.d("ModuleDetailsActivity", "Checking field '$fieldName': $fieldValue (type: ${fieldValue?.javaClass?.simpleName})")
            
            when (fieldValue) {
                is List<*> -> {
                    fieldValue.forEach { item ->
                        when (item) {
                            is String -> {
                                if (item.isNotBlank()) {
                                    android.util.Log.d("ModuleDetailsActivity", "Adding link: $item")
                                    allLinks.add(item)
                                }
                            }
                            null -> {
                                android.util.Log.d("ModuleDetailsActivity", "Skipping null item in $fieldName")
                            }
                            else -> {
                                val stringValue = item.toString()
                                if (stringValue.isNotBlank()) {
                                    android.util.Log.d("ModuleDetailsActivity", "Converting and adding link: $stringValue")
                                    allLinks.add(stringValue)
                                }
                            }
                        }
                    }
                }
                is String -> {
                    if (fieldValue.isNotBlank()) {
                        android.util.Log.d("ModuleDetailsActivity", "Field '$fieldName' is single string: $fieldValue")
                        allLinks.add(fieldValue)
                    }
                }
                null -> {
                    android.util.Log.d("ModuleDetailsActivity", "Field '$fieldName' is null")
                }
                else -> {
                    val stringValue = fieldValue.toString()
                    if (stringValue.isNotBlank()) {
                        android.util.Log.d("ModuleDetailsActivity", "Field '$fieldName' converted to string: $stringValue")
                        allLinks.add(stringValue)
                    }
                }
            }
        }
        
        // Remove duplicates
        val uniqueLinks = allLinks.distinct()
        android.util.Log.d("ModuleDetailsActivity", "Final links: $uniqueLinks")
        return uniqueLinks
    }
    
    private fun createLinkView(externalLink: String): LinearLayout {
        val linkView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(16, 16, 16, 16)
            setBackgroundColor(resources.getColor(android.R.color.white, null))
        }
        
        val linkIcon = TextView(this).apply {
            text = "🔗"
            textSize = 18f
            setPadding(0, 0, 16, 0)
        }
        
        val linkText = TextView(this).apply {
            text = externalLink
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.holo_blue_dark, null))
            setOnClickListener {
                // Open external link
                try {
                    val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(externalLink))
                    startActivity(intent)
        } catch (e: Exception) {
                    Toast.makeText(this@ModuleDetailsActivity, "Cannot open link", Toast.LENGTH_SHORT).show()
                }
            }
        }
        
        linkView.addView(linkIcon)
        linkView.addView(linkText)
        return linkView
    }
    
    private fun createStoredFileView(fileId: String, fileName: String): LinearLayout {
        val materialView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(32, 24, 32, 24)
            background = resources.getDrawable(android.R.drawable.edit_text, theme)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 16)
            }
        }
        
        val fileIcon = TextView(this).apply {
            text = "📁" // Folder icon for stored files
            textSize = 18f
            setPadding(0, 0, 16, 0)
        }
        
        val fileNameText = TextView(this).apply {
            text = fileName
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.black, null))
            setOnClickListener {
                downloadStoredFile(fileId, fileName)
            }
        }
        
        materialView.addView(fileIcon)
        materialView.addView(fileNameText)
        
        return materialView
    }
    
    private fun downloadStoredFile(fileId: String, fileName: String) {
        android.util.Log.d("ModuleDetailsActivity", "Downloading stored file: $fileId")
        
        // Show loading
        Toast.makeText(this, "Downloading $fileName...", Toast.LENGTH_SHORT).show()
        
        // Get file from Firestore
        db.collection("fileStorage")
            .document(fileId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val base64Content = document.getString("content")
                    val storedFileType = document.getString("fileType") ?: ""
                    val storedMimeType = document.getString("mimeType")
                    
                    if (base64Content != null) {
                        try {
                            // Decode base64 content
                            val fileBytes = android.util.Base64.decode(base64Content, android.util.Base64.DEFAULT)
                            
                            // Save to local storage
                            val file = java.io.File(getExternalFilesDir(null), fileName)
                            file.writeBytes(fileBytes)
                            
                            // Get proper MIME type - use stored MIME type if available, otherwise detect from filename
                            val mimeType = storedMimeType ?: getMimeTypeFromFileName(fileName)
                            android.util.Log.d("ModuleDetailsActivity", "File: $fileName, MIME type: $mimeType")
                            
                            // Open the file with multiple fallback strategies
                            openFileWithFallbacks(file, fileName, mimeType)
                            
                        } catch (e: Exception) {
                            android.util.Log.e("ModuleDetailsActivity", "Error opening file: ${e.message}")
                            Toast.makeText(this, "Error opening file: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "File content not found", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "File not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("ModuleDetailsActivity", "Failed to download file: ${e.message}")
                Toast.makeText(this, "Failed to download file: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun createAttachmentView(attachmentUrl: String): LinearLayout {
        val attachmentView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(16, 16, 16, 16)
            setBackgroundColor(resources.getColor(android.R.color.white, null))
        }
        
        // Extract filename from URL or handle fallback format
        val fileName = when {
            attachmentUrl.startsWith("FILE: ") -> {
                // This is a fallback file name from when Storage failed
                attachmentUrl.substring(6) // Remove "FILE: " prefix
            }
            attachmentUrl.startsWith("file://") -> {
                // This is a local file
                File(attachmentUrl.substring(7)).name
            }
            else -> {
                // Regular URL - extract filename
                try {
                    val uri = android.net.Uri.parse(attachmentUrl)
                    uri.lastPathSegment ?: "Download File"
        } catch (e: Exception) {
                    "Download File"
                }
            }
        }
        
        val fileIcon = TextView(this).apply {
            text = when {
                attachmentUrl.startsWith("FILE: ") -> "⚠️" // Warning icon for non-downloadable files
                attachmentUrl.startsWith("file://") -> "📱" // Local file icon
                else -> "📎" // Regular file icon for downloadable files
            }
            textSize = 18f
            setPadding(0, 0, 16, 0)
        }
        
        val fileText = TextView(this).apply {
            text = fileName
            textSize = 14f
            setTextColor(when {
                attachmentUrl.startsWith("FILE: ") -> resources.getColor(android.R.color.holo_orange_dark, null) // Orange for non-downloadable
                attachmentUrl.startsWith("file://") -> resources.getColor(android.R.color.holo_green_dark, null) // Green for local files
                else -> resources.getColor(android.R.color.black, null) // Black for downloadable files
            })
            setOnClickListener {
                handleFileClick(attachmentUrl, fileName)
            }
        }
        
        attachmentView.addView(fileIcon)
        attachmentView.addView(fileText)
        return attachmentView
    }
    
    private fun handleFileClick(attachmentUrl: String, fileName: String) {
        android.util.Log.d("ModuleDetailsActivity", "File clicked: $attachmentUrl")
        
        when {
            attachmentUrl.startsWith("FILE: ") -> {
                // This is a fallback file - show message that it's not downloadable
                val message = "⚠️ File '$fileName' is not downloadable\n\nThis file was attached but couldn't be uploaded to storage. The file name is saved for reference."
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                android.util.Log.d("ModuleDetailsActivity", "Fallback file clicked: $fileName")
            }
            attachmentUrl.startsWith("file://") -> {
                // This is a local file - try to open it
                try {
                    val file = File(attachmentUrl.substring(7))
                    if (file.exists()) {
                        val intent = Intent(Intent.ACTION_VIEW)
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            "${packageName}.fileprovider",
                            file
                        )
                        intent.setDataAndType(uri, getMimeType(fileName))
                        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        startActivity(intent)
                        android.util.Log.d("ModuleDetailsActivity", "Opening local file: $fileName")
                    } else {
                        Toast.makeText(this, "File not found: $fileName", Toast.LENGTH_SHORT).show()
                        android.util.Log.e("ModuleDetailsActivity", "Local file not found: $attachmentUrl")
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Cannot open file: ${e.message}", Toast.LENGTH_SHORT).show()
                    android.util.Log.e("ModuleDetailsActivity", "Failed to open local file: $attachmentUrl", e)
                }
            }
            attachmentUrl.startsWith("https://") -> {
                // This is a real download URL
                try {
                    val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(attachmentUrl))
                    startActivity(intent)
                    android.util.Log.d("ModuleDetailsActivity", "Opening download URL: $attachmentUrl")
                } catch (e: Exception) {
                    Toast.makeText(this, "Cannot open file: ${e.message}", Toast.LENGTH_SHORT).show()
                    android.util.Log.e("ModuleDetailsActivity", "Failed to open URL: $attachmentUrl", e)
                }
            }
            else -> {
                // Unknown format
                Toast.makeText(this, "Unknown file format: $attachmentUrl", Toast.LENGTH_SHORT).show()
                android.util.Log.w("ModuleDetailsActivity", "Unknown attachment format: $attachmentUrl")
            }
        }
    }
    
    private fun getMimeType(fileName: String): String {
        return when (fileName.substringAfterLast(".", "").lowercase()) {
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "txt" -> "text/plain"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "zip" -> "application/zip"
            "rar" -> "application/x-rar-compressed"
            else -> "application/octet-stream"
        }
    }
    
    private fun createMaterialView(material: JSONObject): LinearLayout {
        val materialView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(48, 48, 48, 48)
            background = resources.getDrawable(R.drawable.bg_rounded_light, theme)
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }
        
        // File icon
        val iconContainer = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(192, 192)
            background = resources.getDrawable(R.drawable.bg_circle_green, theme)
            gravity = android.view.Gravity.CENTER
        }
        
        val fileIcon = android.widget.ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(120, 120)
            setImageResource(getFileTypeIcon(material.getString("type")))
            setColorFilter(resources.getColor(android.R.color.white, theme))
        }
        
        iconContainer.addView(fileIcon)
        
        // File info
        val fileInfoLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 48
            }
        }
        
        val fileNameText = TextView(this).apply {
            text = material.getString("name")
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val fileTypeText = TextView(this).apply {
            text = material.getString("type")
            textSize = 12f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        fileInfoLayout.addView(fileNameText)
        fileInfoLayout.addView(fileTypeText)
        
        materialView.addView(iconContainer)
        materialView.addView(fileInfoLayout)
        
        return materialView
    }
    
    private fun getFileTypeIcon(fileType: String): Int {
        return when {
            fileType.contains("PDF", true) -> R.drawable.ic_pdf
            fileType.contains("DOC", true) -> R.drawable.ic_doc
            fileType.contains("TXT", true) -> R.drawable.ic_file
            fileType.contains("IMAGE", true) || fileType.contains("JPG", true) || fileType.contains("PNG", true) -> R.drawable.ic_image
            fileType.contains("VIDEO", true) || fileType.contains("MP4", true) -> R.drawable.ic_video
            fileType.contains("AUDIO", true) || fileType.contains("MP3", true) -> R.drawable.ic_audio
            else -> R.drawable.ic_file
        }
    }
}
