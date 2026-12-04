package com.example.spinsnap

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.spinsnap.databinding.ActivitySettingsBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val uid: String get() = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        binding.tvBack.setOnClickListener { finish() }

        binding.rowEditProfile.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }
        binding.rowPassword.setOnClickListener { confirmPasswordReset() }
        binding.rowDeleteAll.setOnClickListener { confirmDeleteAll() }
        binding.rowAbout.setOnClickListener { showAbout() }
    }

    // ---------- Ubah password lewat email ----------

    private fun confirmPasswordReset() {
        val email = FirebaseAuth.getInstance().currentUser?.email
        if (email.isNullOrBlank()) {
            toast(getString(R.string.settings_email_missing))
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.password_dialog_title)
            .setMessage(getString(R.string.password_dialog_message, email))
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_send) { _, _ ->
                FirebaseAuth.getInstance().sendPasswordResetEmail(email)
                    .addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            toast(getString(R.string.password_sent))
                        } else {
                            toast(AuthHelper.errorMessage(this, task.exception))
                        }
                    }
            }
            .show()
    }

    // ---------- Hapus semua momen ----------

    private fun confirmDeleteAll() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_all_title)
            .setMessage(R.string.delete_all_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.delete_all_confirm) { _, _ -> deleteAllMoments() }
            .show()
    }

    private fun deleteAllMoments() {
        val currentUid = uid
        if (currentUid.isEmpty()) return

        lifecycleScope.launch {
            try {
                val dao = AppDatabase.get(this@SettingsActivity).momentDao()
                val paths = dao.photoPaths(currentUid)
                dao.deleteAll(currentUid)
                paths.forEach { PhotoHelper.delete(it) }
                toast(getString(R.string.delete_all_done))
            } catch (e: Exception) {
                toast(getString(R.string.toast_delete_failed))
            }
        }
    }

    // ---------- Tentang ----------

    private fun showAbout() {
        val version = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.app_name)
            .setMessage(getString(R.string.about_message, version))
            .setPositiveButton(R.string.action_close, null)
            .show()
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}