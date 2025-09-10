package com.example.baseacademy

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class EditStudentActivity : AppCompatActivity() {
    
    private val db = FirebaseFirestore.getInstance()
    private lateinit var studentId: String
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_student)
        
        studentId = intent.getStringExtra("STUDENT_ID") ?: ""
        if (studentId.isEmpty()) {
            finish()
            return
        }
        
        // Set up save button
        findViewById<Button>(R.id.btn_save_changes).setOnClickListener { saveChanges() }
        
        // Load student data
        loadStudentData()
    }
    
    private fun loadStudentData() {
        val studentRef = db.collection("students").document(studentId)
        
        studentRef.get().addOnSuccessListener { doc ->
            if (doc.exists()) {
                val data = doc.data!!
                
                findViewById<EditText>(R.id.input_name).setText(data["name"] as? String ?: "")
                findViewById<EditText>(R.id.input_personal_email).setText(data["personalEmail"] as? String ?: "")
                findViewById<TextView>(R.id.text_student_id).text = data["studentId"] as? String ?: ""
                findViewById<TextView>(R.id.text_system_email).text = data["systemEmail"] as? String ?: ""
                findViewById<TextView>(R.id.text_password)?.text = data["password"] as? String ?: ""
                
                val gender = data["gender"] as? String ?: "Male"
                if (gender.equals("Female", true)) {
                    findViewById<RadioButton>(R.id.radio_female).isChecked = true
                } else {
                    findViewById<RadioButton>(R.id.radio_male).isChecked = true
                }
            }
        }.addOnFailureListener { e ->
            showMessage("Failed to load student data: ${e.message}")
            finish()
        }
    }
    
    private fun saveChanges() {
        val root = findViewById<View>(android.R.id.content)
        val saveBtn = findViewById<Button>(R.id.btn_save_changes)
        val nameField = findViewById<EditText>(R.id.input_name)
        val emailField = findViewById<EditText>(R.id.input_personal_email)
        
        val name = nameField.text.toString().trim()
        val personalEmail = emailField.text.toString().trim()
        val gender = if (findViewById<RadioButton>(R.id.radio_female).isChecked) "Female" else "Male"
        
        // Simple validations
        if (name.isEmpty()) { nameField.error = "Required"; return }
        if (personalEmail.isEmpty()) { emailField.error = "Required"; return }
        
        // Disable save button
        saveBtn.isEnabled = false
        saveBtn.text = "Saving..."
        
        // Update student data in Firestore
        val studentRef = db.collection("students").document(studentId)
        val updates = mapOf(
            "name" to name,
            "personalEmail" to personalEmail,
            "gender" to gender,
            "avatarColor" to if (gender.equals("Female", true)) "pink" else "blue",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        
        studentRef.update(updates).addOnSuccessListener {
            showMessage("Changes saved")
            
            // Email sending disabled
            
        }.addOnFailureListener { e ->
            showMessage("Failed: ${e.message}")
            saveBtn.isEnabled = true
            saveBtn.text = "Save Changes"
        }
    }

    override fun onResume() {
        super.onResume()
        // Wire delete button
        findViewById<Button>(R.id.btn_delete_student)?.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Student")
                .setMessage("This will permanently remove the student. Continue?")
                .setPositiveButton("Delete") { _, _ ->
                    deleteStudent()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun deleteStudent() {
        val root = findViewById<View>(android.R.id.content)
        val ref = db.collection("students").document(studentId)
        ref.delete().addOnSuccessListener {
            Snackbar.make(root, "Student deleted", Snackbar.LENGTH_LONG).show()
            // Navigate back to Student Management
            val intent = android.content.Intent(this, StudentManagementActivity::class.java)
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            finish()
        }.addOnFailureListener { e ->
            Snackbar.make(root, "Failed: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }
    
    // private fun sendUpdateEmail(name: String, personalEmail: String) {
    //     // implementation disabled
    // }
    
    private fun showMessage(message: String) {
        val root = findViewById<View>(android.R.id.content)
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).show()
    }
}
