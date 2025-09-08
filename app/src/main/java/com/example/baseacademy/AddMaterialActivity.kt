package com.example.baseacademy

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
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
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_material)
        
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
        
        // TODO: Save material to database/JSON
        Toast.makeText(this, "Material '$title' added successfully!", Toast.LENGTH_LONG).show()
        
        // Return to previous page
        finish()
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
