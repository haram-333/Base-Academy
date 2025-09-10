package com.example.baseacademy

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class TeacherRepository(private val context: Context) {
    private val db = FirebaseFirestore.getInstance()

    fun listenTeachers(onChange: (List<Teacher>) -> Unit): ListenerRegistration {
        return db.collection("teachers")
            .orderBy("teacherId", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { doc ->
                    val id = doc.getString("teacherId") ?: doc.id
                    val name = doc.getString("name") ?: return@mapNotNull null
                    val email = doc.getString("systemEmail") ?: doc.getString("personalEmail") ?: ""
                    val gender = doc.getString("gender") ?: "Male"
                    Teacher(id = id, name = name, email = email, gender = gender)
                } ?: emptyList()
                onChange(list)
            }
    }
}


