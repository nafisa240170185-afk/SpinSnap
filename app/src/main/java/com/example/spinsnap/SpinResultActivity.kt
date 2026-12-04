package com.example.spinsnap

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.spinsnap.databinding.ActivitySpinResultBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class SpinResultActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_RESULT = "extra_result"
    }

    private lateinit var binding: ActivitySpinResultBinding

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivitySpinResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        val result = intent.getStringExtra(EXTRA_RESULT).orEmpty()
        binding.tvResult.text = getString(R.string.result_value, result)

        binding.btnCapture.setOnClickListener {
            val intent = Intent(this, CaptureMomentActivity::class.java)
                .putExtra(CaptureMomentActivity.EXTRA_SPIN_RESULT, result)
            captureLauncher.launch(intent)
        }

        binding.btnSaveOnly.setOnClickListener { saveOnly(result) }

        binding.tvBack.setOnClickListener { finish() }
    }

    private fun saveOnly(result: String) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null || result.isBlank()) return

        binding.btnSaveOnly.isEnabled = false
        lifecycleScope.launch {
            try {
                AppDatabase.get(this@SpinResultActivity).momentDao().insert(
                    Moment(
                        userId = uid,
                        spinResult = result,
                        title = result,
                        date = System.currentTimeMillis()
                    )
                )
                Toast.makeText(
                    this@SpinResultActivity,
                    getString(R.string.result_saved),
                    Toast.LENGTH_SHORT
                ).show()
                finish()
            } catch (e: Exception) {
                binding.btnSaveOnly.isEnabled = true
                Toast.makeText(
                    this@SpinResultActivity,
                    getString(R.string.toast_save_failed),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}