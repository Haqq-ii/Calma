# Calma · Laporan akhir Foundation 4A

**Migrasi 001–007 dan Edge Function calma versi 1 sudah terpasang di kedua proyek.** Di calma-test, 46 pemeriksaan hosted lulus. Di calma-dev, pemeriksaan kondisi awal, skema, hak akses dan empat smoke test penolakan JWT lulus. Penggunaan tetap terbatas pada pengembangan tanpa data kesehatan nyata.

Branch `feat/backend-security`, basis deployment `eefb488` dengan perubahan lokal yang belum di-stage. Target pengujian adalah **Fantastice Five / calma-test**, ref `cgsjvybwtfngxdjgzaij`. Identitas Git, konfigurasi MCP dan PAT baca-saja lama tetap utuh. Tidak ada penggunaan Docker, perubahan WSL, staging, commit, push, perubahan Android, desktop atau Figma. Phase 4B belum dimulai.

## Perubahan yang ditinjau

| Berkas | Perubahan |
| --- | --- |
| [006](../../supabase/migrations/20261227000600_calma_identity_gateway.sql) | Baru. Pemisahan role, provisioning, policy RLS, audit, kontrol consent dan satu RPC. |
| [007](../../supabase/migrations/20261227000700_calma_verified_claims.sql) | Baru. Koreksi pembacaan klaim JWT dari transaksi PostgREST untuk role internal. |
| [Konfigurasi](../../supabase/config.toml), [entry point](../../supabase/functions/calma/index.ts), [handler](../../supabase/functions/calma/handler.mjs) | Baru. Empat operasi dasar dan verifikasi bearer melalui Auth. |
| [Panduan modul](../../supabase/functions/README.md), [adaptor Auth](../../api/auth.mjs), [manifest test](../../api/calma-test.json) | Baru. Kontrak bersama, registrasi, login, refresh, logout dan konfigurasi nonrahasia untuk handoff. |
| [Database lokal](../../tests/phase4a/database.cjs), [tes handler](../../tests/phase4a/edge.test.mjs) | Baru. Regresi QA tanpa kredensial. |
| [Terminal operator](../../tests/phase4a/cloud.ps1), [integrasi cloud](../../tests/phase4a/cloud.mjs) | Baru. Login sintetis, HTTP Data API, pengujian paralel dan pemeriksaan arsip. |
| [Validator](../../tests/phase4a2/cloud/target.ps1), [panduan lama](../../tests/phase4a2/cloud/README.md) | Diperbarui untuk tujuh versi dan penanda prosedur historis. |
| [Manifest dev](../../api/calma-dev.json), [deployment](../../tests/phase4a/deploy.mjs), [grant](../../tests/phase4a/grants.sql) | Baru pada penyelesaian 4A. Target eksplisit, unggahan dua berkas dan pemeriksaan metadata. |
| [Laporan ini](PHASE_04A_FINAL_REPORT.md) | Baru. Bukti dan batas penerimaan 4A. |

Cache CLI lokal `supabase/.temp/cli-latest` sudah ada sebelumnya. Biarkan di luar commit. Tidak ada berkas yang dihapus.

## Implementasi dan batas kepercayaan

- Registrasi mahasiswa memakai penanda khusus dan nama tampilan. Trigger membuat profil mahasiswa saat email terkonfirmasi. Metadata role diabaikan. Undangan staf tidak diubah otomatis menjadi mahasiswa. Role pada profil tetap tidak dapat diubah.
- Fungsi provisioning privat memerlukan identitas Auth terkonfirmasi, role awal yang diizinkan, nama dan UUID persetujuan. Akses hanya melalui operator SQL berwenang. Kecocokan UUID persetujuan terhadap keputusan tim tetap tanggung jawab operator. Verifikasi psikolog dan izin admin berdiri sendiri. Tidak ada hak validator otomatis.
- Handler menolak issuer, audience, format subject, role dan waktu kedaluwarsa yang salah sebelum meneruskan bearer. Auth /user kemudian memvalidasi bearer. Handler mencocokkan subject, status anonim dan konfirmasi email. PostgREST memverifikasi JWT secara terpisah. Role bisnis berasal dari profil aktif. RPC invoker meneruskan operasi ke fungsi privat berpemilik NOLOGIN tanpa BYPASSRLS. Klien tidak memperoleh grant tabel umum. Schema privat tidak boleh diekspos.
- GET /me, GET /cases, POST /consents dan POST /consents/{id}/revoke mengikuti kontrak v0.4. Versi kebijakan per domain, pemilik, cakupan, penerima, periode dan aturan hasil historis diperiksa di database. Hanya kebijakan sintetis test-4a-v1 untuk Care dan LUMI yang dipasang oleh pengujian. Keputusan kebijakan privasi akun tetap terpisah.
- Audit keputusan RPC mencatat aksi, identitas bila tersedia, sumber, keputusan dan request_id. Penolakan dikembalikan sebagai hasil agar audit tidak hilang karena rollback. Audit ini tidak mencakup token tidak valid atau payload yang gugur sebelum mencapai RPC, kegagalan transport maupun rollback penuh. Tidak ada isi pasien di audit sintetis.
- Empat operasi ini membentuk pola modul. Tidak ada perhitungan klinis baru. Hasil pemeriksaan menunjukkan nol instrumen dan aturan aktif. Tidak ada perubahan kunci klinis.

## Bukti awal sebelum deployment Edge

Tidak ada penerapan ulang 001–005 pada calma-test. CLI 3.8.0 menggunakan direktori kerja terisolasi, URL operator khusus test dan skip Vault. Sebelum setiap penerapan, skema dan riwayat diperiksa dan perubahan diuji dalam transaksi yang dibatalkan. CLI keluar 0 untuk 006 dan 007. Riwayat akhir cocok dengan ketujuh timestamp dari 20261227000100 sampai 20261227000700. Kedua role internal terdeteksi tanpa login dan tanpa BYPASSRLS.

**Kegagalan awal.** Setelah 006, keenam login Auth berhasil tetapi /me pertama menghasilkan 403. Inspeksi menemukan enam profil, enam akun yang sudah diblokir dan SQLSTATE 42501 pada schema auth. Grant di lingkungan lokal tidak merepresentasikan izin schema terkelola. Migrasi 007 menggunakan klaim transaksi terverifikasi tanpa membuka tabel Auth. Uji transaksi /me menghasilkan 200 sebelum penerapan. Regresi lokal kini mencabut akses schema auth dari executor. Percobaan awal tidak dijumlahkan dengan hasil akhir.

| Pemeriksaan | Eksekusi akhir | Hasil |
| --- | --- | --- |
| Database sementara | `node tests/phase4a/database.cjs` dengan PGlite pada NODE_PATH | 37 lulus, 0 gagal. Mencakup konfirmasi, role, provisioning, izin lintas pengguna, consent dan audit. |
| Adaptor dan handler | `node --test --test-reporter=spec tests/phase4a/edge.test.mjs` | 12 lulus, 0 gagal. Transport dan SDK dimock untuk kasus negatif serta kontrak. |
| Integrasi operator | [cloud.ps1](../../tests/phase4a/cloud.ps1) menggunakan Node dan psql 18.7 | 72 pemeriksaan lulus, 0 gagal pada eksekusi akhir. Angka ini termasuk status HTTP dan assertion, bukan 72 alur terpisah. |
| Pemeriksaan perubahan | `git diff --check` | Tidak ada galat yang dilaporkan pada perubahan terlacak. |

### Cakupan cloud

- Enam login sintetis per eksekusi, mencakup dua mahasiswa, dua psikolog dan dua admin. Metadata admin palsu tidak menaikkan mahasiswa. Penolakan JWT yang rusak, RPC anonim, manipulasi role dan akses tabel profiles secara langsung diuji. GET /me memetakan setiap role sesuai database. Admin dan psikolog tanpa verifikasi ditolak pada daftar kasus.
- Pengguna lain tidak dapat memberikan atau mencabut izin mahasiswa. Kebijakan usang ditolak. Akses psikolog muncul sesudah pemberian izin dan hilang setelah pencabutan. Pencabutan berulang berhasil secara idempoten. Pengujian juga mencakup izin LUMI dan keputusan audit allowed serta denied.
- Sesi PostgreSQL independen menahan perubahan consent yang sebelumnya sudah dikomit. Saat terkunci, pembacaan dan pencabutan serentak mengembalikan 503. Sesudah commit, pembacaan tidak lagi menampilkan kasus dan retry pencabutan berhasil. Penutupan kasus yang dikunci juga menghasilkan 503 pada baca dan grant. Setelah commit, akses ditolak. Kasus dibuka dengan periode keanggotaan baru. Periode lama ditolak dan izin baru diperlukan. Pengujian memeriksa hasil retry, bukan menghitung setiap percobaan internal.
- Regresi awal memakai handler Node lokal dan layanan Auth serta Data API asli. Hasil hosted dilaporkan terpisah di bawah.
- Dua eksekusi awal membuat total 12 akun sintetis. Enam akun pertama terverifikasi diblokir. Enam terakhir menerima respons sukses untuk pemblokiran pada akhir tes. Password acak tidak disimpan. Kasus terakhir ditutup. Profil, histori dan audit sintetis tetap tersimpan. Kunci operator hanya dipakai untuk provisioning dan pemblokiran. Nilai input sementara dihapus dari lingkungan proses. Jangan memakai project ini untuk data nyata.

## Deployment dan pengujian Edge hosted

[Alat deployment](../../tests/phase4a/deploy.mjs) memanggil [Management API resmi](https://supabase.com/docs/reference/api/v1-deploy-a-function) untuk slug calma. Unggahan hanya memuat handler dan entry point dengan penanda lingkungan. API mengembalikan HTTP 201, versi 1 untuk test. PAT sementara khusus Edge Functions dimasukkan secara lokal dan dibersihkan dari lingkungan proses. Pencabutan token di Dashboard tetap tanggung jawab operator.

- [Handler](../../supabase/functions/calma/handler.mjs), [entry point](../../supabase/functions/calma/index.ts), [adaptor](../../api/auth.mjs) dan manifest [test](../../api/calma-test.json) serta [dev](../../api/calma-dev.json) memeriksa URL, ref dan lingkungan yang cocok. Paket dev memakai kode yang sama dengan penanda target berbeda. Kunci publik dipilih dari lingkungan proyek. Tidak ada kunci operator di paket. Konfigurasi gateway mengandalkan verifikasi bearer oleh Auth dan PostgREST. Jangan menonaktifkan pemeriksaan handler.
- [Tes lokal](../../tests/phase4a/edge.test.mjs) menghasilkan 14 lulus dan 0 gagal setelah empat ekspektasi lama disesuaikan dengan penolakan sebelum jaringan. Pengujian dua arah memastikan issuer proyek lain tidak diteruskan ke Auth. Hasil ini menggantikan hitungan 12 tes handler awal.
- Mode `--hosted` pada [cloud.ps1](../../tests/phase4a/cloud.ps1) menjalankan [cloud.mjs](../../tests/phase4a/cloud.mjs) melalui HTTPS ke /functions/v1/calma/v1. 46 pemeriksaan lulus, 0 gagal. Angka ini mencakup status dan assertion. Tidak dijumlahkan dengan suite sebelumnya.

| Endpoint hosted | Bukti aktual |
| --- | --- |
| GET /me | 200 untuk mahasiswa, psikolog dan admin dengan ID serta role server yang benar. JWT rusak dan bearer tidak valid mendapat 401. |
| GET /cases | 403 untuk admin dan psikolog belum terverifikasi. Pemilik menerima penerima consent yang benar. Pengguna lain tidak melihat kasus. Psikolog hanya melihat kasus selama izin aktif. |
| POST /consents | 403 untuk mahasiswa lain. Pemilik berhasil memberikan izin dengan 200. |
| POST /consents/{id}/revoke | ID asing ditolak 404, admin 403 dan pemilik 200. Akses psikolog hilang pada permintaan berikutnya. |

Alur signup sintetis menggunakan Auth Admin generate_link bertipe signup dan verifikasi token email melalui /verify (200). Profil tidak ada sebelum konfirmasi. Setelah konfirmasi, metadata admin palsu tetap menghasilkan mahasiswa. Login password dan refresh berhasil. Logout lokal menghasilkan 204, penggunaan ulang refresh token ditolak 400. Pengujian ini tidak membuktikan pengiriman SMTP, pembukaan tautan melalui aplikasi, atau undangan staf lewat kotak masuk. Pengecekan request_id cocok dengan audit allowed dan denied untuk keputusan RPC.

Pemeriksaan lanjutan tanpa bearer kembali menghasilkan 401 dari handler. [Kueri grant](../../tests/phase4a/grants.sql) menghitung tiga role API dan dua role internal tanpa LOGIN, SUPERUSER atau BYPASSRLS. Tidak ada keanggotaan silang, grant tabel/kolom tak diharapkan atau selisih EXECUTE pada fungsi yang diperiksa. Seluruh 37 tabel public memakai RLS. Jumlah instrumen dan aturan aktif tetap nol. Lima akun tambahan dan dua belas akun awal terkonfirmasi diblokir (17/17). Riwayat sintetis dan audit tetap berada di test.

## Penerapan yang disetujui pada calma-dev

Pengguna menyetujui penerapan bersyarat pada **Fantastice Five / calma-dev**, ref `oxyatnulauoqmrflinjk`. Operator memakai kredensial dev terpisah, CA dev, TLS verify-full dan Session Pooler Ireland port 5432 dengan pengguna bersufiks ref dev. PAT sementara dev terbatas pada Edge Functions. PAT lama MCP tidak diubah. Nilai sementara dibersihkan dari proses. Token sementara di Dashboard dapat dicabut oleh operator.

1. Pemeriksaan baca-saja sebelum dan tepat menjelang db push mengonfirmasi prasyarat PostgreSQL, Auth UUID, tiga role platform, nol pengguna Auth, nol objek dan bucket Storage, nol relasi dan fungsi public, serta belum ada tabel riwayat, role internal, trigger pengguna noninternal atau schema Calma. Management API mengonfirmasi daftar Edge Functions kosong.
2. pg_dump membuat arsip skema public awal di direktori kerja sementara di luar Git. pg_restore --list dapat membacanya. Tidak ada pemulihan penuh atau backup data pengguna. Arsip sementara tidak boleh dianggap sebagai cadangan jangka panjang.
3. Tujuh berkas migrasi yang sama dengan revisi Git disalin ke direktori kerja terisolasi. Supabase CLI 3.8.0 menjalankan db push dengan URL dev eksplisit dan --skip-vault. Kode keluar 0. Riwayat dev persis 20261227000100, 20261227000200, 20261227000300, 20261227000400, 20261227000500, 20261227000600 dan 20261227000700. Tidak ada seed atau transfer data test.
4. Sesudah migrasi, RLS aktif pada 37 tabel public, 224 constraint tervalidasi, 57 trigger public aktif dan trigger konfirmasi mahasiswa aktif di Auth. Kueri grant mengembalikan 3 role API, 2 role internal terbatas, 0 keanggotaan silang, 0 pelanggaran akses tabel/kolom dan 0 penyimpangan fungsi. Instrumen dan aturan aktif masing-masing 0. Jumlah pengguna Auth, profil, audit, versi kebijakan, consent dan kasus masing-masing 0. RPC tanpa identitas sah mengembalikan status 401 dalam transaksi baca-saja.
5. Management API mengembalikan HTTP 201 untuk calma versi 1 dengan penanda dev. GET /me, GET /cases, POST /consents dan POST /consents/{id}/revoke semuanya menolak bearer tidak valid dengan HTTP 401, kode unauthorized, request_id dan cache-control no-store. Tidak dibuat akun untuk smoke test dev. Uji positif tiga role, pemberian izin dan login autentik hanya dijalankan di test.

## Pemulihan dan keputusan berikutnya

Di calma-test, ekspor pg_dump format custom khusus skema public, calma_private, calma_gateway dan supabase_migrations berhasil. pg_restore --list menemukan objek yang diharapkan. Arsip sementara dihapus setelah pemeriksaan. Ini tidak membuktikan restore penuh dan tidak menyediakan cadangan data. Role global, trigger pada schema Auth, isi tabel termasuk versi, konfigurasi Auth dan objek Storage membutuhkan inventaris terpisah. Uji rollback untuk kedua migrasi berhasil. Tidak ada reset atau restore ke project aktif.

Jika kelak ada kegagalan, hentikan penulisan, cocokkan katalog dan versi yang telah dikomit, lalu tinjau migrasi korektif. Jangan reset atau mengulang versi yang telah tercatat. Sebelum pemakaian data nyata, siapkan backup terenkripsi dan uji restore di target terisolasi. Jangan memulihkan arsip test ke dev.

Versi privasi akun, dasar pemrosesan dan masa retensi belum disetujui untuk data nyata. Consent Care dan LUMI terpisah dari persetujuan akun. Manifest dev tidak menetapkan versi sintetis. Bootstrap staf memerlukan persetujuan eksternal yang dapat ditelusuri, identitas terkonfirmasi dan pemberi grant terpisah. Tidak ada bootstrap otomatis. Undangan staf dan alur pemulihan lengkap perlu diverifikasi sebelum data nyata. Lihat [panduan operator](../../supabase/functions/README.md) dan [gate klinis](../DECISIONS_AND_GATES.md).
