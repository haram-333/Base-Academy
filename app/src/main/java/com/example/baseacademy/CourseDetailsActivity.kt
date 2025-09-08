package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class CourseDetailsActivity : AppCompatActivity() {
    
    private lateinit var courseData: JSONObject
    private var courseName: String = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_course_details)
        
        // Handle punch hole
        window.decorView.fitsSystemWindows = true
        
        // Load course data from JSON
        loadCourseData()
        
        // Get course name from intent
        courseName = intent.getStringExtra("course_name") ?: "Introduction to Programming"
        
        // Update course content dynamically
        updateCourseContent(courseName)
        
        // Set up bottom navigation
        setupBottomNavigation()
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
                // Update course title
                val courseTitle = findViewById<TextView>(R.id.course_title)
                courseTitle.text = course.getString("title")
                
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
            val assignmentView = createAssignmentView(assignment)
            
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
            val intent = Intent(this, ModuleContentActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("module_id", module.getString("id"))
            startActivity(intent)
        }
        
        return moduleView
    }
    
    private fun createAssignmentView(assignment: JSONObject): LinearLayout {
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
            startActivity(intent)
        }
        
        return assignmentView
    }
    
    private fun setupBottomNavigation() {
        // Find bottom navigation items and set click listeners
        val bottomNav = findViewById<LinearLayout>(R.id.bottom_nav)
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Courses button
        val coursesBtn = bottomNav.getChildAt(1) as LinearLayout
        coursesBtn.setOnClickListener {
            val intent = Intent(this, CoursesActivity::class.java)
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
            val intent = Intent(this, NotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        // Profile button
        val profileBtn = bottomNav.getChildAt(4) as LinearLayout
        profileBtn.setOnClickListener {
            val intent = Intent(this, StudentProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
    }
}
