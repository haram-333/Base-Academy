package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import org.json.JSONArray
import java.io.InputStream
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.*

class AssignmentDetailsActivity : AppCompatActivity() {
    
    private lateinit var assignmentTitle: TextView
    private lateinit var assignmentDueDate: TextView
    private lateinit var assignmentDescription: TextView
    private lateinit var attachmentsContainer: LinearLayout
    private lateinit var btnEditAssignment: ImageButton
    private lateinit var btnViewSubmissions: Button
    private lateinit var submittedCount: TextView
    private lateinit var notSubmittedCount: TextView
    
    private lateinit var courseName: String
    private var assignmentIndex: Int = -1
    private var courseData: JSONObject? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_assignment_details)
        
        courseName = intent.getStringExtra("course_name") ?: ""
        assignmentIndex = intent.getIntExtra("assignment_index", -1)
        
        if (courseName.isEmpty() || assignmentIndex == -1) {
            Toast.makeText(this, "Assignment details not found.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        initializeViews()
        loadCourseData()
        setupClickListeners()
        setupBottomNavigation()
    }
    
    private fun initializeViews() {
        assignmentTitle = findViewById(R.id.assignment_title)
        assignmentDueDate = findViewById(R.id.assignment_due_date)
        assignmentDescription = findViewById(R.id.assignment_description)
        attachmentsContainer = findViewById(R.id.attachments_container)
        btnEditAssignment = findViewById(R.id.btn_edit_assignment)
        btnViewSubmissions = findViewById(R.id.btn_view_submissions)
        submittedCount = findViewById(R.id.submitted_count)
        notSubmittedCount = findViewById(R.id.not_submitted_count)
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
            updateAssignmentDetails()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading course data", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun updateAssignmentDetails() {
        try {
            val courses = courseData?.getJSONArray("courses")
            if (courses != null) {
                for (i in 0 until courses.length()) {
                    val course = courses.getJSONObject(i)
                    if (course.getString("name") == courseName) {
                        val assignments = course.getJSONArray("assignments")
                        if (assignmentIndex < assignments.length()) {
                            val assignment = assignments.getJSONObject(assignmentIndex)
                            
                            // Update assignment details
                            assignmentTitle.text = assignment.getString("title")
                            assignmentDescription.text = assignment.getString("description")
                            
                            // Update due date
                            val dueDate = assignment.optString("dueDate", "")
                            val dueTime = assignment.optString("dueTime", "11:59 PM")
                            assignmentDueDate.text = "Due: $dueDate, $dueTime"
                            
                            // Load attachments
                            loadAttachments(assignment.optJSONArray("attachments"))
                            
                            // Update submission counts (simulated)
                            updateSubmissionCounts()
                        }
                        break
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error loading assignment details", Toast.LENGTH_SHORT).show()
        }
    }
    
    private fun loadAttachments(attachments: JSONArray?) {
        attachmentsContainer.removeAllViews()
        
        if (attachments != null) {
            for (i in 0 until attachments.length()) {
                val attachment = attachments.getJSONObject(i)
                val attachmentView = createAttachmentView(attachment, i)
                attachmentsContainer.addView(attachmentView)
            }
        }
    }
    
    private fun createAttachmentView(attachment: JSONObject, index: Int): LinearLayout {
        val attachmentView = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(48, 48, 48, 48)
            background = resources.getDrawable(R.drawable.bg_rounded_light, theme)
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 32
            }
        }
        
        // File name
        val fileNameText = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = attachment.getString("name")
            textSize = 16f
            setTextColor(resources.getColor(android.R.color.black, theme))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }
        
        attachmentView.addView(fileNameText)
        
        return attachmentView
    }
    
    
    private fun updateSubmissionCounts() {
        // Simulated submission counts - in real app, this would come from database
        val submitted = (20..30).random()
        val notSubmitted = (5..15).random()
        
        submittedCount.text = submitted.toString()
        notSubmittedCount.text = notSubmitted.toString()
    }
    
    private fun setupClickListeners() {
        btnEditAssignment.setOnClickListener {
            val intent = Intent(this, EditAssignmentActivity::class.java)
            intent.putExtra("course_name", courseName)
            intent.putExtra("assignment_index", assignmentIndex)
            startActivity(intent)
        }
        
        
        btnViewSubmissions.setOnClickListener {
            // TODO: Open submissions view
            Toast.makeText(this, "View Submissions - Feature coming soon!", Toast.LENGTH_SHORT).show()
        }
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
