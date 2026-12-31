# Calma · Audit visual Android 5.1

[Desain aktif](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma) · [Laporan](../../../PHASE_05_1_REPORT.md)

## Perbandingan

Klik gambar untuk membuka PNG pada ukuran aslinya. Kolom tengah memakai APK sebelum perubahan visual. Kolom kanan memakai APK setelah koreksi. Keduanya memakai fixture sintetis dan AVD yang sama. Layar Home dan staf adalah shell. Galeri debug memperagakan komponen tanpa menandakan ketersediaan layanan.

| Acuan Figma | Android sebelum | Android sesudah |
|---|---|---|
| [Splash · 350:27207](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27207)<br>[![Figma Splash](figma/splash.png)](figma/splash.png) | [![Sebelum Splash](before/splash.png)](before/splash.png) | [![Sesudah Splash](after/splash.png)](after/splash.png) |
| [Onboarding awal · 350:27219](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27219)<br>[![Figma Onboarding awal](figma/welcome.png)](figma/welcome.png) | [![Sebelum Onboarding awal](before/welcome.png)](before/welcome.png) | [![Sesudah Onboarding awal](after/welcome.png)](after/welcome.png) |
| [Masuk · 350:27239](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27239)<br>[![Figma Masuk](figma/login.png)](figma/login.png) | [![Sebelum Masuk](before/login.png)](before/login.png) | [![Sesudah Masuk](after/login.png)](after/login.png) |
| [Home mahasiswa · 350:27352](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27352)<br>[![Figma Home mahasiswa](figma/home.png)](figma/home.png) | [![Sebelum Home mahasiswa](before/home.png)](before/home.png) | [![Sesudah Home mahasiswa](after/home.png)](after/home.png) |
| [Tab Explore aktif · 353:10417](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=353-10417)<br>[![Figma Tab Explore aktif](figma/navbar.png)](figma/navbar.png) | [![Sebelum Tab Explore aktif](before/navbar.png)](before/navbar.png) | [![Sesudah Tab Explore aktif](after/navbar.png)](after/navbar.png) |
| [Dashboard psikolog · 366:15533](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-15533)<br>[![Figma Dashboard psikolog](figma/psych.png)](figma/psych.png) | [![Sebelum Dashboard psikolog](before/psych.png)](before/psych.png) | [![Sesudah Dashboard psikolog](after/psych.png)](after/psych.png) |
| [Dashboard administrator · 366:25099](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-25099)<br>[![Figma Dashboard administrator](figma/admin.png)](figma/admin.png) | [![Sebelum Dashboard administrator](before/admin.png)](before/admin.png) | [![Sesudah Dashboard administrator](after/admin.png)](after/admin.png) |
| [Contoh Home di showcase · 350:27352](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27352)<br>[![Figma Contoh Home di showcase](figma/home.png)](figma/home.png) | [![Sebelum Contoh Home di showcase](before/showcase.png)](before/showcase.png) | [![Sesudah Contoh Home di showcase](after/showcase.png)](after/showcase.png) |
| [Galeri komponen · 350:26834](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-26834)<br>[![Figma Galeri komponen](figma/system.png)](figma/system.png) | [![Sebelum Galeri komponen](before/system.png)](before/system.png) | [![Sesudah Galeri komponen](after/system.png)](after/system.png) |
| [Dialog showcase · 350:26834](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-26834)<br>[![Figma Dialog showcase](figma/system.png)](figma/system.png) | [![Sebelum Dialog showcase](before/dialog.png)](before/dialog.png) | [![Sesudah Dialog showcase](after/dialog.png)](after/dialog.png) |

## Metode dan toleransi

- Figma MCP memberikan frame ponsel 390 × 844. Android memakai Medium_Phone API 35, 1080 × 2400 px pada 420 dpi, sekitar 411 × 914 dp, skala font 1,0. Navbar Figma adalah potongan komponen. Bandingkan area bawah Explore. Design System adalah papan contoh. Gunakan area tombol, field, kartu dan LUMI untuk membandingkan showcase, bukan susunan papan secara keseluruhan.
- APK demo menjalankan Activity sesungguhnya. UiAutomation merekam layar setelah idle dan dua frame stabil. Galeri memiliki progress indeterminate sehingga pemeriksaan stabilitas berlaku pada area header. Pengambilan hanya aktif dengan argumen captureDemo di AVD khusus. Jangan aktifkan pada perangkat pribadi.
- Acuan ukuran adalah dp pada skala normal, teks dalam sp. Lebar konten mengikuti inset dan gutter. Selisih pembulatan 1 dp dan pergeseran baseline teks 2 sp adalah toleransi review yang diusulkan. Jangan membandingkan posisi absolut jam, status bar, gesture bar atau bingkai perangkat. Font besar boleh membungkus dan menambah tinggi. Perbedaan rasterisasi, clipping, blur dan shadow Android perlu peninjauan visual.
- MATCH menyatakan kesesuaian atribut yang diperiksa. PARTIAL berarti sebagian komponen selaras, ada deviasi atau bukti belum lengkap. MISMATCH menandai perbedaan tampilan yang terlihat. NOT IMPLEMENTED menandai isi produk di luar fondasi. Tidak ada klaim kesamaan seluruh piksel.

## Matriks review

| Atribut | Status | Bukti dan batas |
|---|---|---|
| Palet Ocean Mist | MATCH | Primary #326C83, ink #243F4B, mist #A4CCE8, putih, soft #E6F2FA, breeze #A9C8D4, cream #FFFCF6, border #D0E1E7, danger #A23C3B, green #276753. Warna kartu dan lima mood juga diuji terhadap Kit. |
| Token tambahan | PARTIAL | Muted #536F7B, selected #D9EBF6, infoSurface #DCEBF0 dan workspace #F4F8FA sesuai konteks pemakaian. Variasi feedback error, success, warning dan disabled belum mempunyai pasangan untuk semua state. |
| Gradasi Home | MATCH | Vertikal #A4CCE8 0%, #E6F2FA 25%, putih 72–100%. Sebelumnya 26% dan 67%. |
| Akses | MATCH | Splash, onboarding, masuk, daftar, reset dan consent memakai soft 0% ke putih 30–100%. |
| Mind dan bantuan | MATCH | #F2F9FC ke putih pada 26%. Latar percakapan LUMI berakhir putih di 100%. |
| Explore dan Space | MATCH | Transformasi diagonal ternormalisasi dari Figma. Explore soft, putih, putih, soft pada 0/32/78/100%. Space soft, putih, pale pada 0/42/100%. Kesesuaian stop diperiksa dari kode. |
| Latar staf | MATCH | Psikolog soft 0–26% ke putih 67–100%. Admin memakai #DBEAF4 ke #F4F8FA sepanjang 170 dp lalu warna workspace. |
| Tipografi | PARTIAL | Plus Jakarta Sans, judul mahasiswa dan psikolog 27/39 bold, admin 24, hero Home 19/25 dan 13/17. Pemenggalan, font metrics dan panjang teks berbeda. |
| Splash dan merek | PARTIAL | Kotak 112, radius 35, wordmark 153, Menyapa 145. Label demo, info dan bantuan dipertahankan. |
| Kartu dan elevation | PARTIAL | Primary #F8FCFF, secondary #F3F9FC, border #D9E8F1. Radius dasar 12, hero Home 20, bayangan ink 8% offset 4 blur 14. Layout memakai tinggi adaptif. |
| CTA dan input | PARTIAL | Tinggi minimum CTA 52, radius 16 pada frame. Field akses radius 12, label luar, body 14/20. Aksi lihat sandi dan pesan demo tetap tersedia. |
| Dialog | PARTIAL | Dialog dan panel diuji di galeri. Papan desain tidak memberikan pasangan persis untuk dialog galeri. |
| Floating capsule | PARTIAL | Empat tab dengan sel minimum 55 dp, inset 6/5, jarak 4, indikator radius 24, teks 11/20 regular. Explore berlapis putih solid. Home, Mind dan Space putih 88%, border putih 95%, shadow ink 13% offset 5 blur 18. Blur latar 9 dp mengikuti nilai CSS MCP, efek Figma radius 18. API di bawah 31 memakai fallback tanpa blur. |
| Tab staf | PARTIAL | Tiga tujuan per role, label 11/15 semibold, admin dengan indikator primary dan tinggi sel 52. Jumlah dan nama tujuan mengikuti kontrak aplikasi. |
| Header admin | MISMATCH | Desain memakai wordmark kecil dan ADMIN. Aplikasi mempertahankan akses profil untuk pengaturan dan logout. |
| Logo, ikon dan LUMI | PARTIAL | Aset asli Kit dan ikon Explore dari Figma. Menyapa terlihat pada splash dan Home. Sumber dua belas ekspresi diperiksa. Tidak ada perbandingan piksel tiap ekspresi. |
| Mood | PARTIAL | Lima label tetap dapat dipilih, warna #F08085, #F5A15C, #E9BE48, #66C5A1 dan #69A5F1. Kemiringan dua ekspresi pertama −7° dan +8°. Detail wajah tambahan dari baseline dipertahankan untuk diferensiasi nonwarna. |
| Gerak | PARTIAL | Transisi dan respons tekan mempertahankan timing aplikasi saat tidak ada spesifikasi durasi pada frame. Reduced motion meniadakan gerak yang dikendalikan token aplikasi. |
| Home, Explore, dashboard staf | NOT IMPLEMENTED | Personalisasi, daftar kasus, konten media, metrik dan antrean operasional tidak dibuat. Screenshot shell menunjukkan batas ini. |
| Layar sempit dan reduced motion | PARTIAL | Lebar komponen 280 dp pada font 1,6×, keempat tab terlihat dengan sasaran klik minimal 48 dp. Pemilihan eksklusif dan preferensi gerak lulus. Perangkat fisik belum diuji. |
| Gestur Back | MATCH | Android 15, navigasi gestur. Swipe dari sisi kiri mengembalikan showcase Explore ke Home. |
| TalkBack 15 | PARTIAL | TalkBack 15 terikat, touch exploration aktif dan showcase berada di depan. [Tangkapan fokus](talkback.png) memperlihatkan bingkai hijau pada ikon notifikasi. Pencarian ID fokus melalui dumpsys tidak menghasilkan kecocokan. Pengaturan layanan dipulihkan dan diperiksa kembali. Pelafalan serta urutan fokus lengkap belum diuji. [Explore saat TalkBack aktif](talkback-navbar.png) memperlihatkan tab terpilih, tetapi bingkai fokus tetap pada notifikasi. Injeksi gestur tidak membuktikan perpindahan fokus pembaca layar ke tab. |

| [Sebelum gestur](gesture-start.png) | [Sesudah gestur](gesture-return.png) |
|---|---|
| ![Explore terpilih](gesture-start.png) | ![Home terpilih](gesture-return.png) |
