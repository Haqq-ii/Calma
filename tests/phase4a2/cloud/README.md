# Prosedur operator · Calma 4A.2 di Supabase Free

> Catatan historis untuk 001–005. Validator sekarang memeriksa tujuh berkas sampai 007. Jangan mengulang penerapan di bawah. Setelah 006, policy RLS khusus role internal dan RPC terbatas memang diharapkan. Gunakan [prosedur 4A](../../../supabase/functions/README.md) dan [laporan akhir](../../../docs/reports/PHASE_04A_FINAL_REPORT.md) untuk kondisi terbaru.

**Hanya untuk `calma-test`.** Persiapan ini tidak memberikan izin untuk terhubung, melakukan dry run, menulis data atau menjalankan migrasi. Jangan memakai contoh target dalam laporan lama. Project `calma-dev` dengan ref `oxyatnulauoqmrflinjk` dilarang pada setiap langkah.

## 1. Identitas dan akses

Operator memeriksa Dashboard organisasi **Fantastice Five**, nama **calma-test**, ref **cgsjvybwtfngxdjgzaij**, URL **https://cgsjvybwtfngxdjgzaij.supabase.co**, region Ireland, status Healthy dan panel Connect. Informasi ini berasal dari pengguna. Nama database `postgres`, status Healthy dan tampilan tabel kosong tidak membuktikan riwayat migrasi.

- **Inspeksi, uji dua sesi dan pemulihan.** Gunakan klien native PostgreSQL seperti `psql`, `pg_dump` dan `pg_restore` yang kompatibel. Utamakan role operator baca-saja untuk inventaris, dilengkapi akses katalog dan SELECT riwayat bila tersedia. Gunakan operator terpisah untuk tindakan yang memerlukan hak tulis. Akses native dengan autentikasi database tidak membutuhkan PAT. Gunakan prompt lokal tanpa echo. Jangan memasukkan rahasia ke URL, argumen, repository, tangkapan layar atau chat. Jangan gunakan identitas operator sebagai akun aplikasi.
- **CLI resmi.** Jalur CLI dengan ref eksplisit membutuhkan otorisasi operator proyek tersendiri. Gunakan sesi OS/CI terisolasi dengan akses operator yang sudah disetujui, atau PAT sementara khusus satu project bila diperlukan. Jangan pakai konfigurasi MCP, PAT lama, sesi CLI pribadi atau target tertaut implisit. Jika memakai PAT baru, mintalah persetujuan dahulu. Batasi ke ref uji, durasi minimum dan hak yang diminta operasi. Bantuan CLI 3.8.0 menyebut `projects_read`, `database_pooling_config_read`, hak baca cabang terkait dan, pada jalur tertentu tanpa autentikasi database terpisah, `database_write` bahkan untuk daftar migrasi. Bila belum diizinkan, gunakan jalur katalog native dan hentikan CLI. Jangan menaikkan izin untuk meloloskan pemeriksaan. Lihat [ketentuan PAT Supabase](https://supabase.com/docs/guides/platform/personal-access-tokens).
- **JWT aplikasi.** Siapkan URL, issuer, audience dan publishable key milik project uji saja. Gunakan login sintetis melalui Supabase Auth. Pisahkan lingkungan Auth dari operator SQL dan CLI. Jangan menggunakan kunci service role sebagai pengganti JWT aplikasi.

## 2. Validasi target sebelum setiap operasi

Gunakan PowerShell dari root checkout yang ditinjau. [target.ps1](target.ps1) hanya menghasilkan argumen secara lokal. Skrip menolak ref atau origin lain, URL dengan path tambahan, pooler di luar pola Ireland, serta nama atau jumlah migrasi yang tidak sesuai. Skrip tidak memeriksa isi file atau identitas server jarak jauh. Cocokkan file dengan commit yang telah direview.

```powershell
function Get-CalmaTestPlan {
    $ErrorActionPreference = 'Stop'
    $params = @{
        ProjectRef = 'cgsjvybwtfngxdjgzaij'
        ProjectUrl = 'https://cgsjvybwtfngxdjgzaij.supabase.co'
    }
    if ($env:CALMA_TEST_DB_ROLE) { $params.DatabaseRole = $env:CALMA_TEST_DB_ROLE }
    if ($env:CALMA_TEST_SESSION_HOST) { $params.SessionHost = $env:CALMA_TEST_SESSION_HOST }
    & .\tests\phase4a2\cloud\target.ps1 @params
}
```

Sebelum akses native, atur nama role uji yang disetujui pada `CALMA_TEST_DB_ROLE` dan lokasi CA dari Dashboard pada `CALMA_TEST_CA` di shell terpisah. Host direct dibentuk dari ref. Untuk IPv4, isi `CALMA_TEST_SESSION_HOST` hanya dengan nama host Session pooler yang terlihat di Connect. Port selalu 5432 dan nama pengguna pooler diikat pada ref. Jangan memakai mode transaksi port 6543 untuk tes dua sesi. Ikuti [koneksi PostgreSQL Supabase](https://supabase.com/docs/guides/database/connecting-to-postgres) dan [verifikasi sertifikat TLS](https://supabase.com/docs/guides/platform/ssl-enforcement).

```powershell
function Invoke-CalmaTestDatabase {
    param([ValidateSet('Catalog','Session')][string]$Action = 'Catalog')
    $ErrorActionPreference = 'Stop'
    if (-not $env:CALMA_TEST_DB_ROLE -or -not $env:CALMA_TEST_CA) { throw 'Role atau CA belum ditetapkan' }
    if (-not (Test-Path -LiteralPath $env:CALMA_TEST_CA -PathType Leaf)) { throw 'CA tidak ditemukan' }
    if (Get-ChildItem Env: | Where-Object Name -Match '^PG(HOST|HOSTADDR|PORT|USER|DATABASE|SERVICE|SERVICEFILE|OPTIONS|PASSWORD|PASSFILE)$') {
        throw 'Gunakan shell operator bersih tanpa pengaturan libpq yang diwariskan'
    }
    $plan = Get-CalmaTestPlan
    $env:PGSSLMODE = 'verify-full'
    $env:PGSSLROOTCERT = $env:CALMA_TEST_CA
    $env:PSQL_HISTORY = 'NUL'
    $dbArgs = $plan.PsqlArgs
    if ($Action -eq 'Catalog') { $dbArgs += @('-f',$plan.Catalog) }
    & psql @dbArgs
    if ($LASTEXITCODE -ne 0) { throw 'Hentikan pemeriksaan database' }
}
```

Setelah persetujuan koneksi baca-saja, gunakan `Invoke-CalmaTestDatabase Catalog`. [catalog.sql](catalog.sql) menjalankan transaksi baca-saja. Petunjuk URL server bersifat opsional. Bila ada dan berbeda, skrip berhenti. Validasi ref, host dan TLS sebelum koneksi tetap wajib. Hentikan bila akses metadata ditolak atau ada objek yang tidak diketahui.

## 3. Riwayat, simulasi dan penerapan

Sebelum melanjutkan, pastikan PostgreSQL ≥15, UUID pada Auth, role platform dan kondisi awal sesuai. Verifikasi tabel, schema privat serta versi. Tidak adanya tabel riwayat perlu dikonfirmasi operator. Jangan memperlakukan galat izin sebagai riwayat kosong. Simpan inventaris awal dan selesaikan persiapan pemulihan di bagian 5.

Untuk CLI gunakan checkout khusus tanpa konfigurasi dev atau berkas rahasia, dan proses tanpa PAT dev. Gunakan login operator CLI khusus test yang sudah disetujui di akun OS terisolasi. Jika tim memilih PAT khusus test, injeksikan melalui secret manager sebagai `CALMA_TEST_CLI_PAT` pada shell operator itu saja. Skrip di bawah menolak PAT warisan dan hanya meneruskan PAT uji selama proses CLI berlangsung. Verifikasi pembatasan project di Dashboard, karena nilai PAT tidak mengungkapkan lingkup izinnya. Tetapkan `CALMA_TEST_CLI_PATH` ke executable CLI resmi yang telah diverifikasi, misalnya file supabase.cmd sementara. Periksa versi dan bantuan lagi jika versi berubah. Jangan melakukan link ulang MCP. Fungsi berikut mendefinisikan langkah yang **harus disetujui secara terpisah**. Tidak ada panggilan otomatis.

```powershell
function Invoke-CalmaTestMigrationStep {
    param([Parameter(Mandatory)][ValidateSet('History','Preview','Apply')][string]$Action)
    $ErrorActionPreference = 'Stop'
    if ($env:SUPABASE_YES -or $env:SUPABASE_DB_PASSWORD -or $env:SUPABASE_ACCESS_TOKEN) {
        throw 'Gunakan sesi operator test terpisah tanpa rahasia atau konfirmasi otomatis yang diwariskan'
    }
    $plan = Get-CalmaTestPlan
    $cliArgs = switch ($Action) {
        'History' { $plan.HistoryArgs }
        'Preview' { $plan.PreviewArgs }
        'Apply' {
            if ((Read-Host 'Setelah persetujuan tertulis, ketik ref test') -cne $plan.Ref) { throw 'Batal' }
            $plan.MigrationArgs
        }
    }
    if (-not $env:CALMA_TEST_CLI_PATH) { throw 'Tetapkan lokasi CLI yang sudah diverifikasi' }
    $cli = (Resolve-Path -LiteralPath $env:CALMA_TEST_CLI_PATH).Path
    try {
        if ($env:CALMA_TEST_CLI_PAT) { $env:SUPABASE_ACCESS_TOKEN = $env:CALMA_TEST_CLI_PAT }
        & $cli @cliArgs
        if ($LASTEXITCODE -ne 0) { throw 'Hentikan proses dan periksa riwayat' }
    } finally {
        $env:SUPABASE_ACCESS_TOKEN = $null
    }
}
```

1. Pada sesi operator test yang sudah diautentikasi, jalankan `Invoke-CalmaTestMigrationStep History` lalu `Invoke-CalmaTestMigrationStep Preview` setelah persetujuan untuk verifikasi. Keduanya memakai `--remote=<ref test>` eksplisit. Preview memakai `db push --dry-run --skip-vault`. Periksa target dan daftar file. Dry run tidak membuktikan SQL dapat dieksekusi.
2. Pada target baru, harapkan lima versi dalam urutan berikut. Bila sebagian sudah ada, hentikan untuk rekonsiliasi. Jangan mengandalkan kesamaan timestamp saja.
   - `20261227000100_calma_schema.sql`
   - `20261227000200_calma_authorization.sql`
   - `20261227000300_calma_integrity.sql`
   - `20261227000400_calma_membership_consent.sql`
   - `20261227000500_calma_period_security.sql`
3. **Hanya setelah persetujuan penerapan khusus project uji**, operator dapat menjalankan `Invoke-CalmaTestMigrationStep Apply` secara interaktif. Periksa ulang target sebelum menerima prompt CLI. Gunakan CLI yang mendukung transaksi per file termasuk DDL dan pencatatan versi. Pastikan kompatibilitas runner terlebih dahulu. Migrasi 004 dan 005 membutuhkan transaksi dan kunci eksklusif. Jangan memakai autocommit per statement, konfirmasi otomatis, seed, role tambahan atau penulisan Vault.
4. Ulangi History dan Catalog. [CLI](https://supabase.com/docs/reference/cli/supabase-db-push) mencatat versi di [supabase_migrations.schema_migrations](https://supabase.com/docs/guides/deployment/database-migrations). Cocokkan kelima timestamp dan katalog aktual. Jangan mengisi atau memperbaiki riwayat secara manual.

## 4. Verifikasi setelah migrasi dan pengujian sintetis

Gunakan plan baru tiap langkah. Untuk HTTP, panggil `Get-CalmaTestPlan` sebelum setiap permintaan dan bangun URL dari `Origin` dan path relatif tetap. Tolak URL absolut dari input, pengalihan lintas host atau issuer yang berbeda. Jangan mengirim JWT uji ke project lain. Gunakan hanya project uji, data sintetis dan persetujuan pengujian yang sesuai. Jangan mengeksekusi skrip `fixture.sql` atau `history.sql` dari PGlite di cloud.

| Area | Prosedur dan hasil yang diharapkan |
| --- | --- |
| Inventaris | Setelah 005, 37 nama tabel yang diharapkan tersedia, RLS aktif pada semua dan tidak ada policy klien. Tinjau tabel tambahan dan cek kembali kedua kueri ACL. Hasil keduanya harus kosong. Periksa pula agar `calma_private` tidak termasuk schema Data API yang diekspos. |
| Integritas | Bandingkan daftar constraint dan trigger dengan lima file SQL. Acuan PGlite untuk lima file ini adalah 224 constraint (37 PK, 81 FK, 28 UNIQUE, 78 CHECK). Bandingkan per tabel karena objek tambahan bisa memengaruhi angka. Pastikan seluruh constraint tersebut tervalidasi, termasuk kedua kunci klinis, FK periode, pemilik hasil dan consent spesifik. Pastikan 57 trigger aplikasi aktif dan handler sesuai. Periksa indeks unik parsial untuk periode dan consent. |
| Auth dan JWT | Buat dua mahasiswa, dua psikolog terverifikasi, satu psikolog belum terverifikasi serta admin dengan dan tanpa grant melalui provisioning operator yang disetujui. Verifikasi UUID terhadap Auth. Gunakan publishable key test dan login sintetis. Verifikasi signature JWT, `iss` sama dengan `Issuer`, audience, expiry dan subject sesuai [panduan Auth](https://supabase.com/docs/guides/auth/jwts). Uji tanpa sesi, token kedaluwarsa, issuer salah dan akun nonaktif. Jangan mencatat header atau token. |
| Tiga role | Gunakan JWT asli untuk menguji akses langsung tabel melalui Data API. Semua role harus ditolak termasuk pembacaan tabel sendiri. Mahasiswa tidak dapat mengubah role. Psikolog tanpa verifikasi, kasus atau izin ditolak. Admin tidak dapat membaca catatan klinis, Diary dan LUMI. Pisahkan moderator dari validator. Uji positif helper privat dilakukan oleh operator di transaksi terbatas. Jangan membuka grant baru. API bisnis yang belum tersedia tetap tertunda. |
| Consent | Buat kasus sintetis, penugasan dan izin terpisah. Uji pemilik salah, scope atau policy salah, pencabutan berulang, penugasan ulang dan kasus dibuka kembali. Periode baru wajib memakai persetujuan baru. `share_result_id` sendiri tidak memberi akses. Jangan membuat hasil klinis dengan mematikan trigger. Uji positif terhadap hasil historis yang tidak dapat diproduksi secara sah tetap terbatas pada simulasi lokal. |

### Dua sesi dan transaksi

Sesudah izin pengujian tulis, gunakan `Invoke-CalmaTestDatabase Session` pada dua terminal independen dengan role operator uji yang telah disetujui. Jangan gunakan perintah pindah koneksi di dalam sesi. Cocokkan identitas dengan Catalog, pastikan dua `pg_backend_pid()` berbeda, dan gunakan transaksi singkat READ COMMITTED serta batas waktu pernyataan dan kunci. Isolasi tiap skenario dengan kasus sintetis baru. Lakukan uji dalam kedua urutan, satu kali dengan commit A dan satu kali dengan rollback A.

| Sesi A menahan transaksi | Sesi B sebelum A selesai | Verifikasi sesudah A selesai |
| --- | --- | --- |
| Cabut izin melalui `revoke_consent` | Panggil `case_access` dan coba menulis fakta sintetis | Setelah commit A, retry tidak lolos. Setelah rollback, izin sebelumnya tetap berlaku. |
| Tutup kasus | Tambah anggota atau grant | Setelah commit, nol anggota aktif. Buka ulang tanpa mewarisi izin. |
| Akhiri periode dan tugaskan ulang | Ulangi penugasan pasangan sama dan coba grant dengan ID periode lama | Maksimal satu periode aktif. ID lama ditolak. |
| Pegang kunci lewat pemeriksaan akses | Cabut consent atau tutup kasus | Konflik atau serialisasi. Tidak boleh ada pernyataan berhasil dengan izin usang setelah pencabutan. |

Jika menerima 55P03, deadlock atau kegagalan serialisasi, rollback penuh dan ulangi dengan validasi target dan otorisasi baru. Simpan hanya label skenario, SQLSTATE, waktu dan jumlah baris. Jangan menganggap pengujian multi-sesi selesai hanya karena PGlite lulus.

## 5. Rollback dan pemulihan Free Plan

- Sebelum menulis, dokumentasikan katalog dan versi awal. Bila ada data, hentikan sampai tersedia ekspor logis terenkripsi di luar repositori dan bukti restore terisolasi. Gunakan `pg_dump` native dengan host, port, database dan role yang dibangun ulang dari validator target serta TLS verify-full. Pilih objek yang diizinkan. Inventarisasi Auth, konfigurasi, dan salin objek Storage secara terpisah. Jangan mengandalkan PITR atau restore harian pada [Free Plan](https://supabase.com/docs/guides/platform/backups).
- Verifikasi rollback transaksi menggunakan perubahan sintetis yang terkendali lalu cocokkan ulang jumlah baris dan status izin dari sesi kedua. Uji `pg_restore` secara terpisah ke database pemulihan terisolasi yang disetujui, dengan daftar izin tujuan tersendiri dan larangan mutlak terhadap dev. Jangan memulihkan ke project aktif. Jangan membuat project baru otomatis.
- Bila penerapan gagal, hentikan urutan, rollback transaksi aktif dan cocokkan katalog, trigger, RLS serta riwayat. Pertahankan versi yang sudah tercatat. Usulkan migrasi korektif melalui review. Jangan menjalankan reset, penghapusan atau manipulasi riwayat. Uji pemulihan bukan bagian dari persiapan offline ini.
