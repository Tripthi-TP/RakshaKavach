package com.example.rakshakavach

data class SafetyAudit(
    val userId: String = "",
    val userEmail: String = "",
    val ppeStatus: Map<String, Boolean> = emptyMap(),
    val riskScore: Int = 0,
    val timestamp: Long = 0
)