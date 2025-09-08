package com.example.baseacademy

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class TeacherListAdapter(
    private var teachers: List<Teacher>,
    private val onClick: (Teacher) -> Unit
) : RecyclerView.Adapter<TeacherListAdapter.TeacherViewHolder>() {

    class TeacherViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val name: TextView = itemView.findViewById(R.id.teacherName)
        val email: TextView = itemView.findViewById(R.id.teacherEmail)
        val avatar: ImageView = itemView.findViewById(R.id.teacherAvatar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TeacherViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_teacher, parent, false)
        return TeacherViewHolder(view)
    }

    override fun getItemCount(): Int = teachers.size

    override fun onBindViewHolder(holder: TeacherViewHolder, position: Int) {
        val teacher = teachers[position]
        holder.name.text = teacher.name
        holder.email.text = teacher.email
        holder.avatar.setImageResource(
            if (teacher.gender.equals("female", ignoreCase = true)) R.drawable.ic_female_profile
            else R.drawable.ic_male_profile
        )
        holder.itemView.setOnClickListener { onClick(teacher) }
    }

    fun submitList(newTeachers: List<Teacher>) {
        teachers = newTeachers
        notifyDataSetChanged()
    }

    fun filter(query: String) {
        // This will be handled from the Activity using a cached source list
        notifyDataSetChanged()
    }
}


