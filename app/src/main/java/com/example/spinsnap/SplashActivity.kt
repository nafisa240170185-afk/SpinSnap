package com.example.spinsnap

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    companion object {
        private const val SPLASH_DURATION_MS = 2000L
    }

    private var navigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Efek muncul pelan-pelan, logo sedikit membesar
        val content = findViewById<android.view.View>(R.id.splashContent)
        content.scaleX = 0.85f
        content.scaleY = 0.85f
        content.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(800L)
            .start()

        // Pindah halaman setelah jeda. Hanya berjalan saat aplikasi terlihat di layar.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                delay(SPLASH_DURATION_MS)
                goNext()
            }
        }
    }

    private fun goNext() {
        if (navigated) return
        navigated = true
        // LoginActivity otomatis meneruskan ke halaman utama kalau sesi login masih tersimpan
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}