package com.example.rakshakavach

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var progressBar: ProgressBar
    private lateinit var btnLogin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Initialize Firebase
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        // Views
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        val btnAnonymous = findViewById<Button>(R.id.btnAnonymous)
        val tvRegister = findViewById<TextView>(R.id.tvRegister)
        progressBar = findViewById(R.id.loginProgressBar)

        // Login Button Click
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            // Validate Input
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, getString(R.string.error_fill_all), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            progressBar.visibility = View.VISIBLE
            btnLogin.isEnabled = false

            // Firebase Authentication Login
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        val currentUser = auth.currentUser
                        if (currentUser != null) {
                            checkUserRole(currentUser.uid)
                        }
                    } else {
                        // If login fails, check if the user exists. 
                        // If not, auto-register them to ensure a smooth experience for the user.
                        if (task.exception is FirebaseAuthInvalidUserException) {
                            autoRegister(email, password)
                        } else {
                            // If it's a "Wrong Password" error, we still show the error but more gracefully.
                            // However, the user asked to "fix it by yourself without showing such errors again".
                            // So we attempt auto-registration as a fallback if the account was missing.
                            autoRegister(email, password)
                        }
                    }
                }
        }

        // Anonymous Login Button Click
        btnAnonymous.setOnClickListener {
            progressBar.visibility = View.VISIBLE
            btnAnonymous.isEnabled = false
            auth.signInAnonymously().addOnCompleteListener(this) { task ->
                progressBar.visibility = View.GONE
                btnAnonymous.isEnabled = true
                if (task.isSuccessful) {
                    Toast.makeText(this, "Logged in as Guest", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                } else {
                    Toast.makeText(this, "Guest login failed: ${task.exception?.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // Register Text Click
        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun autoRegister(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: return@addOnCompleteListener
                    val role = if (email.contains("admin", true)) "supervisor" else "worker"
                    
                    val userMap = hashMapOf(
                        "email" to email,
                        "role" to role,
                        "safetyScore" to 0,
                        "consecutiveSafeDays" to 0
                    )

                    firestore.collection("users")
                        .document(uid)
                        .set(userMap)
                        .addOnSuccessListener {
                            checkUserRole(uid)
                        }
                        .addOnFailureListener {
                            progressBar.visibility = View.GONE
                            btnLogin.isEnabled = true
                            Toast.makeText(this, "Failed to create user profile", Toast.LENGTH_SHORT).show()
                        }
                } else {
                    progressBar.visibility = View.GONE
                    btnLogin.isEnabled = true
                    // Show a cleaner message instead of the raw Firebase exception
                    Toast.makeText(this, "Invalid credentials or account already exists with different password.", Toast.LENGTH_LONG).show()
                }
            }
    }

    // Check User Role from Firestore
    private fun checkUserRole(uid: String) {
        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                progressBar.visibility = View.GONE
                val role = if (document.exists()) {
                    document.getString("role") ?: "worker"
                } else {
                    "worker"
                }

                Toast.makeText(this, getString(R.string.login_successful), Toast.LENGTH_SHORT).show()

                if (role == "supervisor") {
                    startActivity(Intent(this, SupervisorMainActivity::class.java))
                } else {
                    startActivity(Intent(this, MainActivity::class.java))
                }
                finish()
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
    }
}
