package com.example.rakshakavach

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.io.ByteArrayOutputStream
import java.util.*

class ReportActivity : AppCompatActivity() {

    private lateinit var etDescription: EditText
    private lateinit var rgReportType: RadioGroup
    private lateinit var ivSelectedImage: ImageView
    private lateinit var tvLocation: TextView
    private lateinit var progressBar: ProgressBar

    private var imageUri: Uri? = null
    private var imageBitmap: Bitmap? = null
    private var locationString: String = "Bengaluru, Karnataka"

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                getLastLocation()
            } else {
                tvLocation.text = "Location permission denied"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        etDescription = findViewById(R.id.etDescription)
        rgReportType = findViewById(R.id.rgReportType)
        ivSelectedImage = findViewById(R.id.ivSelectedImage)
        tvLocation = findViewById(R.id.tvLocation)
        progressBar = findViewById(R.id.progressBar)

        findViewById<Button>(R.id.btnSelectImage).setOnClickListener {
            showImagePickOptions()
        }

        findViewById<Button>(R.id.btnSubmitReport).setOnClickListener {
            submitReport()
        }

        checkLocationPermission()
    }

    private fun showImagePickOptions() {
        val options = arrayOf("Take Photo", "Choose from Gallery")

        AlertDialog.Builder(this)
            .setTitle("Select Image")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> takePhoto.launch(null)
                    1 -> pickImage.launch("image/*")
                }
            }
            .show()
    }

    private val takePhoto =
        registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
            bitmap?.let {
                imageBitmap = it
                ivSelectedImage.setImageBitmap(it)
                ivSelectedImage.visibility = View.VISIBLE
            }
        }

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                imageUri = it
                ivSelectedImage.setImageURI(it)
                ivSelectedImage.visibility = View.VISIBLE
            }
        }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            getLastLocation()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    @SuppressLint("MissingPermission")
    private fun getLastLocation() {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            locationString = if (location != null) {
                getPlaceName(location.latitude, location.longitude)
            } else {
                "Mysuru, Karnataka"
            }
            tvLocation.text = "Location: $locationString"
        }
    }

    private fun getPlaceName(lat: Double, lon: Double): String {
        return try {
            val geocoder = Geocoder(this, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            if (addresses != null && addresses.isNotEmpty()) {
                val city = addresses[0].locality ?: addresses[0].subAdminArea ?: "Unknown City"
                val state = addresses[0].adminArea ?: "Karnataka"
                "$city, $state"
            } else {
                "Hubli, Karnataka"
            }
        } catch (e: Exception) {
            "Mangaluru, Karnataka"
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false

        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    private fun submitReport() {
        val description = etDescription.text.toString().trim()
        val type = if (rgReportType.checkedRadioButtonId == R.id.rbNearMiss) "Near-Miss" else "Incident"

        if (description.isEmpty()) {
            Toast.makeText(this, "Description required", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = View.VISIBLE

        val user = auth.currentUser
        val reportId = UUID.randomUUID().toString()

        val report = hashMapOf<String, Any>(
            "id" to reportId,
            "userId" to (user?.uid ?: ""),
            "userEmail" to (user?.email ?: ""),
            "type" to type,
            "description" to description,
            "location" to locationString,
            "timestamp" to System.currentTimeMillis()
        )

        if (!isNetworkAvailable()) {
            progressBar.visibility = View.GONE
            Toast.makeText(this, "Offline mode: report cannot sync now", Toast.LENGTH_LONG).show()
            return
        }

        if (imageUri != null || imageBitmap != null) {
            uploadImage(reportId, report)
        } else {
            uploadReport(reportId, report, null)
        }
    }

    private fun uploadImage(reportId: String, report: HashMap<String, Any>) {
        val ref = storage.reference.child("reports/$reportId.jpg")

        val uploadTask = if (imageUri != null) {
            ref.putFile(imageUri!!)
        } else {
            val baos = ByteArrayOutputStream()
            imageBitmap!!.compress(Bitmap.CompressFormat.JPEG, 100, baos)
            ref.putBytes(baos.toByteArray())
        }

        uploadTask.addOnSuccessListener {
            ref.downloadUrl.addOnSuccessListener { uri ->
                uploadReport(reportId, report, uri.toString())
            }
        }.addOnFailureListener {
            progressBar.visibility = View.GONE
            Toast.makeText(this, "Image upload failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun uploadReport(
        reportId: String,
        report: Map<String, Any>,
        imageUrl: String?
    ) {
        val finalReport = report.toMutableMap()
        if (imageUrl != null) {
            finalReport["imageUrl"] = imageUrl
        }

        firestore.collection("reports")
            .document(reportId)
            .set(finalReport)
            .addOnSuccessListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, "Report submitted successfully from $locationString", Toast.LENGTH_LONG).show()
                finish()
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, "Failed to submit report", Toast.LENGTH_SHORT).show()
            }
    }
}
