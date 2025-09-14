package com.example.baseacademy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONObject
import org.json.JSONArray
import java.io.InputStream
import java.nio.charset.Charset

class EditModuleActivity : AppCompatActivity() {
    
    private lateinit var moduleTitle: TextView
    private lateinit var moduleNumber: TextView
    private lateinit var inputModuleTitle: EditText
    private lateinit var inputModuleDescription: EditText
    private lateinit var materialsContainer: LinearLayout
    private lateinit var btnSaveChanges: Button
    private lateinit var btnAddMaterial: Button
    private lateinit var btnChooseFile: Button
    private lateinit var inputMaterialTitle: EditText
    private lateinit var inputMaterialType: EditText
    private lateinit var inputFileSize: EditText
    private lateinit var attachedFilesContainer: LinearLayout
    
    private val attachedFiles = mutableListOf<Pair<Uri, String>>()
    private val storedFileIds = mutableListOf<String>()
    private lateinit var loadingOverlay: LinearLayout
    private lateinit var loadingProgress: ProgressBar
    private lateinit var loadingText: TextView
    
    private lateinit var courseName: String
    private lateinit var courseId: String
    private lateinit var teacherId: String
    private lateinit var moduleId: String
    private var currentTitle: String = ""
    private var currentDescription: String = ""
    
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_module)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        courseName = intent.getStringExtra("courseName") ?: ""
        courseId = intent.getStringExtra("courseId") ?: ""
        teacherId = intent.getStringExtra("teacherId") ?: ""
        moduleId = intent.getStringExtra("moduleId") ?: ""
        currentTitle = intent.getStringExtra("currentTitle") ?: ""
        currentDescription = intent.getStringExtra("currentDescription") ?: ""
        
        if (courseName.isEmpty() || courseId.isEmpty() || teacherId.isEmpty() || moduleId.isEmpty()) {
            Toast.makeText(this, "Module information not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        loadModuleData()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun initializeViews() {
        moduleTitle = findViewById(R.id.module_title)
        moduleNumber = findViewById(R.id.module_number)
        inputModuleTitle = findViewById(R.id.input_module_title)
        inputModuleDescription = findViewById(R.id.input_module_description)
        materialsContainer = findViewById(R.id.materials_container)
        btnSaveChanges = findViewById(R.id.btn_save_changes)
        btnAddMaterial = findViewById(R.id.btn_add_material)
        btnChooseFile = findViewById(R.id.btn_choose_file)
        inputMaterialTitle = findViewById(R.id.input_material_title)
        inputMaterialType = findViewById(R.id.input_material_type)
        inputFileSize = findViewById(R.id.input_file_size)
        attachedFilesContainer = findViewById(R.id.attached_files_container)
        loadingOverlay = findViewById(R.id.loading_overlay)
        loadingProgress = findViewById(R.id.loading_progress)
        loadingText = findViewById(R.id.loading_text)
        
        // Set current values
        inputModuleTitle.setText(currentTitle)
        inputModuleDescription.setText(currentDescription)
        moduleTitle.text = "Edit Module"
        moduleNumber.text = "Module" // Will be updated when data loads
    }
    
    private fun loadModuleData() {
        // Load module data from Firebase to ensure we have the latest data
        if (moduleId.isNotEmpty() && teacherId.isNotEmpty() && courseId.isNotEmpty()) {
            db.collection("teachers")
                .document(teacherId)
                .collection("courses")
                .document(courseId)
                .collection("modules")
                .document(moduleId)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val title = document.getString("title") ?: ""
                        val description = document.getString("description") ?: ""
                        val moduleNumberValue = document.getLong("moduleNumber") ?: 0L
                        
                        // Update the input fields with the latest data
                        inputModuleTitle.setText(title)
                        inputModuleDescription.setText(description)
                        moduleNumber.text = if (moduleNumberValue > 0) "Module $moduleNumberValue" else "Module"
                        
                        // Store current values
                        currentTitle = title
                        currentDescription = description
                        
                        // Load materials
                        loadMaterialsFromFirebase(document)
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to load module data: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }
    
    private fun loadMaterialsFromFirebase(document: com.google.firebase.firestore.DocumentSnapshot) {
        try {
            val attachments = document.get("attachments")
            if (attachments != null) {
                when (attachments) {
                    is List<*> -> {
                        // Handle List<String> format
                        val attachmentList = attachments.filterIsInstance<String>()
                        displayMaterials(attachmentList)
                    }
                    is String -> {
                        // Handle single string
                        displayMaterials(listOf(attachments))
                    }
                    else -> {
                        android.util.Log.d("EditModuleActivity", "Unknown attachments format: ${attachments::class.java}")
                    }
                }
            } else {
                android.util.Log.d("EditModuleActivity", "No attachments found in module")
            }
        } catch (e: Exception) {
            android.util.Log.e("EditModuleActivity", "Error loading materials: ${e.message}")
        }
    }
    
    private fun displayMaterials(attachments: List<String>) {
        materialsContainer.removeAllViews()
        
        if (attachments.isEmpty()) {
            // Show empty state
            val emptyView = TextView(this).apply {
                text = "No materials added yet"
                textSize = 14f
                setTextColor(resources.getColor(android.R.color.darker_gray, theme))
                gravity = android.view.Gravity.CENTER
                setPadding(0, 32, 0, 32)
            }
            materialsContainer.addView(emptyView)
        } else {
            attachments.forEachIndexed { index, attachment ->
                val materialView = createAttachmentView(attachment, index)
                materialsContainer.addView(materialView)
            }
        }
    }
    
    private fun createAttachmentView(attachmentUrl: String, index: Int): LinearLayout {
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
            tag = attachmentUrl // Store attachment URL for removal
        }
        
        // File icon
        val iconContainer = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(192, 192)
            background = resources.getDrawable(R.drawable.bg_circle_green, theme)
            gravity = android.view.Gravity.CENTER
        }
        
        val fileIcon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(120, 120)
            setImageResource(getFileTypeIcon(attachmentUrl))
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
        
        val fileName = getFileNameFromUrl(attachmentUrl)
        val fileNameText = TextView(this).apply {
            text = fileName
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val fileTypeText = TextView(this).apply {
            text = getFileTypeFromUrl(attachmentUrl)
            textSize = 12f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        fileInfoLayout.addView(fileNameText)
        fileInfoLayout.addView(fileTypeText)
        
        // Delete button
        val deleteButton = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(80, 80)
            background = resources.getDrawable(android.R.drawable.btn_default, theme)
            setImageResource(R.drawable.ic_close)
            setColorFilter(resources.getColor(android.R.color.darker_gray, theme))
            setOnClickListener {
                removeMaterial(index, materialView)
            }
        }
        
        // Make the material view clickable
        materialView.setOnClickListener {
            handleFileClick(attachmentUrl, fileName)
        }
        
        materialView.addView(iconContainer)
        materialView.addView(fileInfoLayout)
        materialView.addView(deleteButton)
        
        return materialView
    }
    
    private fun getFileNameFromUrl(url: String): String {
        return when {
            url.startsWith("FILE: ") -> url.substring(6)
            url.startsWith("file://") -> {
                val fileName = url.substringAfterLast("/")
                if (fileName.isNotEmpty()) fileName else "Local File"
            }
            url.startsWith("https://") -> {
                val fileName = url.substringAfterLast("/")
                if (fileName.isNotEmpty()) fileName else "Downloaded File"
            }
            else -> "Unknown File"
        }
    }
    
    private fun getFileTypeFromUrl(url: String): String {
        val fileName = getFileNameFromUrl(url)
        return fileName.substringAfterLast(".", "Unknown")
    }
    
    private fun getFileTypeIcon(url: String): Int {
        val fileType = getFileTypeFromUrl(url).lowercase()
        return when {
            fileType.contains("pdf") -> R.drawable.ic_pdf
            fileType.contains("doc") || fileType.contains("docx") -> R.drawable.ic_doc
            fileType.contains("ppt") || fileType.contains("pptx") -> R.drawable.ic_presentation
            fileType.contains("xls") || fileType.contains("xlsx") -> R.drawable.ic_spreadsheet
            fileType.contains("jpg") || fileType.contains("jpeg") || fileType.contains("png") -> R.drawable.ic_image
            fileType.contains("mp4") || fileType.contains("avi") || fileType.contains("mov") -> R.drawable.ic_video
            fileType.contains("mp3") || fileType.contains("wav") || fileType.contains("m4a") -> R.drawable.ic_audio
            else -> R.drawable.ic_file
        }
    }
    
    private fun handleFileClick(attachmentUrl: String, fileName: String) {
        when {
            attachmentUrl.startsWith("FILE: ") -> {
                Toast.makeText(this, "File: $fileName (Fallback storage)", Toast.LENGTH_SHORT).show()
            }
            attachmentUrl.startsWith("file://") -> {
                // Open local file
                try {
                    val file = java.io.File(attachmentUrl.substring(7))
                    if (file.exists()) {
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            "${packageName}.fileprovider",
                            file
                        )
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, getMimeType(fileName))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startActivity(intent)
                    } else {
                        Toast.makeText(this, "File not found: $fileName", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Cannot open file: $fileName", Toast.LENGTH_SHORT).show()
                }
            }
            attachmentUrl.startsWith("https://") -> {
                // Open download URL
                val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(attachmentUrl))
                startActivity(intent)
            }
            else -> {
                Toast.makeText(this, "Unknown file format: $fileName", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun getMimeType(fileName: String): String {
        val extension = fileName.substringAfterLast(".", "").lowercase()
        return when (extension) {
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            else -> "application/octet-stream"
        }
    }
    
    private fun removeMaterial(index: Int, materialView: LinearLayout) {
        // Show loading
        showLoadingOverlay("Removing material...")
        
        // Remove from UI
        materialsContainer.removeView(materialView)
        
        // Update Firebase to remove the attachment
        updateAttachmentsInFirebase()
    }
    
    private fun updateAttachmentsInFirebase() {
        // Get current attachments from UI
        val currentAttachments = mutableListOf<String>()
        
        for (i in 0 until materialsContainer.childCount) {
            val child = materialsContainer.getChildAt(i)
            if (child is LinearLayout && child.tag != null) {
                val attachmentUrl = child.tag as String
                currentAttachments.add(attachmentUrl)
            }
        }
        
        // Update Firebase
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .document(moduleId)
            .update("attachments", currentAttachments)
            .addOnSuccessListener {
                android.util.Log.d("EditModuleActivity", "Attachments updated in Firebase")
                hideLoadingOverlay()
                Toast.makeText(this, "Material removed successfully", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                android.util.Log.e("EditModuleActivity", "Failed to update attachments: ${e.message}")
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to remove material", Toast.LENGTH_SHORT).show()
            }
    }
    
    
    private fun setupClickListeners() {
        btnSaveChanges.setOnClickListener {
            saveChanges()
        }
        
        btnChooseFile.setOnClickListener {
            openFileChooser()
        }
        
        btnAddMaterial.setOnClickListener {
            addMaterial()
        }
        
        // Make text fields clickable to open text editor
        inputModuleTitle.setOnClickListener {
            openTextEditor("title", inputModuleTitle.text.toString(), "Module Title", 200)
        }
        
        inputModuleDescription.setOnClickListener {
            openTextEditor("description", inputModuleDescription.text.toString(), "Module Description", 1000)
        }
    }
    
    private fun openTextEditor(field: String, currentText: String, fieldName: String, maxLength: Int) {
        val intent = Intent(this, TextEditorActivity::class.java).apply {
            putExtra("field", field)
            putExtra("currentText", currentText)
            putExtra("fieldName", fieldName)
            putExtra("maxLength", maxLength)
        }
        startActivityForResult(intent, 1000)
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (resultCode == RESULT_OK && data != null) {
            when (requestCode) {
                1000 -> {
                    // Text editor result
                    val field = data.getStringExtra("field")
                    val newText = data.getStringExtra("newText") ?: ""
                    
                    when (field) {
                        "title" -> {
                            inputModuleTitle.setText(newText)
                            // Keep the module number display as is, don't change it to title
                            currentTitle = newText
                        }
                        "description" -> {
                            inputModuleDescription.setText(newText)
                            currentDescription = newText
                        }
                    }
                }
                1001 -> {
                    // Add material result - refresh materials
                    loadModuleData()
                }
                3001 -> {
                    // File picker result
                    data.data?.let { uri ->
                        addFileToAttachmentsList(uri)
                    }
                }
            }
        }
    }
    
    private fun saveChanges() {
        val newTitle = inputModuleTitle.text.toString().trim()
        val newDescription = inputModuleDescription.text.toString().trim()
        
        if (newTitle.isEmpty()) {
            Toast.makeText(this, "Please enter module title", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (newDescription.isEmpty()) {
            Toast.makeText(this, "Please enter module description", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading
        showLoadingOverlay("Saving changes...")
        
        // Update module in Firestore
        val updateData = hashMapOf<String, Any>(
            "title" to newTitle,
            "description" to newDescription,
            "updatedAt" to com.google.firebase.Timestamp.now()
        )
        
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .document(moduleId)
            .update(updateData)
            .addOnSuccessListener {
                hideLoadingOverlay()
                Toast.makeText(this, "Module updated successfully!", Toast.LENGTH_SHORT).show()
                
                // Update display
                moduleTitle.text = newTitle
                moduleNumber.text = newTitle
                
                // Return result to indicate successful update
                val resultIntent = Intent()
                resultIntent.putExtra("updated", true)
                resultIntent.putExtra("newTitle", newTitle)
                resultIntent.putExtra("newDescription", newDescription)
                setResult(RESULT_OK, resultIntent)
                
                // Return to previous page
                finish()
            }
            .addOnFailureListener { e ->
                hideLoadingOverlay()
                Toast.makeText(this, "Failed to update module: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun showLoadingOverlay(message: String) {
        loadingOverlay.visibility = View.VISIBLE
        loadingText.text = message
        btnSaveChanges.isEnabled = false
    }
    
    private fun hideLoadingOverlay() {
        loadingOverlay.visibility = View.GONE
        btnSaveChanges.isEnabled = true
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
    
    private fun openFileChooser() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "*/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        startActivityForResult(Intent.createChooser(intent, "Select File"), 3001)
    }
    
    private fun addFileToAttachmentsList(uri: Uri) {
        val fileName = getFileName(uri)
        if (fileName != null) {
            attachedFiles.add(Pair(uri, fileName))
            showAttachedFile(fileName, uri)
            attachedFilesContainer.visibility = View.VISIBLE
            
            // Auto-populate file type and size
            autoPopulateFileInfo(uri, fileName)
        }
    }
    
    private fun getFileName(uri: Uri): String? {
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
        return result
    }
    
    private fun autoPopulateFileInfo(uri: Uri, fileName: String) {
        // Auto-detect file type from extension
        val fileType = getFileTypeFromName(fileName)
        inputMaterialType.setText(fileType)
        
        // Get file size
        try {
            val inputStream = contentResolver.openInputStream(uri)
            if (inputStream != null) {
                val fileSize = inputStream.available()
                inputStream.close()
                val formattedSize = formatFileSize(fileSize)
                inputFileSize.setText(formattedSize)
            }
        } catch (e: Exception) {
            android.util.Log.e("EditModuleActivity", "Error getting file size: ${e.message}")
            inputFileSize.setText("Unknown size")
        }
    }
    
    private fun getFileTypeFromName(fileName: String): String {
        val extension = fileName.substringAfterLast('.', "").lowercase()
        return when (extension) {
            "pdf" -> "PDF Document"
            "doc", "docx" -> "Word Document"
            "xls", "xlsx" -> "Excel Spreadsheet"
            "ppt", "pptx" -> "PowerPoint Presentation"
            "txt" -> "Text Document"
            "jpg", "jpeg", "png", "gif", "bmp" -> "Image File"
            "mp4", "avi", "mov", "wmv" -> "Video File"
            "mp3", "wav", "aac" -> "Audio File"
            "zip", "rar", "7z" -> "Archive File"
            "html", "htm" -> "Web Page"
            "css" -> "CSS Stylesheet"
            "js" -> "JavaScript File"
            "json" -> "JSON File"
            "xml" -> "XML File"
            "csv" -> "CSV File"
            else -> "File"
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
    
    private fun formatFileSize(bytes: Int): String {
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> "${bytes / 1024} KB"
            bytes < 1024 * 1024 * 1024 -> "${bytes / (1024 * 1024)} MB"
            else -> "${bytes / (1024 * 1024 * 1024)} GB"
        }
    }
    
    private fun showAttachedFile(fileName: String, uri: Uri) {
        val fileItemView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(16, 12, 16, 12)
            background = resources.getDrawable(android.R.drawable.edit_text, theme)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 8)
            }
        }
        
        val fileIcon = TextView(this).apply {
            text = "📎"
            textSize = 18f
            setPadding(0, 0, 16, 0)
        }
        
        val fileNameText = TextView(this).apply {
            text = fileName
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.black, theme))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        
        val removeButton = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(48, 48)
            background = resources.getDrawable(android.R.drawable.btn_default, theme)
            setImageResource(R.drawable.ic_close)
            setColorFilter(resources.getColor(android.R.color.darker_gray, theme))
            setOnClickListener {
                removeFileFromAttachments(uri, fileItemView)
            }
        }
        
        fileItemView.addView(fileIcon)
        fileItemView.addView(fileNameText)
        fileItemView.addView(removeButton)
        
        fileItemView.tag = uri
        attachedFilesContainer.addView(fileItemView)
    }
    
    private fun removeFileFromAttachments(uri: Uri, fileItemView: LinearLayout) {
        val index = attachedFiles.indexOfFirst { it.first == uri }
        if (index != -1) {
            attachedFiles.removeAt(index)
            // Also remove the corresponding storedFileId if it exists
            if (index < storedFileIds.size) {
                storedFileIds.removeAt(index)
            }
        }
        attachedFilesContainer.removeView(fileItemView)
        
        if (attachedFiles.isEmpty()) {
            attachedFilesContainer.visibility = View.GONE
        }
    }
    
    private fun addMaterial() {
        val title = inputMaterialTitle.text.toString().trim()
        val type = inputMaterialType.text.toString().trim()
        val size = inputFileSize.text.toString().trim()
        
        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter material title", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (attachedFiles.isEmpty()) {
            Toast.makeText(this, "Please attach a file", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading
        btnAddMaterial.isEnabled = false
        btnAddMaterial.text = "Adding Material..."
        
        // Store files in Firestore
        storeFilesInFirestore(title, type, size)
    }
    
    private fun storeFilesInFirestore(title: String, type: String, size: String) {
        android.util.Log.d("EditModuleActivity", "Storing files in Firestore")
        
        // Process each attached file
        processAndStoreFiles(title, type, size, 0)
    }
    
    private fun processAndStoreFiles(title: String, type: String, size: String, fileIndex: Int) {
        if (fileIndex >= attachedFiles.size) {
            // All files processed, update module
            updateModuleWithStoredFiles(title)
            return
        }
        
        val (uri, fileName) = attachedFiles[fileIndex]
        android.util.Log.d("EditModuleActivity", "Processing file $fileIndex: $fileName")
        
        try {
            val inputStream = contentResolver.openInputStream(uri)
            if (inputStream == null) {
                Toast.makeText(this, "Could not read file: $fileName", Toast.LENGTH_SHORT).show()
                processAndStoreFiles(title, type, size, fileIndex + 1)
                return
            }
            
            // Read file content
            val fileBytes = inputStream.readBytes()
            inputStream.close()
            
            // Convert to base64 for storage in Firestore
            val base64Content = android.util.Base64.encodeToString(fileBytes, android.util.Base64.DEFAULT)
            
            // Create a unique document ID for this file
            val fileId = "${moduleId}_${System.currentTimeMillis()}_${fileIndex}"
            
            // Store file in a separate collection
            val mimeType = getMimeTypeFromFileName(fileName)
            val fileData = mapOf(
                "fileName" to fileName,
                "fileSize" to size,
                "fileType" to type,
                "mimeType" to mimeType,
                "content" to base64Content,
                "uploadedAt" to System.currentTimeMillis(),
                "moduleId" to moduleId,
                "courseId" to courseId,
                "teacherId" to teacherId
            )
            
            db.collection("fileStorage")
                .document(fileId)
                .set(fileData)
                .addOnSuccessListener {
                    android.util.Log.d("EditModuleActivity", "File stored successfully: $fileName")
                    // Store the fileId for later reference
                    storedFileIds.add(fileId)
                    // Process next file
                    processAndStoreFiles(title, type, size, fileIndex + 1)
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("EditModuleActivity", "Failed to store file: ${e.message}")
                    Toast.makeText(this, "Failed to store file: $fileName", Toast.LENGTH_SHORT).show()
                    // Continue with next file
                    processAndStoreFiles(title, type, size, fileIndex + 1)
                }
                
        } catch (e: Exception) {
            android.util.Log.e("EditModuleActivity", "Error processing file: ${e.message}")
            Toast.makeText(this, "Error processing file: $fileName", Toast.LENGTH_SHORT).show()
            processAndStoreFiles(title, type, size, fileIndex + 1)
        }
    }
    
    private fun updateModuleWithStoredFiles(title: String) {
        // Get current module data
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .document(moduleId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val currentAttachments = document.get("attachments") as? List<String> ?: mutableListOf()
                    val updatedAttachments = currentAttachments.toMutableList()
                    
                    // Add references to stored files using the actual stored fileIds
                    attachedFiles.forEachIndexed { index, (uri, fileName) ->
                        if (index < storedFileIds.size) {
                            val fileId = storedFileIds[index]
                            updatedAttachments.add("STORED_FILE:$fileId:$fileName")
                        }
                    }
                    
                    // Update module with file references
                    db.collection("teachers")
                        .document(teacherId)
                        .collection("courses")
                        .document(courseId)
                        .collection("modules")
                        .document(moduleId)
                        .update("attachments", updatedAttachments)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Material '$title' with files saved successfully!", Toast.LENGTH_LONG).show()
                            
                            // Clear form
                            inputMaterialTitle.setText("")
                            inputMaterialType.setText("")
                            inputFileSize.setText("")
                            attachedFiles.clear()
                            storedFileIds.clear()
                            attachedFilesContainer.removeAllViews()
                            attachedFilesContainer.visibility = View.GONE
                            
                            // Re-enable button
                            btnAddMaterial.isEnabled = true
                            btnAddMaterial.text = "Add Material"
                            
                            // Refresh materials list
                            loadModuleData()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Failed to update module: ${e.message}", Toast.LENGTH_SHORT).show()
                            btnAddMaterial.isEnabled = true
                            btnAddMaterial.text = "Add Material"
                        }
                } else {
                    Toast.makeText(this, "Module not found", Toast.LENGTH_SHORT).show()
                    btnAddMaterial.isEnabled = true
                    btnAddMaterial.text = "Add Material"
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load module: ${e.message}", Toast.LENGTH_SHORT).show()
                btnAddMaterial.isEnabled = true
                btnAddMaterial.text = "Add Material"
            }
    }
}
