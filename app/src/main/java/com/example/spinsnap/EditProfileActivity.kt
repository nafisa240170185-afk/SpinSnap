package com.example.spinsnap

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.spinsnap.databinding.ActivityEditProfileBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.launch
import java.io.File

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private val uid: String get() = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private var importing = false
    private var savingName = false

    // Kamera di dalam aplikasi
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uriString = result.data?.getStringExtra(CameraActivity.EXTRA_PHOTO_URI)
        if (result.resultCode == Activity.RESULT_OK && uriString != null) {
            val uri = Uri.parse(uriString)
            importAvatar(uri, uri.path?.let { File(it) })
        }
    }

    // Galeri (Photo Picker)
    private val pickMedia = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) importAvatar(uri, null)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            finish()
            return
        }

        if (savedInstanceState == null) {
            binding.etName.setText(user.displayName.orEmpty())
        }
        binding.etEmail.setText(user.email.orEmpty())
        AvatarStore.bind(binding.ivAvatar, uid)

        binding.tvBack.setOnClickListener { finish() }
        binding.frameAvatar.setOnClickListener { showPhotoOptions() }
        binding.btnChangePhoto.setOnClickListener { showPhotoOptions() }
        binding.btnSaveProfile.setOnClickListener { saveName() }
    }

    // ---------- Foto profil ----------

    private fun showPhotoOptions() {
        if (importing) return

        val hasPhoto = AvatarStore.get(this, uid) != null
        val labels = mutableListOf(
            getString(R.string.label_camera),
            getString(R.string.label_gallery)
        )
        if (hasPhoto) labels.add(getString(R.string.option_remove_photo))

        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.photo_dialog_title)
            .setItems(labels.toTypedArray()) { _, which ->
                when (which) {
                    0 -> cameraLauncher.launch(Intent(this, CameraActivity::class.java))
                    1 -> openGallery()
                    2 -> {
                        AvatarStore.set(this, uid, null)
                        AvatarStore.bind(binding.ivAvatar, uid)
                        toast(getString(R.string.toast_photo_removed))
                    }
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun openGallery() {
        try {
            pickMedia.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (e: Exception) {
            toast(getString(R.string.toast_gallery_unavailable))
        }
    }

    private fun importAvatar(source: Uri, tempToDelete: File?) {
        lifecycleScope.launch {
            setImporting(true)
            val path = PhotoHelper.importPhoto(this@EditProfileActivity, source)
            tempToDelete?.delete()
            setImporting(false)
            if (path == null) {
                toast(getString(R.string.toast_photo_load_failed))
            } else {
                AvatarStore.set(this@EditProfileActivity, uid, path)
                AvatarStore.bind(binding.ivAvatar, uid)
                toast(getString(R.string.toast_photo_updated))
            }
        }
    }

    private fun setImporting(value: Boolean) {
        importing = value
        binding.progressAvatar.visibility = if (value) View.VISIBLE else View.GONE
        binding.btnChangePhoto.isEnabled = !value
    }

    // ---------- Username ----------

    private fun saveName() {
        if (savingName) return
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val name = binding.etName.text.toString().trim()

        if (name.isEmpty()) {
            binding.tilName.error = getString(R.string.error_username_empty)
            return
        }
        binding.tilName.error = null

        if (name == user.displayName) {
            toast(getString(R.string.toast_no_changes))
            finish()
            return
        }

        savingName = true
        binding.progressProfile.visibility = View.VISIBLE
        binding.btnSaveProfile.isEnabled = false

        val request = UserProfileChangeRequest.Builder().setDisplayName(name).build()
        user.updateProfile(request).addOnCompleteListener { task ->
            savingName = false
            binding.progressProfile.visibility = View.GONE
            binding.btnSaveProfile.isEnabled = true
            if (task.isSuccessful) {
                toast(getString(R.string.toast_profile_updated))
                setResult(Activity.RESULT_OK)
                finish()
            } else {
                toast(AuthHelper.errorMessage(this, task.exception))
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}