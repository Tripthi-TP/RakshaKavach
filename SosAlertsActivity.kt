package com.example.rakshakavach

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class SosAlertsActivity : AppCompatActivity() {

    private lateinit var rvSosAlerts: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoSos: TextView

    private lateinit var db: FirebaseFirestore
    private val alertList = mutableListOf<SosAlert>()
    private lateinit var adapter: SosAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sos_alerts)

        db = FirebaseFirestore.getInstance()

        rvSosAlerts = findViewById(R.id.rvSosAlerts)
        progressBar = findViewById(R.id.sosProgressBar)
        tvNoSos = findViewById(R.id.tvNoSos)

        rvSosAlerts.layoutManager = LinearLayoutManager(this)

        adapter = SosAdapter(alertList) { alert ->
            acknowledgeSos(alert)
        }

        rvSosAlerts.adapter = adapter

        fetchSosAlertsRealtime()
    }

    private fun fetchSosAlertsRealtime() {

        progressBar.visibility = View.VISIBLE

        db.collection("sos_alerts")
            .whereEqualTo("status", "ACTIVE")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->

                progressBar.visibility = View.GONE

                if (error != null) {
                    Toast.makeText(
                        this,
                        "Failed to load SOS alerts",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@addSnapshotListener
                }

                alertList.clear()

                if (snapshots != null) {

                    for (doc in snapshots.documents) {

                        val alert = doc.toObject(SosAlert::class.java)

                        if (alert != null) {
                            alertList.add(alert.copy(id = doc.id))
                        }
                    }
                }

                tvNoSos.visibility =
                    if (alertList.isEmpty()) View.VISIBLE else View.GONE

                adapter.notifyDataSetChanged()
            }
    }

    private fun acknowledgeSos(alert: SosAlert) {

        // Update Firebase directly (no Room sync)
        db.collection("sos_alerts")
            .document(alert.id)
            .update("status", "ACKNOWLEDGED")
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "SOS Acknowledged",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener {

                Toast.makeText(
                    this,
                    "Failed to acknowledge SOS",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }
}