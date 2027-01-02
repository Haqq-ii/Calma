# Calma

Calma adalah aplikasi pendamping kesehatan mental mahasiswa yang menghubungkan monitoring harian, skrining terarah, konsultasi psikolog, dan tindak lanjut dalam satu pengalaman yang aman. Sistem Pendukung Keputusan Klinis (SPKK) berbasis Forward Chaining membantu psikolog memilih pemeriksaan setelah asesmen; keputusan klinis tetap berada pada profesional. LUMI adalah pendamping refleksi nonklinis.

> Foundation 5.0-D · [Addendum PRD](docs/PRD_ADDENDUM_v1.8.1.md). Auth online dan empat operasi Edge tersedia dari Phase 4B. Navigasi tiga peran aktif, halaman bisnis masih pratinjau. Gunakan data sintetis. Aktivasi klinis tetap terkunci.

## Cakupan fitur yang direncanakan
- **Mahasiswa** — Home (mood dan pintasan), Mind (pemeriksaan), Explore (edukasi), Space (LUMI, Community dan Care).
- **Psikolog:** dashboard, pasien, jadwal, asesmen, rekomendasi yang dapat ditinjau, diagnosis profesional, Care Plan, dan Knowledge Base.
- **Administrator:** Dashboard, Pengguna, Kelola (verifikasi, status akun, moderasi bila berizin, audit, pengaturan). Tidak memiliki akses klinis secara default.

## Teknologi
| Lapisan | Stack |
| --- | --- |
| Android | Kotlin, Jetpack Compose, Material 3, Navigation Compose, ViewModel, StateFlow, Coroutines, Retrofit |
| Lokal | Room, DataStore, WorkManager, CameraX/Photo Picker |
| Backend | Supabase Auth, PostgreSQL, Storage, Edge Functions (TypeScript), REST API |
| SPKK | Forward Chaining deterministik, aturan berversi |
| LUMI | Gateway server; kandidat OpenAI API, provider/model belum dikunci |
| Desktop (fase berikutnya) | React + TypeScript, API yang sama |

## Struktur repositori
```text
Calma/
├── android/app/     # Modul Android :app
├── .run/            # Konfigurasi Android App bersama
├── settings.gradle.kts
├── build.gradle.kts
├── gradle/          # Version Catalog dan Wrapper
├── gradle.properties
├── gradlew
├── gradlew.bat
├── AGENTS.md        # Pedoman coding agent
├── docs/            # PRD, arsitektur, roadmap, panduan kontribusi
├── architecture/    # Diagram Mermaid
├── api/            # OpenAPI 3.1
├── database/       # Draf SQL dan demo seed
├── clinical/       # Registry dan aturan klinis terkunci
├── assets/         # Token desain, LUMI, ikon, indeks Figma
├── sources/        # PRD dan final project PAIM/PAB
├── tests/          # Fixture dan validator spesifikasi
├── .env.example    # Placeholder, bukan kredensial
└── .gitignore
```
Buka **root Calma** di Android Studio. Gradle memetakan `:app` langsung ke `android/app/`. Dokumentasi dan kode tetap tersedia dalam satu jendela. Lihat [panduan Android](android/README.md) untuk sinkronisasi, Run, pengujian, dan penanganan modul yang belum terdeteksi.

## Memulai

Mode default dev. Pilih `calma.mode=demo` di local.properties untuk simulasi tanpa cloud. Lihat [panduan mode dan bukti historis](docs/reports/PHASE_04B_FINAL_REPORT.md) serta [pengujian terpisah](docs/TESTING_PLAN.md).

1. Clone repository: `git clone https://github.com/Haqq-ii/Calma.git`
2. Baca [panduan pengembangan](docs/DEVELOPMENT_HANDOFF.md) dan [arsitektur](docs/TECHNICAL_DESIGN.md).
3. Validasi paket: `python -m pip install PyYAML`, lalu `python tests/validate_kit.py`.
4. Di Android Studio, sinkronkan Gradle dari root, pilih konfigurasi **Calma** dan perangkat, lalu klik **Run**. Jangan menjalankan SQL di produksi atau menyimpan secret di Git.

## Desain & dokumentasi
- [Panduan login demo, persetujuan dan navigasi tiga peran](docs/NAVIGATION_AUTH_ANDROID.md) · Gunakan **Calma** untuk aplikasi utama.
- [Panduan komponen Android](docs/DESIGN_SYSTEM_ANDROID.md) · Pilih **Calma Showcase** pada varian **debug** untuk menjelajahi Ocean Mist, LUMI dan contoh tiga peran.
- [Figma Calma](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma)
- [Administrator Android](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-25093)
- [PRD implementasi](docs/PRD.md) · [PAB coverage](docs/PAB_IMPLEMENTATION_MAP.md) · [Roadmap](docs/DEVELOPMENT_ROADMAP.md)
- [Kontribusi tim](docs/TEAM_WORKFLOW.md) · [Batasan dan gate](docs/DECISIONS_AND_GATES.md)

## Privasi dan keselamatan
Skrining bukan diagnosis; AI bukan pengganti psikolog. Jangan menggunakan data pasien nyata pada demo. Akses berdasarkan role dan persetujuan, skor deterministik, validasi klinis dan SOP keselamatan wajib sebelum rilis nyata.

## Tim
Fantastice Five — pengembangan aplikasi informatika medis dan aplikasi bergerak. Nama/NIM dan pembagian final diisi tim.

- **Rayhan Fadhlurrahman** — `24523223`
- **Aditya Muhammad** — `24523107`
- **Muhammad Farhan Haafidh Abror** — `24523115`
