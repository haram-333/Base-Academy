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
import org.json.JSONObject

class TeacherCoursesActivity : AppCompatActivity() {
    
    private var courseName: String = ""
    private var courseData: JSONObject? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_courses)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get course name from intent
        courseName = intent.getStringExtra("course_name") ?: "Introduction to Programming"
        
        loadCourseData()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun loadCourseData() {
        try {
            val inputStream = assets.open("course_data.json")
            val json = inputStream.bufferedReader().use { it.readText() }
            courseData = JSONObject(json)
            updateCourseContent()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun updateCourseContent() {
        if (courseData == null) return
        
        try {
            val courses = courseData!!.getJSONArray("courses")
            var course: JSONObject? = null
            
            for (i in 0 until courses.length()) {
                val courseObj = courses.getJSONObject(i)
                if (courseObj.getString("name") == courseName) {
                    course = courseObj
                    break
                }
            }
            
            if (course != null) {
                // Update course banner title
                val courseBannerTitle = findViewById<TextView>(R.id.course_banner_title)
                courseBannerTitle?.text = course.getString("title")
                
                // Update header title
                val headerTitle = findViewById<TextView>(R.id.headerTitle)
                headerTitle?.text = "${course.getString("title")} Management"
                
                // Load dynamic modules and assignments
                loadModules(course.getJSONArray("modules"))
                loadAssignments(course.getJSONArray("assignments"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun loadModules(modules: org.json.JSONArray) {
        try {
            // Clear existing static module and replace with dynamic ones
            val moduleContainer = findViewById<LinearLayout>(R.id.modules_container)
            moduleContainer?.removeAllViews()
            
            for (i in 0 until modules.length()) {
                val module = modules.getJSONObject(i)
                val moduleView = createModuleView(module, i)
                moduleContainer?.addView(moduleView)
                
                // Add spacing between modules (except for the last one)
                if (i < modules.length() - 1) {
                    val spacing = View(this)
                    spacing.layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        16
                    )
                    moduleContainer?.addView(spacing)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun loadAssignments(assignments: org.json.JSONArray) {
        try {
            // Clear existing static assignment and replace with dynamic ones
            val assignmentContainer = findViewById<LinearLayout>(R.id.assignments_container)
            assignmentContainer?.removeAllViews()
            
            for (i in 0 until assignments.length()) {
                val assignment = assignments.getJSONObject(i)
                val assignmentView = createAssignmentView(assignment, i)
                assignmentContainer?.addView(assignmentView)
                
                // Add spacing between assignments (except for the last one)
                if (i < assignments.length() - 1) {
                    val spacing = View(this)
                    spacing.layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        16
                    )
                    assignmentContainer?.addView(spacing)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun createModuleView(module: JSONObject, index: Int): LinearLayout {
        val inflater = LayoutInflater.from(this)
        val moduleView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            background = resources.getDrawable(R.drawable.module_card_bg, theme)
            setPadding(32, 32, 32, 32)
        }
        
        // Module icon
        val iconView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(128, 128)
            setImageResource(R.drawable.ic_folder)
            background = resources.getDrawable(R.drawable.circle_bg, theme)
            setPadding(24, 24, 24, 24)
        }
        
        // Module content
        val contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            val params = layoutParams as LinearLayout.LayoutParams
            params.marginStart = 24
        }
        
        val titleView = TextView(this).apply {
            text = module.getString("title")
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val durationView = TextView(this).apply {
            text = module.getString("duration")
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = 8
            layoutParams = params
        }
        
        contentLayout.addView(titleView)
        contentLayout.addView(durationView)
        
        // Chevron icon
        val chevronView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(64, 64)
            setImageResource(R.drawable.ic_chevron_right)
            setColorFilter(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        moduleView.addView(iconView)
        moduleView.addView(contentLayout)
        moduleView.addView(chevronView)
        
        // Set click listener
        moduleView.setOnClickListener {
            val intent = Intent(this, ModuleDetailsActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("module_index", index)
            startActivity(intent)
        }
        
        return moduleView
    }
    
    private fun createAssignmentView(assignment: JSONObject, index: Int): LinearLayout {
        val assignmentView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            background = resources.getDrawable(R.drawable.module_card_bg, theme)
            setPadding(32, 32, 32, 32)
        }
        
        // Assignment icon
        val iconView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(128, 128)
            setImageResource(R.drawable.ic_file)
            background = resources.getDrawable(R.drawable.circle_bg, theme)
            setPadding(24, 24, 24, 24)
        }
        
        // Assignment content
        val contentLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            val params = layoutParams as LinearLayout.LayoutParams
            params.marginStart = 24
        }
        
        val titleView = TextView(this).apply {
            text = assignment.getString("title")
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val dueDateView = TextView(this).apply {
            text = "Due: ${assignment.getString("dueDate")}"
            textSize = 14f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.topMargin = 8
            layoutParams = params
        }
        
        contentLayout.addView(titleView)
        contentLayout.addView(dueDateView)
        
        // Chevron icon
        val chevronView = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(64, 64)
            setImageResource(R.drawable.ic_chevron_right)
            setColorFilter(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        assignmentView.addView(iconView)
        assignmentView.addView(contentLayout)
        assignmentView.addView(chevronView)
        
        // Set click listener
        assignmentView.setOnClickListener {
            val intent = Intent(this, AssignmentDetailsActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("assignment_index", index)
            startActivity(intent)
        }
        
        return assignmentView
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
        
        // Module and assignment clicks are now handled in the dynamically created views
        
        // Set up Add Module button
        val addModuleButton = findViewById<Button>(R.id.add_module_button)
        addModuleButton?.setOnClickListener {
            val intent = Intent(this, AddModuleActivity::class.java)
            intent.putExtra("course_name", courseName)
            startActivity(intent)
        }
        
        // Set up Create Assignment button
        val createAssignmentButton = findViewById<Button>(R.id.create_assignment_button)
        createAssignmentButton?.setOnClickListener {
            val intent = Intent(this, CreateAssignmentActivity::class.java)
            intent.putExtra("course_name", courseName)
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
            val intent = Intent(this, NotificationsActivity::class.java)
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
}
