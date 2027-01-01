# H1.1 — Sapaan mahasiswa dan penyempurnaan visual

Branch `feat/student-core`, baseline `be8165e`, melanjutkan [H1](H1_REPORT.md). **Siap untuk review INT-01 dalam cakupan Home lokal.**

## Perubahan dari H1

- `HomeGreeting.kt`, `StudentHome.kt`, `ShellPage.kt`: Home memakai `FoundationRepository.me()` dan `Profile.display_name` dari sesi mahasiswa aktif. State nama terikat pada akun dan instance login. Profil yang belum tersedia, gagal, tidak cocok atau bernama kosong menghasilkan sapaan netral. Nama tidak disimpan di disk. Fixture Aruna hanya untuk akun demo mahasiswa bawaan.
- Jam lokal perangkat menentukan pagi mulai 05.00, siang 11.00, sore 15.00 dan malam 18.00. Hari dan tanggal memakai format Indonesia di kedua mode.
- `Lumi.kt` dan `StudentHome.kt`: inset label mood khusus Home, spacing internal Ruang Jeda lebih rapat, ikon akses cepat 24 dp. Tiga drawable baru ialah `home_screening_vector.xml`, `home_diary_vector.xml` dan `home_care_vector.xml`; Explore memakai vektor existing. Padding bawah terukur dari layout capsule sudah memadai pada emulator yang diuji.
- Tes: `HomeGreetingTest.kt`, `HomeProfileTest.kt` dan `StudentHomeTest.kt`.

## Bukti

Build demo debug dan APK instrumentasi berhasil. Satu unit test lulus untuk batas waktu, nama kosong dan pergantian tanggal. Dua tes instrumentasi berbeda lulus pada emulator API 35: pergantian Ayu → loading tanpa nama → Bima → gagal tanpa nama, serta scroll melewati navbar dan navigasi Home ke check-in, Diary, Care, Mind dan kembali.

Pada putaran awal, tes navigasi mengharapkan label Home langsung terlihat setelah kembali dari halaman lain meski posisi scroll dipulihkan. Tes kini menggulir ke label sebelum memeriksa visibilitas. Build ulang berhasil dalam 25 detik dan rerun khusus StudentHomeTest lulus dalam 10,42 detik.

[Screenshot aktual Home demo](evidence/h1_1/home-demo.png) menunjukkan sapaan sore, tanggal Jumat 1 Januari, kartu mood dan empat ikon. Bukti visual terbatas pada satu viewport. Uji profil memakai fixture lokal; respons akun cloud dan kesetaraan piksel pada perangkat lain belum diverifikasi. Perubahan lokal siap ditinjau Haqqi sebelum integrasi manual.
