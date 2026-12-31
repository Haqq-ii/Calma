# Calma · Foundation Phase 5.0 — Audit revisi PAIM

30 Desember 2026 · Fantastice Five · Android · 4 developer dan 1 QA

**Keputusan audit — siap direview, implementasi 5.1 masih ditahan.** Fondasi Phase 1–4B tetap dipertahankan. Perubahan produk memerlukan rekonsiliasi PRD, model izin, navigasi serta lingkup penyimpanan. Persetujuan branch saat ini terbatas pada audit, baseline demo dan laporan 5.0. Tidak ada implementasi, instalasi dependency, migrasi, koneksi ke Supabase, provisioning, deployment atau perubahan Figma. Satu keluaran dokumentasi berupa laporan ini.

## Acuan, ruang lingkup dan status Git

- Branch lokal `feat/local-persistence`, HEAD `f773ee8acad4701d2decb54138d3a84439d690f3` (merge PR #7). Sebelum audit, working tree bersih. Origin fetch dan push mengarah ke Haqq-ii/Calma. Identitas remote diperiksa dari konfigurasi lokal tanpa fetch.
- Snapshot handoff `feat/android-backend-integration` pada `97c63f42722d537be628c0108897c04bcbeead98` adalah leluhur HEAD lokal. `git merge-base --is-ancestor` keluar 0 dan `git diff --stat` antarkedua commit kosong. Selisih nama branch dan commit tidak menghilangkan implementasi 4B.
- Prompt Downloads dan salinan handoff cocok. [Manifest lokal](file:///D:/Calma_Handoff/manifest.json) cocok dengan SHA-256 dari 8/8 berkas yang didaftarkan. [Addendum](file:///D:/Calma_Handoff/docs/PHASE_05_HANDOFF.md), [indeks Figma](file:///D:/Calma_Handoff/docs/FIGMA_ACTIVE_INDEX.md), [usulan rute](file:///D:/Calma_Handoff/docs/ROUTE_DELTA_PROPOSAL.json), [acceptance QA](file:///D:/Calma_Handoff/docs/QA_AND_ACCEPTANCE.md) dan dua seed dibaca sebagai bahan review. Tidak ada impor.
- [AGENTS](../../AGENTS.md), [PRD](../PRD.md), bagian terkait PRD sumber v1.8 serta Final Project PAIM/PAB, [handoff](../DEVELOPMENT_HANDOFF.md) dan [aturan tim](../TEAM_WORKFLOW.md) masih mengacu pada baseline sebelumnya. PRD sumber dan Final Project PAIM menyebut tiga tab. Keputusan penggantian perlu ditulis dan disetujui sebelum mengubah navigasi.
- [Laporan 4B](PHASE_04B_FINAL_REPORT.md) adalah bukti historis untuk Auth dan integrasi dev. Tidak ada pengujian ulang cloud, email nyata, grant/revoke langsung atau akun yang dibuka kembali dalam 5.0. Temuan DB berdasarkan berkas SQL, bukan inspeksi database cloud.

## Baseline lokal 5.0-C

Windows 11, JBR 25.0.4.1, Gradle 9.6.0, AGP 9.4.1, Kotlin 2.3.21, Java target 17, minSdk 26, compile/target 37. Compose BOM 2026.09.00, Navigation 2.9.8, Lifecycle 2.11.0, Retrofit dan converter 3.0.0, Serialization 1.9.0, Coroutines 1.10.2. Gradle memetakan `:app` ke `android/app`.

Perintah efektif di PowerShell dari root dengan JAVA_HOME mengarah ke JBR Android Studio. Pemanggilan instrumentasi kedua dan ketiga memakai filter kelas untuk membedakan regresi demo dan prasyarat mode lain.

```powershell
python -X utf8 -B tests/validate_kit.py
.\gradlew.bat --offline --version
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" projects :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --rerun-tasks
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" :app:connectedDebugAndroidTest
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" "-Pandroid.testInstrumentationRunnerArguments.class=com.fantasticefive.calma.core.designsystem.BaselineRegressionTest,com.fantasticefive.calma.core.designsystem.DesignSystemUiTest,com.fantasticefive.calma.core.designsystem.ShowcaseUiTest,com.fantasticefive.calma.navigation.AccessFlowTest" :app:connectedDebugAndroidTest
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" "-Pandroid.testInstrumentationRunnerArguments.class=com.fantasticefive.calma.navigation.AccessFlowTest" :app:connectedDebugAndroidTest
```

| Bukti aktual | Lulus | Gagal | Dilewati | Catatan |
|---|---:|---:|---:|---|
| Validator Kit | 1 | 0 | 0 | Exit 0. Memeriksa 51 fixture skor mekanis, 9 fixture logika lama, 45 operasi OpenAPI, 57 rute, struktur dokumen dan rujukan lama. |
| Gradle build, unit dan lint | 1 build | 0 | — | BUILD SUCCESSFUL, 54 tugas dieksekusi dalam 1m27s. |
| [Unit test](../../android/app/build/reports/tests/testDebugUnitTest/index.html) | 21 | 0 | 0 | XML berisi desain 4, demo 5, Retrofit simulasi 9, baseline 2 dan kontrak rute 1. |
| [Lint debug](../../android/app/build/reports/lint-results-debug.html) | Selesai | 0 error | — | 12 warning, terdiri atas 5 saran versi, 1 DataExtractionRules, 1 VectorPath dan 5 ikon. |
| Instrumentasi tanpa filter, Medium_Phone Android 15 API 35 | 8 | 9 | 0 | Gradle gagal. Total 17 menurut XML, termasuk 5 kegagalan prasyarat mode. |
| Filter gabungan | 1 | 0 | 0 | Hanya infoToggleStillWorks tercatat dalam XML. Tidak dihitung sebagai empat kelas lulus. |
| Filter AccessFlowTest | 3 | 0 | 0 | Tiga role, tab dan logout, bantuan anonim dan pembuatan akun, validasi dan penolakan login. |

**Interpretasi QA.** Dua belas tes UI demo berbeda pernah lulus dalam rangkaian ini (8 + 1 + 3). Tidak ada satu run penuh yang hijau. [Hasil Gradle instrumentasi](../../android/app/build/reports/androidTests/connected/debug/index.html) dan XML pada direktori output yang sama diperbarui setiap eksekusi. Ringkasan di atas mencatat tiap putaran sebelum ditimpa.

- Run pertama menghasilkan empat AssumptionViolatedException dari CloudAuthTest.kt:20 (dev dan opt-in operator) dan satu dari OnlineAccessTest.kt:26 (test). XML menghitungnya sebagai failure, bukan skipped. Backend tidak dipanggil oleh kelima tes itu. Pisahkan pemilihan kelas sebelum menjalankan suite berdasarkan mode. Jangan menghilangkan pengaman operator.
- DesignSystemUiTest.kt:199 tidak menemukan “Tentang Calma”. AccessFlowTest.kt:22, 52 dan 118 kehabisan waktu 20 detik menunggu “Mulai”. Layar awal bergantung pada restore dan status tamu. Hasil terpisah tidak membuktikan akar masalah. Ada kemunculan TransactionTooLargeException pada log perangkat tanpa atribusi yang cukup ke Calma. QA perlu merekam state awal dan lifecycle tanpa data pengguna, menguji kondisi guest dan sesi pulih terpisah, lalu memeriksa stabilitas suite demo penuh. Tidak ada reset perangkat atau perubahan kode untuk mendapatkan hasil lulus.
- Validator masih mengunci angka 57 rute, 45 operasi dan 15 frame admin lama. Bukti lulus menunjukkan konsistensi internal Kit v1.2 saja.

## Audit implementasi dan prioritas

Lokasi Kotlin di bawah [paket utama](../../android/app/src/main/kotlin/com/fantasticefive/calma/). Nomor baris merujuk HEAD audit. P0 harus diputuskan sebelum bagian terkait dikerjakan. P1 mencakup penyesuaian modul setelah fondasi siap. P2 ditunda sampai gate Android.

### P0 · sesi, privasi dan data lokal

| Berkas | Kondisi yang ditemukan | Diff yang diusulkan untuk review |
|---|---|---|
| [settings.gradle.kts](../../settings.gradle.kts), [build modul](../../android/app/build.gradle.kts), [katalog](../../gradle/libs.versions.toml) | Satu modul :app, Kotlin/Compose, Material 3, Lifecycle, Retrofit dan serialization. Tidak ada dependency langsung DataStore, Room atau plugin KSP. | Pertahankan root, module path dan version catalog. Verifikasi dokumentasi resmi, kompatibilitas AGP/Kotlin/KSP dan dependency graph sebelum memilih versi. Jangan menambah Room pada 5.1. |
| MainActivity.kt, [manifest](../../android/app/src/main/AndroidManifest.xml) | Demo eksplisit, dev default, test terpisah. Paket demo dasar, dev .dev, test .qa. Izin INTERNET tersedia. HTTP cleartext dan backup dinonaktifkan. | Pertahankan pemilihan target dan publishable key tunggal. Sediakan satu pemilik penyimpanan per file pada application context. Jangan membaca key atau membuka QA cloud dari demo. |
| feature/auth/data/AndroidDemoStore.kt, OnlineAuthRepository.kt:15–34, 144–208, 246–261 | AtomicFile, noBackupFilesDir, AES-GCM dan Keystore. Refresh token dan ID per proyek, access token di memori. Rotasi terserialisasi, verifikasi /me, logout lokal lebih dahulu. | Jangan migrasikan token ke preferensi atau tabel. Buang cache sesi saat logout, revokasi, perubahan akun dan peran. Uji kegagalan penghapusan dan restore offline. Kegagalan logout server harus terlihat. |
| AuthRepository.kt, AuthViewModel.kt, AuthForms.kt, OnlineAuthRepository.kt:107–130 | Restoring, Guest, PendingConsent dan Active. Dua centang sekarang untuk pembuatan akun. Signup mahasiswa setelah persetujuan, sandi sementara, konfirmasi eksternal. | Pisahkan persetujuan kebijakan akun berversi dari empat pilihan opsional. Tentukan kapan tour dimulai setelah login terverifikasi. Jangan menautkan preferensi prakonfirmasi ke akun berikutnya. |
| CalmaApi.kt, OnlineAuthRepository.kt:37–75, 210–244 | DTO bertipe, timeout, retry satu kali setelah 401. 403 dan 409 ditangani. 422 masih menjadi Unexpected. Policy dev kosong, test dibatasi test-4a-v1. | Petakan 422 ke validasi aman. Pisahkan konflik, limit, retry dan hasil mutasi belum diketahui. Jangan replay timeout. Uji ganti akun saat request tertunda dan cegah hasil lama menimpa sesi baru. |
| [ROOM_ERD](../../architecture/ROOM_ERD.mmd), [desain teknis](../TECHNICAL_DESIGN.md) | ERD merancang metadata edukasi dan draf terenkripsi. ownerKey dan cachedAt belum menetapkan pemisahan lingkungan, masa berlaku atau penghapusan. Desain menyebut cache izin. | Definisikan klasifikasi, namespace, TTL, wipe dan kebijakan publikasi. Room tidak memberi hak baca. Tanpa kebutuhan disetujui, jangan menyimpan draf klinis, isi diary, chat, hasil atau assignment. |

### P0 · navigasi, desain dan akses

- [Routes.kt](../../android/app/src/main/kotlin/com/fantasticefive/calma/navigation/Routes.kt#L194) dan [CalmaNavHost.kt](../../android/app/src/main/kotlin/com/fantasticefive/calma/navigation/CalmaNavHost.kt#L48) memisahkan graph, mengganti controller menurut instance sesi, serta memeriksa role dan konteks saat membuka dan merender. Bantuan tersedia sejak restore. Reset hanya demo. Detail dengan ID, preview avatar dan laporan admin tetap dibatasi. Pertahankan guard dan validasi server, termasuk ketika membuka kembali back stack.
- [Registry v1.2](../ANDROID_ROUTES.json) memuat 57 rute unik, terdiri atas 7 shared, 29 mahasiswa, 11 psikolog dan 10 admin. Ada 57 deklarasi bertipe dan 50 pendaftaran melalui fungsi page yang berujung pada guard atau ShellPage. RouteContractTest mencocokkan daftar deklarasi dan registry, tetapi tidak membuktikan seluruh layar berfungsi.
- [Navigation.kt](../../android/app/src/main/kotlin/com/fantasticefive/calma/core/designsystem/Navigation.kt#L81) dan [ShellPage.kt](../../android/app/src/main/kotlin/com/fantasticefive/calma/navigation/ShellPage.kt#L21) menyimpan dua daftar terpisah dan memasangkan tab ke rute lewat indeks. Menambah Explore di satu sisi saja berisiko salah tujuan atau melampaui ukuran daftar. Satukan metadata tab dan tujuan bertipe per role, lalu uji urutan, back stack dan isolasi tiga role. Pertahankan tab psikolog dan admin.
- ShellPage.kt:66–103 dan 123–142 masih menaruh header dalam kolom scroll, mood hanya membuka tujuan, edukasi di Space dan konsultasi langsung di Mind. Bedakan akses cepat dari kepemilikan fitur. Care tetap di Space, konsultasi tanpa SRQ wajib bisa diakses. Hindari menampilkan shell sebagai fitur selesai.
- Seluruh 18 token warna [Ocean Mist](../../assets/design-tokens.json) cocok nama dan nilai dengan CalmaTheme.kt. Plus Jakarta Sans, ukuran sentuh 48 dp, LUMI dan pilihan mood dapat dipakai kembali. CalmaTheme menerima reducedMotion dengan default false, MainActivity belum memasok preferensi persisten. Perbarui showcase, navigasi, aset Explore dan tes lebar sempit bersama. Uji header tetap, keyboard, insets, teks besar, TalkBack dan animasi terbatas.

### P0 · backend dan keselamatan

Audit SQL statis atas [tujuh migrasi](../../supabase/migrations/), tanpa membuka basis data. Migrasi 001 mendefinisikan 37 tabel public. Migrasi 002–003 mengatur izin dan integritas, 004–005 mengikat masa keanggotaan, pencabutan, penutupan kasus dan hasil historis, 006–007 mengatur provisioning, gateway, policy, claims dan audit. SQL 001 mengaktifkan RLS. Dispatch 007 memeriksa profil aktif dan menulis audit. result_access pada 005:314 memeriksa grant induk, penerima, kasus, periode dan hasil. Pertahankan role immutable, periode baru tanpa warisan akses dan izin eksplisit per hasil historis. Tidak ada pembuktian ulang RLS cloud pada audit ini.

[OpenAPI](../../api/openapi.yaml) memiliki 45 operasi rancangan. [Handler](../../supabase/functions/calma/handler.mjs#L14), kedua manifest proyek dan CalmaApi mengekspos empat operasi Edge, yaitu GET /me, GET /cases, POST /consents dan POST /consents/{id}/revoke. Auth terpisah. Pertahankan allowlist target, verifikasi identitas Supabase, claims PostgREST dan role profil server. Keberadaan path dalam spesifikasi tidak membuktikan deployment.

| Pilihan pada [frame preferensi](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-33644) | Kontrak dan keputusan yang dibutuhkan |
|---|---|
| Personalisasi Ruang Jeda | Tidak ada scope personalisasi. Rekomendasi berbasis check-in membutuhkan tujuan dan izin server. Jika tidak sah, gunakan editorial umum. |
| Berbagi SRQ | care.results tidak otomatis memberi akses ke jawaban mentah atau ke NARA. Bedakan ringkasan, jawaban, penerima manusia dan pemrosesan AI. |
| Monitoring harian | care.checkins untuk pihak berwenang sesuai periode. Tetapkan ringkasan minimum, rentang waktu, penerima dan masa berlaku. |
| Konteks LUMI | Uji kesesuaian lumi.checkins. Jangan mengaktifkan lumi.chat atau lumi.diary lewat satu pilihan. Diary dan chat LUMI tetap privat. |

Keempat opsi default mati. Atur nanti mengosongkan keempat opsi dan mask. Nilai lokal tidak dapat membuat grant atau membuktikan revokasi berhasil. Backend harus memeriksa subjek, tujuan, scope, policy_version, case_id, grantee_id, membership_id aktif dan result_id bila diperlukan. Bila izin sah dan konteks sama, hindari konfirmasi berulang. Jika penerima, versi atau tujuan berubah, minta konfirmasi terarah. Penolakan tetap mengizinkan konsultasi tanpa konteks tersebut. Saat offline, hentikan pemakaian konteks, sembunyikan cache terkait dan tunjukkan status belum terverifikasi. Jangan membuka grant dev.

[Registry klinis](../../clinical/instruments.json) memuat lima instrumen LOCKED_FOR_CLINICAL tanpa butir resmi. [Aturan lama](../../clinical/rules.json) berstatus DRAFT_NOT_VALIDATED, berisi tujuh aturan dan masih merujuk PRD v1.6. Sembilan aturan handoff adalah rancangan berbeda dengan sepuluh fixture, deployment_enabled dan seluruh production_enabled bernilai false. Jangan menggabungkan rule ID atau menganggap fixture Kit memvalidasi seed baru.

Ikuti kontrak rancangan SRQ-20 tanpa mengaktifkannya. Dua puluh jawaban lengkap, jumlah mekanis 0–20, uji 0/5/6/20 dan jawaban kosong. Sinyal butir 17 harus dapat mendahului submit dan skor, termasuk total rendah. Safety tetap mengalahkan alur rutin. Kandidat dari pola berizin hanya untuk klarifikasi. Rekomendasi memerlukan fakta terkonfirmasi, versi dan sumber, validasi independen serta persetujuan psikolog sebelum assignment PHQ-9, GAD-7, PSS-10 atau ISI. Tidak ada diagnosis otomatis atau katalog bebas.

### P1 · modul dan kontrak yang belum selaras

| Area | Bukti | Perubahan yang perlu disetujui |
|---|---|---|
| Home, Mind dan Explore | Home 350:27352, keadaan kosong 350:27660, Mind 350:29886, Explore 350:30357. Android masih menampilkan pintasan dan shell. | Mood terpusat, pintasan, carousel editorial Ruang Jeda serta rekomendasi hanya bila sah. Mind untuk pemeriksaan. Migrasikan akses edukasi tanpa memutus tautan lama. |
| Katalog | 47 ID unik, 12 article, 15 youtube, 8 guided_audio, 5 music, 7 ambient. is_published false pada semua item. SQL 001:160–167 hanya menerima article/video/music/reading/exercise dan mensyaratkan reviewer serta hak untuk approved/released. | Buat pemetaan jenis, sumber, metadata bahasa, tag, lisensi, versi dan status. YouTube ke video hanya dengan tautan atau player resmi. Audio terpandu dan ambient perlu keputusan model. Jangan mengimpor atau mengunduh media. |
| Care, NARA dan LUMI | SQL 001:182–191 memuat conversation milik mahasiswa dan author_kind student/lumi saja. service_settings:267–268 hanya availability dan community_available. GET/POST percakapan NARA belum tersedia. | Spesifikasikan peserta, tujuan, kasus, periode, mode, peninjau, persetujuan balasan hybrid dan audit. NARA wajib dikenali sebagai AI pendamping, bukan psikolog berlisensi. LUMI tetap privat dan nonklinis. Jangan berasumsi ada operator. Tahan mode manusia/hybrid tanpa verifikasi dan penugasan aktif. |
| Community | SQL 001:193–221 memuat alias, post, comment, report dan block. Status pending/visible/hidden berbeda dari pending/approved/returned/hidden. Endpoint laporan dan moderasi di OpenAPI baru kontrak. | Definisikan beda approval dan visibilitas, alur dikembalikan, alasan, banding dan audit. Tambah kontrak dukungan, simpan privat, cerita saya, unblock dan moderasi praterbit untuk post serta komentar. Feed kronologis tanpa sinyal klinis. Jangan terbitkan konten nyata tanpa SOP. |
| Psikolog dan admin | P50/P52/P53, AM16/AM18/AM21/AM23/AM26. Dashboard dan detail saat ini kerangka. | Antrean, ringkasan berizin, fakta dan jejak keputusan untuk psikolog. Pisahkan peran admin operasional, moderation.review dan clinical.validate. Tanpa akses klinis default. |

**P2** — Desktop psikolog dan admin hanya referensi untuk konsistensi. Tunda split view dan implementasi desktop sampai Android tiga role lulus. Aktivasi klinis, AI, publikasi konten dan moderasi masing-masing mempunyai gate tersendiri.

## Rencana diff dokumen untuk review

Semua perubahan berikut masih berupa usulan. Dokumen sumber dan indeks lama tetap utuh.

| Prioritas | Target | Diff yang diusulkan |
|---|---|---|
| P0 | README.md, android/README.md, AGENTS.md, docs/QA_HANDOFF.md | Selaraskan status historis bootstrap/Phase 3 dengan 4B. Jelaskan mode demo eksplisit, syarat operator, aturan branch, larangan Git dan batas bukti klinis. Perubahan empat tab menunggu ratifikasi. |
| P0 | docs/PRD.md, DECISIONS_AND_GATES.md, DEVELOPMENT_HANDOFF.md | Buat addendum berversi terhadap PRD 1.8 dan Final Project. Pertahankan FR-109–116, tambahkan ID baru setelah review. Putuskan empat tab, peran NARA, dua tahap SPKK, empat preference dan onboarding. Hilangkan instruksi bootstrap usang yang bertentangan dengan workflow tim. |
| P0 | docs/ANDROID_ROUTES.json, FIGMA_SCREEN_INDEX.md, NAVIGATION_AUTH_ANDROID.md, ADMIN_ANDROID_SPECIFICATION.md, DESIGN_SYSTEM*.md, assets/screen-index.json | Versioning registry, page dan alias. Perbarui referensi aset, class dan tujuan setelah disetujui. Ubah bersama RouteContractTest, showcase, AccessFlowTest dan tests/validate_kit.py. Pertahankan cek keunikan, peran dan start. Jangan sekadar mengganti angka. |
| P0 | docs/TECHNICAL_DESIGN.md, DATABASE_SCHEMA.md, architecture/ROOM_ERD.mmd, ERD.mmd, SYSTEM_ARCHITECTURE.mmd | Tandai rancangan versus SQL terpasang. Tetapkan matriks data lokal, invalidasi dan pemilik. Dokumentasikan tabel/relasi yang belum ada dan rencana migrasi lanjutan tanpa menyunting 001–007. |
| P0 | docs/API_SPECIFICATION.md, api/openapi.yaml, api/calma-*.json | Pisahkan kontrak usulan dan endpoint tersedia. Tentukan skema opt-in, versi dan revokasi, izin AI, kasus, chat, status, moderasi, error, pagination dan idempotency. Jangan mengiklankan operasi belum tersedia dalam manifest. |
| P0 | docs/CLINICAL_SPECIFICATION.md, SPKK_SPECIFICATION.md, AI_AGENT_SPECIFICATION.md, clinical/, architecture/USER_FLOW.mmd dan SPKK_FLOW.mmd | Pertahankan safety sejak draf, persetujuan profesional dan versi. Bedakan KB lama dan rancangan baru. Selesaikan konflik konteks Diary pada spesifikasi lama dengan prinsip privat yang baru sebelum memproses data. |
| P1 | docs/DEVELOPMENT_ROADMAP.md, TEAM_WORKFLOW.md, PAB_IMPLEMENTATION_MAP.md, TESTING_PLAN.md, architecture/PAB_CLASS_DIAGRAM.mmd | Ganti asumsi empat minggu dengan tahapan dan bukti di bawah. Tetapkan pemilik file bersama untuk empat developer serta satu QA. Petakan kelas dan tes aktual, daftar fitur ditunda, serta matriks F-01–F-10. |

## Rekonsiliasi Figma dan registry

Pemeriksaan langsung baca-saja menemukan **66/66 ID unik** dari indeks dan proposal. Nama serta page induk diperiksa, termasuk [scope 5](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=387-11913). Sepuluh node diperiksa lebih jauh melalui teks desain. Angka 404 layar/state, 1.845 aksi dan 4.301 teks berasal dari handoff. Audit ini tidak menjalankan ulang Figma Player, pengukuran piksel, link media atau seluruh skenario prototipe.

| Halaman aktif | Node dan dampak |
|---|---|
| [Mahasiswa](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-26778) | 350:34220 kebijakan akun, 350:33644 dan 350:34184 pilihan awal/semua aktif, 359:10601 tour, 350:31565 privasi. Home, Mind, Explore dan Space perlu empat posisi tab. |
| [Psikolog Android](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-15480) | Dashboard 366:15533, pasien 366:15746, aturan 369:3290 dan KB 366:16624. Bedakan rekomendasi awal dari keputusan terverifikasi. |
| [Admin Android](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-25093) | Dashboard 366:25099, moderasi 366:25233 dan alasan pengembalian 385:9962. Validator lama masih mengharuskan 264:1586. |
| [Design System](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=182-5490) | ID yang masih disebut halaman mahasiswa pada indeks lama kini halaman sistem desain. Roadmap 379:10935. Desktop psikolog 366:18463 dan admin 366:24327 tetap P2. |

Dua puluh baris usulan merujuk ke 19 node berbeda. Lima path cocok persis dengan registry dan 15 belum cocok secara literal. Alias, state dan tujuan gabungan perlu keputusan sebelum menentukan jumlah akhir. Kolom “Ada” hanya menyatakan path terdaftar.

| Path usulan | Registry | Figma | Keputusan untuk review |
|---|---|---|---|
| `student/explore` | Usulan | [350:30357](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-30357) | Jadikan tujuan tab ketiga dalam susunan Home–Mind–Explore–Space. Putuskan alias student/education sebelum menambah rute. |
| `student/education/{contentId}` | Ada | [350:34287](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-34287) | Detail sudah terdaftar tetapi dijaga konteks. Node menunjuk daftar artikel. Tentukan frame detail per media dan ID versi terbit. |
| `student/care/conversations` | Usulan | [350:31118](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-31118) | Gunakan student/care sebagai pintu masuk. Konfirmasi frame daftar percakapan karena node ini adalah beranda Care. |
| `student/care/chat/{conversationId}` | Usulan | [350:33496](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-33496) | Chat awal dengan atau tanpa SRQ adalah satu tujuan. Server memutuskan konteks, ID hanya penunjuk. |
| `student/care/status/{caseId}` | Usulan | [373:11793](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=373-11793) | Status review pada kasus yang diizinkan. Jangan pecah tiap status menjadi rute. |
| `consent` | Ada | [350:34220](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-34220) | Pertahankan gate pembuatan akun. Persetujuan ketentuan dan privasi terpisah dari pilihan pemrosesan. |
| `student/privacy/preferences` | Usulan | [350:33644](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-33644) | Usulkan state awal setelah registrasi dan pengaturan ulang lewat student/privacy. Jangan menambahkan halaman berhak akses sebelum sesi sah. |
| `student/community` | Ada | [350:30745](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-30745) | Pertahankan feed kronologis dan alias. Topik sebagai filter. Tidak ada personalisasi berdasarkan hasil klinis. |
| `student/community/saved` | Usulan | [384:9507](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=384-9507) | Koleksi privat per pemilik. Pertimbangkan tab internal sebelum menambah tujuan baru. |
| `student/community/mine` | Usulan | [384:9539](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=384-9539) | Cerita pemilik termasuk status moderasi. Pisahkan dari feed publik. |
| `student/community/blocked` | Usulan | [384:9603](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=384-9603) | Daftar alias diblokir dan pembatalan blokir dengan otorisasi server. |
| `student/community/report/{postId}` | Usulan | [350:30871](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-30871) | Revisi usulan. postId saja tidak mewakili komentar. Selaraskan target_type dan target_id, atau gunakan dialog dari detail. |
| `psych/conversations` | Usulan | [369:3188](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=369-3188) | Perlu acuan antrean terpisah. Node yang sama dengan chat tidak membuktikan dua tujuan. |
| `psych/chat/{conversationId}` | Usulan | [369:3188](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=369-3188) | Cek penugasan aktif, periode, penerima, mode layanan dan akses setiap pembacaan. |
| `psych/recommendations/{caseId}` | Ada | [369:3256](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=369-3256) | Pertahankan guard kasus. Bedakan kandidat awal, fakta terkonfirmasi dan keputusan profesional. |
| `admin/services` | Usulan | [371:1857](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=371-1857) | Daftar layanan dari admin/manage. Tidak memberi akses rekam klinis. |
| `admin/services/{serviceId}` | Usulan | [371:1929](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=371-1929) | Node adalah pemilihan mode. Evaluasi sebagai state detail. Tolak mode manusia/hybrid tanpa operator sah. |
| `admin/reports` | Ada | [366:25233](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-25233) | Jaga pembatasan moderation.review. Bedakan antrean praterbit dengan laporan pelanggaran. |
| `admin/moderation/{contentId}` | Usulan | [385:9842](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=385-9842) | Pisahkan item moderasi dan admin/reports/{reportId}. Wajib alasan dan jejak audit, target bertipe. |
| `admin/content` | Usulan | [371:2037](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=371-2037) | Kelola metadata versi dan hak publikasi. Validator klinis tetap terpisah. |

State dengan/tanpa SRQ (350:33496 dan 350:33531), ringkasan 350:33566, variasi instrumen 350:32129 dan 350:32176 serta perubahan pilihan privasi tidak otomatis menjadi rute. Pertahankan jalur mandiri bantuan 350:29965. ID opaque dalam rute harus divalidasi ulang oleh server. Jangan memasukkan jawaban, skor atau pesan ke argumen navigasi.

## PAB · penelusuran 21 topik

Sumber penilaian adalah Final Project PAB dan [peta bukti](../PAB_IMPLEMENTATION_MAP.md). Tidak ada kotak yang dicentang. “Ada” berarti contoh dapat ditelusuri, bukan penerimaan tugas PAB. Skenario domain, nama kelas, berkas, perangkat dan bukti QA harus diselaraskan sebelum mencentang.

| No. | Topik | Bukti saat ini dan kekurangan |
|---|---|---|
| 1 | Dasar Kotlin | Percabangan validasi dan role di AuthRepository dan OnlineAuthRepository. Scorer belum ada di Android. |
| 2 | OOP, interface, null safety | AuthRepository dan dua implementasi. Kelas abstrak contoh worksheet belum dibuktikan. |
| 3 | Data class, enum, extension, koleksi | Session.Active, Role, Session.permits dan daftar tab. Cocokkan bukti companion object dengan worksheet. |
| 4 | Lambda dan transformasi | Callback AuthForms, map pada tema, filter dalam tes. Transformasi tren harian belum ada. |
| 5 | Compose dasar | CalmaButton, input dan event pada Controls dan AuthForms. |
| 6 | Layout dan Material 3 | Column, Row, Box, CalmaCapsuleLayout dan CalmaTheme. Verifikasi tuntutan Scaffold. |
| 7 | State dan hoisting | rememberSaveable untuk onboarding, MoodSelector menerima pilihan dan callback. Belum persisten lintas restart. |
| 8 | Lazy list, kartu dan tema | CalmaCard dan tema ada. Shell memakai verticalScroll. Daftar panjang dan grid data nyata belum terbukti. |
| 9 | UX adaptif dan aksesibilitas | Target 48 dp, semantik, uji font besar dan mood. TalkBack fisik, empat tab dan orientasi masih perlu QA. |
| 10 | MVVM dan lifecycle | AuthViewModel, BaselineViewModel, collectAsStateWithLifecycle. Belum ada ViewModel preferensi. |
| 11 | StateFlow dan alur searah | AuthUiState, Session dan event submit. Tambah status offline, gagal simpan, kosong dan konflik. |
| 12 | Navigation Compose | Registry bertipe dan RouteContractTest. Argumen berkonteks belum membuka data domain. |
| 13 | Coroutines | viewModelScope, IO, Mutex dan penerusan pembatalan. Uji pembatalan saat ganti akun. |
| 14 | HTTP dan JSON | CalmaApi, empat operasi Edge. OnlineAuthTest memakai respons terkontrol. |
| 15 | Repository | DemoAuthRepository, OnlineAuthRepository, FoundationRepository. Belum ada integrasi cache. |
| 16 | Room | Belum ada entity, DAO, CRUD, Flow dan tes migrasi. Target 5.2. |
| 17 | DataStore dan offline-first | Belum ada. Target 5.1 dan 5.3. AtomicFile untuk sesi tidak memenuhi topik DataStore. |
| 18 | Perangkat dan permission | Rute avatar tersedia. CameraX, Photo Picker, fallback penolakan dan stripping EXIF belum terbukti. |
| 19 | WorkManager atau notifikasi | Halaman notifikasi masih shell. Jadwal, izin dan pembatalan pekerjaan belum ada. |
| 20 | Tes otomatis | Unit, kontrak Retrofit, Compose dan navigasi. Lihat hasil aktual di atas. |
| 21 | Animasi dan performa | LUMI, fade dan LocalReducedMotion. Verifikasi pengaturan, frame, daftar panjang dan perangkat rendah sebelum menerima. |

## Urutan implementasi setelah review

1. **5.1 · DataStore Preferences.** Usulan pemisahan per instalasi dan mode untuk pengaturan UI nonrahasia, misalnya reduced motion. Status tur menggunakan versi per lingkungan dan akun terverifikasi apabila tim memilih sekali per akun. Jangan menyimpan email atau identitas langsung sebagai nama berkas. Tetapkan perilaku logout dan penghapusan akun sebelum memilih pengenal. Satu instance per file, model bertipe, Flow, repository, state baca/tulis gagal. Default aman dan opt-out. Uji restart proses, gagal simpan, versi baru, pergantian akun dan lingkungan serta revokasi saat offline. Tidak memigrasikan sesi.
2. **5.2 · Room.** Mulai dengan metadata publik berstatus released dan sah digunakan. Rancang entity, DAO, indeks, transaksi, Flow, TTL, pagination, ekspor skema dan migration test. Uji CRUD, rollback, cold restart, expiry, unpublish dan wipe lintas akun. Draf nonklinis hanya bila kebutuhannya disetujui. Hindari destructive fallback. Jangan memakai 47 item staging sebagai materi terbit.
3. **5.3 · Sinkronisasi dan UX.** Repository menyatukan pembacaan lokal dan state server. Definisikan status stale, loading, kosong, gagal, offline, mutasi belum pasti, retry dan konflik versi. Tentukan kunci idempotensi untuk mutasi sebelum menerapkan retry. Uji 401/403/409/422/429/5xx, revoke ketika offline, back stack setelah logout, keyboard, header dan navbar tetap serta aksesibilitas.
4. **5.4 · Regresi dan gate.** QA memisahkan suite demo, test dan dev, menjalankan regresi tiga role, API minimum, emulator serta perangkat fisik, migrasi lokal dan isolasi akun. Tes grant/revoke sintetis langsung perlu otorisasi operator tersendiri. Empat developer dan satu QA meninjau hasil sebelum membagi modul paralel. Desktop dan rilis klinis masih memerlukan persetujuan terpisah.

**Skenario QA yang tetap terbuka.** F-01–03 mencakup registrasi, empat opt-in, reset dan perubahan izin. F-04 mencakup SRQ tidak lengkap, retake dan safety. F-05–07 mencakup media, Community dan moderasi. F-08–09 mencakup operator NARA dan keputusan psikolog. F-10 mencakup tour, semua role dan aksesibilitas. Tidak ada skenario tersebut yang dinyatakan lulus karena desain atau hasil tes demo lama. Masukkan 32 state simpan, 16 reset dan 12 kombinasi konsultasi dari handoff ke matriks QA setelah kontrak disepakati.

## Checklist P0 dan checkpoint

- [x] 5.0-A — branch audit disetujui, snapshot dan toolchain diidentifikasi, kondisi awal bersih.
- [x] 5.0-B — inventaris delta, kontrak, skema, PAB dan konflik acuan tersedia untuk review.
- [x] 5.0-C — bukti build, unit, lint dan hasil instrumentasi dicatat, termasuk kegagalan.
- [ ] Pisahkan pemilihan suite berdasarkan mode dan stabilkan kondisi awal tamu sebelum menyatakan regresi konsisten.
- [ ] Ratifikasi perubahan PAIM terhadap PRD, aturan agent, empat tab, alias, cakupan rute dan pembagian kerja.
- [ ] Setujui matriks data lokal, umur preferensi, default opt-out, isolasi, invalidasi dan batas AI versus profesional. Kebijakan klinis serta grant dev tetap terkunci.
- [ ] Setujui rencana diff, verifikasi kompatibilitas dependency dan tentukan branch implementasi 5.1 secara eksplisit.

**Titik lanjut** — mulai dari keputusan yang belum dicentang. Jangan mengulang Phase 1–4B. Tidak ada dasar untuk memulai DataStore, Room, migrasi atau pekerjaan cloud selama gate ini belum disetujui.
