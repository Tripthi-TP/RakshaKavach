package com.example.rakshakavach

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import coil.load
import java.text.SimpleDateFormat
import java.util.*

class ReportsAdapter(
    private var reports: List<Report>
) : RecyclerView.Adapter<ReportsAdapter.ReportViewHolder>() {

    class ReportViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvType: TextView = itemView.findViewById(R.id.tvReportType)
        val tvTimestamp: TextView = itemView.findViewById(R.id.tvTimestamp)
        val tvEmail: TextView = itemView.findViewById(R.id.tvReporterEmail)
        val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        val tvLocation: TextView = itemView.findViewById(R.id.tvLocation)
        val ivImage: ImageView = itemView.findViewById(R.id.ivReportImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_report, parent, false)
        return ReportViewHolder(view)
    }

    override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
        val report = reports[position]
        val context = holder.itemView.context

        holder.tvType.text = report.type.uppercase(Locale.getDefault())
        holder.tvEmail.text = context.getString(R.string.label_reporter, report.userEmail)
        holder.tvDescription.text = report.description
        holder.tvLocation.text = context.getString(R.string.label_location, report.location)

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        holder.tvTimestamp.text = dateFormat.format(Date(report.timestamp))

        if (!report.imageUrl.isNullOrEmpty()) {
            holder.ivImage.visibility = View.VISIBLE
            holder.ivImage.load(report.imageUrl) {
                crossfade(true)
                placeholder(android.R.drawable.ic_menu_gallery)
            }
        } else {
            holder.ivImage.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = reports.size

    fun updateData(newReports: List<Report>) {
        reports = newReports
        notifyDataSetChanged()
    }
}
