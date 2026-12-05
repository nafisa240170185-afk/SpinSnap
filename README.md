# SpinSnap

**Spin It, Capture It, Keep the Memory!**

SpinSnap adalah aplikasi Android interaktif untuk membuat Spin Wheel pilihan sendiri,
lalu mengabadikan hasilnya menjadi koleksi momen berupa foto, musik, tanggal, dan cuaca.

Dibuat untuk UAS Mobile Programming (Kotlin + XML Native Android).

## Fitur

- Login dan registrasi (Firebase Authentication), sesi tersimpan, logout
- Spin Wheel: tambah, edit, hapus pilihan, roda berputar dengan hasil acak
- Momen: tambah, lihat, ubah, hapus (Room Database), terpisah per akun
- Kamera di dalam aplikasi dan pemilihan foto dari galeri
- Cuaca otomatis (lokasi) atau manual (nama kota) lewat Open-Meteo
- Pencarian musik lewat iTunes Search API, dengan cuplikan 30 detik
- Pencarian momen, halaman detail, edit profil dan foto profil

## Teknologi

Kotlin, XML Layout, Material Design 3, Room, Firebase Authentication, Retrofit,
CameraX, Glide, Coroutines.

## Cara menjalankan dari kode

1. Clone repository ini.
2. Buat proyek Firebase, aktifkan **Authentication → Email/Password**, lalu daftarkan
   aplikasi Android dengan package name `com.example.spinsnap`.
3. Unduh `google-services.json` dan letakkan di folder `app/`
   (file ini tidak disertakan di repository).
4. Buat file `local.properties` di root proyek berisi lokasi Android SDK, contoh:
   `sdk.dir=D\:\\Android\\Sdk`
5. Jalankan `.\gradlew assembleDebug`.

Kebutuhan: JDK 17, Android SDK Platform 35.

## Unduh APK

Lihat bagian **Releases** di repository ini.

## Pengembang

Nafisa Azahra Salsabila