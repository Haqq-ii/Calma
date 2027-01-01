# Student Core · Haqqi

Branch feat/student-core, baseline be8165e. Handoff lokal memakai P0–P2, permintaan Haqqi membaginya menjadi INT-01/02 dan H2–H7. Scope online dibatasi handler aktual.

| Milestone | Status | Implementasi dan batas |
|---|---|---|
| INT-01 | PARTIAL | StudentContent menerima Route dan Actions dari shell. Guard parameter, role, session, tab dan bantuan tetap aktif. FARHAN-01 BLOCKED sampai kode dan laporan diserahkan. |
| INT-02 | PARTIAL | Pemetaan produsen dan konsumen di STUDENT_INTEGRATION.md. Check-in Summary dan Diary Context PROPOSED, belum ada distribusi antarfitur. |
| H2 | PARTIAL | Demo mood dari Home, tidur, kualitas tidur, energi, stres, pemicu, aktivitas dan catatan. Simpan eksplisit, satu entri per tanggal, riwayat dan detail. Handler online belum tersedia. |
| H3 | PARTIAL | Demo judul dan isi privat, buat, baca, ubah dan konfirmasi hapus. Entri baru menggunakan ID per draft. Backend belum memiliki operasi Diary. |
| H4 | PARTIAL | ViewModel memisahkan journal berdasarkan akun, role, instance dan mode. Home mengamati penyimpanan, layar kembali melalui host existing. Data demo dalam memori, hilang saat proses berakhir. |
| H5 | PARTIAL | Sapaan H1.1, LUMI mengikuti mood yang dipilih, status check-in dan grafik Home tujuh hari. Perkembangan M15/M15b menampilkan mood dan tidur 7/30 hari beserta riwayat. Data klinis dan follow-up menunggu kontrak PIC. |
| H6 | PARTIAL | Profil membaca me, menampilkan retry bila gagal, nama demo bisa diedit. Reduced motion dan logout memakai foundation. M45 menyimpan preferensi demo sesi aktif, termasuk jam pengingat simulasi dan personalisasi Home. Daftar grant dan edit profil online masih menunggu kontrak. |
| H7 | PARTIAL | Photo Picker, pratinjau, batal, gunakan avatar bitmap di memori dan hapus dengan konfirmasi untuk demo. CameraX membutuhkan persetujuan dependency. Upload privat dan kontrak avatar server BLOCKED. Paritas visual seluruh variasi belum diverifikasi. |

## Perubahan

- Shared: navigation/CalmaNavHost.kt dan ShellPage.kt. Adapter baru navigation/StudentContent.kt dan StudentIdentity.kt. Registry route hanya dibaca.
- feature/student: StudentHome.kt, StudentSessionModel.kt, StudentJournal.kt, StudentJournalScreens.kt, StudentProgress.kt dan DemoSettings.kt. Data sesi sintetis tidak ditulis ke Room atau DataStore.
- Pengujian: StudentJournalTest.kt, StudentProgressTest.kt dan StudentJournalFlowTest.kt. Dokumen: HAQQI_PROGRESS.md, STUDENT_INTEGRATION.md dan laporan ini.
- Frame tidur, stres, editor Diary dan privasi dibaca secara terarah. Kualitas tidur, judul dan catatan opsional merupakan field demo berdasarkan Figma dan membutuhkan kesepakatan schema sebelum penggunaan online.

## Integrasi dan QA

1. Haqqi dan Aufa tinjau diff lokal serta ulangi alur dua akun, rotasi, font besar, TalkBack, pemilih foto batal, logout dan expiry saat profil sedang dimuat. Periksa keyboard, safe area, detail riwayat, batas input, percobaan simpan ganda serta edit/hapus.
2. Sepakati operasi terotorisasi untuk check-in, Diary, profil, avatar dan daftar grant. Uji akses silang, kegagalan, retry, offline, idempotensi dan pencabutan sebelum integrasi online. Tidak ada akses cloud dalam batch ini.
3. Rayhan memasok ringkasan yang diizinkan. Farhan memasok follow-up released serta kode FARHAN-01. Farhan dan Adit menyepakati snapshot publik lengkap. Adit dan Haqqi menyepakati tujuan, grant dan revocation untuk akses konteks pilihan pengguna.
4. Aufa membandingkan variasi dengan frame final dan mencatat severity serta hasil retest. Kamera, pengiriman notifikasi aktual, layanan online dan validasi visual lintas perangkat tetap terbuka.

## Hasil pengujian aktual

| Batch demo | Bukti |
|---|---|
| Sebelum M15/M45 | 31 unit test lulus. Suite emulator awal 26/27, kemudian retest 6/6 dan regresi lengkap API 35 lulus 28/28 dalam 98,691 detik. |
| Setelah M15/M45 | assembleDebug dan assembleDebugAndroidTest berhasil, kedua APK terpasang di API 35. lintDebug selesai, 0 error dan 22 warning. |
| Unit terfokus | StudentProgressTest lulus 1/1 untuk batas 7/30 hari lintas tahun, tanggal di luar periode, tidur nol dan data kosong. |
| Emulator terfokus | StudentJournalFlowTest lulus 4/4 dalam 26,574 detik setelah perubahan grafik terakhir. Mencakup 480 menit tidur, pergantian periode, data kosong, riwayat, preferensi demo, efek personalisasi pada Home, Diary dan profil. |

Screenshot emulator di [folder bukti](evidence/haqqi-student/), termasuk [periode kosong](evidence/haqqi-student/progress-empty.png) dan [periode 30 hari](evidence/haqqi-student/progress-30.png). Perkembangan memakai sesi dan tanggal lokal. Titik yang tidak memiliki pengukuran dibiarkan kosong. Untuk online diperlukan handler riwayat terotorisasi. Personalisasi Home pada M45 mengatur tampilan lokal demo, dan pengingat yang disimpan adalah simulasi selama sesi.
