# Bukti pengujian Android 5.1

Hasil per metode disalin dari XML Gradle yang ditimpa setiap eksekusi. Tidak ada log perangkat, kredensial atau data pribadi. Fixture demo berjalan pada Medium_Phone Android 15 API 35 dengan AVD read-only. Kolom waktu memakai detik dari runner.

## Unit dan lint

```text
com.fantasticefive.calma.core.designsystem.DesignSystemTest 4 fail=0 err=0 skip=0
com.fantasticefive.calma.core.preferences.PreferencesTest 5 fail=0 err=0 skip=0
com.fantasticefive.calma.feature.auth.data.DemoAuthTest 5 fail=0 err=0 skip=0
com.fantasticefive.calma.feature.auth.data.OnlineAuthTest 9 fail=0 err=0 skip=0
com.fantasticefive.calma.feature.baseline.ui.BaselineViewModelTest 2 fail=0 err=0 skip=0
com.fantasticefive.calma.navigation.RouteContractTest 1 fail=0 err=0 skip=0
1 Warning, GradleDependency
4 Warning, NewerVersionAvailable
1 Warning, VectorPath
1 Warning, IconDensities
3 Warning, IconDuplicates
1 Warning, IconMissingDensityFolder
```

## Instrumentasi

Putaran awal pada 2026-12-30T08:58:04 mencatat 17 lulus dan 1 gagal. Perpindahan ke PendingConsent memicu IllegalStateException pada addObserver karena UI navigasi dijalankan di luar main thread. Rule Activity Compose v1 memakai UnconfinedTestDispatcher. Koreksi pengujian Activity memakai v2 dengan StandardTestDispatcher agar kerja UI diantrekan. Tidak ada pelonggaran guard atau pengabaian tes. Waktu putaran sesudah koreksi mengikuti XML 2026-12-30T09:25:11.

| Kelas | Metode | Awal · detik | Sesudah · detik |
|---|---|---|---|
| PreferenceDeviceTest | realFilesReopenAndCorruption | Lulus · 0.472 | Lulus · 0.460 |
| PreferenceDeviceTest | sessionAndPreferences | Lulus · 6.135 | Lulus · 7.335 |
| ShowcaseEvidenceTest | demoComponents | Lulus · 4.447 | Lulus · 3.640 |
| VisualEvidenceTest | foundationScreens | Gagal · 6.288 | Lulus · 16.109 |
| BaselineRegressionTest | infoToggleStillWorks | Lulus · 1.805 | Lulus · 1.668 |
| DesignSystemUiTest | inputSelectionAndLoadingStates | Lulus · 2.076 | Lulus · 2.311 |
| DesignSystemUiTest | moodReflowsAtLargeFontAndSupportsSelection | Lulus · 1.311 | Lulus · 1.466 |
| DesignSystemUiTest | allMoodLabelsSelectTheirOwnOption | Lulus · 2.117 | Lulus · 1.841 |
| DesignSystemUiTest | chartExplainsGapsAndEmptyData | Lulus · 1.153 | Lulus · 1.322 |
| DesignSystemUiTest | passwordSliderAndRetryExposeActions | Lulus · 1.393 | Lulus · 1.671 |
| DesignSystemUiTest | moodFacesDifferWithoutBodyColors | Lulus · 1.152 | Lulus · 1.136 |
| DesignSystemUiTest | compactNavbarScalesAndAnnouncesSelectionWithReducedMotion | Lulus · 2.081 | Lulus · 1.651 |
| ShowcaseUiTest | galleryShowsDialogAndSheet | Lulus · 2.240 | Lulus · 1.960 |
| ShowcaseUiTest | rolePickerAndCapsules | Lulus · 2.085 | Lulus · 2.143 |
| AccessFlowTest | threeRolesTabsAndLogout | Lulus · 15.969 | Lulus · 15.262 |
| AccessFlowTest | anonymousHelpAndAccountCreation | Lulus · 6.356 | Lulus · 7.609 |
| AccessFlowTest | validationAndInvalidLoginStayOutsideShell | Lulus · 5.413 | Lulus · 9.203 |
| RestoredSessionTest | restoredSessionSkipsGuestControlsAcrossRecreation | Lulus · 1.390 | Lulus · 1.856 |

## Langkah reproduksi

Gunakan emulator QA sementara tanpa data pengguna. Periksa identitas AVD dan pastikan hanya satu emulator terhubung. Gunakan JBR Android Studio di root repository. Mode demo wajib. Perintah connected dapat melepas APK, jadi pasang kedua APK demo lagi setelahnya untuk uji terpisah.

```powershell
python -X utf8 -B tests/validate_kit.py
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" :app:connectedDebugAndroidTest
$devices=@(adb devices | Select-String '\sdevice$');
if($devices.Count -ne 1 -or $devices[0].Line -notmatch '^emulator-5554\s' -or (adb -e emu avd name | Select-Object -First 1).Trim() -ne 'Medium_Phone'){throw 'AVD mismatch'};
$ErrorActionPreference='Stop';
$app="com.fantasticefive.calma";
$runner="$app.test/$app.DemoRunner";
if (-not (Select-String -Path android/app/build/generated/source/buildConfig/debug/com/fantasticefive/calma/BuildConfig.java -Pattern 'CALMA_MODE = "demo"')) {throw "not demo"};
adb -e install -r android/app/build/outputs/apk/debug/app-debug.apk;
if($LASTEXITCODE){throw 'apk'};
adb -e install -r android/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk;
if($LASTEXITCODE){throw 'test apk'};

adb -e shell am instrument -w -e captureDemo yes -e class "$app.VisualEvidenceTest,$app.ShowcaseEvidenceTest" $runner
adb -e shell am instrument -w -e class "$app.PreferenceDeviceTest#sessionAndPreferences" -e restartStage seed $runner
adb -e shell am force-stop $app
adb -e shell am instrument -w -e class "$app.PreferenceDeviceTest#sessionAndPreferences" -e restartStage restore $runner
```

PNG diambil dari cache QA melalui adb exec-out run-as. Jangan merekam pada perangkat pribadi. Percobaan awal PixelCopy mencapai batas waktu, dialog logout tidak memiliki parent scroll dan beberapa tangkapan UiAutomation mendahului frame yang dituju. Versi akhir memeriksa kestabilan render.
## Verifikasi pemulihan proses

Pada AVD sementara, mode seed lulus 1/1 dalam 4,260 detik. Aplikasi demo dihentikan, ketiadaan PID diperiksa, lalu mode restore lulus 1/1 dalam 6,016 detik. Test menolak PID yang sama. Sesi aktif, preferensi umum dan status tur diperiksa sebelum dan sesudah recreate. Setelah logout, status tur dari pemilik sebelumnya tidak terbaca dan preferensi umum masih aktif. Kondisi ini tidak menyimulasikan LMK atau pemulihan kredensial Supabase.

Validator Kit lulus. Gradle demo selesai dalam 38 detik untuk build, unit test dan lint. Instrumentasi lengkap selesai dalam 98 detik. Pengambilan terpisah 10 gambar sesudah koreksi lulus 2/2 dalam 56,718 detik. Hasil tersebut tidak ditambahkan ke jumlah metode unik.

Pengujian Compose pada lebar efektif 280 dp dengan skala font 1,6 dan reduced motion memverifikasi empat Tab, aksi klik, sasaran minimal 48 × 48 dp serta tepat satu pilihan aktif. Ini simulasi lebar komponen dalam AVD, belum mencakup perangkat fisik kecil. Gestur Back di tepi kiri AVD membawa showcase dari [Explore](visual/gesture-start.png) kembali ke [Home](visual/gesture-return.png). Dump hierarki dari shell tidak tersedia untuk gestur ini. Bukti berdasarkan dua screenshot aktual.

TalkBack 15 terikat, touch exploration aktif dan showcase berada di depan. [Tangkapan fokus](visual/talkback.png) memperlihatkan bingkai hijau pada ikon notifikasi. Pencarian ID fokus melalui dumpsys tidak menghasilkan kecocokan. Pengaturan layanan dipulihkan dan diperiksa kembali. Pelafalan serta urutan fokus lengkap belum diuji. [Explore saat TalkBack aktif](visual/talkback-navbar.png) memperlihatkan tab terpilih, tetapi bingkai fokus tetap pada notifikasi. Injeksi gestur tidak membuktikan perpindahan fokus pembaca layar ke tab.
