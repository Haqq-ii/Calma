# Handoff integrasi Farhan — FARHAN-01 dan FARHAN-02

PIC Farhan, branch `feat/community-professional`. Baseline `be8165eced0a275ac44501e463e5f94ce29b835d`. Mode demo dengan fixture sintetis. Integrator Haqqi perlu meninjau modul, otorisasi, dan penerapan host sebelum acceptance terintegrasi.

## Komponen yang diserahkan

Paket `com.fantasticefive.calma.feature.professional` di `android/app/src/main/kotlin` berisi data/domain/UI. Konten di bawah ini dirancang sebagai slot dalam host dengan latar, insets, scroll, judul, Back, dan navbar yang sudah dikelola design system dan navigasi.

| Tujuan | Composable | Rujukan Figma |
|---|---|---|
| `Route.Space` | `SpaceContent(session, onCare, onCarePlan, onLumi, onCommunity, onHelp)` | `350:30308` |
| `Route.Community` | `CommunityContent(session, model, onHelp)` | `350:30745` |
| `Route.PsychDashboard` | `PsychologistDashboardContent(session, model, onPatients, onCase)` | `366:15533` |
| `Route.PatientList` | `PsychologistPatientsContent(session, model, onCase)` | `366:15597` |
| `Route.PatientDetail(caseId)` | `PsychologistReviewContent(session, caseId, model)` | `366:15746`, `366:16059` |

Model Community dibuat dari `CommunityViewModel(createCommunityRepository())`. Model psikolog dibuat dari `PsychologistViewModel(createPsychologistRepository())`. Gunakan ViewModel owner per destination dan session instance. `PsychologistReviewContent` memuat ulang izin saat resume dan melepaskan data tampilan saat pause, serta memeriksa kecocokan session dan case ID sebelum merender.

## Integrasi navigasi dan keamanan

- `onCare` menuju `Route.Care` milik Adit, `onLumi` ke `Route.LumiChat`, `onCommunity` ke `Route.Community`, `onHelp` ke `Route.Safety`. Callback Care Plan bergantung kasus dan plan released yang berizin, sehingga jangan membuat ID placeholder atau membuka guard dengan data fixture tak berkonteks.
- `onPatients` menuju `Route.PatientList`. `onCase` menerima opaque case ID dari hasil repository berizin. Integrator harus memeriksa sesi psikolog, membership dan consent kasus sebelum membuka `Route.PatientDetail(caseId)` dan memvalidasi lagi di destination; `requiresContext()` tetap melindungi rute yang belum mempunyai konteks. Jangan menonaktifkan guard global atau memakai data fixture dalam mode test/dev.
- Factory repository hanya memberikan data simulasi jika `BuildConfig.CALMA_MODE == "demo"`. Mode test/dev menampilkan unavailable untuk fitur yang endpoint bisnisnya belum disepakati. Tidak ada data kesehatan yang ditulis ke disk.
- Demo memisahkan scope `care` untuk akses kasus dari `care.results` untuk satu hasil. Izin dicocokkan dengan subjek, kasus, penerima, membership, scope, ID hasil, periode, dan status revocation. Hasil merupakan ringkasan synthetic berversi dan diberi penanda bukan diagnosis. Otorisasi produksi masih harus diterapkan oleh server setelah kontrak disetujui.
- Pertahankan tiga tab psikolog dan empat tab mahasiswa. Jangan menduplikasi heading, navbar atau bantuan dari content slot jika host sudah menyediakannya. Ikuti `docs/ANDROID_ROUTES.json`, PRD v1.8 dan keputusan D01/D03 terkait rute dan izin.

## Acceptance dan batas integrasi

FARHAN-01: feed demo kronologis, empty/error/loading, guard mahasiswa dan callback Care/Community tersedia. FARHAN-02: antrean dan filter pasien berizin, detail skrining berversi, cross-role dan cross-case denial, grant hasil terpisah dan revocation/reassignment diuji. Jadwal, chat konsultasi, penetapan diagnosis, pemeriksaan klinis, moderasi dan operasi publikasi memiliki milestone/PIC tersendiri.

Pengujian dilakukan pada modul sebelum integrasi host. Figma menjadi acuan struktur layar; kontrol pada fitur lanjutan belum dihubungkan. Diperlukan review visual dan uji navigasi end-to-end setelah Haqqi menghubungkan host. Catat SHA dan mode aktual saat retest. Tidak ada perubahan pada navigation host, API, schema, atau clinical rules dalam handoff ini.

## Bukti pengujian lokal

Mode demo pada working tree Farhan berdasarkan baseline di atas. Android 15 API 35 (`Calma_QA_API_35`).

| Perintah Gradle (semua memakai `-Pcalma.mode=demo`) | Hasil |
|---|---|
| `:app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest` | BUILD SUCCESSFUL; 36 unit lulus, lint 0 error dan 15 warning, APK debug dan AndroidTest terbentuk |
| `:app:connectedDebugAndroidTest` dengan filter `com.fantasticefive.calma.feature.professional.PsychologistUiTest` | 4/4 lulus, 0 gagal/dilewati |
| `:app:connectedDebugAndroidTest` dengan filter `com.fantasticefive.calma.feature.professional.CommunityUiTest` | 2/2 lulus, 0 gagal/dilewati |

Gunakan `-Pandroid.testInstrumentationRunnerArguments.class=<nama kelas>` untuk filter. Hasil XML unit tersimpan di `android/app/build/test-results/testDebugUnitTest/`; hasil instrumen terbaru di `android/app/build/outputs/androidTest-results/connected/debug/`. Hasil UI terbaru menimpa laporan suite sebelumnya, maka jalankan kelas terpisah dan simpan hasil yang disanitasi saat retest. Status reviewer: menunggu review Haqqi dan QA. Hasil fixture tidak memberikan bukti authorization server atau validasi klinis.
