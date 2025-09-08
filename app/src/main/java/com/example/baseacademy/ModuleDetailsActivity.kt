package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject

class ModuleDetailsActivity : AppCompatActivity() {
    
    private lateinit var moduleTitle: TextView
    private lateinit var moduleNumber: TextView
    private lateinit var moduleDescription: TextView
    private lateinit var materialsContainer: LinearLayout
    private var moduleData: JSONObject? = null
    private var courseName: String = ""
    private var moduleIndex: Int = 0
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_module_details)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get module data from intent
        courseName = intent.getStringExtra("course_name") ?: ""
        moduleIndex = intent.getIntExtra("module_index", 0)
        
        initializeViews()
        setupClickListeners()
        loadModuleData()
    }
    
    private fun initializeViews() {
        moduleTitle = findViewById(R.id.module_title)
        moduleNumber = findViewById(R.id.module_number)
        moduleDescription = findViewById(R.id.module_description)
        materialsContainer = findViewById(R.id.materials_container)
    }
    
    private fun setupClickListeners() {
        val btnEditModule = findViewById<Button>(R.id.btn_edit_module)
        val btnAddMaterial = findViewById<Button>(R.id.btn_add_material)
        
        btnEditModule.setOnClickListener {
            val intent = Intent(this, EditModuleActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("module_index", moduleIndex)
            startActivity(intent)
        }
        
        btnAddMaterial.setOnClickListener {
            val intent = Intent(this, AddMaterialActivity::class.java)
            startActivity(intent)
        }
        
        setupBottomNavigation()
    }
    
    private fun setupBottomNavigation() {
        val navDashboard = findViewById<LinearLayout>(R.id.nav_dashboard)
        val navCourses = findViewById<LinearLayout>(R.id.nav_courses)
        val navDiscussions = findViewById<LinearLayout>(R.id.nav_discussions)
        val navNotifications = findViewById<LinearLayout>(R.id.nav_notifications)
        val navProfile = findViewById<LinearLayout>(R.id.nav_profile)
        
        navDashboard.setOnClickListener {
            val intent = Intent(this, TeacherDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        navCourses.setOnClickListener {
            val intent = Intent(this, TeacherAllCoursesActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        navDiscussions.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            startActivity(intent)
        }
        
        navNotifications.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
        
        navProfile.setOnClickListener {
            val intent = Intent(this, TeacherProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
    }
    
    private fun loadModuleData() {
        try {
            val jsonString = assets.open("course_data.json").bufferedReader().use { it.readText() }
            val courseData = JSONObject(jsonString)
            val courses = courseData.getJSONArray("courses")
            
            // Find the course
            for (i in 0 until courses.length()) {
                val course = courses.getJSONObject(i)
                if (course.getString("name") == courseName) {
                    val modules = course.getJSONArray("modules")
                    if (moduleIndex < modules.length()) {
                        moduleData = modules.getJSONObject(moduleIndex)
                        updateModuleContent()
                        break
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading module data", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun updateModuleContent() {
        if (moduleData == null) return
        
        try {
            // Update module title and number
            moduleTitle.text = moduleData!!.getString("title")
            moduleNumber.text = "Module ${moduleIndex + 1}"
            
            // Update description
            moduleDescription.text = moduleData!!.getString("description")
            
            // Load materials
            if (moduleData!!.has("materials")) {
                val materials = moduleData!!.getJSONArray("materials")
                loadMaterials(materials)
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    private fun loadMaterials(materials: org.json.JSONArray) {
        materialsContainer.removeAllViews()
        
        for (i in 0 until materials.length()) {
            val material = materials.getJSONObject(i)
            val materialView = createMaterialView(material)
            materialsContainer.addView(materialView)
        }
    }
    
    private fun createMaterialView(material: JSONObject): LinearLayout {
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
        }
        
        // File icon
        val iconContainer = LinearLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(192, 192)
            background = resources.getDrawable(R.drawable.bg_circle_green, theme)
            gravity = android.view.Gravity.CENTER
        }
        
        val fileIcon = android.widget.ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(120, 120)
            setImageResource(getFileTypeIcon(material.getString("type")))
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
        
        val fileNameText = TextView(this).apply {
            text = material.getString("name")
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        val fileTypeText = TextView(this).apply {
            text = material.getString("type")
            textSize = 12f
            setTextColor(resources.getColor(android.R.color.darker_gray, theme))
        }
        
        fileInfoLayout.addView(fileNameText)
        fileInfoLayout.addView(fileTypeText)
        
        materialView.addView(iconContainer)
        materialView.addView(fileInfoLayout)
        
        return materialView
    }
    
    private fun getFileTypeIcon(fileType: String): Int {
        return when {
            fileType.contains("PDF", true) -> R.drawable.ic_pdf
            fileType.contains("DOC", true) -> R.drawable.ic_doc
            fileType.contains("TXT", true) -> R.drawable.ic_file
            fileType.contains("IMAGE", true) || fileType.contains("JPG", true) || fileType.contains("PNG", true) -> R.drawable.ic_image
            fileType.contains("VIDEO", true) || fileType.contains("MP4", true) -> R.drawable.ic_video
            fileType.contains("AUDIO", true) || fileType.contains("MP3", true) -> R.drawable.ic_audio
            else -> R.drawable.ic_file
        }
    }
}
