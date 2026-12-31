# Administrator Android — v1.2
Page Figma: https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-25093. Terdapat 28 frame/state. Lihat [indeks](FIGMA_SCREEN_INDEX.md). Shell Android tersedia, operasi administratif belum diterapkan. Existing desktop tetap untuk fase berikutnya. Masuk lewat login bersama, role berasal dari server; tidak ada pemilih hak akses. Dashboard, Pengguna, Kelola (floating capsule); Clinical Workspace, Plus Jakarta Sans. Halaman detail tombol kembali; gunakan sistem navigasi Android.
## Routes dan frame

Kode frame pada tabel v1.2 merupakan rujukan historis. Utamakan indeks aktif untuk navigasi desain.

| Route | Frame | Operasi / batasan |
| --- | --- | --- |
| admin/dashboard | [AM01 · Dashboard](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1637) | Ringkasan dari daftar berizin; angka total hanya jika server menyediakannya, jika tidak label jumlah dimuat. |
| admin/users | [AM02 · Pengguna](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1679) | GET /admin/users, filter dan pagination. |
| admin/users/{userId} | [AM03 · Detail akun](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1720) | Detail metadata dari hasil list berizin; POST /admin/users/{id}/status. |
| admin/manage | [AM04 · Kelola](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1752) | Hub; tampilkan aksi dengan grant yang sah. |
| admin/verifications | [AM05 · Verifikasi](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1792) | GET /admin/verifications. |
| admin/verifications/{verificationId} | [AM06 · Tinjau verifikasi](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1826) | POST /admin/verifications/{id}/decision; status sesuai kontrak, alasan wajib. |
| admin/reports | [AM07 · Moderasi](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1861) | GET /admin/moderation/reports dengan grant moderator. |
| admin/reports/{reportId} | [AM08 · Tinjau laporan](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1895) | POST /admin/moderation/reports/{id}/decision; report-only. |
| admin/audit | [AM09 · Audit](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1930) | GET /admin/audit; metadata dan pagination. |
| admin/settings | [AM10 · Pengaturan](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1966) | GET/PATCH /admin/settings; alasan, konfirmasi. |
## State
AM11 denied (403), AM12 confirmation + reason (bukan destination), AM13 loading, AM14 empty, AM15 error/retry. Modal tidak membawa PII. No optimistic update state kritis; server success sebelum menampilkan status. Detail hanya metadata item berizin dari list (deep link parse ID lalu refetch/lookup berizin; jika tidak tersedia, tampilkan unavailable). API saat ini 45 operasi; tidak menambah endpoint tanpa persetujuan dan kontrak baru. Foto kredensial asli tidak dibundel; verifikasi kredensial nyata perlu SOP dan akses private/secure, bukan URL publik. Tampilan AM06 menunjukkan data demo, bukan mekanisme upload atau pemeriksaan kredensial nyata.
## Batas kewenangan
Admin bukan psikolog; tidak boleh membaca diagnosis, pemeriksaan, diary atau AI chat; tidak mengatur role sendiri, menambah/menghapus data klinis, atau menerbitkan aturan. Moderation.review diberikan eksplisit kepada admin berwenang; clinical.validate diberikan kepada validator profesional independen. Moderator/validator adalah izin terpisah, bukan aktor UI baru. Semua tindakan diserverkan dan diaudit; token/role palsu ditolak. Admin tidak dapat mendaftarkan dirinya melalui registrasi mahasiswa. Logout/revokasi membersihkan cache dan menutup back stack.
## Gate
Cocokkan FR-112–116, PAB-06–08, AC-21–24; unit role, UI, contract, security integration; uji 403 dari akun mahasiswa/psikolog dan admin tanpa grant moderator, reason wajib, audit redacted, race/retry; Android dahulu. Pengukuran mockup demo tidak berarti full implementation.
