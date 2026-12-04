package com.example.spinsnap

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.example.spinsnap.databinding.ActivityCameraBinding

class CameraActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PHOTO_URI = "extra_photo_uri"
    }

    private lateinit var binding: ActivityCameraBinding

    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var capturing = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showPermissionUi(false)
            startCamera()
        } else {
            showPermissionUi(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        binding.btnClose.setOnClickListener { finish() }
        binding.btnShutter.setOnClickListener { takePhoto() }
        binding.btnFlip.setOnClickListener { flipCamera() }
        binding.btnGrant.setOnClickListener { onGrantClicked() }

        if (hasCameraPermission()) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    override fun onResume() {
        super.onResume()
        // Kembali dari pengaturan setelah izin diberikan
        if (hasCameraPermission() && cameraProvider == null) {
            showPermissionUi(false)
            startCamera()
        }
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun onGrantClicked() {
        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            // Izin ditolak permanen: arahkan ke pengaturan aplikasi
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.fromParts("package", packageName, null))
            startActivity(intent)
        }
    }

    private fun showPermissionUi(show: Boolean) {
        binding.layoutPermission.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnShutter.isEnabled = !show
        binding.btnFlip.isEnabled = !show
        if (show) {
            val canAskAgain = shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)
            binding.btnGrant.text = if (canAskAgain) "Beri izin" else "Buka pengaturan"
            binding.tvPermissionMessage.text = if (canAskAgain) {
                "SpinSnap butuh izin kamera untuk mengambil foto langsung di dalam aplikasi."
            } else {
                "Izin kamera ditolak. Aktifkan lewat pengaturan, atau kembali dan pilih foto dari Galeri."
            }
        }
    }

    // ---------- Kamera ----------

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                cameraProvider = future.get()
                bindCamera()
            } catch (e: Exception) {
                toast("Kamera tidak bisa dibuka. Coba lagi ya.")
                finish()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCamera() {
        val provider = cameraProvider ?: return

        // Kalau kamera yang dipilih tidak ada, pakai kamera lain
        if (!provider.hasCamera(selector(lensFacing))) {
            val other = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                CameraSelector.LENS_FACING_FRONT
            } else {
                CameraSelector.LENS_FACING_BACK
            }
            if (provider.hasCamera(selector(other))) {
                lensFacing = other
            } else {
                toast("Perangkat ini tidak punya kamera")
                finish()
                return
            }
        }

        binding.btnFlip.visibility =
            if (provider.hasCamera(selector(CameraSelector.LENS_FACING_BACK)) &&
                provider.hasCamera(selector(CameraSelector.LENS_FACING_FRONT))
            ) View.VISIBLE else View.GONE

        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(binding.previewView.surfaceProvider)
        }
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
        imageCapture = capture

        try {
            provider.unbindAll()
            provider.bindToLifecycle(this, selector(lensFacing), preview, capture)
        } catch (e: Exception) {
            toast("Kamera tidak bisa dibuka. Coba lagi ya.")
            finish()
        }
    }

    private fun selector(facing: Int): CameraSelector {
        return CameraSelector.Builder().requireLensFacing(facing).build()
    }

    private fun flipCamera() {
        if (capturing) return
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        bindCamera()
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        if (capturing) return
        capturing = true
        binding.btnShutter.isEnabled = false

        val file = PhotoHelper.cameraTempFile(this)
        if (file.exists()) file.delete()
        val options = ImageCapture.OutputFileOptions.Builder(file).build()

        capture.takePicture(
            options,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val data = Intent().putExtra(EXTRA_PHOTO_URI, Uri.fromFile(file).toString())
                    setResult(RESULT_OK, data)
                    finish()
                }

                override fun onError(exception: ImageCaptureException) {
                    capturing = false
                    binding.btnShutter.isEnabled = true
                    toast("Gagal mengambil foto. Coba lagi ya.")
                }
            }
        )
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}