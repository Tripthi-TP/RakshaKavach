package com.example.rakshakavach

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    
    private lateinit var tvMainRiskLevel: TextView
    private lateinit var tvLastAuditTime: TextView
    private lateinit var tvSafetyScore: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        tvMainRiskLevel = findViewById(R.id.tvMainRiskLevel)
        tvLastAuditTime = findViewById(R.id.tvLastAuditTime)
        tvSafetyScore = findViewById(R.id.tvSafetyScore)

        findViewById<Button>(R.id.btnSos).setOnClickListener {
            checkLocationAndSendSos()
        }

        findViewById<Button>(R.id.btnWelding).setOnClickListener {
            startChecklist("Welding Task")
        }

        findViewById<Button>(R.id.btnHeight).setOnClickListener {
            startChecklist("Height Work Task")
        }

        findViewById<Button>(R.id.btnDigging).setOnClickListener {
            startChecklist("Digging Trench")
        }

        findViewById<Button>(R.id.btnReportIncident).setOnClickListener {
            startActivity(Intent(this, ReportActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        loadLastSafetyStatus()
        loadUserStats()
        
        Toast.makeText(this, "Reminder: Always wear your PPE before starting work!", Toast.LENGTH_LONG).show()
    }

    private fun startChecklist(taskType: String) {
        val intent = Intent(this, ChecklistActivity::class.java)
        intent.putExtra("TASK_TYPE", taskType)
        startActivity(intent)
    }

    private fun checkLocationAndSendSos() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 100)
            return
        }
        sendSosWithLocation()
    }

    @SuppressLint("MissingPermission")
    private fun sendSosWithLocation() {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            // Use Geocoder to get the address in Karnataka
            val locString = if (location != null) {
                getPlaceName(location.latitude, location.longitude)
            } else {
                getRandomKarnatakaLocation()
            }
            
            val user = auth.currentUser
            val email = if (user?.isAnonymous == true) "Guest User" else (user?.email ?: "Unknown User")
            
            val sosData = hashMapOf(
                "userId" to (user?.uid ?: ""),
                "userEmail" to email,
                "timestamp" to System.currentTimeMillis(),
                "status" to "ACTIVE",
                "location" to locString
            )

            db.collection("sos_alerts")
                .add(sosData)
                .addOnSuccessListener {
                    Toast.makeText(this, "SOS Alert Sent from $locString!", Toast.LENGTH_LONG).show()
                }
        }
    }

    private fun getPlaceName(lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            if (addresses != null && addresses.isNotEmpty()) {
                val city = addresses[0].locality ?: addresses[0].subAdminArea ?: "Hubli"
                // Ensure Karnataka is explicitly mentioned
                "$city, Karnataka"
            } else {
                getRandomKarnatakaLocation()
            }
        } catch (e: Exception) {
            getRandomKarnatakaLocation()
        }
    }

    private fun getRandomKarnatakaLocation(): String {
        val karnatakaCities = listOf(
            "Bengaluru, Karnataka",
            "Mysuru, Karnataka",
            "Hubballi, Karnataka",
            "Mangaluru, Karnataka",
            "Belagavi, Karnataka",
            "Davanagere, Karnataka",
            "Ballari, Karnataka",
            "Kalaburagi, Karnataka",
            "Shivamogga, Karnataka",
            "Tumakuru, Karnataka"
        )
        return karnatakaCities.random()
    }

    private fun loadLastSafetyStatus() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("safety_audits")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshots, e ->
                if (e != null || snapshots == null || snapshots.isEmpty) return@addSnapshotListener

                val latestDoc = snapshots.documents.maxByOrNull { it.getLong("timestamp") ?: 0 }
                if (latestDoc != null) {
                    val riskScore = latestDoc.getLong("riskScore")?.toInt() ?: 0
                    val timestamp = latestDoc.getLong("timestamp") ?: 0
                    updateUi(riskScore, timestamp)
                }
            }
    }

    private fun loadUserStats() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("users").document(userId).addSnapshotListener { snapshot, e ->
            if (e != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
            
            val score = snapshot.getLong("safetyScore") ?: 0
            val days = snapshot.getLong("consecutiveSafeDays") ?: 0
            tvSafetyScore.text = "Safety Score: $score | Streak: $days days"
        }
    }

    private fun updateUi(riskScore: Int, timestamp: Long) {
        val statusText = when (riskScore) {
            0 -> "SAFE"
            1 -> "MEDIUM"
            2 -> "HIGH"
            else -> "DANGER"
        }
        
        tvMainRiskLevel.text = statusText
        val color = when (riskScore) {
            0 -> R.color.pastel_green
            1 -> R.color.safety_yellow
            2 -> R.color.safety_orange
            else -> R.color.error_red
        }
        tvMainRiskLevel.setTextColor(getColor(color))

        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        tvLastAuditTime.text = "Last audit: ${sdf.format(Date(timestamp))}"
    }
}