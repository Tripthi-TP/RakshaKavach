package com.example.rakshakavach

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        Handler(Looper.getMainLooper()).postDelayed({
            val currentUser = FirebaseAuth.getInstance().currentUser

            if (currentUser != null) {
                if (currentUser.isAnonymous) {
                    // Anonymous users (Guests) bypass role check and go to Worker Dashboard
                    navigateToDashboard("worker")
                } else {
                    fetchUserRole(currentUser.uid)
                }
            } else {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
        }, 2000)
    }

    private fun fetchUserRole(uid: String) {
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                // Default to 'worker' if document is missing
                val role = if (document.exists()) {
                    document.getString("role") ?: "worker"
                } else {
                    "worker"
                }
                navigateToDashboard(role)
            }
            .addOnFailureListener {
                // Connection error: try to enter as worker anyway
                navigateToDashboard("worker")
            }
    }

    private fun navigateToDashboard(role: String) {
        val intent = if (role == "supervisor") {
            Intent(this, SupervisorMainActivity::class.java)
        } else {
            Intent(this, MainActivity::class.java)
        }
        startActivity(intent)
        finish()
    }
}
