# Calma Android

Foundation Phase 3 menggunakan satu aplikasi Compose dengan package `com.fantasticefive.calma`. Buka [panduan navigasi dan akun demo](../docs/NAVIGATION_AUTH_ANDROID.md) untuk login, persetujuan, peran, pengujian dan batas simulasi. Info versi Phase 1 tetap dapat dibuka dari **Tentang Calma** di splash. Ikon launcher memakai path asli dari [logo Kit](../assets/logo-calma-flow.svg).

Untuk Foundation Phase 2, buka [panduan Design System Android](../docs/DESIGN_SYSTEM_ANDROID.md). Gunakan **Calma Showcase** untuk galeri debug dan **Calma** untuk splash atau sesi yang dipulihkan.

## Menjalankan proyek

### Android Studio 2026.2.3

1. Setelah clone, pilih **File → Open** dan buka root repository yang berisi `settings.gradle.kts`, `gradlew.bat`, `android/` dan `docs/`. Contoh di Windows adalah `D:\Calma`. Gunakan tampilan **Project** di panel Project agar dokumen Kit ikut terlihat.
2. Pastikan SDK Manager memiliki Android SDK Platform 37, Build Tools 36.0.0 dan Platform Tools. Gunakan `ANDROID_HOME` atau `sdk.dir` di `local.properties` pada root bila perlu. Biarkan file ini lokal.
3. Buka **File → Settings → Build, Execution, Deployment → Build Tools → Gradle**. Pilih proyek root, gunakan Gradle Wrapper dan Gradle JDK bawaan Studio (JBR 25 pada lingkungan uji). Mesin baru memerlukan jaringan untuk mengunduh Gradle dan dependency.
4. Klik **Sync Project with Gradle Files**. Jika menu berbeda, gunakan **Ctrl+Shift+A** dan cari **Sync Project**. Tunggu sampai sinkronisasi selesai. Periksa panel **Build** jika ada error. Satu proyek Gradle bernama Calma harus memuat `:app` yang menunjuk ke `android/app/`.
5. Pilih **Calma** di toolbar, gunakan varian **debug** dan pilih emulator atau perangkat API 26 ke atas. Klik tombol **Run ▶** atau **Shift+F10**. Konfigurasi bersama ada di [Calma.run.xml](../.run/Calma.run.xml).

### Jika sebelumnya membuka root sebagai proyek Java

- Jika toolbar tetap menampilkan **Add Configuration**, menu Sync hilang atau editor gagal mengenali `libs`, simpan pekerjaan, pilih **File → Close Project**, lalu **Open** folder root Calma dari Welcome Screen. Pilih opsi membuka sebagai proyek Gradle jika ditanya. Tunggu sampai impor dan pengindeksan selesai.
- Jika masih gagal, tutup Android Studio sepenuhnya. Pindahkan folder lokal `.idea` ke lokasi cadangan di luar repository tanpa menimpa cadangan lain. Buka ulang folder Calma agar Android Studio membuat ulang metadata dari Gradle. Simpan cadangan untuk memulihkan preferensi lokal. Jangan menyalin kembali metadata modul lama.

- Bila Android Studio meminta memuat ulang konfigurasi setelah perubahan file proyek, setujui pemuatan ulang. Jika masih muncul tautan lama ke `…/Calma/android`, gunakan **View → Tool Windows → Gradle**, lepaskan hanya tautan lama dengan **Unlink Gradle Project**, lalu buka kembali root **Calma**. Jangan hapus direktori sumber.
- Jika belum terhubung, klik **Link Gradle Project** di panel Gradle dan pilih `build.gradle.kts` di root. Bila panel tidak tersedia, klik kanan file tersebut di Project dan cari **Link Gradle Project**. Sinkronkan ulang. Jangan mengimpor `android/app` terpisah.
- Di **Run → Edit Configurations…**, pilih **Calma** bertipe **Android App**. Pada **General**, pilih modul aplikasi `Calma.app` (dapat ditampilkan sebagai `app`), **Deploy → Default APK**, **Launch → Default Activity**, kemudian **Apply → OK**. Bila konfigurasi bersama belum terbaca, gunakan **+ → Android App**. Abaikan konfigurasi lama yang kosong. Jika daftar masih hanya berisi *no module*, periksa kegagalan sinkronisasi di panel Build sebelum membuat konfigurasi lain.

### Verifikasi dari PowerShell

Jalankan dari root repository. Variabel Java ini hanya berlaku pada sesi terminal tersebut. Sesuaikan lokasi Studio bila berbeda.

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat projects :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

APK debug berada di `android/app/build/outputs/apk/debug/app-debug.apk`. Periksa JUnit di `android/app/build/reports/tests/testDebugUnitTest/index.html` dan lint di `android/app/build/reports/lint-results-debug.html`.

Untuk uji cepat pada satu emulator yang sudah aktif, jalankan dari folder yang sama. Jika ada beberapa perangkat, tambahkan `-s <serial>` setelah `adb`.

```powershell
adb devices -l
adb install -r .\android\app\build\outputs\apk\debug\app-debug.apk
adb shell am start -W -n com.fantasticefive.calma/.MainActivity
```

Dari splash, QA membuka **Tentang Calma**, mengetuk **Info aplikasi**, mencocokkan teks versi dengan `versionName`, lalu mengetuk **Tutup info**. Pastikan layar awal kembali tanpa crash.

## Struktur aktual

| Lokasi dari root | Tanggung jawab |
| --- | --- |
| `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties` | Repositori dependency, plugin dan konfigurasi build |
| `gradle/libs.versions.toml`, `gradle/wrapper/`, `gradlew`, `gradlew.bat` | Version Catalog dan Gradle Wrapper |
| `android/app/build.gradle.kts` | Modul tunggal, SDK, versi aplikasi dan dependency |
| `android/app/src/main/AndroidManifest.xml`, `android/app/src/main/res/` | Launcher, ikon adaptif dan teks |
| `android/app/src/main/kotlin/com/fantasticefive/calma/MainActivity.kt` | Menyediakan repository melalui konstruktor ViewModel dan mengamati state sesuai lifecycle |
| `…/feature/baseline/data/AppInfoRepository.kt` | Kontrak data dan implementasi lokal berbasis BuildConfig |
| `…/feature/baseline/ui/` | BaselineViewModel, BaselineUiState dan BaselineScreen |
| `android/app/src/test/kotlin/com/fantasticefive/calma/feature/baseline/ui/` | Unit test JVM dengan implementasi repository untuk pengujian |

Developer menempatkan data dan UI per fitur. Composable menerima state dan callback. ViewModel memproses event dan mengekspos StateFlow read-only. Tambahkan use case jika kompleksitas domain memerlukannya. Koordinasikan perubahan pada Activity, Gradle dan resource bersama.

## Toolchain dan dependency

- Android Studio 2026.2.3, JBR 25, target bytecode Java 17. Gradle 9.6.0 dengan AGP 9.4.1 dan Kotlin bawaan AGP. [Checksum resmi Gradle](https://gradle.org/release-checksums/).
- minSdk 26, compileSdk dan targetSdk 37. Versi aplikasi 0.1.0, versionCode 1.
- Plugin Compose Compiler 2.3.21, Compose BOM 2026.09.00 dengan UI 1.12.1 serta Material 3 1.4.0.
- Activity Compose 1.13.0, Lifecycle Runtime Compose dan ViewModel Compose 2.11.0, Coroutines Core 1.10.2, JUnit 4.13.2. Sumber versi ada di [Version Catalog](../gradle/libs.versions.toml).

## Design System Android

Package `com.fantasticefive.calma.core.designsystem` berada di `app/src/main/kotlin`. Komponen menerima state dan callback dari pemanggil. Contoh tiga peran, Compose Preview dan Activity galeri berada di `app/src/debug`. Tes komponen ada di `app/src/test` dan `app/src/androidTest`. Versi Compose mengikuti BOM yang sama untuk semua varian. Lihat [konfigurasi showcase](../.run/Calma%20Showcase.run.xml) dan [hasil verifikasi Phase 2](../docs/DESIGN_SYSTEM_ANDROID.md#verifikasi).

Navigation Compose 2.9.8, Kotlin Serialization 2.3.21 dan kotlinx.serialization JSON 1.9.0 mendukung rute dan penyimpanan sesi demo.

## Review bersama

Empat developer dan satu QA/Software Tester mengikuti [AGENTS.md](../AGENTS.md). Fitur paralel menunggu keberhasilan build, pengujian dan review bersama. Tim menangani aktivitas Git secara manual. Design System, navigasi role, autentikasi, backend, SPKK, AI dan desktop berada di luar Phase 1.

## Arsip verifikasi Phase 1 pada 26 Desember 2026

| Pemeriksaan | Hasil |
| --- | --- |
| Konfigurasi Gradle dan APK debug | Berhasil dengan Wrapper dan JBR 25. Build akhir menggunakan cache lokal dengan `--offline --max-workers=2`. |
| Unit test JVM | 2 lulus, 0 gagal, 0 dilewati. Diperiksa dari XML JUnit. |
| Lint debug | 0 error, 10 peringatan. Delapan saran versi, satu DataExtractionRules dan satu MonochromeLauncherIcon. Tidak ada aturan lint yang dimatikan. |
| Uji perangkat | APK terpasang pada AVD Medium_Phone API 35 x86_64. Cold start sukses dan MainActivity aktif. UI menampilkan Calma, membuka Versi 0.1.0 dan menutupnya kembali. AVD dijalankan sementara tanpa menyimpan snapshot. |
| Validator Kit | Lulus dengan 57 rute, 51 fixture skor, 9 fixture aturan dan 45 operasi API. |
| Gradle Wrapper | SHA-256 JAR lokal cocok dengan daftar resmi Gradle 9.6.0. Checksum distribusi dipasang dalam wrapper properties. |

Dua eksekusi Gradle awal bertumpang tindih dan gagal saat menulis laporan unit test. Eksekusi ulang dalam satu proses berhasil dengan exit 0. Jalankan satu proses verifikasi per working tree.

### Batas verifikasi

Setelah pemindahan konfigurasi, verifikasi dari root menampilkan `Root project 'Calma'` di `D:\Calma` dan `:app` di `android/app`. Perintah `.\gradlew.bat --console=plain --offline --max-workers=2 projects :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` berhasil dengan 54 tugas dijalankan, dua tes lulus dan lint 0 error serta 10 peringatan. Mode offline memerlukan cache lengkap.

Sinkronisasi IDE lama untuk `android/` berakhir dengan `Gradle sync cancelled`. Setelah impor ulang, tim mengonfirmasi aplikasi berhasil dijalankan dari workspace root melalui Android Studio pada emulator API 35. Hasil uji emulator di atas berasal dari bootstrap awal. Gradle otomatis memuat [gradle/libs.versions.toml](../gradle/libs.versions.toml) sebagai `libs`. Hindari mendaftarkan katalog itu dua kali. Lihat [dokumentasi Gradle](https://docs.gradle.org/current/userguide/version_catalogs.html), [sinkronisasi Android Studio](https://developer.android.com/build#sync-files) dan [konfigurasi Run](https://developer.android.com/studio/run/rundebugconfig).

Pada Phase 1 belum ada pengujian pada perangkat fisik, API 26 atau API 37, pengujian UI instrumentasi otomatis maupun build rilis. Evaluasi aturan ekstraksi data sebelum penyimpanan privat ditambahkan dan tinjau ikon monokrom bersama desain.
