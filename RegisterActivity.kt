package com.example.rakshakavach

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        // Firebase init
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmployeeId = findViewById<EditText>(R.id.etEmployeeId)
        val etJobRole = findViewById<EditText>(R.id.etJobRole)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvLogin = findViewById<TextView>(R.id.tvLogin)

        btnRegister.setOnClickListener {

            val fullName = etFullName.text.toString().trim()
            val employeeId = etEmployeeId.text.toString().trim()
            val jobRole = etJobRole.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (fullName.isEmpty() || employeeId.isEmpty() || jobRole.isEmpty() || phone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, getString(R.string.error_fill_all), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Since Firebase requires an email, we'll create a virtual email using Employee ID
            val virtualEmail = "${employeeId.lowercase()}@rakshakavach.com"

            auth.createUserWithEmailAndPassword(virtualEmail, password)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val uid = auth.currentUser?.uid
                        if (uid != null) {
                            saveUser(uid, fullName, employeeId, jobRole, phone, virtualEmail)
                        }
                    } else {
                        Toast.makeText(
                            this,
                            "Registration Failed: ${task.exception?.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        tvLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun saveUser(uid: String, name: String, empId: String, role: String, phone: String, email: String) {
        val userMap = hashMapOf(
            "fullName" to name,
            "employeeId" to empId,
            "jobRole" to role,
            "phone" to phone,
            "email" to email,
            "role" to "worker", // Default to worker for this screen
            "safetyScore" to 0,
            "consecutiveSafeDays" to 0
        )

        firestore.collection("users")
            .document(uid)
            .set(userMap)
            .addOnSuccessListener {
                Toast.makeText(this, getString(R.string.registration_successful), Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to store user data", Toast.LENGTH_SHORT).show()
            }
    }
}