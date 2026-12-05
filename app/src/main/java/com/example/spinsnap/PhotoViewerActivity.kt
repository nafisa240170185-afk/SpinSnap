package com.example.spinsnap

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.Target
import com.example.spinsnap.databinding.ActivityPhotoViewerBinding
import kotlinx.coroutines.launch
import java.io.File

class PhotoViewerActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PATH = "extra_photo_path"
    }

    private lateinit var binding: ActivityPhotoViewerBinding
    private var path: String? = null
    private var saving = false

    // Hanya dipakai di Android 9 ke bawah
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            save()
        } else {
            toast(getString(R.string.viewer_permission_denied))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Latar hitam: ikon status bar dan navigation bar dibuat terang
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        binding = ActivityPhotoViewerBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.topBar.applySystemBarsPadding(applyTop = true, applyBottom = false)

        path = intent.getStringExtra(EXTRA_PATH)
        val current = path
        if (current == null || !PhotoHelper.exists(current)) {
            toast(getString(R.string.viewer_not_found))
            finish()
            return
        }

        Glide.with(this)
            .load(File(current))
            .dontTransform()
            .override(Target.SIZE_ORIGINAL)
            .into(binding.zoomImage)

        binding.btnClose.setOnClickListener { finish() }
        binding.btnSave.setOnClickListener { onSaveClicked() }
    }

    private fun onSaveClicked() {
        val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            save()
        }
    }

    private fun save() {
        val current = path ?: return
        if (saving) return
        saving = true
        binding.btnSave.isEnabled = false

        lifecycleScope.launch {
            val ok = MediaSaver.saveToGallery(this@PhotoViewerActivity, current)
            saving = false
            binding.btnSave.isEnabled = true
            toast(
                getString(if (ok) R.string.viewer_saved else R.string.viewer_save_failed)
            )
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}