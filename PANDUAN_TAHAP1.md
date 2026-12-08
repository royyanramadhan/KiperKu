# KiperKu — Tahap 1 (Panduan Pemasangan)

## 1. Menyalin ke proyek Android Studio
Paket aplikasi: `com.kiperku.app` (ubah di `app/build.gradle.kts` → `namespace` & `applicationId` bila Anda memakai nama lain, dan sesuaikan `google-services.json`).

| File dari ZIP | Tujuan |
|---|---|
| `gradle/libs.versions.toml` | menimpa file yang sama di proyek Anda |
| `app/build.gradle.kts` | menimpa modul app |
| `app/src/main/**` | menimpa/menambah ke `app/src/main` |
| `settings.gradle.kts`, `build.gradle.kts` (root) | sama dengan file yang Anda kirim, tidak berubah |
| `gradle.properties` | cukup pastikan `android.useAndroidX=true` ada |
| `firestore.rules` | dipakai di langkah 3 |

Persyaratan: Android Studio terbaru (Koala atau lebih baru), JDK 17, Gradle 8.7+ (sesuai AGP 8.5.2). Setelah menyalin, jalankan **File → Sync Project with Gradle Files**.

## 2. Pasang `google-services.json`
1. Buka [Firebase Console](https://console.firebase.google.com) → **Add project** (mis. `KiperKu`).
2. **Add app → Android**, isi package name `com.kiperku.app`, lalu unduh `google-services.json`.
3. Letakkan di `app/google-services.json` (sejajar dengan `app/build.gradle.kts`, **bukan** di dalam `src`).
4. **Build → Authentication → Get started → Sign-in method → Email/Password → Enable.**
5. **Build → Firestore Database → Create database** (pilih lokasi terdekat, mis. `asia-southeast2`/Jakarta).

## 3. Aturan Firestore
Buka **Firestore Database → Rules**, tempel isi `firestore.rules`, lalu **Publish**:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```
Aturan ini sudah aman untuk pengujian: tiap pengguna hanya bisa membaca/menulis datanya sendiri (`users/{uid}/...`).

## 4. Struktur data
- `users/{uid}/profile/main` → `fullName, heightCm, weightKg, position, dominantFoot`
- `users/{uid}/matches/{matchId}` → `opponent, tournament, date (YYYY-MM-DD), teamScore, opponentScore, saves, goalsConceded, shotsOnTarget, notes, createdAt`

Tidak perlu membuat indeks Firestore (pengurutan dilakukan di aplikasi).

## 5. Skenario uji cepat
1. Daftar akun baru → otomatis masuk ke Beranda (empty state, statistik 0).
2. Tab Profil → isi data → Simpan → kembali ke Beranda: sapaan memakai nama depan.
3. Tab Pertandingan → Tambah. Coba `saves + kebobolan > tembakan` → muncul pesan error.
4. Tambah/ubah/hapus pertandingan → statistik Beranda ikut berubah otomatis.
5. Putar layar di setiap tab (data & form tetap), matikan internet (banner offline muncul), lalu Logout → kembali ke Login; buka ulang aplikasi saat masih login → langsung ke Beranda.

## 6. Catatan teknis
- MVVM: `ViewModel` + `StateFlow` + `Repository`; Firestore dibaca realtime lewat snapshot listener (`callbackFlow`).
- Penulisan saat offline: Firestore menyimpan lokal dan menyinkronkan saat online; aplikasi menampilkan pesan informatif (batas tunggu 7 detik) alih-alih menggantung.
- Tab Latihan hanya placeholder; struktur paket siap untuk Tahap 2 (tambahkan `TrainingRecord`, `TrainingRepository`, `TrainingViewModel`).
