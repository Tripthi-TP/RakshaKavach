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

class ViewReportsActivity : AppCompatActivity() {

    private lateinit var rvReports: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoReports: TextView

    private lateinit var db: FirebaseFirestore

    private val reportList = mutableListOf<Report>()
    private lateinit var adapter: ReportsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_reports)

        db = FirebaseFirestore.getInstance()

        rvReports = findViewById(R.id.rvReports)
        progressBar = findViewById(R.id.progressBar)
        tvNoReports = findViewById(R.id.tvNoReports)

        rvReports.layoutManager = LinearLayoutManager(this)

        adapter = ReportsAdapter(reportList)
        rvReports.adapter = adapter

        fetchReportsRealtime()
    }

    private fun fetchReportsRealtime() {

        progressBar.visibility = View.VISIBLE

        db.collection("reports")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->

                progressBar.visibility = View.GONE

                if (error != null) {

                    Toast.makeText(
                        this,
                        "Failed to load reports",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@addSnapshotListener
                }

                reportList.clear()

                if (snapshots != null) {

                    for (doc in snapshots.documents) {

                        val report = doc.toObject(Report::class.java)

                        if (report != null) {
                            reportList.add(report.copy(id = doc.id))
                        }
                    }
                }

                tvNoReports.visibility =
                    if (reportList.isEmpty()) View.VISIBLE else View.GONE

                adapter.notifyDataSetChanged()
            }
    }
}