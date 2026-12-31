# Decisions, assumptions and release gates
## Keputusan 5.1

Review tim dan kebijakan perangkat telah dikonfirmasi. [DataStore](LOCAL_DATA_POLICY.md) disetujui untuk pengaturan umum dan status tur yang dibersihkan pada logout. Korupsi tidak diatasi dengan menimpa data. Pengecualian backup berlaku untuk seluruh preferensi. Room dan persetujuan sensitif tetap tertunda.

## Keputusan historis 5.0-D

[Addendum v1.8.1](PRD_ADDENDUM_v1.8.1.md) menetapkan tab Explore. Simpan sesi terpisah dari preferensi, empat pilihan opsional default nonaktif dan semua grant diperiksa server. Room, DataStore, mode NARA, publikasi seed, aktivasi aturan dan validasi klinis belum disetujui untuk implementasi pada checkpoint ini.

## Disetujui dari diskusi
Calma Ocean Mist; LUMI Calma Flow; Plus Jakarta Sans; Soft Elevation + Frosted Glass terbatas; Home–Mind–Explore–Space capsule; Warm Professional; dua role layanan + satu role operasional Android; flow SRQ→psikolog→spesifik; lima instrumen dalam rancangan, seluruhnya terkunci; CBI-S dan lain backlog; SPKK Forward Chaining; Android tiga role dahulu, desktop psikolog/admin fase berikutnya; Community anonim/pseudonim, Calma Circle tidak ada.
## Perlu keputusan tim
- Baseline Kotlin/Compose Material 3 + Supabase Auth/PostgreSQL/Storage + Edge Functions TypeScript; React/TypeScript fase desktop. Baseline toolchain dan minSdk tersedia di [kebijakan lokal](LOCAL_DATA_POLICY.md). Hosting produksi dan anggaran menunggu keputusan tim.
- Provider LUMI, model, data-handling, limit/biaya, penggunaan ringkasan diary, approval vendor.
- Domain validator, SOP safety & jam layanan, versi resmi Bahasa Indonesia dan izin digital instrumen, izin konten, dasar pemrosesan/retensi.
- Repo sudah dibuat: https://github.com/Haqq-ii/Calma.git; pembagian peran mengikuti [alur kerja](TEAM_WORKFLOW.md). Penetapan moderator dan admin memerlukan keputusan operator.
## Gate
A. Prototype: hanya synthetic demo; fitur klinis locked jika tidak lengkap; data nyata dilarang.
B. Test integration: semua test P0 lulus; security review; no unauthorized access; APK dan rehearsed demo.
C. Clinical release: clinical validation, permissions, reviewed safety SOP and verified resources, privacy/legal review, external security testing, stakeholder approval. B tidak menyiratkan C.

## Keputusan v1.2 (menggantikan v1.1)
Tiga aktor bisnis: mahasiswa, psikolog, administrator (operasional). Semua 3 role masuk Android; desktop ditunda sampai gate Android. Moderasi/validator tugas terpisah. Foto profil CameraX/Photo Picker opsional untuk perangkat PAB, bukan analisis klinis. Worksheet EN/ID memetakan 21 topik tanpa klaim bukti kode. Package dasar com.fantasticefive.calma telah digunakan. anggota, NIM dan pembagian belum dikonfirmasi.
