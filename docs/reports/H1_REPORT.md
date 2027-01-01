# H1 — Home dan navigasi mahasiswa

Branch `feat/student-core`, baseline awal bersih `be8165e`. Home menggunakan host mahasiswa yang sudah dijaga sesi dan role. Callback Home membuka tujuan registry melalui Actions.open. Tidak ada kontrak route atau dependensi baru.

## Perubahan

- `feature/student/StudentHome.kt` (di paket utama Calma): greeting, tanggal, hero LUMI, lima mood, akses cepat, Ruang Jeda, perkembangan dan Diary. Aruna, tanggal contoh, katalog editorial dan grafik contoh hanya tampil dalam mode demo. Di mode online greeting memakai waktu lokal tanpa mengungkap ID akun; katalog dan grafik menampilkan keadaan kosong.
- `navigation/ShellPage.kt`: pasang Home pada route mahasiswa dengan top bar, gradient Ocean Mist, tombol bantuan dan capsule Home–Mind–Explore–Space yang sudah tersedia.
- `android/app/src/main/res/drawable-nodpi/home_{screening,diary,care,video,article,audio}.png`: enam aset Home dari Figma.
- `StudentHomeTest.kt` pada paket instrumentasi navigation: fixture sesi mahasiswa, navigasi check-in, Diary, Care, Mind, kembali ke Home serta capture opsional. [Screenshot emulator demo](evidence/h1/home-demo.png).

## Perbandingan desain

Acuan: [Home](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27352) dan [navbar](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=353-10417). Susunan greeting, hero, mood, empat pintasan, editorial dan capsule mengikuti frame. Implementasi memakai font, komponen, ikon mood, bentuk dan warna Ocean Mist dari baseline. Label Demo/Home ditambahkan di baris tanggal agar contoh sintetis jelas. Tinggi konten mengikuti font dan viewport Android. Kesesuaian piksel, font besar, dan seluruh ukuran layar belum diukur.

## Hasil aktual

| Validasi mode demo | Hasil |
|---|---|
| Gradle :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest --tests "*RouteContractTest" | Build berhasil, 1 unit test lulus |
| DemoRunner pada emulator-5554, StudentHomeTest dan AccessFlowTest#threeRolesTabsAndLogout | 2 lulus dalam 33,864 detik. Mencakup entry check-in, Diary, Care, Skrining, kembali, tab dan logout tiga role. |
| Bukti gambar | PNG aktual 506.637 byte, diambil melalui UiAutomation pada aplikasi demo. |

Pintasan Skrining menuju Mind, kelima mood menuju Daily Check-in, serta Explore dan Lihat semua menuju katalog yang tersedia. Pemilihan mood tidak merekam jawaban. H1 menyediakan pintu masuk ke shell tujuan. Konten editorial demo hanya dapat digeser; pemutaran konten dan data riwayat personal menunggu implementasi modul pemilik. Tidak ada pengujian cloud atau full regression. Checkpoint review H1.
