# Testing & acceptance criteria

## Instrumentasi 5.1

Jalankan dari root, satu emulator QA terisolasi. Jangan memakai perangkat anggota yang berisi data pengguna. Gradle connected dapat memasang dan melepas APK. Gunakan AVD read-only. Periksa XML per putaran sebelum run berikutnya menimpanya.

| Mode | Filter AndroidJUnitRunner | Cakupan |
|---|---|---|
| demo | DemoSuite, DemoRunner | Komponen, showcase, info, guest, tiga role, pemulihan sesi dan recreate. Tanpa cloud. |
| test | TestProjectSuite | OnlineAccessTest untuk proyek QA terpisah. Tidak dijalankan pada audit lokal. |
| dev | DevOperatorSuite | CloudAuthTest khusus operator. Guard mode, paket, konfigurasi dan flag calmaSmoke tetap wajib. Jangan jalankan tanpa izin dan fixture yang sah. |

```powershell
.\gradlew.bat --console=plain --offline --max-workers=2 --no-configuration-cache "-Pcalma.mode=demo" :app:connectedDebugAndroidTest
```

Mode menentukan anotasi suite saat Gradle mengonfigurasi runner. Jangan mengganti filter untuk mencampur lingkungan. Pertahankan guard masing-masing test, termasuk ketika invoked tanpa Gradle. AndroidJUnitRunner standar tetap digunakan dev/test. Gunakan [panduan 4B](reports/PHASE_04B_FINAL_REPORT.md) sebagai referensi historis, tanpa mengaktifkan akun yang diblokir.

DemoSessionRule berjalan sebelum ActivityScenario. Fixture terenkripsi terpisah menggunakan aplikasi khusus instrumentasi. Uji pemulihan Activity bukan bukti process death. Untuk uji restart khusus jalankan [prosedur 5.1](reports/PHASE_05_1_REPORT.md) dengan APK demo dan test APK dari build sama, pada satu AVD QA read-only. Jangan memakai argumen captureDemo pada perangkat anggota. Uji F-01–10 untuk tour, empat pilihan, SRQ, media, Community, moderasi, NARA dan aksesibilitas masih memerlukan implementasi dan QA manual.

## Skenario produk

Tabel di bawah memuat target pengujian. Lihat [hasil aktual 5.0-D](reports/PHASE_05_0D_REPORT.md) untuk batas cakupan. Fixture mekanis ada di tests/golden_cases.json.

| ID | Skenario | Kriteria lulus | Prioritas |
| --- | --- | --- | --- |
| AC-01 | Login role | Mahasiswa tidak melihat route psikolog/admin, psikolog tidak melihat admin; role dari server | P0 |
| AC-02 | Consent | Grant scope khusus; revoke menolak akses berikutnya, audit tercatat | P0 |
| AC-03 | Case ownership | Psikolog A tidak membuka pasien B tanpa assignment dan consent | P0 |
| AC-04 | SRQ general | Hanya SRQ mandiri, konsultasi langsung tersedia | P0 |
| AC-05 | Score golden | Batas & reverse sesuai registry; missing/out-of-range ditolak | P0 |
| AC-06 | Safety early | Item safety positif sebelum submit memicu UI, total rendah tidak mengabaikan | P0 |
| AC-07 | Duplicate submit | retry sama menghasilkan satu result; tidak ada assignment ganda | P0 |
| AC-08 | Initial assessment | Tidak ada rekomendasi spesifik jika fakta unknown/asesmen belum selesai | P0 |
| AC-09 | Forward chaining | Multi-domain, versi, alasan; reject tidak membuat assignment; safety top priority | P0 |
| AC-10 | Clinical review | Diagnosis hanya profesional; multi-diagnosis dan review; no automatic | P0 |
| AC-11 | Care Plan release | Draf privat, mahasiswa melihat versi rilis | P0 |
| AC-12 | Knowledge gate | Draf dan uji tidak sama aktif; validator role; versi immutable | P0 |
| AC-13 | Home/Diary | check-in satu tanggal lokal, diary privat, opt-in reminder generik | P1 |
| AC-14 | Chart | gap pada data kosong, ordinal 1–5, tanpa skor campuran | P1 |
| AC-15 | LUMI | izin scope, revoke, timeout/fallback, no diagnosis, safety, injection | P0 bila aktif |
| AC-16 | Community | alias, report/block, content moderation, isolasi klinis | P0 bila aktif |
| AC-17 | Accessibility | TalkBack, scalable font, touch 48dp, contrast, desktop keyboard | P0 |
| AC-18 | UI states | loading, empty, denied, error, offline, retry, success | P1 |
| AC-19 | Expo | akun/materi synthetic, pengunjung tidak memasukkan data klinis nyata | P0 |
| AC-20 | Desktop | role, API dan data sinkron; dimulai setelah gate Android | P2 |

## Jenis test
Unit: scoring/forward chaining/state; integration: Auth, SQL transaction, endpoints, RLS & backend access; UI Compose: navigation, semantics, draft, error; contract: OpenAPI; usability: tugas mahasiswa/psikolog, pemahaman disclaimer; security: token expiry, cross-account, scope, injection, audit redaction; model test: golden prompt, safety and human escalation.
Test matrix minimal: Android kecil/besar, keyboard/screenreader, offline/slow, timezone/local_date, retried requests, concurrent approval, revoke while session active.
Delivery gate: 100% P0 pass (AC-15/16 conditional), nonblocking issue list, no secrets, test APK install, review domain/clinical content; no production health launch.

## Acceptance criteria PAB dan operasional (FR-109–116)
| ID | Skenario | Hasil yang harus terbukti |
| --- | --- | --- |
| PAB-01 | Camera permission granted, capture | Preview nyata via CameraX; belum ada upload sampai Save |
| PAB-02 | Kamera ditolak/permanen; Photo Picker | Alternatif galeri atau tanpa foto; core app tetap berfungsi; tanpa READ_MEDIA_IMAGES |
| PAB-03 | Batal, MIME/size invalid, save/remove, offline | Tidak ada unggah implisit; strip EXIF; gagal dapat retry; tidak ada object publik; removal kembali avatar bawaan |
| PAB-04 | Room CRUD Flow, restart, DataStore | Draft minimum berizin dan edukasi, preferensi bertahan, isolasi akun/enkripsi, no raw clinical plaintext |
| PAB-05 | Reminder opt-in/denied, WorkManager | Pengingat generik; dapat dimatikan; fitur tetap jalan bila ditolak |
| PAB-06 | Role admin, moderator, validator, patient | 403 jika tidak memiliki permission; metadata minimum; no clinical reads from admin |
| PAB-07 | Verifikasi, status akun, moderasi, settings | Require reason; confirmation; actor/target/action audit; no unverified privilege escalation |
| PAB-08 | Source and test coverage | Semua 21 topik ditunjukkan di source/built app; OOP/interface & inheritance nyata, automated test/lint/build, accessibility/reduced motion |
Semua status pending implementation. Tidak ada bukti APK, instrumentation test, atau security test dalam kit.

## Android admin v1.2 (P0)
- AC-21 role routes: student/psychologist/deep-link admin ditolak; admin bukan klinisi; grant moderator/validator terpisah, revoked access dan logout clear backstack.
- AC-22 metadata: list/filter/pagination; no clinical details, no patient private chat/raw diary; arbitrary ID request forbidden; audit redacted.
- AC-23 mutations: reason required, explicit confirm, invalid credentials/status denied, concurrency and retry safe, audit after successful atomic update.
- AC-24 states: loading/empty/error/403, no fake count or success, all actions touch/TalkBack; verified on Android. Fase 2 desktop reuses same tests.
