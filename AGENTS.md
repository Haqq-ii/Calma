# AGENTS — Calma
## Sumber kebenaran dan prioritas
- Ikuti PRD v1.8 dan Final Project, kemudian spesifikasi handoff dan Figma aktif. Jika bertentangan, hentikan fitur terkait dan catat keputusan; jangan menebak. Instruksi role user dan safety lebih tinggi dari keinginan dekoratif.
- Jangan ubah backup Figma. Jangan mengganti nama, identitas, warna Ocean Mist, LUMI, atau navigasi Home–Mind–Space tanpa persetujuan.
- Android satu aplikasi dengan tiga role: mahasiswa, psikolog, administrator; ketiganya MVP. Desktop psikolog/admin baru setelah gate Android lulus.
- Stack baseline: Kotlin/Compose Material 3, MVVM + repository, Retrofit, Supabase Auth/PostgreSQL/Storage/Edge Functions TypeScript; desktop React/TypeScript setelah Android. Versi dan provider AI dikonfirmasi saat foundation. Tidak perlu mengulang semua layar secara simultan.

## Aturan kerja setiap task
1. Baca FR/acceptance criteria dan tautan frame. Catat asumsi serta perubahan.
2. Implementasikan satu vertical slice, gunakan repository dan model typed, UI state loading/empty/error/success.
3. Perbarui migration/API contract bila perlu; tidak melakukan destructive migration diam-diam.
4. Tulis unit test, integration test dan UI test relevan; jalankan build, lint dan test. Laporkan output riil, bukan klaim.
5. Commit kecil dengan pesan feat/fix/test/docs; update task checklist. Jangan menyimpan secret, credential, log sensitif atau data nyata.
6. Bila tidak dapat build atau menjalankan test, laporkan alasan dan langkah verifikasi. Jangan menyebut siap demo bila blocker P0.

## Klinis dan etika (non-negotiable)
- Skrining umum SRQ-20 → konsultasi/asesmen psikolog → rekomendasi SPKK → persetujuan → penugasan spesifik → review → Care Plan. Konsultasi langsung tanpa SRQ tetap tersedia.
- Spesifik: PHQ-9, GAD-7, PSS-10, ISI. CBI-S, WHO-5, SPIN, UCLA, PSQI backlog; jangan tampilkan katalog tes bebas.
- Gunakan scoring deterministik berversi, bukan LLM. Tidak menilai jawaban kosong atau menjumlah skor antar alat. Hasil bukan diagnosis.
- Safety mengalahkan aturan rutin, termasuk sebelum submit selesai; gunakan pesan suportif dan opsi bantuan terverifikasi. Jangan menjanjikan layanan 24 jam.
- Hanya profesional berwenang menetapkan diagnosis dan merilis Care Plan; AI tidak memberi diagnosis, obat atau terapi personal.
- Persetujuan granular, role server-side, isolation per pasien, audit, revocation, minimasi data, no PII pada demo. Jurnal/chat tidak otomatis dapat diakses psikolog. Akses bantuan tanpa login.

## Standar implementasi
- Feature modules auth, home, mind, space, care, clinical, knowledge, profile, admin; layer data/domain/ui. Repository single source of truth; StateFlow immutable; coroutine cancel; UI tidak kalkulasi klinis.
- Design tokens satu tempat; Compose semantic roles, min touch 48dp, dynamic type, TalkBack, reduced motion; tidak menyampaikan makna melalui warna saja.
- Data access hanya API; RBAC/consent di backend; authoritative score server; idempotency; offline drafts tidak pernah dikirim ulang ganda; token/key di secure storage.
- Tes golden boundary, safety, duplicate submit, cross-user role, consent revocation, no-data chart, AI refusal & moderation.
- Demo gunakan mode dan akun sintetis terpisah, label demo jelas. Jangan menutupi placeholder sebagai fitur asli.

## PAB v1.2
- Implementasi Android wajib mendemonstrasikan semua 21 topik worksheet; gunakan docs/PAB_IMPLEMENTATION_MAP.md, cocokkan class/route aktual dan uji sebelum mencentang.
- Avatar opsional: CameraX runtime CAMERA hanya setelah pilihan eksplisit, Photo Picker tanpa izin luas, preview/save/remove, fallback deny, stripping EXIF, private object. Tidak dipakai di AI/SPKK/komunitas.
- Admin Android (desktop tahap berikutnya) mengelola metadata akun, verifikasi, status layanan, audit. Permission moderator dan validator klinis terpisah, server-side; tidak otomatis memiliki akses klinis. Setiap keputusan administratif beralasan dan diaudit.

## Kolaborasi
- Baca docs/DEVELOPMENT_HANDOFF.md dan TEAM_WORKFLOW.md. Bekerja pada branch milik task; jangan otomatis commit/push/merge. Jangan ubah file lintas fitur tanpa koordinasi. README untuk manusia, instruksi AI di sini.
- Figma aktif Admin Android: https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1586. 57 route domain; UI states tidak menjadi rute terpisah. Figma Specs v1.1 historis, kit v1.2 menang jika ada konflik.
