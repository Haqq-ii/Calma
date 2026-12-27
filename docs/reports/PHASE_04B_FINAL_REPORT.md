# Calma — Foundation Phase 4B

## Tujuan dan batas

Cabang `feat/android-backend-integration`. Aplikasi Android menghubungkan Supabase Auth dan empat operasi Edge yang sudah diterapkan pada Phase 4A. Seluruh data pengujian sintetis. Tidak ada perubahan migrasi, RLS, PAT, Figma, aktivasi instrumen klinis, atau implementasi fitur bisnis Phase 5.

## Konfigurasi anggota

1. Pertahankan `sdk.dir` di `local.properties` pada root. Gabungkan entri kosong dari [template](../../local.properties.example). Periksa `git check-ignore local.properties` sebelum memasukkan nilai.
2. Dari Dashboard proyek yang sesuai, salin hanya **publishable key** ke `calma.dev.publishableKey` atau `calma.test.publishableKey`. Jangan kirim nilainya melalui chat. Jangan gunakan secret, service role, PAT, atau kredensial PostgreSQL untuk build Android. Publishable key dapat diekstrak dari APK. Backend tetap memeriksa JWT, profil dan kewenangan.
3. Pilih `calma.mode=dev` (default), `test` atau `demo`. Sinkronkan Gradle lalu Run. Di PowerShell, contoh sekali jalan adalah `.\gradlew.bat "-Pcalma.mode=test" :app:assembleDebug`. Periksa label lingkungan sebelum masuk. Mode online yang tidak memiliki key tidak akan beralih ke demo.

| Mode | Target tetap | ID aplikasi |
|---|---|---|
| dev | calma-dev · oxyatnulauoqmrflinjk | com.fantasticefive.calma.dev |
| test | calma-test · cgsjvybwtfngxdjgzaij | com.fantasticefive.calma.qa |
| demo | Lokal tanpa koneksi Auth | com.fantasticefive.calma |

Akhiran `.test` digunakan oleh APK instrumentasi demo. URL berasal dari referensi tetap yang cocok dengan [dev](../../api/calma-dev.json) dan [test](../../api/calma-test.json). Setiap build hanya memuat key lingkungannya. Kedua konfigurasi lokal telah diperiksa terhadap proyek masing-masing. Demo tetap terpisah.

## Perubahan dan pola integrasi

- `gradle/libs.versions.toml`, `android/app/build.gradle.kts`, `android/app/src/main/AndroidManifest.xml`, `local.properties.example`. Retrofit 3.0.0 dan converter Kotlin Serialization, akses internet, HTTP cleartext dimatikan. Gradle berhasil me-resolve dependency dan mengompilasi ketiga mode.
- Di bawah `android/app/src/main/kotlin/com/fantasticefive/calma/`, `MainActivity.kt` memilih repositori. `feature/auth/data/CalmaApi.kt` mendefinisikan DTO dan endpoint. `OnlineAuthRepository.kt`, `AuthRepository.kt` dan `AndroidDemoStore.kt` menangani otorisasi, pemetaan kesalahan dan penyimpanan. Refresh token serta ID disimpan di noBackupFilesDir dengan AES-GCM dan Android Keystore per proyek. Access token hanya di memori.
- `feature/auth/ui/AuthViewModel.kt`, `AuthForms.kt`, `AccessScreens.kt`, `navigation/CalmaNavHost.kt`, `ShellPage.kt`. Form mahasiswa menunggu persetujuan pembuatan akun sebelum mengirim metadata `calma_student` dan `display_name`. Pengguna membuka tautan email lalu kembali untuk login. Staf hanya melalui operator. Bantuan, LUMI, Ocean Mist dan navigasi tiga role dipertahankan. Acuan Figma aktif [M07](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=182-5909), [M08](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=182-5926), [M09](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=182-5944). Reset simulasi hanya pada demo. Shell bisnis tetap berlabel pratinjau.
- Pengembang modul menggunakan instance `FoundationRepository` yang sama dari sesi online melalui injeksi ke ViewModel. `me()` memvalidasi ID serta role dari server, `cases()` membaca daftar kasus, `grant()` menyaring versi kebijakan dan parameter sesuai scope, `revoke()` mengirim ID consent. Grant dev terkunci. Versi test hanya `test-4a-v1`. Persetujuan registrasi tidak memberikan akses data kesehatan. Jangan mengandalkan pemeriksaan UI sebagai otorisasi.
- Retrofit memakai HTTPS, tanpa redirect, logging isi atau retry koneksi otomatis. Mutex mengurutkan refresh, operasi Edge dan logout. Rotasi dilakukan saat restore, mendekati kedaluwarsa ketika ada permintaan, atau setelah 401 dengan satu percobaan ulang. Timeout mutasi tidak dikirim ulang otomatis. Logout mengutamakan penghapusan lokal dan memberi tahu bila pencabutan server belum pasti.
- Tes baru `src/test/…/feature/auth/data/OnlineAuthTest.kt`, `src/androidTest/…/feature/auth/data/CloudAuthTest.kt`, `src/androidTest/…/navigation/OnlineAccessTest.kt`. `AccessFlowTest.kt` dibatasi untuk demo. [Runner operator](../../tests/phase4b/dev-smoke.mjs) mengirim hanya data akun sintetis lewat stdin ADB ke berkas privat sementara, menghapusnya dan memeriksa pemblokiran. Operator memasukkan kredensial khusus dev secara lokal, di luar Android. Jangan menjalankan provisioning ulang tanpa persetujuan.

## Bukti pengujian

Perintah berikut dijalankan dari root dengan JBR Android Studio, Gradle Wrapper, `--console=plain` dan `--no-configuration-cache`. Tabel merangkum tugas yang dieksekusi, termasuk pemanggilan terpisah.

| Mode dan tugas | Hasil |
|---|---|
| demo · `:app:assembleDebug :app:connectedDebugAndroidTest` | Emulator Medium_Phone Android 15, 12 lulus, 0 gagal, 0 dilewati. Desain, showcase, bantuan, registrasi, tiga role demo, navigasi dan logout. |
| demo · `:app:testDebugUnitTest` awal | 20 lulus, 1 gagal. Logout HTTP 204 tanpa body dianggap gagal. Perbaikan memetakan respons logout sukses ke Unit. |
| dev · `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug` | Build berhasil. 21 lulus, 0 gagal, 0 dilewati, termasuk tes regresi 204. Terdiri dari 4 desain, 5 demo, 2 baseline, 1 kontrak rute, 9 integrasi lokal. |
| test · `:app:assembleDebug :app:assembleDebugAndroidTest` dan `:app:connectedDebugAndroidTest` dengan filter `-Pandroid.testInstrumentationRunnerArguments.class=com.fantasticefive.calma.navigation.OnlineAccessTest` | 1 lulus, 0 gagal, 0 dilewati. Label target, bantuan tamu, validasi email dan pembatalan di gerbang privasi. Tidak mengirim signup. |
| dev · build APK dan lint setelah koreksi tes akses kasus | Berhasil. Lint mencatat 17 warning dan 0 error. Peringatan meliputi versi dependency, aturan ekstraksi data dan aset ikon/vektor. |

Tes lokal memakai Retrofit dengan respons yang dikendalikan di OkHttp. Cakupan meliputi struktur signup mahasiswa, role palsu pada metadata, profil berbeda, penolakan akses, sesi kedaluwarsa, refresh bersamaan, konfigurasi tanpa key, offline, timeout, logout lokal, grant/revoke dan penguncian policy dev. Ini tidak menguji pengiriman pesan email atau jaringan fisik terputus.

### Smoke test operator dan Android di calma-dev

- Operator memeriksa target, TLS PostgreSQL, tujuh versi migrasi dan jumlah akun awal nol. Tiga akun sintetis dibuat khusus dev, tanpa salinan test, verifikasi profesional, atau grant klinis. Pengujian menggunakan APK debug dan instrumentasi melalui ADB pada emulator, bukan input manual seluruh form.
- Android menolak login akun mahasiswa yang belum dikonfirmasi. Operator mengonfirmasi link sintetis melalui Auth API. Tidak ada email yang dikirim. Jalur signup publik Android diuji melalui kontrak lokal, sedangkan jalur cloud menggunakan generate_link.
- Percobaan pertama tes tiga role terhenti saat memeriksa akses kasus. Ekspektasi awal daftar kosong untuk psikolog tanpa verifikasi profesional tidak sesuai dengan aturan backend. Tes diperbaiki agar mengharapkan penolakan seperti untuk administrator. Blokir pertama terverifikasi 3/3.
- Dengan persetujuan lanjutan, operator memeriksa ulang ketiga identitas, membersihkan sesi QA yang diblokir, merotasi kata sandi dan membuka blokir sementara tanpa akun baru. Runner `node tests/phase4b/dev-smoke.mjs oxyatnulauoqmrflinjk` menggunakan opsi `--reuse-approved` saat pengujian ulang. Opsi ini mensyaratkan persetujuan operator terpisah. Alur awal sekarang dilindungi opsi eksplisit `--provision-approved` dan pemeriksaan database tanpa pengguna.
- Hasil akhir empat metode instrumentasi dev yang berbeda lulus. `unconfirmed` pada putaran pertama, lalu `discardBlockedQaSession`, `rolesAndLogout` dan `coldRestoreAndLogout` pada putaran lanjutan. Tidak ada kegagalan tersisa pada pengujian ulang. Pembuatan dan konfirmasi akun tidak diulang.
- Ketiga role berhasil login melalui repositori Android, cocok dengan identitas dan role server, serta ditolak pada rute role lain. Sandi salah ditolak. GET /cases mengembalikan daftar kosong untuk mahasiswa dan penolakan untuk admin serta psikolog tanpa verifikasi. Pemberian consent di dev ditolak oleh klien sebelum request. Tidak ada perubahan consent cloud.
- Setelah `adb shell am force-stop` pada paket dev, proses instrumentasi baru berhasil memulihkan mahasiswa dari refresh token, memverifikasi GET /me dan logout. Repositori baru kembali menjadi tamu. Pencabutan setiap access token sebelum kedaluwarsa tidak diuji.
- Hasil akhir **BLOCKED 3/3** dikonfirmasi dengan pemeriksaan database. Profil dan audit tetap ada. Kredensial operator hanya dipakai di proses lokal sementara. `local.properties` diabaikan Git. Pemindaian pola key dan JWT pada 48 berkas sumber, konfigurasi dan runner tidak menemukan kecocokan. Ini bukan audit seluruh riwayat Git.

## Review manual dan batas kesiapan

- [x] Build debug tiga mode, lint dev, unit, regresi demo dan bantuan anonim.
- [x] Smoke test positif backend dev dari Android, refresh lintas proses, penolakan akses lintas role, penguncian grant dev dan blokir ulang akun.
- [ ] QA memeriksa tampilan pada perangkat fisik, TalkBack, ukuran font besar, rotasi dan kesesuaian visual dengan frame aktif. Pengujian online tiga role memanggil repositori dan guard, belum mencakup sentuhan semua layar dengan akun cloud.
- [ ] Dengan kotak masuk sintetis yang dikendalikan tim, uji signup publik, pengiriman, tautan kedaluwarsa, konfirmasi di browser dan login ulang. Belum ada deep link otomatis.
- [ ] Uji putus jaringan nyata, pemulihan setelah logout offline, serta perangkat dengan Keystore yang tidak tersedia. Verifikasi grant dan revoke dari Android terhadap kasus sintetis yang sah di calma-test sebelum modul terkait dirilis. Kebijakan dev memerlukan keputusan terpisah.
- [ ] Tinjau peringatan lint, aturan backup serta asset dan dependency bersama tim. Reset sandi online dan fitur bisnis tetap di luar lingkup.

**Keputusan** — Fondasi siap untuk review tim dan pengembangan dengan data sintetis setelah gate tim disetujui. Belum ada persetujuan rilis dengan data nyata. Phase 5 belum dimulai.

**Checkpoint** — Biarkan perubahan tanpa staging untuk review di cabang yang sama. Tidak ada berkas dihapus, commit, push atau merge. `supabase/.temp/cli-latest` sudah ada sebelum pekerjaan ini dan tidak disentuh. Untuk melanjutkan, mulai dari checklist manual. Jangan gunakan kembali akun yang telah diblokir atau mengulang provisioning tanpa persetujuan.
