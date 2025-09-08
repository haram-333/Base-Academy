package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class DiscussionsActivity : AppCompatActivity() {
    
    private lateinit var chatContainer: LinearLayout
    private lateinit var etMessage: EditText
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_discussions)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        initializeViews()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        chatContainer = findViewById(R.id.chatContainer)
        etMessage = findViewById(R.id.et_message)
    }
    
    private fun setupClickListeners() {
        val btnAttach = findViewById<ImageButton>(R.id.btn_attach)
        val btnSend = findViewById<ImageButton>(R.id.btn_send)
        
        btnAttach.setOnClickListener {
            openFileChooser()
        }
        
        btnSend.setOnClickListener {
            sendMessage()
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
    
    
    private fun sendMessage() {
        val message = etMessage.text.toString().trim()
        if (message.isNotEmpty()) {
            addMessageToChat(message, true)
            etMessage.text.clear()
            
            // Simulate a response after 2 seconds (for demo purposes)
            chatContainer.postDelayed({
                simulateResponse()
            }, 2000)
        } else {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun addMessageToChat(message: String, isSentByUser: Boolean) {
        val messageLayout = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 32
            }
            orientation = LinearLayout.HORIZONTAL
            gravity = if (isSentByUser) android.view.Gravity.END else android.view.Gravity.START
        }
        
        if (isSentByUser) {
            // Your message (right side)
            val messageContainer = createMessageBubble(message, isSentByUser)
            val avatar = createAvatar(true)
            
            messageLayout.addView(messageContainer)
            messageLayout.addView(avatar)
        } else {
            // Received message (left side)
            val avatar = createAvatar(false)
            val messageContainer = createMessageBubble(message, isSentByUser)
            
            messageLayout.addView(avatar)
            messageLayout.addView(messageContainer)
        }
        
        chatContainer.addView(messageLayout)
        
        // Scroll to bottom
        findViewById<android.widget.ScrollView>(R.id.scrollView).post {
            findViewById<android.widget.ScrollView>(R.id.scrollView).fullScroll(android.widget.ScrollView.FOCUS_DOWN)
        }
    }
    
    private fun createMessageBubble(message: String, isSentByUser: Boolean): LinearLayout {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = resources.getDrawable(
                if (isSentByUser) R.drawable.bg_message_sent else R.drawable.bg_message_received,
                theme
            )
            setPadding(32, 32, 32, 32)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                // Set maximum width to 80% of screen width for better readability
                width = (resources.displayMetrics.widthPixels * 0.8).toInt()
                if (isSentByUser) marginEnd = 24 else marginStart = 24
            }
        }
        
        val messageText = TextView(this).apply {
            text = message
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.black, theme))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            // Allow text to wrap to multiple lines
            maxLines = Int.MAX_VALUE
            isClickable = false
            isFocusable = false
        }
        
        val timeText = TextView(this).apply {
            text = getCurrentTime()
            textSize = 10f
            setTextColor(resources.getColor(
                if (isSentByUser) R.color.blue else android.R.color.darker_gray,
                theme
            ))
            gravity = android.view.Gravity.END
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = 12
            layoutParams = params
        }
        
        container.addView(messageText)
        container.addView(timeText)
        
        return container
    }
    
    private fun createAvatar(isUser: Boolean): ImageView {
        return ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(120, 120).apply {
                if (isUser) marginEnd = 24 else marginStart = 24
            }
            setImageResource(if (isUser) R.drawable.avatar_you else R.drawable.avatar_jane)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = resources.getDrawable(R.drawable.rounded_image, theme)
        }
    }
    
    private fun simulateResponse() {
        val responses = arrayOf(
            "That's interesting! Tell me more.",
            "I agree with your point.",
            "Thanks for sharing that information.",
            "Great question! Let me think about it.",
            "I have a different perspective on this.",
            "Could you elaborate on that?"
        )
        
        val randomResponse = responses.random()
        addMessageToChat(randomResponse, false)
    }
    
    private fun getCurrentTime(): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        return sdf.format(Date())
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            val uri = data.data
            if (uri != null) {
                try {
                    val fileName = getFileName(uri)
                    val mimeType = contentResolver.getType(uri)
                    addMediaMessageToChat(fileName, mimeType, uri, true)
                    Toast.makeText(this, "File attached: $fileName", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(this, "Error attaching file", Toast.LENGTH_SHORT).show()
                }
            }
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
    
    private fun addMediaMessageToChat(fileName: String, mimeType: String?, uri: android.net.Uri, isSentByUser: Boolean) {
        val messageLayout = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 32
            }
            orientation = LinearLayout.HORIZONTAL
            gravity = if (isSentByUser) android.view.Gravity.END else android.view.Gravity.START
        }
        
        if (isSentByUser) {
            // Your message (right side)
            val messageContainer = createMediaBubble(fileName, mimeType, uri, isSentByUser)
            val avatar = createAvatar(true)
            
            messageLayout.addView(messageContainer)
            messageLayout.addView(avatar)
        } else {
            // Received message (left side)
            val avatar = createAvatar(false)
            val messageContainer = createMediaBubble(fileName, mimeType, uri, isSentByUser)
            
            messageLayout.addView(avatar)
            messageLayout.addView(messageContainer)
        }
        
        chatContainer.addView(messageLayout)
        
        // Scroll to bottom
        findViewById<android.widget.ScrollView>(R.id.scrollView).post {
            findViewById<android.widget.ScrollView>(R.id.scrollView).fullScroll(android.widget.ScrollView.FOCUS_DOWN)
        }
    }
    
    private fun createMediaBubble(fileName: String, mimeType: String?, uri: android.net.Uri, isSentByUser: Boolean): LinearLayout {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = resources.getDrawable(
                if (isSentByUser) R.drawable.bg_message_sent else R.drawable.bg_message_received,
                theme
            )
            setPadding(32, 32, 32, 32)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                // Set maximum width to 80% of screen width for better readability
                width = (resources.displayMetrics.widthPixels * 0.8).toInt()
                if (isSentByUser) marginEnd = 24 else marginStart = 24
            }
        }
        
        // Media preview container
        val mediaContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(16, 16, 16, 16)
            background = resources.getDrawable(R.drawable.media_preview_bg, theme)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
        }
        
        // File type icon
        val fileIcon = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(96, 96)
            setImageResource(getFileTypeIcon(mimeType, fileName))
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        
        // File info
        val fileInfoLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = 24
            }
        }
        
        val fileNameText = TextView(this).apply {
            text = fileName
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
            // Allow filename to wrap to multiple lines
            maxLines = Int.MAX_VALUE
            isClickable = false
            isFocusable = false
        }
        
        val fileTypeText = TextView(this).apply {
            text = getFileTypeDescription(mimeType, fileName)
            textSize = 12f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = 8
            layoutParams = params
        }
        
        fileInfoLayout.addView(fileNameText)
        fileInfoLayout.addView(fileTypeText)
        
        mediaContainer.addView(fileIcon)
        mediaContainer.addView(fileInfoLayout)
        
        // Timestamp
        val timeText = TextView(this).apply {
            text = getCurrentTime()
            textSize = 10f
            setTextColor(resources.getColor(
                if (isSentByUser) R.color.blue else android.R.color.darker_gray,
                theme
            ))
            gravity = android.view.Gravity.END
        }
        
        container.addView(mediaContainer)
        container.addView(timeText)
        
        // Add click listener to open file
        mediaContainer.setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_VIEW)
                intent.setDataAndType(uri, mimeType)
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(this, "Cannot open this file type", Toast.LENGTH_SHORT).show()
            }
        }
        
        return container
    }
    
    private fun getFileTypeIcon(mimeType: String?, fileName: String): Int {
        return when {
            mimeType?.startsWith("image/") == true -> R.drawable.ic_image
            mimeType?.startsWith("video/") == true -> R.drawable.ic_video
            mimeType?.startsWith("audio/") == true -> R.drawable.ic_audio
            fileName.endsWith(".pdf", true) -> R.drawable.ic_pdf
            fileName.endsWith(".doc", true) || fileName.endsWith(".docx", true) -> R.drawable.ic_doc
            fileName.endsWith(".txt", true) -> R.drawable.ic_file
            else -> R.drawable.ic_file
        }
    }
    
    private fun getFileTypeDescription(mimeType: String?, fileName: String): String {
        return when {
            mimeType?.startsWith("image/") == true -> "Image"
            mimeType?.startsWith("video/") == true -> "Video"
            mimeType?.startsWith("audio/") == true -> "Audio"
            fileName.endsWith(".pdf", true) -> "PDF Document"
            fileName.endsWith(".doc", true) || fileName.endsWith(".docx", true) -> "Word Document"
            fileName.endsWith(".txt", true) -> "Text File"
            else -> "Document"
        }
    }
}
