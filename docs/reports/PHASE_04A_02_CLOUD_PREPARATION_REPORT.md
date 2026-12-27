# Calma · Foundation 4A.2 · Persiapan pengujian Supabase Cloud

**Keputusan — persiapan lokal selesai. Migrasi online ditunda.** Belum ada koneksi ke database cloud, dry run online, perubahan izin atau penerapan migrasi dalam tahap ini. Phase 4A.3 belum dimulai.

## Target dan status repositori

Satu-satunya target pengujian adalah **Fantastice Five / calma-test** (`cgsjvybwtfngxdjgzaij`, https://cgsjvybwtfngxdjgzaij.supabase.co). Informasi Free Plan, Ireland, Healthy dan belum ada migrasi berasal dari Dashboard yang dilaporkan pengguna. Identitas server, katalog dan riwayat masih harus dikonfirmasi.

Konfigurasi MCP lokal tetap aktif untuk **calma-dev** (`oxyatnulauoqmrflinjk`) dengan `read_only=true`. PAT lama tidak diubah. Seluruh prosedur uji melarang target dev.

Branch `feat/backend-security` berada di `5d7a7b7`. Saat sesi dilanjutkan, tidak ada perubahan pada berkas terlacak maupun staging. Tiga berkas persiapan berikut dipertahankan bersama laporan ini. Cache lokal `supabase/.temp/cli-latest` juga terdeteksi sebagai untracked. Biarkan di luar commit. Lima migrasi dan penguncian klinis tetap utuh.

## Bukti pemeriksaan lokal

| Artefak | Hasil |
| --- | --- |
| [Validasi target](../../tests/phase4a2/cloud/target.ps1) | Argumen koneksi langsung, Session pooler dan CLI sesuai. Delapan kombinasi target tidak sah ditolak. Skrip hanya menyusun argumen. |
| [Katalog baca-saja](../../tests/phase4a2/cloud/catalog.sql) | PGlite menerima katalog awal tanpa riwayat dan riwayat simulasi setelah lima migrasi. URL yang salah ditolak. Dua pelanggaran izin sintetis terdeteksi, yaitu SELECT kolom dan EXECUTE fungsi. |
| [Panduan operator](../../tests/phase4a2/cloud/README.md) | Parser PowerShell menerima 3 dari 3 blok tanpa galat. Perintah jaringan dalam contoh belum dijalankan. |

Dalam PGlite, RLS aktif pada **37 dari 37 tabel**. Terdapat 0 policy klien, 0 temuan ACL pada kondisi normal, 224 constraint tervalidasi (37 PK, 81 FK, 28 UNIQUE, 78 CHECK) dan 57 trigger aktif. Sebanyak 273 pemeriksaan dari [Security Refinement](PHASE_04A_02_REFINEMENT_REPORT.md) tidak diulang. Angka ini tidak membuktikan perilaku Supabase asli.

## Koneksi dan izin minimum

- Klien native `psql`, `pg_dump` dan `pg_restore` belum terdeteksi. Setelah persetujuan, siapkan klien kompatibel tanpa Docker. Untuk inspeksi, gunakan operator uji dengan CONNECT, akses katalog serta USAGE dan SELECT riwayat jika tersedia. [Koneksi PostgreSQL](https://supabase.com/docs/guides/database/connecting-to-postgres) langsung atau Session pooler port 5432 menggunakan TLS `verify-full`, CA dari Dashboard dan autentikasi lokal tanpa PAT.
- Bantuan CLI sementara versi 3.8.0 mengonfirmasi opsi target eksplisit, dry run dan skip Vault. Gunakan sesi operator terisolasi khusus test. [PAT terpisah](https://supabase.com/docs/guides/platform/personal-access-tokens) hanya jika diperlukan dan disetujui, terbatas pada project uji dan masa berlaku minimum. Bila CLI meminta hak tulis saat memeriksa riwayat, hentikan dan gunakan katalog baca-saja. Jangan membagikan kredensial melalui chat atau repositori.

## Checkpoint dan persetujuan berikutnya

1. Operator mencocokkan ref, URL dan host pada Dashboard dan Connect. Setelah persetujuan penyiapan klien dan koneksi baca-saja, jalankan pemeriksaan katalog sesuai panduan. Konfirmasikan PostgreSQL ≥15, Auth, role, objek dan riwayat. Hentikan jika identitas meragukan, izin kurang atau ditemukan objek tak terduga.
2. Setelah persetujuan verifikasi CLI, bandingkan riwayat dan dry run dengan urutan 001–005. Pastikan pemulihan tersedia sebelum menulis. Jika ada data, wajibkan ekspor terenkripsi di luar repositori dan uji restore terisolasi. Jangan mengandalkan PITR pada [Free Plan](https://supabase.com/docs/guides/platform/backups).
3. **Tunggu persetujuan migrasi tersendiri.** Pastikan runner menjamin transaksi per berkas berikut [pencatatan versi](https://supabase.com/docs/guides/deployment/database-migrations). Jika gagal, hentikan, rollback transaksi aktif dan rekonsiliasi katalog serta versi yang sudah tercatat. Jangan melakukan reset otomatis.
4. Setelah penerapan disetujui dan berhasil, cocokkan katalog dan ACL. Uji JWT asli dengan akun sintetis tiga role, isolasi data, pencabutan consent, penugasan ulang, akses historis, konflik dua sesi independen, rollback dan pemulihan. Seluruh pengujian cloud ini masih tertunda.
