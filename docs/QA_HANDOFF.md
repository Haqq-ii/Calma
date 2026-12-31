# QA handoff · 5.0-D

Ikuti [suite per mode](TESTING_PLAN.md) dan [status produk](PRD_ADDENDUM_v1.8.1.md). Bukti 4B untuk Auth dan Edge terpisah dari pengujian lokal. [Indeks Figma](FIGMA_SCREEN_INDEX.md) mencakup empat tab mahasiswa, tiga tab staf per peran serta variasi state. Skenario produk yang masih dirancang bukan tes yang telah lulus.

## Arsip QA handoff — 26 Desember 2026 · v1.2
- v1.1 evidence historis: Figma Specs dan FigJam, empat page aktif, 12 admin desktop, tujuh state avatar dan aset SVG/PNG. Sumber v1.1 tidak diubah.
- v1.2 menambah page Administrator · Android (15 frame), 3 reusable capsule components; frame 390×844 dan batas content diperiksa via API; screenshot dashboard dan montage 15 screen diperiksa visual. Existing pages tidak diubah. Figma Specs/board lama tetap referensi historis; kit v1.2 authoritative.
- Validator spesifikasi: lihat tests/VALIDATION_REPORT.txt yang dihasilkan ulang. Skoring mekanis, rule fixtures, OpenAPI references, 57 route, admin frame ID dan integritas DOCX. Bukan hasil build aplikasi.
- Android/backend belum dibuat; SQL/RLS belum dijalankan di database nyata; instrument permissions, Indonesian official forms, clinical review, SOP safety dan keamanan masih gate. Provider LUMI/model, versi dependencies, budget dan PIC belum diputuskan; jangan memasukkan data nyata. APK/clinical validation/AI/backend/CI belum diuji.
- Figma admin baru adalah mockup visual editable; tidak mengklaim prototipe interaktif penuh. Login bersama dan state perilaku dijelaskan di spec.

- Empat DOCX berhasil dirender dengan LibreOffice; montage halaman diperiksa. PAB EN/ID masing-masing 18 halaman; PRD 33 halaman; PAIM layout diperiksa ulang setelah perbaikan judul.
