package com.example.baseacademy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.io.InputStream

class AddMaterialActivity : AppCompatActivity() {
    
    private lateinit var inputMaterialTitle: EditText
    private lateinit var inputMaterialType: EditText
    private lateinit var inputFileSize: EditText
    private lateinit var btnAttachFile: Button
    private lateinit var attachedFilesContainer: LinearLayout
    private lateinit var btnCancel: Button
    private lateinit var btnAddMaterial: Button
    
    private val attachedFiles = mutableListOf<Pair<Uri, String>>()
    
    private var courseId: String = ""
    private var teacherId: String = ""
    private var moduleId: String = ""
    private var courseName: String = ""
    private var isEditMode: Boolean = false
    
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_material)
        
        // Get data from intent
        courseId = intent.getStringExtra("courseId") ?: ""
        teacherId = intent.getStringExtra("teacherId") ?: ""
        moduleId = intent.getStringExtra("moduleId") ?: ""
        courseName = intent.getStringExtra("courseName") ?: ""
        isEditMode = intent.getBooleanExtra("isEditMode", false)
        
        initializeViews()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun initializeViews() {
        inputMaterialTitle = findViewById(R.id.input_material_title)
        inputMaterialType = findViewById(R.id.input_material_type)
        inputFileSize = findViewById(R.id.input_file_size)
        btnAttachFile = findViewById(R.id.btn_attach_file)
        attachedFilesContainer = findViewById(R.id.attached_files_container)
        btnCancel = findViewById(R.id.btn_cancel)
        btnAddMaterial = findViewById(R.id.btn_add_material)
    }
    
    private fun setupClickListeners() {
        btnAttachFile.setOnClickListener {
            openFileChooser()
        }
        
        btnCancel.setOnClickListener {
            finish()
        }
        
        btnAddMaterial.setOnClickListener {
            addMaterial()
        }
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
                            
                            // Auto-fill type and size based on file
                            autoFillFileInfo(fileName)
                            
                            Toast.makeText(this, "File attached: $fileName", Toast.LENGTH_SHORT).show()
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Error attaching file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun autoFillFileInfo(fileName: String) {
        // Auto-fill material type based on file extension
        val fileType = getFileTypeFromName(fileName)
        inputMaterialType.setText(fileType)
        
        // Auto-fill material title if empty
        if (inputMaterialTitle.text.toString().trim().isEmpty()) {
            val nameWithoutExtension = fileName.substringBeforeLast(".")
            inputMaterialTitle.setText(nameWithoutExtension)
        }
        
        // Auto-fill file size (simulated)
        val simulatedSize = generateSimulatedFileSize()
        inputFileSize.setText(simulatedSize)
    }
    
    private fun getFileTypeFromName(fileName: String): String {
        val extension = fileName.substringAfterLast(".", "").lowercase()
        return when (extension) {
            "pdf" -> "PDF Document"
            "doc", "docx" -> "Word Document"
            "txt" -> "Text File"
            "zip", "rar", "7z" -> "Archive File"
            "mp4", "avi", "mov", "wmv" -> "Video File"
            "jpg", "jpeg", "png", "gif", "bmp", "webp" -> "Image File"
            "ppt", "pptx" -> "PowerPoint Presentation"
            "xls", "xlsx" -> "Excel Spreadsheet"
            else -> "File"
        }
    }
    
    private fun generateSimulatedFileSize(): String {
        val sizes = listOf("1.2 MB", "2.3 MB", "3.7 MB", "5.1 MB", "8.9 MB", "12.4 MB", "15.6 MB", "22.1 MB")
        return sizes.random()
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
        
        // File icon
        val iconContainer = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(120, 120)
            background = resources.getDrawable(R.drawable.bg_circle_green, theme)
            gravity = android.view.Gravity.CENTER
        }
        
        val fileIcon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(72, 72)
            setImageResource(getFileTypeIcon(fileName))
            setColorFilter(resources.getColor(android.R.color.white, theme))
        }
        
        iconContainer.addView(fileIcon)
        
        // File info
        val fileInfoLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 32
            }
        }
        
        val fileNameText = TextView(this).apply {
            text = fileName
            textSize = 16f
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
            layoutParams = LinearLayout.LayoutParams(80, 80)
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
        
        // Store URI as tag for removal
        fileItemView.tag = uri
        
        attachedFilesContainer.addView(fileItemView)
    }
    
    private fun removeFileFromAttachments(uri: Uri, fileItemView: LinearLayout) {
        // Remove from the list
        attachedFiles.removeAll { it.first == uri }
        
        // Remove from UI
        attachedFilesContainer.removeView(fileItemView)
        
        // Clear form if no files attached
        if (attachedFiles.isEmpty()) {
            inputMaterialTitle.setText("")
            inputMaterialType.setText("")
            inputFileSize.setText("")
        }
        
        Toast.makeText(this, "File removed", Toast.LENGTH_SHORT).show()
    }
    
    private fun getFileTypeIcon(fileName: String): Int {
        val extension = fileName.substringAfterLast(".", "").lowercase()
        return when (extension) {
            "pdf" -> R.drawable.ic_pdf
            "doc", "docx" -> R.drawable.ic_doc
            "txt" -> R.drawable.ic_file
            "zip", "rar", "7z" -> R.drawable.ic_zip
            "mp4", "avi", "mov", "wmv" -> R.drawable.ic_video
            "jpg", "jpeg", "png", "gif", "bmp", "webp" -> R.drawable.ic_image
            "ppt", "pptx" -> R.drawable.ic_presentation
            "xls", "xlsx" -> R.drawable.ic_spreadsheet
            else -> R.drawable.ic_file
        }
    }
    
    private fun addMaterial() {
        val title = inputMaterialTitle.text.toString().trim()
        val type = inputMaterialType.text.toString().trim()
        val size = inputFileSize.text.toString().trim()
        
        android.util.Log.d("AddMaterialActivity", "addMaterial called - title: $title, type: $type, size: $size")
        android.util.Log.d("AddMaterialActivity", "isEditMode: $isEditMode, courseId: $courseId, teacherId: $teacherId, moduleId: $moduleId")
        android.util.Log.d("AddMaterialActivity", "attachedFiles count: ${attachedFiles.size}")
        
        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter material title", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (type.isEmpty()) {
            Toast.makeText(this, "Please enter material type", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (attachedFiles.isEmpty()) {
            Toast.makeText(this, "Please attach a file", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (!isEditMode || courseId.isEmpty() || teacherId.isEmpty() || moduleId.isEmpty()) {
            Toast.makeText(this, "Invalid module information", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Show loading
        btnAddMaterial.isEnabled = false
        btnAddMaterial.text = "Adding Material..."
        
        // Upload files to Firebase Storage
        uploadFilesToFirebase(title, type, size)
    }
    
    private fun uploadFilesToFirebase(title: String, type: String, size: String) {
        android.util.Log.d("AddMaterialActivity", "Starting upload process...")
        
        // Since Firebase Storage is not working, go directly to Firestore fallback
        android.util.Log.d("AddMaterialActivity", "Firebase Storage unavailable - using Firestore fallback...")
        storeFileInfoInFirestore(title, type, size)
    }
    
    private fun testFirebaseStorage(callback: (Boolean) -> Unit) {
        try {
            android.util.Log.d("AddMaterialActivity", "Testing Firebase Storage availability...")
            android.util.Log.d("AddMaterialActivity", "Storage bucket: ${storage.app.options.storageBucket}")
            
            // Try to create a simple test reference
            val testRef = storage.reference.child("test").child("test.txt")
            android.util.Log.d("AddMaterialActivity", "Test reference: $testRef")
            
            // Try to upload a small test string
            val testData = "test".toByteArray()
            testRef.putBytes(testData)
                .addOnSuccessListener {
                    android.util.Log.d("AddMaterialActivity", "Firebase Storage test successful")
                    // Clean up test file
                    testRef.delete().addOnCompleteListener {
                        callback(true)
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("AddMaterialActivity", "Firebase Storage test failed: ${e.message}")
                    callback(false)
                }
                
            // Add a timeout fallback
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                android.util.Log.w("AddMaterialActivity", "Firebase Storage test timeout - assuming unavailable")
                callback(false)
            }, 5000) // 5 second timeout
            
        } catch (e: Exception) {
            android.util.Log.e("AddMaterialActivity", "Firebase Storage test exception: ${e.message}")
            callback(false)
        }
    }
    
    private fun storeFileInfoInFirestore(title: String, type: String, size: String) {
        android.util.Log.d("AddMaterialActivity", "Storing actual file content in Firestore")
        
        // Process each attached file and store the actual content
        processAndStoreFiles(title, type, size, 0)
    }
    
    private fun processAndStoreFiles(title: String, type: String, size: String, fileIndex: Int) {
        if (fileIndex >= attachedFiles.size) {
            // All files processed, update module
            updateModuleWithStoredFiles(title)
            return
        }
        
        val (uri, fileName) = attachedFiles[fileIndex]
        android.util.Log.d("AddMaterialActivity", "Processing file $fileIndex: $fileName")
        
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
            val fileData = mapOf(
                "fileName" to fileName,
                "fileSize" to size,
                "fileType" to type,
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
                    android.util.Log.d("AddMaterialActivity", "File stored successfully: $fileName")
                    // Process next file
                    processAndStoreFiles(title, type, size, fileIndex + 1)
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("AddMaterialActivity", "Failed to store file: ${e.message}")
                    Toast.makeText(this, "Failed to store file: $fileName", Toast.LENGTH_SHORT).show()
                    // Continue with next file
                    processAndStoreFiles(title, type, size, fileIndex + 1)
                }
                
        } catch (e: Exception) {
            android.util.Log.e("AddMaterialActivity", "Error processing file: ${e.message}")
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
                    
                    // Add references to stored files
                    attachedFiles.forEachIndexed { index, (uri, fileName) ->
                        val fileId = "${moduleId}_${System.currentTimeMillis()}_${index}"
                        updatedAttachments.add("STORED_FILE:$fileId:$fileName")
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
                            setResult(RESULT_OK)
                            finish()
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
    
    private fun performFileUpload(title: String, type: String, size: String) {
        val uploadedUrls = mutableListOf<String>()
        var completedUploads = 0
        var failedUploads = 0
        
        if (attachedFiles.isEmpty()) {
            Toast.makeText(this, "No files to upload", Toast.LENGTH_SHORT).show()
            btnAddMaterial.isEnabled = true
            btnAddMaterial.text = "Add Material"
            return
        }
        
        attachedFiles.forEach { (uri, fileName) ->
            try {
                val inputStream = contentResolver.openInputStream(uri)
                if (inputStream == null) {
                    Toast.makeText(this, "Could not read file: $fileName", Toast.LENGTH_SHORT).show()
                    failedUploads++
                    checkUploadCompletion(completedUploads, failedUploads, attachedFiles.size, uploadedUrls, title)
                    return@forEach
                }
                
                // Create a unique filename to avoid conflicts
                val timestamp = System.currentTimeMillis()
                val uniqueFileName = "${timestamp}_${fileName}"
                
                // Try a simpler path first
                val storageRef = storage.reference.child("uploads").child(uniqueFileName)
                
                android.util.Log.d("AddMaterialActivity", "Uploading to: uploads/$uniqueFileName")
                android.util.Log.d("AddMaterialActivity", "Full path: ${storageRef.path}")
                
                storageRef.putStream(inputStream)
                    .addOnSuccessListener { taskSnapshot ->
                        android.util.Log.d("AddMaterialActivity", "Upload successful for: $fileName")
                        taskSnapshot.storage.downloadUrl.addOnSuccessListener { downloadUrl ->
                            uploadedUrls.add(downloadUrl.toString())
                            completedUploads++
                            android.util.Log.d("AddMaterialActivity", "Download URL: $downloadUrl")
                            checkUploadCompletion(completedUploads, failedUploads, attachedFiles.size, uploadedUrls, title)
                        }.addOnFailureListener { e ->
                            android.util.Log.e("AddMaterialActivity", "Failed to get download URL: ${e.message}")
                            failedUploads++
                            checkUploadCompletion(completedUploads, failedUploads, attachedFiles.size, uploadedUrls, title)
                        }
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.e("AddMaterialActivity", "Upload failed for $fileName: ${e.message}")
                        failedUploads++
                        checkUploadCompletion(completedUploads, failedUploads, attachedFiles.size, uploadedUrls, title)
                    }
                
                inputStream.close()
            } catch (e: Exception) {
                android.util.Log.e("AddMaterialActivity", "Exception uploading $fileName: ${e.message}")
                Toast.makeText(this, "Error uploading file: ${e.message}", Toast.LENGTH_SHORT).show()
                failedUploads++
                checkUploadCompletion(completedUploads, failedUploads, attachedFiles.size, uploadedUrls, title)
            }
        }
    }
    
    private fun checkUploadCompletion(completedUploads: Int, failedUploads: Int, totalUploads: Int, uploadedUrls: List<String>, title: String) {
        if (completedUploads + failedUploads == totalUploads) {
            if (failedUploads > 0) {
                Toast.makeText(this, "Some files failed to upload. $completedUploads/$totalUploads uploaded successfully.", Toast.LENGTH_LONG).show()
            }
            
            if (uploadedUrls.isNotEmpty()) {
                updateModuleAttachments(uploadedUrls, title)
            } else {
                Toast.makeText(this, "No files were uploaded successfully", Toast.LENGTH_SHORT).show()
                btnAddMaterial.isEnabled = true
                btnAddMaterial.text = "Add Material"
            }
        }
    }
    
    private fun updateModuleAttachments(uploadedUrls: List<String>, title: String) {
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
                    updatedAttachments.addAll(uploadedUrls)
                    
                    // Update module with new attachments
                    db.collection("teachers")
                        .document(teacherId)
                        .collection("courses")
                        .document(courseId)
                        .collection("modules")
                        .document(moduleId)
                        .update("attachments", updatedAttachments)
                        .addOnSuccessListener {
        Toast.makeText(this, "Material '$title' added successfully!", Toast.LENGTH_LONG).show()
        
                            // Set result to indicate success
                            setResult(RESULT_OK)
        finish()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Failed to save material: ${e.message}", Toast.LENGTH_SHORT).show()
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
