# Development handoff v1.2
## Checkpoint 5.1

Buka [addendum](PRD_ADDENDUM_v1.8.1.md), [indeks saat ini](FIGMA_SCREEN_INDEX.md), [roadmap](DEVELOPMENT_ROADMAP.md), [data lokal](LOCAL_DATA_POLICY.md) dan [suite QA](TESTING_PLAN.md). Jangan mengulang bootstrap, provisioning atau deployment. Tinjau [implementasi 5.1](reports/PHASE_05_1_REPORT.md). Jangan mulai 5.2 tanpa persetujuan. Tim menangani Git sesuai AGENTS.md dan TEAM_WORKFLOW.md.

## Urutan acuan
1. AGENTS.md (aturan kerja/safety), docs/PRD.md dan sources/Calma_PRD_PSI_v1.8.docx (produk); sources/Final Project PAIM 2026 - Revisi Calma.docx dan PAB EN/ID (akademik).
2. docs/TECHNICAL_DESIGN.md, api/openapi.yaml, database/, clinical/ dan tests/ (spesifikasi teknis).
3. Figma aktif dan DESIGN_SYSTEM.md, FIGMA_SCREEN_INDEX.md, assets/; admin Android adalah page terpisah. Figma Specs/board lama merupakan referensi historis v1.1, jika berbeda gunakan kit v1.2.
4. docs/ANDROID_ROUTES.json (57 rute) dan PAB_IMPLEMENTATION_MAP.md; bukti checklist belum dicentang sebelum implementasi.
5. docs/TEAM_WORKFLOW.md, DEVELOPMENT_ROADMAP.md dan TESTING_PLAN.md.
## Arsip bootstrap v1.2

Instruksi berikut hanya bukti historis. Jangan menjalankan ulang langkah penyalinan, Git atau prompt inisialisasi.

### Prompt kickoff untuk Codex
Baca AGENTS.md, README.md, docs/DEVELOPMENT_HANDOFF.md dan PRD. Periksa git status dan root. Audit semua spesifikasi dan akses Figma MCP dengan operasi baca; jangan ubah Figma. Jangan mulai semua fitur sekaligus. Buat rencana foundation Android-first (Mahasiswa, Psikolog, Administrator) dan backend Supabase, tunjukkan dependency dan gate; tanya versi SDK/toolchain bila perlu. Jangan menimpa repository, commit, push, membuat secret, menjalankan migrasi atau aplikasi layanan eksternal tanpa persetujuan tim. Jangan menebak skoring atau instrumen. Setelah tim mengizinkan, buat Android project Kotlin/Compose dan baseline API di branch foundation. Laporkan tes nyata dan blocker, tidak mengklaim implementasi sebelum build.
### Verifikasi setelah salin
Jalankan validator di Git Bash atau PowerShell. Untuk Git Bash Windows: `py -m pip install PyYAML`, `py tests/validate_kit.py`. Pastikan README di root, AGENTS di root, PRD v1.8 di sources, tidak ada secret, dan repo tetap memiliki .git.
### Figma MCP
Link screen index tersedia. Minta Codex membuka node page mahasiswa, psikolog, dan admin Android dengan read-only; kecocokan node yang dikembalikan membuktikan koneksi sesi itu. Jika tidak ada MCP Figma, gunakan aset lokal dan tautan design untuk review manual; jangan mengaku sudah terkoneksi.
### Migrasi dari v1.1 (folder D:/Calma)
1. Backup perubahan lokal dan cek `git status`. Ekstrak ZIP ke folder sementara. Salin **isi** folder Calma_Development_Kit ke root D:/Calma; overwrite file nama sama. Jangan copy ke folder bertingkat atau menghapus .git, .idea, local.properties, file kode sendiri.
2. Hanya bila file lama masih ada, keluarkan sources/Calma_PRD_PSI_v1.7.docx dari tracked/current docs (simpan di luar repo jika ingin arsip). Git: `git rm --ignore-unmatch sources/Calma_PRD_PSI_v1.7.docx`; jika untracked, hapus manual setelah backup.
3. Bila folder .idea telah masuk Git sebelumnya: `git rm -r --cached --ignore-unmatch .idea` (hanya index, tidak menghapus pengaturan lokal).
4. Jalankan validator. Cek `git status --short` dan `git diff --stat`; review tidak ada secret. Commit setelah review: `git add -A`, `git commit -m "docs: adopt Calma development kit v1.2"`, `git push origin main` jika main memang branch yang disepakati dan kamu sudah mendapat izin tim. Jika main diproteksi, gunakan branch docs/kit-v12 dan pull request.
5. Anggota lain pull perubahan terbaru sebelum membuat branch fitur. Jangan menyalin ulang v1.1 ke atas v1.2.
