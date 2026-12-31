# AGENTS — Calma
## Sumber kebenaran dan prioritas
- Ikuti PRD v1.8, addendum docs/PRD_ADDENDUM_v1.8.1.md untuk keputusan terbatas 5.0-D, dan Final Project, kemudian spesifikasi handoff dan Figma aktif. Jika bertentangan, hentikan fitur terkait dan catat keputusan; jangan menebak. Instruksi role user dan safety lebih tinggi dari keinginan dekoratif.
- Jangan ubah backup Figma. Jangan mengganti nama, identitas, warna Ocean Mist, LUMI, atau navigasi Home–Mind–Explore–Space tanpa persetujuan.
- Android satu aplikasi dengan tiga role: mahasiswa, psikolog, administrator; ketiganya MVP. Desktop psikolog/admin baru setelah gate Android lulus.
- Stack baseline: Kotlin/Compose Material 3, MVVM + repository, Retrofit, Supabase Auth/PostgreSQL/Storage/Edge Functions TypeScript; desktop React/TypeScript setelah Android. Versi dan provider AI dikonfirmasi saat foundation. Tidak perlu mengulang semua layar secara simultan.

## Aturan kerja setiap task
1. Baca FR/acceptance criteria dan tautan frame. Catat asumsi serta perubahan.
2. Implementasikan satu vertical slice, gunakan repository dan model typed, UI state loading/empty/error/success.
3. Perbarui migration/API contract bila perlu; tidak melakukan destructive migration diam-diam.
4. Tulis unit test, integration test dan UI test relevan; jalankan build, lint dan test. Laporkan output riil, bukan klaim.
5. Laporkan perubahan, bukti tes, dan status checklist untuk review manual. Jangan menyimpan secret, credential, log sensitif atau data nyata.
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
- Baca docs/DEVELOPMENT_HANDOFF.md dan docs/TEAM_WORKFLOW.md. Kebijakan Git dan pembagian tim di sini menggantikan contoh alur lama yang bertentangan dalam Kit.
- Fantastice Five terdiri dari 4 Developer dan 1 QA/Software Tester. Developer bertanggung jawab atas implementasi dan unit test. QA menyiapkan skenario, memverifikasi hasil, dan melaporkan regresi. Pengembangan fitur paralel baru dimulai setelah Foundation berhasil dibangun, diuji, dan ditinjau bersama.
- Verifikasi branch sebelum mengedit. Branch aktif wajib sesuai dengan fase atau fitur yang telah disetujui pengguna. Jika branch berbeda, hentikan dan laporkan kepada anggota. Koordinasikan perubahan lintas fitur.
- Agen dilarang melakukan commit, push, membuat pull request, merge, mengubah identitas Git author/committer, atau menambahkan AI sebagai co-author. Anggota tim menangani aktivitas Git tersebut secara manual setelah review. Biarkan perubahan agen tanpa staging untuk diperiksa tim.
- Figma aktif Admin Android: https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-25093. 57 route domain; UI states tidak menjadi rute terpisah. Explore memakai student/education. student/explore adalah alias desain. Gunakan docs/FIGMA_SCREEN_INDEX.md untuk indeks aktif. Empat opsi default mati tidak menggantikan grant server. Ikuti docs/LOCAL_DATA_POLICY.md saat persiapan penyimpanan lokal.

## Gate C — instruksi modul dan koordinasi tim
Paket internal berada di D:/Calma_Handoff/MULAI_DARI_SINI.md. Pembagian final berikut menggantikan contoh branch pada panduan lama. Distribusi baseline final menunggu Gate E dan SHA yang dikonfirmasi Haqqi. Target 2 Januari 2027 masih tentatif.

| PIC dan branch | Mandat agent | Lokasi |
|---|---|---|
| Haqqi · feat/student-core | Student Core, Home, check-in, Diary, Profile; Project Lead, Integration Maintainer dan Secondary QA. Satukan perubahan shared setelah review pemilik domain. | Usulan feature/student; existing feature/auth, feature/baseline, navigation dan core/preferences. |
| Rayhan · feat/clinical-mind-spkk | Mind, screening, registry, scoring, Knowledge Base, SPKK dan safety. Gunakan fixture deterministik berversi; keputusan profesional dan aktivasi klinis tetap terpisah. | Usulan feature/mind; existing clinical/ dan tests/golden_cases.json di root. |
| Adit · feat/care-explore | Care, NARA, Chat, AI Companion, Explore, Ruang Jeda, Media Player dan integrasi katalog. Jangan gabungkan konteks percakapan; gunakan snapshot lengkap konten released dengan hak terkonfirmasi. | Usulan feature/care; existing core/cache dan shell navigasi. |
| Farhan · feat/community-professional | Space, Community, Moderasi, Psikolog, Administrator, User dan Content Management. Pisahkan privilege moderator, admin dan validator. | Usulan feature/professional; existing navigation dan docs/ADMIN_ANDROID_SPECIFICATION.md di root. |
| Aufa · qa/testing-validation | Primary QA. Susun kasus positif/negatif, bukti aktual, severity dan retest; Haqqi memeriksa integrasi. | Existing android/app/src/test, android/app/src/androidTest dan tests di root. |

Path feature, navigation dan core di atas relatif terhadap android/app/src/main/kotlin/com/fantasticefive/calma/. Paket usulan kompatibel dengan pola feature yang ada; belum menjadi implementasi. Gunakan README dan START_PROMPT anggota hanya untuk milestone yang sudah disetujui. Semua perubahan lintas modul, khususnya auth, navigasi, design system, Gradle, Room, DataStore, OpenAPI, Supabase, skema, RLS dan clinical rules, melalui Haqqi dan review PIC terkait. Bila kontrak belum tersedia, pakai fixture lokal; ajukan kontrak kepada produsen, konsumen dan QA. Jangan mengubah otorisasi untuk meloloskan tes.
