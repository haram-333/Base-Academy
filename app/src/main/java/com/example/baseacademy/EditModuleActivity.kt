package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import org.json.JSONArray
import java.io.InputStream
import java.nio.charset.Charset

class EditModuleActivity : AppCompatActivity() {
    
    private lateinit var moduleTitle: TextView
    private lateinit var moduleNumber: TextView
    private lateinit var inputModuleTitle: EditText
    private lateinit var inputModuleDescription: EditText
    private lateinit var materialsContainer: LinearLayout
    private lateinit var btnSaveChanges: Button
    private lateinit var btnAddMaterial: Button
    
    private lateinit var courseName: String
    private var moduleIndex: Int = -1
    private var courseData: JSONObject? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_module)
        
        courseName = intent.getStringExtra("course_name") ?: ""
        moduleIndex = intent.getIntExtra("module_index", -1)
        
        if (courseName.isEmpty() || moduleIndex == -1) {
            Toast.makeText(this, "Module details not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        loadCourseData()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun initializeViews() {
        moduleTitle = findViewById(R.id.module_title)
        moduleNumber = findViewById(R.id.module_number)
        inputModuleTitle = findViewById(R.id.input_module_title)
        inputModuleDescription = findViewById(R.id.input_module_description)
        materialsContainer = findViewById(R.id.materials_container)
        btnSaveChanges = findViewById(R.id.btn_save_changes)
        btnAddMaterial = findViewById(R.id.btn_add_material)
    }
    
    private fun loadCourseData() {
        try {
            val inputStream: InputStream = assets.open("course_data.json")
            val size: Int = inputStream.available()
            val buffer = ByteArray(size)
            inputStream.read(buffer)
            inputStream.close()
            val jsonString = String(buffer, Charset.defaultCharset())
            courseData = JSONObject(jsonString)
            updateModuleDetails()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading course data", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun updateModuleDetails() {
        try {
            val courses = courseData?.getJSONArray("courses")
            if (courses != null) {
                for (i in 0 until courses.length()) {
                    val course = courses.getJSONObject(i)
                    if (course.getString("name") == courseName) {
                        val modules = course.getJSONArray("modules")
                        if (moduleIndex < modules.length()) {
                            val module = modules.getJSONObject(moduleIndex)
                            
                            // Update display titles
                            moduleTitle.text = module.getString("title")
                            moduleNumber.text = "Module ${moduleIndex + 1}"
                            
                            // Update input fields
                            inputModuleTitle.setText(module.getString("title"))
                            inputModuleDescription.setText(module.getString("description"))
                            
                            // Load materials
                            loadMaterials(module.optJSONArray("materials"))
                        }
                        break
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading module details", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun loadMaterials(materials: JSONArray?) {
        materialsContainer.removeAllViews()
        
        if (materials != null) {
            for (i in 0 until materials.length()) {
                val material = materials.getJSONObject(i)
                val materialView = createMaterialView(material, i)
                materialsContainer.addView(materialView)
            }
        }
    }
    
    private fun createMaterialView(material: JSONObject, index: Int): LinearLayout {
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
        
        val fileIcon = ImageView(this).apply {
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
        
        // Delete button
        val deleteButton = ImageButton(this).apply {
            layoutParams = LinearLayout.LayoutParams(80, 80)
            background = resources.getDrawable(android.R.drawable.btn_default, theme)
            setImageResource(R.drawable.ic_close)
            setColorFilter(resources.getColor(android.R.color.darker_gray, theme))
            setOnClickListener {
                removeMaterial(index, materialView)
            }
        }
        
        materialView.addView(iconContainer)
        materialView.addView(fileInfoLayout)
        materialView.addView(deleteButton)
        
        return materialView
    }
    
    private fun removeMaterial(index: Int, materialView: LinearLayout) {
        // Remove from UI
        materialsContainer.removeView(materialView)
        
        // TODO: Remove from JSON data
        Toast.makeText(this, "Material removed", Toast.LENGTH_SHORT).show()
    }
    
    private fun getFileTypeIcon(fileType: String): Int {
        return when {
            fileType.contains("PDF", true) -> R.drawable.ic_pdf
            fileType.contains("DOC", true) -> R.drawable.ic_doc
            fileType.contains("TXT", true) -> R.drawable.ic_file
            fileType.contains("ZIP", true) || fileType.contains("RAR", true) -> R.drawable.ic_zip
            fileType.contains("MP4", true) || fileType.contains("AVI", true) -> R.drawable.ic_video
            fileType.contains("JPG", true) || fileType.contains("PNG", true) -> R.drawable.ic_image
            fileType.contains("PPT", true) -> R.drawable.ic_presentation
            fileType.contains("XLS", true) -> R.drawable.ic_spreadsheet
            else -> R.drawable.ic_file
        }
    }
    
    private fun setupClickListeners() {
        btnSaveChanges.setOnClickListener {
            saveChanges()
        }
        
        btnAddMaterial.setOnClickListener {
            val intent = Intent(this, AddMaterialActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun saveChanges() {
        val newTitle = inputModuleTitle.text.toString().trim()
        val newDescription = inputModuleDescription.text.toString().trim()
        
        if (newTitle.isEmpty()) {
            Toast.makeText(this, "Please enter module title", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (newDescription.isEmpty()) {
            Toast.makeText(this, "Please enter module description", Toast.LENGTH_SHORT).show()
            return
        }
        
        // TODO: Save changes to JSON/database
        Toast.makeText(this, "Module updated successfully!", Toast.LENGTH_LONG).show()
        
        // Update display
        moduleTitle.text = newTitle
        
        // Return to previous page
        finish()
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
