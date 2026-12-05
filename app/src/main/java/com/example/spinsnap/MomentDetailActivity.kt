package com.example.spinsnap

import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.spinsnap.databinding.ActivityMomentDetailBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

class MomentDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MOMENT_ID = "extra_moment_id"
    }

    private lateinit var binding: ActivityMomentDetailBinding
    private lateinit var dao: MomentDao
    private val uid: String get() = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private var momentId: Long = -1L
    private var moment: Moment? = null

    // Pemutar musik
    private var player: MediaPlayer? = null
    private var musicJob: Job? = null
    private var musicLoading = false
    private var userPaused = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMomentDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        momentId = intent.getLongExtra(EXTRA_MOMENT_ID, -1L)
        if (momentId == -1L) {
            finish()
            return
        }

        dao = AppDatabase.get(this).momentDao()

        binding.tvBack.setOnClickListener { finish() }

        binding.btnEdit.setOnClickListener {
            val intent = Intent(this, CaptureMomentActivity::class.java)
                .putExtra(CaptureMomentActivity.EXTRA_MOMENT_ID, momentId)
            startActivity(intent)
        }

        binding.btnDelete.setOnClickListener { confirmDelete() }

        
        // Ketuk foto: buka layar penuh (zoom dan simpan ke galeri)
        binding.ivPhoto.setOnClickListener {
            val photo = moment?.photoPath
            if (PhotoHelper.exists(photo)) {
                startActivity(
                    Intent(this, PhotoViewerActivity::class.java)
                        .putExtra(PhotoViewerActivity.EXTRA_PATH, photo)
                )
            }
        }

        binding.btnMusicPlay.setOnClickListener {
            if (player != null || musicLoading) {
                userPaused = true
                stopMusic()
            } else {
                userPaused = false
                moment?.let { startMusic(it) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (momentId != -1L) load()
    }

    override fun onStop() {
        stopMusic()
        super.onStop()
    }

    override fun onDestroy() {
        stopMusic()
        super.onDestroy()
    }

    private fun load() {
        lifecycleScope.launch {
            val m = dao.getById(momentId, uid)
            if (m == null) {
                finish()
                return@launch
            }
            moment = m
            bind(m)
        }
    }

    private fun weatherEmoji(desc: String?): String {
        val d = desc?.lowercase().orEmpty()
        return when {
            d.isEmpty() -> "🌡️"
            d.contains("petir") -> "⛈️"
            d.contains("salju") -> "❄️"
            d.contains("deras") || d.contains("lebat") -> "🌧️"
            d.contains("singkat") || d.contains("gerimis") -> "🌦️"
            d.contains("hujan") -> "🌧️"
            d.contains("kabut") -> "🌫️"
            d.contains("mendung") -> "☁️"
            d.contains("berawan sebagian") -> "⛅"
            d.contains("cerah berawan") -> "🌤️"
            d.contains("cerah") -> "☀️"
            else -> "🌡️"
        }
    }

    private fun bind(m: Moment) {
        val label = Formatters.primaryLabel(m)

        binding.tvTitle.text = m.title
        binding.tvDate.text = getString(R.string.detail_date, Formatters.date(m.date))

        // Cuaca
        binding.tvWeatherIcon.text = weatherEmoji(m.weather)
        binding.tvTemperature.text = m.temperature?.let {
            getString(R.string.detail_temp, it.roundToInt())
        } ?: getString(R.string.detail_temp_unknown)
        binding.tvWeatherDesc.text = m.weather?.takeIf { it.isNotBlank() }
            ?: getString(R.string.detail_weather_none)

        // Hasil spin
        binding.tvSpinValue.text = m.spinResult?.takeIf { it.isNotBlank() }
            ?: getString(R.string.detail_spin_none)

        // Musik
        val musicTitle = m.music?.takeIf { it.isNotBlank() }
        val musicArtist = m.artist?.takeIf { it.isNotBlank() }
        binding.tvMusicTitle.text = musicTitle ?: getString(R.string.detail_music_none)
        if (musicTitle != null && musicArtist != null) {
            binding.tvMusicArtist.visibility = View.VISIBLE
            binding.tvMusicArtist.text = musicArtist
        } else {
            binding.tvMusicArtist.visibility = View.GONE
        }

        // Caption
        if (m.caption.isBlank()) {
            binding.tvCaption.text = getString(R.string.detail_caption_none)
        } else {
            binding.tvCaption.text = getString(R.string.detail_caption_quoted, m.caption)
        }

        // Foto
        val path = m.photoPath
        if (path != null && File(path).exists()) {
            binding.framePhoto.setBackgroundColor(0)
            binding.ivPhoto.visibility = View.VISIBLE
            binding.tvPlaceholder.visibility = View.GONE
            Glide.with(this).load(File(path)).fitCenter().into(binding.ivPhoto)
        } else {
            binding.framePhoto.setBackgroundColor(WheelView.colorFor((m.id % 6).toInt()))
            Glide.with(this).clear(binding.ivPhoto)
            binding.ivPhoto.visibility = View.GONE
            binding.tvPlaceholder.visibility = View.VISIBLE
            binding.tvPlaceholder.text = label
        }

        // Tombol putar hanya muncul kalau momen punya musik, lalu putar otomatis
        val hasMusic = musicTitle != null
        binding.flMusicPlay.visibility = if (hasMusic) View.VISIBLE else View.GONE
        if (!hasMusic) {
            stopMusic()
        } else if (!userPaused) {
            startMusic(m)
        }
        updateMusicButton()
    }

    // ---------- Musik ----------

    private fun startMusic(m: Moment) {
        if (m.music.isNullOrBlank() || player != null || musicLoading) return

        musicLoading = true
        updateMusicButton()

        musicJob?.cancel()
        musicJob = lifecycleScope.launch {
            try {
                var url = m.previewUrl?.takeIf { it.isNotBlank() }
                if (url == null) {
                    // Momen lama belum punya alamat cuplikan: cari di iTunes lalu simpan
                    url = findPreviewUrl(m)
                    if (url != null) {
                        val updated = m.copy(previewUrl = url)
                        dao.update(updated)
                        moment = updated
                    }
                }
                if (url == null) {
                    musicLoading = false
                    updateMusicButton()
                    toast(getString(R.string.detail_music_not_found))
                    return@launch
                }
                play(url)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                musicLoading = false
                updateMusicButton()
                toast(NetworkErrors.message(this@MomentDetailActivity, e))
            }
        }
    }

    private suspend fun findPreviewUrl(m: Moment): String? {
        val title = m.music ?: return null
        val artist = m.artist
        val term = listOfNotNull(title, artist).joinToString(" ")

        val tracks = ApiClient.itunes.search(term, limit = 10)
            .results.orEmpty()
            .mapNotNull { it.toTrack() }
            .filter { !it.previewUrl.isNullOrBlank() }

        val best = tracks.firstOrNull {
            it.title.equals(title, ignoreCase = true) &&
                (artist == null || it.artist.equals(artist, ignoreCase = true))
        } ?: tracks.firstOrNull { it.title.equals(title, ignoreCase = true) }
            ?: tracks.firstOrNull()

        return best?.previewUrl
    }

    private fun play(url: String) {
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(url)
            mp.setOnPreparedListener {
                musicLoading = false
                it.start()
                updateMusicButton()
            }
            mp.setOnCompletionListener { stopMusic() }
            mp.setOnErrorListener { _, _, _ ->
                stopMusic()
                toast(getString(R.string.detail_music_error_play))
                true
            }
            player = mp
            mp.prepareAsync()
        } catch (e: Exception) {
            runCatching { mp.release() }
            player = null
            musicLoading = false
            updateMusicButton()
            toast(getString(R.string.detail_music_error))
        }
    }

    private fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        val mp = player
        player = null
        musicLoading = false
        if (mp != null) {
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        updateMusicButton()
    }

    private fun updateMusicButton() {
        binding.progressMusic.visibility = if (musicLoading) View.VISIBLE else View.GONE
        if (musicLoading) {
            binding.btnMusicPlay.setImageDrawable(null)
        } else {
            val playing = player != null
            binding.btnMusicPlay.setImageResource(
                if (playing) R.drawable.ic_pause else R.drawable.ic_play
            )
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    // ---------- Hapus ----------

    private fun confirmDelete() {
        val m = moment ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.detail_delete_title)
            .setMessage(R.string.detail_delete_message)
            .setNegativeButton(R.string.action_cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                lifecycleScope.launch {
                    try {
                        stopMusic()
                        dao.delete(m)
                        PhotoHelper.delete(m.photoPath)
                        toast(getString(R.string.detail_deleted))
                        finish()
                    } catch (e: Exception) {
                        toast(getString(R.string.toast_delete_failed))
                    }
                }
            }
            .show()
    }
}