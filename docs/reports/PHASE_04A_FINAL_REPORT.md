# Calma · Laporan akhir Foundation 4A

**Keputusan tim yang disarankan — terima fondasi database dan Auth untuk pengujian di calma-test. Tunda penerapan ke calma-dev.** Dua migrasi lanjutan telah diterapkan. Regresi akhir lulus pada 37 pemeriksaan PGlite, 12 tes Node dan 72 pemeriksaan integrasi cloud. Deployment Edge, alur email lengkap dan restore penuh belum dibuktikan.

Branch `feat/backend-security`, basis `aabb8ea`. Satu-satunya target cloud adalah **Fantastice Five / calma-test**, ref `cgsjvybwtfngxdjgzaij`. Koneksi operator melalui Session Pooler Ireland, port 5432 dan TLS verify-full. Tidak ada perubahan pada calma-dev, MCP, PAT atau identitas Git. Tidak ada Docker, perubahan WSL, commit, push, staging, pekerjaan Android, desktop atau Figma. Phase 4B belum dimulai.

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
| [Laporan ini](PHASE_04A_FINAL_REPORT.md) | Baru. Bukti dan batas penerimaan 4A. |

Cache CLI lokal `supabase/.temp/cli-latest` sudah ada sebelumnya. Biarkan di luar commit. Tidak ada berkas yang dihapus.

## Implementasi dan batas kepercayaan

- Registrasi mahasiswa memakai penanda khusus dan nama tampilan. Trigger membuat profil mahasiswa saat email terkonfirmasi. Metadata role diabaikan. Undangan staf tidak diubah otomatis menjadi mahasiswa. Role pada profil tetap tidak dapat diubah.
- Fungsi provisioning privat memerlukan identitas Auth terkonfirmasi, role awal yang diizinkan, nama dan UUID persetujuan. Akses hanya melalui operator SQL berwenang. Kecocokan UUID persetujuan terhadap keputusan tim tetap tanggung jawab operator. Verifikasi psikolog dan izin admin berdiri sendiri. Tidak ada hak validator otomatis.
- Handler memeriksa bearer melalui Auth /user sebelum mencocokkan issuer, audience, expiry, subject, status anonim dan konfirmasi email. PostgREST memverifikasi JWT secara terpisah. Role bisnis berasal dari profil aktif. RPC invoker meneruskan operasi ke fungsi privat berpemilik NOLOGIN tanpa BYPASSRLS. Klien tidak memperoleh grant tabel umum. Schema privat tidak boleh diekspos.
- GET /me, GET /cases, POST /consents dan POST /consents/{id}/revoke mengikuti kontrak v0.4. Versi kebijakan per domain, pemilik, cakupan, penerima, periode dan aturan hasil historis diperiksa di database. Hanya kebijakan sintetis test-4a-v1 untuk Care dan LUMI yang dipasang oleh pengujian. Keputusan kebijakan privasi akun tetap terpisah.
- Audit keputusan RPC mencatat aksi, identitas bila tersedia, sumber, keputusan dan request_id. Penolakan dikembalikan sebagai hasil agar audit tidak hilang karena rollback. Audit ini tidak mencakup token tidak valid atau payload yang gugur sebelum mencapai RPC, kegagalan transport maupun rollback penuh. Tidak ada isi pasien di audit sintetis.
- Empat operasi ini membentuk pola modul. Tidak ada perhitungan klinis baru. Hasil pemeriksaan menunjukkan nol instrumen dan aturan aktif. Tidak ada perubahan kunci klinis.

## Eksekusi dan bukti

Tidak ada penerapan ulang 001–005 di cloud. CLI 3.8.0 menggunakan direktori kerja terisolasi, URL operator khusus test dan skip Vault. Sebelum setiap penerapan, skema dan riwayat diperiksa dan perubahan diuji dalam transaksi yang dibatalkan. CLI keluar 0 untuk 006 dan 007. Riwayat akhir cocok dengan ketujuh timestamp dari 20261227000100 sampai 20261227000700. Kedua role internal terdeteksi tanpa login dan tanpa BYPASSRLS.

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
- Handler berjalan di Node lokal dengan HTTP nyata ke Supabase Auth dan Data API. Belum ada deployment Edge atau pengujian gateway Deno hosted. Akun dibuat melalui Admin Auth dengan email terkonfirmasi tanpa mengirim email. Sign-up publik hingga klik tautan, pengiriman email, undangan staf, refresh dan logout SDK nyata masih perlu diuji.
- Dua eksekusi membuat total 12 akun sintetis. Enam akun pertama terverifikasi diblokir. Enam terakhir menerima respons sukses untuk pemblokiran pada akhir tes. Password acak tidak disimpan. Kasus terakhir ditutup. Profil, histori dan audit sintetis tetap tersimpan. Kunci operator hanya dipakai untuk provisioning dan pemblokiran. Nilai input sementara dihapus dari lingkungan proses. Jangan memakai project ini untuk data nyata.

## Pemulihan dan keputusan berikutnya

Ekspor pg_dump format custom khusus skema public, calma_private, calma_gateway dan supabase_migrations berhasil. pg_restore --list menemukan objek yang diharapkan. Arsip sementara dihapus setelah pemeriksaan. Ini tidak membuktikan restore penuh dan tidak menyediakan cadangan data. Role global, trigger pada schema Auth, isi tabel termasuk versi, konfigurasi Auth dan objek Storage membutuhkan inventaris terpisah. Uji rollback untuk kedua migrasi berhasil. Tidak ada reset atau restore ke project aktif.

Sebelum penerapan ke project utama, tim perlu meninjau SQL dan batas grant, menyetujui versi kebijakan, bootstrap staf dan retensi, menguji restore terisolasi dengan cadangan terenkripsi, serta memverifikasi deployment Edge dan alur email di test. Runtime Edge membutuhkan publishable key test dan pemeriksaan Auth dalam handler. Jangan mengaktifkan gateway tanpa handler tersebut. Konfigurasi yang disiapkan sengaja terkunci pada test. Tidak ada otorisasi penerapan ke calma-dev dalam pekerjaan ini.
