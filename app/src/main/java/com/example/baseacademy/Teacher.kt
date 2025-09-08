package com.example.baseacademy

data class Teacher(
    val id: String,
    val name: String,
    val email: String,
    val gender: String = "male",
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
)


