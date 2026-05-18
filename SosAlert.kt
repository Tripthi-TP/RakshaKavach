package com.example.rakshakavach

data class SosAlert(
    val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val timestamp: Long = 0,
    val location: String = "",
    val status: String = "ACTIVE"
)