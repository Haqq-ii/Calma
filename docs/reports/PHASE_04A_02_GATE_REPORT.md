# Calma · Gate migrasi Foundation 4A.2

**Keputusan 27 Desember 2026 — TUNDA penerapan online.** Akses lintas periode belum aman, uji dua sesi belum dapat dilakukan, dan kondisi target belum terverifikasi. Branch `feat/backend-security` bersih sebelum pemeriksaan. HEAD `b7ba99b` sama dengan acuan lokal `origin/feat/backend-security` (0/0). Hanya laporan ini yang ditambahkan.

## Akses historis dan konkurensi

Empat migrasi dijalankan di PGlite dalam memori dengan fixture sintetis. Untuk menjaga kunci klinis, pengujian menyalin predikat SQL ke relasi tiruan untuk satu assignment terbuka dan satu hasil final terpisah. Angka berikut menunjukkan kelolosan predikat, bukan pembacaan melalui API atau bukti kebocoran data nyata.

| Kondisi pada kasus yang sama | Assignment lama | Hasil lama |
| --- | --- | --- |
| Izin dicabut | Ditolak | Ditolak |
| Psikolog yang sama ditugaskan ulang tanpa izin baru | Ditolak | Ditolak |
| Periode baru dengan izin care saja | **Lolos** | Ditolak |
| Ditambah izin care.results baru | **Lolos** | **Lolos** |
| Psikolog berbeda dengan kedua izin baru | Ditolak | **Lolos** |
| Kasus ditutup | Ditolak | Ditolak |

- **Batas periode.** [Migrasi 004](../../supabase/migrations/20261227000400_calma_membership_consent.sql#L80) mengikat consent ke periode aktif. Namun [check_instrument](../../supabase/migrations/20261227000300_calma_integrity.sql#L134) hanya mencocokkan kasus dan pemberi tugas. [result_access](../../supabase/migrations/20261227000200_calma_authorization.sql#L51) menerima kesamaan kasus atau referensi hasil tanpa memeriksa periode asal. Usulkan migrasi korektif yang mewajibkan kecocokan membership_id aktif sampai ke assignment, jawaban, submit dan hasil. Tolak hasil historis secara bawaan. Untuk berbagi ulang, perlukan persetujuan eksplisit yang mengikat hasil, penerima dan periode, termasuk jalur share_result_id.
- **Penutupan.** Pada tabel hasil migrasi, INSERT anggota ke kasus tertutup berhasil. Setelah kasus dibuka kembali, predikat hasil lama kembali lolos. [check_period](../../supabase/migrations/20261227000400_calma_membership_consent.sql#L98) memeriksa waktu tanpa status kasus. Tolak penugasan saat tertutup dan akhiri periode aktif secara atomik saat menutup kasus. Jangan mewariskan akses jika dibuka kembali.
- **Konkurensi, telaah statis.** Indeks unik mencegah dua periode aktif untuk pasangan sama. [Pemeriksaan periode](../../supabase/migrations/20261227000400_calma_membership_consent.sql#L131) mengunci anggota, pencabutan mengunci consent, sedangkan pemeriksaan akses membaca snapshot. Ada risiko izin berubah antara pemeriksaan dan penggunaan. Gunakan [urutan kunci konsisten](https://www.postgresql.org/docs/current/explicit-locking.html) pada kasus → anggota → consent → sumber, lalu periksa ulang setelah menunggu dalam transaksi yang sama. Uji dua koneksi untuk cabut vs baca/tulis, tutup vs penugasan, dan dua penugasan ulang. Operasi yang kalah harus ditolak atau diulang dengan validasi baru.

## CLI dan lingkungan terisolasi

CLI tidak ditemukan di PATH atau proyek. Dengan persetujuan pengguna, CLI resmi sementara melalui npm melaporkan **3.8.0**. Hanya `--version`, `migration list --help` dan `db push --help` dijalankan. Bantuan mengonfirmasi bentuk berikut. **Contoh saja, termasuk dry run belum dijalankan.**

```powershell
supabase migration list --remote=oxyatnulauoqmrflinjk
supabase db push --remote=oxyatnulauoqmrflinjk --dry-run --skip-vault
supabase db push --remote=oxyatnulauoqmrflinjk --skip-vault
```

Tanpa flag, target lokal. `--remote` saja memakai proyek tertaut. Dry run menampilkan rencana, sedangkan `--skip-vault` melewati pembaruan Vault. Bantuan menyebut akses riwayat remote dapat memerlukan izin tambahan. Pertahankan PAT MCP baca-saja dan gunakan operator berwenang secara terpisah.

**Supabase asli belum siap diuji.** Docker Desktop berstatus starting dan engine lokal mengembalikan HTTP 500. WSL 2 menunjukkan docker-desktop berjalan dan Ubuntu berhenti. Penyebab belum dipastikan. Tidak ada `supabase/config.toml`. Minta persetujuan sebelum perbaikan Docker atau WSL. Setelah pulih, siapkan lingkungan terisolasi dan uji empat migrasi serta koreksinya, ACL, JWT, rollback dan konkurensi.

## Verifikasi target di SQL Editor · baca-saja

Cocokkan organisasi, nama **calma-dev** dan ref **oxyatnulauoqmrflinjk** di Dashboard lebih dahulu. Nama database tidak mengidentifikasi proyek. Petunjuk URL opsional dapat kosong atau memakai domain khusus. Hentikan jika identitas meragukan. Tidak ada kueri yang dijalankan di target selama gate.

```sql
begin read only;
select current_database() as db, current_setting('server_version') as pg_version,
       current_setting('server_version_num')::int >= 150000 as pg15_plus,
       nullif(current_setting('app.settings.api_url',true),'')
         ~ '^https://oxyatnulauoqmrflinjk[.]supabase[.]co/?$' as url_hint_matches,
       to_regclass('auth.users') as auth_users,
       exists(select from information_schema.columns where table_schema='auth'
         and table_name='users' and column_name='id' and udt_name='uuid') as auth_uuid,
       to_regnamespace('calma_private') as private_schema,
       to_regclass('supabase_migrations.schema_migrations') as history;
select rolname, rolbypassrls from pg_roles
where rolname in ('anon','authenticated','service_role');
select c.relname, c.relrowsecurity as rls, count(p.oid) as policies
from pg_class c left join pg_policy p on p.polrelid=c.oid
where c.relnamespace='public'::regnamespace and c.relkind in ('r','p')
group by c.oid,c.relname,c.relrowsecurity order by c.relname;
commit;
```

Hanya jika `history` tersedia dan dapat dibaca, jalankan terpisah.

```sql
select version from supabase_migrations.schema_migrations order by version;
```

Periksa PostgreSQL ≥15, Auth UUID dan tiga role. Cocokkan objek dan versi dengan [urutan migrasi serta kueri ACL](PHASE_04A_02_REPORT.md#L105). Jangan menyimpulkan target kosong dari hasil lama atau akses ditolak. Di PGlite, inventaris berubah dari 0 menjadi 37 tabel, semuanya ber-RLS tanpa policy klien. Kueri riwayat hanya diuji pada tabel tiruan.

## Pemulihan Free Plan dan syarat pembukaan gate

1. Jangan mengandalkan restore harian atau PITR. Jika target benar-benar kosong, simpan inventaris awal dan versi SQL yang ditinjau. Bila sudah berisi objek atau data, hentikan perubahan sampai operator mengekspor skema, data, role dan riwayat yang diperlukan, menyimpannya terenkripsi di luar repositori, dan menguji restore terisolasi. Verifikasi cakupan Auth. Salin objek Storage secara terpisah sesuai [panduan backup Supabase](https://supabase.com/docs/guides/platform/backups).
2. Saat gagal, hentikan urutan, rollback transaksi aktif dan cocokkan kembali versi, trigger, ACL serta RLS. Versi yang sudah berhasil memerlukan migrasi korektif atau pemulihan teruji. Jangan reset target atau menimpa riwayat.
3. Buka gate hanya setelah koreksi ditinjau, regresi lintas periode dan dua sesi lulus, target serta pemulihan dikonfirmasi, dan pengguna menyetujui penerapan secara eksplisit. **Phase 4A.3 belum dimulai.**
