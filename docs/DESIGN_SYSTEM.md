# Calma design system — Ocean Mist
Acuan visual: design system di Figma aktif, bukan membuat ulang. https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=350-26834
[Indeks aktif](FIGMA_SCREEN_INDEX.md) · Mahasiswa 350:26778 · Psikolog Android 366:15480 · Admin Android 366:25093 · papan token 350:26834. Pertahankan Calma Flow dan Ocean Mist.

## Visual & token
Ocean Mist memakai variasi per halaman. [Matriks 5.1](reports/evidence/phase_05_1/visual/README.md) mencatat palet, gradasi dan deviasi. Plus Jakarta Sans. Card utama #F8FCFF, sekunder #F3F9FC, border #D9E8F1; primary deep ocean #326C83, ink #243F4B, mist #A4CCE8, soft #E6F2FA, surface #FFFFFF, border dasar #D0E1E7. Soft Elevation; Frosted Glass terbatas, navbar empat item untuk mahasiswa dan tiga untuk masing-masing role staf. Bayangan card utama 0 4 14, opacity 8% ink. Card sekunder border tipis, no heavy shadow. Warna semantic dari Figma tetap, tidak recolor dengan tema. Frosted capsule jangan mengurangi kontras.
Typography scale usulan implementasi: title 24sp semibold, section 18–20sp, body 14–16sp, caption 12sp serta label ringkas tab dan mood 11sp sesuai frame, input/button ≥14sp; Figma actual prevails. Spacing 4/8/12/16/24/32dp, halaman 16–24dp sesuai frame; min touch 48dp; radius nyata dari frame. Gunakan dynamic type dan constraints, scroll bila konten panjang.
## LUMI
Calma Flow: bentuk lembut berlapis, logo aplikasi memakai identitas maskot. Living LUMI — Gentle Interaction, ekspresi sesuai konteks, bukan diagnosis. Mood chips ekspresi ceria dan dikenal, label eksplisit; pilih dengan satu tap, stres/energi slider terlabel, tidur kontrol slider atau waktu yang mudah, validasi. Tidak mengganti dengan emoji generik. Animasi singkat nonagresif; reduced motion.
## Komponen & UX
Home, Mind, Explore, Space: Home utama, profil di header, riwayat di konteks fitur. Psikolog klinis dengan tabel ringkas desktop dan daftar mobile. CTA primer satu per section, teks Warm Professional. Input label, helper, error, keyboard dan focus; UI safety tidak tersembunyi di bawah form.
Hasil skrining: skor + rentang + interpretasi, disclaimer bukan diagnosis, tindak lanjut sesuai flow; jangan speedometer dekoratif atau indeks gabungan. Mood line chart ordinal 1–5, tanggal tercatat tanpa interpolasi data kosong, legenda dan label; untuk satu hasil angka/band yang tepat, riwayat tabel atau tren instrumen yang sama saja. PSS rentang deskriptif, tidak merah sebagai diagnosis. Psikolog tabel untuk detail dan chart hanya tren longitudinal relevan.
## States & aksesibilitas
Loading skeleton tidak membocorkan data; empty state dan retry; error field spesifik; offline draft; permission denied jelas. Kontras teks ≥4.5:1 biasa dan ≥3:1 besar sebagai target WCAG, cek nyata, TalkBack, semantik, keyboard desktop, tidak hanya warna. Pengingat check-in opt-in dan generik.
## Aset
Lihat assets/ASSET_MANIFEST.json. Gunakan vector/icon asli atau export node yang disetujui; font family Plus Jakarta Sans dari distribusi resmi berlisensi, jangan menyertakan font hasil tebak. Animasi dibuat dari ekspresi yang disetujui.

## Tambahan v1.2
Administrator Android dan desktop mengikuti Clinical Workspace dengan permukaan putih, primary #326C83, ink #243F4B, background #F4F8FA, card border #D9E8F1, Plus Jakarta Sans. Fokus tabel dan status, tanpa dekorasi berlebihan. Foto profil mahasiswa mewarisi Ocean Mist, card #F8FCFF, tombol rounded, avatar default; permission rationale dan denial tidak menghalangi flow.

Administrator Android: Dashboard–Pengguna–Kelola, capsule; Clinical Workspace, top mist ringan, card putih #FFFFFF dengan border #D9E8F1. Acuan aktif 28 frame/state di https://www.figma.com/design/B4z7pMap2fTrkK1b0V19y1/Calma?node-id=366-25093.
