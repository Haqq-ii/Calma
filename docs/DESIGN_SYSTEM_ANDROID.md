# Ocean Mist untuk Android

Foundation Phase 2 memberi empat developer satu pustaka UI bersama di modul `:app` dan satu galeri untuk review bersama QA. Semua data contoh bersifat sintetis. Pilihan peran hanya mengubah pratinjau lokal. Aplikasi tetap membuka layar dasar Calma lewat launcher.

## Buka showcase

1. Buka root repository di Android Studio 2026.2.3. Ikuti [panduan SDK dan Gradle](../android/README.md) lalu pilih **Sync Project with Gradle Files**.
2. Pada **Build Variants** gunakan **debug** untuk **app**. Pilih **Calma Showcase** di toolbar, pilih emulator, lalu tekan **Shift+F10**. Untuk kembali ke baseline, pilih **Calma** lalu jalankan lagi.
3. Jika konfigurasi bersama belum terbaca, buka **Run → Edit Configurations → + → Android App**. Pilih modul **Calma.app**, **Default APK**, **Launch → Specified Activity** dan `com.fantasticefive.calma.showcase.ShowcaseActivity`. Alternatif setelah APK debug terpasang adalah `adb shell am start -W -n com.fantasticefive.calma/.showcase.ShowcaseActivity`.
4. Ketuk LUMI, pilih mood lalu coba empat tab mahasiswa atau tiga tab staf. Buka **Profil** di kanan atas atau **Ganti peran contoh** untuk beralih peran. Gunakan **Galeri komponen** untuk mencoba input, dialog, panel, status, grafik, ekspresi, palet dan tipografi. Gunakan teks rekaan untuk semua input.
5. Untuk Compose Preview, buka file di `src/debug` dalam mode **Split** atau **Design** lalu **Build & Refresh**. Ada contoh mahasiswa 390 dp dan 320 dp pada skala font 1,6, psikolog 800 dp, administrator 390 dp serta kontrol 360 dp.

## Struktur dan komponen

Package `com.fantasticefive.calma.core.designsystem` ada di [sumber utama](../android/app/src/main/kotlin/com/fantasticefive/calma/core/designsystem/). Gunakan state dari ViewModel dan teruskan callback dari layar. Komponen visual tidak memanggil repository atau menyimpulkan status klinis.

| Berkas | API dan penggunaan |
| --- | --- |
| CalmaTheme.kt | `CalmaTheme`, `OceanBackground`, `Ocean`, `Space`, `Corners`, `CalmMotion`, `CalmaRole` |
| Controls.kt | `CalmaButton` dengan `Primary`, `Secondary` atau `Outlined`, `CalmaIconButton`, `CalmaTextField`, `CalmaSearchField`, `CalmaPasswordField`, `CalmaCheckbox`, `CalmaRadioButton`, `CalmaChip` dan `CalmaSlider` |
| Lumi.kt | `CalmaLogo`, `Lumi`, `LumiExpression`, `Mood` dan `MoodSelector` |
| Surfaces.kt | `CalmaCard` dengan varian Primary, Secondary, Workspace dan Hero. `ClinicalInfoCard`, `CalmaFeedback`, `CalmaProgress`, `LoadingState`, `EmptyState`, `ErrorState`, `CalmaSnackbarHost`, `CalmaDialog` dan `CalmaBottomSheet` |
| Navigation.kt | `CalmaTopBar`, `CalmaCapsuleLayout`, `CalmaCapsule` dan `CapsuleItem`. Pilih anggota `role.tabs` dan gunakan padding bawah yang disediakan untuk konten gulir |
| MoodChart.kt | `MoodChart` dan `MoodDay` untuk skala ordinal 1–5 dengan deskripsi tiap hari dan tampilan kosong |

Teks bersama berada di [design_system.xml](../android/app/src/main/res/values/design_system.xml). [ShowcaseActivity dan ComponentGallery](../android/app/src/debug/kotlin/com/fantasticefive/calma/showcase/) serta [manifest galeri](../android/app/src/debug/AndroidManifest.xml) hanya tersedia pada debug. Tooling Preview dan manifest Compose Test juga dibatasi ke debug. Runner dan dependensi instrumentasi mengikuti [Version Catalog](../gradle/libs.versions.toml).

## Contoh pemakaian

Pasang `CalmaTheme` sekali di root Activity. Contoh berikut menerima state dan event dengan tipe yang dapat dipakai layar Compose.

```kotlin
@Composable
fun MoodExample(
    selected: Mood?,
    onSelect: (Mood) -> Unit,
    busy: Boolean,
    onContinue: () -> Unit,
) {
    CalmaCard {
        Text("Bagaimana perasaanmu hari ini?", style = MaterialTheme.typography.titleLarge)
        Lumi(LumiExpression.Menyapa)
        MoodSelector(selected, onSelect, enabled = !busy)
        CalmaButton(
            "Lanjutkan", onContinue, Modifier.fillMaxWidth(),
            enabled = selected != null, loading = busy,
        )
    }
}
```

Kirim satu slot untuk setiap hari secara kronologis. Gunakan `null` pada hari tanpa catatan agar garis terputus. Daftar kosong atau seluruhnya kosong memunculkan pesan. Gunakan label hari singkat. Jangan menjumlahkan nilai mood dengan skor instrumen.

```kotlin
MoodChart("Mood harian", listOf(
    MoodDay("Sen", Mood.Good), MoodDay("Sel", null), MoodDay("Rab", Mood.Neutral),
))
ClinicalInfoCard("Permintaan konsultasi", "Contoh simulasi", ReviewStatus.Pending)
```

`ReviewStatus.Pending` dan `Reviewed` menjelaskan proses tinjauan saja. Gunakan `FeedbackTone.Information`, `Success`, `Warning` atau `Error` untuk pesan yang dilengkapi label. Layar pemanggil mengendalikan retry, snackbar, penutupan panel serta validasi input. Berikan deskripsi aksi pada setiap tombol ikon dan kelompokkan radio dengan `selectableGroup()`.

## Token dan interaksi

- [Token Kit](../assets/design-tokens.json) menjadi acuan 18 warna. Backdrop Home memakai mist → soft pada 25% → putih pada 72%. Akses memudar ke putih pada 30%, Mind dari pale pada 26%. Explore dan Space mengikuti transformasi diagonal Figma. Psikolog mempertahankan soft pada 26% dan putih pada 67%. Administrator memakai gradasi pendek ke workspace #F4F8FA dengan kartu putih.
- Primary #326C83, ink #243F4B, secondary #536F7B, surface #FFFFFF, border #D0E1E7. Kartu utama #F8FCFF dan sekunder #F3F9FC menggunakan garis #D9E8F1. Bayangan utama memakai offset 0/4 dp, blur 14 dp dan primary 8% sesuai [spesifikasi Kit](DESIGN_SYSTEM.md). Pada sampel Figma warna bayangan menggunakan ink. Kartu sekunder tanpa bayangan.
- Plus Jakarta Sans lokal memakai bobot 400, 500, 600 dan 700. Body 12–16 sp, label 11–15 sp, title 15–18 sp dan headline 20–27 sp. Gunakan `MaterialTheme.typography`. Skala jarak 4/8/12/16/24/32 dp, margin showcase 20 dp, sudut 12/14/16/20/22 dp atau kapsul, ikon 22–24 dp dan sasaran sentuh minimum 48 dp.
- Lebar konten contoh maksimum 720 dp dan kapsul maksimum 480 dp. Mood menyesuaikan lebar serta skala teks ke 5, 3, 2 atau 1 kolom. Grafik dapat digulir horizontal. Explore memakai putih solid. Kapsul mahasiswa lainnya dan psikolog menggunakan permukaan putih 88% dengan blur latar 9 dp mulai API 31. API 26–30 mempertahankan warna transparan tanpa blur. Administrator memakai permukaan solid dan tab aktif primary.
- Tombol dan tab merespons selama 160 ms. Berikan `onTap` opsional pada `Lumi` untuk reaksi singkat 260 ms. Gunakan `CalmaTheme(reducedMotion = true)` untuk menonaktifkan skala, pergantian ekspresi dan transisi warna kustom serta menampilkan indikator tunggu statis. Animasi internal Material tetap mengikuti pengaturan sistem.

Tinjau [bukti dan matriks 5.1](reports/evidence/phase_05_1/visual/README.md). Pengaturan Kurangi animasi di profil bertahan setelah logout. Sistem yang menonaktifkan animator tetap dipatuhi. Showcase memiliki kontrol lokal untuk peragaan.

## Figma dan aset

Acuan aktif [indeks 5.0-D](FIGMA_SCREEN_INDEX.md). Kapsul mahasiswa memakai urutan Home, Mind, Explore, Space. Ikon Explore menggunakan BookOpen dari node 353:10437 pada kapsul 353:10417, dikonversi ke VectorDrawable lokal nav_explore.xml. Manifest aset awal mencatat ekspor lama.

### Bukti historis sebelum konsolidasi Figma

Pemeriksaan indeks Android mencocokkan ID, nama dan ukuran 244 frame dari [mahasiswa](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=182-5490) (173), [psikolog](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=43-3) (56) dan [administrator](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1586) (15). Rujukan visual utama ialah [papan sistem desain](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=182-5546), [M01](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=182-5982), [P01](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=52-2) dan [AM01](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=264-1637).

| Sumber | Integrasi di `android/app/src/main` |
| --- | --- |
| [Manifest Kit](../assets/ASSET_MANIFEST.json) | `res/drawable-xhdpi` berisi 23 PNG asli untuk logo, 12 ekspresi, lima mood, dua ikon header dan tiga ikon mahasiswa. Gambar referensi layar tidak dijadikan UI |
| Figma aktif | `res/drawable` berisi VectorDrawable dari geometri SVG transparan. Wordmark 182:5991, Dashboard–Pasien–Jadwal 64:2703, 64:2709, 64:2713 dan Dashboard–Pengguna–Kelola 264:1589, 264:1593, 264:1598 |
| [Plus Jakarta Sans dari Google Fonts](https://github.com/google/fonts/tree/main/ofl/plusjakartasans) | `res/font/plus_jakarta_sans.ttf` dan [lisensi SIL OFL 1.1](../android/app/src/main/assets/licenses/PlusJakartaSans-OFL.txt) disertakan secara lokal |

Pertahankan pemetaan masing-masing nama ekspresi. Kit memuat tiga kelompok PNG identik secara biner, yaitu **Beristirahat, Menemani, Mengantuk**, **Menyapa, Merayakan** dan **Disentuh, Mendengarkan, Merenung, Netral, Optimis**. Karena itu, beberapa pilihan menghasilkan gambar yang sama. Tetap gunakan label semantik dan tunggu aset resmi bila tim memerlukan perbedaan visual.

### Ekspresi pemilih mood Android · Phase 2.1

Gunakan `MoodSelector` agar wajah, label dan status terpilih selalu tampil bersama. Pada [pemilih Home di Figma](https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-27374), tiga mood pertama berbagi bentuk mata tegak dan dua terakhir berbagi lengkung mata. SVG dan PNG Kit menyimpan gambar dasar tanpa rotasi induknya.

[MoodIcon](../android/app/src/main/kotlin/com/fantasticefive/calma/core/designsystem/Lumi.kt) menampilkan PNG asli selebar 32 dp pada 5.1, memulihkan kemiringan dua pilihan pertama dan menambahkan garis wajah khusus Android dengan warna ink. Koordinat mengikuti viewBox SVG Kit. Jika aset diperbarui, periksa agar rotasi dan garis wajah tidak diterapkan dua kali.

| Pilihan | Rincian visual |
| --- | --- |
| Sangat berat | Sedih, pangkal alis terangkat dan mulut melengkung ke bawah, −7° |
| Kurang baik | Murung, alis rendah dan mulut pendek hampir datar, +8° |
| Biasa saja | Netral, mata tegak asli |
| Baik | Senyum lembut di bawah mata melengkung |
| Sangat baik | Senyum lebar terbuka di bawah mata melengkung |

Perubahan ini terbatas pada pilihan mood. Aset Kit, Figma, dua belas ekspresi umum LUMI dan nilai mood 1–5 tetap sama. Tes instrumentasi membandingkan garis gelap setiap pasangan ikon tanpa warna tubuh atau label. QA tetap perlu menilai apakah emosi terbaca pada ukuran sebenarnya.

## Verifikasi historis sebelum 5.1

Jalankan dari root di PowerShell setelah SDK dan JDK siap. Jalankan uji instrumentasi dengan emulator aktif.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease :app:assembleDebugAndroidTest --continue --max-workers=2
.\gradlew.bat :app:connectedDebugAndroidTest
python -B -X utf8 tests/validate_kit.py
```

Hasil lokal pada 26 Desember 2026 dari workspace root dengan Gradle Android Studio dan AVD API 35.

| Pemeriksaan | Hasil |
| --- | --- |
| Gradle Sync, assembleDebug, assembleRelease dan assembleDebugAndroidTest | Berhasil. APK release belum ditandatangani |
| Unit test JVM | 6 lulus, 0 gagal, 0 dilewati. Dua tes baseline dan empat [tes sistem desain](../android/app/src/test/kotlin/com/fantasticefive/calma/core/designsystem/DesignSystemTest.kt) memeriksa palet, beberapa pasangan kontras teks ≥ 4,5, target sentuh, tren dan tab |
| [Compose UI](../android/app/src/androidTest/kotlin/com/fantasticefive/calma/core/designsystem/DesignSystemUiTest.kt) | 7 lulus pada API 35. Pencarian, pilihan, loading dan disabled, kata sandi, slider, retry, mood 300 dp pada font 1,6, grafik, tiga peran, dialog, panel serta buka/tutup Info aplikasi. Pada iterasi pertama judul dan tab Mind sama-sama cocok dengan selector. Tes kini juga mencocokkan peran tab |
| Lint debug | 0 error dan 14 peringatan. Tujuh saran versi, satu DataExtractionRules, tiga kelompok PNG identik, dua peringatan cakupan density dan satu path panjang pada wordmark. Geometri asli dipertahankan. Tinjau aturan transfer data sebelum menambahkan penyimpanan privat |
| Isi APK | Manifest dan DEX memuat showcase di debug serta bebas dari Activity dan package showcase di release. Lisensi font ada di kedua APK. Semua 23 PNG cocok byte demi byte dengan Kit, tujuh XML vektor dapat dibaca |
| Validator Kit | Lulus untuk 57 rute, 51 fixture skor, 9 fixture aturan dan 45 operasi API. Pemeriksaan ini tidak memberikan validasi klinis |

Lihat laporan lokal di `android/app/build/reports/` pada `tests/testDebugUnitTest/index.html`, `androidTests/connected/debug/index.html` dan `lint-results-debug.html`.

## Review visual dan batas verifikasi

Android Studio berhasil menjalankan Activity galeri pada emulator API 35. Pemeriksaan tampilan mahasiswa dan psikolog mencakup gradien, keterbacaan judul, ekspresi, kartu, tinggi pilihan mood, grafik dan kapsul. Ekspor PNG tambahan semula membawa latar frame. Setelah beralih ke vektor, ikon psikolog terlihat jelas pada emulator dan ikon admin terlihat di Preview. Compose Preview juga diperiksa pada mahasiswa 320 dp dengan teks 1,6×, admin 390 dp dan psikolog 800 dp. Konten galeri diringkas dan diberi label simulasi. Belum ada pengujian per piksel seluruh frame atau pengukuran performa blur.

Checklist review bersama untuk empat developer dan QA/Software Tester

- [ ] Pilih konfigurasi **Calma Showcase** secara langsung di toolbar setelah clone. Peluncuran otomatis menggunakan Activity yang sama melalui integrasi Studio.
- [ ] Ulangi pemeriksaan pada perangkat fisik, API 26 untuk fallback tanpa blur, API 37, rotasi dan keyboard terbuka. Pastikan konten terakhir dapat digulir melewati kapsul.
- [ ] Aktifkan TalkBack di **Settings → Accessibility** pada emulator. Periksa urutan fokus, status terpilih, error, nilai slider dan hari tanpa catatan. Uji juga skala font maksimum, **Kurangi animasi** dan opsi pengurangan gerakan sistem.
- [ ] Bandingkan contoh dengan frame aktif dan tinjau pemetaan LUMI serta bayangan kartu bersama tim. Persetujuan visual dan keputusan fase berikutnya tetap di tangan tim.
