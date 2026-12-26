# Decisions, assumptions and release gates
## Disetujui dari diskusi
Calma Ocean Mist; LUMI Calma Flow; Plus Jakarta Sans; Soft Elevation + Frosted Glass terbatas; Home–Mind–Space capsule; Warm Professional; dua role layanan + satu role operasional Android; flow SRQ→psikolog→spesifik; lima instrumen aktif pada rancangan; CBI-S dan lain backlog; SPKK Forward Chaining; Android tiga role dahulu, desktop psikolog/admin fase berikutnya; Community anonim/pseudonim, Calma Circle tidak ada.
## Perlu keputusan tim
- Baseline Kotlin/Compose Material 3 + Supabase Auth/PostgreSQL/Storage + Edge Functions TypeScript; React/TypeScript fase desktop. Versi toolchain, min SDK, hosting dan budget perlu keputusan tim.
- Provider LUMI, model, data-handling, limit/biaya, penggunaan ringkasan diary, approval vendor.
- Domain validator, SOP safety & jam layanan, versi resmi Bahasa Indonesia dan izin digital instrumen, izin konten, dasar pemrosesan/retensi.
- Repo sudah dibuat: https://github.com/Haqq-ii/Calma.git; PIC, timeline kickoff, pembagian, moderator, admin perlu keputusan.
## Gate
A. Prototype: hanya synthetic demo; fitur klinis locked jika tidak lengkap; data nyata dilarang.
B. Test integration: semua test P0 lulus; security review; no unauthorized access; APK dan rehearsed demo.
C. Clinical release: clinical validation, permissions, reviewed safety SOP and verified resources, privacy/legal review, external security testing, stakeholder approval. B tidak menyiratkan C.

## Keputusan v1.2 (menggantikan v1.1)
Tiga aktor bisnis: mahasiswa, psikolog, administrator (operasional). Semua 3 role masuk Android; desktop ditunda sampai gate Android. Moderasi/validator tugas terpisah. Foto profil CameraX/Photo Picker opsional untuk perangkat PAB, bukan analisis klinis. Worksheet EN/ID memetakan 21 topik tanpa klaim bukti kode. Package com.fantasticefive.calma masih usulan; anggota, NIM dan pembagian belum dikonfirmasi.
