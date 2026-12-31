# Foundation Gate B — Kepemilikan modul dan kontrak bersama

**31 Desember 2026 · Rekomendasi: siap untuk review Gate C, dengan prasyarat distribusi baseline.** Working tree `feat/local-persistence` berada pada HEAD `f773ee8` (merge PR #7, Android backend integration). `git status -sb` memperlihatkan perubahan unstaged dan file untracked, termasuk Room, DataStore, tes dan laporan 5.x. Bukti 52/52 dari [Phase 5.4](PHASE_05_4_REPORT.md) berlaku untuk working tree demo tersebut. Sebelum anggota membuat cabang kerja dari baseline, Haqqi perlu mengoordinasikan integrasi manual, mencatat SHA bersama dan meminta Aufa memeriksa kelengkapan file. Nama branch di bawah adalah penugasan tim; keberadaan remote masing-masing belum diverifikasi.

## Pemilik dan batas implementasi

Semua path Kotlin relatif terhadap **K = `android/app/src/main/kotlin/com/fantasticefive/calma/`**. Inventaris menggabungkan file Git tracked dan untracked. Di bawah `K/feature/` baru tersedia `auth/` dan `baseline/`. Empat domain developer belum memiliki paket fitur bisnis tersendiri. Shell adalah tujuan navigasi yang sudah dapat dirender; guarded berarti akses atau argumen tujuan dibatasi. Keduanya masih membutuhkan implementasi bisnis.

| Pemilik dan branch | Path aktual yang menjadi titik integrasi | Scope, status, dan batas edit |
|---|---|---|
| **Haqqi** · `feat/student-core` | `K/navigation/ShellPage.kt`, `K/feature/auth/`, `K/feature/baseline/`, `K/core/preferences/` | Student Core: Home, Daily Check-in, Diary, Profile. Home, check-in, histori, profil dan privasi masih shell; editor Diary baru shell create-only. Auth, preferensi dan baseline tersedia. Project Lead, Integration Maintainer dan Secondary QA; mengintegrasikan perubahan bersama. |
| **Rayhan** · `feat/clinical-mind-spkk` | `clinical/instruments.json`, `clinical/rules.json`, `architecture/SPKK_FLOW.mmd`, `tests/golden_cases.json`, `docs/SPKK_SPECIFICATION.md` | Mind dan penugasan berupa shell; intro, assessment, hasil dan detail Knowledge dijaga guard. Registry dan golden fixture tersedia. Scoring, Knowledge Base, Forward Chaining dan Clinical Safety adalah tanggung jawab domain; berkas referensi tidak memberi izin aktivasi klinis. |
| **Adit** · `feat/care-explore` | `K/core/cache/{PublicCatalogRepository,CatalogDatabase,CatalogState}.kt`, `clinical/lumi-system-prompt.md`, `K/navigation/ShellPage.kt` | Calma Care, NARA, Chat, AI Companion, Explore, Ruang Jeda, Media Player dan integrasi katalog. Cache dan status offline tersedia; Care, Explore dan LUMI masih shell dengan detail konten/Care Plan guarded. Belum ada modul produksi chat, NARA, pemutar atau adapter katalog. Pisahkan percakapan konsultasi, NARA dan companion beserta tujuan aksesnya. |
| **Farhan** · `feat/community-professional` | `K/navigation/{Routes,ShellPage}.kt`, `docs/ADMIN_ANDROID_SPECIFICATION.md`, `supabase/migrations/` sebagai acuan | Space, Community, Moderasi, Psikolog, Administrator, User Management dan Content Management. Dashboard dan daftar berupa shell; detail pasien, keputusan, laporan dan detail akun guarded. Pemilik workflow operasional; hak admin tidak mencakup akses otomatis ke catatan klinis atau validasi instrumen. |
| **Aufa** · `qa/testing-validation` | `android/app/src/test/`, `android/app/src/androidTest/`, `tests/`, `docs/QA_HANDOFF.md`, `docs/reports/` | Primary QA untuk kasus uji, validasi, bug dan regresi. Gunakan `Suites.kt` dan `DemoRunner.kt` di paket instrumentasi untuk mempertahankan pemisahan demo/test/dev. Developer tetap memiliki unit test modul; Haqqi memverifikasi perbaikan integrasi sebagai Secondary QA. |

## Kontrak yang sudah tersedia

- **Navigasi.** `docs/ANDROID_ROUTES.json`, `K/navigation/Routes.kt` dan `CalmaNavHost.kt` memetakan 57 rute: 6 implemented, 1 demo-only (reset password), 32 shell, 1 shell create-only dan 17 guarded. Empat tab mahasiswa: `student/home`, `student/mind`, `student/education` (Explore), `student/space`. Care diakses dari Space. Pertahankan satu rute kanonik untuk setiap tujuan.
- **Identitas dan akses.** `K/feature/auth/data/AuthRepository.kt` dan implementasi demo/online mengelola sesi. `CalmaApi.kt` memuat kontrak Auth dan `FoundationRepository` untuk `GET /me`, `GET /cases`, `POST /consents`, `POST /consents/{id}/revoke`. Gunakan DTO `Profile`, `CaseItem`, `Cases`, `Recipient`, `ConsentRequest` dan `ConsentReceipt`. Role, case membership, consent dan periode berlaku harus diverifikasi server.
- **Persistensi lokal.** `K/core/preferences/{CalmaPreferences,PreferenceProvider}.kt` untuk preferensi nonrahasia. `PublicCatalogSource.fetch()` menerima tanggung jawab menyediakan satu snapshot lengkap lingkungan aktif; `CatalogEntry` membawa metadata, status publik, rilis dan hak distribusi. `PublicCatalogRepository` menyediakan refresh, invalidasi dan Flow state; `CatalogStatus` menyediakan UX dan retry. Skema Room v1 di `android/app/schemas/com.fantasticefive.calma.core.cache.CatalogDatabase/1.json`. TTL maksimum 24 jam. Cache tidak menyimpan sesi atau data kesehatan.
- **Kontrak backend.** `api/openapi.yaml` mencakup operasi bisnis rancangan yang lebih luas dari empat operasi Edge Android. Implementasi handler lokal ada di `supabase/functions/calma/{index.ts,handler.mjs}`; konfigurasi lingkungan di `api/calma-dev.json` dan `api/calma-test.json`. Keberadaan path OpenAPI atau tabel belum menjamin tersedianya endpoint, DTO Android, atau izin akses.

| Domain | Contoh kontrak OpenAPI dan tabel PostgreSQL aktual di migrasi lokal | Yang masih perlu disepakati atau diimplementasikan |
|---|---|---|
| Student Core | `/checkins`, `/diary`, `/me/avatar`; `daily_checkins`, `diary_entries`, `profiles` | Repository bisnis, validasi input, kontrak histori dan akses privat; perubahan profil tidak boleh mengubah role. |
| Clinical | `/instruments`, `/assessments/{id}/submit`, `/cases/{id}/infer`, `/knowledge`; `instrument_versions`, `assignments`, `answers`, `results`, `rule_versions`, `inference_runs` | Versi scoring dan golden boundary, idempotensi submit, penugasan per membership dan keputusan profesional. Gunakan fixture sebelum validasi profesional. |
| Care dan Explore | `/appointments`, `/lumi/messages`, `/education`, `/care-plans/{id}/release`; `appointments`, `conversations`, `messages`, `care_plans`, `education_content_versions` | Kontrak percakapan per tujuan, akses Care Plan yang sudah dirilis, lifecycle player, katalog produksi dan lisensi media. |
| Space dan profesional | `/community/posts`, `/community/reports`, `/admin/users/{id}/status`, `/admin/moderation/reports/{id}/decision`; `community_posts`, `community_reports`, `professional_verifications`, `operational_decisions`, `access_audit` | Workflow moderasi dan manajemen konten, DTO keputusan dan alasan audit; pisahkan moderator, admin operasional dan validator klinis. |

## File bersama dan terbatas

| Area dan path | Aturan koordinasi yang diusulkan |
|---|---|
| `K/MainActivity.kt`, `K/navigation/`, `docs/ANDROID_ROUTES.json`, `K/core/designsystem/`, `android/app/src/main/res/` | Haqqi mengintegrasikan. Pemilik fitur menyerahkan tujuan, argumen, guard dan composable dalam paket modul masing-masing. Hindari empat implementasi paralel di ShellPage atau perubahan token per fitur. |
| `K/feature/auth/`, `K/core/cache/`, `K/core/preferences/`, `android/app/src/main/AndroidManifest.xml`, `android/app/src/main/res/xml/` | Shared dengan review Haqqi dan QA. Adit memakai interface katalog; perubahan skema, TTL, backup, session restore atau logout perlu review lintas modul. |
| `build.gradle.kts`, `android/app/build.gradle.kts`, `gradle/libs.versions.toml` | Haqqi mengonsolidasikan dependency dan mode build. Satu usulan untuk satu kebutuhan bersama. |
| `supabase/config.toml`, `supabase/functions/`, `supabase/migrations/` (001–007), `database/schema.sql`, `database/002_operational_and_avatar.sql`, `api/openapi.yaml` | Restricted. DDL aktual, RLS, grant dan jalur identitas berada di migrasi; SQL Kit menjadi referensi. Perubahan memerlukan review otorisasi, kontrak dan pengujian QA sebelum izin penerapan terpisah. Pemilik domain tidak memperoleh akses operator dari pembagian ini. |
| `clinical/instruments.json`, `clinical/rules.json`, `clinical/lumi-system-prompt.md` | Rayhan menjaga guard klinis; Adit mengoordinasikan perubahan AI dengannya. Aktivasi instrumen, aturan dan rilis klinis memerlukan validasi profesional. |

## Pemetaan desain lokal

Sumber: [indeks Figma lokal](../FIGMA_SCREEN_INDEX.md) dan `assets/screen-index.json`, snapshot 30 Desember 2026. ID berikut mengarahkan tim ke kelompok Android. Varian state tidak menambah rute.

| PIC | Kelompok frame |
|---|---|
| Haqqi | Home `350:27352`, check-in `350:28232`, Diary `350:29818`, profil/privasi `350:31501`; navbar bersama `353:10417`. |
| Rayhan | Mind/SRQ dan safety `350:29884`, penugasan `350:32128`, pemeriksaan khusus `350:32361`; validasi alur profesional bersama Farhan. |
| Adit | Explore `350:34286`, Care/jadwal `350:31116`, konsultasi `350:33411`, Care Plan `350:32012`, companion `350:30401`. |
| Farhan | Space `350:30306`, Community `350:30743`, kelompok Psikolog Android `366:15480`, Administrator Android `366:25093`. |
| Aufa | Matriks tiga role di atas, akses `350:27205`, varian izin `350:33601`, navigasi utama `360:11793`; Haqqi mendampingi regresi lintas modul. |

## Dependensi dan urutan P0 menuju handoff

1. **Sebelum membagi pekerjaan:** Haqqi dan Aufa cocokkan baseline bersama, SHA dan bukti demo. Tetapkan tanggal freeze serta batas penerimaan per modul. Roadmap menyebut empat minggu sebagai arsip usulan; tanggal deadline final belum terkonfirmasi dari dokumen yang diperiksa. Gunakan urutan dependensi ini sampai tanggal dikunci.
2. **Dahulukan akses dan keselamatan:** Haqqi menjaga login, bantuan tanpa login, route guard dan satu pintu perubahan host. Rayhan menetapkan skenario safety, empty answer dan batas scoring; Farhan menetapkan pembatasan kasus dan pemisahan privilege. Aufa menulis uji negatif lintas role dan pencabutan consent sebelum integrasi data. Jika waktu terbatas, kurangi jumlah layar; pertahankan gate keselamatan.
3. **Integrasikan satu alur per batas pemilik:** Haqqi menangani check-in privat; Rayhan memiliki hasil dan kontrak keputusan, Farhan memiliki UI psikolog yang menggunakannya. Farhan memiliki entry Space dan editorial/admin, Adit memiliki tujuan Care, tampilan mahasiswa, Explore dan konsumsi konten released. Sepakati ID kasus, periode, ID/versi konten serta event pencabutan sebelum mengaitkan layar.
4. **Selesaikan backlog katalog Phase 5.4:** Adit mengusulkan adapter produksi, pagination lengkap, callback konektivitas tervalidasi sesuai lifecycle dan integrasi Offline UX. Farhan mendefinisikan publish/unpublish dan perubahan hak dari Content Management. Haqqi mengoordinasikan kontrak backend revisi snapshot monoton, urutan halaman konsisten dan kegagalan parsial bersama keduanya. Snapshot belum lengkap tidak boleh mengganti cache. Aufa menguji sumber resmi setelah tersedia: putus jaringan di tengah pagination, TTL, retry, pemulihan koneksi dan respons lama setelah pencabutan; Haqqi menjadi Secondary QA.
5. **Keputusan Gate C:** tim dapat meninjau matriks ini sekarang. Sebelum handoff operasional, konfirmasi baseline yang bisa diambil semua anggota, PIC kontrak backend, jadwal freeze dan acceptance untuk tiap alur P0. Pemetaan ini bersumber dari inspeksi lokal; bukti eksekusi berasal dari Phase 5.4. Gate C belum dijalankan.
