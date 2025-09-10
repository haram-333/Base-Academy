package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class StudentManagementActivity : AppCompatActivity() {
    
    private val db = FirebaseFirestore.getInstance()
    private var studentsListener: ListenerRegistration? = null
    private lateinit var studentsContainer: LinearLayout
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_management)
        
        studentsContainer = findViewById(R.id.students_container)
        
        // Set up add student button
        setupAddStudentButton()
        
        // Load students from Firebase
        loadStudents()
        
        // Set up bottom navigation click listeners
        setupBottomNavigation()
    }
    
    private fun loadStudents() {
        studentsListener = db.collection("students")
            .orderBy("studentId", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    showMessage("Error loading students: ${e.message}")
                    return@addSnapshotListener
                }
                
                studentsContainer.removeAllViews()
                
                if (snapshot != null && !snapshot.isEmpty) {
                    for (doc in snapshot.documents) {
                        val data = doc.data ?: continue
                        createStudentItem(
                            studentId = data["studentId"] as? String ?: "",
                            name = data["name"] as? String ?: "",
                            email = data["personalEmail"] as? String ?: "",
                            systemEmail = data["systemEmail"] as? String ?: "",
                            gender = data["gender"] as? String ?: "Male",
                            status = data["status"] as? String ?: "active"
                        )
                    }
                } else {
                    showNoStudentsMessage()
                }
            }
    }
    
    private fun createStudentItem(studentId: String, name: String, email: String, systemEmail: String, gender: String, status: String) {
        val inflater = LayoutInflater.from(this)
        val studentItem = inflater.inflate(R.layout.item_student, studentsContainer, false)
        
        // Set student data
        studentItem.findViewById<TextView>(R.id.student_name).text = name
        studentItem.findViewById<TextView>(R.id.student_email).text = email
        studentItem.findViewById<TextView>(R.id.student_id).text = studentId
        
        // Set avatar color based on gender
        val avatar = studentItem.findViewById<View>(R.id.student_avatar)
        avatar.setBackgroundResource(
            if (gender.equals("Female", true)) R.drawable.avatar_pink else R.drawable.avatar_blue
        )
        
        // Set click listener to open edit activity
        studentItem.setOnClickListener {
            val intent = Intent(this, EditStudentActivity::class.java)
            intent.putExtra("STUDENT_ID", studentId)
            startActivity(intent)
        }
        
        studentsContainer.addView(studentItem)
    }
    
    private fun showNoStudentsMessage() {
        val textView = TextView(this)
        textView.text = "No students found. Add your first student!"
        textView.textSize = 16f
        textView.setTextColor(resources.getColor(android.R.color.darker_gray))
        textView.setPadding(32, 64, 32, 64)
        studentsContainer.addView(textView)
    }
    
    private fun setupAddStudentButton() {
        val addStudentButton = findViewById<Button>(R.id.add_student_button)
        addStudentButton.setOnClickListener {
            val intent = Intent(this, AddStudentActivity::class.java)
            intent.putExtra("user_type", "student")
            startActivity(intent)
        }
    }
    
    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        studentsListener?.remove()
    }
    
    private fun setupBottomNavigation() {
        // Find bottom navigation items and set click listeners
        val bottomNavContainer = findViewById<LinearLayout>(R.id.bottom_navigation_container)
        val bottomNav = bottomNavContainer.getChildAt(0) as LinearLayout
        
        // Dashboard button
        val dashboardBtn = bottomNav.getChildAt(0) as LinearLayout
        dashboardBtn.setOnClickListener {
            val intent = Intent(this, AdminDashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
        }
        
        // Discussions button
        val discussionsBtn = bottomNav.getChildAt(1) as LinearLayout
        discussionsBtn.setOnClickListener {
            val intent = Intent(this, DiscussionsActivity::class.java)
            startActivity(intent)
        }
        
        // Profile button
        val profileBtn = bottomNav.getChildAt(2) as LinearLayout
        profileBtn.setOnClickListener {
            val intent = Intent(this, AdminProfileActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
        }
    }
}
