# Calma · Foundation 4A.2 · Koneksi cloud tanpa Docker

**Pratinjau SQL pada calma-test berhasil. Dry run resmi CLI masih tertahan.** Kelima versi 001–005 tertunda. Migrasi belum diterapkan.

Branch `feat/backend-security`, revisi `5d7a7b7`. Berkas persiapan dan cache CLI lokal dipertahankan tanpa staging. Konfigurasi MCP dan PAT baca-saja milik calma-dev tidak diubah. Tidak ada migrasi online, perubahan database, instalasi server, perubahan WSL atau pengulangan 273 pemeriksaan.

## Hasil aktual pada calma-test

Operator mengonfirmasi identitas di Dashboard. Validator lokal mencocokkan ref `cgsjvybwtfngxdjgzaij`, origin, host `aws-1-eu-west-1.pooler.supabase.com`, port 5432 dan pengguna pooler bersufiks ref test. Login interaktif berhasil dengan psql pada database postgres. TLS memverifikasi hostname pooler dan rantai sertifikat. Identitas project juga bergantung pada ref pengguna pooler dan konfirmasi Dashboard.

| Pemeriksaan | Hasil |
| --- | --- |
| CA di Downloads | `calma-test-ca.crt`, Supabase Root 2021 CA, berlaku hingga 26 April 2031 |
| TLS dan sesi | `verify-full` berhasil, GSS encryption dinonaktifkan untuk koneksi ini, `transaction_read_only=on` |
| Katalog PostgreSQL | Versi 17.12 (170012), 0 tabel biasa atau terpartisi di public, schema calma_private tidak ditemukan |
| Supabase Auth | auth.users tersedia dengan kolom id UUID. Role anon, authenticated dan service_role ditemukan |
| Riwayat | `to_regclass` tidak menemukan supabase_migrations.schema_migrations. Tidak ada tabel riwayat untuk dihitung. Tidak dilakukan inisialisasi |
| RLS dan ACL aplikasi | Belum dapat dinilai di cloud karena tabel Calma belum ada |

Skrip katalog selesai tanpa galat. Ringkasan hanya memuat metadata. Jumlah pengguna Auth dan isi Storage tidak diperiksa. Tidak ada kesimpulan bahwa seluruh project kosong.

## Klien Windows

Arsip x64 [EDB](https://www.enterprisedb.com/download-postgresql-binaries) dari [distribusi Windows PostgreSQL](https://www.postgresql.org/download/windows/) diperiksa terhadap [SHA-256 penerbit](https://get.enterprisedb.com/postgresql/postgresql-18.7-4-windows-x64-binaries.zip.sha256). Hanya tiga klien dan DLL pendukung yang diekstrak ke `%LOCALAPPDATA%\CalmaTools\pg18.7`. Hasil aktual opsi `--version` untuk psql, pg_dump dan pg_restore masing-masing **18.7**. PATH sistem tidak diubah. Versi mayor pg_dump 18 lebih baru daripada server 17. Restore belum diuji.

## Koneksi operator melalui Session pooler IPv4

1. Di [Dashboard uji](https://supabase.com/dashboard/project/cgsjvybwtfngxdjgzaij), cocokkan Fantastice Five, calma-test dan ref `cgsjvybwtfngxdjgzaij`. Tolak semua target lain, termasuk dev `oxyatnulauoqmrflinjk`.
2. Buka Database → Settings → SSL Configuration, unduh Server root certificate ke `%USERPROFILE%\Downloads\calma-test-ca.crt`. Jangan mengubah SSL enforcement.
3. Buka Connect → Session pooler → View parameters. Cocokkan hostname Ireland persis, port 5432, database postgres, dan pengguna postgres.cgsjvybwtfngxdjgzaij. Gunakan akun operator bawaan hanya jika berwenang. Akun ini memiliki hak luas meskipun transaksi inspeksi dibatasi baca-saja.
4. Ikuti [panduan TLS Supabase](https://supabase.com/docs/guides/database/psql). Gunakan PowerShell lokal baru dari root repositori tanpa perekaman. Contoh di bawah memakai [validator target](../../tests/phase4a2/cloud/target.ps1) dan [katalog baca-saja](../../tests/phase4a2/cloud/catalog.sql). Ketik kata sandi database hanya di prompt psql tanpa echo. Jangan menaruhnya di URI, chat, perintah, variabel atau log. Jangan mengirim keluaran mentah.

```powershell
$ErrorActionPreference='Stop'
Set-Location 'D:\Calma'
if ((git branch --show-current) -cne 'feat/backend-security') {throw 'Branch salah'}
$ca=Join-Path $env:USERPROFILE 'Downloads\calma-test-ca.crt'
if(!(Test-Path -LiteralPath $ca -PathType Leaf)){throw 'CA belum ditemukan'}
Write-Host 'Fantastice Five / calma-test | Session pooler 5432 | database postgres'
$ref=Read-Host 'Masukkan hanya ref dari Dashboard'
if($ref -cne 'cgsjvybwtfngxdjgzaij'){throw 'Target ditolak'}
$pool='aws-1-eu-west-1.pooler.supabase.com'
$plan=& .\tests\phase4a2\cloud\target.ps1 -ProjectRef $ref -ProjectUrl "https://$ref.supabase.co" -SessionHost $pool
if(!$pool -or $plan.Ref -cne $ref -or $plan.PsqlArgs[5] -cne $pool){throw 'Host ditolak'}
Get-ChildItem Env: | Where-Object Name -Match '^(PG|SUPABASE_|CALMA_TEST_)' | ForEach-Object {Remove-Item -LiteralPath ("Env:"+$_.Name)}
$env:PGSSLMODE='verify-full'
$env:PGSSLROOTCERT=$ca
$env:PGGSSENCMODE='disable'
$env:PGCONNECT_TIMEOUT='15'
$env:PSQL_HISTORY='NUL'
$argList=$plan.PsqlArgs
$client=Join-Path $env:LOCALAPPDATA 'CalmaTools\pg18.7\psql.exe'
Write-Host "Verifikasi di Connect: $pool port 5432 user postgres.$ref"
if((Read-Host 'Ketik COCOK hanya bila sesuai') -cne 'COCOK'){throw 'Batal'}
& $client @argList -P pager=off -c 'set default_transaction_read_only=on' -c '\conninfo' -c 'show transaction_read_only' -f $plan.Catalog
if($LASTEXITCODE){throw 'Inspeksi gagal. Jangan turunkan keamanan TLS.'}
```

Jika koneksi gagal, jangan menurunkan validasi TLS. Setelah selesai, tutup shell khusus ini. Nilai transaction_read_only harus on. Periksa versi PostgreSQL ≥15, Auth UUID, tiga role platform, tabel public, skema privat dan riwayat. Riwayat tidak terlihat atau izin ditolak perlu dikonfirmasi, bukan dianggap nol.

## Urutan, transaksi dan kriteria penerapan

Pemeriksaan statis atas lima berkas berikut tidak menemukan COMMIT atau ROLLBACK tingkat atas, transaksi eksplisit yang bersaing, VACUUM maupun indeks CONCURRENTLY. Migrasi 004 dan 005 memakai LOCK TABLE sehingga perlu jendela tanpa penulisan aplikasi.

1. [20261227000100_calma_schema.sql](../../supabase/migrations/20261227000100_calma_schema.sql)
2. [20261227000200_calma_authorization.sql](../../supabase/migrations/20261227000200_calma_authorization.sql)
3. [20261227000300_calma_integrity.sql](../../supabase/migrations/20261227000300_calma_integrity.sql)
4. [20261227000400_calma_membership_consent.sql](../../supabase/migrations/20261227000400_calma_membership_consent.sql)
5. [20261227000500_calma_period_security.sql](../../supabase/migrations/20261227000500_calma_period_security.sql)

**Kelayakan statis bersyarat.** Sebelum penerapan, pastikan runner yang dipilih menjalankan DDL dan pencatatan versi dalam transaksi yang sama per berkas. Untuk validasi runner pada lingkungan yang disetujui, kegagalan terkontrol harus membatalkan objek dan versi berkas tersebut tanpa membatalkan versi sebelumnya. [psql](https://www.postgresql.org/docs/18/app-psql.html) mendukung transaksi tunggal dengan ON_ERROR_STOP, tetapi tidak mengelola riwayat Supabase secara otomatis. Jangan menjalankan berkas lepas atau menyunting riwayat secara manual. [Dry run CLI](https://supabase.com/docs/reference/cli/supabase-db-push) hanya memeriksa rencana. Periksa target eksplisit, lima versi berurutan dan skip Vault sesuai panduan. Jangan menggunakan PAT dev.

## Pemulihan Free Plan

Jika katalog, Auth, Storage dan riwayat mengonfirmasi belum ada data aplikasi, simpan inventaris awal, konfigurasi tanpa rahasia serta revisi SQL di lokasi aman. Jangan menganggap tabel public kosong membuktikan Auth dan Storage kosong. Bila ditemukan data, hentikan dan siapkan ekspor logis terenkripsi di luar Git, salinan objek Storage terpisah dan uji restore terisolasi sebelum menulis. Jangan bergantung pada [PITR](https://supabase.com/docs/guides/platform/backups).

Jika penerapan kelak gagal, hentikan urutan, batalkan transaksi aktif dan cocokkan objek serta versi dari sesi baru. Pertahankan versi berhasil dan ajukan migrasi korektif melalui review. Jangan reset project. Setelah penerapan, cocokkan lima versi, 37 tabel dengan RLS, ACL, constraint serta trigger dengan [acuan lokal](PHASE_04A_02_CLOUD_PREPARATION_REPORT.md).

## Pratinjau remote dan batas otorisasi CLI

Supabase CLI 3.8.0 tersedia. Pemeriksaan prasyarat untuk URL operator dengan TLS verify-full, opsi default_transaction_read_only=on dan target_session_attrs=read-only berhenti dengan pesan “session is not read-only”. Koneksi awal ditolak sebelum db push dipanggil. Perilaku ini sesuai [laporan Supavisor #1272](https://github.com/supabase/supavisor/issues/1272). Tidak ada login CLI dengan PAT baru atau perubahan konfigurasi global.

Pada koneksi psql terpisah ke Session pooler yang sama, operator menggunakan prompt lokal dan TLS verify-full. SET SESSION default_transaction_read_only = on diikuti BEGIN READ ONLY. Kedua nilai default_transaction_read_only dan transaction_read_only diperiksa sebelum membaca katalog. Hasil aktual berikut diperoleh dalam satu transaksi yang diakhiri dengan ROLLBACK.

- Guard sesi dan transaksi aktif. Tidak ditemukan schema calma_private atau tabel public biasa dan terpartisi.
- Tabel riwayat tidak ditemukan sebelum maupun sesudah pratinjau. Tidak ada inisialisasi riwayat.
- Karena target memenuhi kondisi awal tersebut, kueri mengurutkan lima nama berkas lokal yang telah dicocokkan dengan manifest. Kelimanya tertunda sesuai daftar di atas. Isi migrasi tidak dieksekusi atau diuji pada server.

## Checkpoint

SET SESSION hanya berlaku pada koneksi psql tersebut. CLI membuka koneksi independen. Jangan menghilangkan pemeriksaan read-only untuk meloloskan proses. Rute IPv6 default tidak terdeteksi pada laptop saat pemeriksaan. Opsi berikutnya adalah menjalankan CLI dari jaringan IPv6 yang dapat mengakses host direct khusus test dengan operator yang sama, TLS verify-full, opsi baca-saja dan validasi sesi. Tidak perlu PAT tambahan untuk URL operator. Alternatifnya gunakan koneksi operator test yang sudah dibatasi baca-saja saat login bila tersedia. Jangan membuat role atau mengubah hak akses tanpa persetujuan.

Dry run resmi, bukti atomisitas runner, penerapan serta pengujian keamanan masih tertunda. Persetujuan penerapan belum diberikan. Phase 4A.3 belum dimulai.
