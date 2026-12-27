# Calma · Laporan akhir Foundation Phase 4A.1

**Persiapan skema database dan migrasi Supabase**  
Fantastice Five · 27 Desember 2026 · Development Kit v1.2 · PRD v1.8

## 1. Ringkasan pengerjaan

**Persiapan lokal selesai.** Tiga migrasi membentuk 37 tabel PostgreSQL. Eksekusi terakhir di PGlite menghasilkan **126 pemeriksaan lulus, 0 gagal**. Pengujian menggunakan data sintetis dan simulasi peran Supabase. Tim belum menjalankan migrasi pada Supabase online atau membuka akses aplikasi.

Hasil ini cukup untuk peninjauan skema oleh empat pengembang dan satu QA/Software Tester. Kesiapan integrasi Supabase, rilis klinis, dan penerapan daring masih memerlukan verifikasi tersendiri.

## 2. Tujuan dan ruang lingkup

Fase ini menyiapkan struktur data untuk satu aplikasi Android dengan tiga peran, yaitu mahasiswa, psikolog, dan administrator operasional. Tim mencocokkan skema awal dengan [PRD](../PRD.md), [desain teknis](../TECHNICAL_DESIGN.md), [skema data](../DATABASE_SCHEMA.md), [ERD PostgreSQL](../../architecture/ERD.mmd), [ERD Room](../../architecture/ROOM_ERD.mmd), [kontrak OpenAPI](../../api/openapi.yaml), serta spesifikasi [klinis](../CLINICAL_SPECIFICATION.md), [SPKK](../SPKK_SPECIFICATION.md) dan [administrator Android](../ADMIN_ANDROID_SPECIFICATION.md).

Pekerjaan mencakup migrasi berurutan, integritas relasi, otorisasi, persetujuan penggunaan data, pengujian lokal, dan rencana pemulihan. Cakupan PAIM meliputi fakta asesmen dan jejak inferensi. Cakupan PAB meliputi dukungan data untuk tiga peran, avatar privat, serta pemisahan penyimpanan lokal Room. Bukti implementasi 21 topik PAB di Android tetap memerlukan pengujian perangkat.

Fase ini tidak mencakup pembuatan API, deployment Edge Functions, integrasi Android, perubahan Figma, pengembangan desktop, pengaktifan instrumen, atau perubahan database daring.

## 3. Status implementasi

| Komponen | Status pada akhir fase |
| --- | --- |
| Skema dan migrasi | Tiga file SQL berhasil dijalankan berurutan di PostgreSQL dalam memori. |
| Model data | 36 tabel Kit dipertahankan dan satu tabel ditambahkan untuk sumber bantuan terverifikasi. |
| Otorisasi | RLS, pembatasan hak akses, fungsi privat dan trigger tersedia. Jalur transaksi aplikasi belum dibuka. |
| Kontrak API | Terdapat 45 operasi dalam kontrak. Pemeriksaan jumlah operasi tidak membuktikan setiap endpoint berfungsi. |
| Instrumen dan SPKK | Lima instrumen terkunci. Aturan masih berupa draf. Mesin inferensi dan scoring klinis belum diimplementasikan. |
| Supabase online | Tidak berubah. Identitas target dan riwayat migrasi masih perlu dikonfirmasi. |

### Inventaris 37 tabel

| Kelompok fitur | Jumlah | Tabel |
| --- | ---: | --- |
| Auth, profil, avatar dan privasi | 2 | `profiles`, `consents` |
| Daily Check-in dan Diary | 2 | `daily_checkins`, `diary_entries` |
| Konsultasi, jadwal dan asesmen psikolog | 4 | `care_cases`, `case_members`, `appointments`, `assessment_facts` |
| Skrining, penugasan dan hasil | 5 | `instrument_versions`, `assignments`, `assessments`, `answers`, `results` |
| Knowledge Base dan SPKK Forward Chaining | 5 | `rule_versions`, `rule_tests`, `inference_runs`, `rule_firings`, `recommendations` |
| Diagnosis, Care Plan dan edukasi | 4 | `diagnoses`, `care_plans`, `care_plan_items`, `education_content_versions` |
| LUMI AI | 2 | `conversations`, `messages` |
| Community dan moderasi | 5 | `community_aliases`, `community_posts`, `community_comments`, `community_reports`, `community_blocks` |
| Keselamatan dan notifikasi | 3 | `safety_events`, `safety_resources`, `notifications` |
| Operasional dan audit | 5 | `role_permission_grants`, `professional_verifications`, `operational_decisions`, `service_settings`, `access_audit` |

## 4. Inventaris perubahan

Seluruh berkas di bawah merupakan **tambahan** terhadap commit dasar. Tidak ada berkas terlacak yang diubah atau dihapus. Berkas asli di direktori `database/` tetap menjadi referensi Kit.

| Berkas baru | Fungsi |
| --- | --- |
| [20261227000100_calma_schema.sql](../../supabase/migrations/20261227000100_calma_schema.sql) | Skema, relasi, constraint, indeks, RLS dan pencabutan hak akses langsung. |
| [20261227000200_calma_authorization.sql](../../supabase/migrations/20261227000200_calma_authorization.sql) | Pemeriksaan pemilik, profesi, izin, persetujuan, keputusan administratif dan audit. |
| [20261227000300_calma_integrity.sql](../../supabase/migrations/20261227000300_calma_integrity.sql) | Pemeriksaan penulisan data, penugasan, hasil, Care Plan, konteks LUMI dan materi. |
| [fixture.sql](../../tests/phase4a1/fixture.sql) | Akun, kasus dan catatan sintetis untuk pengujian terisolasi. |
| [test.cjs](../../tests/phase4a1/test.cjs) | Menyiapkan PGlite, menjalankan migrasi dan memeriksa skenario positif serta negatif. |
| [FOUNDATION_4A1.md](../FOUNDATION_4A1.md) | Catatan teknis, temuan kontrak, model otorisasi dan pemulihan. |
| [PHASE_04A_01_REPORT.md](PHASE_04A_01_REPORT.md) | Laporan akhir dan titik lanjut untuk tim. |

## 5. Keputusan teknis dan alasan

| Keputusan | Alasan |
| --- | --- |
| Baseline baru untuk target kosong, diikuti otorisasi dan integritas | Urutan dependensi dapat ditinjau. Skrip awal Kit tidak perlu dijalankan ulang bersama migrasi. |
| UUID profil merujuk `auth.users.id`, peran awal `student`, perubahan identitas dan peran diblokir | Mengikat akun ke sumber identitas Supabase dan membatasi promosi mandiri. Pembuatan akun berwenang memerlukan jalur provisioning tepercaya. |
| Foreign key gabungan, constraint unik, status berbasis `CHECK`, waktu `timestamptz` | Mencegah kombinasi mahasiswa, kasus dan versi yang keliru. Check-in menggunakan tanggal lokal agar unik per mahasiswa per hari. |
| RLS tanpa kebijakan langsung bagi klien, fungsi privat `SECURITY INVOKER` dengan `search_path` terbatas | Menutup akses tabel sampai jalur server dengan hak minimum tersedia. Server wajib memverifikasi identitas pemanggil. |
| Persetujuan per penerima, kasus, sumber dan versi kebijakan | Persetujuan konsultasi tidak otomatis mengizinkan akses hasil, Diary atau konteks LUMI. Pencabutan dipertahankan sebagai riwayat. |
| Keputusan admin terikat pada izin, target, alasan dan transaksi yang sama | Mencegah penggunaan keputusan untuk target berbeda serta menjaga jejak audit tanpa menyalin isi catatan. |
| Kunci aktivasi pada database | SRQ-20, PHQ-9, GAD-7, PSS-10 dan ISI tetap terkunci. Aktivasi memerlukan peninjauan serta migrasi baru sesuai [ketentuan rilis](../DECISIONS_AND_GATES.md). |
| PGlite sementara dan fixture terpisah | Memungkinkan eksekusi SQL ketika Docker tidak siap, tanpa penambahan dependensi proyek atau data nyata. |

## 6. Ketidaksesuaian dengan Development Kit

| Temuan | Penanganan atau keputusan yang masih diperlukan |
| --- | --- |
| Draf SQL belum menyimpan alasan konsultasi, hasil yang dibagikan, periode hasil dan disclaimer. | Kolom ditambahkan. Konsultasi langsung tanpa SRQ tetap diperbolehkan. Jika ada hasil, pemiliknya harus sesuai. |
| Relasi tunggal dalam Kit belum mengikat semua referensi pada kasus dan versi yang sama. | FK gabungan mengikat kasus, inferensi, rekomendasi, mahasiswa, penugasan dan hasil. |
| Metadata aturan, waktu pembaruan avatar dan penyimpanan sumber Bantuan Segera belum lengkap. | Kolom terkait dan tabel `safety_resources` ditambahkan. Belum ada sumber bantuan yang diisi atau diverifikasi dalam fase ini. |
| `ConsentInput` belum membawa `case_id` sedangkan izin personal memerlukan kasus tertentu. | Server harus dapat menentukan satu kasus secara tegas atau menolak permintaan. Pemetaan kasus, nama scope dan versi kebijakan perlu disepakati. |
| `Report.target_id` belum menyatakan jenis objek. | Database membedakan post dan comment. Server harus menolak target yang tidak ditemukan atau ambigu. |
| Registry SRQ menyebut `self_or_professional`, sedangkan rekomendasi hanya mencakup empat instrumen spesifik. | Jalur SRQ yang disiapkan adalah mandiri. Penugasan SRQ oleh profesional ditunda sampai ada keputusan. |
| Pemetaan aksi admin dan otoritas peninjau edukasi belum sepenuhnya ditentukan. | Tinjau pemetaan aksi ke status serta persyaratan sementara berupa peninjau profesional independen dengan `clinical.validate`. |

## 7. Perintah pengujian yang dijalankan

Perintah berikut dijalankan melalui PowerShell dari root repositori `D:\Calma` selama pengerjaan fase. Pemeriksaan Docker dilakukan sebelum beralih ke PGlite.

```powershell
docker desktop start --timeout 90
docker desktop status
docker --context desktop-linux info --format '{{.ServerVersion}}'
```

Setelah memperoleh persetujuan untuk memasang PGlite sementara, agen menjalankan perintah berikut. Versi yang terpasang saat pengujian adalah **0.6.4**. Perintah instalasi awal tidak mengunci versi.

```powershell
$tmp=Join-Path ([IO.Path]::GetTempPath()) 'calma-4a1-pglite-73cfc2'
npm.cmd install --prefix $tmp --ignore-scripts --no-audit --no-fund --no-save --package-lock=false --fetch-retries=1 @electric-sql/pglite
```

Perintah pengujian berikut dijalankan beberapa kali selama perbaikan. Direktori sementara hanya berlaku pada mesin pengujian. Untuk reproduksi, gunakan lokasi `node_modules` yang memuat versi PGlite yang sama.

```powershell
$env:NODE_PATH=Join-Path ([IO.Path]::GetTempPath()) 'calma-4a1-pglite-73cfc2\node_modules'
node tests/phase4a1/test.cjs
```

Runner membuat database baru dalam memori, menyimulasikan `auth.users` dan peran platform, menguji kegagalan transaksi, menerapkan tiga migrasi, menjalankan seed draf dua kali, lalu memuat fixture. Tidak digunakan koneksi ke database eksternal.

## 8. Hasil pengujian aktual

| Eksekusi | Hasil |
| --- | --- |
| Docker Desktop | Startup melewati 90 detik. Permintaan ke engine mengembalikan HTTP 500. Pengujian Supabase lokal penuh tidak berjalan. |
| PGlite pada iterasi awal | Ditemukan constraint avatar yang menolak profil tanpa foto. Setelah diperbaiki, 103 pemeriksaan lulus pada suite awal. |
| Perluasan suite | Ditemukan kesalahan pembatas badan fungsi SQL. Skenario lintas kasus juga semula ditolak oleh otorisasi sebelum menguji FK. Keduanya diperbaiki dan diuji ulang. |
| PGlite pada eksekusi terakhir | **126 pemeriksaan lulus, 0 gagal.** Ketiga migrasi berhasil dijalankan. Proses berakhir dengan kode keluar 0. |

Keluaran akhir yang tercatat dari runner adalah

```text
Kit: 36 tables, 45 operations
Applied locally: 20261227000100_calma_schema.sql
Applied locally: 20261227000200_calma_authorization.sql
Applied locally: 20261227000300_calma_integrity.sql
PASS: 126 checks, 37 tables. Synthetic in-memory PostgreSQL only.
```

Angka 126 berasal dari penghitung pemeriksaan positif dan penolakan yang sesuai harapan. Runner berhenti pada kegagalan pertama. Nilai 0 gagal pada eksekusi terakhir disimpulkan dari selesainya suite dan kode keluar 0. Hasil 103 dari iterasi awal tidak dijumlahkan kembali. Laporan ini memakai hasil fase tersebut. Isi enam berkas pekerjaan telah dicocokkan kembali saat penyusunan laporan.

## 9. Kendala, risiko dan keterbatasan

- Verifikasi sebelumnya menemukan 0 tabel di schema `public`. Nama target `calma-dev` dan riwayat migrasi belum dapat dipastikan melalui seluruh operasi metadata. Kondisi tersebut tidak cukup untuk menyatakan target aman bagi baseline.
- PGlite menyimulasikan sebagian lingkungan PostgreSQL. Hak akses bawaan Supabase, role turunan, JWT, PostgREST, Storage dan koneksi multi-sesi belum diuji pada platform asli.
- Constraint unik membantu mencegah duplikasi. Perilaku retry yang mengembalikan hasil yang sama, kondisi balapan, serta transaksi submit–hasil–safety dan persetujuan–penugasan masih harus dibuktikan.
- PK keanggotaan kasus membatasi penugasan kembali pasangan yang sudah dicabut. Tim perlu memutuskan cara mempertahankan riwayat sebelum mendukung penugasan ulang.
- Rollback yang diuji mencakup kegagalan buatan pada transaksi baseline. Pemulihan dari backup dan pemulihan lintas beberapa migrasi belum diuji.
- Build, lint dan tes Android tidak dijalankan pada fase database ini. Tidak ada dasar untuk menyatakan kesiapan demo klinis atau produksi.

## 10. Keamanan yang sudah dan belum diverifikasi

| Area | Terverifikasi dengan data sintetis | Masih perlu dibuktikan |
| --- | --- | --- |
| Akses langsung | Seluruh 37 tabel memiliki PK dan RLS. Hak tabel serta fungsi privat diperiksa untuk `anon`, `authenticated` dan `service_role`. RLS menyembunyikan Diary saat hak baca sementara diberikan. | ACL efektif pada Supabase asli, peran turunan, autentikasi JWT dan jalur server berhak minimum. |
| Mahasiswa | Akses pemilik Diary, penolakan akun lain, larangan promosi mandiri menjadi psikolog atau admin, dan penolakan grant mandiri. | Registrasi sebenarnya, pemetaan identitas server, penanganan sesi dan kebijakan penyimpanan privat. |
| Psikolog dan consent | Verifikasi profesional, keanggotaan, versi izin, pencabutan, pemisahan kasus, penolakan akses hasil tanpa scope dan pembatasan rilis Care Plan. | Akses terhadap hasil klinis aktif, pencabutan serentak, audit baca dan setiap endpoint klinis. |
| Admin dan moderator | Izin eksplisit, pemisahan validator, pencabutan moderator, alasan, kesesuaian target, duplikasi permintaan dan penolakan penghapusan audit. | Proyeksi metadata API, audit penolakan di luar transaksi gagal, serta integrasi antrean moderasi. |
| LUMI dan keselamatan | Penyimpanan pesan ditolak tanpa izin dasar atau sumber yang sesuai. Safety event terbuka memblokir inferensi rutin. Aktivasi aturan dan lima instrumen ditolak. | Pemeriksaan sebelum pengiriman ke penyedia AI, deteksi safety saat draf, bantuan publik terverifikasi, scoring dan validasi klinis. |

Pengujian positif terhadap fungsi privat dijalankan dalam konteks pemilik fixture. Penolakan akses langsung diuji terpisah menggunakan peran simulasi. Fungsi privat menerima ID aktor yang harus berasal dari identitas terverifikasi di server. Pemilik tabel dan superuser tetap merupakan pihak tepercaya.

## 11. Status Git

| Pemeriksaan | Status saat laporan disusun |
| --- | --- |
| Repositori | `D:\Calma` |
| Branch aktif | `feat/backend-security` |
| HEAD lokal | `4c7f1ac` · merge fondasi navigasi dan autentikasi |
| Working tree | Tujuh berkas baru termasuk laporan, seluruhnya belum dilacak dan belum di-stage. |
| Berkas terlacak | Tidak ada perubahan atau penghapusan. |
| Aktivitas Git | Tidak ada staging, commit, push, merge, pembuatan pull request atau perubahan identitas Git oleh agen. |

## 12. Checklist acceptance criteria

### Selesai dalam batas Phase 4A.1

- [x] Skema Kit, ERD, domain tiga peran, spesifikasi klinis dan kontrak API ditinjau. Perbedaan yang memerlukan keputusan dicatat.
- [x] Tiga migrasi versioned disiapkan dan berhasil dijalankan berurutan di PGlite.
- [x] PK, FK, indeks, status, waktu, keunikan dan referensi ke `auth.users` disiapkan.
- [x] RLS dan pembatasan hak akses diterapkan pada 37 tabel dalam lingkungan uji.
- [x] Skenario positif dan negatif mencakup mahasiswa, psikolog, admin, pengguna anonim dan pengguna tanpa persetujuan yang diperlukan.
- [x] Seluruh instrumen tetap terkunci. Fixture sintetis dipisahkan dari migrasi.
- [x] Kegagalan baseline dan rollback transaksi diuji. Langkah pemulihan lanjutan didokumentasikan.
- [x] Tidak ada perubahan daring, perubahan aplikasi, atau perluasan izin akses.

### Belum selesai dan berada di luar verifikasi lokal fase ini

- [ ] Review bersama pengembang dan QA serta keputusan atas kesenjangan kontrak.
- [ ] Pengujian Supabase lokal penuh, termasuk transaksi serentak, JWT dan pemulihan backup.
- [ ] Konfirmasi identitas target, riwayat migrasi, hak akses efektif, dan persetujuan eksplisit sebelum penerapan daring.
- [ ] Verifikasi klinis, lisensi, SOP keselamatan, privasi dan pengujian integrasi sebelum membuka fitur terkait.

## 13. Rekomendasi tahap berikutnya

Setelah persetujuan pengguna, prioritaskan peninjauan migrasi dan pengujian integrasi untuk Phase 4A.2. Pengembang meninjau pemetaan kontrak dan rancangan otorisasi server. QA mengulang matriks izin dan pengujian pemulihan di lingkungan Supabase lokal yang terisolasi.

Urutan yang direncanakan adalah **schema → authorization → integrity**. Terapkan setiap file dalam satu transaksi dengan pencatatan versi. Jangan menjalankan skrip Kit awal di samping baseline atau memasukkan seed dan fixture ke target daring.

Jika terjadi kegagalan, hentikan urutan dan lakukan rollback transaksi aktif. Cocokkan katalog dengan riwayat versi sebelum melanjutkan. Pertahankan file yang telah berhasil tercatat dan gunakan migrasi korektif setelah review. Jika diperlukan, uji pemulihan backup di lingkungan terisolasi sebelum meminta persetujuan pemulihan target. Hindari penghapusan otomatis dan manipulasi riwayat.

## 14. Checkpoint untuk sesi lanjutan

1. Buka `D:\Calma`. Baca [AGENTS.md](../../AGENTS.md), [catatan teknis Phase 4A.1](../FOUNDATION_4A1.md) dan laporan ini.
2. Periksa `git status --short --branch --untracked-files=all`. Pastikan branch sesuai tugas yang disetujui dan pertahankan perubahan anggota tim. Enam berkas pekerjaan dan laporan masih belum di-stage pada akhir sesi ini.
3. Gunakan tiga migrasi di [supabase/migrations](../../supabase/migrations/) dan [runner lokal](../../tests/phase4a1/test.cjs) sebagai titik acuan. Hasil pembanding terakhir adalah 37 tabel dan 126 pemeriksaan lulus. Jika direktori sementara sudah hilang, konfirmasikan ketersediaan alat sebelum melakukan instalasi baru.
4. Bawa keputusan tentang pemetaan consent, target laporan, SRQ, kewenangan kurasi dan transaksi backend ke review tim. Pertahankan akses MCP dalam mode baca-saja.
5. **Berhenti di akhir Phase 4A.1.** Phase 4A.2 belum dimulai. Persetujuan untuk melanjutkan fase dan persetujuan untuk mengubah Supabase online harus jelas sebelum tindakan terkait dilakukan.
