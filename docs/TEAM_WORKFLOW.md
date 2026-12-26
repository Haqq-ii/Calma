# Kolaborasi Fantastice Five
Satu repository: https://github.com/Haqq-ii/Calma.git. Lima anggota dapat berkontribusi nyata meskipun memakai AI. Pembagian berikut usulan; sepakati PIC/NIM bersama.
## Foundation bersama (sebelum kerja paralel)
Lead/integrator membuat branch feat/foundation, bootstrap satu Android project, Gradle wrapper, design tokens, navigation shell, role guard, environment dev, contract interfaces, dan smoke test. Backend lead menyiapkan Supabase dev, migration/seed yang direview, API auth contract; merge foundation melalui PR setelah build lulus. Semua anggota mengambil main terbaru.
## Lima alur kerja (contoh)
| Branch | Lingkup |
| --- | --- |
| feat/student-home | Home, Daily Check-in, Diary, reminder, profil, CameraX, Room/DataStore |
| feat/student-mind | Mind, SRQ, safety, riwayat, assignment, hasil, integrasi skor |
| feat/psychologist | Dashboard, pasien, asesmen, SPKK/approval, diagnosis, Care Plan, Knowledge Base |
| feat/platform-admin | Backend auth/permission/API, migrasi, Android admin, audit; integrator bantu jika berat |
| feat/space-lumi | Space, AI gateway, Community, edukasi, moderasi bersama admin; demo & QA |
Setiap orang punya file/fitur yang jelas dan test sendiri; revisi beban bila tidak seimbang. Backend contract dan shared navigation/tokens harus dikoordinasikan; jangan edit file bersama bersamaan. Jika perlu pecah menjadi branch kecil. Setiap PR disetujui minimal satu anggota lain, tanpa merge otomatis dari AI.
## Git langkah kerja
```bash
git switch main
git pull --ff-only origin main
git switch -c feat/student-home
# kerjakan satu fitur, jalankan build/test
git status
git add <file-yang-benar>
git commit -m "feat: implement daily check-in"
git push -u origin feat/student-home
```
Buka PR ke main, sertakan perubahan, tes, screenshot, keterbatasan; review dan merge setelah CI/tes lulus. Jangan force push atau commit data pasien/secret. Bila perlu update branch, koordinasikan dengan integrator.
## Definition of contribution
Nama/NIM, issue, PR, commit, fitur, unit/UI test, dan demo yang dikerjakan. AI membantu coding; anggota membaca, memahami, menguji, menjelaskan, dan bertanggung jawab atas hasil. PAB evidence memakai file/class/function aktual, bukan daftar yang dibuat AI tanpa implementasi.
