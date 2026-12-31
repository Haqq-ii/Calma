# Calma · Klasifikasi data lokal dan kebijakan 5.1

Review tim dikonfirmasi untuk 5.1. Pengaturan umum bertahan saat logout. Status tur dipisahkan per akun, peran, lingkungan dan sesi, lalu dibersihkan ketika sesi berakhir. Tidak ada pemulihan destruktif. Seluruh preferensi dikecualikan dari backup. TTL metadata 5.2 masih berupa usulan.

## Prinsip isolasi

- Mode berasal dari build. Demo memakai paket dasar dan fixture lokal, test memakai .qa, dev memakai .dev. Jangan gunakan file bersama antarmode atau menyalin data test ke dev.
- Satu pemilik storage per file per proses. Repository menyediakan model bertipe dan Flow hanya untuk lingkungan aktif. Public UI settings bersifat per instalasi dan lingkungan. Preferensi akun memerlukan subjek yang diverifikasi melalui GET /me. Jangan memakai email, tampilan nama, JWT atau ID pasien sebagai nama berkas.
- Saat Restoring, Guest atau PendingConsent, tampilkan default aman dan bantuan. Pada pergantian akun, hentikan observer serta pekerjaan sesi lama sebelum memuat state baru. Abaikan respons terlambat bila instance sesi berubah. Jangan memasukkan data sensitif ke saved state, log, argumen route atau telemetry.
- Kegagalan pembacaan menghasilkan default aman dan pesan yang dapat ditindaklanjuti. Kegagalan menulis tidak boleh dilaporkan sebagai perubahan tersimpan. Jangan menghapus data pengguna untuk mengatasi korupsi tanpa strategi pemulihan yang disetujui.

## Matriks

| Data dan klasifikasi | Pemilik dan lokasi | TTL usulan | Logout, perubahan akun dan invalidasi |
|---|---|---|---|
| Reduced motion dan tampilan umum, nonrahasia | DataStore 5.1 per instalasi × mode | Sampai diubah atau versi tidak kompatibel | Boleh bertahan sesudah logout. Patuhi pengaturan aksesibilitas sistem. |
| Onboarding produk nonpersonal | DataStore 5.1 per instalasi × mode, nomor versi selesai | Sampai versi onboarding berubah | Tandai hanya setelah selesai. Tinjau ulang bila versi berubah. Tidak menandakan pengguna menyetujui kebijakan. |
| Guided tour akun | DataStore khusus tur per mode × akun × role × instance login × versi setelah verifikasi sesi. | Selama sesi atau sampai versi berubah | Bersihkan pada logout dan pergantian akun. Pembukaan ulang dalam sesi terverifikasi yang sama dapat memulihkan status tur. |
| Preferensi tampilan katalog umum | DataStore hanya bila nonpersonal, tanpa riwayat baca dan kategori sensitif | Sampai diubah, maksimum satu versi skema | Hapus preferensi akun ketika keluar. Jangan memakai cache instalasi untuk personalisasi pengguna. |
| Empat pilihan pemrosesan, sensitif | Server sebagai otoritas. Memori UI per subjek dan sesi, tidak persisten di 5.1 | 0 untuk keputusan akses lokal | Semua default mati. Atur nanti mereset semua pilihan awal. Invalidate saat offline, revoke, policy baru, pergantian akun, role atau periode. |
| Ketentuan akun, grant, ACL, hasil verifikasi role | Server per subjek, versi, kasus, scope dan penerima | Periksa ulang pada setiap operasi terlindungi | Hentikan penggunaan konteks saat ragu. Jangan menampilkan sukses revoke sampai server menjawab. Tampilkan opsi konsultasi tanpa data. |
| Access token, refresh token, sandi | Access token di memori. Refresh token dan ID di file terenkripsi per proyek, AES-GCM dan Android Keystore. Sandi hanya sementara saat autentikasi. | Kedaluwarsa atau rotasi server, paling lama sampai logout atau sesi tidak sah | Hapus sesi lokal saat logout. Beri tahu jika logout server belum terverifikasi. Tidak ada token di DataStore, Room, log atau backup. |
| Metadata konten released dan sah | Kandidat Room 5.2 per proyek dan versi konten | Usulan maksimum 24 jam untuk metadata publik. Validasi ulang sebelum digunakan sesudah TTL. | Invalidate saat unpublish, hak berubah atau versi diganti. Jangan cache media. Cache pribadi kosong saat logout. |
| Diary, jawaban SRQ, hasil, catatan, chat NARA/LUMI, bukti klinis dan draf | Tidak ada persistensi lokal default. Backend berizin dan memori minimum per sesi bila fitur kelak disetujui. | 0 untuk penyimpanan lokal | Buang saat konteks ditutup, grant dicabut atau sesi berubah. Memerlukan review khusus sebelum dukungan offline. |
| Data demo QA sintetis | File dan alias Keystore instrumentasi tersendiri | Per skenario tes | Rule menyiapkan hanya snapshot QA sebelum Activity dibuat. Jangan menyentuh snapshot demo reguler atau data pengguna. |

## Empat pilihan opsional

| Pilihan | Default | Batas |
|---|---|---|
| Personalisasi Ruang Jeda | Nonaktif | Editorial umum sampai tujuan dan kontrak diizinkan. |
| Berbagi hasil SRQ | Nonaktif | Izin berbagi hasil tidak otomatis mengizinkan jawaban mentah, periode lain atau AI. |
| Monitoring harian | Nonaktif | Hanya ringkasan yang disetujui, penerima dan periode aktif. |
| Konteks LUMI | Nonaktif | Pisahkan dari NARA dan akses profesional. Tidak mencakup Diary atau chat privat. |

Perubahan pilihan tidak boleh otomatis mengirim grant. Saat akses dicabut, blokir konteks terkait di UI segera. Status server harus diverifikasi ulang sebelum pemakaian berikutnya. Hindari retry mutasi tanpa idempotensi.

## Implementasi 5.1

Dependency yang digunakan adalah `androidx.datastore:datastore-preferences:1.3.0` dari Google Maven. [Rilis AndroidX DataStore](https://developer.android.com/jetpack/androidx/releases/datastore) mencantumkan 1.3.0 stabil pada 16 Desember 2026. Gunakan [Preferences DataStore](https://developer.android.com/topic/libraries/architecture/datastore) dengan satu delegate per file dan abstraksi repository. Tidak perlu RxJava, Proto atau KSP untuk pilihan ini. Hindari menambah dependency Room pada 5.1.

Proyek memakai minSdk 26, compileSdk 37, Kotlin 2.3.21, AGP 9.4.1, Gradle 9.6.0, coroutines 1.10.2 dan google() sudah tersedia. AAR Android yang di-resolve membutuhkan minSdk 24, minCompileSdk 34 dan minimal AGP 8.1.1.

[PreferenceProvider](../android/app/src/main/kotlin/com/fantasticefive/calma/core/preferences/PreferenceProvider.kt) menggunakan noBackupFilesDir. Satu instance per berkas selama proses hidup. [PreferencesRepository](../android/app/src/main/kotlin/com/fantasticefive/calma/core/preferences/CalmaPreferences.kt) menyediakan Flow bertipe dan hasil operasi. Baca settings dari ViewModel. Panggil setReducedMotion berdasarkan pilihan pengguna dan setOnboardingCompleted hanya setelah langkah terakhir, bukan saat dilewati. Simpan tour dengan completeTour menggunakan snapshot Session.Active ketika aksi dimulai dan StateFlow sesi asli dari repository Auth. Observer tour wajib mengikuti sesi terkini. Jangan menggunakan status ini untuk mengambil data atau membuka akses.

| Kunci | Berkas | Tipe dan default | Klasifikasi dan invalidasi |
|---|---|---|---|
| reduced_motion | app | Boolean false | Tampilan umum, digabung dengan pengaturan animator sistem. |
| onboarding_version | app | Int tidak ada | Versi panduan yang selesai. Versi berbeda mengulang panduan. |
| tour_owner | tour | String tidak ada | Penanda pseudonim lokal dari mode, nonce login, peran dan subjek. Hanya untuk mencocokkan tur. Jangan diekspor atau dicatat di log. |
| tour_version | tour | Int tidak ada | Hanya berlaku jika penanda dan versi sesuai. Dibersihkan bersama penanda. |

Jika status sesi belum terverifikasi, jangan baca status tur sebagai selesai. I/O atau korupsi menghasilkan nilai aman dengan indikator kegagalan. Aplikasi tidak mengganti berkas rusak secara diam-diam. Jika penghapusan gagal, status lama tetap tidak cocok untuk login berikutnya. Kegagalan dilaporkan agar QA dapat memeriksa perangkat. Tidak ada kunci untuk grant, empat opsi sensitif, kategori kesehatan atau riwayat konten.

## Acceptance 5.1 yang diusulkan

Restart proses, perubahan versi onboarding, default empat opsi, kegagalan I/O, rotasi, logout offline, dua akun bergantian, pergantian role, tiga lingkungan, revokasi saat respons tertunda dan penanganan sesi tidak sah. Pastikan tidak ada kebocoran antar akun serta tidak ada keputusan akses berdasarkan cache. TTL metadata publik dan prosedur pemulihan berkas rusak di luar alur aman saat ini perlu keputusan terpisah.
