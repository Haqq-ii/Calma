# Calma · Laporan Foundation Phase 4A.2

**Database & RLS · 27 Desember 2026 · Fantastice Five**

**Status akhir** — Implementasi SQL dan kontrak selesai untuk pengujian lokal. Pengujian PGlite dan kontrak lulus. Belum ada penerapan Supabase online, integrasi Android, atau persetujuan untuk memulai Phase 4A.3.

## Ringkasan perubahan

Branch `feat/backend-security` bersih pada awal sesi di commit `040fae0`. Tiga migrasi 4A.1, fixture dan runner awal dipertahankan. Perubahan fase ini belum di-stage. Tim menangani aktivitas Git setelah review.

| Status | Berkas | Hasil |
| --- | --- | --- |
| Baru | [Migrasi 004](../../supabase/migrations/20261227000400_calma_membership_consent.sql) | PK periode, FK gabungan, validasi scope, pencabutan izin dan target laporan. |
| Diubah | [OpenAPI](../../api/openapi.yaml) | Draf 0.3.0, tetap 45 operasi, dengan perubahan payload yang perlu diperhatikan klien. |
| Diubah | [Spesifikasi API](../API_SPECIFICATION.md) | Semantik izin, pencabutan, target laporan dan akses instrumen. |
| Diubah | [Spesifikasi database](../DATABASE_SCHEMA.md) | Masa penugasan dan akses yang terikat periode. |
| Baru | [Pengujian PGlite](../../tests/phase4a2/test.cjs) | Upgrade kosong dan berisi data sintetis, rollback, RLS, hak minimum dan skenario negatif. |
| Baru | [Pengujian kontrak](../../tests/phase4a2/contract.py) | Validasi payload dengan PyYAML dan JSON Schema Draft 2020-12. |
| Baru | [Laporan ini](PHASE_04A_02_REPORT.md) | Rancangan backend, bukti uji, panduan penerapan dan checkpoint. |

## Tindak lanjut review

| Temuan | Keputusan serta bukti |
| --- | --- |
| Semua akses langsung dicabut | Pertahankan penolakan langsung. Rancangan role per operasi dan simulasi baca profil minimum dijelaskan di bawah. Tidak ada grant runtime baru di migrasi. |
| Role tidak dapat diubah | Pisahkan provisioning awal mahasiswa, psikolog dan admin. Tes memeriksa default mahasiswa dan penolakan perubahan role. Provisioning Auth asli belum dibuat. |
| Penugasan ulang tidak mungkin dengan PK lama | Setiap masa penugasan mendapat UUID. Satu pasangan kasus–psikolog hanya boleh memiliki satu periode aktif. Pencabutan mempertahankan baris lama dan histori jadwal. Periode baru memerlukan izin baru. |
| Consent personal belum mengikat periode | `GET /cases` memuat calon penerima bagi pemilik. `POST /consents` memerlukan `case_id`, `grantee_id`, `membership_id`, scope dan versi kebijakan untuk Care. ID periode tambahan mencegah retry lama mengizinkan periode baru. Backend harus memeriksa kebijakan yang berlaku. |
| Persetujuan LUMI | `lumi.chat`, `lumi.checkins` dan `lumi.diary` terpisah dari tiga scope Care. Ketiganya tanpa penerima personal. Daftar enam scope merupakan keputusan teknis untuk berbagi data pada draf ini. Persetujuan akun dan penggunaan data nyata tetap memerlukan review kebijakan. |
| Pencabutan | Fungsi privat `revoke_consent` membatasi pencabutan pada mahasiswa pemilik aktif. Pengulangan mempertahankan waktu awal. Pencabutan keanggotaan menghentikan akses tanpa menghapus persetujuan lama. |
| Target Community ambigu | Kontrak mewajibkan `target_type` post atau comment, UUID target dan alasan. FK bertipe dari 4A.1 tetap digunakan. Trigger baru melarang penggantian target ketika meninjau laporan. |
| Skrining dan aturan klinis | SRQ-20 mandiri tanpa assignment. PHQ-9, GAD-7, PSS-10 dan ISI memerlukan assignment. Seluruh instrumen dan aktivasi aturan tetap terkunci. Tes bentuk request tidak berarti instrumen boleh dipakai. |
| Kewenangan dan audit | Admin tidak menjadi validator. Hak moderator dan validator terpisah. Audit baca dan penolakan dirancang di bawah. Belum ada implementasi audit untuk permintaan API nyata. |

Migrasi 004 mengambil kunci eksklusif dalam satu transaksi. PK lama menjamin hanya satu baris keanggotaan untuk setiap pasangan sebelum upgrade. Migrasi mengisi referensi consent dan jadwal dari pasangan tersebut sebelum mengganti PK. Selama pengisian, hanya trigger riwayat consent dan pemeriksaan penulis jadwal yang ditangguhkan lalu diaktifkan kembali. FK, RLS dan kunci instrumen tetap berlaku. Consent lama tanpa pasangan yang sah, scope tidak dikenali, atau assignment yang seharusnya belum mungkin akan menghentikan upgrade. Tidak ada penghapusan baris.

## Keputusan desain backend

### Jalur akses berhak minimum

Aplikasi hanya memanggil API. Pertahankan RLS dan pencabutan hak tabel langsung untuk `anon`, `authenticated`, serta `service_role`. Migrasi 004 tidak membuat akun, login, kebijakan baca umum atau RPC publik. Fungsi baru berada dalam `calma_private`, memakai `SECURITY INVOKER` dan `search_path = pg_catalog`. Biarkan schema ini di luar daftar schema yang diekspos. Pemilik database, superuser dan pemegang BYPASSRLS bukan identitas runtime. Sesuai [panduan RLS Supabase](https://supabase.com/docs/guides/database/postgres/row-level-security), tinjau hak akses dan kebijakan baris secara terpisah.

1. Middleware memverifikasi tanda tangan, issuer, audience, expiry dan subject. Ambil role dan status aktif dari profil server. Abaikan role, aktor dan identitas pemilik dari body atau metadata pengguna. Tolak permintaan jika identitas tidak dapat dibuktikan.
2. Gunakan koneksi server terisolasi per kelompok operasi. Role aplikasi PostgreSQL khusus berstatus NOLOGIN, NOINHERIT dan NOBYPASSRLS. Hanya identitas koneksi backend terkait yang boleh memilih role tersebut. Jangan mewariskan ke role API publik. Role pemilik migrasi dan provisioning terpisah.
3. Mulai transaksi. Server menetapkan identitas terverifikasi dengan parameter transaksi lokal. Nilai ini hanya aman pada koneksi yang sepenuhnya dikendalikan server. Jangan menerima SQL dari klien atau memakai pengaturan sesi yang bertahan dalam pool. Pilih perintah SQL terparametrisasi dari daftar tetap. Gagalkan permintaan bila identitas, izin atau versi kebijakan tidak tersedia.
4. Untuk operasi sederhana seperti `GET /me`, batasi SELECT ke kolom proyeksi, serta terapkan RLS untuk profil aktif dengan ID subjek tersebut. Tes PGlite menggunakan role sementara `demo_me_reader` dengan kolom id, role dan display_name. Role dan policy hanya ada di transaksi uji yang di-rollback.
5. Untuk transaksi lintas tabel, siapkan satu fungsi per operasi dalam schema privat. Bila fungsi harus memakai hak pemilik, gunakan pemilik khusus non-login tanpa BYPASSRLS, hak kolom minimum serta policy yang ditujukan khusus kepadanya. Kunci search_path, gunakan nama objek lengkap, cabut EXECUTE publik dalam transaksi yang sama, dan beri runtime hanya USAGE schema serta EXECUTE fungsi yang diperlukan. Tinjau fungsi dan uji sebelum mengaktifkan. Jangan memberi runtime akses umum ke semua helper.
6. Kunci baris otorisasi yang relevan dengan urutan konsisten, cek versi kebijakan aktif dari konfigurasi tepercaya, proyeksikan data minimum, lalu audit sebelum mengembalikan hasil. Uji pencabutan serentak dan pembersihan konteks koneksi. Fitur yang belum memiliki jalur terverifikasi tetap tertutup.

| Operasi | Pemeriksaan minimum | Batas data |
| --- | --- | --- |
| Persetujuan | Subjek mahasiswa aktif, kasus miliknya, pasangan psikolog dan periode aktif, scope serta kebijakan sesuai sumber. Pencabutan berdasarkan pemilik dan ID izin. | Kembalikan ID dan status. Jangan menyimpulkan izin sumber lain. |
| Hasil atau konteks kasus | Psikolog aktif terverifikasi, kasus terbuka, keanggotaan aktif, izin sumber dan hasil terikat pada pasien serta kasus. | Tidak ada Diary atau percakapan LUMI. Penugasan ulang tidak memindahkan jadwal atau menghidupkan izin lama. |
| LUMI | Izin percakapan dan tiap sumber diperiksa sebelum pemrosesan dan sebelum pengiriman. | Pengiriman ke penyedia tetap tertutup sampai keputusan privasi. Trigger pesan hanya mengatur penyimpanan. |
| Admin | Hak eksplisit per tindakan, alasan, sasaran dan audit. Laporan hanya untuk admin dengan `moderation.review`. | Metadata operasional saja. `clinical.validate` tetap memerlukan profesional terverifikasi dan grant independen. |
| Bantuan Segera | Jalur publik terpisah untuk sumber terverifikasi yang masih berlaku. | Tanpa login dan tanpa membuka tabel secara langsung. |

### Provisioning dengan role tetap

- **Mahasiswa** menggunakan jalur pendaftaran umum. Setelah identitas Auth terverifikasi, provisioning khusus membuat profil berdasarkan UUID Auth dengan peran default `student`. Batasi hak INSERT pada kolom yang diperlukan. Tolak kolom role, grant, status dan referensi avatar dari pendaftaran. Retry hanya berhasil bila identitas dan peran awal sesuai.
- **Psikolog** diprovisi melalui undangan terverifikasi dan otorisasi tim, dengan peran `psychologist` sejak INSERT pertama. Akses profesional memerlukan verifikasi terbaru yang disetujui. Izin validator tidak diberikan otomatis.
- **Administrator** diprovisi melalui proses operasional yang disetujui dan diaudit, dengan peran `admin` sejak INSERT pertama. Beri grant minimum secara terpisah. Administrator pertama dan pemberi grant awal memerlukan prosedur bootstrap yang ditinjau tim, tanpa jalur self-grant.
- Jangan memasang trigger signup universal yang mengubah semua undangan menjadi mahasiswa. Jika profil sudah ada dengan peran berbeda, hentikan dan eskalasi ke tim. Jangan melakukan upsert yang menulis ulang role, menghapus riwayat, atau menonaktifkan trigger identitas. Jika provisioning gagal setelah Auth dibuat, tahan akses selama profil belum lengkap, lalu rekonsiliasi secara idempoten. Implementasi provisioning masih tertunda.

### Audit baca dan penolakan

Gunakan `access_audit` yang sudah tersedia. Simpan request_id buatan server, actor_id terverifikasi bila tersedia, aksi dari daftar tetap, jenis sumber, ID sumber bila diperlukan, keputusan allowed/denied dan waktu server. Jangan menyimpan body, data kesehatan, JWT, foto, alasan klinis atau pesan exception mentah. Batasi pembaca dengan `admin.audit` dan proyeksi metadata.

- Untuk pembacaan sensitif yang diizinkan, tulis audit dalam transaksi sebelum melepaskan hasil. Jika pencatatan gagal, batalkan pengembalian data sensitif.
- Untuk penolakan yang terdeteksi sebelum mutasi, catat dan commit keputusan tanpa mengembalikan data. Bila transaksi gagal, rollback dahulu lalu catat penolakan pada transaksi terpisah melalui penulis khusus yang hanya boleh menambahkan audit. Korelasikan retry melalui request_id. Untuk aktor tak terverifikasi, gunakan nilai kosong pada actor_id.
- Gunakan respons generik yang sama untuk ID asing dan tidak ditemukan. Pantau kegagalan sink audit tanpa isi permintaan. Uji penolakan yang tetap tercatat setelah rollback, penolakan duplikat, dan kegagalan penulisan audit sebelum rilis. Jalur audit backend ini masih berupa rancangan.

## Pengujian lokal yang dijalankan

PGlite menggunakan instalasi sementara 4A.1. Perintah berikut dijalankan dari root proyek di PowerShell. Pengaturan NODE_PATH lokal perlu disesuaikan bila folder sementara sudah tidak ada.

```powershell
$env:NODE_PATH=Join-Path ([IO.Path]::GetTempPath()) 'calma-4a1-pglite-73cfc2\node_modules'
node tests/phase4a1/test.cjs
if ($LASTEXITCODE -ne 0) {exit 1}
node tests/phase4a2/test.cjs
if ($LASTEXITCODE -ne 0) {exit 1}
python tests/phase4a2/contract.py
```

| Suite | Lulus | Gagal | Cakupan |
| --- | ---: | ---: | --- |
| Regresi 4A.1 | 126 | 0 | Tiga migrasi awal, 37 tabel, ACL, skenario peran, consent, safety, keputusan dan penguncian klinis. |
| PGlite 4A.2 | 61 | 0 | Empat migrasi, rollback DDL, data lama sintetis, penolakan orphan, penugasan ulang, waktu dan versi consent, pencabutan idempoten, target laporan, validator, ACL dan simulasi baca profil terbatas. |
| Kontrak OpenAPI | 5 | 0 | Lima metode tes untuk operasi, izin personal, LUMI, laporan dan permintaan instrumen. |

Satu panggilan awal ke runner regresi mengalami timeout pada alat IDE. Eksekusi berurutan terakhir selesai dengan kode keluar 0. Angka PGlite adalah jumlah pemeriksaan dalam runner yang berhenti pada kesalahan pertama. Angka Python adalah jumlah metode tes. Tidak ada penjumlahan ulang antarpercobaan.

```text
PASS: 126 checks, 37 tables. Synthetic in-memory PostgreSQL only.
PASS: 61 Phase 4A.2 database checks. PGlite only.
Ran 5 tests in 0.111s
OK
```

Kueri inventaris dan pemeriksaan hak pada panduan operator juga dijalankan di PGlite baru setelah empat migrasi. Inventaris menemukan 37 tabel. Kueri penyimpangan ACL tabel dan fungsi serta daftar policy masing-masing mengembalikan 0 baris. Kueri constraint dan trigger masing-masing mengembalikan 7 dan 13 baris. Kueri riwayat Supabase tidak dijalankan karena PGlite tidak menyediakan riwayat platform tersebut.

PGlite menyimulasikan Auth dan role platform. Fungsi privat diuji sebagai pemilik fixture. Simulasi profil menguji batas proyeksi di bawah role sementara. Keduanya tidak membuktikan keamanan koneksi produksi, verifikasi JWT, PostgREST, Storage, RLS bawaan Supabase, CLI, backup, atau konkurensi. Docker dan WSL tidak diubah. Build Android dan pengujian UI berada di luar cakupan fase ini.

## Panduan operator untuk calma-dev

**Belum dieksekusi. Tunggu persetujuan eksplisit sebelum operasi migrasi online.** Panduan ini menggunakan SQL Editor untuk inspeksi baca-saja dan Supabase CLI resmi untuk penerapan berversi. Gunakan akses operator yang sah di lingkungan terpisah. Pertahankan PAT MCP dalam mode baca-saja. Jangan meminta atau menempelkan rahasia di chat, perintah, laporan atau repositori.

### A. Verifikasi sebelum penerapan

1. Di Dashboard, cocokkan organisasi, nama **calma-dev** dan Project Reference **oxyatnulauoqmrflinjk** dengan pengaturan proyek dan target CLI. Jangan mengandalkan nama database PostgreSQL sebagai identitas proyek. Hentikan bila nama, ref atau kewenangan operator belum terbukti. Temuan lama 0 tabel di public bukan verifikasi baru.
2. Pastikan tersedia backup atau titik pemulihan yang dapat diuji, catat kondisi awal dan pemilik proses pemulihan. Uji urutan lengkap pada Supabase lokal terisolasi dahulu. Jadwalkan jendela pemeliharaan karena migrasi 004 mengunci empat tabel secara eksklusif.
3. Jalankan pemeriksaan berikut di SQL Editor proyek yang telah dicocokkan. Hanya metadata yang diperlukan.

```sql
select current_setting('server_version_num')::int as pg_version,
       to_regclass('auth.users') as auth_users,
       to_regnamespace('calma_private') as private_schema,
       to_regclass('supabase_migrations.schema_migrations') as history;
select rolname, rolbypassrls from pg_roles
where rolname in ('anon','authenticated','service_role');
select schemaname, tablename, rowsecurity
from pg_tables where schemaname in ('public','calma_private')
order by 1,2;
```

Bila tabel riwayat terdeteksi dan izin baca tersedia, jalankan kueri berikut secara terpisah.

```sql
select version from supabase_migrations.schema_migrations order by version;
```

Pastikan PostgreSQL minimal 15, Auth tersedia dan ketiga role platform ada. Jika katalog tidak dapat dibaca, hentikan dan minta operator berwenang memverifikasi. Target baru harus kosong dari objek yang bertabrakan. Jika versi 001–003 sudah tercatat, cocokkan DDL dan dependensi aktual, termasuk nama FK, trigger serta indeks. Jangan menerapkan ulang baseline. Untuk upgrade dengan data lama, periksa bahwa setiap consent personal memiliki pasangan kasus dan psikolog yang tepat sejak sebelum pemberian izin, scope dikenali, serta belum ada assignment klinis. Migrasi berhenti jika prasyarat tidak terpenuhi. Jangan membuang data untuk meloloskan migrasi.

### B. Urutan dan riwayat versi

| Urutan | Versi | Isi |
| --- | --- | --- |
| 1 | `20261227000100` | Skema dasar, indeks dan penutupan akses langsung |
| 2 | `20261227000200` | Fungsi otorisasi dan keputusan operasional |
| 3 | `20261227000300` | Trigger integritas dan batas alur klinis |
| 4 | `20261227000400` | Periode penugasan, consent dan target laporan |

Gunakan satu operator dan checkout yang telah ditinjau dengan direktori `supabase/migrations`. Jangan campurkan skrip awal `database/`, seed, fixture atau role uji. Periksa versi dan bantuan CLI dahulu. Contoh berikut mengikuti [referensi resmi Supabase CLI](https://supabase.com/docs/reference/cli/supabase-db-push) dengan sintaks `--remote=<ref>`. Jika versi terpasang berbeda, hentikan dan cocokkan sintaks resmi sebelum melanjutkan. Jangan memasang atau mengonfigurasi ulang alat tanpa persetujuan.

```powershell
supabase --version
supabase migration list --help
supabase db push --help
supabase migration list --remote=oxyatnulauoqmrflinjk
supabase db push --remote=oxyatnulauoqmrflinjk --dry-run --skip-vault
```

Periksa baris target dan daftar versi yang akan diterapkan. Dry run hanya menampilkan rencana. Jangan lanjut jika ada drift, versi asing, perubahan vault, seed, role tambahan atau urutan yang salah. Konfirmasi lintasan transaksi runner pada Supabase lokal. Jalankan setiap file secara atomik, terutama 004. Jangan mengeksekusi potongan SQL migrasi secara autocommit.

**Hanya setelah persetujuan penerapan daring**, operator dapat menjalankan langkah berikut secara interaktif. Jangan gunakan konfirmasi otomatis. Baca kembali target dan daftar perubahan sebelum menyetujui prompt.

```powershell
supabase db push --remote=oxyatnulauoqmrflinjk --skip-vault
supabase migration list --remote=oxyatnulauoqmrflinjk
```

Menurut [panduan migrasi Supabase](https://supabase.com/docs/guides/deployment/database-migrations), CLI membandingkan timestamp lokal dengan `supabase_migrations.schema_migrations` dan mencatat versi yang berhasil. Periksa empat versi yang diharapkan dan tidak adanya migrasi Calma tertunda. Bandingkan juga objek aktual karena timestamp saja tidak membuktikan isinya. Jangan mencatat versi manual atau menjalankan migration repair untuk melewati perbedaan.

### C. Pemeriksaan setelah penerapan

Di SQL Editor, ulangi inventaris dan pemeriksaan riwayat bagian A. Cocokkan 37 tabel Calma dengan [inventaris 4A.1](PHASE_04A_01_REPORT.md). Kueri berikut memeriksa RLS serta hak efektif, termasuk hak kolom. Pada target khusus Calma, dua kueri pertama harus mengembalikan nol baris. Tinjau setiap objek lain secara terpisah tanpa mengubahnya.

```sql
with clients(role_name) as (values ('anon'),('authenticated'),('service_role'))
select c.relname, clients.role_name, c.relrowsecurity
from pg_class c cross join clients
where c.relnamespace='public'::regnamespace and c.relkind in ('r','p')
  and (not c.relrowsecurity
    or has_table_privilege(clients.role_name,c.oid,'SELECT,INSERT,UPDATE,DELETE,TRUNCATE,REFERENCES,TRIGGER')
    or has_any_column_privilege(clients.role_name,c.oid,'SELECT,INSERT,UPDATE,REFERENCES'));

with clients(role_name) as (values ('anon'),('authenticated'),('service_role'))
select p.proname, clients.role_name, p.prosecdef
from pg_proc p cross join clients
where p.pronamespace='calma_private'::regnamespace
  and (p.prosecdef or has_schema_privilege(clients.role_name,'calma_private','USAGE')
    or has_function_privilege(clients.role_name,p.oid,'EXECUTE'));

select tablename, policyname, roles, cmd from pg_policies where schemaname='public';
select conname, convalidated from pg_constraint
where conname in ('membership_identity','consent_membership','assignment_membership',
  'appointment_membership','consent_scope_binding','phase4a1_instrument_lock','phase4a1_rule_lock');
select tgrelid::regclass, tgname, tgenabled from pg_trigger
where not tgisinternal and tgname in ('consent_history','membership_history','clinician_write',
  'current_period','check_period','immutable_report_target');
```

Pastikan tidak ada policy klien baru pada tabel Calma, tujuh constraint tervalidasi, dan trigger yang diharapkan aktif termasuk kedua trigger yang ditangguhkan selama pengisian FK. Pastikan schema privat tidak diekspos di Data API. Gunakan akun sintetis terisolasi untuk menguji JWT asli, penolakan pembacaan langsung, pemalsuan role, izin lintas kasus, pencabutan dan penugasan ulang, laporan salah jenis, serta dua transaksi serentak. Jangan menjalankan fixture PGlite pada target daring. Jika jalur API belum tersedia, tandai pengujian integrasi tersebut tertunda.

### D. Kegagalan dan pemulihan

- Hentikan penerapan saat terjadi kegagalan. Rollback transaksi aktif, cek riwayat dan objek aktual, pastikan kunci dilepas serta trigger dan RLS kembali aktif. Pertahankan versi sebelumnya yang sudah berhasil.
- Jika perubahan sudah tercatat, buat migrasi korektif baru melalui review. Jangan mengedit file migrasi yang sudah diterapkan. Setelah ada dua periode untuk pasangan sama, mengembalikan PK lama dapat menghilangkan riwayat.
- Jika diperlukan pemulihan penuh, pulihkan backup terlebih dahulu ke lingkungan terisolasi. Bandingkan versi, jumlah baris, FK, histori izin, kebijakan dan audit. Alihkan target hanya setelah validasi dan persetujuan. Jangan menjalankan reset, penghapusan massal atau perbaikan riwayat otomatis.

## Risiko tersisa dan checkpoint

- **Sebelum penerapan** — Konfirmasikan target dan riwayat, tinjau penguncian tabel dan izin DDL, lalu uji runner dan pemulihan di Supabase lokal. Kontrak 0.3.0 memperketat request lama. Tinjau enam scope, kebijakan persetujuan akun, distribusi versi dan cara menampilkan calon penerima yang sah.
- **Usulan Phase 4A.3** — Setelah persetujuan, implementasikan jalur transaksi dengan hak minimum, provisioning terverifikasi, audit yang tahan rollback dan uji JWT asli. Uji risiko race saat pencabutan, penutupan kasus dan penugasan ulang. Periksa ulang seluruh akses berbasis assignment lama sebelum kunci instrumen dapat ditinjau. Jangan menganggap rancangan role sebagai hak yang sudah terpasang.
- **Usulan Phase 4B** — Setelah kontrak dan otorisasi server lulus, hubungkan repository Android, adaptasi payload baru, penanganan sesi, sinkronisasi dan retry. Verifikasi ulang tiga role dengan QA. Aktivasi instrumen, persetujuan klinis, SOP safety dan persetujuan penyedia AI merupakan keputusan terpisah.
- **Melanjutkan sesi** — Baca [AGENTS.md](../../AGENTS.md), [checkpoint 4A.1](../FOUNDATION_4A1.md) dan laporan ini. Periksa `git status --short --branch --untracked-files=all` serta HEAD aktual. Pertahankan perubahan anggota tim. Cocokkan empat migrasi dengan daftar versi dan gunakan 126, 61 dan 5 sebagai angka pembanding lokal. Jangan mengulang audit Kit atau mengasumsikan versi remote sudah sama.

**Titik berhenti** — Tinjauan lokal 4A.2 selesai. Menunggu persetujuan pengguna untuk penerapan online. Memulai 4A.3 memerlukan persetujuan tersendiri.
