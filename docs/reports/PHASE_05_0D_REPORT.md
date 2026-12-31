# Calma · Foundation 5.0-D — Rekonsiliasi dan stabilisasi baseline

30 Desember 2026 · Fantastice Five · Android · `feat/local-persistence` · basis `f773ee8`

**Keputusan untuk review.** Baseline demo lulus dua putaran penuh. Build, unit test, lint dan pemeriksaan kontrak selesai. Tim dapat meninjau usulan 5.1. Implementasi penyimpanan lokal menunggu keputusan pada akhir laporan ini.

Acuan yang diperiksa meliputi [aturan proyek](../../AGENTS.md), [audit 5.0](PHASE_05_0_REPORT.md), [handoff](../DEVELOPMENT_HANDOFF.md), [alur tim](../TEAM_WORKFLOW.md), paket eksternal `D:\Calma_Handoff\` dan Figma aktif. Laporan 5.0 sudah ada sebagai berkas lokal di luar indeks Git saat pekerjaan dimulai dan tetap dipertahankan. Sumber akademik, paket eksternal dan desain tidak diubah.

## Penyebab kegagalan dan perbaikan

| Temuan 5.0 | Bukti dan batas kesimpulan | Perbaikan 5.0-D |
|---|---|---|
| Suite campuran, 8 lulus dan 9 gagal dari 17 | Lima kegagalan berasal dari prasyarat mode. Gradle menemukan kelas online ketika menjalankan demo. Memilih beberapa kelas secara manual sebelumnya hanya menghasilkan satu tes dalam XML. | Mode build memilih anotasi suite sebelum JUnit menjalankan tes. Dua putaran dilakukan tanpa filter kelas manual. |
| Kontrol Tentang Calma tidak ditemukan | Kegagalan di berkas DesignSystemUiTest.kt terjadi pada BaselineRegressionTest. Enam tes komponen terpisah dari alur Activity. Tes mengasumsikan aplikasi sudah menampilkan splash tamu. | Siapkan guest sebelum peluncuran, tunggu Mulai, lalu gulir ke kontrol info. Tetap periksa buka dan tutup info. |
| Tiga AccessFlowTest menunggu Mulai sampai 20 detik | Tes lama berbagi penyimpanan demo dan tidak menjamin kondisi awal saat restore. Tes baru membuktikan sesi aktif yang sah membuka Home tanpa Mulai maupun Tentang Calma, juga setelah Activity dibuat ulang. | Rule terluar menyiapkan guest atau sesi aktif eksplisit. Rule Compose baru memulai Activity sesudah itu. Tetap uji logout, rekreasi, bantuan publik, registrasi, penolakan login dan perpindahan tiga role. |

Cacat yang terbukti adalah ketergantungan pada state awal yang tidak dikendalikan. Snapshot saat empat kegagalan asli tidak terekam. Tidak cukup bukti untuk menentukan sesi setiap kegagalan atau mengaitkan TransactionTooLargeException dengan Calma. Tidak ada perubahan timeout untuk menutupi kegagalan, bypass restore atau penghapusan guard.

### Isolasi suite

| Mode | Runner dan suite | Batas |
|---|---|---|
| demo | DemoRunner dan DemoSuite | Aplikasi instrumentasi menyediakan DemoStore dengan file terenkripsi dan alias Keystore khusus QA. Snapshot masing-masing skenario ditulis sebelum Activity dijalankan. Aplikasi demo biasa tetap memakai penyimpanan reguler. |
| test | AndroidJUnitRunner dan TestProjectSuite | OnlineAccessTest tetap memeriksa mode test. Tidak dijalankan. |
| dev | AndroidJUnitRunner dan DevOperatorSuite | CloudAuthTest tetap memerlukan mode, flag operator, paket dan konfigurasi yang benar. Tidak dijalankan. |

Filter menentukan cakupan normal Gradle. Pemeriksaan mode dan operator tetap berlaku secara terpisah. Jalur online, token dan otorisasi server tidak diubah. Emulator Medium_Phone dijalankan sementara dengan mode read-only tanpa menyimpan snapshot. Otorisasi ADB satu kali diberikan oleh pengguna. Tidak ada reset, penghapusan data pengguna atau penggantian kunci ADB.

## Bukti pengujian aktual

Gradle offline dari root dengan JBR Android Studio. Dua eksekusi terakhir menggunakan perintah instrumentasi yang sama. Ringkasan tiap metode dan durasi disalin dari XML sebelum digunakan kembali.

```powershell
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" :app:connectedDebugAndroidTest
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" :app:connectedDebugAndroidTest
python -X utf8 -B tests/validate_kit.py
git diff --check
```

| Pemeriksaan | Hasil |
|---|---|
| Build demo dan APK instrumentasi | Berhasil. Tugas build, unit dan lint terakhir selesai dalam 1 menit 26 detik. |
| JVM | 21 lulus, 0 gagal, 0 error, 0 dilewati. DesignSystem 4, DemoAuth 5, OnlineAuth dengan simulasi 9, BaselineViewModel 2, RouteContract 1. |
| Lint debug | 0 error dan 12 peringatan. GradleDependency 1, NewerVersionAvailable 4, DataExtractionRules 1, VectorPath pada wordmark 1, IconDensities 1, IconDuplicates 3 dan IconMissingDensityFolder 1. Tinjau aturan backup sebelum menambah data persisten. |
| [Demo 1](evidence/phase_05_0d/demo-1.md) · 2026-12-30T03:20:01 | 13 lulus, 0 gagal, 0 error, 0 dilewati. Gradle 2 menit 10 detik. |
| [Demo 2](evidence/phase_05_0d/demo-2.md) · 2026-12-30T03:26:38 | 13 lulus, 0 gagal, 0 error, 0 dilewati. Gradle 2 menit 12 detik. |
| Validator Kit | 57 rute unik, 404 frame, 45 operasi OpenAPI, 51 fixture skor dan 9 fixture aturan. Verifikasi statis terhadap status terkunci dan konfigurasi operasi dev. Tidak mengeksekusi SQL atau aturan klinis. |
| Mutasi negatif dalam memori | 7/7 ditolak oleh check_navigation. Duplikasi rute, role salah, alias lintas role, urutan tab terbalik, guard laporan hilang, frame di luar halaman mahasiswa dan bantuan publik yang dibatasi. |
| Tampilan showcase | Tangkapan layar Android Studio pada Home mahasiswa memperlihatkan empat tab terbaca, ikon buku Explore, Ocean Mist dan LUMI. Pemilihan Explore diperiksa lewat Compose pada showcase dan shell. |

Masing-masing putaran di Android 15 API 35 mencakup 6 tes komponen, 2 showcase, 1 info, 3 akses dan 1 restore. Total 13 metode unik yang sama dijalankan dua kali. Durasi beberapa metode bervariasi, termasuk inputSelectionAndLoadingStates dari 5,337 ke 31,142 detik. Dua keberhasilan belum membuktikan stabilitas pada semua perangkat. Rekreasi Activity tidak menghentikan proses. Tidak ada uji cloud, perangkat fisik, API minimum, TalkBack penuh atau perbandingan gambar otomatis dalam putaran ini.

## Rekonsiliasi spesifikasi

- [Addendum PRD v1.8.1](../PRD_ADDENDUM_v1.8.1.md) memisahkan keputusan yang disetujui dari rancangan PAIM. Dokumen sumber v1.8 tetap utuh. [Roadmap](../DEVELOPMENT_ROADMAP.md) memisahkan preferensi, metadata, sinkronisasi dan regresi.
- [Navbar Figma](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=353-10417) menjadi acuan **Home → Mind → Explore → Space**. Tab mengarah ke tujuan Kotlin bertipe. Explore memakai Education pada `student/education`. Alias desain `student/explore` tidak menambah deep link. Detail konten tetap dijaga. Care berada di Space. Tab psikolog dan admin tetap tiga per role.
- [Indeks Figma](../FIGMA_SCREEN_INDEX.md) mencakup 236 frame mahasiswa, 61 psikolog Android, 28 admin Android dan 79 desktop sebagai referensi tertunda. Jumlah frame termasuk variasi UI. [Rekonsiliasi navigasi](../NAVIGATION_AUTH_ANDROID.md) memetakan 20 usulan ke 5 path terdaftar, 1 alias dan 14 usulan tertunda.
- [Registry](../ANDROID_ROUTES.json) memuat 6 tujuan terimplementasi, 1 khusus demo, 32 shell, 1 shell pembuatan tanpa ID dan 17 tujuan terjaga. Nama composable dalam spesifikasi adalah acuan desain. Tes Kotlin mencocokkan serializer, kepemilikan role, keunikan tujuan tab dan urutan. Validator menghubungkan alias, status, guard dan frame per audiens.
- **Tersedia** meliputi fondasi sesi, navigasi, bantuan anonim dan shell tiga role. Auth online dan empat operasi Edge mengacu pada [bukti 4B](PHASE_04B_FINAL_REPORT.md). Sisa 41 operasi merupakan kontrak sasaran.
- **Masih dirancang** meliputi tur, pilihan izin, Community, moderasi, NARA, pemrosesan data kontekstual dan SPKK dua tahap. **Belum tersedia** meliputi katalog dan pemutar Explore, impor 47 item staging dan persistensi DataStore atau Room. Seluruh instrumen dan aturan klinis tetap nonaktif sampai validasi profesional. Tidak ada checklist PAB baru yang dinyatakan lulus dari desain saja.

## Perubahan berkas

| Kelompok | Berkas |
|---|---|
| Konfigurasi dan fixture | android/app/build.gradle.kts, androidTest/.../Suites.kt dan DemoRunner.kt baru, MainActivity.kt, AndroidDemoStore.kt |
| UI dan navigasi | Navigation.kt, ShellPage.kt, CalmaNavHost.kt, res/values/design_system.xml, res/drawable/nav_explore.xml baru |
| Tes Android | DesignSystemUiTest.kt, AccessFlowTest.kt, CloudAuthTest.kt, OnlineAccessTest.kt, DesignSystemTest.kt, RouteContractTest.kt |
| Kontrak | tests/validate_kit.py, architecture/USER_FLOW.mmd, assets/screen-index.json, docs/ANDROID_ROUTES.json, docs/FIGMA_SCREEN_INDEX.md |
| Acuan dan keputusan | AGENTS.md, README.md, docs/PRD.md, PRD_ADDENDUM_v1.8.1.md baru, DECISIONS_AND_GATES.md, DEVELOPMENT_HANDOFF.md, DEVELOPMENT_ROADMAP.md |
| Spesifikasi di docs | LOCAL_DATA_POLICY.md baru, TECHNICAL_DESIGN.md, DESIGN_SYSTEM.md, DESIGN_SYSTEM_ANDROID.md, NAVIGATION_AUTH_ANDROID.md, ADMIN_ANDROID_SPECIFICATION.md, API_SPECIFICATION.md, DATABASE_SCHEMA.md, AI_AGENT_SPECIFICATION.md, SPKK_SPECIFICATION.md |
| QA dan bukti | docs/PAB_IMPLEMENTATION_MAP.md, QA_HANDOFF.md, TESTING_PLAN.md, laporan ini dan dua rekap baru di evidence/phase_05_0d/ |

Tidak ada penghapusan berkas sumber. Perubahan spesifikasi database hanya berupa dokumentasi. Tidak ada akses Supabase, perubahan skema, deployment, perubahan identitas Git, staging, commit, push, checkout atau merge.

## Checkpoint review sebelum 5.1

[Matriks data lokal](../LOCAL_DATA_POLICY.md) mengatur pemilik, lingkungan, TTL usulan, logout, pergantian akun, kegagalan I/O dan invalidasi. Token tetap di mekanisme aman sebelumnya. DataStore hanya diusulkan untuk preferensi nonrahasia. Personalisasi Ruang Jeda, berbagi hasil SRQ, monitoring harian dan konteks LUMI semuanya default **nonaktif**. Akses kesehatan memerlukan pemeriksaan backend. Nilai lokal tidak memberikan grant.

- [x] Baseline dua putaran lengkap, bukti per metode, guard operator dipertahankan.
- [x] Registry, alias, acuan desain, keputusan produk, roadmap dan status teknis direkonsiliasi.
- [x] Kandidat `androidx.datastore:datastore-preferences:1.3.0` dicatat berdasarkan [rilis AndroidX](https://developer.android.com/jetpack/androidx/releases/datastore). Tidak ada pemasangan atau perubahan dependency.
- [ ] Tim meninjau navbar pada font besar dan perangkat kecil, TalkBack, reduced motion, gestur kembali, sesi aktif dan pemulihan setelah proses berhenti.
- [ ] Ratifikasi cakupan tur per akun atau instalasi, retensi setelah logout, TTL metadata publik 24 jam yang masih diusulkan untuk 5.2, penanganan data rusak dan pengecualian backup.
- [ ] Sepakati versi kebijakan, tujuan dan penerima sebelum implementasi preferensi sensitif. Pertahankan penolakan akses saat offline atau izin tidak dapat diverifikasi.
- [ ] Beri persetujuan terpisah untuk 5.1. Setelah disetujui, periksa metadata AAR, minSdk, minCompileSdk, Kotlin dan dependensi transitif pada toolchain proyek sebelum menerima kandidat. Kompatibilitas biner belum diuji.

**Berhenti di 5.0-D.** Perubahan lokal menunggu review empat developer dan QA. Belum ada implementasi 5.1 atau Room.
