package com.example.rakshakavach

import android.location.Geocoder
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.util.*

class SafetyMapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_safety_map)

        db = FirebaseFirestore.getInstance()

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        findViewById<FloatingActionButton>(R.id.fabBack).setOnClickListener {
            finish()
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        
        // Focus on Karnataka, India
        val karnatakaCenter = LatLng(15.3173, 75.7139)
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(karnatakaCenter, 7f))

        listenForLiveUpdates()
    }

    private fun listenForLiveUpdates() {
        db.collection("sos_alerts")
            .whereEqualTo("status", "ACTIVE")
            .addSnapshotListener { _, _ -> refreshMarkers() }

        db.collection("reports")
            .addSnapshotListener { _, _ -> refreshMarkers() }
    }

    private fun refreshMarkers() {
        if (!::mMap.isInitialized) return
        mMap.clear()

        db.collection("sos_alerts")
            .whereEqualTo("status", "ACTIVE")
            .get()
            .addOnSuccessListener { snapshots ->
                for (doc in snapshots) {
                    val alert = doc.toObject(SosAlert::class.java)
                    addMarker(alert.location, "EMERGENCY: ${alert.userEmail}", "SOS Alert", BitmapDescriptorFactory.HUE_RED)
                }
            }

        db.collection("reports")
            .limit(50)
            .get()
            .addOnSuccessListener { snapshots ->
                for (doc in snapshots) {
                    val report = doc.toObject(Report::class.java)
                    addMarker(report.location, report.type, report.description, BitmapDescriptorFactory.HUE_ORANGE)
                }
            }
    }

    private fun addMarker(locationStr: String, title: String, snippet: String, color: Float) {
        try {
            // Attempt 1: Parse as "lat, lng"
            if (locationStr.contains(",")) {
                val parts = locationStr.split(",")
                if (parts.size == 2 && parts[0].trim().toDoubleOrNull() != null) {
                    val lat = parts[0].trim().toDouble()
                    val lng = parts[1].trim().toDouble()
                    drawMarker(LatLng(lat, lng), title, snippet, color)
                    return
                }
            }

            // Attempt 2: Geocode Place Name (e.g., "Bengaluru, Karnataka")
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocationName(locationStr, 1)
            if (addresses != null && addresses.isNotEmpty()) {
                val lat = addresses[0].latitude
                val lng = addresses[0].longitude
                drawMarker(LatLng(lat, lng), title, snippet, color)
            } else {
                // Fallback: If it's a known Karnataka city, use hardcoded coords
                val fallbackPos = getFallbackCoords(locationStr)
                if (fallbackPos != null) {
                    drawMarker(fallbackPos, title, snippet, color)
                }
            }
        } catch (e: Exception) {
            // Skip if completely invalid
        }
    }

    private fun drawMarker(pos: LatLng, title: String, snippet: String, color: Float) {
        mMap.addMarker(
            MarkerOptions()
                .position(pos)
                .title(title)
                .snippet(snippet)
                .icon(BitmapDescriptorFactory.defaultMarker(color))
        )
    }

    private fun getFallbackCoords(name: String): LatLng? {
        return when {
            name.contains("Bengaluru", true) -> LatLng(12.9716, 77.5946)
            name.contains("Mysuru", true) -> LatLng(12.2958, 76.6394)
            name.contains("Hubballi", true) || name.contains("Hubli", true) -> LatLng(15.3647, 75.1240)
            name.contains("Mangaluru", true) -> LatLng(12.9141, 74.8560)
            name.contains("Belagavi", true) -> LatLng(15.8497, 74.4977)
            name.contains("Davanagere", true) -> LatLng(14.4644, 75.9218)
            name.contains("Ballari", true) -> LatLng(15.1394, 76.9214)
            name.contains("Kalaburagi", true) -> LatLng(17.3297, 76.8343)
            name.contains("Shivamogga", true) -> LatLng(13.9299, 75.5681)
            name.contains("Tumakuru", true) -> LatLng(13.3392, 77.1140)
            else -> null
        }
    }
}
