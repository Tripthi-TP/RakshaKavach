package com.example.rakshakavach

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class MonitorWorkersActivity : AppCompatActivity() {

    private lateinit var rvWorkerStatus: RecyclerView
    private lateinit var progressBar: ProgressBar

    private lateinit var firestore: FirebaseFirestore

    private val workerList = mutableListOf<WorkerStatus>()
    private lateinit var adapter: WorkerStatusAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_monitor_workers)

        firestore = FirebaseFirestore.getInstance()

        rvWorkerStatus = findViewById(R.id.rvWorkerStatus)
        progressBar = findViewById(R.id.progressBar)

        rvWorkerStatus.layoutManager = LinearLayoutManager(this)
        adapter = WorkerStatusAdapter(workerList)
        rvWorkerStatus.adapter = adapter

        fetchSafetyAuditsRealtime()
    }

    private fun fetchSafetyAuditsRealtime() {

        progressBar.visibility = View.VISIBLE

        firestore.collection("safety_audits")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->

                progressBar.visibility = View.GONE

                if (e != null) {
                    return@addSnapshotListener
                }

                if (snapshots != null) {

                    workerList.clear()

                    for (doc in snapshots) {

                        val data = doc.data

                        val worker = WorkerStatus(
                            userId = doc.id,
                            userEmail = data["userEmail"] as? String ?: "",
                            riskScore = (data["riskScore"] as? Long)?.toInt() ?: 0,
                            ppeStatus = data["ppeStatus"] as? Map<String, Boolean>
                                ?: emptyMap(),
                            timestamp = data["timestamp"] as? Long ?: 0
                        )

                        workerList.add(worker)
                    }

                    adapter.notifyDataSetChanged()
                }
            }
    }
}