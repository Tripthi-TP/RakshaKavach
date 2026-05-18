package com.example.rakshakavach

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ChecklistActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var tvLiveRisk: TextView
    private lateinit var tvTaskTitle: TextView

    private lateinit var helmet: CheckBox
    private lateinit var gloves: CheckBox
    private lateinit var boots: CheckBox
    private lateinit var goggles: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_checklist)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        helmet = findViewById(R.id.helmet)
        gloves = findViewById(R.id.gloves)
        boots = findViewById(R.id.boots)
        goggles = findViewById(R.id.goggles)
        val btnRisk = findViewById<Button>(R.id.btnRisk)

        tvLiveRisk = findViewById(R.id.tvLiveRisk)
        tvTaskTitle = findViewById(R.id.tvTaskTitle)

        val taskType = intent.getStringExtra("TASK_TYPE") ?: "General Task"
        tvTaskTitle.text = taskType

        setupTaskSpecificUI(taskType)

        val checkBoxes = listOf(helmet, gloves, boots, goggles)

        checkBoxes.forEach { checkBox ->
            checkBox.setOnCheckedChangeListener { _, _ ->
                updateLiveRisk(calculateRisk())
            }
        }

        btnRisk.setOnClickListener {
            val risk = calculateRisk()
            val ppeStatus = mutableMapOf<String, Boolean>()
            val missingItems = ArrayList<String>()

            if (helmet.visibility == View.VISIBLE) {
                ppeStatus["helmet"] = helmet.isChecked
                if (!helmet.isChecked) missingItems.add(getString(R.string.ppe_helmet))
            }
            if (gloves.visibility == View.VISIBLE) {
                ppeStatus["gloves"] = gloves.isChecked
                if (!gloves.isChecked) missingItems.add(getString(R.string.ppe_gloves))
            }
            if (boots.visibility == View.VISIBLE) {
                ppeStatus["boots"] = boots.isChecked
                if (!boots.isChecked) missingItems.add(getString(R.string.ppe_boots))
            }
            if (goggles.visibility == View.VISIBLE) {
                ppeStatus["goggles"] = goggles.isChecked
                if (!goggles.isChecked) missingItems.add(getString(R.string.ppe_goggles))
            }

            val auditMap = hashMapOf(
                "userId" to (auth.currentUser?.uid ?: ""),
                "userEmail" to (auth.currentUser?.email ?: ""),
                "taskType" to taskType,
                "ppeStatus" to ppeStatus,
                "riskScore" to risk,
                "timestamp" to System.currentTimeMillis()
            )

            if (isNetworkAvailable()) {
                db.collection("safety_audits")
                    .add(auditMap)
                    .addOnSuccessListener {
                        updateSafetyScore(risk == 0)
                        Toast.makeText(this, "Safety audit saved", Toast.LENGTH_SHORT).show()
                    }
            } else {
                Toast.makeText(this, "No Internet Connection", Toast.LENGTH_SHORT).show()
            }

            startActivity(
                Intent(this, RiskActivity::class.java).apply {
                    putExtra("RISK", risk)
                    putStringArrayListExtra("MISSING_ITEMS", missingItems)
                    putExtra("TASK_TYPE", taskType)
                }
            )
        }
    }

    private fun setupTaskSpecificUI(taskType: String) {
        when (taskType) {
            "Welding Task" -> {
                goggles.text = "${getString(R.string.ppe_goggles)} (Welding Mask)"
                gloves.text = "${getString(R.string.ppe_gloves)} (Heat Resistant)"
            }
            "Height Work Task" -> {
                goggles.visibility = View.GONE
                helmet.text = "${getString(R.string.ppe_helmet)} (with Chin Strap)"
            }
            "Digging Trench" -> {
                goggles.visibility = View.GONE
                gloves.visibility = View.GONE
            }
        }
    }

    private fun updateLiveRisk(riskCount: Int) {
        when {
            riskCount == 0 -> {
                tvLiveRisk.text = "SAFE"
                tvLiveRisk.setTextColor(ContextCompat.getColor(this, R.color.pastel_green))
            }
            riskCount <= 1 -> {
                tvLiveRisk.text = "MEDIUM RISK"
                tvLiveRisk.setTextColor(ContextCompat.getColor(this, R.color.safety_yellow))
            }
            else -> {
                tvLiveRisk.text = "HIGH RISK"
                tvLiveRisk.setTextColor(ContextCompat.getColor(this, R.color.error_red))
            }
        }
    }

    private fun calculateRisk(): Int {
        var count = 0
        if (helmet.visibility == View.VISIBLE && !helmet.isChecked) count++
        if (gloves.visibility == View.VISIBLE && !gloves.isChecked) count++
        if (boots.visibility == View.VISIBLE && !boots.isChecked) count++
        if (goggles.visibility == View.VISIBLE && !goggles.isChecked) count++
        return count
    }

    private fun updateSafetyScore(isSafe: Boolean) {
        val userId = auth.currentUser?.uid ?: return
        val userRef = db.collection("users").document(userId)
        
        db.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            val currentScore = snapshot.getLong("safetyScore") ?: 0
            val consecutiveDays = snapshot.getLong("consecutiveSafeDays") ?: 0
            
            if (isSafe) {
                transaction.update(userRef, "safetyScore", currentScore + 10)
                transaction.update(userRef, "consecutiveSafeDays", consecutiveDays + 1)
            } else {
                transaction.update(userRef, "consecutiveSafeDays", 0)
            }
            null
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }
}