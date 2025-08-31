package com.example.camerasession

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.view.ScaleGestureDetector  // ADD THIS
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import com.example.camerasession.data.Session
import com.example.camerasession.databinding.ActivityCameraBinding
import com.example.camerasession.viewmodel.SessionViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors


class CameraActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCameraBinding
    private lateinit var sessionViewModel: SessionViewModel
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService

    private var currentSessionId: String = ""
    private var patientName: String = ""
    private var patientAge: Int = 0
    private var imageCount = 0
    private var camera: Camera? = null
    private var currentZoomRatio = 1.0f
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private lateinit var scaleGestureDetector: ScaleGestureDetector

    companion object {
        private const val TAG = "CameraActivity"
        private val REQUIRED_PERMISSIONS = mutableListOf(
            Manifest.permission.CAMERA
        ).apply {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }.toTypedArray()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        sessionViewModel = ViewModelProvider(this)[SessionViewModel::class.java]

        // Check if this is a new session or adding to existing session
        val isAddingImages = intent.getBooleanExtra("isAddingImages", false)

        if (isAddingImages) {
            // Adding images to existing session
            currentSessionId = intent.getStringExtra("sessionId") ?: ""
            loadExistingSessionData()
        } else {
            // Creating new session
            patientName = intent.getStringExtra("patientName") ?: ""
            currentSessionId  = "SESSION_" + intent.getStringExtra("Session ID") ?: ""
            patientAge = intent.getIntExtra("patientAge", 0)

        }

        updateUI()
        setupClickListeners()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissions()
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
    }
    private fun loadExistingSessionData() {
        sessionViewModel.getSessionById(currentSessionId).observe(this) { session ->
            session?.let {
                patientName = it.name
                patientAge = it.age
                imageCount = it.imageCount
                updateUI()
            }
        }
    }



    private fun updateUI() {
        binding.tvCurrentSession.text = "Session: $currentSessionId"
        binding.tvImageCount.text = "Images captured: $imageCount"
    }

    private fun setupClickListeners() {
        binding.btnCaptureImage.setOnClickListener {
            takePhoto()
        }

        binding.btnEndSession.setOnClickListener {
            endSession()
        }
        setupCameraControls()
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return

        // Create folder for session
        val sessionFolder = File(getExternalFilesDir(null), "Sessions/$currentSessionId")
        if (!sessionFolder.exists()) {
            sessionFolder.mkdirs()
        }

        // Create timestamped filename
        val name = "IMG_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val photoFile = File(sessionFolder, "$name.jpg")

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed: ${exception.message}", exception)
                    Toast.makeText(this@CameraActivity, "Photo failed!", Toast.LENGTH_SHORT).show()
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    imageCount++
                    updateUI()
                    Toast.makeText(this@CameraActivity, "Photo saved!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    private fun endSession() {
        if (imageCount == 0) {
            Toast.makeText(this, "Please capture at least one image", Toast.LENGTH_SHORT).show()
            return
        }

        // Update session in database
        val session = Session(
            sessionId = currentSessionId,
            name = patientName,
            age = patientAge,
            imageCount = imageCount,
            timestamp = System.currentTimeMillis()
        )

        sessionViewModel.insert(session)

        Toast.makeText(this, "Session updated successfully!", Toast.LENGTH_SHORT).show()

        // Return to previous activity
        finish()
    }


    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
                }

            imageCapture = ImageCapture.Builder().build()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )

                // Initialize zoom
                camera?.let { camera ->
                    val zoomState = camera.cameraInfo.zoomState.value
                    currentZoomRatio = zoomState?.zoomRatio ?: 1.0f
                    updateZoomDisplay()
                }

            } catch (exc: Exception) {
                Log.e(TAG, "Camera binding failed", exc)
            }

        }, ContextCompat.getMainExecutor(this))
    }


    private fun requestPermissions() {
        activityResultLauncher.launch(REQUIRED_PERMISSIONS)
    }

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    private val activityResultLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            var permissionGranted = true
            permissions.entries.forEach {
                if (it.key in REQUIRED_PERMISSIONS && !it.value)
                    permissionGranted = false
            }
            if (!permissionGranted) {
                Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                startCamera()
            }
        }
    private fun setupCameraControls() {
        binding.btnSwitchCamera.setOnClickListener {
            switchCamera()
        }

        binding.btnZoomIn.setOnClickListener {
            zoomIn()
        }

        binding.btnZoomOut.setOnClickListener {
            zoomOut()
        }

        // Initialize scale gesture detector for pinch-to-zoom
        scaleGestureDetector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                camera?.let { camera ->
                    val zoomState = camera.cameraInfo.zoomState.value
                    if (zoomState != null) {
                        val scaleFactor = detector.scaleFactor
                        val newRatio = (currentZoomRatio * scaleFactor).coerceIn(
                            zoomState.minZoomRatio,
                            zoomState.maxZoomRatio
                        )

                        camera.cameraControl.setZoomRatio(newRatio)
                        currentZoomRatio = newRatio
                        updateZoomDisplay()
                    }
                }
                return true
            }
        })

        // Set touch listener for pinch-to-zoom
        binding.viewFinder.setOnTouchListener { _, event ->
            scaleGestureDetector.onTouchEvent(event)
            return@setOnTouchListener true
        }
    }


    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        startCamera()
    }

    private fun zoomIn() {
        camera?.let { camera ->
            val zoomState = camera.cameraInfo.zoomState.value
            if (zoomState != null) {
                val newRatio = (currentZoomRatio + 0.2f).coerceAtMost(zoomState.maxZoomRatio)
                if (newRatio != currentZoomRatio) {
                    camera.cameraControl.setZoomRatio(newRatio)
                    currentZoomRatio = newRatio
                    updateZoomDisplay()
                }
            }
        }
    }

    private fun zoomOut() {
        camera?.let { camera ->
            val zoomState = camera.cameraInfo.zoomState.value
            if (zoomState != null) {
                val newRatio = (currentZoomRatio - 0.2f).coerceAtLeast(zoomState.minZoomRatio)
                if (newRatio != currentZoomRatio) {
                    camera.cameraControl.setZoomRatio(newRatio)
                    currentZoomRatio = newRatio
                    updateZoomDisplay()
                }
            }
        }
    }

    private fun updateZoomDisplay() {
        binding.tvZoomLevel.text = String.format("%.1fx", currentZoomRatio)
    }



    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
