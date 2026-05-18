package com.example.rakshakavach

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.*

class SupervisorMainActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    private lateinit var tvHighRiskCount: TextView
    private lateinit var tvReportCount: TextView
    private lateinit var btnSosAlerts: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_supervisor_main)

        db = FirebaseFirestore.getInstance()

        tvHighRiskCount = findViewById(R.id.tvHighRiskCount)
        tvReportCount = findViewById(R.id.tvReportCount)
        btnSosAlerts = findViewById(R.id.btnSosAlerts)

        btnSosAlerts.setOnClickListener {
            startActivity(Intent(this, SosAlertsActivity::class.java))
        }

        findViewById<Button>(R.id.btnLiveMap).setOnClickListener {
            startActivity(Intent(this, SafetyMapActivity::class.java))
        }

        findViewById<Button>(R.id.btnMonitorWorkers).setOnClickListener {
            startActivity(Intent(this, MonitorWorkersActivity::class.java))
        }

        findViewById<Button>(R.id.btnViewIncidents).setOnClickListener {
            startActivity(Intent(this, ViewReportsActivity::class.java))
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        listenRealtimeData()
    }

    private fun listenRealtimeData() {

        // 🔴 Active SOS alerts
        db.collection("sos_alerts")
            .whereEqualTo("status", "ACTIVE")
            .addSnapshotListener { snapshots, _ ->

                val count = snapshots?.size() ?: 0

                if (count > 0) {

                    btnSosAlerts.text = "SOS ACTIVE ($count)"
                    btnSosAlerts.setBackgroundColor(Color.RED)

                } else {

                    btnSosAlerts.text = "SOS ACTIVE"
                    btnSosAlerts.setBackgroundColor(Color.DKGRAY)
                }
            }

        // ⚠️ High risk workers
        db.collection("safety_audits")
            .whereGreaterThan("riskScore", 1)
            .addSnapshotListener { snapshots, _ ->

                tvHighRiskCount.text = (snapshots?.size() ?: 0).toString()
            }

        // 📄 Today’s reports
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }

        val startOfDay = calendar.timeInMillis

        db.collection("reports")
            .whereGreaterThan("timestamp", startOfDay)
            .addSnapshotListener { snapshots, _ ->

                tvReportCount.text = (snapshots?.size() ?: 0).toString()
            }
    }
}
