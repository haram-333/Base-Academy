package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

class ModuleContentActivity : AppCompatActivity() {
    
    private lateinit var headerTitle: TextView
    private lateinit var headerSubtitle: TextView
    private lateinit var mainTitle: TextView
    private lateinit var contentContainer: LinearLayout
    private lateinit var keyTakeaways: TextView
    private lateinit var furtherReadingContent: TextView
    private lateinit var usefulLinksContent: TextView
    private lateinit var btnPrevious: Button
    private lateinit var btnMarkComplete: Button
    private lateinit var btnNext: Button
    
    private var courseName: String = ""
    private var moduleId: String = ""
    private var moduleData: JSONObject? = null
    private var currentModuleIndex: Int = 0
    private var totalModules: Int = 0
    private var modules: JSONArray? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_module_content)
        
        // Handle punch hole
        window.decorView.fitsSystemWindows = true
        
        // Get data from intent
        courseName = intent.getStringExtra("course_name") ?: ""
        moduleId = intent.getStringExtra("module_id") ?: ""
        
        initializeViews()
        loadModuleData()
        setupClickListeners()
    }
    
    private fun initializeViews() {
        headerTitle = findViewById(R.id.headerTitle)
        headerSubtitle = findViewById(R.id.headerSubtitle)
        mainTitle = findViewById(R.id.mainTitle)
        contentContainer = findViewById(R.id.contentContainer)
        keyTakeaways = findViewById(R.id.keyTakeaways)
        furtherReadingContent = findViewById(R.id.furtherReadingContent)
        usefulLinksContent = findViewById(R.id.usefulLinksContent)
        btnPrevious = findViewById(R.id.btnPrevious)
        btnMarkComplete = findViewById(R.id.btnMarkComplete)
        btnNext = findViewById(R.id.btnNext)
    }
    
    private fun loadModuleData() {
        try {
            val jsonString = assets.open("course_data.json").bufferedReader().use { it.readText() }
            val courseData = JSONObject(jsonString)
            
            // Find the course
            val courses = courseData.getJSONArray("courses")
            for (i in 0 until courses.length()) {
                val course = courses.getJSONObject(i)
                if (course.getString("name") == courseName) {
                    modules = course.getJSONArray("modules")
                    totalModules = modules!!.length()
                    
                    // Find the specific module and its index
                    for (j in 0 until modules!!.length()) {
                        val module = modules!!.getJSONObject(j)
                        if (module.getString("id") == moduleId) {
                            moduleData = module
                            currentModuleIndex = j
                            updateModuleContent()
                            break
                        }
                    }
                    break
                }
            }
        } catch (e: IOException) {
            e.printStackTrace()
            // Set default content if JSON loading fails
            setDefaultContent()
        }
    }
    
    private fun updateModuleContent() {
        moduleData?.let { module ->
            // Update header
            headerTitle.text = module.optString("title", "Module")
            headerSubtitle.text = courseName
            
            // Update main title
            mainTitle.text = module.optString("mainTitle", "Module Content")
            
            // Clear and populate content
            contentContainer.removeAllViews()
            
            // Add paragraphs
            val paragraphs = module.optJSONArray("paragraphs")
            if (paragraphs != null) {
                for (i in 0 until paragraphs.length()) {
                    val paragraph = paragraphs.getString(i)
                    addParagraph(paragraph)
                }
            }
            
            // Update key takeaways
            val takeaways = module.optJSONArray("keyTakeaways")
            if (takeaways != null) {
                val takeawaysText = StringBuilder()
                for (i in 0 until takeaways.length()) {
                    takeawaysText.append("• ${takeaways.getString(i)}\n")
                }
                keyTakeaways.text = takeawaysText.toString().trim()
            }
            
            // Update further reading
            val furtherReading = module.optString("furtherReading", "")
            if (furtherReading.isNotEmpty()) {
                furtherReadingContent.text = furtherReading
            } else {
                findViewById<LinearLayout>(R.id.furtherReadingCard).visibility = android.view.View.GONE
            }
            
            // Update useful links
            val usefulLinks = module.optString("usefulLinks", "")
            if (usefulLinks.isNotEmpty()) {
                usefulLinksContent.text = usefulLinks
            } else {
                findViewById<LinearLayout>(R.id.usefulLinksCard).visibility = android.view.View.GONE
            }
        }
    }
    
    private fun addParagraph(text: String) {
        val paragraphView = TextView(this)
        paragraphView.text = text
        paragraphView.textSize = 16f
        paragraphView.setTextColor(resources.getColor(android.R.color.black, null))
        paragraphView.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = resources.getDimensionPixelSize(R.dimen.paragraph_margin)
        }
        contentContainer.addView(paragraphView)
    }
    
    private fun setDefaultContent() {
        headerTitle.text = "Module 1: Introduction"
        headerSubtitle.text = courseName
        mainTitle.text = "Module Content"
        
        // Add default paragraph
        addParagraph("This module covers the fundamental concepts and provides hands-on learning opportunities.")
    }
    
    private fun setupClickListeners() {
        btnPrevious.setOnClickListener {
            if (currentModuleIndex > 0) {
                // Navigate to previous module
                navigateToModule(currentModuleIndex - 1)
            } else {
                // Show animation for no previous module
                showNoPreviousModuleAnimation()
            }
        }
        
        btnMarkComplete.setOnClickListener {
            // Mark module as complete
            btnMarkComplete.text = "Completed"
            btnMarkComplete.isEnabled = false
            btnMarkComplete.backgroundTintList = resources.getColorStateList(android.R.color.darker_gray, null)
        }
        
        btnNext.setOnClickListener {
            if (currentModuleIndex < totalModules - 1) {
                // Navigate to next module
                navigateToModule(currentModuleIndex + 1)
            } else {
                // Show popup for no next module
                showNoNextModulePopup()
            }
        }
    }
    
    private fun navigateToModule(moduleIndex: Int) {
        modules?.let { modulesArray ->
            if (moduleIndex >= 0 && moduleIndex < modulesArray.length()) {
                val module = modulesArray.getJSONObject(moduleIndex)
                moduleData = module
                currentModuleIndex = moduleIndex
                updateModuleContent()
            }
        }
    }
    
    private fun showNoPreviousModuleAnimation() {
        // Shake animation for previous button
        btnPrevious.animate()
            .translationX(-20f)
            .setDuration(100)
            .withEndAction {
                btnPrevious.animate()
                    .translationX(20f)
                    .setDuration(100)
                    .withEndAction {
                        btnPrevious.animate()
                            .translationX(0f)
                            .setDuration(100)
                            .start()
                    }
                    .start()
            }
            .start()
    }
    
    private fun showNoNextModulePopup() {
        showToast("No more modules to continue!")
    }
    
    private fun showToast(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }
}
