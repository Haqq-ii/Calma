# Calma Android · Navigation & Authentication

## Menjalankan simulasi

Buka root repository di Android Studio, sinkronkan Gradle, pilih **Calma** dan perangkat API 26 ke atas. Ikuti [panduan Android](../android/README.md) untuk SDK dan JDK. **Calma Showcase** tetap khusus galeri komponen. Untuk panduan ini pilih `calma.mode=demo`. Mode dev dan test memakai Auth online. [Ringkasan 4B](reports/PHASE_04B_FINAL_REPORT.md) memuat konfigurasi per lingkungan. Jangan mendistribusikannya sebagai layanan produksi.

Pada instalasi baru, tekan **Mulai**. Baca tiga slide atau gunakan **Lewati**. **Tentang Calma** pada splash membuka layar info versi dari Phase 1. Bantuan segera tersedia tanpa akun. Tidak ada email keluar, pengiriman hasil, token server atau data layanan kesehatan.

| Email sintetis | Peran dari repository | Tab utama |
| --- | --- | --- |
| `mahasiswa@example.test` | Mahasiswa | Home, Mind, Explore, Space |
| `psikolog@example.test` | Psikolog | Dashboard, Pasien, Jadwal |
| `admin@example.test` | Administrator | Dashboard, Pengguna, Kelola |

Sandi contoh publik untuk ketiga fixture tersusun dari nama aplikasi **Calma** diikuti **Demo3!** tanpa spasi. Gunakan data buatan saja. Masuk mahasiswa pertama kali memerlukan kedua konfirmasi privasi. Akun psikolog dan admin sudah disediakan. Untuk berpindah peran, buka ikon profil di kanan atas, pilih **Keluar** lalu **Ya, keluar** dan masuk dengan akun lain. Untuk admin, ikon profil membuka Pengaturan.

**Buat akun mahasiswa** hanya menerima nama simulasi 2–60 karakter, email unik berakhiran `@example.test` dan sandi 8–128 karakter. Nama digunakan untuk validasi dan tidak disimpan. Gunakan akun rekaan mahasiswa dewasa. Data registrasi yang belum disetujui hanya menunggu di memori. Batal sebelum menyetujui tidak membuat akun. Akun yang disetujui dapat dipakai kembali pada perangkat ini. Logout mengakhiri sesi aktif, sementara akun yang sudah dibuat tetap tersedia. Reset hanya memperagakan validasi dan konfirmasi simulasi.

## Paket dan batas tanggung jawab

Semua lokasi Kotlin relatif ke [com.fantasticefive.calma](../android/app/src/main/kotlin/com/fantasticefive/calma/).

| Lokasi | Tanggung jawab |
| --- | --- |
| MainActivity.kt | Membuat repository melalui konstruktor ViewModel dan memasang tema bersama |
| feature/auth/data/AuthRepository.kt | Kontrak AuthRepository, SessionManager, status sesi, validasi dan jenis kegagalan |
| feature/auth/data/DemoAuthRepository.kt | Registry simulasi, persetujuan, verifier, pemulihan dan penutupan sesi |
| feature/auth/data/AndroidDemoStore.kt | Penyimpanan lokal atomik di noBackupFilesDir. Kunci AES-GCM di Android Keystore |
| feature/auth/ui | AuthViewModel, tampilan splash dan onboarding, formulir, persetujuan dan bantuan |
| navigation/Routes.kt | Tipe tujuan, nama serial, pemilik peran dan pembatasan konteks |
| navigation/CalmaNavHost.kt | Satu NavHost, graph aktif, penjagaan akses, riwayat dan pemulihan tab |
| navigation/ShellPage.kt | Tab, header, tautan, halaman sementara dan logout |
| core/designsystem | Komponen Phase 2 dan ekspresi mood Phase 2.1 yang digunakan kembali |

### Alur sesi

`SessionManager` menyediakan StateFlow, restore dan logout. `AuthRepository` menambahkan login, registerStudent serta acceptPrivacy. UI mengirim event ke ViewModel. Repository memproses operasi secara berurutan di dispatcher IO. Duplikasi submit dibatasi ketika operasi sedang berjalan. Peran akun baru selalu mahasiswa. Identitas sesi dibuat ulang setiap masuk. Verifier mahasiswa baru memakai PBKDF2-HMAC-SHA256 dengan salt acak, tanpa menyimpan sandi masukan. Snapshot terenkripsi menyimpan akun demo lokal, bukti persetujuan akun simulasi dan referensi sesi. Identitas yang tidak dikenali atau mahasiswa tanpa konfirmasi tidak dapat membuka shell.

- **Restoring** menampilkan splash sementara penyimpanan dibaca. Bila pembacaan gagal, pengguna dapat mencoba kembali. Layar peran tetap tertutup.
- **Guest** membuka graph akses. **PendingConsent** membatasi sesi ke persetujuan dan bantuan. Menutup proses saat menunggu persetujuan membatalkan proses tersebut.
- **Active** hanya memuat graph peran yang dikenali. Pergantian sesi mengganti controller agar riwayat peran lama tidak dapat dipulihkan setelah logout. Kembali dari detail menuju tab asal, lalu dari tab sekunder ke tab pertama. Saat berpindah tab, Navigation Compose memakai singleTop, saveState dan restoreState.
- **Safety** tersedia dari setiap graph. Pesan darurat berupa panduan lokal sesuai frame M22. Tidak ada layanan 24 jam, kontak yang belum diverifikasi atau alur konsultasi aktif.
- Hak berbagi hasil, akses pasien, peran moderator dan validasi klinis tidak berasal dari persetujuan akun. Semua fitur tersebut tetap terkunci. Pemeriksaan UI lokal ini tidak memberi otorisasi terhadap server.

### Acuan dan batas visual

[Indeks aktif 5.0-D](FIGMA_SCREEN_INDEX.md). Home 350:27352, Mind 350:29886, Explore 350:30357, Space 350:30308.

## Daftar rute

Alias desain `student/explore` merujuk ke `student/education`. Tidak ada deep link baru. Status aktual per path ada dalam [registry](ANDROID_ROUTES.json).

Kontrak [ANDROID_ROUTES.json](ANDROID_ROUTES.json) dan [USER_FLOW.mmd](../architecture/USER_FLOW.mmd) memuat tujuan yang berbeda dari status UI. Keterangan **Shell** berarti tab navigasi, **Contoh** berarti tujuan sementara tanpa operasi bisnis, **Terkunci** memerlukan data atau izin yang belum ada. Konfirmasi, 403, loading, empty, error dan offline tidak menambahkan rute. Tidak ada deep link eksternal. UUID tidak pernah diterjemahkan menjadi akses ke data lokal. URI foto tidak diteruskan melalui URL.

| Rute | Tipe di Route | Cakupan |
| --- | --- | --- |
| `splash` | Splash | Akses |
| `welcome` | Onboarding | Akses |
| `login` | Login | Akses |
| `register` | Register | Akses |
| `reset-password` | ResetPassword | Simulasi |
| `consent` | Consent | Akses |
| `student/home` | Home | Shell |
| `student/mind` | Mind | Shell |
| `student/space` | Space | Shell |
| `student/checkin` | DailyCheckIn | Contoh |
| `student/progress` | Progress | Contoh |
| `student/history` | History | Contoh |
| `student/diary` | Diary | Contoh |
| `student/diary/edit?entryId={entryId}` | DiaryEdit | Contoh tanpa ID |
| `student/profile` | Profile | Akun demo |
| `student/profile/edit` | ProfileEdit | Contoh |
| `student/profile/avatar` | AvatarSource | Contoh |
| `student/profile/avatar/camera` | AvatarCamera | Contoh |
| `student/profile/avatar/preview` | AvatarPreview | Terkunci |
| `student/privacy` | Privacy | Contoh |
| `student/notifications` | Notifications | Contoh |
| `student/screening/intro/{instrumentCode}` | ScreeningIntro | Terkunci |
| `screen/assessment/{assessmentId}` | ScreeningForm | Terkunci |
| `student/result/{assessmentId}` | ScreeningResult | Terkunci |
| `student/assignments` | AssignmentList | Contoh |
| `student/care` | Care | Contoh |
| `student/care/request` | ConsultationRequest | Contoh |
| `student/care/plan/{caseId}` | CarePlan | Terkunci |
| `student/lumi` | LumiChat | Contoh |
| `student/lumi/context` | LumiContext | Contoh |
| `student/community` | Community | Contoh |
| `student/community/post/{postId}` | CommunityPost | Terkunci |
| `student/community/create` | CreatePost | Contoh |
| `student/education` | Education | Tab Explore, katalog belum tersedia |
| `student/education/{contentId}` | EducationDetail | Terkunci |
| `safety` | Safety | Akses |
| `psych/dashboard` | PsychDashboard | Shell |
| `psych/patients` | PatientList | Shell |
| `psych/patients/{caseId}` | PatientDetail | Terkunci |
| `psych/assessment/{caseId}` | ClinicalAssessment | Terkunci |
| `psych/recommendations/{caseId}` | RecommendationReview | Terkunci |
| `psych/diagnoses/{caseId}` | Diagnosis | Terkunci |
| `psych/care-plan/{caseId}` | CarePlanEdit | Terkunci |
| `psych/schedule` | Schedule | Shell |
| `psych/knowledge` | KnowledgeBase | Contoh |
| `psych/knowledge/{ruleId}` | KnowledgeRule | Terkunci |
| `psych/profile` | ProfessionalProfile | Akun demo |
| `admin/dashboard` | AdminDashboard | Shell |
| `admin/users` | AdminUsers | Shell |
| `admin/users/{userId}` | AdminUserDetail | Terkunci |
| `admin/manage` | AdminManage | Shell |
| `admin/verifications` | AdminVerifications | Contoh |
| `admin/verifications/{verificationId}` | AdminVerificationDetail | Terkunci |
| `admin/reports` | AdminReports | Terkunci |
| `admin/reports/{reportId}` | AdminReportDetail | Terkunci |
| `admin/audit` | AdminAudit | Contoh |
| `admin/settings` | AdminSettings | Akun demo |

### Rekonsiliasi 20 usulan PAIM

[Audit 5.0](reports/PHASE_05_0_REPORT.md) memuat referensi tiap frame. Lima path sudah ada, satu alias mengarah ke tujuan yang tersedia dan 14 usulan belum menjadi rute. Hanya alias Explore yang disepakati. Skenario berikut tidak mendaftarkan deep link atau membuka akses.

| Path usulan | Keputusan 5.0-D |
|---|---|
| `student/explore` | Alias desain untuk tab Education. |
| `student/education/{contentId}`, `psych/recommendations/{caseId}`, `admin/reports` | Terdaftar dan dijaga. Tetap memerlukan konteks, peran atau izin moderator yang tepat. |
| `consent`, `student/community` | Tujuan sudah ada. Persetujuan akun tersedia. Feed masih pratinjau. |
| `student/privacy/preferences` | Belum tersedia. Usulan bagian dalam Privacy, tunggu kontrak pemrosesan. |
| `student/care/conversations`, `student/care/chat/{conversationId}`, `student/care/status/{caseId}` | Tunda sampai otorisasi thread, penerima, periode dan mode layanan ditetapkan. Status tidak otomatis menjadi destination. |
| `student/community/saved`, `student/community/mine`, `student/community/blocked` | Usulan tampilan milik pengguna. Tentukan filter atau layar sesudah kontrak identitas samaran dan blokir tersedia. |
| `student/community/report/{postId}`, `admin/moderation/{contentId}` | Jangan terjemahkan ID tunggal menjadi izin atau jenis target. Tentukan post atau comment dan bedakan target dari reportId. |
| `psych/conversations`, `psych/chat/{conversationId}` | Tunda sampai penugasan, kasus dan akses percakapan dapat diverifikasi backend. |
| `admin/services`, `admin/services/{serviceId}`, `admin/content` | Menunggu kontrak pengelolaan, audit dan izin terpisah. Tidak di-alias ke admin/manage. |

## Menambahkan layar setelah persetujuan tim

1. Cocokkan pemilik, path dan argumen dengan kontrak. Untuk tujuan yang sudah ada, pakai tipe dan registrasi yang sama. Pertahankan satu host dan tempatkan state lokal yang harus pulih pada entry Navigation.
2. Ganti isi placeholder dengan composable fitur dan ViewModel khusus. Pertahankan pemeriksaan sesi sebelum menampilkan konten. Kirim tujuan bertipe melalui Actions.open. Hindari memasukkan data pribadi, sandi, token atau URI ke argumen.
3. Untuk detail, validasi ID, muat ulang data melalui repository berizin dan buktikan izin sebelum membuka pembatasan konteks. Jangan membuka instrumen, laporan moderator atau akses pasien berdasarkan peran saja.
4. Tambahkan tes rute, akses ditolak, pemulihan tab, Kembali dan logout. Perubahan kontrak, migrasi serta integrasi layanan menunggu persetujuan terpisah.

### Pembagian setelah Foundation disetujui

| Anggota | Area review dan tindak lanjut |
| --- | --- |
| Developer 1 | Graph, kontrak rute, riwayat dan integrasi |
| Developer 2 | AuthRepository, sesi, privasi dan kegagalan penyimpanan |
| Developer 3 | Akses dan shell mahasiswa, desain dan aksesibilitas |
| Developer 4 | Shell psikolog dan admin, guard dan pengujian isolasi |
| QA/Software Tester | Skenario lintas peran, perangkat, regresi, bukti visual dan pelaporan |

Pekerjaan fitur paralel menunggu seluruh Foundation dibangun, diuji dan ditinjau bersama. Aktivitas Git dilakukan manual oleh anggota.

## Verifikasi Phase 3

Dari PowerShell di root, jalankan satu proses Gradle per working tree. Gunakan AVD uji berisi data sintetis saja. Pengujian membuat akun demo lokal dan keluar dari sesi yang dibuat.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest :app:assembleRelease --continue --max-workers=2
.\gradlew.bat :app:connectedDebugAndroidTest
```

Laporan lokal di `android/app/build/reports/` meliputi `tests/testDebugUnitTest/index.html`, `lint-results-debug.html` dan `androidTests/connected/debug/index.html`. Untuk memeriksa penyimpanan nyata, masuk sebagai mahasiswa, selesaikan persetujuan, tutup aplikasi melalui Force stop pada emulator uji, lalu jalankan **Calma** lagi. Setelah profil tampil, keluar dan ulangi peluncuran. Pastikan tidak ada halaman privat di riwayat Kembali.

### Hasil lokal

Gradle Sync serta build debug, APK pengujian dan release unsigned berhasil. Sebanyak 12 tes JVM lulus. Kompilasi awal pengujian UI gagal karena impor Espresso. Tes menggunakan dispatcher Back milik Activity dan berhasil dikompilasi ulang.

### Checklist penerimaan teknis

- [x] 57 pola rute, peran dan argumen sesuai Kit. Satu registrasi per tujuan di kode. Hanya graph yang sesuai dengan sesi yang diaktifkan.
- [x] Splash, onboarding tiga slide, bantuan tanpa login, registrasi mahasiswa, persetujuan akun, login tiga peran, validasi, logout dan tab.
- [x] 12 tes JVM lulus tanpa gagal atau dilewati. Dua tes baseline, empat sistem desain, lima repository dan guard, satu kontrak rute.
- [x] 12 tes instrumentasi Compose lulus tanpa gagal atau dilewati pada AVD Medium Phone API 35. Termasuk akses anonim, pendaftaran, tiga role, tab, kembali, pemulihan Activity, penolakan laporan tanpa izin moderator, logout, validasi serta regresi Phase 1–2.1.
- [x] Lint debug menghasilkan 0 error dan 17 peringatan. Sepuluh saran pembaruan versi, satu DataExtractionRules, satu path vektor panjang, dua peringatan density dan tiga kelompok PNG identik. Tidak ada aturan yang dinonaktifkan.

- [x] Dua cold start pada emulator API 35. Setelah login psikolog, menghentikan proses dan membuka launcher memulihkan Dashboard psikolog. Setelah **Ya, keluar**, aplikasi kembali ke Masuk. Cold start berikutnya menampilkan splash publik tanpa sesi. Skrip pengambilan layar awal terhenti, sehingga pemeriksaan diulang lewat Android Studio dan ADB. Bukti lokal sementara ada di `android/app/build/reports/phase3/` hingga build dibersihkan.

### Batas pengujian

Akses lintas peran diuji pada kebijakan lokal dengan tes JVM. Uji UI mencakup penolakan laporan moderator untuk admin. Tidak ada API atau RLS yang diuji. Pemulihan sesi tidak menyimulasikan kedaluwarsa, pencabutan, sinkronisasi kredensial ataupun perubahan peran server. Snapshot yang tidak dapat dibuka menutup akses dan menawarkan coba lagi. Belum ada prosedur pemulihan kunci produksi. Regresi warna, ekspresi LUMI dan komponen diuji menggunakan suite yang sudah ada. Pemeriksaan visual bersifat sampel.

Referensi implementasi Android meliputi [rute bertipe](https://developer.android.com/guide/navigation/design/type-safety), [versi Navigation](https://developer.android.com/jetpack/androidx/releases/navigation) serta [Android Keystore](https://developer.android.com/privacy-and-security/keystore).

### Review manual

- [ ] Tinjau keterbacaan formulir pada keyboard terbuka, font besar, TalkBack dan pengurangan gerak.
- [ ] Tinjau penanda demo serta pemisahan tindakan akun dan persetujuan berbagi data.
- [ ] Ulangi skenario AVD pada perangkat fisik dan API minimum. Periksa kehilangan kunci atau kegagalan penyimpanan dalam lingkungan uji.
- [ ] Empat developer dan QA meninjau hasil bersama sebelum fase selanjutnya.
