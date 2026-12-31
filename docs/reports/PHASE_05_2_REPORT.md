# Phase 5.2 — Fondasi Room untuk katalog publik

Branch kerja `feat/local-persistence`. Baseline DataStore 5.1 dipertahankan. Fondasi dapat dipakai melalui `PublicCatalogProvider.get(context)`. Integrasi katalog online dan UI berada di luar lingkup pengujian ini.

## Implementasi dan batas data

- `gradle/libs.versions.toml`, `build.gradle.kts` dan `android/app/build.gradle.kts` menambahkan Room runtime, compiler dan plugin skema 2.8.5 serta KSP 2.3.16. Build demo memverifikasi pemrosesan anotasi, kompilasi DAO, pemeriksaan AAR dan pengemasan dengan Kotlin 2.3.21, AGP 9.4.1, Gradle 9.6.0, minSdk 26 dan compileSdk 37.
- `core/cache/CatalogDatabase.kt` menampung entity, DAO dan provider tunggal per proses. Nama basis data memuat mode build demo, test atau dev dan lokasinya di `noBackupFilesDir`. Tabel hanya memuat kode konten, versi, judul publik, jenis, waktu verifikasi dan kedaluwarsa. Tidak ada kolom untuk identitas akun, token, media, riwayat baca atau data kesehatan.
- `core/cache/PublicCatalogRepository.kt` menyediakan operasi pembaruan, observasi Flow, invalidasi per kode dan invalidasi seluruh katalog. Pemanggil harus mengambil status publik, rilis dan hak distribusi dari respons katalog tepercaya. Hilangnya satu syarat menghapus entri terkait. Versi baru mengganti entri pada kode yang sama.
- TTL standar 24 jam dapat dipersingkat per entri. Pada batas kedaluwarsa, Flow mengeluarkan daftar terbaru meski tidak ada penulisan. TTL membatasi pemakaian data. Baris kedaluwarsa dapat tetap berada di disk sampai ditimpa atau diinvalidasi. Akses kembali memerlukan verifikasi sumber.
- Skema awal hasil compiler tersedia di `android/app/schemas/com.fantasticefive.calma.core.cache.CatalogDatabase/1.json`. Untuk perubahan berikutnya, pertahankan ekspor lama, naikkan versi, daftarkan Migration atau AutoMigration eksplisit, lalu uji pembukaan fixture versi lama dan integritas datanya. Builder tidak menggunakan fallback destruktif.

## Verifikasi aktual

Kedua perintah Gradle dijalankan berurutan dari root dengan `-Pcalma.mode=demo`.

| Pemeriksaan | Hasil | Bukti lokal |
|---|---|---|
| `:app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug` | Kedua APK berhasil dibuat. 26 unit test lulus, 0 gagal atau dilewati. Lint menghasilkan 0 error dan 16 warning. | `android/app/build/test-results/testDebugUnitTest/` dan `android/app/build/reports/lint-results-debug.txt` |
| `:app:connectedDebugAndroidTest` | Satu putaran, 22 test lulus, 0 gagal, error atau dilewati. Medium_Phone Android 15 dengan disk emulator sementara. | `android/app/build/outputs/androidTest-results/connected/debug/TEST-Medium_Phone(AVD) - 15.xml` |

Fixture `PublicCatalogTest.kt` membuat direktori unik untuk setiap kasus. Cakupan meliputi create/read/update/delete, persistensi setelah close/open, batas TTL 24 jam, notifikasi kedaluwarsa pada observer aktif, pencabutan masing-masing syarat publikasi, invalidasi menyeluruh dan pemisahan basis data tiga mode.

## Catatan review

TTL memakai jam perangkat. Saat integrasi jaringan nanti, pemanggil perlu mengurutkan respons agar respons lama tidak menimpa pembaruan atau pencabutan terbaru. Pengujian persistensi mencakup pembukaan ulang berkas Room. Migrasi antarversi baru dapat diuji ketika skema kedua tersedia. Checkpoint ini untuk review Phase 5.2.
