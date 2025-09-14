package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class CourseDetailsActivity : AppCompatActivity() {
    
    private lateinit var courseData: JSONObject
    private var courseName: String = ""
    private var courseId: String = ""
    private var teacherId: String = ""
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_course_details)
        
        // Handle punch hole
        window.decorView.fitsSystemWindows = true
        
        // Load course data from JSON
        loadCourseData()
        
        // Get course data from intent
        courseName = intent.getStringExtra("course_name") ?: "Introduction to Programming"
        courseId = intent.getStringExtra("courseId") ?: ""
        teacherId = intent.getStringExtra("teacherId") ?: ""
        
        // Debug logging
        android.util.Log.d("CourseDetailsActivity", "Course Name: $courseName")
        android.util.Log.d("CourseDetailsActivity", "Course ID: '$courseId'")
        android.util.Log.d("CourseDetailsActivity", "Teacher ID: '$teacherId'")
        
        // Initialize swipe refresh
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        swipeRefreshLayout.setOnRefreshListener {
            // Reload course content
            if (courseId.isNotEmpty() && teacherId.isNotEmpty()) {
                loadCourseFromFirebase()
            } else {
                val courseCode = intent.getStringExtra("course_code") ?: ""
                if (courseCode.isNotEmpty()) {
                    findCourseByNameAndCode(courseName, courseCode)
                } else {
                    updateCourseContent(courseName)
                }
            }
        }
        
        // Load course content from Firebase if we have the IDs, otherwise try to find course by name
        if (courseId.isNotEmpty() && teacherId.isNotEmpty()) {
            loadCourseFromFirebase()
        } else {
            // Try to find course by name and code (for existing enrollments without IDs)
            val courseCode = intent.getStringExtra("course_code") ?: ""
            if (courseCode.isNotEmpty()) {
                findCourseByNameAndCode(courseName, courseCode)
            } else {
                // Fallback to static data
        updateCourseContent(courseName)
            }
        }
        
        // Bottom navigation removed from this page
    }
    
    private fun loadCourseData() {
        try {
            val inputStream = assets.open("course_data.json")
            val json = inputStream.bufferedReader().use { it.readText() }
            val jsonObject = JSONObject(json)
            courseData = jsonObject
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
    
    private fun showLoading() {
        findViewById<android.widget.ProgressBar>(R.id.loadingIndicator)?.visibility = android.view.View.VISIBLE
        swipeRefreshLayout.visibility = android.view.View.GONE
    }
    
    private fun hideLoading() {
        findViewById<android.widget.ProgressBar>(R.id.loadingIndicator)?.visibility = android.view.View.GONE
        swipeRefreshLayout.visibility = android.view.View.VISIBLE
        
        // Stop swipe refresh
        swipeRefreshLayout.isRefreshing = false
    }
    
    private fun loadCourseFromFirebase() {
        android.util.Log.d("CourseDetailsActivity", "Loading course from Firebase: $courseId")
        
        // Show loading indicator
        showLoading()
        
        // Set up course UI immediately with basic info
        setupCourseUI()
        
        // Load modules and assignments in parallel for faster loading
        loadModulesAndAssignmentsInParallel()
    }
    
    private fun setupCourseUI() {
        // Update the course title in UI immediately
        val courseTitleText = findViewById<TextView>(R.id.course_title)
        courseTitleText.text = courseName
        
        // Set course color for title and banner
        val courseColor = CourseColorUtils.getCourseColor(courseName)
        val textColor = CourseColorUtils.getContrastTextColor(courseColor)
        
        courseTitleText.setTextColor(textColor)
        
        // Update banner background color
        val banner = findViewById<android.widget.FrameLayout>(R.id.course_banner)
        banner.setBackgroundColor(courseColor)
        
        android.util.Log.d("CourseDetailsActivity", "Set up UI for course: $courseName")
    }
    
    private fun loadModulesAndAssignmentsInParallel() {
        val courseRef = db.collection("teachers").document(teacherId).collection("courses").document(courseId)
        
        var modulesLoaded = false
        var assignmentsLoaded = false
        
        // Load modules (published ones only)
        courseRef.collection("modules")
            .whereEqualTo("status", "published")
            .get()
            .addOnSuccessListener { snapshot ->
                android.util.Log.d("CourseDetailsActivity", "Loaded ${snapshot.size()} modules")
                displayModules(snapshot.documents)
                modulesLoaded = true
                if (assignmentsLoaded) hideLoading()
            }
            .addOnFailureListener { e ->
                android.util.Log.e("CourseDetailsActivity", "Failed to load modules: ${e.message}")
                showEmptyModules()
                modulesLoaded = true
                if (assignmentsLoaded) hideLoading()
            }
        
        // Load assignments in parallel
        courseRef.collection("assignments")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                android.util.Log.d("CourseDetailsActivity", "Loaded ${snapshot.size()} assignments")
                displayAssignments(snapshot.documents)
                assignmentsLoaded = true
                if (modulesLoaded) hideLoading()
            }
            .addOnFailureListener { e ->
                android.util.Log.e("CourseDetailsActivity", "Failed to load assignments: ${e.message}")
                showEmptyAssignments()
                assignmentsLoaded = true
                if (modulesLoaded) hideLoading()
            }
    }
    
    private fun displayModules(documents: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val modulesContainer = findViewById<LinearLayout>(R.id.modules_container)
        modulesContainer.removeAllViews()
        
        if (documents.isEmpty()) {
            showEmptyModules()
        } else {
            // Sort modules by module number (ascending order)
            val sortedDocs = documents.sortedBy { doc ->
                doc.getLong("moduleNumber") ?: 0L
            }
            
            sortedDocs.forEachIndexed { index, doc ->
                val moduleView = createFirebaseModuleView(doc)
                
                // Add spacing between modules
                if (index > 0) {
                    val spacing = android.view.View(this)
                    spacing.layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        resources.getDimensionPixelSize(R.dimen.module_spacing)
                    )
                    modulesContainer.addView(spacing)
                }
                
                modulesContainer.addView(moduleView)
            }
        }
    }
    
    private fun displayAssignments(documents: List<com.google.firebase.firestore.DocumentSnapshot>) {
        val assignmentsContainer = findViewById<LinearLayout>(R.id.assignments_container)
        assignmentsContainer.removeAllViews()
        
        if (documents.isEmpty()) {
            showEmptyAssignments()
        } else {
            // Sort assignments by creation date (newest first)
            val sortedDocs = documents.sortedByDescending { doc ->
                doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now()
            }
            
            sortedDocs.forEachIndexed { index, doc ->
                val assignmentView = createFirebaseAssignmentView(doc, index)
                
                // Add spacing between assignments
                if (index > 0) {
                    val spacing = android.view.View(this)
                    spacing.layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        resources.getDimensionPixelSize(R.dimen.assignment_spacing)
                    )
                    assignmentsContainer.addView(spacing)
                }
                
                assignmentsContainer.addView(assignmentView)
            }
        }
    }
    
    private fun findCourseByNameAndCode(courseName: String, courseCode: String) {
        android.util.Log.d("CourseDetailsActivity", "Finding course by name: $courseName, code: $courseCode")
        
        // Show loading indicator
        showLoading()
        
        // Instead of using collectionGroup which requires an index, 
        // directly try the alternative approach
        findCourseAlternative(courseName, courseCode)
    }
    
    private fun findCourseAlternative(courseName: String, courseCode: String) {
        android.util.Log.d("CourseDetailsActivity", "Trying alternative course search")
        
        // Get the instructor email from intent
        val instructorEmail = intent.getStringExtra("instructor") ?: ""
        
        if (instructorEmail.isNotEmpty()) {
            // Find teacher by email first
            db.collection("teachers")
                .get()
                .addOnSuccessListener { teacherSnapshot ->
                    var courseFound = false
                    var remainingChecks = teacherSnapshot.size()
                    
                    if (remainingChecks == 0) {
                        // No teachers found, just show empty modules
                        showEmptyModules()
                        updateCourseTitle(courseName)
                        hideLoading()
                        return@addOnSuccessListener
                    }
                    
                    teacherSnapshot.documents.forEach { teacherDoc ->
                        val teacherId = teacherDoc.id
                        
                        // Check courses under this teacher
                        db.collection("teachers")
                            .document(teacherId)
                            .collection("courses")
                            .whereEqualTo("title", courseName)
                            .get()
                            .addOnSuccessListener { courseSnapshot ->
                                remainingChecks--
                                
                                if (!courseFound && !courseSnapshot.isEmpty) {
                                    val courseDoc = courseSnapshot.documents.firstOrNull { 
                                        it.getString("code") == courseCode 
                                    }
                                    
                                    if (courseDoc != null) {
                                        courseFound = true
                                        this.courseId = courseDoc.id
                                        this.teacherId = teacherId
                                        
                                        android.util.Log.d("CourseDetailsActivity", "Found course via alternative search")
                                        
                                        // Load the course
                                        loadCourseFromFirebase()
                                    }
                                }
                                
                                if (remainingChecks == 0 && !courseFound) {
                                    // All teachers checked, no course found
                                    showEmptyModules()
                                    updateCourseTitle(courseName)
                                    hideLoading()
                                }
                            }
                            .addOnFailureListener {
                                remainingChecks--
                                if (remainingChecks == 0 && !courseFound) {
                                    showEmptyModules()
                                    updateCourseTitle(courseName)
                                    hideLoading()
                                }
                            }
                    }
                }
                .addOnFailureListener {
                    // Can't find teachers, just show the course name
                    showEmptyModules()
                    updateCourseTitle(courseName)
                    hideLoading()
                }
        } else {
            // No instructor email, just show the course
            showEmptyModules()
            updateCourseTitle(courseName)
            hideLoading()
        }
    }
    
    private fun updateCourseTitle(courseName: String) {
        val courseTitleText = findViewById<TextView>(R.id.course_title)
        courseTitleText.text = courseName
        
        // Set course color for title and banner
        val courseColor = CourseColorUtils.getCourseColor(courseName)
        val textColor = CourseColorUtils.getContrastTextColor(courseColor)
        
        courseTitleText.setTextColor(textColor)
        
        // Update banner background color
        val banner = findViewById<android.widget.FrameLayout>(R.id.course_banner)
        banner.setBackgroundColor(courseColor)
    }
    
    private fun loadModulesFromFirebase() {
        android.util.Log.d("CourseDetailsActivity", "Loading modules from Firebase: $courseId")
        
        // Load modules from Firebase
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .whereEqualTo("status", "published")
            .get()
            .addOnSuccessListener { snapshot ->
                android.util.Log.d("CourseDetailsActivity", "Loaded ${snapshot.size()} modules from Firebase")
                
                val modulesContainer = findViewById<LinearLayout>(R.id.modules_container)
                modulesContainer.removeAllViews()
                
                if (snapshot.isEmpty) {
                    showEmptyModules()
                } else {
                    // Sort modules by module number (ascending order)
                    val sortedDocs = snapshot.documents.sortedBy { doc ->
                        doc.getLong("moduleNumber") ?: 0L
                    }
                    
                    sortedDocs.forEachIndexed { index, doc ->
                        val moduleView = createFirebaseModuleView(doc)
                        
                        // Add spacing between modules
                        if (index > 0) {
                            val spacing = android.view.View(this)
                            spacing.layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                resources.getDimensionPixelSize(R.dimen.module_spacing)
                            )
                            modulesContainer.addView(spacing)
                        }
                        
                        modulesContainer.addView(moduleView)
                    }
                }
                
                // Now load assignments from Firebase
                loadAssignmentsFromFirebase()
            }
            .addOnFailureListener { e ->
                android.util.Log.e("CourseDetailsActivity", "Failed to load modules: ${e.message}")
                Toast.makeText(this, "Failed to load modules: ${e.message}", Toast.LENGTH_SHORT).show()
                hideLoading()
            }
    }
    
    private fun loadAssignmentsFromFirebase() {
        android.util.Log.d("CourseDetailsActivity", "Loading assignments from Firebase: $courseId")
        
        // Load assignments from Firebase
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .get()
            .addOnSuccessListener { snapshot ->
                android.util.Log.d("CourseDetailsActivity", "Loaded ${snapshot.size()} assignments from Firebase")
                
                val assignmentsContainer = findViewById<LinearLayout>(R.id.assignments_container)
                assignmentsContainer.removeAllViews()
                
                if (snapshot.isEmpty) {
                    showEmptyAssignments()
                } else {
                    // Sort assignments by creation date (newest first)
                    val sortedDocs = snapshot.documents.sortedByDescending { doc ->
                        doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now()
                    }
                    
                    sortedDocs.forEachIndexed { index, doc ->
                        val assignmentView = createFirebaseAssignmentView(doc, index)
                        
                        // Add spacing between assignments
                        if (index > 0) {
                            val spacing = android.view.View(this)
                            spacing.layoutParams = LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT,
                                resources.getDimensionPixelSize(R.dimen.assignment_spacing)
                            )
                            assignmentsContainer.addView(spacing)
                        }
                        
                        assignmentsContainer.addView(assignmentView)
                    }
                }
                
                // Hide loading indicator
                hideLoading()
            }
            .addOnFailureListener { e ->
                android.util.Log.e("CourseDetailsActivity", "Failed to load assignments: ${e.message}")
                Toast.makeText(this, "Failed to load assignments: ${e.message}", Toast.LENGTH_SHORT).show()
                hideLoading()
        }
    }
    
    private fun updateCourseContent(courseName: String) {
        try {
            val courses = courseData.getJSONArray("courses")
            var course: JSONObject? = null
            
            // Find the course by name
            for (i in 0 until courses.length()) {
                val courseObj = courses.getJSONObject(i)
                if (courseObj.getString("name") == courseName) {
                    course = courseObj
                    break
                }
            }
            
            if (course != null) {
                // Update course title with color
                val courseTitle = findViewById<TextView>(R.id.course_title)
                val courseTitleText = course.getString("title")
                courseTitle.text = courseTitleText
                
                // Set course color for title and banner
                val courseColor = CourseColorUtils.getCourseColor(courseTitleText)
                val textColor = CourseColorUtils.getContrastTextColor(courseColor)
                
                courseTitle.setTextColor(textColor)
                
                // Update banner background color
                val banner = findViewById<android.widget.FrameLayout>(R.id.course_banner)
                banner.setBackgroundColor(courseColor)
                
                // Update course description (if you want to display it)
                // val courseDescription = findViewById<TextView>(R.id.course_description)
                // courseDescription.text = course.getString("description")
                
                // Update modules
                updateModules(course.getJSONArray("modules"))
                
                // Update assignments
                updateAssignments(course.getJSONArray("assignments"))
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun updateModules(modules: JSONArray) {
        val modulesContainer = findViewById<LinearLayout>(R.id.modules_container)
        modulesContainer.removeAllViews() // Clear existing content
        
        for (i in 0 until modules.length()) {
            val module = modules.getJSONObject(i)
            
            // Create module view dynamically
            val moduleView = createModuleView(module)
            
            // Add spacing between modules
            if (i > 0) {
                val spacing = android.view.View(this)
                spacing.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    resources.getDimensionPixelSize(R.dimen.module_spacing)
                )
                modulesContainer.addView(spacing)
            }
            
            modulesContainer.addView(moduleView)
        }
    }
    
    private fun updateAssignments(assignments: JSONArray) {
        val assignmentsContainer = findViewById<LinearLayout>(R.id.assignments_container)
        assignmentsContainer.removeAllViews() // Clear existing content
        
        for (i in 0 until assignments.length()) {
            val assignment = assignments.getJSONObject(i)
            
            // Create assignment view dynamically
            val assignmentView = createAssignmentView(assignment, i)
            
            // Add spacing between assignments
            if (i > 0) {
                val spacing = android.view.View(this)
                spacing.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    resources.getDimensionPixelSize(R.dimen.assignment_spacing)
                )
                assignmentsContainer.addView(spacing)
            }
            
            assignmentsContainer.addView(assignmentView)
        }
    }
    
    private fun createModuleView(module: JSONObject): LinearLayout {
        val inflater = LayoutInflater.from(this)
        val moduleView = inflater.inflate(R.layout.item_course_module, null) as LinearLayout
        
        // Update module title
        val titleText = moduleView.findViewById<TextView>(R.id.module_title)
        titleText.text = module.getString("title")
        
        // Update module duration
        val durationText = moduleView.findViewById<TextView>(R.id.module_duration)
        durationText.text = module.getString("duration")
        
        // Update completion status
        val completedIcon = moduleView.findViewById<ImageView>(R.id.completion_icon)
        if (module.getBoolean("completed")) {
            completedIcon.setImageResource(R.drawable.ic_check_circle)
            completedIcon.setColorFilter(getColor(android.R.color.holo_green_dark))
        } else {
            completedIcon.setImageResource(R.drawable.ic_play_circle)
            completedIcon.setColorFilter(getColor(android.R.color.holo_blue_dark))
        }
        
        // Add click listener to navigate to module content
        moduleView.setOnClickListener {
            // Navigate to Firebase-based module details instead of static content
            val intent = Intent(this, ModuleDetailsActivity::class.java)
            intent.putExtra("course_name", courseName)  // Changed from courseName
            intent.putExtra("course_id", courseId)      // Changed from courseId
            intent.putExtra("teacher_id", teacherId)    // Changed from teacherId
            intent.putExtra("module_id", module.getString("id"))  // Changed from moduleId
            startActivity(intent)
        }
        
        return moduleView
    }
    
    private fun createFirebaseModuleView(doc: com.google.firebase.firestore.DocumentSnapshot): LinearLayout {
        val inflater = LayoutInflater.from(this)
        val moduleView = inflater.inflate(R.layout.item_course_module, null) as LinearLayout
        
        val title = doc.getString("title") ?: "Untitled Module"
        val description = doc.getString("description") ?: "No description available"
        val moduleNumber = doc.getLong("moduleNumber") ?: 0L
        
        // Update module title with module number
        val titleText = moduleView.findViewById<TextView>(R.id.module_title)
        val displayTitle = if (moduleNumber > 0) "Module $moduleNumber: $title" else title
        titleText.text = displayTitle
        
        // Update module duration (we don't have duration in Firebase, so show description)
        val durationText = moduleView.findViewById<TextView>(R.id.module_duration)
        durationText.text = if (description.length > 50) {
            "${description.substring(0, 50)}..."
        } else {
            description
        }
        
        // Update completion status (default to not completed for students)
        val completedIcon = moduleView.findViewById<ImageView>(R.id.completion_icon)
        completedIcon.setImageResource(R.drawable.ic_play_circle)
        completedIcon.setColorFilter(getColor(android.R.color.holo_blue_dark))
        
        // Add click listener to navigate to Firebase-based module details
        moduleView.setOnClickListener {
            val intent = Intent(this, ModuleDetailsActivity::class.java)
            intent.putExtra("course_name", courseName)  // Changed from courseName
            intent.putExtra("course_id", courseId)      // Changed from courseId
            intent.putExtra("teacher_id", teacherId)    // Changed from teacherId
            intent.putExtra("module_id", doc.id)        // Changed from moduleId
            startActivity(intent)
        }
        
        return moduleView
    }
    
    private fun createFirebaseAssignmentView(doc: com.google.firebase.firestore.DocumentSnapshot, assignmentIndex: Int): LinearLayout {
        val inflater = LayoutInflater.from(this)
        val assignmentView = inflater.inflate(R.layout.item_assignment, null) as LinearLayout
        
        val title = doc.getString("title") ?: "Untitled Assignment"
        val description = doc.getString("description") ?: "No description available"
        val dueDate = doc.getTimestamp("dueDate")
        
        // Update assignment title
        val titleText = assignmentView.findViewById<TextView>(R.id.assignment_title)
        titleText.text = title
        
        // Update due date (will be updated with submission time if submitted)
        val dueDateText = assignmentView.findViewById<TextView>(R.id.assignment_due_date)
        if (dueDate != null) {
            val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            val dateStr = dateFormat.format(dueDate.toDate())
            val timeStr = timeFormat.format(dueDate.toDate())
            dueDateText.text = "Due: $dateStr at $timeStr"
        } else {
            dueDateText.text = "Due: Not specified"
        }
        
        // Update status (check if student has submitted)
        val statusText = assignmentView.findViewById<TextView>(R.id.assignment_status)
        val session = SessionManager(this)
        val studentId = session.getUserId() ?: ""
        
        // Check if assignment is overdue
        val isOverdue = dueDate?.let { 
            it.toDate().before(java.util.Date()) 
        } ?: false
        
        // Check if student has submitted this assignment
        db.collection("assignmentSubmissions")
            .whereEqualTo("studentId", studentId)
            .whereEqualTo("teacherId", teacherId)
            .whereEqualTo("courseId", courseId)
            .whereEqualTo("assignmentIndex", assignmentIndex)
            .whereEqualTo("assignmentTitle", title)
            .get()
            .addOnSuccessListener { submissionSnap ->
                if (!submissionSnap.isEmpty) {
                    // Assignment has been submitted
                    val submission = submissionSnap.documents[0]
                    val submissionStatus = submission.getString("status") ?: "submitted"
                    val isLate = submission.getBoolean("isLate") ?: false
                    val submittedAt = submission.getTimestamp("submittedAt")
                    
                    // Assignment has been submitted - show green badge with submission date/time
                    if (submittedAt != null) {
                        val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        val timeFormat = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
                        val dateStr = dateFormat.format(submittedAt.toDate())
                        val timeStr = timeFormat.format(submittedAt.toDate())
                        statusText.text = "SUBMITTED - $dateStr at $timeStr"
                    } else {
                        statusText.text = "SUBMITTED"
                    }
                    statusText.setTextColor(getColor(android.R.color.white))
                    statusText.setBackgroundResource(R.drawable.submitted_badge)
                } else {
                    // Assignment not submitted - show red badge
                    statusText.text = "NOT SUBMITTED"
                    statusText.setTextColor(getColor(android.R.color.white))
                    statusText.setBackgroundResource(R.drawable.overdue_badge)
                }
            }
            .addOnFailureListener {
                // On failure, show default status based on due date
                if (isOverdue) {
                    statusText.text = "Overdue"
                    statusText.setTextColor(getColor(android.R.color.holo_red_dark))
                    statusText.setBackgroundResource(R.drawable.overdue_badge)
                } else {
                    statusText.text = "Pending"
                    statusText.setTextColor(getColor(android.R.color.holo_orange_dark))
                    statusText.setBackgroundResource(R.drawable.pending_badge)
                }
            }
        
        // Add click listener to navigate to assignment submission
        assignmentView.setOnClickListener {
            // Check if student has already submitted this assignment
            db.collection("assignmentSubmissions")
                .whereEqualTo("studentId", studentId)
                .whereEqualTo("teacherId", teacherId)
                .whereEqualTo("courseId", courseId)
                .whereEqualTo("assignmentIndex", assignmentIndex)
                .whereEqualTo("assignmentTitle", title)
                .get()
                .addOnSuccessListener { submissionSnap ->
                    val intent = Intent(this, AssignmentSubmissionActivity::class.java)
                    intent.putExtra("assignment_title", title)
                    intent.putExtra("assignment_due_date", dueDateText.text.toString())
                    intent.putExtra("course_name", courseName)
                    intent.putExtra("assignment_index", assignmentIndex)
                    intent.putExtra("student_id", studentId)
                    intent.putExtra("student_name", session.getUserName() ?: "")
                    intent.putExtra("teacher_id", teacherId)
                    intent.putExtra("course_id", courseId)
                    
                    if (!submissionSnap.isEmpty) {
                        // Assignment already submitted - pass edit mode flag
                        intent.putExtra("is_edit_mode", true)
                        intent.putExtra("submission_id", submissionSnap.documents[0].id)
                    } else {
                        // New submission
                        intent.putExtra("is_edit_mode", false)
                    }
                    
                    startActivity(intent)
                }
                .addOnFailureListener {
                    // On failure, assume new submission
                    val intent = Intent(this, AssignmentSubmissionActivity::class.java)
                    intent.putExtra("assignment_title", title)
                    intent.putExtra("assignment_due_date", dueDateText.text.toString())
                    intent.putExtra("course_name", courseName)
                    intent.putExtra("assignment_index", assignmentIndex)
                    intent.putExtra("student_id", studentId)
                    intent.putExtra("student_name", session.getUserName() ?: "")
                    intent.putExtra("teacher_id", teacherId)
                    intent.putExtra("course_id", courseId)
                    intent.putExtra("is_edit_mode", false)
                    startActivity(intent)
                }
        }
        
        return assignmentView
    }
    
    private fun showEmptyModules() {
        val modulesContainer = findViewById<LinearLayout>(R.id.modules_container)
        val emptyText = TextView(this).apply {
            text = "No modules available yet"
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            setPadding(32, 32, 32, 32)
            gravity = android.view.Gravity.CENTER
        }
        modulesContainer.addView(emptyText)
    }
    
    private fun showEmptyAssignments() {
        val assignmentsContainer = findViewById<LinearLayout>(R.id.assignments_container)
        val emptyText = TextView(this).apply {
            text = "No assignments available yet"
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.darker_gray, null))
            setPadding(32, 32, 32, 32)
            gravity = android.view.Gravity.CENTER
        }
        assignmentsContainer.addView(emptyText)
    }
    
    private fun createAssignmentView(assignment: JSONObject, assignmentIndex: Int): LinearLayout {
        val inflater = LayoutInflater.from(this)
        val assignmentView = inflater.inflate(R.layout.item_assignment, null) as LinearLayout
        
        // Update assignment title
        val titleText = assignmentView.findViewById<TextView>(R.id.assignment_title)
        titleText.text = assignment.getString("title")
        
        // Update due date
        val dueDateText = assignmentView.findViewById<TextView>(R.id.assignment_due_date)
        dueDateText.text = "Due: ${assignment.getString("dueDate")}"
        
        // Update status
        val statusText = assignmentView.findViewById<TextView>(R.id.assignment_status)
        val status = assignment.getString("status")
        statusText.text = status
        
        // Update status color
        when (status) {
            "Completed" -> {
                statusText.setTextColor(getColor(android.R.color.holo_green_dark))
                statusText.setBackgroundResource(R.drawable.completed_badge)
            }
            "Pending" -> {
                statusText.setTextColor(getColor(android.R.color.holo_orange_dark))
                statusText.setBackgroundResource(R.drawable.pending_badge)
            }
        }
        
        // Add click listener to navigate to assignment submission
        assignmentView.setOnClickListener {
            val intent = Intent(this, AssignmentSubmissionActivity::class.java)
            intent.putExtra("assignment_title", assignment.getString("title"))
            intent.putExtra("assignment_due_date", assignment.getString("dueDate"))
            intent.putExtra("course_name", courseName)
            intent.putExtra("assignment_index", assignmentIndex)
            
            // Get student information from session
            val session = SessionManager(this)
            intent.putExtra("student_id", session.getUserId() ?: "")
            intent.putExtra("student_name", session.getUserName() ?: "")
            
            startActivity(intent)
        }
        
        return assignmentView
    }
    
    // Bottom navigation removed from this page
}
