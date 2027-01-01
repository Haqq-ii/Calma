# Integrasi layar Android

Routes.kt dan docs/ANDROID_ROUTES.json memuat registry. Home, DailyCheckIn, History, Diary, Profile, Privacy tidak menerima argumen. DiaryEdit(entryId: String? = null) membedakan pembuatan dan entri terpilih. Explore membuka Education. Kirim callback buka/kembali dari adapter ke composable fitur. Actions.open memeriksa session.permits dan requiresContext, mencegah navigasi ganda dan memakai saveState/restoreState untuk tab. Controller dibuat ulang pada instance sesi baru. Bantuan memakai actions.help(). Backend memeriksa otorisasi setiap operasi.

PIC mengembangkan composable dan tes di paket fitur sendiri. Ajukan route typed existing, signature aktual, callback, kebutuhan izin dan bukti uji ke Haqqi. Haqqi memasangkan entry point di shell setelah review. Koordinasikan Routes, CalmaNavHost, ShellPage dan JSON registry. FARHAN-01 BLOCKED sampai kode dan laporan tersedia.

Foundation menyediakan me, cases, pembuatan dan pencabutan consent. Check-in Summary dan Diary Context untuk Adit PROPOSED: perlu tujuan, pemilihan entri, penerima, versi dan revocation sebelum akses. Belum ada distribusi data antarmodul. Screening Summary Rayhan dan released Professional Follow-up Farhan BLOCKED hingga kontrak field dan otorisasi disepakati. PublicCatalogSource.fetch membutuhkan snapshot lengkap released dari Farhan ke adapter Adit, status hak dan unpublish. Semua PIC dan Aufa mereview kontrak sebelum integrasi.

## Cakupan handler lokal

OpenAPI merancang GET dan POST /checkins dan /diary serta POST dan DELETE /me/avatar. Handler belum melayani operasi itu. GET /me dipakai untuk identitas mahasiswa terverifikasi. Belum ada operasi edit nama, edit/hapus Diary atau daftar grant dari profil yang dapat dipanggil klien ini. Fixture tidak mengirim request.

Contoh entry point terpasang: CheckInScreen(store, initial, back, history), DiaryList(store, open), DiaryEditor(store, id, back). Callback open pada DiaryList menerima String?; null membuka DiaryEdit() melalui Actions.open, ID dari daftar milik sesi membuka detail lokal. Guard route untuk ID eksternal tetap aktif. CalmaNavHost menyediakan StudentSessionModel hanya sebagai pemilik journal sintetis. Screen developer lain cukup menerima state domain dan callback dari adapter pemilik, lalu tim menguji registry, restore, akses lintas role, logout dan kembali di emulator.
