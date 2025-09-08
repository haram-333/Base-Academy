package com.example.baseacademy

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddModuleActivity : AppCompatActivity() {
    
    private lateinit var inputModuleTitle: EditText
    private lateinit var inputModuleDescription: EditText
    private lateinit var inputExternalLink: EditText
    private lateinit var attachmentsContainer: LinearLayout
    private val attachedFiles = mutableListOf<Pair<Uri, String>>()
    private val attachedVideos = mutableListOf<Pair<Uri, String>>()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_module)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        initializeViews()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        inputModuleTitle = findViewById(R.id.inputModuleTitle)
        inputModuleDescription = findViewById(R.id.inputModuleDescription)
        inputExternalLink = findViewById(R.id.inputExternalLink)
        attachmentsContainer = findViewById(R.id.attachments_container)
    }
    
    private fun setupClickListeners() {
        val btnClose = findViewById<ImageButton>(R.id.btnClose)
        val btnAddModule = findViewById<Button>(R.id.btnAddModule)
        
        // Attach files button
        val btnAttachFiles = findViewById<Button>(R.id.btn_attach_files)
        
        btnClose.setOnClickListener {
            finish()
        }
        
        btnAddModule.setOnClickListener {
            addModule()
        }
        
        btnAttachFiles.setOnClickListener {
            openFileChooser()
        }
    }
    
    private fun addModule() {
        val title = inputModuleTitle.text.toString().trim()
        val description = inputModuleDescription.text.toString().trim()
        val externalLink = inputExternalLink.text.toString().trim()
        
        if (title.isEmpty()) {
            Toast.makeText(this, "Please enter module title", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (description.isEmpty()) {
            Toast.makeText(this, "Please enter module description", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Validate external link if provided
        if (externalLink.isNotEmpty() && !isValidUrl(externalLink)) {
            Toast.makeText(this, "Please enter a valid URL", Toast.LENGTH_SHORT).show()
            return
        }
        
        // Build content summary
        val contentSummary = buildString {
            if (externalLink.isNotEmpty()) append("External link added. ")
            if (attachedFiles.isNotEmpty()) append("${attachedFiles.size} file(s) attached. ")
            if (attachedVideos.isNotEmpty()) append("${attachedVideos.size} media file(s) attached. ")
        }
        
        // TODO: Save module to database/JSON
        Toast.makeText(this, "Module '$title' added successfully! $contentSummary", Toast.LENGTH_LONG).show()
        
        // Return to previous page
        finish()
    }
    
    private fun isValidUrl(url: String): Boolean {
        return try {
            val uri = android.net.Uri.parse(url)
            uri.scheme != null && (uri.scheme == "http" || uri.scheme == "https")
        } catch (e: Exception) {
            false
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
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (resultCode == RESULT_OK && data != null) {
            val uri = data.data
            if (uri != null) {
                try {
                    val fileName = getFileName(uri)
                    when (requestCode) {
                        200 -> {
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
                        }
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Error attaching file", Toast.LENGTH_SHORT).show()
                }
            }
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
