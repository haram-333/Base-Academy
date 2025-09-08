package com.example.baseacademy

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.ListenerRegistration

class TeacherManagementActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_management)
        
        // Set up RecyclerView for teachers
        setupTeachersList()

        // Set up add teacher button
        setupAddTeacherButton()
        
        // Set up bottom navigation click listeners
        setupBottomNavigation()
    }
    
    private var repoListener: ListenerRegistration? = null
    private var fullList: List<Teacher> = emptyList()
    private lateinit var adapter: TeacherListAdapter

    private fun setupTeachersList() {
        val recycler = findViewById<RecyclerView>(R.id.teachersRecycler)
        recycler.layoutManager = LinearLayoutManager(this)

        val repository = TeacherRepository(this)
        adapter = TeacherListAdapter(emptyList()) { teacher ->
            val intent = Intent(this, TeacherAdminProfileActivity::class.java)
            intent.putExtra("teacher_id", teacher.id)
            startActivity(intent)
        }
        recycler.adapter = adapter

        // Live listen
        repoListener = repository.listenTeachers { list ->
            fullList = list
            adapter.submitList(fullList)
        }

        // Search filtering
        val search = findViewById<EditText>(R.id.input_search)
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val q = s?.toString()?.trim()?.lowercase() ?: ""
                val filtered = if (q.isEmpty()) fullList else fullList.filter {
                    it.name.lowercase().contains(q) || it.email.lowercase().contains(q)
                }
                adapter.submitList(filtered)
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        repoListener?.remove()
    }
    
    private fun setupAddTeacherButton() {
        val addTeacherButton = findViewById<Button>(R.id.add_teacher_button)
        addTeacherButton.setOnClickListener {
            val intent = Intent(this, AddTeacherActivity::class.java)
            startActivity(intent)
        }
    }
    
    private fun openProfile(name: String, email: String, type: String, id: String) {
        val intent = Intent(this, ProfileActivity::class.java)
        intent.putExtra("user_name", name)
        intent.putExtra("user_email", email)
        intent.putExtra("user_type", type)
        intent.putExtra("user_id", id)
        startActivity(intent)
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
