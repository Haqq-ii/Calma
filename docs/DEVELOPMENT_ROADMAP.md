# Roadmap Calma · Android dahulu

Status per 30 Desember 2026. Tahapan berikut menggantikan urutan waktu awal. [Addendum PAIM](PRD_ADDENDUM_v1.8.1.md) membedakan keputusan dan rancangan. Persetujuan tiap tahap tetap diperlukan.

| Tahap | Keluaran | Gate |
|---|---|---|
| 1–4B | Shell tiga role, sesi aman, Auth dan empat operasi Edge | Bukti historis tersedia. Belum ada izin rilis klinis. |
| 5.0 dan 5.0-D | Audit, rekonsiliasi navbar dan spesifikasi, suite QA terpisah | Dua putaran demo lengkap, review diff dan keputusan data lokal. |
| 5.1 | DataStore 1.3.0, pengaturan gerak, onboarding, status tur dan penyelarasan visual | [Laporan, bukti dan batas pengujian](reports/PHASE_05_1_REPORT.md). Menunggu review. |
| 5.2 | Usulan Room untuk metadata publik sah yang perlu offline. Belum dimulai | CRUD, transaksi, expiry, ekspor skema dan migrasi non-destruktif. |
| 5.3 | Sinkronisasi, konflik, offline, retry aman, invalidasi dan aksesibilitas | Tidak ada replay ganda atau izin dari cache. |
| 5.4 | Regresi tiga role, QA perangkat, keamanan dan review tim | Baru bagi modul paralel setelah gate Android foundation. |
| Sesudah gate | Home dan Mind, SPKK, Care/NARA, Explore, Community dan admin | Empat developer dan satu QA mengoordinasikan file bersama. Desktop, AI, publikasi dan klinis memiliki gate terpisah. |

## Arsip rencana awal empat minggu

Bagian di bawah merupakan referensi historis dan tidak memberi izin implementasi.

Target: vertical slice yang dapat ditunjukkan expo, bukan memenuhi semua layar terlebih dahulu. Gate P0 tidak boleh dipotong untuk mengejar tanggal. Waktu dihitung sejak kickoff.

| Tahap | Hasil terverifikasi | Gate |
| --- | --- | --- |
| W1 Foundation | repo dan setup stack, schema, auth 3 role, screen kit, environment demo | build bersih; role & P0 consent; instrument/legal gate dicatat |
| W2 Home + Mind | Daily Check-in/Diary/Reminder, foto profil CameraX & Photo Picker, SRQ draft/result (demo), safety, riwayat | golden mechanical + incomplete + safety + idempotency + UI |
| W3 Care + SPKK | dashboard/pasien, case→facts→infer→approve→assignment→review→plan; knowledge draf/test/review; Space | vertical slice Android mahasiswa & psikolog; authorization dan audit; LUMI/reflection and moderation gates |
| W4 QA + Expo | integrasi Android admin, uji ketiga role, bukti coverage PAB, smoke suite, device test, accessibility, APK, demo rehearsal | test P0 100%, demo synthetic, rollback/fallback, laporan jujur |

## Backlog task (urutan dependensi)
P0: setup, auth, role, consent, safety resources, DB, API auth; UI components; SRQ, engine/scoring, safe draft; care cases/psychologist dashboard, facts, rule inference, approval, assignment, result review dan Care Plan; test isolation. 
P1: mood/Diary, reminders, profile, insight, knowledge curated content; LUMI API dan safety; Community report/block/moderation. P1 tidak otomatis diaktifkan bila moderation/LLM gate gagal. 
P0 operasional: admin Android + permission, audit, verification, moderation gate (conditional).
P2 (fase 2 setelah Android): desktop implementation, polish ekspresi, onboarding transitions, chart export opsional; backlog instrumen excluded.
Definition of Done: PRD/FR & Figma match, state lengkap, accessibility, tests pass, no secret/PII, migration checked, review. 
Pembagian per fungsi usulan (bukan alokasi orang): Android/UI, Backend/Data, Clinical/SPKK & QA, AI/Community, Integrasi/Demo. Satu peer reviewer lintas fungsi. 
## Demo script
1. Login akun mahasiswa synth; check-in & diary.
2. SRQ synthetic fixture → hasil dan tawaran konsultasi; langsung konsultasi tanpa skor juga bisa.
3. Psikolog synth membuka case, isi fakta asesmen, lihat rekomendasi explainable, approve.
4. Mahasiswa melihat assignment, isi demo fixture; psikolog review, rilis Care Plan dan edukasi.
5. Tampilkan LUMI konteks berizin, revocation demo, Community bila moderasi tersedia. Tunjukkan safety path pakai skenario buatan, jangan menguji risiko pribadi pengunjung.
6. Admin Android: dashboard, verifikasi dan audit dengan akun sintetis. Desktop bukan target fase 1; demo foto profil dengan kamera bila perangkat mendukung. Tidak mengklaim validasi klinis dari demonstrasi.

PAB gate W4: jalankan build/test Android, tunjukkan tiap 21 topik pada worksheet EN/ID; isi bukti aktual dengan file/class/function, jangan centang rencana. Camera permission allowed/denied, Photo Picker, remove, WorkManager notification, Room CRUD and restart, DataStore persistence, network error and automated tests wajib didemonstrasikan.

## Android-first gate
Fase 1 ditutup hanya setelah ketiga role Android terintegrasi, build/install, kontrak API, P0/PAB dan smoke test; admin mulai paralel setelah foundation role. Fase 2 desktop psikolog/admin dengan API yang sama, tanpa menunda expo. Jadwal 4 minggu merupakan usulan, sesuaikan kapasitas. Lihat TEAM_WORKFLOW.md.
