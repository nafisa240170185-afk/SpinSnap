package com.example.spinsnap

import android.Manifest
import android.app.Activity
import android.content.DialogInterface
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
import com.bumptech.glide.Glide
import com.example.spinsnap.databinding.ActivityCaptureMomentBinding
import com.example.spinsnap.databinding.DialogCityInputBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File

class CaptureMomentActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SPIN_RESULT = "extra_spin_result"
        const val EXTRA_MOMENT_ID = "extra_moment_id"

        private const val KEY_SPIN = "state_spin"
        private const val KEY_PHOTO = "state_photo"
        private const val KEY_DATE = "state_date"
        private const val KEY_WEATHER = "state_weather"
        private const val KEY_TEMP = "state_temp"
        private const val KEY_MUSIC = "state_music"
        private const val KEY_ARTIST = "state_artist"
        private const val KEY_PREVIEW = "state_preview"
    }

    private lateinit var binding: ActivityCaptureMomentBinding
    private lateinit var dao: MomentDao
    private val uid: String get() = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private var editingMoment: Moment? = null
    private var spinResult: String? = null
    private var photoPath: String? = null
    private var dateMillis: Long = System.currentTimeMillis()
    private var weatherDesc: String? = null
    private var temperature: Double? = null
    private var musicTitle: String? = null
    private var musicArtist: String? = null
    private var musicPreview: String? = null

    private var restored = false
    private var saving = false
    private var importing = false
    private var weatherLoading = false
    private var savedOk = false

    // Kamera di dalam aplikasi (CameraActivity)
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uriString = result.data?.getStringExtra(CameraActivity.EXTRA_PHOTO_URI)
        if (result.resultCode == Activity.RESULT_OK && uriString != null) {
            val uri = Uri.parse(uriString)
            val temp = uri.path?.let { File(it) }
            importPhoto(uri, temp)
        }
    }

    // Hasil galeri (Photo Picker)
    private val pickMedia = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) importPhoto(uri, null)
    }

    // Hasil pencarian musik
    private val musicLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            musicTitle = result.data?.getStringExtra(MusicSearchActivity.EXTRA_TITLE)
            musicArtist = result.data?.getStringExtra(MusicSearchActivity.EXTRA_ARTIST)
            musicPreview = result.data?.getStringExtra(MusicSearchActivity.EXTRA_PREVIEW)
            updateMusicUi()
        }
    }

    // Izin lokasi untuk cuaca
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            fetchWeatherByLocation()
        } else {
            toast("Izin lokasi ditolak. Masukkan nama kota secara manual.")
            showCityDialog()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityCaptureMomentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        dao = AppDatabase.get(this).momentDao()

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPickSpin.setOnClickListener { pickFromWheel() }
        binding.btnClearSpin.setOnClickListener {
            spinResult = null
            updateSpinUi()
        }
        binding.btnTakePhoto.setOnClickListener { openCamera() }
        binding.btnPickGallery.setOnClickListener { openGallery() }
        binding.btnRemovePhoto.setOnClickListener { replacePhoto(null) }

        binding.btnMyLocation.setOnClickListener { useMyLocation() }
        binding.btnCity.setOnClickListener { if (!weatherLoading) showCityDialog() }
        binding.btnClearWeather.setOnClickListener {
            weatherDesc = null
            temperature = null
            updateWeatherUi()
        }

        binding.btnPickMusic.setOnClickListener {
            musicLauncher.launch(Intent(this, MusicSearchActivity::class.java))
        }
        binding.btnClearMusic.setOnClickListener {
            musicTitle = null
            musicArtist = null
            musicPreview = null
            updateMusicUi()
        }

        binding.btnSave.setOnClickListener { save() }

        val momentId = intent.getLongExtra(EXTRA_MOMENT_ID, -1L)

        if (savedInstanceState != null) {
            // Layar diputar / activity dibuat ulang: pulihkan pilihan yang belum disimpan
            restored = true
            spinResult = savedInstanceState.getString(KEY_SPIN)
            photoPath = savedInstanceState.getString(KEY_PHOTO)
            dateMillis = savedInstanceState.getLong(KEY_DATE, dateMillis)
            weatherDesc = savedInstanceState.getString(KEY_WEATHER)
            temperature = if (savedInstanceState.containsKey(KEY_TEMP)) {
                savedInstanceState.getDouble(KEY_TEMP)
            } else {
                null
            }
            musicTitle = savedInstanceState.getString(KEY_MUSIC)
            musicArtist = savedInstanceState.getString(KEY_ARTIST)
            musicPreview = savedInstanceState.getString(KEY_PREVIEW)
        } else if (momentId == -1L) {
            spinResult = intent.getStringExtra(EXTRA_SPIN_RESULT)?.takeIf { it.isNotBlank() }
        }

        updateSpinUi()
        updateDateUi()
        updatePhotoUi()
        updateWeatherUi()
        updateMusicUi()

        if (momentId != -1L) loadForEdit(momentId)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_SPIN, spinResult)
        outState.putString(KEY_PHOTO, photoPath)
        outState.putLong(KEY_DATE, dateMillis)
        outState.putString(KEY_WEATHER, weatherDesc)
        temperature?.let { outState.putDouble(KEY_TEMP, it) }
        outState.putString(KEY_MUSIC, musicTitle)
        outState.putString(KEY_ARTIST, musicArtist)
        outState.putString(KEY_PREVIEW, musicPreview)
    }

    override fun onDestroy() {
        // Keluar tanpa menyimpan: hapus foto baru yang sempat dibuat di sesi ini
        if (isFinishing && !savedOk) {
            val current = photoPath
            if (current != null && current != editingMoment?.photoPath) {
                PhotoHelper.delete(current)
            }
        }
        super.onDestroy()
    }

    // ---------- Mode edit ----------

    private fun loadForEdit(id: Long) {
        lifecycleScope.launch {
            val moment = dao.getById(id, uid)
            if (moment == null) {
                toast("Momen tidak ditemukan")
                finish()
                return@launch
            }
            editingMoment = moment
            binding.tvHeader.text = "Edit Moment ✏️"
            binding.btnSave.text = "Update Moment"

            if (!restored) {
                spinResult = moment.spinResult
                photoPath = moment.photoPath
                dateMillis = moment.date
                weatherDesc = moment.weather
                temperature = moment.temperature
                musicTitle = moment.music
                musicArtist = moment.artist
                musicPreview = moment.previewUrl
                binding.etTitle.setText(moment.title)
                binding.etCaption.setText(moment.caption)
                updateSpinUi()
                updateDateUi()
                updatePhotoUi()
                updateWeatherUi()
                updateMusicUi()
            }
        }
    }

    // ---------- Foto ----------

    private fun openCamera() {
        if (importing) return
        cameraLauncher.launch(Intent(this, CameraActivity::class.java))
    }

    private fun openGallery() {
        if (importing) return
        try {
            pickMedia.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (e: Exception) {
            toast("Tidak bisa membuka galeri di perangkat ini")
        }
    }

    private fun importPhoto(source: Uri, tempToDelete: File?) {
        lifecycleScope.launch {
            setImporting(true)
            val path = PhotoHelper.importPhoto(this@CaptureMomentActivity, source)
            tempToDelete?.delete()
            setImporting(false)
            if (path == null) {
                toast("Gagal memuat foto. Coba lagi ya.")
            } else {
                replacePhoto(path)
            }
        }
    }

    /** Mengganti foto aktif. Foto baru sesi ini yang digantikan langsung dihapus. */
    private fun replacePhoto(newPath: String?) {
        val old = photoPath
        if (old != null && old != newPath && old != editingMoment?.photoPath) {
            PhotoHelper.delete(old)
        }
        photoPath = newPath
        updatePhotoUi()
    }

    private fun setImporting(value: Boolean) {
        importing = value
        binding.progressPhoto.visibility = if (value) View.VISIBLE else View.GONE
        binding.btnTakePhoto.isEnabled = !value
        binding.btnPickGallery.isEnabled = !value
        binding.btnRemovePhoto.isEnabled = !value
        binding.btnSave.isEnabled = !value && !saving
    }

    private fun updatePhotoUi() {
        val path = photoPath
        if (PhotoHelper.exists(path)) {
            binding.ivPreview.visibility = View.VISIBLE
            binding.layoutPhotoEmpty.visibility = View.GONE
            binding.btnRemovePhoto.visibility = View.VISIBLE
            Glide.with(this).load(File(path!!)).centerCrop().into(binding.ivPreview)
        } else {
            Glide.with(this).clear(binding.ivPreview)
            binding.ivPreview.visibility = View.GONE
            binding.layoutPhotoEmpty.visibility = View.VISIBLE
            binding.btnRemovePhoto.visibility = View.GONE
        }
        binding.tvFormError.visibility = View.GONE
    }

    // ---------- Hasil spin dan tanggal ----------

    private fun updateSpinUi() {
        val result = spinResult
        binding.tvSpinResult.text = result ?: "Belum ada hasil spin"
        binding.btnClearSpin.isEnabled = result != null
        binding.tvFormError.visibility = View.GONE
    }

    private fun updateDateUi() {
        binding.tvDate.text = "📅 ${Formatters.date(dateMillis)}"
    }

    private fun pickFromWheel() {
        lifecycleScope.launch {
            val labels = AppDatabase.get(this@CaptureMomentActivity)
                .spinOptionDao()
                .observeAll(uid)
                .first()
                .map { it.label }

            if (labels.isEmpty()) {
                toast("Roda masih kosong. Tambah pilihan dulu di tab Spin.")
                return@launch
            }

            MaterialAlertDialogBuilder(this@CaptureMomentActivity)
                .setTitle("Pilih dari roda")
                .setItems(labels.toTypedArray()) { _, which ->
                    spinResult = labels[which]
                    updateSpinUi()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    // ---------- Cuaca ----------

    private fun updateWeatherUi() {
        val hasWeather = weatherDesc != null || temperature != null
        binding.tvWeather.text = Formatters.weatherText(weatherDesc, temperature)
        binding.btnClearWeather.visibility = if (hasWeather) View.VISIBLE else View.GONE
    }

    private fun setWeatherLoading(loading: Boolean) {
        weatherLoading = loading
        binding.progressWeather.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnMyLocation.isEnabled = !loading
        binding.btnCity.isEnabled = !loading
        binding.btnClearWeather.isEnabled = !loading
    }

    private fun applyWeather(info: WeatherInfo) {
        weatherDesc = info.description
        temperature = info.temperature
        updateWeatherUi()
        val place = info.placeName ?: "lokasimu"
        toast("Cuaca di $place berhasil diambil ☀️")
    }

    private fun useMyLocation() {
        if (weatherLoading) return
        if (LocationHelper.hasPermission(this)) {
            fetchWeatherByLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun fetchWeatherByLocation() {
        if (weatherLoading) return
        lifecycleScope.launch {
            setWeatherLoading(true)
            try {
                val location = LocationHelper.currentLocation(this@CaptureMomentActivity)
                if (location == null) {
                    toast("Lokasi tidak ditemukan. Aktifkan GPS atau cari kota manual.")
                    showCityDialog()
                    return@launch
                }
                val info = WeatherRepository.byCoordinates(location.latitude, location.longitude)
                applyWeather(info)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(NetworkErrors.message(e))
            } finally {
                setWeatherLoading(false)
            }
        }
    }

    private fun showCityDialog() {
        val db = DialogCityInputBinding.inflate(layoutInflater)

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Cari cuaca berdasarkan kota")
            .setView(db.root)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Cari", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val city = db.etCity.text.toString().trim()
                if (city.length < 3) {
                    db.tilCity.error = "Ketik minimal 3 huruf"
                } else {
                    dialog.dismiss()
                    fetchWeatherByCity(city)
                }
            }
        }
        dialog.show()
    }

    private fun fetchWeatherByCity(city: String) {
        if (weatherLoading) return
        lifecycleScope.launch {
            setWeatherLoading(true)
            try {
                val info = WeatherRepository.byCity(city)
                if (info == null) {
                    toast("Kota \"$city\" tidak ditemukan. Coba ejaan lain.")
                } else {
                    applyWeather(info)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                toast(NetworkErrors.message(e))
            } finally {
                setWeatherLoading(false)
            }
        }
    }

    // ---------- Musik ----------

    private fun updateMusicUi() {
        val hasMusic = !musicTitle.isNullOrBlank()
        binding.tvMusic.text = Formatters.musicText(musicTitle, musicArtist)
        binding.btnClearMusic.isEnabled = hasMusic
    }

    // ---------- Simpan ----------

    private fun save() {
        if (saving || importing) return

        val title = binding.etTitle.text.toString().trim()
        val caption = binding.etCaption.text.toString().trim()

        // Aturan: minimal salah satu dari hasil spin atau foto harus ada
        if (spinResult.isNullOrBlank() && !PhotoHelper.exists(photoPath)) {
            binding.tvFormError.visibility = View.VISIBLE
            return
        }
        binding.tvFormError.visibility = View.GONE

        val finalPhoto = if (PhotoHelper.exists(photoPath)) photoPath else null
        val finalTitle = title.ifEmpty { spinResult ?: "Momen tanpa judul" }
        val finalMusic = musicTitle?.takeIf { it.isNotBlank() }
        val finalArtist = if (finalMusic != null) musicArtist else null
        val finalPreview = if (finalMusic != null) musicPreview else null

        saving = true
        binding.btnSave.isEnabled = false

        lifecycleScope.launch {
            try {
                val old = editingMoment
                if (old == null) {
                    dao.insert(
                        Moment(
                            userId = uid,
                            spinResult = spinResult,
                            photoPath = finalPhoto,
                            title = finalTitle,
                            caption = caption,
                            date = dateMillis,
                            weather = weatherDesc,
                            temperature = temperature,
                            music = finalMusic,
                            artist = finalArtist,
                            previewUrl = finalPreview
                        )
                    )
                } else {
                    dao.update(
                        old.copy(
                            spinResult = spinResult,
                            photoPath = finalPhoto,
                            title = finalTitle,
                            caption = caption,
                            weather = weatherDesc,
                            temperature = temperature,
                            music = finalMusic,
                            artist = finalArtist
                        )
                    )
                    // Foto lama yang sudah diganti atau dihapus tidak diperlukan lagi
                    if (old.photoPath != null && old.photoPath != finalPhoto) {
                        PhotoHelper.delete(old.photoPath)
                    }
                }
                savedOk = true
                toast("Momen tersimpan 💜")
                setResult(Activity.RESULT_OK)
                finish()
            } catch (e: Exception) {
                saving = false
                binding.btnSave.isEnabled = true
                toast("Gagal menyimpan. Coba lagi ya.")
            }
        }
    }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}