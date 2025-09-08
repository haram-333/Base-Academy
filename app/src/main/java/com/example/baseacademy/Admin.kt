package com.example.baseacademy

data class Admin(
    val id: String = "",
    val email: String = "",
    val name: String = "",
    val password: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true,
    val role: String = "ADMIN"
)
