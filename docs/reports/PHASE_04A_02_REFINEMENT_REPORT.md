# Calma · Perbaikan keamanan Foundation 4A.2

**Keputusan 27 Desember 2026 — Perbaikan lokal lulus. Penerapan daring tetap ditunda.** Keputusan [gate sebelumnya](PHASE_04A_02_GATE_REPORT.md) tetap berlaku sampai otorisasi dan konkurensi diuji pada PostgreSQL/Supabase asli. Phase 4A.3 belum dimulai.

Branch `feat/backend-security` pada HEAD `b7ba99b`. Laporan gate yang sudah ada sebelum pengerjaan tetap dipertahankan. Tidak ada staging, commit, push, perubahan identitas Git atau perubahan pada migrasi 001–004.

## Perubahan

| Berkas | Perubahan |
| --- | --- |
| [Migrasi 005](../../supabase/migrations/20261227000500_calma_period_security.sql) | Baru. Penguncian, periode penugasan, penutupan, izin per hasil dan pemeriksaan ulang akses. |
| [OpenAPI](../../api/openapi.yaml), [kontrak API](../API_SPECIFICATION.md), [skema](../DATABASE_SCHEMA.md) | Draf 0.4.0 dengan 45 operasi. POST /consents menerima bentuk tambahan untuk satu hasil milik mahasiswa. |
| [refinement.cjs](../../tests/phase4a2/refinement.cjs), [history.sql](../../tests/phase4a2/history.sql) | Baru. Dua database PGlite sekali pakai dan riwayat sintetis khusus pengujian. |
| [contract.py](../../tests/phase4a2/contract.py) | Validasi payload izin spesifik serta penolakan manipulasi identitas izin induk. |
| [Laporan ini](PHASE_04A_02_REFINEMENT_REPORT.md) | Bukti pengujian, rencana cloud, risiko dan checklist. |

## Temuan gate dan koreksi

- **Assignment, asesmen, jawaban dan submit.** Pemeriksaan lama menerima pasangan psikolog–kasus yang sama pada periode berbeda. Fungsi `assignment_access` memeriksa periode asli, mahasiswa, pemberi tugas, status dan izin `care` aktif. `assessment_access` mengikuti relasi tugas dan memeriksa status asesmen. Trigger mengulang pemeriksaan saat mulai, memperbarui draft, menjawab, submit dan menyimpan hasil. SRQ-20 mandiri tetap terpisah. Seluruh kunci aktivasi instrumen dan aturan SPKK dipertahankan.
- **Hasil lama.** Izin dasar `care.results` hanya membuka hasil tugas selesai dari periode dan pemberi tugas yang sesuai. Referensi `share_result_id` tidak memberi akses. Hasil dari periode lain atau SRQ mandiri memerlukan keputusan tambahan mahasiswa, berupa izin dengan `result_id`, penerima, kasus tujuan, periode dan versi kebijakan. FK mengikat hasil ke pemilik. Database mengisi `parent_consent_id` dari izin dasar aktif. Pencabutan izin induk memutus seluruh turunannya. Pemberian izin dasar baru tidak mengaktifkan ulang turunan lama. Berbagi satu hasil tidak memberi akses ke jawaban, draft atau tugas lama.
- **Penutupan.** INSERT anggota pada kasus tertutup ditolak. Penutupan mengakhiri semua periode aktif dalam transaksi yang sama. Pembukaan kembali tidak memulihkan periode atau izin lama. Saat diterapkan, 005 juga mengakhiri periode yang masih aktif pada kasus yang sebelumnya sudah tertutup. Tinjau jumlah baris yang terkena dampak sebelum penerapan.
- **Konkurensi.** Urutan kunci adalah kasus → periode → consent dasar → izin hasil bila ada → assignment → asesmen → hasil. Pencarian ID awal hanya menentukan jalur. Pemeriksaan berikutnya memakai baris yang dikunci. Pencabutan tetap dapat dilakukan setelah penutupan. PostgreSQL dapat mengambil kunci baris tujuan UPDATE sebelum trigger. Karena itu jalur server harus memanggil pemeriksaan privat sebelum mutasi dan menjalankannya dalam transaksi yang sama. Kunci induk di trigger memakai [NOWAIT](https://www.postgresql.org/docs/current/sql-select.html) untuk menghindari menunggu dalam urutan terbalik.
- **Batas kepercayaan.** Fungsi privat tetap memakai hak pemanggil. Backend harus menyuplai identitas aktor dan versi kebijakan terverifikasi. Jangan mempercayai ID aktor dari body. Jika terjadi konflik 55P03, rollback lalu ulangi seluruh transaksi secara terbatas dengan otorisasi baru. Jangan gunakan keputusan izin yang tersimpan dari percobaan sebelumnya. Deadlock, retry, idempotensi dan urutan operasi lintas sesi masih memerlukan bukti nyata.

## Hasil pengujian aktual

Eksekusi akhir dari root repositori menggunakan instalasi sementara PGlite yang sudah ada, Node dan Python. Keempat proses selesai dengan kode keluar 0.

```powershell
$env:NODE_PATH=Join-Path ([IO.Path]::GetTempPath()) 'calma-4a1-pglite-73cfc2\node_modules'
node tests/phase4a1/test.cjs
node tests/phase4a2/test.cjs
python tests/phase4a2/contract.py
node tests/phase4a2/refinement.cjs
```

| Suite | Lulus | Gagal | Bukti |
| --- | ---: | ---: | --- |
| Regresi 4A.1 | 126 | 0 | Migrasi 001–003 dan kontrol dasar. |
| Regresi 4A.2 | 61 | 0 | Migrasi 001–004 dan riwayat periode. |
| Kontrak OpenAPI | 6 | 0 | Enam metode pengujian, termasuk izin per hasil. |
| Perbaikan keamanan 005 | 80 | 0 | Fungsi dan trigger aktual, ACL, penutupan atomik, rollback, pencabutan, penugasan ulang, penerima lain, dan izin historis. |

Database pertama menjalankan kelima migrasi apa adanya. Pada database kedua, runner menunda pemasangan tiga trigger dari 003 (dua `instrument_guard` serta `result_guard`) sampai metadata sintetis dimuat, lalu memasangnya sebelum 005. Ini memungkinkan pengujian riwayat yang belum dapat dibuat melalui alur klinis terkunci. Tidak ada penyalinan predikat akses atau pengaktifan instrumen. Runner memeriksa keberadaan trigger dan constraint. Jalur kerja yang masih sah mencapai penolakan instrumen terkunci, sedangkan jalur yang izinnya dicabut ditolak lebih awal oleh guard akses. Tes ini tidak membuktikan keberhasilan scoring klinis atau submit instrumen aktif.

## Rencana pengujian Supabase asli tanpa Docker

**Belum dijalankan.** Tidak ada project baru, akses ke database remote, perubahan PAT, Docker atau WSL. Persetujuan pembuatan project berbeda dari persetujuan menjalankan migrasi.

### Kelayakan dan isolasi

1. Periksa Dashboard organisasi bersama pemilik akun. [Supabase Billing FAQ](https://supabase.com/docs/guides/platform/billing-faq) menetapkan dua project Free aktif. Project yang dijeda tidak dihitung. Kuota Owner dan Admin lintas organisasi dapat menghalangi pembuatan project baru. Sisa kuota tim belum diverifikasi. Jika tidak tersedia, tunda atau minta keputusan tim. Jangan menjeda, menghapus, atau mengubah paket project lain.
2. Hanya dengan persetujuan, buat project kosong bernama `calma-test`. Catat ref baru di konfigurasi uji terpisah. Cocokkan organisasi, ref dan host di Dashboard. Gagalkan proses bila ref belum ditetapkan, tidak cocok, atau sama dengan ref `calma-dev` (`oxyatnulauoqmrflinjk`). Jangan memakai target tertaut secara implisit, menyinkronkan data dev, atau menyalin Auth, Storage dan konfigurasi sensitif.
3. Gunakan koneksi TLS dari workstation atau CI tepercaya. Konfigurasi project URL, issuer, audience, kunci publik dan rahasia operator hanya untuk pengujian melalui penyimpanan rahasia. Jangan memasukkan kredensial ke riwayat perintah, laporan, Git atau log. Pisahkan identitas operator migrasi dari penguji API. Biarkan PAT MCP baca-saja.
4. Setelah izin khusus migrasi uji, gunakan Supabase CLI resmi dengan target ref uji eksplisit dari checkout terpisah. Periksa bantuan versi terpasang, riwayat, dry run, dan pastikan Vault, role tambahan dan seed tidak disertakan. Terapkan 001 → 002 → 003 → 004 → 005 secara atomik per berkas dengan riwayat versi. Periksa kelima timestamp dan objek aktual. Tidak perlu menyalakan stack lokal. Bila runner tidak dapat menjaga transaksi 004 dan 005, hentikan.

### Data, identitas, dan akses

- Buat akun sintetis melalui Supabase Auth khusus uji untuk dua mahasiswa, dua psikolog terverifikasi, psikolog belum disetujui dan admin dengan atau tanpa grant. Gunakan jalur provisioning operator terkontrol. Tambahkan kasus aktif dan tertutup dengan izin berbeda. Jangan mengunggah fixture PGlite, mengubah trigger klinis, menyalin pasien atau mengaktifkan instrumen untuk membuat hasil.
- Uji dengan JWT Auth project uji dan permintaan anonim. Verifikasi signature, issuer, audience, expiry dan subjek sesuai [panduan JWT](https://supabase.com/docs/guides/auth/jwts). Uji JWT kedaluwarsa dan issuer yang salah memakai data uji. Pastikan metadata pengguna tidak menentukan role. Bedakan akun operator SQL dari identitas pengguna aplikasi.
- Jalankan [pemeriksaan katalog, ACL dan RLS pada bagian C panduan operator](PHASE_04A_02_REPORT.md) dengan daftar versi diperluas ke 005. Harapkan 37 tabel Calma ber-RLS, tanpa grant langsung ke anon, authenticated, service_role atau EXECUTE fungsi privat. Periksa hak kolom dan role turunan. Verifikasi pula melalui Data API bahwa pengguna tidak bisa membaca data sendiri secara langsung, data pihak lain, atau menaikkan peran. Gunakan transaksi operator terbatas untuk uji positif fungsi internal. Pengujian API bisnis penuh menunggu jalur server.
- Periksa kunci instrumen dan aturan, penolakan akses setelah pencabutan, penugasan ulang, dan penolakan penambahan anggota ke kasus tertutup. Uji positif dengan hasil riil yang aktif tetap berada di luar fase ini.

### Dua sesi PostgreSQL independen

Gunakan dua sesi `psql` native dengan koneksi langsung, atau session pooler bila jaringan hanya mendukung IPv4, sesuai [panduan koneksi Supabase](https://supabase.com/docs/guides/database/connecting-to-postgres). Pastikan `pg_backend_pid()` berbeda. Gunakan READ COMMITTED, batas waktu kunci dan statement, serta data sintetis berbeda untuk tiap skenario. Ulangi dengan urutan A/B dibalik dan dengan ROLLBACK pada sesi pertama.

| Sesi A menahan transaksi | Sesi B bertindak sebelum A selesai | Hasil yang harus diuji setelah COMMIT dan retry |
| --- | --- | --- |
| Mencabut consent melalui fungsi privat | Cek akses dan lakukan penulisan yang memerlukan izin itu | Konflik atau penolakan. Setelah pencabutan, akses ditolak dan tidak ada data baru. |
| Menutup kasus | Tambah anggota, grant atau mulai pekerjaan | Kasus tetap tertutup, periode aktif nol. Setelah dibuka kembali, izin lama tetap tidak sah. |
| Mencabut periode atau menugaskan kembali | Menugaskan pasangan yang sama dan mencoba memakai ID lama | Maksimal satu periode aktif, tidak tumpang tindih, ID lama ditolak. |
| Memeriksa akses dengan kunci masih dipegang | Mencabut consent atau menutup kasus | Operasi diserialkan atau gagal dengan konflik. Setelah retry, akses lama tidak lolos. |

Catat hasil, SQLSTATE dan jumlah baris tanpa isi klinis. Pastikan tidak ada transaksi menggantung, perubahan parsial atau respons yang dikirim berdasarkan izin kedaluwarsa. Jika tidak ada assignment atau hasil yang dapat dibuat secara sah di cloud, uji konkurensi pada keanggotaan, consent dan fakta sintetis. Catat keterbatasan pengujian jalur instrumen aktif.

### Pemulihan

Catat keadaan awal dan riwayat versi. Gunakan `pg_dump` native yang kompatibel melalui koneksi langsung untuk ekspor logis objek aplikasi yang diizinkan. Simpan terenkripsi di luar repositori. Inventarisasi Auth dan konfigurasi secara terpisah, serta salin objek Storage bila ada. [Panduan backup Supabase](https://supabase.com/docs/guides/platform/backups) merekomendasikan ekspor mandiri pada Free Plan. Jangan mengandalkan PITR atau restore harian. Uji pemulihan di PostgreSQL native terisolasi dengan dependensi platform yang sesuai atau project uji lain jika tersedia dan disetujui. Jangan memakai dev untuk restore. Jika migrasi gagal, rollback transaksi aktif, hentikan urutan dan cocokkan versi serta trigger. Perbaiki versi tercatat lewat migrasi lanjutan yang ditinjau, tanpa reset atau penghapusan project otomatis.

## Checklist dan titik lanjut

- [x] Empat migrasi awal dipertahankan dan 005 berhasil dimuat secara lokal.
- [x] Temuan akses historis dan penutupan kasus tercakup pengujian lokal.
- [x] Pengujian ACL lokal, penguncian klinis dan kontrak lulus.
- [ ] Tim meninjau SQL, semantik izin turunan dan pemetaan konflik ke retry.
- [ ] Konfirmasi kuota dan persetujuan pengguna untuk membuat `calma-test`.
- [ ] Dapatkan persetujuan migrasi khusus target uji. Buktikan JWT, ACL, RLS, kompetisi dua sesi dan pemulihan.
- [ ] Tinjau ulang gate dan minta persetujuan terpisah sebelum penerapan ke `calma-dev`.

Sesi berikutnya dimulai dengan pemeriksaan branch, status Git, [laporan gate](PHASE_04A_02_GATE_REPORT.md), migrasi 005 dan hasil di atas. Tidak ada izin tersirat untuk memulai 4A.3 atau mengubah layanan cloud.
