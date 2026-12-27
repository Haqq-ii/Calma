# Kontrak bersama Calma 4A

Pilih satu manifest, [calma-test](../../api/calma-test.json) atau [calma-dev](../../api/calma-dev.json). Pastikan project_ref dan URL sesuai. Masukkan publishable key proyek yang sama di luar Git. Jangan memasukkan rahasia operator ke klien. Jangan aktifkan integrasi bila edge_deployed masih false. Versi kebijakan null berarti belum disetujui. Jangan menyalin kebijakan test ke dev.

## Siklus identitas

[Adaptor Auth](../../api/auth.mjs) mendefinisikan registerStudent, login, refresh dan logout untuk klien Supabase JS yang sudah terikat pada project uji. Periksa error SDK sebelum menggunakan data. Adaptor ini menjadi rujukan kontrak lintas platform.

- Gunakan Supabase Auth dengan URL dari manifest. Registrasi mahasiswa menggunakan signUp email/password dengan data tepat `{calma_student: true, display_name: nama}`. Jangan mengirim role, grant, status atau ID. Pertahankan konfirmasi email. Trigger memproses registrasi saat email terkonfirmasi, mengabaikan role metadata dan mengecualikan undangan. Nama hanya untuk tampilan. Jangan mengubahnya menjadi klaim otorisasi.
- Operator mengundang staf melalui Supabase Auth khusus uji tanpa penanda mahasiswa. Setelah email terkonfirmasi, cocokkan UUID Auth dan bukti persetujuan independen. Hanya operator database yang berwenang memanggil `calma_gateway.provision_staff(target, initial_role, label, approval)` secara terparameterisasi di transaksi. Nilai approval adalah UUID persetujuan eksternal yang dapat ditelusuri. Tidak ada RPC grant atau jalur bootstrap admin publik. Bila identitas telah dipakai dengan role berbeda, hentikan. Verifikasi profesi, izin moderator dan validator adalah keputusan terpisah.
- Login email/password melalui SDK Auth untuk semua role. Setelah login atau restore, ambil GET /me. Gunakan role server untuk routing. Jika 403, tahan akses. Jika 401, perbarui sesi sekali secara terserialisasi melalui SDK, kemudian minta login ulang bila gagal. Logout melalui SDK dan bersihkan sesi lokal. Jangan menjamin pencabutan token yang telah diterbitkan sebelum kedaluwarsa. Persetujuan privasi akun tetap mengikuti keputusan produk tersendiri.
- Arus nyata di QA memakai Admin Auth untuk mengonfirmasi hanya email sintetis. Jangan memakai metode admin itu untuk pendaftaran publik. Jangan mengirim email uji ke manusia.

## Kontrak modul

Base URL adalah supabase_url ditambah edge_path. Kirim apikey publishable dan Authorization Bearer JWT pengguna. Gunakan JSON UTF-8. Empat operasi mengikuti [OpenAPI](../../api/openapi.yaml). Hasil berhasil menggunakan data langsung, kesalahan menggunakan code, message dan request_id. Respons tidak boleh di-cache.

| Operasi | RPC op | Data |
| --- | --- | --- |
| GET /me | me | id, role, display_name profil aktif |
| GET /cases | cases | items berisi id dan status. consent_recipients hanya untuk pemilik. Psikolog memerlukan verifikasi, periode aktif dan izin care |
| POST /consents | grant | ConsentInput persis sesuai kontrak. ID subjek selalu dari sesi. Izin hasil lama juga membutuhkan izin dasar aktif |
| POST /consents/{id}/revoke | revoke | Tanpa body. Server mengikat ID dari path. ID asing dan tidak dikenal sama-sama 404 |

Handler memvalidasi token lewat Auth /user lalu mencocokkan issuer, audience, subject, expiry dan role JWT. Di gateway Edge, verifikasi lama dimatikan agar JWT asimetris dapat ditangani Auth. Jangan menerapkan konfigurasi itu pada handler tanpa validasi. PostgREST memvalidasi bearer lagi dan menetapkan klaim transaksi. Fungsi SQL publik bersifat invoker. Satu-satunya pintu data adalah dispatch dengan pemilik NOLOGIN dan NOBYPASSRLS di schema non-exposed. Direct RPC tetap tunduk pada pemeriksaan yang sama. Jangan mengekspos schema privat atau fungsi untuk menetapkan klaim.

Untuk menambah operasi, sepakati kontrak dan negative test, tambahkan route eksplisit di handler, lalu migrasi berversi dengan proyeksi minimum, grant kolom dan policy khusus, serta audit keputusan. Hindari payload klinis pada audit. Jangan gunakan metadata pengguna sebagai role. Respons 409 berarti konflik, periksa status sebelum mengirim ulang. Kunci NOWAIT dicoba maksimal tiga kali dalam subtransaksi. Setelah 503 lakukan retry terbatas pada transaksi HTTP baru dengan otorisasi baru. Jangan mengulang mutasi tanpa memastikan hasil panggilan sebelumnya. Handler tidak menghitung skor dan tidak mengaktifkan instrumen.

## Operasional dan pengujian

- Entry point Deno [calma/index.ts](calma/index.ts) memakai SUPABASE_URL dan kunci default SUPABASE_PUBLISHABLE_KEYS dari runtime. Jika perlu, sediakan CALMA_PUBLISHABLE_KEY yang khusus untuk proyek tersebut. Handler memeriksa lingkungan paket dan issuer sebelum meneruskan bearer. Adaptor Auth menerima parameter kedua test atau dev, dengan default test.
- [Alat deployment](../../tests/phase4a/deploy.mjs) mengirim dua berkas melalui Management API resmi. Hanya operator yang disetujui boleh mengeksekusinya dalam sesi sementara dengan CALMA_DEPLOY_TOKEN dari prompt tersembunyi. Berikan argumen lingkungan dan ref yang cocok. Jangan memasukkan token di argumen CLI. Paket dev mengganti penanda lingkungan saat unggah saja. Kebijakan verify_jwt di gateway hanya boleh dinonaktifkan bersama handler yang memverifikasi Auth dan PostgREST ini.
- Untuk uji HTTPS hosted tambahkan --hosted pada perintah cloud.ps1 di bawah. Mode ini membuat lima akun sintetis di test, menggunakan generate_link dan verify tanpa pengiriman surel, serta memeriksa request_id pada audit. Mode baku menggunakan handler lokal.
- Jalankan `node --test tests/phase4a/edge.test.mjs` dan `node tests/phase4a/database.cjs` dari root dengan Node 24 dan @electric-sql/pglite yang sudah tersedia di NODE_PATH. Keduanya tidak membutuhkan akun, jaringan atau kredensial. PGlite membuat database sementara, termasuk simulasi peran dan klaim.
- Hanya operator berwenang pada branch yang disetujui boleh menjalankan `powershell.exe -NoProfile -File tests/phase4a/cloud.ps1` dari root dalam terminal lokal tanpa perekaman. Prasyarat adalah klien Windows, CA dan Session pooler dari laporan koneksi serta tujuh versi terpasang. Script meminta tiga nilai melalui input tersembunyi. Jangan menjalankannya sebagai bagian CI tanpa operator. Mode baku membuat enam akun sintetis dengan password acak lalu mencoba memblokirnya saat selesai. Data kasus dan audit sengaja bertahan. Jika proses terputus, rekonsiliasi akun dan status blokir di Dashboard test sebelum mengulang. Jangan melakukan reset.
- Kebijakan test-4a-v1 hanya untuk simulasi. Versi produksi, retensi, daftar redirect Auth, pengiriman email, persetujuan privasi akun dan proses bootstrap staf memerlukan validasi tim sebelum lingkungan lain dipakai.
