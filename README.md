# KiperKu — Your Personal Goalkeeper Journal

Aplikasi Android untuk penjaga gawang futsal: mencatat latihan, riwayat pertandingan, dan memantau perkembangan performa.
Proyek UAS Mobile Programming (individu).

## Fitur
- **Autentikasi** Firebase (email dan password): daftar, login, sesi tersimpan, logout, pesan error yang jelas.
- **CRUD Pertandingan** dan **CRUD Latihan** (6 kategori) dengan Cloud Firestore, terisolasi per pengguna.
- **Pencarian dan filter** pertandingan (nama lawan, turnamen, rentang tanggal) dengan empty state.
- **Halaman detail** pertandingan dan latihan, serta **riwayat perkembangan performa** (grafik tren).
- **Beranda** dengan statistik otomatis (total pertandingan, penyelamatan, kebobolan, clean sheet, save percentage).
- **Integrasi perangkat**: galeri untuk foto profil dan notifikasi pengingat latihan (keduanya dengan izin runtime).
- **Mode gelap**, state loading/kosong/error, dan validasi seluruh form.

## Teknologi
Kotlin, XML + Material Design 3, ViewBinding, MVVM (`ViewModel` + `Repository`), `StateFlow`, Coroutines,
Firebase Authentication, Cloud Firestore, WorkManager. minSdk 24.

## Struktur proyek
```
app/src/main/java/com/kiperku/app/
├── data/model        MatchRecord, TrainingRecord, GoalkeeperProfile, MatchStats
├── data/repository   AuthRepository, MatchRepository, TrainingRepository, ProfileRepository
├── viewmodel         *ViewModel (state UI, survive rotasi)
├── ui/auth           LoginActivity, RegisterActivity
├── ui/main           MainActivity (BottomNav), Home/Training/Match/Profile Fragment, form, detail, settings
├── ui/widget         TrendChartView (grafik garis buatan sendiri)
├── reminder          WorkManager + notifikasi pengingat
└── utils             validator, StatsCalculator, ErrorMapper, UiText, dll.
```

## Struktur data Firestore
```mermaid
erDiagram
    USER ||--|| PROFILE : "users/{uid}/profile/main"
    USER ||--o{ MATCH : "users/{uid}/matches/{id}"
    USER ||--o{ TRAINING : "users/{uid}/trainings/{id}"
    PROFILE {
        string fullName
        number heightCm
        number weightKg
        string position
        string dominantFoot
        string photoBase64
    }
    MATCH {
        string opponent
        string tournament
        string date
        int teamScore
        int opponentScore
        int saves
        int goalsConceded
        int shotsOnTarget
        string notes
        long createdAt
    }
    TRAINING {
        string title
        string category
        string date
        int durationMinutes
        int intensity
        string notes
        long createdAt
    }
```

## Menjalankan proyek
1. Buat proyek Firebase, tambahkan aplikasi Android dengan package `com.kiperku.app`, lalu letakkan `google-services.json` di `app/`.
2. Aktifkan **Authentication > Email/Password** dan buat database **Firestore**.
3. Publikasikan aturan di `firestore.rules`.
4. Buka di Android Studio, lakukan Sync, lalu Run.
5. Unit test: `./gradlew testDebugUnitTest`.
6. APK release: lihat `PANDUAN_TAHAP3.md`.

## Identitas
- Nama / NIM: _isi_
- Link APK: _isi_
