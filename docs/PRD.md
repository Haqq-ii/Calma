# Product requirements — implementasi Calma
Acuan: Calma_PRD_PSI_v1.8 (26 Desember 2026), Final Project PAIM. Status: handoff MVP akademik, belum validasi klinis.

[Addendum v1.8.1](PRD_ADDENDUM_v1.8.1.md) berlaku untuk keputusan terbatas Phase 5.0-D. FR lama dan sumber akademik tetap dipertahankan. Modul berikut menggambarkan target produk.

## Masalah dan tujuan
Mahasiswa membutuhkan cara mengenali gejala dan pola harian, memperoleh dukungan yang aman, serta mengakses layanan psikolog secara terarah. Psikolog memerlukan riwayat berizin, asesmen, penugasan dan tindak lanjut. Produktivitas klinis, pemahaman hasil bukan diagnosis dan keberhasilan alur adalah target uji, bukan capaian.
- Pengguna layanan: mahasiswa dewasa dan psikolog berwenang. Administrator adalah aktor operasional pendukung. Moderator dan validator klinis memiliki izin tugas terpisah; tiga peran Android (dua layanan, satu operasional) wajib pada MVP.
- Target PRD: ≥80% penyelesaian tugas tanpa bantuan; ≥90% memahami hasil bukan diagnosis; 100% test safety/RBAC/golden; median check-in ≤60 detik. Baseline belum diukur.

## Modul dan kontrak fitur
| Modul | Mahasiswa | Psikolog / operasional |
| --- | --- | --- |
| Auth/privasi | Splash, onboarding, login, registrasi, consent granular, akun | Login role, verifikasi penugasan |
| Home | LUMI adaptif, mood harian, tidur, energi, stres, pemicu, aktivitas, diary privat, tren, reminder | Riwayat yang diizinkan, konteks pasien |
| Mind | SRQ-20 mandiri, keselamatan, riwayat, spesifik hanya bila ditugaskan | Review dan asesmen, persetujuan rekomendasi |
| Explore | Ruang Jeda dan katalog edukasi | Kurasi dan hak publikasi |
| Space | LUMI, komunitas pseudonim, Calma Care | Moderasi dengan izin terpisah dan jadwal |
| Care | Ajukan konsultasi langsung, lihat status, hasil, Care Plan rilis | Dashboard, pasien, konsultasi, diagnosis 0..n, penugasan, Care Plan |
| Knowledge | Konten rilis yang relevan | Draf, uji, ajukan validasi, publikasi versi sah |
| Safety | Bantuan Segera lintas modul, akses tanpa login | Review manusia sesuai SOP dan izin, audit |

## Alur utama
1. Login → consent → Home. SRQ-20 tersedia di Mind; konsultasi tidak mensyaratkan SRQ.
2. SRQ → hasil indikasi + rekomendasi evaluasi bila relevan → permintaan Care dengan persetujuan berbagi.
3. Psikolog meninjau dan melakukan asesmen awal. Forward Chaining memberi saran alat spesifik berdasarkan fakta asesmen.
4. Psikolog menyetujui/menolak dan memberi alasan; assignment baru muncul di Mind.
5. Mahasiswa mengisi assignment; hasil berversi hanya dibagikan sesuai consent; psikolog review, diagnosis bila memenuhi asesmen, rilis Care Plan.
6. Home, mood, diary, LUMI dan edukasi berlangsung paralel; tidak menciptakan diagnosis.
7. Komunitas hanya aktif jika moderasi/report/block tersedia.

## Lingkup MVP dan backlog
Aktif pada rancangan: SRQ-20, PHQ-9, GAD-7, PSS-10, ISI; aktivasi klinis gated. Backlog: CBI-S, WHO-5, SPIN, UCLA, PSQI; Calma Circle dihapus. Tidak ada chat keluarga, katalog spesifik bebas, skor gabungan, diagnosis otomatis, resep, layanan krisis 24/7, integrasi SATUSEHAT nyata, pembayaran, iOS. Android mahasiswa, psikolog, administrator utama; desktop psikolog/admin fase setelah gate Android. Mode expo data sintetis, tidak ada pemeriksaan klinis palsu.

## Navigasi
Mahasiswa: Home, Mind, Explore, Space dalam floating capsule; Profil dan notifikasi header. Psikolog Android: Dashboard, Pasien, Jadwal; Knowledge Base dan profil dari workspace. Desktop: sidebar/dashboard, pasien, jadwal, Knowledge Base dan tampilan detail.
Seluruh state: loading, empty, error, permission denied, offline/draft, success, disabled/retry, safety.

## Kriteria rilis
- Seluruh must-have Android pada roadmap melewati test; consent dan fungsi safety tidak dapat dibypass.
- Tautan Figma: https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma
- FR IDs dan rincian lengkap tetap berlaku di PRD sumber; dokumen ini tidak menggantikan PRD resmi. Batasi lingkup jika tenggat pendek, bukan mengurangi safety.

## FR-109–116 tambahan
Profil mahasiswa memiliki pilihan foto opsional melalui CameraX/Photo Picker, izin just-in-time, preview, save/cancel/delete, denial fallback, tanpa analisis wajah. Administrator Android dan desktop tahap berikutnya: ringkasan, akun, verifikasi, antrean moderasi (permission terpisah), audit, pengaturan layanan, confirmation/403. Tidak ada raw clinical/diary/LUMI access. Administrator tidak dapat mengaktifkan kaidah klinis tanpa validator independen. Desktop tambahan setelah ketiga peran Android lulus gate.

## Android-first v1.2
Administrator Android: Dashboard, Pengguna, Kelola. FR-112–116 menjadi bagian MVP Android (moderasi hanya bila aktif dan grant tersedia); dashboard/status akun/verifikasi/audit/pengaturan, laporan komunitas hanya dengan grant moderator. FR desktop tetap fase 2. Tidak mengubah batas akses, tidak menambah instrumen, tidak mengubah scoring. Ikuti ADMIN_ANDROID_SPECIFICATION.md. Semua role bekerja dengan satu backend Supabase, bukan database per aplikasi.
