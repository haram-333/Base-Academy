package com.example.baseacademy

import android.content.DialogInterface
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.firestore.FirebaseFirestore

class StudentAdminProfileActivity : AppCompatActivity() {
    private val db = FirebaseFirestore.getInstance()
    private lateinit var studentId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_admin_profile)

        // Reuse teacher admin profile UI for consistency
        studentId = intent.getStringExtra("student_id") ?: return finish()

        val name = findViewById<TextView>(R.id.name)
        val systemEmail = findViewById<TextView>(R.id.systemEmail)
        val personalEmail = findViewById<TextView>(R.id.personalEmail)
        val avatar = findViewById<ImageView>(R.id.avatar)
        val coursesContainer = findViewById<LinearLayout>(R.id.coursesContainer)
        val emptyCourses = findViewById<TextView>(R.id.emptyCourses)

        // Load student fields
        db.collection("students").document(studentId).get().addOnSuccessListener { doc ->
            if (doc != null && doc.exists()) {
                name.text = doc.getString("name") ?: "Student"
                systemEmail.text = doc.getString("systemEmail") ?: ""
                personalEmail.text = doc.getString("personalEmail") ?: ""
                val gender = (doc.getString("gender") ?: "Male").lowercase()
                avatar.setImageResource(if (gender == "female") R.drawable.ic_female_profile else R.drawable.ic_male_profile)
            }
        }

        // Students don't have courses list here; show empty state
        emptyCourses.text = "No course summary for students"
        coursesContainer.removeAllViews()

        findViewById<Button>(R.id.btn_delete).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Student")
                .setMessage("This will remove the student permanently. Continue?")
                .setPositiveButton("Delete") { _: DialogInterface, _: Int ->
                    deleteStudent(studentId)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        findViewById<Button>(R.id.btn_edit).setOnClickListener {
            val intent = android.content.Intent(this, EditStudentActivity::class.java)
            intent.putExtra("STUDENT_ID", studentId)
            startActivity(intent)
        }
    }

    private fun deleteStudent(id: String) {
        val root = findViewById<android.view.View>(android.R.id.content)
        db.collection("students").document(id).delete()
            .addOnSuccessListener {
                Snackbar.make(root, "Student deleted", Snackbar.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener { e ->
                Snackbar.make(root, "Failed: ${e.message}", Snackbar.LENGTH_LONG).show()
            }
    }
}


