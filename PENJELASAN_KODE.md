# Panduan Menjelaskan Kode KiperKu (untuk demo dan tanya jawab)

## 1. Rubrik, bukti, dan file

| Ketentuan soal | Bukti di aplikasi | File utama |
|---|---|---|
| Registrasi, login, sesi, logout, pesan error | Firebase Auth; sesi tersimpan otomatis oleh SDK | `AuthRepository`, `AuthViewModel`, `LoginActivity`, `RegisterActivity`, `ErrorMapper` |
| CRUD + data persisten | Firestore `users/{uid}/matches` dan `trainings` | `MatchRepository`, `TrainingRepository`, `*FormActivity`, `*Adapter` |
| Pencarian/filter + pesan kosong | `SearchView`, chip turnamen, rentang tanggal | `MatchFilter`, `MatchViewModel`, `MatchFragment` |
| Detail, 3+ layar, BottomNav, back, rotasi | 12 layar; state di ViewModel | `MainActivity`, `MatchDetailActivity`, `TrainingDetailActivity` |
| Integrasi perangkat + izin runtime | Galeri (foto profil) dan notifikasi terjadwal | `ProfileFragment`, `ImageUtils`, `SettingsActivity`, `reminder/*` |
| Material, state, strings.xml | Tema M3 terang/gelap; `UiText` | `res/values*`, `UiText`, `Resource` |
| Validasi dan stabilitas | Validator murni + unit test | `Validators.kt`, `TrainingValidator.kt`, `app/src/test` |
| Signed APK | `signingConfigs` membaca `keystore.properties` | `app/build.gradle.kts` |

## 2. Arsitektur MVVM dalam satu kalimat
**UI** (Activity/Fragment) hanya menampilkan state dan meneruskan aksi pengguna, **ViewModel** menyimpan state (selamat dari rotasi), dan **Repository** satu-satunya yang bicara dengan Firebase.

## 3. Contoh alur: menambah pertandingan
1. `MatchFormActivity.submit()` mengumpulkan input mentah menjadi `MatchFormInput`.
2. `MatchValidator.validate()` memeriksa kolom kosong, angka negatif, format tanggal, dan aturan `saves + goalsConceded <= shotsOnTarget`. Hasilnya error per kolom atau `MatchRecord`.
3. Bila valid, `MatchFormViewModel.save()` menjalankan coroutine yang memanggil `MatchRepository.saveMatch()` dan mengubah `SaveState` menjadi Saving, lalu Saved atau Error.
4. Repository menulis ke `users/{uid}/matches/{id}` di Firestore.
5. `MatchRepository.observeMatches()` memakai snapshot listener dalam `callbackFlow`, jadi daftar dan statistik Beranda **otomatis** berubah tanpa refresh.
6. `MatchViewModel` menggabungkan daftar dengan filter (`combine`) menjadi `MatchListUi` (Loading, Error, Empty, NoResults, Content). Fragment hanya menampilkan state itu.

## 4. Konsep yang sebaiknya Anda kuasai
- **StateFlow dan ViewModel**: state tidak hilang saat layar diputar, karena ViewModel tidak ikut dibuat ulang bersama Activity.
- **`activityViewModels()`**: Beranda dan Pertandingan berbagi satu `MatchViewModel`, sehingga statistik selalu sinkron dengan daftar.
- **`callbackFlow` + snapshot listener**: mengubah listener Firebase menjadi Flow dan melepasnya di `awaitClose`.
- **`Resource` dan `UiText`**: `Resource` = Loading/Success/Error. `UiText` membawa id string dari ViewModel tanpa Context, sehingga semua teks tetap di `strings.xml`.
- **Offline**: Firestore menyimpan cache lokal; `awaitOrQueue` memberi batas 7 detik agar UI tidak menggantung dan menampilkan pesan.
- **Keamanan data**: `firestore.rules` hanya mengizinkan akses bila `request.auth.uid == uid` pada path.
- **Izin runtime**: cek izin, jika belum ada maka minta (dengan penjelasan bila pernah ditolak), jika ditolak beri pesan atau arahkan ke Pengaturan, dan aplikasi tidak crash.
- **Foto profil**: gambar diperkecil (320 px), dikompres JPEG, lalu di-Base64 dan disimpan di dokumen profil. Alasannya Firebase Storage kini berbayar.
- **WorkManager**: pengingat harian tetap berjalan setelah aplikasi ditutup atau perangkat restart. Waktu tepatnya bisa digeser sistem untuk hemat baterai.
- **Dark mode**: tema DayNight, warna di `values/colors.xml` dan `values-night/colors.xml`, pilihan disimpan di SharedPreferences.

## 5. Kemungkinan pertanyaan dosen
- *Mengapa Firestore, bukan Room?* Data per pengguna harus tersinkron antar perangkat; Firestore juga punya cache offline.
- *Bagaimana data tiap pengguna terpisah?* Path `users/{uid}/...` ditambah aturan keamanan berbasis uid.
- *Apa yang terjadi saat layar diputar?* ViewModel bertahan; field form dipulihkan sistem; pencarian dan filter ada di ViewModel.
- *Bagaimana statistik dihitung?* `StatsCalculator`, murni dari daftar pertandingan, bukan input manual.
- *Bagaimana Anda menangani jaringan buruk?* `ErrorMapper` menerjemahkan exception menjadi pesan, `Resource.Error` menampilkan error state dengan tombol Coba Lagi, dan banner offline tampil.
- *Mengapa ada unit test?* Logika bisnis (validasi, statistik, filter, tren) dipisah dari UI sehingga bisa dites tanpa emulator.
- *Bagian mana yang paling sulit?* Siapkan jawaban jujur dari pengalaman Anda sendiri.

## 6. Tips demo (3–5 menit)
1. Daftar akun baru lalu isi profil (dengan foto).
2. Tambah pertandingan; tunjukkan error validasi (`saves + kebobolan > tembakan`); Beranda berubah otomatis.
3. Cari dan filter pertandingan, lalu tampilkan hasil kosong.
4. Buka detail dan Riwayat Performa (ganti metrik).
5. Tambah latihan, buka detail, edit, hapus dengan konfirmasi.
6. Pengaturan: mode gelap dan notifikasi uji. Logout lalu login lagi untuk menunjukkan data persisten.
