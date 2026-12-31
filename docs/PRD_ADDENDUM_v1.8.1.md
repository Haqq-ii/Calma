# Calma · Addendum PRD v1.8.1

30 Desember 2026 · PAIM · Foundation 5.0-D · Fantastice Five

Berlaku sebagai perubahan terbatas terhadap [PRD implementasi](PRD.md) dan [PRD sumber v1.8](../sources/Calma_PRD_PSI_v1.8.docx). Sumber PAIM/PAB, FR-109–116, aturan keselamatan, hak akses dan gate klinis tetap berlaku. Paket eksternal 30 Desember menjadi acuan rancangan. Dokumen ini tidak memberi izin migrasi, pengaktifan layanan atau pemrosesan data kesehatan.

## Keputusan yang sudah disetujui

| ID | Keputusan dan acceptance | Status aplikasi |
|---|---|---|
| D01 | Mahasiswa memakai Home → Mind → Explore → Space. Tab punya tujuan unik, pilihan mengikuti back stack. Profil dan notifikasi tetap di header. Psikolog dan admin masing-masing tetap tiga tab. | Navigasi shell tersedia. Care tetap di Space. Tidak ada tab baru untuk peran lain. |
| D02 | Explore menggunakan tujuan bertipe Education dengan path student/education. student/explore adalah alias desain, bukan deep link. Detail memakai contentId dan tetap memerlukan konteks sah. | Label dan tab tersedia. Katalog, pemutar dan rekomendasi belum tersedia. |
| D03 | DataStore hanya untuk preferensi nonrahasia. Empat opsi default mati. Sesi tetap pada penyimpanan aman. Backend memutus akses, termasuk ketika pengguna mengganti akun, role, kasus atau penerima. | Ketentuan untuk 5.1. Belum ada DataStore atau Room. Dua centang pendaftaran hanya untuk pembuatan akun. |
| D04 | Tiga mode aplikasi dan suite QA terpisah. Data sintetis, identitas dan role dari server pada mode online, fixture terisolasi pada demo. | Auth dan empat operasi Edge tersedia menurut [bukti 4B](reports/PHASE_04B_FINAL_REPORT.md). Pengujian 5.0-D lokal. |

## Rancangan PAIM yang belum menjadi fitur aktif

| Area | Alur sasaran | Prasyarat |
|---|---|---|
| Akses dan privasi | Persetujuan ketentuan akun, lalu empat pilihan terpisah, Atur nanti, panduan sekali per versi, pengaturan ulang dari profil. | Sahkan usia preferensi, identitas pemilik, versi kebijakan, penerima dan mekanisme pencabutan. |
| Home dan Explore | Mood, pintasan, Ruang Jeda editorial dan rekomendasi hanya dengan izin yang sah. Katalog staging 12 artikel, 15 YouTube, 8 audio terpandu, 5 musik dan 7 ambient. | 47 item tidak diterbitkan. Periksa sumber, hak penggunaan, representasi jenis dan review. Tidak ada pengunduhan media implisit. |
| Mind dan Care | SRQ-20 umum mandiri. Konsultasi tetap tersedia tanpa SRQ. Status tinjauan, penugasan, hasil dan Care Plan mengikuti keputusan profesional. | Pertahankan kontrak skor, jangan hitung jawaban kosong. Safety butir 17 berlaku segera walau belum submit atau skor rendah. Tidak ada katalog bebas instrumen spesifik. |
| SPKK | Tahap pertama mengusulkan pertanyaan klarifikasi dari pola berizin. Tahap kedua memakai fakta yang dikonfirmasi profesional. | Belum ada aktivasi. Perlu validator independen, sumber dan versi aturan, audit, keputusan psikolog serta pemeriksaan safety sebelum penugasan. PHQ-9, GAD-7, PSS-10 dan ISI hanya berdasarkan penugasan. |
| Care, NARA dan LUMI | NARA harus dikenali sebagai AI pendamping, bukan psikolog berlisensi. LUMI tetap terpisah untuk refleksi nonklinis. Mode manusia harus terverifikasi. Hybrid mensyaratkan tinjauan sebelum balasan. | Belum ada gateway NARA yang disetujui. Dilarang membuat diagnosis, resep atau assignment oleh AI. Diary dan chat LUMI tetap privat. Jangan menjanjikan ketersediaan operator. |
| Community | Feed kronologis, nama samaran, dukungan, simpan, cerita saya, blokir, laporan post atau komentar. | Perlu moderasi sebelum terbit, keputusan beralasan, status dikembalikan dan audit. Tanpa ranking klinis atau DM. |
| Staf | Antrean konsultasi awal, review bukti, KB, layanan, konten dan moderasi. | Role admin tidak memberi hak klinis. Moderator dan validator terpisah. Desktop menunggu gate Android. |

## Batas kontrak

Endpoint Edge yang tersedia adalah GET /me, GET /cases, POST /consents dan POST /consents/{id}/revoke. Operasi lain di OpenAPI adalah kontrak sasaran. Tidak ada aktivasi consent dev. Grant care terkait subjek, tujuan, scope, policy_version, case_id, grantee_id dan membership_id yang masih berlaku. Berbagi ulang hasil historis memerlukan izin eksplisit terkait result_id. Izin manusia tidak mewakili izin pemrosesan AI.

Pengguna dapat berkonsultasi tanpa memberikan konteks tambahan. Bila grant sah masih cocok, jangan meminta persetujuan berulang. Bila versi, tujuan atau penerima berubah, verifikasi ulang dan minta persetujuan yang sesuai. Jangan mengambil keputusan akses dari cache. Saat offline, hentikan penggunaan konteks dan nyatakan bila pencabutan belum terkonfirmasi.

[Registry dan alias](ANDROID_ROUTES.json) · [Indeks aktif](FIGMA_SCREEN_INDEX.md) · [Kebijakan data lokal](LOCAL_DATA_POLICY.md) · [Gate dan keputusan](DECISIONS_AND_GATES.md)
