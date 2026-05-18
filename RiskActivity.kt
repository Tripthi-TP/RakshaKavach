package com.example.rakshakavach

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.launch

class RiskActivity : AppCompatActivity() {

    private lateinit var tvAiSuggestions: TextView
    private lateinit var aiProgressBar: ProgressBar
    private lateinit var tvLikelyInjury: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_risk)

        val riskText = findViewById<TextView>(R.id.riskText)
        val btnBack = findViewById<Button>(R.id.btnBack)
        tvLikelyInjury = findViewById(R.id.tvLikelyInjury)

        tvAiSuggestions = findViewById(R.id.tvAiSuggestions)
        aiProgressBar = findViewById(R.id.aiProgressBar)

        val riskCount = intent.getIntExtra("RISK", 0)
        val missingItems = intent.getStringArrayListExtra("MISSING_ITEMS") ?: arrayListOf()
        val taskType = intent.getStringExtra("TASK_TYPE") ?: "Industrial Task"

        // Update Visual Risk Meter (Text-based for now but colored)
        when (riskCount) {
            0 -> {
                riskText.text = getString(R.string.risk_safe)
                riskText.setTextColor(ContextCompat.getColor(this, R.color.pastel_green))
                tvLikelyInjury.text = "None - You are well protected!"
            }
            1 -> {
                riskText.text = getString(R.string.risk_medium)
                riskText.setTextColor(ContextCompat.getColor(this, R.color.safety_yellow))
                updateLikelyInjury(missingItems)
            }
            else -> {
                riskText.text = if (riskCount == 2) getString(R.string.risk_high) else getString(R.string.risk_dangerous)
                riskText.setTextColor(ContextCompat.getColor(this, R.color.error_red))
                updateLikelyInjury(missingItems)
            }
        }

        generateAiSafetySuggestions(taskType, missingItems)

        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun updateLikelyInjury(missing: List<String>) {
        val injuries = mutableListOf<String>()
        missing.forEach { item ->
            when {
                item.contains("Helmet", ignoreCase = true) -> injuries.add("Skull fracture / Traumatic brain injury")
                item.contains("Gloves", ignoreCase = true) -> injuries.add("Lacerations / Chemical burns / Finger loss")
                item.contains("Boots", ignoreCase = true) -> injuries.add("Crushed toes / Puncture wounds")
                item.contains("Goggles", ignoreCase = true) -> injuries.add("Eye perforation / Permanent blindness")
                item.contains("Harness", ignoreCase = true) -> injuries.add("Fatal fall / Internal organ damage")
            }
        }
        tvLikelyInjury.text = if (injuries.isEmpty()) "Minor accidents" else injuries.joinToString("\n• ", prefix = "• ")
    }

    private fun generateAiSafetySuggestions(task: String, missing: List<String>) {
        // ... (existing AI logic)
        showLocalSuggestions(task, missing) 
    }

    private fun showLocalSuggestions(task: String, missing: List<String>) {
        val sb = StringBuilder()
        if (missing.isEmpty()) {
            sb.append("✔ Safe to proceed. Your safety score has increased!\n")
        } else {
            sb.append("⚠ Safety Alert for $task:\n")
            sb.append("Missing: ${missing.joinToString(", ")}\n\n")
            sb.append("Immediate Steps:\n")
            sb.append("1. Do NOT start work until gear is worn.\n")
            sb.append("2. Contact supervisor if gear is damaged.\n")
            sb.append("3. Review the safety protocol for $task.\n")
        }
        tvAiSuggestions.text = sb.toString()
    }
}