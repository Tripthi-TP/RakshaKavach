package com.example.rakshakavach

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class SosAdapter(
    private var alerts: List<SosAlert>,
    private val onAcknowledge: (SosAlert) -> Unit
) : RecyclerView.Adapter<SosAdapter.SosViewHolder>() {

    class SosViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvTime: TextView = itemView.findViewById(R.id.tvSosTime)
        val tvMessage: TextView = itemView.findViewById(R.id.tvSosMessage)
        val tvLocation: TextView = itemView.findViewById(R.id.tvSosLocation)
        val btnAcknowledge: Button = itemView.findViewById(R.id.btnAcknowledge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SosViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sos, parent, false)

        return SosViewHolder(view)
    }

    override fun onBindViewHolder(holder: SosViewHolder, position: Int) {

        val alert = alerts[position]
        val context = holder.itemView.context

        val formattedTime = SimpleDateFormat(
            "HH:mm:ss, dd MMM",
            Locale.getDefault()
        ).format(Date(alert.timestamp))

        holder.tvTime.text = formattedTime

        holder.tvMessage.text =
            context.getString(R.string.sos_alert_message, alert.userEmail)

        holder.tvLocation.text =
            context.getString(R.string.label_location, alert.location)

        holder.btnAcknowledge.setOnClickListener {
            onAcknowledge(alert)
        }
    }

    override fun getItemCount(): Int = alerts.size

    // Optional: For real-time Firestore updates
    fun updateData(newAlerts: List<SosAlert>) {
        alerts = newAlerts
        notifyDataSetChanged()
    }
}