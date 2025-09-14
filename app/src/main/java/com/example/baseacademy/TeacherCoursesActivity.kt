package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.firebase.firestore.FirebaseFirestore

class TeacherCoursesActivity : AppCompatActivity() {
    
    private var courseName: String = ""
    private var courseCode: String = ""
    private var courseId: String = ""
    private var teacherId: String = ""
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private val db = FirebaseFirestore.getInstance()
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_courses)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get course name and code from intent
        courseName = intent.getStringExtra("course_name") ?: ""
        courseCode = intent.getStringExtra("course_description") ?: ""
        
        loadCourseData()
        
        // Initialize swipe refresh
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        swipeRefreshLayout.setOnRefreshListener {
            loadCourseData()
        }
        
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun loadCourseData() {
        val session = SessionManager(this)
        teacherId = session.getUserId() ?: ""
        
        if (teacherId.isBlank() || courseName.isBlank()) {
            showEmptyState()
            return
        }
        
        // Load course data from Firebase
        db.collection("teachers").document(teacherId)
            .collection("courses")
            .whereEqualTo("title", courseName)
            .get()
            .addOnSuccessListener { snap ->
                if (snap.isEmpty) {
                    showEmptyState()
                } else {
                    val courseDoc = snap.documents.first()
                    courseId = courseDoc.id
                    updateCourseContent(courseDoc)
                    loadEnrolledStudentsCount()
                }
            }
            .addOnFailureListener {
                showEmptyState()
            }
    }
    
    private fun updateCourseContent(courseDoc: com.google.firebase.firestore.DocumentSnapshot) {
        try {
            val courseTitle = courseDoc.getString("title") ?: courseName
            val courseCode = courseDoc.getString("code") ?: ""
            
                // Update course banner title
                val courseBannerTitle = findViewById<TextView>(R.id.course_banner_title)
            courseBannerTitle?.text = courseTitle
                
                // Update header title
                val headerTitle = findViewById<TextView>(R.id.headerTitle)
            headerTitle?.text = "$courseTitle Management"
            
            // Load modules and assignments from Firebase
            loadModules()
            loadAssignments()
            
        } catch (e: Exception) {
            e.printStackTrace()
            showEmptyState()
        }
    }
    
    private fun showEmptyState() {
        // Show empty state for the entire course
        val courseBannerTitle = findViewById<TextView>(R.id.course_banner_title)
        courseBannerTitle?.text = courseName
        
        val headerTitle = findViewById<TextView>(R.id.headerTitle)
        headerTitle?.text = "$courseName Management"
        
        loadModules()
        loadAssignments()
    }
    
    private fun loadModules() {
        if (courseId.isBlank() || teacherId.isBlank()) {
            showEmptyModules()
            return
        }
        
            val moduleContainer = findViewById<LinearLayout>(R.id.modules_container)
            moduleContainer?.removeAllViews()
            
        // Show loading state
        val loadingView = LayoutInflater.from(this).inflate(R.layout.item_empty_state, null)
        val loadingText = loadingView.findViewById<TextView>(R.id.empty_text)
        loadingText?.text = "Loading modules..."
        moduleContainer?.addView(loadingView)
        
        // Load modules from Firebase - only show published modules
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .whereEqualTo("status", "published")
            .get()
            .addOnSuccessListener { snapshot ->
                moduleContainer?.removeAllViews()
                
                if (snapshot.isEmpty) {
                    showEmptyModules()
                } else {
                    // Sort documents by moduleNumber in ascending order
                    val sortedDocs = snapshot.documents.sortedBy { doc ->
                        doc.getLong("moduleNumber") ?: 0L
                    }
                    
                    sortedDocs.forEach { moduleDoc ->
                        val moduleView = ModuleAssignmentViewUtils.createModuleView(
                            this,
                            moduleDoc,
                            onModuleClick = { moduleId ->
                                // Navigate to module details
                                val intent = Intent(this, ModuleDetailsActivity::class.java)
                                intent.putExtra("module_id", moduleId)
                                intent.putExtra("course_name", courseName)
                                intent.putExtra("course_id", courseId)
                                intent.putExtra("teacher_id", teacherId)
                                startActivity(intent)
                            }
                        )
                        moduleContainer?.addView(moduleView)
                    }
                }
                
                // Stop swipe refresh
                swipeRefreshLayout.isRefreshing = false
            }
            .addOnFailureListener { e ->
                moduleContainer?.removeAllViews()
                showEmptyModules()
                android.widget.Toast.makeText(this, "Failed to load modules: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                
                // Stop swipe refresh
                swipeRefreshLayout.isRefreshing = false
            }
    }
    
    private fun loadAssignments() {
        if (courseId.isBlank() || teacherId.isBlank()) {
            showEmptyAssignments()
            return
        }
        
            val assignmentContainer = findViewById<LinearLayout>(R.id.assignments_container)
            assignmentContainer?.removeAllViews()
            
        // Show loading state
        val loadingView = LayoutInflater.from(this).inflate(R.layout.item_empty_state, null)
        val loadingText = loadingView.findViewById<TextView>(R.id.empty_text)
        loadingText?.text = "Loading assignments..."
        assignmentContainer?.addView(loadingView)
        
        // Load assignments from Firebase
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("assignments")
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { snapshot ->
                assignmentContainer?.removeAllViews()
                
                if (snapshot.isEmpty) {
                    showEmptyAssignments()
                } else {
                    snapshot.documents.forEach { assignmentDoc ->
                        val assignmentView = ModuleAssignmentViewUtils.createAssignmentView(
                            this,
                            assignmentDoc,
                            onAssignmentClick = { assignmentId ->
                                // Open assignment details page
                                val intent = Intent(this, AssignmentDetailsActivity::class.java)
                                intent.putExtra("course_name", courseName)
                                intent.putExtra("assignment_document_id", assignmentId)
                                intent.putExtra("teacher_id", teacherId)
                                intent.putExtra("course_id", courseId)
                                startActivity(intent)
                            }
                        )
                        assignmentContainer?.addView(assignmentView)
                    }
                }
                
                // Stop swipe refresh
                swipeRefreshLayout.isRefreshing = false
            }
            .addOnFailureListener { e ->
                assignmentContainer?.removeAllViews()
                showEmptyAssignments()
                android.widget.Toast.makeText(this, "Failed to load assignments: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                
                // Stop swipe refresh
                swipeRefreshLayout.isRefreshing = false
            }
    }
    
    private fun showEmptyModules() {
        val moduleContainer = findViewById<LinearLayout>(R.id.modules_container)
        moduleContainer?.removeAllViews()
        
        // Add empty state for modules
        val emptyView = LayoutInflater.from(this).inflate(R.layout.item_empty_state, null)
        val emptyText = emptyView.findViewById<TextView>(R.id.empty_text)
        emptyText?.text = "No modules available yet"
        moduleContainer?.addView(emptyView)
    }
    
    private fun showEmptyAssignments() {
        val assignmentContainer = findViewById<LinearLayout>(R.id.assignments_container)
        assignmentContainer?.removeAllViews()
        
        // Add empty state for assignments
        val emptyView = LayoutInflater.from(this).inflate(R.layout.item_empty_state, null)
        val emptyText = emptyView.findViewById<TextView>(R.id.empty_text)
        emptyText?.text = "No assignments available yet"
        assignmentContainer?.addView(emptyView)
    }
    
    private fun loadEnrolledStudentsCount() {
        if (courseId.isBlank() || teacherId.isBlank()) return
        
        val courseRef = db.collection("teachers").document(teacherId)
            .collection("courses").document(courseId)
        
        // Listen to enrolled students collection for real-time updates
        courseRef.collection("enrolledStudents")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    updateStudentsCount(0)
                    return@addSnapshotListener
                }
                
                val count = snapshot?.size() ?: 0
                updateStudentsCount(count)
            }
    }
    
    private fun updateStudentsCount(count: Int) {
        val studentsCountText = findViewById<TextView>(R.id.students_count_text)
        studentsCountText?.text = "$count Student${if (count != 1) "s" else ""} Enrolled"
    }
    
    private fun openEnrolledStudentsPage() {
        if (courseId.isBlank() || teacherId.isBlank()) {
            android.widget.Toast.makeText(this, "Course data not available", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        
        val intent = Intent(this, EnrolledStudentsActivity::class.java)
        intent.putExtra("courseId", courseId)
        intent.putExtra("teacherId", teacherId)
        intent.putExtra("courseName", courseName)
        intent.putExtra("courseCode", courseCode)
            startActivity(intent)
        }
        
    
    
    
    
    override fun onBackPressed() {
        // Navigate to TeacherDashboardActivity instead of going back through stack
        val intent = Intent(this, TeacherDashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(intent)
        finish()
    }
    
    private fun setupClickListeners() {
        // Set up course banner click listener
        val courseBanner = findViewById<FrameLayout>(R.id.course_banner)
        courseBanner?.setOnClickListener {
            val intent = Intent(this, CourseDetailsActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("course_description", "Course details for students")
            startActivity(intent)
        }
        
        // Set up enrolled students section click listener
        val studentsCountCard = findViewById<androidx.cardview.widget.CardView>(R.id.students_count_card)
        studentsCountCard?.setOnClickListener {
            openEnrolledStudentsPage()
        }
        
        // Set up View All button
        val viewStudentsButton = findViewById<Button>(R.id.view_students_button)
        viewStudentsButton?.setOnClickListener {
            openEnrolledStudentsPage()
        }
        
        // Module and assignment clicks are now handled in the dynamically created views
        
        // Set up Manage Modules button
        val manageModulesButton = findViewById<Button>(R.id.manage_modules_button)
        manageModulesButton?.setOnClickListener {
            val intent = Intent(this, ManageModulesActivity::class.java)
            intent.putExtra("courseId", courseId)
            intent.putExtra("teacherId", teacherId)
            intent.putExtra("courseName", courseName)
            startActivity(intent)
        }
        
        // Set up Manage Assignments button
        val manageAssignmentsButton = findViewById<Button>(R.id.manage_assignments_button)
        manageAssignmentsButton?.setOnClickListener {
            val intent = Intent(this, ManageAssignmentsActivity::class.java)
            intent.putExtra("courseId", courseId)
            intent.putExtra("teacherId", teacherId)
            intent.putExtra("courseName", courseName)
            startActivity(intent)
        }
        
        // Set up Add Module button
        val addModuleButton = findViewById<Button>(R.id.add_module_button)
        addModuleButton?.setOnClickListener {
            val intent = Intent(this, AddModuleActivity::class.java)
            intent.putExtra("courseId", courseId)
            intent.putExtra("teacherId", teacherId)
            intent.putExtra("courseName", courseName)
            startActivity(intent)
        }
        
        // Set up Create Assignment button
        val createAssignmentButton = findViewById<Button>(R.id.create_assignment_button)
        createAssignmentButton?.setOnClickListener {
            val intent = Intent(this, CreateAssignmentActivity::class.java)
            intent.putExtra("courseId", courseId)
            intent.putExtra("teacherId", teacherId)
            intent.putExtra("courseName", courseName)
            startActivity(intent)
        }
    }
    
    private fun setupBottomNavigation() {
        val bottomNav = findViewById<LinearLayout>(R.id.bottom_nav)
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Courses button - navigate back to all courses list
        val coursesBtn = bottomNav.getChildAt(1) as LinearLayout
        coursesBtn.setOnClickListener {
            val intent = Intent(this, TeacherAllCoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Discussions button
        val discussionsBtn = bottomNav.getChildAt(2) as LinearLayout
        discussionsBtn.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            startActivity(intent)
        }
        
        // Notifications button
        val notificationsBtn = bottomNav.getChildAt(3) as LinearLayout
        notificationsBtn.setOnClickListener {
            val intent = Intent(this, TeacherNotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        // Profile button
        val profileBtn = bottomNav.getChildAt(4) as LinearLayout
        profileBtn.setOnClickListener {
            val intent = Intent(this, TeacherProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
    }
    
    override fun onResume() {
        super.onResume()
        // Refresh course data when returning from manage modules or other activities
        loadCourseData()
    }
}

