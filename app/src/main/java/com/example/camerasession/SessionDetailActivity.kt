package com.example.camerasession

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import com.example.camerasession.databinding.ActivitySessionDetailBinding
import com.example.camerasession.ui.ImageAdapter
import com.example.camerasession.viewmodel.SessionViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class SessionDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySessionDetailBinding
    private lateinit var sessionViewModel: SessionViewModel
    private lateinit var imageAdapter: ImageAdapter
    private var currentSessionId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySessionDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        sessionViewModel = ViewModelProvider(this)[SessionViewModel::class.java]

        // Get session ID from intent
        currentSessionId = intent.getStringExtra("sessionId") ?: ""

        if (currentSessionId.isEmpty()) {
            finish()
            return
        }

        setupRecyclerView()
        setupClickListeners()
        loadSessionDetails()
        loadImages()
    }

    private fun setupRecyclerView() {
        imageAdapter = ImageAdapter()
        binding.recyclerViewImages.apply {
            layoutManager = GridLayoutManager(this@SessionDetailActivity, 2)
            adapter = imageAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnAddImages.setOnClickListener {
            // Navigate to camera activity to add more images to existing session
            val intent = Intent(this, CameraActivity::class.java)
            intent.putExtra("sessionId", currentSessionId)
            intent.putExtra("isAddingImages", true)
            startActivity(intent)
        }
    }

    private fun loadSessionDetails() {
        sessionViewModel.getSessionById(currentSessionId).observe(this) { session ->
            session?.let {
                binding.apply {
                    tvSessionId.text = "Session ID: ${it.sessionId}"
                    tvName.text = "Name: ${it.name}"
                    tvAge.text = "Age: ${it.age}"
                    tvImageCount.text = "Images: ${it.imageCount}"

                    val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
                    tvTimestamp.text = "Created: ${dateFormat.format(Date(it.timestamp))}"
                }
            }
        }
    }
    private fun loadImages() {
        val sessionFolder = File(getExternalFilesDir(null), "Sessions/$currentSessionId")

        if (sessionFolder.exists()) {
            val imageFiles = sessionFolder.listFiles { file ->
                file.extension.lowercase() in listOf("jpg", "jpeg", "png")
            }?.toList() ?: emptyList()

            imageAdapter.updateImages(imageFiles)

            // Update database with actual image count
            val actualCount = imageFiles.size
            sessionViewModel.getSessionById(currentSessionId).value?.let { session ->
                if (session.imageCount != actualCount) {
                    val updatedSession = session.copy(imageCount = actualCount)
                    sessionViewModel.insert(updatedSession)
                }
            }
        } else {
            // Folder doesn't exist, remove session from database
            sessionViewModel.getSessionById(currentSessionId).value?.let { session ->
                sessionViewModel.delete(session)
                finish() // Close activity since session no longer exists
            }
        }
    }


    override fun onResume() {
        super.onResume()
        // Refresh data when returning from camera
        loadSessionDetails()
        loadImages()
    }
}
