package com.example.baseacademy

import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.firestore.FirebaseFirestore

class TeacherAdminProfileActivity : AppCompatActivity() {
    private val db = FirebaseFirestore.getInstance()
    private var teacherListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var coursesListener: com.google.firebase.firestore.ListenerRegistration? = null
    private lateinit var teacherId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_teacher_admin_profile)

        teacherId = intent.getStringExtra("teacher_id") ?: return finish()

        val name = findViewById<TextView>(R.id.name)
        val systemEmail = findViewById<TextView>(R.id.systemEmail)
        val personalEmail = findViewById<TextView>(R.id.personalEmail)
        val avatar = findViewById<ImageView>(R.id.avatar)
        val coursesContainer = findViewById<LinearLayout>(R.id.coursesContainer)
        val emptyCourses = findViewById<TextView>(R.id.emptyCourses)

        // Start listening for realtime updates
        startListening(name, systemEmail, personalEmail, avatar, coursesContainer, emptyCourses)

        findViewById<Button>(R.id.btn_delete).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Teacher")
                .setMessage("This will remove the teacher and all assigned courses. Continue?")
                .setPositiveButton("Delete") { _: DialogInterface, _: Int ->
                    deleteTeacher(teacherId)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        findViewById<Button>(R.id.btn_edit).setOnClickListener {
            val intent = android.content.Intent(this, EditTeacherActivity::class.java)
            intent.putExtra("teacher_id", teacherId)
            startActivity(intent)
        }
    }

    private fun startListening(
        name: TextView,
        systemEmail: TextView,
        personalEmail: TextView,
        avatar: ImageView,
        coursesContainer: LinearLayout,
        emptyCourses: TextView
    ) {
        // Teacher doc listener
        teacherListener?.remove()
        teacherListener = db.collection("teachers").document(teacherId)
            .addSnapshotListener { doc, _ ->
                if (doc != null && doc.exists()) {
                    name.text = doc.getString("name") ?: "Teacher"
                    systemEmail.text = doc.getString("systemEmail") ?: ""
                    personalEmail.text = doc.getString("personalEmail") ?: ""
                    val gender = (doc.getString("gender") ?: "Male").lowercase()
                    avatar.setImageResource(if (gender == "female") R.drawable.ic_female_profile else R.drawable.ic_male_profile)
                }
            }

        // Courses subcollection listener
        coursesListener?.remove()
        coursesListener = db.collection("teachers").document(teacherId)
            .collection("courses")
            .addSnapshotListener { snap, _ ->
                coursesContainer.removeAllViews()
                if (snap == null || snap.isEmpty) {
                    emptyCourses.visibility = android.view.View.VISIBLE
                } else {
                    emptyCourses.visibility = android.view.View.GONE
                    snap.documents.forEach { d ->
                        val row = LayoutInflater.from(this).inflate(R.layout.item_teacher, coursesContainer, false)
                        row.findViewById<TextView>(R.id.teacherName).text = (d.getString("code") ?: "") + " • " + (d.getString("title") ?: "")
                        row.findViewById<TextView>(R.id.teacherEmail).text = (d.getString("term") ?: "") + " " + (d.getString("year") ?: "")
                        row.findViewById<ImageView>(R.id.teacherAvatar).setImageResource(R.drawable.ic_profile)
                        coursesContainer.addView(row)
                    }
                }
            }
    }

    override fun onStop() {
        super.onStop()
        teacherListener?.remove()
        coursesListener?.remove()
    }

    private fun deleteTeacher(teacherId: String) {
        val root = findViewById<android.view.View>(android.R.id.content)
        val teacherRef = db.collection("teachers").document(teacherId)
        teacherRef.collection("courses").get().addOnSuccessListener { snap ->
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.delete(teacherRef)
            batch.commit().addOnSuccessListener {
                Snackbar.make(root, "Teacher deleted", Snackbar.LENGTH_LONG).show()
                finish()
            }.addOnFailureListener { e ->
                Snackbar.make(root, "Failed: ${e.message}", Snackbar.LENGTH_LONG).show()
            }
        }.addOnFailureListener { e ->
            Snackbar.make(root, "Failed: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }
}


