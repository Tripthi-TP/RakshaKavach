package com.example.rakshakavach

data class WorkerStatus(
    val userId: String = "",
    val userEmail: String = "",
    val riskScore: Int = 0,
    val ppeStatus: Map<String, Boolean> = emptyMap(),
    val timestamp: Long = 0
)