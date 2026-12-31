# Phase 5.3 — Sinkronisasi katalog publik dan UX offline

Branch `feat/local-persistence`. Klien Android saat ini menyediakan operasi profil, kasus dan consent. Untuk katalog, fase ini menyediakan kontrak lokal `PublicCatalogSource` yang mengembalikan satu snapshot lengkap dari lingkungan aktif. Adapter produksi harus merakit semua halaman dan memverifikasi kelengkapan sebelum menyerahkan snapshot.

## Implementasi

- `PublicCatalogRepository.kt` menangani refresh, retry dan transisi koneksi. Notifikasi online berulang dan refresh saat permintaan aktif tidak memulai permintaan kedua. Nomor generasi dan mutex mencegah respons dari permintaan lama menimpa snapshot baru atau invalidasi lokal. Kegagalan pengambilan mempertahankan cache yang masih valid.
- `CatalogDatabase.kt` mengganti metadata dalam satu transaksi Room. Item yang hilang, tidak publik, belum dirilis atau kehilangan hak distribusi keluar dari snapshot. Skema dan isolasi lingkungan 5.2 tetap berlaku. TTL 24 jam membatasi penggunaan cache, termasuk saat offline.
- `CatalogState.kt` menyediakan state Flow melalui repository dan komponen Compose dengan tombol ulang dari Design System Calma. Modul pemakai memasok perubahan konektivitas terverifikasi ke `connectionChanged`, mengamati `state()`, dan menghubungkan aksi ulang ke `refresh`. Cakupan data hanya metadata publik.
- `CatalogSyncTest.kt` memakai DAO dan sumber sintetis dalam memori, jam terkendali dan respons tertunda.

## Hasil aktual

Perintah `gradlew.bat --console=plain --max-workers=2 "-Pcalma.mode=demo" :app:assembleDebug :app:testDebugUnitTest --tests "*CatalogSyncTest"` berhasil dalam 24 detik. XML `android/app/build/test-results/testDebugUnitTest/TEST-com.fantasticefive.calma.core.cache.CatalogSyncTest.xml` mencatat **2 lulus, 0 gagal, 0 error, 0 dilewati**. Skenario mencakup koneksi pulih, callback berulang, fallback setelah gagal, batas TTL, retry, pencabutan hak dan respons terdahulu yang selesai setelah snapshot kosong terbaru.

## Keterbatasan dan checkpoint

Pengujian memverifikasi urutan permintaan dalam proses aplikasi. Deteksi snapshot usang yang dikirim server pada permintaan terbaru memerlukan revisi monoton dari kontrak backend. Integrasi callback jaringan perangkat, adapter produksi dan pemakaian komponen pada layar katalog menunggu integrasi modul. Transaksi SQLite dan tampilan offline pada perangkat belum diuji dalam putaran ini. Regresi lengkap dijadwalkan untuk Phase 5.4, setelah review.
