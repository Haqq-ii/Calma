# Calma · Foundation 5.1 — DataStore Preferences dan audit visual

Fantastice Five · Android · 30 Desember 2026 · branch `feat/local-persistence` · basis `f773ee8`

**Checkpoint review.** Baseline demo lulus dan siap ditinjau. Desain masih sesuai sebagian. Phase 5.2 belum dimulai dan menunggu persetujuan.

[Perbandingan Figma, Android awal dan akhir](evidence/phase_05_1/visual/README.md) · [Matriks kebijakan](../LOCAL_DATA_POLICY.md) · [Regresi](evidence/phase_05_1/tests.md) · [Roadmap](../DEVELOPMENT_ROADMAP.md)

## Preflight dan keputusan

- Branch sesuai. Perubahan 5.0-D dan laporan 5.0 sudah ada saat pekerjaan dimulai. Bukti lama dipertahankan. AGENTS, laporan 5.0-D, addendum PRD 1.8.1, kebijakan, roadmap, handoff tim dan sembilan berkas paket eksternal dibaca kembali. Review tim dan keputusan penyimpanan dikonfirmasi pengguna.
- [Rilis AndroidX](https://developer.android.com/jetpack/androidx/releases/datastore) dan lookup Android Studio mengonfirmasi Preferences DataStore **1.3.0 stabil**. Sebelum mengubah version catalog, skrip Gradle sementara menyuntikkan kandidat ke modul app. Resolusi debugRuntimeClasspath, inspeksi metadata AAR, checkDebugAarMetadata, processDebugMainManifest dan compileDebugKotlin lulus dalam 25 detik.
- AAR core, preferences-core, datastore dan preferences Android memerlukan minSdk 24, minCompileSdk 34 dan AGP 8.1.1. Proyek memakai minSdk 26, compile/target 37, AGP 9.4.1, Kotlin 2.3.21 dan Gradle 9.6.0. Resolusi mencakup datastore-core-okio-jvm, preferences-proto dan external-protobuf 1.3.0, Okio 3.17.0, atomicfu 0.28.0, Kotlin stdlib 2.3.21, coroutines 1.10.2 dan serialization 1.9.0. Hanya dependency langsung DataStore yang ditambahkan. Tidak ada upgrade toolchain, Room atau KSP.
- Awalnya allowBackup=false tanpa aturan ekstraksi. Menurut [panduan Android Backup](https://developer.android.com/identity/data/autobackup), perangkat tertentu masih dapat melakukan transfer antarperangkat. Manifest sekarang menyertakan fullBackupContent dan dataExtractionRules untuk jalur lama, cloud dan transfer perangkat. Berkas preferensi berada di noBackupFilesDir. Tidak ada pengujian restore backup lintas OEM.
- Knowledge Base lokal demo-rules-v1 tetap DRAFT_NOT_VALIDATED. Seed handoff 0.1-design memuat sembilan aturan dengan clinical_validation_required dan deployment_enabled=false. Rekonsiliasi fakta, prioritas, sumber, izin dan validasi profesional belum selesai. Tidak ada impor, eksekusi klinis atau pengaktifan instrumen.

## Penyimpanan, lifecycle dan privasi

[PreferenceProvider](../../android/app/src/main/kotlin/com/fantasticefive/calma/core/preferences/PreferenceProvider.kt) menyediakan satu repository per proses menggunakan application context dan scope IO dengan SupervisorJob. Dua berkas per mode memisahkan pengaturan instalasi dan tur. Build demo, test dan dev memakai sandbox paket berbeda. Instrumentasi memiliki direktori dan snapshot terenkripsi QA sendiri. [Kontrak repository](../../android/app/src/main/kotlin/com/fantasticefive/calma/core/preferences/CalmaPreferences.kt) mengembalikan Flow model bertipe. AuthViewModel mengamati sesi, Compose membaca dengan lifecycle.

| Kunci | Lokasi dan klasifikasi | Nilai serta masa berlaku |
|---|---|---|
| reduced_motion | app, Boolean umum | false. Switch profil bertahan setelah logout. Menonaktifkan animator sistem tetap dihormati. |
| onboarding_version | app, Int umum | Tidak ada hingga pengguna menyelesaikan halaman terakhir versi 1. Lewati tidak menandai selesai. Mulai menuju login pada versi yang sudah selesai, dengan opsi melihat panduan lagi. |
| tour_owner | tour, String pseudonim | Pencocokan lokal memakai digest atas mode, penanda acak login, peran dan subjek. Tidak menyimpan subjek mentah. Bukan sumber otorisasi. |
| tour_version | tour, Int khusus akun | Default belum selesai. Versi 1 hanya terbaca dengan pemilik yang cocok. Belum ada UI tur penuh. |

Penanda login disimpan bersama sesi terenkripsi yang ada dan dipakai lagi setelah restore yang terverifikasi. Snapshot lama tanpa penanda memperoleh nilai baru. Identitas dan role online tetap diperiksa melalui backend. Sesi aktif baru mendapat penanda baru. Tulisan tur memeriksa ulang sesi sebelum dan di dalam transaksi. Saat Restoring, Guest, PendingConsent atau pemilik tidak cocok, status tur kembali ke default. Logout dan pergantian pemilik membersihkan berkas tur tanpa menyentuh pengaturan umum.

Bila terjadi I/O atau korupsi, pembacaan menghasilkan default aman beserta jenis masalah. Penulisan melaporkan kegagalan. Aplikasi memberi peringatan dan tidak mengganti berkas yang rusak secara otomatis. Bila penghapusan gagal, data lama dapat tertinggal sampai pemulihan. Penanda sesi dan verifikasi pemilik mencegah pemakaian ulang lintas login. Aliran baca yang sudah berhenti karena kegagalan perlu dikoleksi ulang setelah sumber pulih.

Personalisasi Ruang Jeda, berbagi hasil SRQ, monitoring harian dan konteks LUMI tetap nonaktif tanpa kunci persisten. Tidak ada token, sandi, hasil, diary, percakapan, grant atau data klinis dalam preferensi. Tidak ada kontrak berbagi data baru. Verifikasi izin yang gagal tidak boleh digantikan nilai lokal.

## Visual dan aksesibilitas

MCP Figma membaca [Design System](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-26834), [Home](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27352), [Splash](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27207), [capsule](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=353-10417), autentikasi, tab mahasiswa dan dashboard staf. [Inventaris fill](evidence/phase_05_1/visual/fills.json) mencatat 325 frame Android dan komponen Explore. Delapan variasi latar membedakan Home, akses, Mind, percakapan, Explore, Space, psikolog dan admin.

Temuan Home terkonfirmasi. Gradasi vertikal berubah dari 0/26/67/100% menjadi 0/25/72/100%. Kartu, bayangan ink, ukuran LUMI, mood, tipografi, label luar input, tombol, ikon dan indikator navbar disesuaikan. Aset lokal asli dipertahankan, termasuk pembeda ekspresi nonwarna Android dari 2.1. Tanda demo, info, bantuan tanpa login, navigasi profil dan guard tetap ada. Konten dashboard, katalog, tur dan konsultasi penuh di luar cakupan. Tidak ada klaim paritas semua layar.

Pengujian Compose pada lebar efektif 280 dp dengan skala font 1,6 dan reduced motion memverifikasi empat Tab, aksi klik, sasaran minimal 48 × 48 dp serta tepat satu pilihan aktif. Ini simulasi lebar komponen dalam AVD, belum mencakup perangkat fisik kecil. Gestur Back di tepi kiri AVD membawa showcase dari [Explore](evidence/phase_05_1/visual/gesture-start.png) kembali ke [Home](evidence/phase_05_1/visual/gesture-return.png). Dump hierarki dari shell tidak tersedia untuk gestur ini. Bukti berdasarkan dua screenshot aktual.

TalkBack 15 terikat, touch exploration aktif dan showcase berada di depan. [Tangkapan fokus](evidence/phase_05_1/visual/talkback.png) memperlihatkan bingkai hijau pada ikon notifikasi. Pencarian ID fokus melalui dumpsys tidak menghasilkan kecocokan. Pengaturan layanan dipulihkan dan diperiksa kembali. Pelafalan serta urutan fokus lengkap belum diuji. [Explore saat TalkBack aktif](evidence/phase_05_1/visual/talkback-navbar.png) memperlihatkan tab terpilih, tetapi bingkai fokus tetap pada notifikasi. Injeksi gestur tidak membuktikan perpindahan fokus pembaca layar ke tab.

## Hasil pengujian

| Pemeriksaan | Hasil akhir |
|---|---|
| Validator Kit | Lulus. 57 rute, 404 frame di lima halaman, 45 operasi, 51 fixture skor dan 9 fixture logika. Pemeriksaan statis, tanpa SQL. |
| Build demo debug, APK test, unit dan lint | Berhasil dalam 38 detik. APK untuk pengujian demo saja. |
| JVM | 26 lulus. 0 gagal, error atau dilewati. Lima tes baru meliputi default privasi, pergantian akun dan role, penolakan penulis lama, versi dan kegagalan storage. Tes OnlineAuth memakai simulasi. |
| Lint | 0 error, 11 peringatan. GradleDependency 1, NewerVersionAvailable 4, VectorPath 1, IconDensities 1, IconDuplicates 3 dan IconMissingDensityFolder 1. DataExtractionRules tidak muncul lagi. |
| Instrumentasi demo awal | 17/18. VisualEvidenceTest gagal saat transisi PendingConsent. Navigation menerima callback lifecycle di luar main thread. Rule Activity v1 memakai dispatcher yang dapat langsung melanjutkan kolektor di thread pemancar. |
| Regresi lengkap setelah perbaikan | 18/18 lulus dalam 1 menit 38 detik. 0 gagal, error atau dilewati. Rule Activity yang terkait dipindahkan ke Compose test v2 dengan antrean StandardTestDispatcher. Termasuk tiga role, empat tab, bantuan publik, login ditolak, consent akun, penolakan moderator, logout, Activity.recreate, ukuran kecil dan reduced motion. |
| DataStore nyata pada AVD | Berkas ditutup dan dibuka ulang. Isi demo tidak muncul pada mode test dan dev dalam fixture lokal. Berkas protobuf yang sengaja dirusak tetap identik setelah percobaan baca dan tulis gagal. I/O umum diuji lewat fake JVM. |
| Pengambilan bukti | 2/2 tes perbandingan khusus lulus, 56,718 detik sesudah koreksi. Sepuluh tampilan per sisi. Bukan metode tambahan pada total 18. |
| Proses baru | Seed 1/1, 4,260 detik. Force-stop hanya aplikasi demo pada AVD sementara. PID lama tidak berjalan. Restore 1/1, 6,016 detik dengan PID berbeda. Status sesi, tur dan preferensi umum pulih. Logout menghapus tur dan mempertahankan pengaturan umum. |

Percobaan teknis sebelumnya mencakup kompilasi ketika penulisan antarmuka belum selesai, benturan DEX dua build, kegagalan PixelCopy, gulir dialog, frame transisi dan AVD yang berhenti. Bukti di atas memakai eksekusi berurutan setelah perbaikan dan pengambilan ulang yang diperiksa. Tidak ada reset emulator, penghapusan data pengguna, atau perubahan guard operator. Pengujian sesi jaringan langsung, server revoke, refresh cloud, kegagalan disk fisik, proses mati oleh LMK dan backup perangkat nyata belum dilakukan.

## Berkas

- Build dan backup meliputi `gradle/libs.versions.toml`, `android/app/build.gradle.kts`, `src/main/AndroidManifest.xml` serta dua berkas baru `res/xml/backup_rules.xml` dan `data_extraction_rules.xml`.
- Sumber Kotlin relatif terhadap `android/app/src/main/kotlin/com/fantasticefive/calma/`. Baru di core/preferences adalah CalmaPreferences.kt dan PreferenceProvider.kt. Perubahan pada MainActivity.kt, feature/auth/data/OnlineAuthRepository.kt, feature/auth/ui/AuthViewModel.kt, AuthForms.kt, AccessScreens.kt, navigation/CalmaNavHost.kt dan ShellPage.kt.
- Desain meliputi core/designsystem/CalmaTheme.kt, Controls.kt, Lumi.kt, Navigation.kt dan Surfaces.kt serta showcase/ShowcaseActivity.kt pada debug.
- Tes baru PreferencesTest.kt, PreferenceDeviceTest.kt dan VisualEvidenceTest.kt. Penyesuaian DemoRunner.kt, DesignSystemUiTest.kt dan AccessFlowTest.kt. Guard dev/test tetap. Tidak ada dependency framework tes tambahan.
- Dokumentasi di docs meliputi LOCAL_DATA_POLICY.md, TECHNICAL_DESIGN.md, DEVELOPMENT_ROADMAP.md, DEVELOPMENT_HANDOFF.md, TESTING_PLAN.md, DECISIONS_AND_GATES.md, DESIGN_SYSTEM.md dan DESIGN_SYSTEM_ANDROID.md. Keluaran baru berupa laporan ini dan folder evidence/phase_05_1.

## Keputusan berikutnya

- [ ] QA meninjau screenshot pada zoom normal, keterbacaan, fokus TalkBack dan perangkat fisik API minimum.
- [ ] Tinjau kegagalan I/O berkepanjangan, pemulihan berkas rusak dan transfer antarperangkat. Validasi jalur online hanya pada pengujian terpisah yang disetujui.
- [ ] Putuskan apakah metadata publik memerlukan cache offline, TTL, hak publikasi dan strategi invalidasi. TTL 24 jam masih usulan.
- [ ] Minta persetujuan khusus sebelum memulai 5.2. Belum ada Room, sinkronisasi, akses Supabase, perubahan skema, deployment, staging, checkout, commit, push atau merge.
