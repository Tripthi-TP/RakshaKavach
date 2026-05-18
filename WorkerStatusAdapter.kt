package com.example.rakshakavach

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class WorkerStatusAdapter(
    private var workerStatuses: List<WorkerStatus>
) : RecyclerView.Adapter<WorkerStatusAdapter.WorkerStatusViewHolder>() {

    class WorkerStatusViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvEmail: TextView = itemView.findViewById(R.id.tvWorkerEmail)
        val tvRiskStatus: TextView = itemView.findViewById(R.id.tvRiskStatus)
        val tvPpeCompliance: TextView = itemView.findViewById(R.id.tvPpeCompliance)
        val tvLastSeen: TextView = itemView.findViewById(R.id.tvLastSeen)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WorkerStatusViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_worker_status, parent, false)

        return WorkerStatusViewHolder(view)
    }

    override fun onBindViewHolder(holder: WorkerStatusViewHolder, position: Int) {

        val status = workerStatuses[position]
        val context = holder.itemView.context

        holder.tvEmail.text = status.userEmail

        // PPE compliance
        val compliantCount = status.ppeStatus.values.count { it }
        val totalCount = status.ppeStatus.size

        holder.tvPpeCompliance.text =
            context.getString(
                R.string.label_ppe_compliance,
                "$compliantCount/$totalCount"
            )

        // Last seen time
        val formattedTime = SimpleDateFormat(
            "HH:mm, dd MMM",
            Locale.getDefault()
        ).format(Date(status.timestamp))

        holder.tvLastSeen.text =
            context.getString(R.string.label_last_update, formattedTime)

        // Risk status
        val (statusText, colorRes) = when (status.riskScore) {

            0 -> "SAFE" to R.color.pastel_green
            1 -> "MEDIUM" to R.color.pastel_yellow
            2 -> "HIGH" to R.color.pastel_peach
            else -> "DANGER" to R.color.pastel_error
        }

        holder.tvRiskStatus.text = statusText

        val background = holder.tvRiskStatus.background as GradientDrawable
        background.setColor(ContextCompat.getColor(context, colorRes))

        // Improve readability for yellow
        if (colorRes == R.color.pastel_yellow) {
            holder.tvRiskStatus.setTextColor(Color.BLACK)
        } else {
            holder.tvRiskStatus.setTextColor(Color.WHITE)
        }
    }

    override fun getItemCount(): Int = workerStatuses.size

    // Optional: for Firestore real-time updates
    fun updateData(newList: List<WorkerStatus>) {
        workerStatuses = newList
        notifyDataSetChanged()
    }
}