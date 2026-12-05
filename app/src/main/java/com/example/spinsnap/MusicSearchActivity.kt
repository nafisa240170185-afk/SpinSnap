package com.example.spinsnap

import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.spinsnap.databinding.ActivityMusicSearchBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MusicSearchActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TITLE = "extra_music_title"
        const val EXTRA_ARTIST = "extra_music_artist"
        const val EXTRA_PREVIEW = "extra_music_preview"
    }

    private lateinit var binding: ActivityMusicSearchBinding
    private lateinit var adapter: TrackAdapter

    private var player: MediaPlayer? = null
    private var playingId: Long? = null
    private var searchJob: Job? = null
    private var lastQuery: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMusicSearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        adapter = TrackAdapter(
            onSelect = { selectTrack(it) },
            onTogglePlay = { togglePreview(it) }
        )
        binding.rvTracks.adapter = adapter

        binding.tvBack.setOnClickListener { finish() }
        binding.btnSearch.setOnClickListener { search() }
        binding.btnRetry.setOnClickListener {
            binding.etSearch.setText(lastQuery)
            search()
        }
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                search()
                true
            } else {
                false
            }
        }

        showMessage(getString(R.string.music_initial), false)
    }

    override fun onStop() {
        stopPreview()
        super.onStop()
    }

    override fun onDestroy() {
        stopPreview()
        super.onDestroy()
    }

    // ---------- Pencarian ----------

    private fun search() {
        val query = binding.etSearch.text.toString().trim()
        if (query.length < 2) {
            binding.tilSearch.error = getString(R.string.music_error_min)
            return
        }
        binding.tilSearch.error = null
        hideKeyboard()
        stopPreview()
        lastQuery = query
        showLoading()

        searchJob?.cancel()
        searchJob = lifecycleScope.launch {
            try {
                val response = ApiClient.itunes.search(query)
                val tracks = response.results.orEmpty().mapNotNull { it.toTrack() }
                adapter.submit(tracks)
                if (tracks.isEmpty()) {
                    showMessage(getString(R.string.music_not_found), false)
                } else {
                    showList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(NetworkErrors.message(this@MusicSearchActivity, e), true)
            }
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(InputMethodManager::class.java)
        imm?.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
    }

    // ---------- Pilih lagu ----------

    private fun selectTrack(track: Track) {
        val data = Intent()
            .putExtra(EXTRA_TITLE, track.title)
            .putExtra(EXTRA_ARTIST, track.artist)
            .putExtra(EXTRA_PREVIEW, track.previewUrl)
        setResult(RESULT_OK, data)
        finish()
    }

    // ---------- Cuplikan 30 detik ----------

    private fun togglePreview(track: Track) {
        if (playingId == track.id) {
            stopPreview()
            return
        }
        stopPreview()

        val url = track.previewUrl
        if (url.isNullOrBlank()) {
            toast(getString(R.string.music_preview_unavailable))
            return
        }

        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            mp.setDataSource(url)
            mp.setOnPreparedListener { it.start() }
            mp.setOnCompletionListener { stopPreview() }
            mp.setOnErrorListener { _, _, _ ->
                stopPreview()
                toast(getString(R.string.music_play_error))
                true
            }
            player = mp
            playingId = track.id
            adapter.setPlaying(track.id)
            mp.prepareAsync()
        } catch (e: Exception) {
            stopPreview()
            toast(getString(R.string.music_play_failed))
        }
    }

    private fun stopPreview() {
        val mp = player
        player = null
        playingId = null
        if (mp != null) {
            runCatching { mp.stop() }
            runCatching { mp.release() }
        }
        adapter.setPlaying(null)
    }

    // ---------- Tampilan state ----------

    private fun showLoading() {
        binding.progressSearch.visibility = View.VISIBLE
        binding.rvTracks.visibility = View.GONE
        binding.layoutState.visibility = View.GONE
    }

    private fun showList() {
        binding.progressSearch.visibility = View.GONE
        binding.layoutState.visibility = View.GONE
        binding.rvTracks.visibility = View.VISIBLE
    }

    private fun showMessage(message: String, withRetry: Boolean) {
        binding.progressSearch.visibility = View.GONE
        binding.rvTracks.visibility = View.GONE
        binding.layoutState.visibility = View.VISIBLE
        binding.tvState.text = message
        binding.btnRetry.visibility = if (withRetry) View.VISIBLE else View.GONE
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}