# Foundation Gate C — Paket handoff tim

**Status: draf internal siap untuk review Gate D.** Mulai di [MULAI_DARI_SINI.md](../../../Calma_Handoff/MULAI_DARI_SINI.md), lokasi Windows `D:\Calma_Handoff`. Distribusi sebagai baseline final menunggu Gate E. Target pengumpulan Sabtu 2 Januari 2027 masih tentatif.

## Inventaris perubahan aktual

Dibuat lima panduan di akar paket: `MULAI_DARI_SINI.md`, `SETUP.md`, `INTEGRASI_MANUAL.md`, `KONTRAK.md` dan `QA.md`. README lama, manifest, prompt 5.0 serta direktori docs dan seeds dipertahankan.

| Folder baru | Branch dan PIC | File yang dibuat di folder tersebut |
|---|---|---|
| HAQQI | feat/student-core · Student Core, lead, integrasi, Secondary QA | README.md, START_PROMPT.md, PROMPT_MILESTONE.md |
| RAYHAN | feat/clinical-mind-spkk · Clinical, Mind, SPKK | README.md, START_PROMPT.md, PROMPT_MILESTONE.md |
| ADIT | feat/care-explore · Care dan Explore | README.md, START_PROMPT.md, PROMPT_MILESTONE.md |
| FARHAN | feat/community-professional · Community dan layanan profesional | README.md, START_PROMPT.md, PROMPT_MILESTONE.md |
| AUFA | qa/testing-validation · Primary QA | README.md, START_PROMPT.md, PROMPT_MILESTONE.md |

Setiap README memuat scope, path existing dan batas perubahan, tiga milestone beserta acceptance, node Figma langsung, dependensi, panduan branch, checklist dan format hasil. Panduan Git terperinci tersedia bersama. Di repo `D:\Calma`, `AGENTS.md` ditambah matriks serta instruksi per modul; file baru lainnya adalah laporan ini. Paket fitur student, mind, care dan professional masih usulan.

## Verifikasi dan batas bukti

Pada branch `feat/local-persistence`, 20/20 berkas paket dibaca kembali dan isinya cocok dengan dokumen yang disiapkan. Referensi Markdown antarberkas paket diperiksa. Isi lama AGENTS.md terverifikasi tetap menjadi awalan dokumen. Paket baru hanya berisi Markdown; sumber konfigurasi lokal dan kredensial tidak disalin. Dasar pemetaan adalah inventaris lokal Gate B, kontrak kode dan indeks Figma yang dirujuk di sana. Bukti regresi terakhir tetap [Phase 5.4](PHASE_05_4_REPORT.md): 28 unit dan 24 instrumentasi demo. Gate C merupakan pemeriksaan dokumentasi, tanpa eksekusi build, tes, akses cloud atau pemeriksaan desain live.

## Keputusan sebelum distribusi

- **Baseline:** HEAD f773ee8 pada inventaris Gate B belum mencakup seluruh working tree 5.x yang diuji. Haqqi dan Aufa perlu merekonsiliasi daftar file, bukti QA, SHA yang diuji dan SHA hasil integrasi. Panduan manual memisahkan tanggung jawab developer, reviewer dan maintainer.
- **Katalog:** sepakati pelaksana backend, semantik revision monoton, kelengkapan halaman dan perlakuan pada pencabutan di tengah pagination. Adit memiliki adapter, callback konektivitas dan Offline UX; Farhan memiliki semantik status editorial/hak; Haqqi mengoordinasikan kontrak dan Aufa menguji sumber resmi saat diizinkan.
- **Safety:** backend tetap berwenang atas role dan consent. Uji golden dan jejak inferensi memverifikasi implementasi SPKK; validasi klinis profesional dan izin aktivasi merupakan keputusan tersendiri.
- **Rekomendasi Gate D:** review paket bersama kelima anggota, konfirmasi deadline dan freeze P0, tetapkan PIC kontrak yang terbuka, serta periksa kesiapan integrasi manual. Gate D dan distribusi Gate E belum dilakukan.
