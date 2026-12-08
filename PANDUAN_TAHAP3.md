# KiperKu — Tahap 3 (Penempatan File, Uji, dan Deployment)

## 1. Menempatkan file
Isi ZIP ditempatkan di proyek Anda yang sudah jalan (bukan dibuka sebagai proyek baru).

| Dari ZIP | Ke proyek Anda | Tindakan |
|---|---|---|
| `app/src/main/**` | `app/src/main/` | Replace semua |
| `app/src/test/**` | `app/src/test/` | Salin (folder baru) |
| `app/build.gradle.kts` | `app/build.gradle.kts` | Replace |
| `gradle/libs.versions.toml` | `gradle/libs.versions.toml` | Replace |
| `.gitignore`, `README.md`, `keystore.properties.example`, `PENJELASAN_KODE.md`, `PANDUAN_TAHAP3.md` | folder root proyek | Salin |

Lalu: **File > Sync Project with Gradle Files**, **Build > Clean Project**, dan **Run**. Sync membutuhkan internet karena ada dependensi baru (WorkManager, JUnit).

## 2. Yang berubah di Tahap 3
- Semua teks pesan (error, validasi, notifikasi) dipindahkan ke `strings.xml` memakai `UiText`.
- **Pengaturan** (Profil > Pengaturan Aplikasi): mode gelap, pengingat latihan harian (WorkManager + izin notifikasi runtime), tombol notifikasi uji.
- Tombol back dari tab lain kembali ke Beranda dulu.
- 7 file unit test; konfigurasi signing release; `.gitignore`; README.

## 3. Menjalankan unit test
Klik kanan folder `app/src/test` lalu **Run Tests**, atau jalankan `./gradlew testDebugUnitTest`. Semua test seharusnya hijau.

## 4. Skenario uji fitur baru
1. **Mode gelap**: Profil > Pengaturan Aplikasi > aktifkan; seluruh halaman berubah. Tutup dan buka lagi: pilihan tetap.
2. **Notifikasi**: tekan *Kirim notifikasi uji*. Di Android 13+ akan muncul dialog izin. **Izinkan**: notifikasi muncul. **Tolak**: muncul pesan, aplikasi tetap normal.
3. **Pengingat**: aktifkan switch, pilih waktu. Notifikasi harian bisa terlambat beberapa menit karena sistem; untuk demo gunakan tombol uji.
4. **Back**: buka tab Profil lalu tekan back, maka kembali ke Beranda; tekan back lagi untuk keluar.

## 5. Build signed APK
**A. Buat keystore (sekali saja)** di Android Studio: *Build > Generate Signed App Bundle / APK > APK > Create new...*, atau lewat terminal:
```
keytool -genkeypair -v -keystore kiperku-release.jks -alias kiperku -keyalg RSA -keysize 2048 -validity 10000
```
Simpan file `.jks` dan password Anda dengan aman. **Jika hilang, aplikasi tidak bisa diperbarui dengan tanda tangan yang sama.**

**B. Hubungkan ke Gradle**: letakkan `kiperku-release.jks` di folder root proyek, salin `keystore.properties.example` menjadi `keystore.properties`, lalu isi password Anda. File ini sudah masuk `.gitignore`.

**C. Build**: `./gradlew assembleRelease` (di Windows: `gradlew.bat assembleRelease`). Hasilnya `app/build/outputs/apk/release/app-release.apk`. Pasang di HP lain dan uji: daftar, tambah data, logout, login.

## 6. Distribusi (pilih salah satu)
**GitHub Releases**: di repo, buka *Releases > Draft a new release*, isi tag `v1.0`, unggah `app-release.apk` pada Assets, lalu *Publish*. Link unduh ada di halaman release itu.

**Firebase App Distribution**: Console Firebase > *Release & Monitor > App Distribution > Get started*, unggah APK, tambahkan email penguji (atau dosen), lalu *Distribute*. Penguji menerima tautan untuk memasang.

Setelah itu **uji tautan dari HP lain** sebelum dikumpulkan.

## 7. Git: commit bertahap (soal meminta riwayat commit)
Contoh urutan: `Setup proyek dan dependensi`, `Autentikasi login dan register`, `CRUD pertandingan`, `Beranda dan statistik`, `Profil`, `CRUD latihan`, `Pencarian dan filter`, `Detail dan riwayat performa`, `Foto profil dan izin`, `Dark mode dan notifikasi`, `Unit test dan signing`.
```
git init
git add .
git commit -m "Pesan commit"
git branch -M main
git remote add origin <URL-REPO>
git push -u origin main
```

## 8. Isi laporan singkat (checklist)
Deskripsi aplikasi; desain UI (wireframe atau screenshot); struktur data (ERD di `README.md`); screenshot tiap fitur; arsitektur MVVM; tantangan dan solusi; link GitHub dan APK.
