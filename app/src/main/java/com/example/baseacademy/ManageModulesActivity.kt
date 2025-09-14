package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class ManageModulesActivity : AppCompatActivity() {
    
    private lateinit var btnBack: ImageButton
    private lateinit var headerTitle: TextView
    private lateinit var courseName: TextView
    private lateinit var modulesCount: TextView
    private lateinit var loadingContainer: LinearLayout
    private lateinit var emptyContainer: LinearLayout
    private lateinit var modulesListContainer: LinearLayout
    
    private val db = FirebaseFirestore.getInstance()
    private var courseId: String = ""
    private var teacherId: String = ""
    private var courseNameText: String = ""
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_manage_modules)
        
        // Fix punch hole issue
        window.decorView.fitsSystemWindows = true
        
        // Get course information from intent
        courseId = intent.getStringExtra("courseId") ?: ""
        teacherId = intent.getStringExtra("teacherId") ?: ""
        courseNameText = intent.getStringExtra("courseName") ?: ""
        
        if (courseId.isEmpty() || teacherId.isEmpty()) {
            Toast.makeText(this, "Course information not available", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        setupClickListeners()
        loadModules()
    }
    
    private fun initializeViews() {
        btnBack = findViewById(R.id.btnBack)
        headerTitle = findViewById(R.id.headerTitle)
        courseName = findViewById(R.id.courseName)
        modulesCount = findViewById(R.id.modulesCount)
        loadingContainer = findViewById(R.id.loading_container)
        emptyContainer = findViewById(R.id.empty_container)
        modulesListContainer = findViewById(R.id.modules_list_container)
        
        courseName.text = courseNameText
    }
    
    private fun setupClickListeners() {
        btnBack.setOnClickListener {
            finish()
        }
    }
    
    private fun loadModules() {
        showLoadingState()
        
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .whereEqualTo("status", "published")
            .get()
            .addOnSuccessListener { snapshot ->
                hideLoadingState()
                
                if (snapshot.isEmpty) {
                    showEmptyState()
                } else {
                    // Sort documents by createdAt in ascending order (oldest first)
                    val sortedDocs = snapshot.documents.sortedBy { doc ->
                        doc.getTimestamp("createdAt")?.toDate() ?: java.util.Date(0)
                    }
                    showModules(sortedDocs)
                }
            }
            .addOnFailureListener { e ->
                hideLoadingState()
                showEmptyState()
                Toast.makeText(this, "Failed to load modules: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    private fun showLoadingState() {
        loadingContainer.visibility = View.VISIBLE
        emptyContainer.visibility = View.GONE
        modulesListContainer.visibility = View.GONE
    }
    
    private fun hideLoadingState() {
        loadingContainer.visibility = View.GONE
    }
    
    private fun showEmptyState() {
        emptyContainer.visibility = View.VISIBLE
        modulesListContainer.visibility = View.GONE
        modulesCount.text = "0 modules"
    }
    
    private fun showModules(modules: List<com.google.firebase.firestore.DocumentSnapshot>) {
        emptyContainer.visibility = View.GONE
        modulesListContainer.visibility = View.VISIBLE
        modulesCount.text = "${modules.size} module${if (modules.size != 1) "s" else ""}"
        
        modulesListContainer.removeAllViews()
        
        modules.forEachIndexed { index, moduleDoc ->
            val moduleView = createModuleView(moduleDoc)
            modulesListContainer.addView(moduleView)
            
            // Add spacing between modules
            if (index < modules.size - 1) {
                val spacing = View(this)
                spacing.layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    resources.getDimensionPixelSize(R.dimen.module_spacing)
                )
                modulesListContainer.addView(spacing)
            }
        }
    }
    
    private fun createModuleView(moduleDoc: com.google.firebase.firestore.DocumentSnapshot): LinearLayout {
        val inflater = LayoutInflater.from(this)
        val moduleView = inflater.inflate(R.layout.item_manage_module, null) as LinearLayout
        
        val moduleId = moduleDoc.id
        val title = moduleDoc.getString("title") ?: "Untitled Module"
        val description = moduleDoc.getString("description") ?: "No description"
        val createdAt = moduleDoc.getTimestamp("createdAt")
        
        // Update module title
        val titleText = moduleView.findViewById<TextView>(R.id.module_title)
        titleText.text = title
        
        // Update module description
        val descriptionText = moduleView.findViewById<TextView>(R.id.module_description)
        descriptionText.text = description
        
        // Update creation date
        val dateText = moduleView.findViewById<TextView>(R.id.module_date)
        dateText.text = if (createdAt != null) {
            val date = createdAt.toDate()
            val formatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            "Created: ${formatter.format(date)}"
        } else {
            "Created: Unknown"
        }
        
        // Set up edit button
        val editButton = moduleView.findViewById<Button>(R.id.btn_edit_module)
        editButton.setOnClickListener {
            editModule(moduleId, title, description)
        }
        
        // Set up delete button
        val deleteButton = moduleView.findViewById<Button>(R.id.btn_delete_module)
        deleteButton.setOnClickListener {
            deleteModule(moduleId, title)
        }
        
        return moduleView
    }
    
    private fun editModule(moduleId: String, currentTitle: String, currentDescription: String) {
        val intent = Intent(this, EditModuleActivity::class.java)
        intent.putExtra("courseId", courseId)
        intent.putExtra("teacherId", teacherId)
        intent.putExtra("moduleId", moduleId)
        intent.putExtra("courseName", courseNameText)
        intent.putExtra("currentTitle", currentTitle)
        intent.putExtra("currentDescription", currentDescription)
        startActivity(intent)
    }
    
    private fun deleteModule(moduleId: String, moduleTitle: String) {
        AlertDialog.Builder(this)
            .setTitle("Delete Module")
            .setMessage("Are you sure you want to delete \"$moduleTitle\"? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                performDeleteModule(moduleId, moduleTitle)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun performDeleteModule(moduleId: String, moduleTitle: String) {
        // Show loading
        Toast.makeText(this, "Deleting module...", Toast.LENGTH_SHORT).show()
        
        db.collection("teachers")
            .document(teacherId)
            .collection("courses")
            .document(courseId)
            .collection("modules")
            .document(moduleId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Module \"$moduleTitle\" deleted successfully", Toast.LENGTH_SHORT).show()
                // Reload modules
                loadModules()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to delete module: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
    
    override fun onResume() {
        super.onResume()
        // Reload modules when returning from edit activity
        loadModules()
    }
}
