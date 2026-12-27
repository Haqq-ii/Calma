# Calma · Foundation 4A.2 · Migrasi dan pengujian Supabase Cloud

**Penerapan 001–005 berhasil pada calma-test** (`cgsjvybwtfngxdjgzaij`, Fantastice Five). Branch `feat/backend-security`, basis `5d7a7b7`, dengan koreksi lokal pada 004 dan 005. Hasil ini menggantikan status pramigrasi dalam [laporan koneksi](PHASE_04A_02_CLOUD_CONNECTION_REPORT.md). Tidak ada penerapan pada calma-dev.

## Target dan pelaksanaan

Validator memeriksa ref, origin dan nama berkas. Operator memakai Session Pooler IPv4 Ireland port 5432 dengan pengguna bersufiks ref test dan TLS verify-full. Kata sandi dimasukkan melalui prompt lokal, dipakai sementara dalam lingkungan proses dan tidak dicantumkan di argumen URL. Tidak ada PAT baru, perubahan MCP, Docker, WSL, staging, commit atau push.

Pemeriksaan awal baca-saja menemukan Auth dengan ID UUID dan tiga role platform. Tidak ada pengguna Auth, objek atau bucket Storage, relasi atau fungsi public, schema calma_private maupun tabel riwayat. Karena target kosong, dasar pemulihan adalah inventaris awal dan lima berkas versi yang ditinjau. Tidak dibuat salinan data pengguna.

Runner [Supabase CLI 3.8.0](https://github.com/supabase/cli/blob/edb86b937cc7130d711efe9f4e3015289c31dc5b/apps/cli/src/command-internal/migration-apply.ts) menjalankan `db push` dengan URL operator khusus test, direktori kerja terisolasi dan `--skip-vault`. Tidak ada seed atau penambahan role. Runner menyertakan pencatatan versi pada batch terakhir. Atomisitas berlaku per berkas. Pratinjau SQL sebelumnya tidak membuktikan keberhasilan eksekusi.

1. Percobaan pertama keluar dengan kode 1. Versi 001–003 tercatat. PostgreSQL menolak LOCK TABLE tingkat atas pada 004 dengan SQLSTATE 25P01. Batch implisit tidak memenuhi syarat blok transaksi untuk perintah tersebut. Saat itu ada 217 constraint, 46 trigger dan belum ada kolom membership_id.
2. Koreksi membungkus seluruh isi [004](../../supabase/migrations/20261227000400_calma_membership_consent.sql) dan [005](../../supabase/migrations/20261227000500_calma_period_security.sql) dalam satu pernyataan DO per berkas. LOCK TABLE ACCESS EXCLUSIVE dan semua guard tetap di dalam blok. Tidak ada COMMIT manual yang memisahkan DDL dari batch riwayat. Versi 001–003 tetap utuh.
3. Setelah timeout terminal, pemeriksaan ulang memastikan hanya 001–003 yang tercatat. Uji dalam transaksi PostgreSQL menghasilkan 224 constraint tervalidasi. ROLLBACK mengembalikan baseline 003 tanpa membership_id. CLI kemudian melanjutkan 004–005 dengan kode keluar 0. Tidak ada reset, penghapusan tabel atau penyuntingan riwayat manual.

## Katalog setelah penerapan

| Pemeriksaan aktual | Hasil |
| --- | --- |
| Versi berurutan | 20261227000100, 20261227000200, 20261227000300, 20261227000400, 20261227000500 |
| Tabel public | 37 dari 37 nama sesuai, seluruhnya dengan RLS aktif dan 0 policy klien |
| ACL efektif | 0 temuan relasi atau kolom dan 0 temuan fungsi privat untuk anon, authenticated dan service_role |
| Integritas | 224/224 constraint PK, FK, UNIQUE dan CHECK tervalidasi, 57/57 trigger noninternal aktif |
| Skema privat dan periode | 35 fungsi privat dan 4 kolom membership_id |
| Penguncian klinis | Dua constraint penguncian tervalidasi, 0 instrumen aktif dan 0 aturan aktif |

## Pengujian keamanan pada PostgreSQL cloud

Eksekusi akhir psql dengan ON_ERROR_STOP keluar 0. **15 kelompok lulus, 0 gagal pada eksekusi akhir**. Nama di bawah adalah penanda hasil, bukan jumlah assertion individual. Pengujian memakai enam identitas sintetis dalam transaksi yang dibatalkan. Uji helper dilakukan oleh operator dengan ID aktor eksplisit. Uji ACL menggunakan SET LOCAL ROLE.

| Penanda lulus | Perilaku yang diperiksa |
| --- | --- |
| owner, missing, grant | Mahasiswa hanya dapat mengakses miliknya. Psikolog tanpa consent ditolak. Consent yang sesuai memberi akses hanya kepada penerima. |
| admin, scope | Admin operasional tidak memiliki akses kasus atau wewenang validasi klinis. Scope dan versi kebijakan yang salah ditolak. |
| immutable_cross | Kenaikan role mahasiswa dan pencabutan oleh mahasiswa lain ditolak. |
| revoke, revoked | Pemilik berhasil mencabut consent dan akses psikolog berakhir. |
| reassigned, newgrant | Psikolog pengganti tidak mendapat akses otomatis. Setelah izin baru diberikan hanya penerima baru yang mendapat akses. |
| closed, reopened | Kasus ditutup tanpa menyisakan periode aktif. Pembukaan kembali tidak memulihkan izin. |
| anon, authenticated, service_role | Setiap role SQL ditolak saat membaca profiles, mencoba UPDATE role tanpa baris sasaran dan memanggil fungsi privat professional. |

Koneksi akhir melaporkan nol akun sintetis tersisa setelah ROLLBACK. Percobaan antara sempat berhenti dengan kode 3 karena delimiter SQL pada skrip sementara. Blok diperbaiki sebelum pengujian akhir. Tidak ada perubahan lanjutan pada database aplikasi. Skrip operator bersifat sementara dan tidak disimpan sebagai suite regresi di repositori.

## Konkurensi, rollback dan pemulihan

Dua proses psql dengan PID backend berbeda membuka koneksi independen. Sesi A membuat kasus, keanggotaan dan persetujuan sintetis tanpa commit. Setelah kunci RowExclusiveLock terdeteksi pada consents, sesi B memeriksa hasil berikut.

- Keanggotaan belum terlihat (0 baris) dan case_access menolak akses.
- Upaya mencabut izin yang belum dikomit ditolak dengan insufficient_privilege.
- SHARE NOWAIT pada tabel consents menghasilkan lock_not_available sesuai harapan. Sesi B keluar dengan kode 0.

Jeda sinkronisasi A selama 14 detik melampaui statement_timeout 12 detik. Hasil A berhenti setelah tiga pemeriksaan awal. Kode keluar A tidak terekam. Sesi pemeriksa kemudian memperoleh SHARE NOWAIT dan menghitung nol akun uji tersisa. Pengujian ini membuktikan isolasi data yang belum dikomit dan konflik kunci tabel. Pengujian balapan pada baris consent yang **sudah** dikomit, penutupan kasus berbarengan dan retry setelah 55P03 masih diperlukan. Tidak ada bypass trigger untuk membersihkan histori.

## Batas verifikasi dan pemulihan lanjutan

- Pengujian ini tidak mencakup login Supabase Auth, JWT asli, HTTP Data API atau API bisnis. Tidak ada kredensial atau kunci API baru yang dibuat. Uji JWT memerlukan provisioning akun sintetis dan publishable key test melalui mekanisme lokal terpisah.
- Tidak dilakukan restore penuh atau penghapusan project. Rollback transaksi tidak membatalkan versi yang sudah dikomit. Jika ditemukan masalah setelah penerapan, hentikan penulisan, cocokkan katalog dan riwayat lalu review migrasi korektif. Sebelum menguji pemulihan penuh dengan data, buat ekspor terenkripsi di luar Git, tangani Storage terpisah dan gunakan tujuan restore terisolasi yang disetujui.
- Review perubahan lokal 004 dan 005 bersama tim sebelum penggunaan berikutnya. Jangan menerapkan apa pun ke calma-dev tanpa persetujuan terpisah.
