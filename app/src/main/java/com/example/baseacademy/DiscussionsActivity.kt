package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import android.view.MotionEvent
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.Timestamp
import com.example.baseacademy.SessionManager
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.text.SimpleDateFormat
import java.util.*
import com.example.baseacademy.FirebaseSafetyUtils

class DiscussionsActivity : BaseFirebaseActivity() {
    
    private lateinit var chatContainer: LinearLayout
    private lateinit var etMessage: EditText
    private lateinit var scrollView: android.widget.ScrollView
    private lateinit var adminButtons: LinearLayout
    private lateinit var chatInterface: LinearLayout
    private lateinit var headerTitle: TextView
    private lateinit var loadingScreen: LinearLayout
    // db is now inherited from BaseFirebaseActivity
    private lateinit var storage: FirebaseStorage
    private lateinit var sessionManager: SessionManager
    private var discussionListener: ListenerRegistration? = null
    private var currentUserId: String = ""
    private var currentUserName: String = ""
    private var userRole: String = ""
    private var isKeyboardOpen = false
    private var currentDiscussionType = "general" // "general", "teacher", "student"
    
    // Admin functionality variables
    private var selectedMessages = mutableSetOf<String>() // Document IDs of selected messages
    private var isSelectionMode = false
    private var pinnedMessages = mutableListOf<String>() // Document IDs of pinned messages
    private var messagePinnedStatus = mutableMapOf<String, Boolean>() // Track pinned status of messages
    private var blockedUsers = mutableSetOf<String>() // User IDs of blocked users
    private var isCurrentUserBlocked = false // Track if current user is blocked
    private var blockedUsersListener: ListenerRegistration? = null // Real-time listener for blocked users
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_discussions)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        initializeViews()
        initializeFirebase()
    }
    
    private fun initializeViews() {
        chatContainer = findViewById(R.id.chatContainer)
        etMessage = findViewById(R.id.et_message)
        scrollView = findViewById(R.id.scrollView)
        adminButtons = findViewById(R.id.adminButtons)
        chatInterface = findViewById(R.id.chatInterface)
        headerTitle = findViewById(R.id.headerTitle)
        loadingScreen = findViewById(R.id.loadingScreen)
        
        // Setup keyboard behavior
        setupKeyboardBehavior()
        
        // Show loading screen initially
        showLoadingScreen()
    }
    
    private fun showLoadingScreen() {
        loadingScreen.visibility = View.VISIBLE
        chatInterface.visibility = View.GONE
        adminButtons.visibility = View.GONE
    }
    
    private fun hideLoadingScreen() {
        loadingScreen.visibility = View.GONE
    }
    
    private fun initializeFirebase() {
        try {
            // Firebase is already configured by BaseFirebaseActivity
            android.util.Log.d("Discussions", "Initializing Firebase components...")
            
            storage = FirebaseStorage.getInstance()
            sessionManager = SessionManager(this)
            currentUserId = sessionManager.getUserId() ?: ""
            currentUserName = sessionManager.getUserName() ?: ""
            userRole = sessionManager.getUserType() ?: ""
            
            android.util.Log.d("Discussions", "User: $currentUserName, Role: $userRole, ID: $currentUserId")
            android.util.Log.d("Discussions", "Firebase safety configured: ${FirebaseSafetyUtils.isFirebaseConfigured()}")
            
            // Setup admin UI after user role is loaded
            setupAdminUI()
            
            // Setup click listeners after admin UI is configured
            setupClickListeners()
            
            // Only load discussions for non-admin users initially
            if (userRole != "admin") {
                loadDiscussions()
            }
            
            // Load blocked users for admin
            if (userRole == "admin") {
                loadBlockedUsers()
            }
            
            // Set up real-time blocking listener for all users
            setupBlockingListener()
        } catch (e: Exception) {
            android.util.Log.e("Discussions", "Error initializing Firebase: ${e.message}")
            e.printStackTrace()
        }
    }
    
    private fun setupAdminUI() {
        android.util.Log.d("Discussions", "Setting up admin UI - User role: '$userRole'")
        
        // Hide loading screen first
        hideLoadingScreen()
        
        // Show admin buttons only for admin users
        if (userRole == "admin") {
            adminButtons.visibility = View.VISIBLE
            chatInterface.visibility = View.GONE
            android.util.Log.d("Discussions", "Admin UI enabled - showing selection buttons")
        } else {
            adminButtons.visibility = View.GONE
            chatInterface.visibility = View.VISIBLE
            android.util.Log.d("Discussions", "Regular user UI - showing chat interface (role: '$userRole')")
        }
    }
    
    private fun setupKeyboardBehavior() {
        // Method 1: Use the main layout to detect keyboard changes
        val mainLayout = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.main_layout)
        if (mainLayout == null) {
            // Fallback to content view if main_layout not found
            val rootView = findViewById<View>(android.R.id.content)
            setupKeyboardDetectionWithRootView(rootView)
        } else {
            setupKeyboardDetectionWithRootView(mainLayout)
        }
        
        // Method 2: Focus and click listeners for EditText
        setupEditTextListeners()
    }
    
    private fun setupKeyboardDetectionWithRootView(rootView: View) {
        var initialHeight = 0
        
        rootView.viewTreeObserver.addOnGlobalLayoutListener {
            val currentHeight = rootView.height
            
            if (initialHeight == 0) {
                initialHeight = currentHeight
                return@addOnGlobalLayoutListener
            }
            
            val heightDiff = initialHeight - currentHeight
            val isKeyboardNowOpen = heightDiff > 100 // Lower threshold for better detection
            
            android.util.Log.d("Discussions", "Keyboard detection - Initial: $initialHeight, Current: $currentHeight, Diff: $heightDiff, Open: $isKeyboardNowOpen")
            
            if (isKeyboardNowOpen != isKeyboardOpen) {
                isKeyboardOpen = isKeyboardNowOpen
                android.util.Log.d("Discussions", "Keyboard state changed to: $isKeyboardOpen")
                
                if (isKeyboardOpen) {
                    // Keyboard opened - scroll to bottom with delay
                    etMessage.postDelayed({
                        scrollToBottom()
                    }, 400)
                }
            }
        }
    }
    
    private fun setupEditTextListeners() {
        // Focus listener for EditText - always scroll when focused
        etMessage.setOnFocusChangeListener { _, hasFocus ->
            android.util.Log.d("Discussions", "EditText focus changed to: $hasFocus")
            if (hasFocus) {
                // When user taps on text field, scroll to bottom after a short delay
                etMessage.postDelayed({
                    scrollToBottom()
                }, 300)
            }
        }
        
        // Click listener as backup
        etMessage.setOnClickListener {
            android.util.Log.d("Discussions", "EditText clicked")
            etMessage.postDelayed({
                scrollToBottom()
            }, 300)
        }
        
        // Touch listener for immediate response
        etMessage.setOnTouchListener { _, _ ->
            android.util.Log.d("Discussions", "EditText touched")
            etMessage.postDelayed({
                scrollToBottom()
            }, 200)
            false // Don't consume the event
        }
    }
    
    private fun scrollToBottom() {
        android.util.Log.d("Discussions", "Scrolling to bottom")
        scrollView.post {
            // Try multiple scroll methods for better reliability
            scrollView.fullScroll(android.widget.ScrollView.FOCUS_DOWN)
            
            // Also try smooth scroll as backup
            scrollView.postDelayed({
                scrollView.smoothScrollTo(0, scrollView.getChildAt(0).height)
            }, 50)
        }
    }
    
    
    private fun showEmptyState() {
        chatContainer.removeAllViews()
        
        val emptyLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            setPadding(32, 64, 32, 64)
        }
        
        val emptyText = TextView(this).apply {
            text = "No discussions yet\nBe the first to start a conversation!"
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        
        emptyLayout.addView(emptyText)
        chatContainer.addView(emptyLayout)
    }
    
    private fun showMediaUploadingMessage(fileName: String) {
        val messageLayout = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 32
            }
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.END // User's message on right side
            tag = "loading_media_$fileName" // Tag to identify loading message
        }
        
        // Create loading media bubble
        val loadingContainer = createLoadingMediaBubble(fileName)
        val avatar = createAvatar(true, currentUserName, currentUserId)
        
        messageLayout.addView(loadingContainer)
        messageLayout.addView(avatar)
        
        chatContainer.addView(messageLayout)
        
        // Scroll to bottom
        scrollToBottom()
    }
    
    private fun removeLoadingMediaMessage(fileName: String) {
        for (i in 0 until chatContainer.childCount) {
            val child = chatContainer.getChildAt(i)
            if (child is LinearLayout && child.tag == "loading_media_$fileName") {
                chatContainer.removeView(child)
                break
            }
        }
    }
    
    private fun createLoadingMediaBubble(fileName: String): LinearLayout {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = resources.getDrawable(R.drawable.bg_message_sent, theme)
            setPadding(32, 32, 32, 32)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                width = (resources.displayMetrics.widthPixels * 0.8).toInt()
                marginEnd = 24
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
        
        // Loading spinner
        val loadingSpinner = ProgressBar(this).apply {
            layoutParams = LinearLayout.LayoutParams(48, 48)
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
            maxLines = Int.MAX_VALUE
            isClickable = false
            isFocusable = false
        }
        
        val loadingText = TextView(this).apply {
            text = "Uploading..."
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
        fileInfoLayout.addView(loadingText)
        
        mediaContainer.addView(loadingSpinner)
        mediaContainer.addView(fileInfoLayout)
        
        // Timestamp
        val timeText = TextView(this).apply {
            text = getCurrentTime()
            textSize = 10f
            setTextColor(resources.getColor(R.color.blue, theme))
            gravity = android.view.Gravity.END
        }
        
        container.addView(mediaContainer)
        container.addView(timeText)
        
        return container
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
        
        // Admin button listeners
        if (userRole == "admin") {
            val btnTeacherDiscussions = findViewById<android.widget.Button>(R.id.btn_teacher_discussions)
            val btnStudentDiscussions = findViewById<android.widget.Button>(R.id.btn_student_discussions)
            
            btnTeacherDiscussions.setOnClickListener {
                switchToTeacherDiscussions()
            }
            
            btnStudentDiscussions.setOnClickListener {
                switchToStudentDiscussions()
            }
            
        }
    }
    
    private fun switchToTeacherDiscussions() {
        android.util.Log.d("Discussions", "Switching to teacher discussions")
        currentDiscussionType = "teacher"
        headerTitle.text = "General Discussions"
        
        // Hide admin buttons and show chat interface
        adminButtons.visibility = View.GONE
        chatInterface.visibility = View.VISIBLE
        
        // Remove current listener
        discussionListener?.remove()
        
        // Clear current messages
        chatContainer.removeAllViews()
        
        // Load teacher discussions directly
        loadDiscussions()
    }
    
    private fun switchToStudentDiscussions() {
        android.util.Log.d("Discussions", "Switching to student discussions")
        currentDiscussionType = "student"
        headerTitle.text = "General Discussions"
        
        // Hide admin buttons and show chat interface
        adminButtons.visibility = View.GONE
        chatInterface.visibility = View.VISIBLE
        
        // Remove current listener
        discussionListener?.remove()
        
        // Clear current messages
        chatContainer.removeAllViews()
        
        // Load student discussions directly
        loadDiscussions()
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
        // Check if user is blocked
        if (isCurrentUserBlocked) {
            Toast.makeText(this, "You are blocked and cannot send messages", Toast.LENGTH_SHORT).show()
            return
        }
        
        val message = etMessage.text.toString().trim()
        if (message.isNotEmpty()) {
            saveMessageToFirebase(message)
            etMessage.text.clear()
        } else {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun saveMessageToFirebase(message: String) {
        val discussionData = hashMapOf(
            "message" to message,
            "authorId" to currentUserId,
            "authorName" to currentUserName,
            "createdAt" to Timestamp.now(),
            "userRole" to if (userRole == "admin") currentDiscussionType else userRole
        )
        
        val collectionName = when {
            userRole == "admin" && currentDiscussionType == "teacher" -> "generalDiscussions"
            userRole == "admin" && currentDiscussionType == "student" -> "generalDiscussions"
            userRole == "student" -> "generalDiscussions"
            else -> "generalDiscussions"
        }
        
        android.util.Log.d("Discussions", "Saving message to collection: $collectionName")
        
        db.collection(collectionName)
            .add(discussionData)
            .addOnSuccessListener { documentReference ->
                android.util.Log.d("Discussions", "Message saved with ID: ${documentReference.id}")
            }
            .addOnFailureListener { e ->
                android.util.Log.e("Discussions", "Error saving message: ${e.message}")
                Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show()
            }
    }
    
    
    private fun createMessageBubble(message: String, isSentByUser: Boolean, authorName: String = "", createdAt: Timestamp? = null, documentId: String = "", isPinned: Boolean = false): LinearLayout {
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
        
        // Add admin functionality for long press
        if (userRole == "admin" && documentId.isNotEmpty()) {
            container.setOnLongClickListener {
                if (!isSelectionMode) {
                    enterSelectionMode()
                }
                toggleMessageSelection(documentId, container)
                true
            }
            
            // Add selection indicator
            container.tag = documentId
            updateMessageSelection(container, documentId)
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
            text = formatTimestamp(createdAt)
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
        
        // Add pinned indicator if message is pinned
        if (isPinned) {
            val pinnedIndicator = TextView(this).apply {
                text = "📌 PINNED"
                textSize = 10f
                setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
                gravity = android.view.Gravity.END
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.topMargin = 4
                layoutParams = params
            }
            container.addView(pinnedIndicator)
        }
        
        container.addView(timeText)
        
        return container
    }
    
    private fun createAvatar(isUser: Boolean, authorName: String = "", authorId: String = ""): ImageView {
        return ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(120, 120).apply {
                if (isUser) marginEnd = 24 else marginStart = 24
            }
            
            // Use full name for avatar
            val fullName = if (authorName.isNotEmpty()) {
                authorName
            } else {
                if (isUser) currentUserName else "Unknown User"
            }
            
            // Create a circular background with the full name
            val avatarDrawable = createCircularAvatarDrawable(fullName, isUser)
            setImageDrawable(avatarDrawable)
            scaleType = ImageView.ScaleType.CENTER_CROP
            
            // Add admin blocking functionality
            if (userRole == "admin" && !isUser && authorId.isNotEmpty()) {
                setOnLongClickListener {
                    showUserBlockDialog(authorId, fullName)
                    true
                }
            }
        }
    }
    
    private fun generateColorFromName(name: String): Int {
        // Predefined set of attractive colors
        val colors = listOf(
            "#FF6B35", // Orange
            "#137FEC", // Blue
            "#28A745", // Green
            "#DC3545", // Red
            "#6F42C1", // Purple
            "#20C997", // Teal
            "#FD7E14", // Orange
            "#E83E8C", // Pink
            "#6C757D", // Gray
            "#FFC107", // Yellow
            "#17A2B8", // Cyan
            "#6610F2", // Indigo
            "#E74C3C", // Red
            "#3498DB", // Blue
            "#2ECC71", // Green
            "#9B59B6", // Purple
            "#F39C12", // Orange
            "#1ABC9C", // Turquoise
            "#34495E", // Dark Gray
            "#E67E22"  // Carrot
        )
        
        // Generate a consistent hash from the name
        var hash = 0
        for (char in name) {
            hash = hash * 31 + char.code
        }
        
        // Use absolute value and modulo to get a valid index
        val colorIndex = kotlin.math.abs(hash) % colors.size
        return android.graphics.Color.parseColor(colors[colorIndex])
    }
    
    private fun createCircularAvatarDrawable(fullName: String, isUser: Boolean): android.graphics.drawable.Drawable {
        val size = 120
        val bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        
        // Generate consistent random color based on user name
        val backgroundColor = generateColorFromName(fullName)
        
        val textColor = android.graphics.Color.WHITE
        
        // Draw circular background
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = backgroundColor
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        
        // Draw full name text (smaller size to fit)
        val textPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = textColor
            textSize = 16f // Smaller text size for full names
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        
        // Split text into lines if it's too long
        val words = fullName.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""
        
        for (word in words) {
            if (currentLine.isEmpty()) {
                currentLine = word
            } else {
                val testLine = "$currentLine $word"
                val bounds = android.graphics.Rect()
                textPaint.getTextBounds(testLine, 0, testLine.length, bounds)
                
                if (bounds.width() <= size - 20) { // Leave some padding
                    currentLine = testLine
                } else {
                    lines.add(currentLine)
                    currentLine = word
                }
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }
        
        // Draw each line
        val lineHeight = 20f
        val startY = size / 2f - (lines.size - 1) * lineHeight / 2f
        
        for (i in lines.indices) {
            val textBounds = android.graphics.Rect()
            textPaint.getTextBounds(lines[i], 0, lines[i].length, textBounds)
            val textY = startY + i * lineHeight + textBounds.height() / 2f
            
            canvas.drawText(lines[i], size / 2f, textY, textPaint)
        }
        
        return android.graphics.drawable.BitmapDrawable(resources, bitmap)
    }
    
    private fun loadDiscussions() {
        val collectionName = when {
            userRole == "admin" && currentDiscussionType == "teacher" -> "generalDiscussions"
            userRole == "admin" && currentDiscussionType == "student" -> "generalDiscussions"
            userRole == "student" -> "generalDiscussions"
            else -> "generalDiscussions"
        }
        
        
        try {
            // For admin, we need to filter by userRole to show only relevant messages
            val query = if (userRole == "admin") {
                db.collection(collectionName)
                    .whereEqualTo("userRole", if (currentDiscussionType == "teacher") "teacher" else "student")
                    .limit(50)
            } else {
                db.collection(collectionName)
                    .whereEqualTo("userRole", userRole)
                    .limit(50)
            }
            
            discussionListener = query.addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        android.util.Log.e("Discussions", "Error loading discussions: ${error.message}")
                        // Don't show error toast for cache-related errors
                        if (error.message?.contains("SQLiteBlobTooBigException") != true) {
                            Toast.makeText(this, "Failed to load discussions", Toast.LENGTH_SHORT).show()
                        }
                        return@addSnapshotListener
                    }
                
                if (snapshot != null) {
                    // Hide loading screen when data is received
                    hideLoadingScreen()
                    
                    chatContainer.removeAllViews()
                    
                    if (snapshot.isEmpty) {
                        showEmptyState()
                    } else {
                        // Sort documents: pinned messages first, then by createdAt timestamp
                        val sortedDocuments = snapshot.documents.sortedWith(compareBy<com.google.firebase.firestore.DocumentSnapshot> { doc ->
                            // Pinned messages come first (false = 0, true = 1, so we invert)
                            !(doc.getBoolean("pinned") ?: false)
                        }.thenBy { doc ->
                            // Then sort by timestamp (oldest first)
                            doc.getTimestamp("createdAt")?.seconds ?: 0L
                        })
                        
                        for (document in sortedDocuments) {
                            try {
                                val type = document.getString("type") ?: "text"
                                val authorId = document.getString("authorId") ?: ""
                                val authorName = document.getString("authorName") ?: ""
                                val createdAt = document.getTimestamp("createdAt")
                                
                                val isSentByUser = authorId == currentUserId
                                
                                if (type == "media") {
                                    // Handle media message
                                    val fileName = document.getString("fileName") ?: "Unknown File"
                                    val mimeType = document.getString("mimeType") ?: "application/octet-stream"
                                    val downloadUrl = document.getString("downloadUrl") ?: ""
                                    val base64Content = document.getString("content") ?: ""
                                    
                                    android.util.Log.d("Discussions", "Media message: fileName=$fileName, hasDownloadUrl=${downloadUrl.isNotEmpty()}, hasBase64=${base64Content.isNotEmpty()}")
                                    
                                    // Check if it's a new Firebase Storage message or old Base64 message
                                    if (downloadUrl.isNotEmpty()) {
                                        // New Firebase Storage message
                                        val isPinned = document.getBoolean("pinned") ?: false
                                        messagePinnedStatus[document.id] = isPinned
                                        addMediaMessageToChat(fileName, mimeType, downloadUrl, isSentByUser, authorName, createdAt, false, authorId, isPinned, document.id)
                                    } else if (base64Content.isNotEmpty()) {
                                        // Old Base64 message - convert to download URL format for compatibility
                                        val isPinned = document.getBoolean("pinned") ?: false
                                        messagePinnedStatus[document.id] = isPinned
                                        addMediaMessageToChat(fileName, mimeType, base64Content, isSentByUser, authorName, createdAt, true, authorId, isPinned, document.id)
                                    } else {
                                        // Fallback for corrupted messages
                                        android.util.Log.w("Discussions", "Media message has no content or downloadUrl: ${document.id}")
                                    }
                                } else {
                                    // Handle text message
                                    val message = document.getString("message") ?: ""
                                    val isPinned = document.getBoolean("pinned") ?: false
                                    messagePinnedStatus[document.id] = isPinned
                                    addMessageToChat(message, isSentByUser, authorName, createdAt, document.id, authorId, isPinned)
                                }
                            } catch (e: Exception) {
                                android.util.Log.e("Discussions", "Error processing document ${document.id}: ${e.message}")
                                e.printStackTrace()
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("Discussions", "Error setting up discussion listener: ${e.message}")
            e.printStackTrace()
            Toast.makeText(this, "Failed to load discussions", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun addMessageToChat(message: String, isSentByUser: Boolean, authorName: String = "", createdAt: Timestamp? = null, documentId: String = "", authorId: String = "", isPinned: Boolean = false) {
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
            val messageContainer = createMessageBubble(message, isSentByUser, authorName, createdAt, documentId, isPinned)
            val avatar = createAvatar(true, authorName, authorId)
            
            messageLayout.addView(messageContainer)
            messageLayout.addView(avatar)
        } else {
            // Received message (left side)
            val avatar = createAvatar(false, authorName, authorId)
            val messageContainer = createMessageBubble(message, isSentByUser, authorName, createdAt, documentId, isPinned)
            
            messageLayout.addView(avatar)
            messageLayout.addView(messageContainer)
        }
        
        // Insert pinned messages at the top, regular messages at the bottom
        if (isPinned) {
            // Find the first non-pinned message and insert before it
            var insertIndex = 0
            for (i in 0 until chatContainer.childCount) {
                val child = chatContainer.getChildAt(i)
                if (child is LinearLayout) {
                    // Check if this child contains a pinned message
                    var isChildPinned = false
                    for (j in 0 until child.childCount) {
                        val subChild = child.getChildAt(j)
                        if (subChild is LinearLayout && subChild.tag != null) {
                            val childDocumentId = subChild.tag as? String
                            if (childDocumentId != null && messagePinnedStatus[childDocumentId] == true) {
                                isChildPinned = true
                                break
                            }
                        }
                    }
                    if (!isChildPinned) {
                        insertIndex = i
                        break
                    }
                    insertIndex = i + 1
                }
            }
            chatContainer.addView(messageLayout, insertIndex)
        } else {
            chatContainer.addView(messageLayout)
            // Scroll to bottom only for non-pinned messages
            scrollToBottom()
        }
    }
    
    private fun getCurrentTime(): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        return sdf.format(Date())
    }
    
    private fun formatTimestamp(timestamp: Timestamp?): String {
        if (timestamp == null) return getCurrentTime()
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        return sdf.format(timestamp.toDate())
    }
    
    override fun onDestroy() {
        super.onDestroy()
        discussionListener?.remove()
        blockedUsersListener?.remove()
    }
    
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        
        if (requestCode == 100 && resultCode == RESULT_OK && data != null) {
            // Check if user is blocked
            if (isCurrentUserBlocked) {
                Toast.makeText(this, "You are blocked and cannot send media", Toast.LENGTH_SHORT).show()
                return
            }
            
            val uri = data.data
            if (uri != null) {
                try {
                    val fileName = getFileName(uri)
                    val mimeType = contentResolver.getType(uri)
                    saveMediaToFirebase(fileName, mimeType, uri)
                } catch (e: Exception) {
                    Toast.makeText(this, "Error attaching file", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    private fun saveMediaToFirebase(fileName: String, mimeType: String?, uri: android.net.Uri) {
        android.util.Log.d("Discussions", "Starting media upload: $fileName")
        
        try {
            // Check file size first - if too large, show error and don't proceed
            val inputStream = contentResolver.openInputStream(uri)
            val fileBytes = inputStream?.readBytes()
            inputStream?.close()
            
            if (fileBytes == null) {
                android.util.Log.e("Discussions", "Cannot read file: $fileName")
                Toast.makeText(this, "Cannot read selected file", Toast.LENGTH_SHORT).show()
                return
            }
            
            val fileSize = fileBytes.size.toLong()
            android.util.Log.d("Discussions", "File size: ${FirebaseSafetyUtils.formatFileSize(fileSize)}")
            
            // Check if file is too large - if so, show error and don't proceed
            if (!FirebaseSafetyUtils.isSafeForBase64Storage(fileSize)) {
                val fileSizeFormatted = FirebaseSafetyUtils.formatFileSize(fileSize)
                val maxSize = FirebaseSafetyUtils.formatFileSize(FirebaseSafetyUtils.getMaxBase64Size())
                android.util.Log.w("Discussions", "File too large: $fileSizeFormatted (max: $maxSize)")
                Toast.makeText(this, "File too large ($fileSizeFormatted). Maximum size is $maxSize.", Toast.LENGTH_LONG).show()
                return
            }
            
            // Show loading message only after size validation passes
            showMediaUploadingMessage(fileName)
            
            // Create a unique filename with timestamp
            val timestamp = System.currentTimeMillis()
            val fileExtension = fileName.substringAfterLast(".", "")
            val uniqueFileName = "media_${timestamp}_${currentUserId}.$fileExtension"
            
            android.util.Log.d("Discussions", "Unique filename: $uniqueFileName")
            
            // Create storage reference
            val storageRef = storage.reference.child("discussions").child(uniqueFileName)
            
            android.util.Log.d("Discussions", "Storage reference created: ${storageRef.path}")
            android.util.Log.d("Discussions", "Storage bucket: ${storage.app.options.storageBucket}")
            
            // Upload file to Firebase Storage
            val uploadTask = storageRef.putFile(uri)
            
            uploadTask.addOnProgressListener { taskSnapshot ->
                val progress = (100.0 * taskSnapshot.bytesTransferred / taskSnapshot.totalByteCount)
                android.util.Log.d("Discussions", "Upload progress: $progress%")
            }
            
            uploadTask.continueWithTask { task ->
                if (!task.isSuccessful) {
                    android.util.Log.e("Discussions", "Upload task failed: ${task.exception?.message}")
                    task.exception?.let { throw it }
                }
                android.util.Log.d("Discussions", "Upload completed, getting download URL...")
                storageRef.downloadUrl
            }.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val downloadUrl = task.result
                    android.util.Log.d("Discussions", "Download URL obtained: $downloadUrl")
                    
                    // Save media metadata to Firestore (without the actual file content)
                    val mediaData = hashMapOf(
                        "type" to "media",
                        "fileName" to fileName,
                        "mimeType" to (mimeType ?: "application/octet-stream"),
                        "downloadUrl" to downloadUrl.toString(),
                        "storagePath" to uniqueFileName,
                        "authorId" to currentUserId,
                        "authorName" to currentUserName,
                        "createdAt" to Timestamp.now(),
                        "userRole" to if (userRole == "admin") currentDiscussionType else userRole
                    )
                    
                    val collectionName = "generalDiscussions"
                    android.util.Log.d("Discussions", "Saving to collection: $collectionName")
                    
                    db.collection(collectionName)
                        .add(mediaData)
                        .addOnSuccessListener { documentReference ->
                            android.util.Log.d("Discussions", "Media saved with ID: ${documentReference.id}")
                            removeLoadingMediaMessage(fileName)
                            Toast.makeText(this, "File shared: $fileName", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener { e ->
                            android.util.Log.e("Discussions", "Error saving media metadata: ${e.message}")
                            e.printStackTrace()
                            removeLoadingMediaMessage(fileName)
                            Toast.makeText(this, "Failed to save file info: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                 } else {
                     android.util.Log.e("Discussions", "Error getting download URL: ${task.exception?.message}")
                     task.exception?.printStackTrace()
                     // Don't show error toast - fallback will handle it silently
                 }
            }
            
            uploadTask.addOnFailureListener { e ->
                android.util.Log.e("Discussions", "Upload failed: ${e.message}")
                e.printStackTrace()
                
                // Fallback to Base64 encoding if Firebase Storage fails (silent fallback)
                android.util.Log.d("Discussions", "Falling back to Base64 encoding...")
                saveMediaAsBase64(fileName, mimeType, uri)
            }
            
        } catch (e: Exception) {
            android.util.Log.e("Discussions", "Error processing media: ${e.message}")
            e.printStackTrace()
            // Don't show error toast - fallback will handle it silently
        }
    }
    
    private fun saveMediaAsBase64(fileName: String, mimeType: String?, uri: android.net.Uri) {
        try {
            android.util.Log.d("Discussions", "Saving media as Base64: $fileName")
            
            // Read file content
            val inputStream = contentResolver.openInputStream(uri)
            val fileBytes = inputStream?.readBytes()
            inputStream?.close()
            
            if (fileBytes != null) {
                val fileSize = fileBytes.size.toLong()
                android.util.Log.d("Discussions", "Base64 file size: ${FirebaseSafetyUtils.formatFileSize(fileSize)}")
                
                // Use FirebaseSafetyUtils to check file size
                if (!FirebaseSafetyUtils.isSafeForBase64Storage(fileSize)) {
                    val fileSizeFormatted = FirebaseSafetyUtils.formatFileSize(fileSize)
                    val maxSize = FirebaseSafetyUtils.formatFileSize(FirebaseSafetyUtils.getMaxBase64Size())
                    android.util.Log.w("Discussions", "File too large for Base64 storage: $fileSizeFormatted (max: $maxSize)")
                    Toast.makeText(this, "File too large to share ($fileSizeFormatted). Maximum size is $maxSize.", Toast.LENGTH_LONG).show()
                    return
                }
                
                // Convert to base64 for storage in Firestore
                val base64Content = android.util.Base64.encodeToString(fileBytes, android.util.Base64.DEFAULT)
                
                val mediaData = hashMapOf(
                    "type" to "media",
                    "fileName" to fileName,
                    "mimeType" to (mimeType ?: "application/octet-stream"),
                    "content" to base64Content,
                    "authorId" to currentUserId,
                    "authorName" to currentUserName,
                    "createdAt" to Timestamp.now(),
                    "userRole" to if (userRole == "admin") currentDiscussionType else userRole
                )
                
                val collectionName = "generalDiscussions"
                
                db.collection(collectionName)
                    .add(mediaData)
                    .addOnSuccessListener { documentReference ->
                        android.util.Log.d("Discussions", "Media saved as Base64 with ID: ${documentReference.id}")
                        removeLoadingMediaMessage(fileName)
                        Toast.makeText(this, "File shared: $fileName", Toast.LENGTH_SHORT).show()
                    }
                     .addOnFailureListener { e ->
                         android.util.Log.e("Discussions", "Error saving Base64 media: ${e.message}")
                         removeLoadingMediaMessage(fileName)
                         Toast.makeText(this, "Failed to share file: ${e.message}", Toast.LENGTH_SHORT).show()
                     }
            } else {
                removeLoadingMediaMessage(fileName)
                Toast.makeText(this, "Could not read file", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("Discussions", "Error saving Base64 media: ${e.message}")
            removeLoadingMediaMessage(fileName)
            Toast.makeText(this, "Error processing file: ${e.message}", Toast.LENGTH_SHORT).show()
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
    
    private fun addMediaMessageToChat(fileName: String, mimeType: String?, content: String, isSentByUser: Boolean, authorName: String = "", createdAt: Timestamp? = null, isBase64: Boolean = false, authorId: String = "", isPinned: Boolean = false, documentId: String = "") {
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
            val messageContainer = createMediaBubble(fileName, mimeType, content, isSentByUser, createdAt, isBase64, isPinned, documentId)
            val avatar = createAvatar(true, authorName, authorId)
            
            messageLayout.addView(messageContainer)
            messageLayout.addView(avatar)
        } else {
            // Received message (left side)
            val avatar = createAvatar(false, authorName, authorId)
            val messageContainer = createMediaBubble(fileName, mimeType, content, isSentByUser, createdAt, isBase64, isPinned, documentId)
            
            messageLayout.addView(avatar)
            messageLayout.addView(messageContainer)
        }
        
        // Insert pinned messages at the top, regular messages at the bottom
        if (isPinned) {
            // Find the first non-pinned message and insert before it
            var insertIndex = 0
            for (i in 0 until chatContainer.childCount) {
                val child = chatContainer.getChildAt(i)
                if (child is LinearLayout) {
                    // Check if this child contains a pinned message
                    var isChildPinned = false
                    for (j in 0 until child.childCount) {
                        val subChild = child.getChildAt(j)
                        if (subChild is LinearLayout && subChild.tag != null) {
                            val childDocumentId = subChild.tag as? String
                            if (childDocumentId != null && messagePinnedStatus[childDocumentId] == true) {
                                isChildPinned = true
                                break
                            }
                        }
                    }
                    if (!isChildPinned) {
                        insertIndex = i
                        break
                    }
                    insertIndex = i + 1
                }
            }
            chatContainer.addView(messageLayout, insertIndex)
        } else {
            chatContainer.addView(messageLayout)
            // Scroll to bottom only for non-pinned messages
            scrollToBottom()
        }
    }
    
    private fun createMediaBubble(fileName: String, mimeType: String?, content: String, isSentByUser: Boolean, createdAt: Timestamp? = null, isBase64: Boolean = false, isPinned: Boolean = false, documentId: String = ""): LinearLayout {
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
            
            // Add admin functionality
            if (userRole == "admin" && documentId.isNotEmpty()) {
                tag = documentId
                setOnLongClickListener { view ->
                    android.util.Log.d("Discussions", "Media message long clicked: $documentId")
                    toggleMessageSelection(documentId, view as LinearLayout)
                    true
                }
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
            text = formatTimestamp(createdAt)
            textSize = 10f
            setTextColor(resources.getColor(
                if (isSentByUser) R.color.blue else android.R.color.darker_gray,
                theme
            ))
            gravity = android.view.Gravity.END
        }
        
        container.addView(mediaContainer)
        
        // Add pinned indicator if message is pinned
        if (isPinned) {
            val pinnedIndicator = TextView(this).apply {
                text = "📌 PINNED"
                textSize = 10f
                setTextColor(resources.getColor(android.R.color.holo_orange_dark, theme))
                gravity = android.view.Gravity.END
                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                params.topMargin = 4
                layoutParams = params
            }
            container.addView(pinnedIndicator)
        }
        
        container.addView(timeText)
        
        // Add click listener to open file
        mediaContainer.setOnClickListener {
            try {
                if (isBase64 && content.isNotEmpty()) {
                    // Handle old Base64 content
                    val fileBytes = android.util.Base64.decode(content, android.util.Base64.DEFAULT)
                    val tempFile = java.io.File(cacheDir, fileName)
                    tempFile.writeBytes(fileBytes)
                    
                    val uri = androidx.core.content.FileProvider.getUriForFile(
                        this,
                        "${packageName}.fileprovider",
                        tempFile
                    )
                    
                    val intent = Intent(Intent.ACTION_VIEW)
                    intent.setDataAndType(uri, mimeType)
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    startActivity(intent)
                } else if (!isBase64 && content.isNotEmpty()) {
                    // Handle new Firebase Storage content (downloadUrl)
                    val storageRef = storage.getReferenceFromUrl(content)
                    val tempFile = java.io.File(cacheDir, fileName)
                    
                    storageRef.getFile(tempFile).addOnSuccessListener {
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            this,
                            "${packageName}.fileprovider",
                            tempFile
                        )
                        
                val intent = Intent(Intent.ACTION_VIEW)
                intent.setDataAndType(uri, mimeType)
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                startActivity(intent)
                    }.addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to download file: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "File not available", Toast.LENGTH_SHORT).show()
                }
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
    
    private fun showUserBlockDialog(userId: String, userName: String) {
        val isBlocked = blockedUsers.contains(userId)
        val action = if (isBlocked) "Unblock" else "Block"
        
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("$action User")
            .setMessage("Do you want to $action $userName?")
            .setPositiveButton(action) { _, _ ->
                if (isBlocked) {
                    unblockUser(userId, userName)
                } else {
                    blockUser(userId, userName)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    // ==================== ADMIN FUNCTIONALITY ====================
    
    private fun enterSelectionMode() {
        android.util.Log.d("Discussions", "enterSelectionMode called")
        isSelectionMode = true
        selectedMessages.clear()
        // Show admin action bar
        showAdminActionBar()
    }
    
    private fun exitSelectionMode() {
        isSelectionMode = false
        selectedMessages.clear()
        // Hide admin action bar
        hideAdminActionBar()
        // Update all message selections
        updateAllMessageSelections()
    }
    
    private fun toggleMessageSelection(documentId: String, container: LinearLayout) {
        android.util.Log.d("Discussions", "toggleMessageSelection called - documentId: $documentId")
        val isPinned = messagePinnedStatus[documentId] ?: false
        android.util.Log.d("Discussions", "Message pinned status: $isPinned")
        
        if (selectedMessages.contains(documentId)) {
            selectedMessages.remove(documentId)
            android.util.Log.d("Discussions", "Message deselected - remaining: ${selectedMessages.size}")
        } else {
            selectedMessages.add(documentId)
            android.util.Log.d("Discussions", "Message selected - total: ${selectedMessages.size}")
        }
        updateMessageSelection(container, documentId)
        updateAdminActionBar()
        
        // If no messages selected, exit selection mode
        if (selectedMessages.isEmpty()) {
            exitSelectionMode()
        }
    }
    
    private fun updateMessageSelection(container: LinearLayout, documentId: String) {
        if (isSelectionMode) {
            if (selectedMessages.contains(documentId)) {
                // Selected state
                container.background = resources.getDrawable(android.R.color.holo_blue_light, theme)
                container.alpha = 0.7f
            } else {
                // Unselected state
                container.background = resources.getDrawable(R.drawable.bg_message_received, theme)
                container.alpha = 1.0f
            }
        } else {
            // Normal state
            container.background = resources.getDrawable(R.drawable.bg_message_received, theme)
            container.alpha = 1.0f
        }
    }
    
    private fun updateAllMessageSelections() {
        for (i in 0 until chatContainer.childCount) {
            val child = chatContainer.getChildAt(i)
            if (child is LinearLayout) {
                // Find the message container by looking for one with a tag
                for (j in 0 until child.childCount) {
                    val subChild = child.getChildAt(j)
                    if (subChild is LinearLayout && subChild.tag != null) {
                        val documentId = subChild.tag as? String
                        if (documentId != null) {
                            updateMessageSelection(subChild, documentId)
                        }
                    }
                }
            }
        }
    }
    
    private fun showAdminActionBar() {
        android.util.Log.d("Discussions", "showAdminActionBar called - selectedMessages: ${selectedMessages.size}")
        
        // Create admin action bar
        val actionBar = LinearLayout(this).apply {
            id = R.id.admin_action_bar
            orientation = LinearLayout.HORIZONTAL
            background = resources.getDrawable(android.R.color.white, theme)
            setPadding(16, 16, 16, 16)
            elevation = 8f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        
        // Delete button
        val deleteBtn = Button(this).apply {
            text = "Delete (${selectedMessages.size})"
            setTextColor(resources.getColor(android.R.color.white, theme))
            setBackgroundColor(resources.getColor(android.R.color.holo_red_dark, theme))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { 
                android.util.Log.d("Discussions", "Delete button clicked")
                deleteSelectedMessages() 
            }
        }
        
        // Pin button
        val pinBtn = Button(this).apply {
            text = "Pin"
            setTextColor(resources.getColor(android.R.color.white, theme))
            setBackgroundColor(resources.getColor(android.R.color.holo_blue_dark, theme))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { 
                android.util.Log.d("Discussions", "Pin button clicked")
                pinSelectedMessages()
            }
        }
        
        // Unpin button - only show if selected message is pinned
        val isSelectedMessagePinned = selectedMessages.any { messagePinnedStatus[it] == true }
        val unpinBtn = Button(this).apply {
            text = "Unpin"
            setTextColor(resources.getColor(android.R.color.white, theme))
            setBackgroundColor(resources.getColor(android.R.color.holo_orange_dark, theme))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            visibility = if (isSelectedMessagePinned) View.VISIBLE else View.GONE
            setOnClickListener { 
                android.util.Log.d("Discussions", "Unpin button clicked")
                unpinSelectedMessages()
            }
        }
        
        // Cancel button
        val cancelBtn = Button(this).apply {
            text = "Cancel"
            setTextColor(resources.getColor(android.R.color.white, theme))
            setBackgroundColor(resources.getColor(android.R.color.darker_gray, theme))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { 
                android.util.Log.d("Discussions", "Cancel button clicked")
                exitSelectionMode() 
            }
        }
        
        actionBar.addView(deleteBtn)
        actionBar.addView(pinBtn)
        actionBar.addView(unpinBtn)
        actionBar.addView(cancelBtn)
        
        // Add to the main layout with proper positioning
        val mainLayout = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.main_layout)
        
        // Remove existing action bar if any
        val existingActionBar = findViewById<LinearLayout>(R.id.admin_action_bar)
        if (existingActionBar != null) {
            mainLayout.removeView(existingActionBar)
        }
        
        // Set simple layout parameters
        val layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        actionBar.layoutParams = layoutParams
        
        // Add new action bar
        mainLayout.addView(actionBar)
        
        android.util.Log.d("Discussions", "Action bar added to main layout with bottom positioning")
        
        // Make sure it's visible and on top
        actionBar.visibility = View.VISIBLE
        actionBar.bringToFront()
        actionBar.elevation = 16f // Higher elevation to ensure it's on top
    }
    
    private fun hideAdminActionBar() {
        val actionBar = findViewById<LinearLayout>(R.id.admin_action_bar)
        if (actionBar != null) {
            val mainLayout = findViewById<androidx.constraintlayout.widget.ConstraintLayout>(R.id.main_layout)
            mainLayout.removeView(actionBar)
        }
    }
    
    private fun updateAdminActionBar() {
        android.util.Log.d("Discussions", "updateAdminActionBar called - selectedMessages: ${selectedMessages.size}")
        val actionBar = findViewById<LinearLayout>(R.id.admin_action_bar)
        if (actionBar != null) {
            android.util.Log.d("Discussions", "Action bar found, updating buttons")
            val deleteBtn = actionBar.getChildAt(0) as Button
            deleteBtn.text = "Delete (${selectedMessages.size})"
            
            // Update unpin button visibility
            val unpinBtn = actionBar.getChildAt(2) as Button
            val isSelectedMessagePinned = selectedMessages.any { messagePinnedStatus[it] == true }
            unpinBtn.visibility = if (isSelectedMessagePinned) View.VISIBLE else View.GONE
            
            android.util.Log.d("Discussions", "Delete button updated: ${deleteBtn.text}, Unpin button visible: ${unpinBtn.visibility == View.VISIBLE}")
        } else {
            android.util.Log.d("Discussions", "Action bar not found!")
        }
    }
    
    private fun deleteSelectedMessages() {
        if (selectedMessages.isEmpty()) return
        
        val batch = db.batch()
        for (documentId in selectedMessages) {
            val docRef = db.collection("generalDiscussions").document(documentId)
            batch.delete(docRef)
        }
        
        batch.commit()
            .addOnSuccessListener {
                Toast.makeText(this, "Messages deleted successfully", Toast.LENGTH_SHORT).show()
                exitSelectionMode()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to delete messages: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun pinSelectedMessages() {
        if (selectedMessages.isEmpty()) return
        
        android.util.Log.d("Discussions", "pinSelectedMessages called - selectedMessages: ${selectedMessages.size}")
        
        // Only allow pinning one message at a time
        if (selectedMessages.size > 1) {
            Toast.makeText(this, "Only one message can be pinned at a time", Toast.LENGTH_SHORT).show()
            return
        }
        
        val messageToPin = selectedMessages.first()
        
        // First, unpin any existing pinned messages
        db.collection("generalDiscussions")
            .whereEqualTo("pinned", true)
            .get()
            .addOnSuccessListener { documents ->
                val batch = db.batch()
                
                // Unpin all existing pinned messages
                for (document in documents) {
                    batch.update(document.reference, "pinned", false)
                }
                
                // Pin the selected message
                val docRef = db.collection("generalDiscussions").document(messageToPin)
                batch.update(docRef, "pinned", true)
                
                batch.commit()
                    .addOnSuccessListener {
                        android.util.Log.d("Discussions", "Message pinned successfully: $messageToPin")
                        Toast.makeText(this, "Message pinned successfully", Toast.LENGTH_SHORT).show()
                        exitSelectionMode()
                    }
                    .addOnFailureListener { e ->
                        android.util.Log.e("Discussions", "Failed to pin message: ${e.message}")
                        Toast.makeText(this, "Failed to pin message: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                android.util.Log.e("Discussions", "Failed to unpin existing messages: ${e.message}")
                Toast.makeText(this, "Failed to pin message: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun unpinSelectedMessages() {
        if (selectedMessages.isEmpty()) return
        
        android.util.Log.d("Discussions", "unpinSelectedMessages called - selectedMessages: ${selectedMessages.size}")
        
        val batch = db.batch()
        for (documentId in selectedMessages) {
            val docRef = db.collection("generalDiscussions").document(documentId)
            batch.update(docRef, "pinned", false)
        }
        
        batch.commit()
            .addOnSuccessListener {
                android.util.Log.d("Discussions", "Messages unpinned successfully")
                Toast.makeText(this, "Messages unpinned successfully", Toast.LENGTH_SHORT).show()
                exitSelectionMode()
            }
            .addOnFailureListener { e ->
                android.util.Log.e("Discussions", "Failed to unpin messages: ${e.message}")
                Toast.makeText(this, "Failed to unpin messages: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun blockUser(userId: String, userName: String) {
        val blockData = hashMapOf(
            "blockedUserId" to userId,
            "blockedUserName" to userName,
            "blockedBy" to currentUserId,
            "blockedAt" to Timestamp.now(),
            "userRole" to userRole
        )
        
        db.collection("blockedUsers")
            .add(blockData)
            .addOnSuccessListener {
                blockedUsers.add(userId)
                Toast.makeText(this, "$userName has been blocked", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to block user: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun unblockUser(userId: String, userName: String) {
        db.collection("blockedUsers")
            .whereEqualTo("blockedUserId", userId)
            .whereEqualTo("blockedBy", currentUserId)
            .get()
            .addOnSuccessListener { documents ->
                val batch = db.batch()
                for (document in documents) {
                    batch.delete(document.reference)
                }
                batch.commit()
                    .addOnSuccessListener {
                        blockedUsers.remove(userId)
                        Toast.makeText(this, "$userName has been unblocked", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed to unblock user: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
    }
    
    private fun loadBlockedUsers() {
        db.collection("blockedUsers")
            .whereEqualTo("blockedBy", currentUserId)
            .get()
            .addOnSuccessListener { documents ->
                blockedUsers.clear()
                for (document in documents) {
                    val blockedUserId = document.getString("blockedUserId")
                    if (blockedUserId != null) {
                        blockedUsers.add(blockedUserId)
                    }
                }
            }
    }
    
    private fun setupBlockingListener() {
        // Listen for real-time blocking status changes
        blockedUsersListener = db.collection("blockedUsers")
            .whereEqualTo("blockedUserId", currentUserId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    android.util.Log.e("Discussions", "Error listening to blocking status: ${e.message}")
                    return@addSnapshotListener
                }
                
                val wasBlocked = isCurrentUserBlocked
                isCurrentUserBlocked = !snapshot?.isEmpty()!!
                
                // If blocking status changed, update UI
                if (wasBlocked != isCurrentUserBlocked) {
                    if (isCurrentUserBlocked) {
                        showBlockedPopup()
                        blockUserInput()
                    } else {
                        hideBlockedPopup()
                        unblockUserInput()
                    }
                }
            }
    }
    
    private fun showBlockedPopup() {
        // Show center screen popup
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("You have been blocked")
            .setMessage("You have been blocked by an admin and cannot send messages.")
            .setCancelable(false)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
    
    private fun hideBlockedPopup() {
        // Hide any existing blocked popup if needed
        // This is handled by the dialog being dismissed
    }
    
    private fun blockUserInput() {
        // Disable input field and buttons
        etMessage.isEnabled = false
        etMessage.hint = "You are blocked - cannot send messages"
        etMessage.setText("")
        
        // Disable send button
        findViewById<ImageButton>(R.id.btn_send).isEnabled = false
        findViewById<ImageButton>(R.id.btn_send).alpha = 0.5f
        
        // Disable attach button
        findViewById<ImageButton>(R.id.btn_attach).isEnabled = false
        findViewById<ImageButton>(R.id.btn_attach).alpha = 0.5f
        
        // Add blocked message to chat
        addBlockedMessageToChat()
    }
    
    private fun unblockUserInput() {
        // Re-enable input field and buttons
        etMessage.isEnabled = true
        etMessage.hint = "Type a message..."
        
        // Re-enable send button
        findViewById<ImageButton>(R.id.btn_send).isEnabled = true
        findViewById<ImageButton>(R.id.btn_send).alpha = 1.0f
        
        // Re-enable attach button
        findViewById<ImageButton>(R.id.btn_attach).isEnabled = true
        findViewById<ImageButton>(R.id.btn_attach).alpha = 1.0f
        
        // Remove blocked message from chat
        removeBlockedMessageFromChat()
    }
    
    private fun addBlockedMessageToChat() {
        val messageLayout = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 32
            }
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            tag = "blocked_message" // Tag to identify blocked message
        }
        
        val blockedText = TextView(this).apply {
            text = "You are blocked and cannot send messages"
            setTextColor(resources.getColor(android.R.color.holo_red_dark, theme))
            textSize = 14f
            setPadding(32, 16, 32, 16)
            background = resources.getDrawable(android.R.color.white, theme)
            setPadding(16, 16, 16, 16)
        }
        
        messageLayout.addView(blockedText)
        chatContainer.addView(messageLayout)
        scrollToBottom()
    }
    
    private fun removeBlockedMessageFromChat() {
        for (i in 0 until chatContainer.childCount) {
            val child = chatContainer.getChildAt(i)
            if (child is LinearLayout && child.tag == "blocked_message") {
                chatContainer.removeView(child)
                break
            }
        }
    }
}

