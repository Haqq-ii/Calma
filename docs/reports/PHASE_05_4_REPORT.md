# Phase 5.4 — Testing & Regression

**Rekomendasi: ajukan fondasi lokal untuk review Foundation Gate.** Pada branch `feat/local-persistence`, seluruh 52 pengujian mode demo lulus. Validasi ini mencakup penyimpanan dan sinkronisasi lokal dengan fixture sintetis. Keputusan gate dan handoff berada pada tim.

| Eksekusi berurutan dari root (Gradle, `-Pcalma.mode=demo --no-parallel --max-workers=2`) | Hasil aktual |
|---|---|
| `:app:build :app:assembleDebugAndroidTest` | Berhasil dalam 2m 1s. APK debug, release dan instrumentasi dibangun. 28 unit test lulus dengan 0 gagal, error atau dilewati. Lint debug: 0 error, 16 warning. |
| `:app:connectedDebugAndroidTest` | Satu putaran pada Medium_Phone Android 15, berhasil dalam 2m 28s. 24 lulus dengan 0 gagal, error atau dilewati. |

Bukti lokal ada di `android/app/build/test-results/testDebugUnitTest/`, `android/app/build/reports/lint-results-debug.txt` dan `android/app/build/outputs/androidTest-results/connected/debug/TEST-Medium_Phone(AVD) - 15.xml`.

## Cakupan dan perubahan

- **Room:** kasus tambahan pada `PublicCatalogTest.kt` menyuntikkan kegagalan insert kedua di SQLite fixture setelah tabel dikosongkan. Snapshot lama tetap utuh dan tersedia sebagai cache. Setelah pemicu kegagalan dilepas, retry mengganti snapshot secara lengkap. Empat kasus lainnya mencakup CRUD, buka ulang, isolasi tiga lingkungan, TTL dan invalidasi.
- **UX offline:** `OfflineUxTest.kt` memeriksa teks offline, cached dan expired pada emulator, ketersediaan tombol retry serta tepat satu callback saat ditekan. Transisi menggunakan fixture state. Unit test sinkronisasi mencakup respons terlambat, pemulihan koneksi, fallback dan kedaluwarsa.
- **Regresi:** unit test mencakup autentikasi demo dan kontrak autentikasi dengan fixture, DataStore, ViewModel dan rute. Instrumentasi mencakup alur akses tiga role, pemulihan sesi, preferensi perangkat, navigasi dan Design System. Tidak diperlukan perbaikan kode produksi.
- **Batas data:** ekspor Room v1 membatasi tabel metadata publik pada code, version, title, kind, checkedAt dan expiresAt. Jalur cache menerima metadata katalog. Token, diary, skrining dan chat tidak menjadi bagian payload cache. Registry instrumen berstatus fixture dan aturan SPKK berstatus DRAFT_NOT_VALIDATED. Pemeriksaan dilakukan lokal.

## Tinjauan lint

Sepuluh pemberitahuan versi terdiri dari satu AGP, lima dependency AndroidX dan empat plugin/library Kotlin. Enam peringatan aset terdiri dari satu path vektor wordmark panjang, dua peringatan cakupan density dan tiga kelompok aset LUMI dengan isi identik. Dampak potensialnya ada pada biaya render, ketajaman dan diferensiasi ekspresi. Tidak ditemukan peringatan keamanan atau correctness yang membutuhkan perubahan produksi pada lingkup ini. Pertahankan aset sampai review desain; jadwalkan pembaruan toolchain secara terpisah. Compiler juga menandai API Compose test rule lama sebagai deprecated.

## Batas bukti dan pekerjaan paralel

Pengujian memakai satu emulator dan jaringan simulasi. Autentikasi cloud serta transisi konektivitas fisik berada di luar bukti putaran ini. Untuk integrasi produksi, tim backend perlu menetapkan revisi snapshot monoton dan kelengkapan hasil pagination. Developer Android perlu memasang adapter katalog produksi, menyambungkan callback konektivitas tervalidasi sesuai lifecycle dan mengintegrasikan state serta retry pada layar katalog. QA perlu menguji rangkaian tersebut kembali dengan sumber resmi setelah tersedia.
