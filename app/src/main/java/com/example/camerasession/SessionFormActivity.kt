package com.example.camerasession

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.camerasession.databinding.ActivitySessionFormBinding

class SessionFormActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySessionFormBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySessionFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
    }

    private fun setupClickListeners() {
        binding.btnCreateSession.setOnClickListener {
            validateAndCreateSession()
        }
    }

    private fun validateAndCreateSession() {
        val name = binding.etName.text.toString().trim()
        val age = binding.etAge.text.toString().trim()
        val sessionID = binding.etSessionID.text.toString().trim()

        // Validation
        when {
            sessionID.isEmpty() -> {
                binding.etSessionID.error="Please Enter Session ID"
                return
            }
            name.isEmpty() -> {
                binding.etName.error="Please Enter Name"
                return
            }
            age.isEmpty() -> {
                binding.etAge.error ="Please Enter Age"
                return
            }
            age.toIntOrNull() == null || age.toInt() <= 0 -> {
                binding.etAge.error="Please Enter Valid Age"
                return
            }
        }


        // Create session and open camera
        val intent = Intent(this, CameraActivity::class.java)
        intent.putExtra("patientName", name)
        intent.putExtra("patientAge", age.toInt())
        intent.putExtra("Session ID", sessionID)
        startActivity(intent)
        finish() // Close form activity
    }
}
