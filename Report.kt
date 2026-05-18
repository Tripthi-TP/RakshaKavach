package com.example.rakshakavach

data class Report(
    val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val type: String = "",
    val description: String = "",
    val location: String = "",
    val imageUrl: String? = null,
    val timestamp: Long = 0
)