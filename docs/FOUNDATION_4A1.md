# Foundation 4A.1 · Migrasi lokal Calma

Branch `feat/backend-security`, dasar 4c7f1ac, Kit v1.2. Belum diterapkan online.
Target yang disebut tim adalah calma-dev (`oxyatnulauoqmrflinjk`). Verifikasi sebelumnya menemukan 0 tabel public. Nama dan riwayat migrasi remote belum terbukti. Jangan menganggap target kosong hanya dari hasil tersebut.

## Peta data

| Kebutuhan | Tabel PostgreSQL | Batas implementasi |
| --- | --- | --- |
| Auth, profil, privasi, avatar | profiles, consents | PK sama dengan auth.users.id. Backend memprovisi profil. Registrasi mahasiswa memakai default student dan mengabaikan metadata role. Akun lain diprovisi terpisah. Hanya referensi objek privat. |
| Home | daily_checkins, diary_entries | Unik per mahasiswa dan tanggal lokal. Diary privat. Pengingat Android tetap opt-in lokal. |
| Care dan konsultasi | care_cases, case_members, appointments, assessment_facts | Konsultasi tanpa SRQ diperbolehkan. Fakta tri-state. Alasan wajib, hasil opsional harus milik pemohon. |
| Mind | instrument_versions, assignments, assessments, answers, results | Versi tetap, kunci submit per mahasiswa, satu hasil immutable per asesmen. Periode dan disclaimer wajib. |
| Knowledge dan SPKK | rule_versions, rule_tests, inference_runs, rule_firings, recommendations | Snapshot, prioritas, versi, urutan firing, keputusan manusia, alasan, kunci idempotensi per kasus. Mesin inferensi belum dibuat. |
| Tindak lanjut dan edukasi | diagnoses, care_plans, care_plan_items, education_content_versions | Diagnosis 0..n. Rencana dirilis oleh psikolog berwenang. Materi berlisensi dan direview. |
| LUMI | conversations, messages | Persetujuan chat dan setiap sumber diperiksa terpisah. Tanpa integrasi vendor. |
| Community | community_aliases, community_posts, community_comments, community_reports, community_blocks | Alias terpisah, laporan punya FK sesuai jenis target. Aktivasi menunggu moderator, report dan block. |
| Safety dan notifikasi | safety_events, safety_resources, notifications | Sumber bantuan belum diisi. GET /safety/resources kelak publik via API terkurasi tanpa login. Notifikasi generik. |
| Operasional | role_permission_grants, professional_verifications, operational_decisions, service_settings, access_audit | FR-112–116. Grant terpisah, alasan dan jejak audit. Admin tidak mendapat akses catatan klinis. |

36 tabel Kit dipertahankan. Satu tambahan untuk kontrak SafetyResource. ERD utama hanya menampilkan sebagian entitas. ROOM_ERD berisi cache edukasi dan draft lokal, tidak disalin ke PostgreSQL. Dukungan PAIM berupa data fakta, versi, jejak dan keputusan. PAB mencakup data profil/avatar, otorisasi tiga peran serta pemisahan Room. Belum ada pembuktian implementasi Android atau centang worksheet.

## Temuan dan keputusan untuk review

- Draf SQL tidak memuat CaseRequest.reason/share_result_id, periode/disclaimer hasil, nama dan alasan review aturan, waktu perubahan avatar serta penyimpanan sumber bantuan. Migrasi menambahkan kolom atau tabel terkait. Waktu memakai timestamptz, tanggal check-in tetap lokal. Status memakai text dengan CHECK sesuai Kit.
- FK tunggal Kit masih memungkinkan kombinasi yang salah. FK gabungan mengikat kasus ke mahasiswa, inferensi ke rekomendasi, assignment ke mahasiswa dan versi, hasil ke asesmen. FK balik hasil yang dibagikan dipasang terakhir. Polimorfisme laporan memakai kolom generated. Report.target_id tidak membawa jenis di OpenAPI. Server harus menolak jika target ambigu atau tidak ada.
- ConsentInput tidak memuat case_id. Untuk grant personal migrasi membutuhkan pengikatan kasus yang terverifikasi. Backend harus bisa menentukan satu kasus secara tegas atau menolak permintaan. Jangan memilih kasus terakhir secara otomatis. Konfirmasi pemetaan sebelum integrasi. Nama internal sementara adalah `care`, `care.results`, `care.checkins`, `lumi.chat` dan `lumi.<sumber>`. Ini bukan perubahan pada 45 operasi. Daftar sumber yang disetujui dan versi kebijakan wajib ditetapkan tim. Jangan gunakan scope bebas dari klien untuk membaca data.
- Registry mencatat SRQ self_or_professional, API dan SQL hanya memberi rekomendasi untuk empat instrumen spesifik. Jalur yang disiapkan untuk SRQ adalah mandiri. Tunda jalur penugasan SRQ sampai diklarifikasi. Seluruh instrumen tetap draft/retired, aturan tidak dapat approved/active. Referensi lama v1.6 pada seed tidak mengesahkan instrumen. Tidak ada skor, diagnosis atau assignment otomatis.
- OperationalDecision.action bebas di API. Adapter server kelak memetakan aksi ke status target atau update untuk settings. Setiap keputusan memiliki request_id teks yang unik. Untuk sementara release materi mensyaratkan reviewer profesional independen dengan clinical.validate. Konfirmasi kewenangan kurasi sebelum membuka akses.

## Model otorisasi

Semua tabel Calma memakai RLS tanpa policy klien. Hak tabel, skema privat serta fungsi dicabut dari PUBLIC, anon, authenticated dan service_role. Fungsi internal adalah SECURITY INVOKER dengan search_path pg_catalog. Tidak ada RPC publik, trigger signup, pembacaan metadata JWT mentah, atau grant untuk backend aplikasi. BYPASSRLS tidak dipakai sebagai mekanisme otorisasi. Pemilik tabel dan superuser tetap dipercaya. Jangan memberikan kredensial pemilik kepada aplikasi.

- Untuk 4A.2, verifikasi JWT, pemilik dari baris sumber, status akun, hak per operasi dan versi kebijakan di server. Fungsi privat menerima ID aktor tepercaya. Fungsi tidak mengautentikasi identitas. Uji predicate di bawah pemilik fixture terpisah dari penolakan akses tabel sebagai role klien. Rancang jalur transaksi sempit yang ditinjau sebelum memberi akses ke backend. Akses langsung ditolak termasuk untuk pemilik data melalui JWT biasa.
- Gunakan student_access untuk cek pemilik aktif. case_access memerlukan psikolog terverifikasi, mahasiswa aktif, kasus terbuka, keanggotaan aktif dan izin untuk sumber, penerima, kasus serta versi kebijakan. result_access membatasi ke hasil yang dibagikan atau berasal dari assignment kasus. Selalu cek ulang saat membaca, menulis dan sebelum mengirim konteks. Jangan bagikan diary/chat ke psikolog. Pembacaan mahasiswa atas Care Plan harus menyaring released. Pencabutan tidak boleh diubah kembali. PK anggota Kit tidak mendukung penugasan ulang pasangan yang dicabut tanpa desain riwayat baru.
- Guard penulisan memakai versi kebijakan dari server dengan SET LOCAL pada transaksi, yaitu `calma.care_policy` dan `calma.lumi_policy`. Tanpa versi yang cocok operasi terkait ditolak. Parameter tersebut bukan bukti identitas. Akses gateway LUMI harus diperiksa sebelum pengiriman apa pun. Trigger pesan hanya memeriksa penyimpanan. Pemetaan label internal dan izin diary mentah belum dirilis.
- Grant diisi hanya melalui provisioning tepercaya. Keputusan operasional dan perubahan terkait harus satu transaksi, satu target, aksi sesuai status dan grant aktif. Audit otomatis mencatat ID keputusan tanpa alasan privat. Gagal mutasi harus rollback. Backend kelak mencatat penolakan secara terpisah, juga semua pembacaan klinis, perubahan consent, grant dan aktivitas sensitif tanpa isi catatan.
- Dilarang membuka instrumen dengan perubahan data. Diperlukan review dan migrasi baru setelah semua gate klinis. Sebelum itu uji safety segera saat draft, scoring berversi, completeness, replay bersamaan, pencegahan duplikasi rekomendasi per episode, otorisasi reviewer, review riwayat dan konsistensi rilis. Satu transaksi server perlu menjamin submit + result + safety serta approval + assignment. Constraint unik saja belum mengembalikan hasil retry. Tidak ada pengujian positif dengan instrumen aktif.

## Hasil pengujian dan reproduksi

PGlite 0.6.4 in-memory, Node, role anon/authenticated/service_role dan auth.users minimal sintetis. Tiga migrasi berhasil dijalankan berurutan. 126 pemeriksaan lulus. Suite juga memeriksa jumlah operasi API, tabel Kit, registry, rollback dengan kegagalan yang disengaja dan pemasangan seed draft dua kali. Docker Desktop tidak siap saat pengujian (timeout dan HTTP 500). Belum menguji PostgreSQL Supabase penuh, PostgREST, JWT asli, konkurensi multi-sesi, Storage, integrasi API, perangkat atau database online.

Dari root PowerShell dengan PGlite 0.6.4 yang sudah terpasang di direktori sementara sesi ini, jalankan perintah berikut. Pada mesin lain arahkan NODE_PATH ke node_modules PGlite yang disetujui. Tidak ada koneksi database eksternal.

```powershell
$env:NODE_PATH = Join-Path ([IO.Path]::GetTempPath()) 'calma-4a1-pglite-73cfc2\node_modules'
node tests/phase4a1/test.cjs
```

| Skenario QA lokal | Bukti dari suite |
| --- | --- |
| Anon, role aplikasi dan service_role | SELECT langsung, promosi role, grant dan fungsi privat ditolak. RLS mengembalikan nol diary dengan SELECT sementara. |
| Mahasiswa | Predikat pemilik aktif menerima pemilik, menolak akun lain. Check-in duplikat, avatar non-mahasiswa dan konteks LUMI tanpa consent ditolak. |
| Psikolog | Verifikasi dan izin sesuai menerima fakta. Anggota tanpa izin, nonanggota, versi salah, revocation, hasil tanpa izin terpisah dan lintas kasus ditolak. Rilis Care Plan teruji. |
| Admin | Grant eksplisit, alasan, target, request duplikat, audit immutable, moderator terpisah, validator terpisah. |
| Klinis | Konsultasi langsung, fakta unknown, safety memblokir inferensi, keputusan tanpa alasan ditolak, lima draft serta aktivasi diblokir. |

## Urutan penerapan dan pemulihan untuk 4A.2

1. Tunggu persetujuan eksplisit. Konfirmasi ulang identitas target, pemilik, backup yang dapat dipulihkan, versi PostgreSQL 15+, auth.users, role platform, ACL bawaan, riwayat migrasi dan tidak ada tabrakan objek. Hentikan bila ada drift. PAT MCP tetap read-only. Jangan menjalankan skrip database/ Kit di samping baseline.
2. Ulangi di Supabase lokal terisolasi dahulu. Terapkan setiap file secara atomik dengan runner migrasi yang merekam versinya. Jangan memakai autocommit per statement. Urutkan `20261227000100_calma_schema.sql` → `20261227000200_calma_authorization.sql` → `20261227000300_calma_integrity.sql`. Jangan sertakan fixture atau seed dalam penerapan online.
3. Jika ada kegagalan, hentikan urutan, rollback transaksi aktif dan cocokkan katalog dengan riwayat versi. File terdahulu yang berhasil tetap tertutup. Jangan jalankan ulang baseline di atas objek yang sudah ada. Untuk versi yang telah tercatat gunakan migrasi perbaikan baru setelah review. Bila perlu pemulihan penuh, pulihkan backup ke lingkungan terisolasi, validasi dan minta persetujuan tim sebelum cutover. Tidak ada DROP otomatis atau manipulasi riwayat.
4. Sebelum membuka akses, QA memeriksa 37 tabel, PK/FK, RLS dan ACL efektif termasuk grant turunan, fungsi privat, akses lintas pengguna, pencabutan bersamaan, audit, penguncian klinis dan pemulihan. Lakukan review bersama empat developer dan QA. Phase 4A.2 dan penerapan online masih menunggu keputusan pengguna.
