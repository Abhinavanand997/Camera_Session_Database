package com.example.camerasession

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.ScaleGestureDetector
import android.widget.SeekBar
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

    private lateinit var scaleGestureDetector: ScaleGestureDetector
    private lateinit var binding: ActivityCameraBinding
    private lateinit var sessionViewModel: SessionViewModel
    private var imageCapture: ImageCapture? = null
    private lateinit var cameraExecutor: ExecutorService

    private var camera: Camera? = null
    private var currentZoomRatio = 1.0f
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var isFlashOn = false

    private var currentSessionId: String = ""
    private var patientName: String = ""
    private var patientAge: Int = 0
    private var imageCount = 0
    private var minZoomRatio = 1.0f
    private var maxZoomRatio = 1.0f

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
            patientAge = intent.getIntExtra("patientAge", 0)
            currentSessionId = intent.getStringExtra("Session ID") ?: ""
        }

        updateUI()
        setupClickListeners()
        setupZoomSlider()
        scaleGestureDetector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                camera?.cameraInfo?.zoomState?.value?.let { zoomState ->
                    // compute new ratio
                    val factor = detector.scaleFactor
                    val newRatio = (currentZoomRatio * factor)
                        .coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)

                    // apply zoom
                    camera!!.cameraControl.setZoomRatio(newRatio)
                    currentZoomRatio = newRatio
                    updateZoomDisplay()

                    // sync slider
                    val pos = ((newRatio - zoomState.minZoomRatio) /
                            (zoomState.maxZoomRatio - zoomState.minZoomRatio) * 100).toInt()
                    binding.seekBarZoom.progress = pos
                }
                return true
            }
        })
        binding.viewFinder.setOnTouchListener { _, event ->
            scaleGestureDetector.onTouchEvent(event)
            true
        }

        if (allPermissionsGranted()) {
            startCamera()

        } else {
            requestPermissions()
        }

        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    private fun setupClickListeners() {
        binding.btnCaptureImage.setOnClickListener {
            takePhoto()
        }

        binding.btnEndSession.setOnClickListener {
            endSession()
        }

        binding.btnSwitchCamera.setOnClickListener {
            switchCamera()
        }

        binding.btnFlashToggle.setOnClickListener {
            toggleFlash()
        }
    }

    private fun setupZoomSlider() {
        binding.seekBarZoom.max = 100
        binding.seekBarZoom.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser && camera != null) {
                    // Linear interpolation between minZoomRatio (bottom) and maxZoomRatio (top)
                    val ratio = minZoomRatio + (progress / 100f) * (maxZoomRatio - minZoomRatio)
                    camera!!.cameraControl.setZoomRatio(ratio)
                    currentZoomRatio = ratio
                    updateZoomDisplay()
                }
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })
    }



    private fun toggleFlash() {
        isFlashOn = !isFlashOn

        imageCapture?.flashMode = if (isFlashOn) {
            ImageCapture.FLASH_MODE_ON
        } else {
            ImageCapture.FLASH_MODE_OFF
        }

        // Update flash button icon
        val flashIcon = if (isFlashOn) {
            R.drawable.ic_flash_on
        } else {
            R.drawable.ic_flash_off
        }
        binding.btnFlashToggle.setImageResource(flashIcon)

        // Show feedback
        val message = if (isFlashOn) "Flash ON" else "Flash OFF"
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        startCamera()
    }

    private fun updateZoomDisplay() {
        binding.tvZoomLevel.text = String.format("%.1fx", currentZoomRatio)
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

        // Add capture animation
        animateCaptureButton()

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
                    Toast.makeText(this@CameraActivity, "Photo saved! 📷", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    private fun animateCaptureButton() {
        binding.btnCaptureImage.animate()
            .scaleX(0.8f)
            .scaleY(0.8f)
            .setDuration(100)
            .withEndAction {
                binding.btnCaptureImage.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(100)
            }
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

            imageCapture = ImageCapture.Builder()
                .setFlashMode(if (isFlashOn) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF)
                .build()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this, cameraSelector, preview, imageCapture
                )

                camera?.cameraInfo?.zoomState?.observe(this) { zoomState ->
                    minZoomRatio = zoomState.minZoomRatio
                    maxZoomRatio = zoomState.maxZoomRatio
                    currentZoomRatio = zoomState.zoomRatio
                    updateZoomDisplay()

                    // Direct mapping: bottom = min, top = max
                    val progress = ((currentZoomRatio - minZoomRatio) /
                            (maxZoomRatio - minZoomRatio) * 100).toInt()
                    binding.seekBarZoom.progress = progress
                }


            } catch (exc: Exception) {
                Log.e(TAG, "Camera binding failed", exc)
            }

        }, ContextCompat.getMainExecutor(this))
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

        Toast.makeText(this, "Session saved successfully! ✅", Toast.LENGTH_SHORT).show()

        // Return to previous activity
        finish()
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

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()

    }

    override fun onStop() {
        super.onStop()
        endSession()
    }
}
