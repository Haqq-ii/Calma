# Database schema dan ERD
Status 5.0-D · database/schema.sql dan architecture/ERD.mmd adalah rancangan awal. Untuk struktur backend 4A gunakan [migrasi 001–007](../supabase/migrations/) dan [laporan historis](reports/PHASE_04A_FINAL_REPORT.md). Tidak ada perubahan atau inspeksi cloud pada 5.0-D. [Matriks data lokal](LOCAL_DATA_POLICY.md) tidak menambah tabel atau mengubah aturan akses.

## Entitas inti
- profiles: id = auth.users.id, role student/psychologist/admin (moderation.review grant independen); role hanya backend.
- consents: subject, grantee/scope, granted/revoked, policy_version; audit immutable. Izin AI terpisah dari izin psikolog.
- care_cases, case_members: satu mahasiswa, psikolog ditugaskan, status; tidak membuka semua pasien.
- instrument_versions: instrument_code, version, locale, reference, license/validation, status; item/option specification berversi.
- assignments: kasus, alat/versi, psikolog pemberi, rekomendasi asal dan state.
- assessments: assignment nullable (SRQ mandiri), owner, status/idempotency; answers versioned; result immutable/versioned.
- daily_checkins: mood/tidur/energi/stres/pemicu/aktivitas. Diary terpisah privat.
- safety_events: sinyal minimal, sumber, waktu, disposition oleh role berwenang; tidak memberi label tingkat risiko otomatis.
- assessment_facts, rule_versions, inference_runs, rule_firings, recommendations: fakta klinis dan jejak inferensi, persetujuan manusia.
- diagnoses: 0..n per case, penulis, status, label/kode/versi dan dasar asesmen.
- care_plans, care_plan_items, education_content_versions: draf/rilis dan referensi immutable.
- conversations/messages: konteks dan output AI terpisah; community posts/comments/reports/blocks: alias tidak sama data klinis.
- appointments, notifications, access_audit: jadwal, pengingat generik, jejak akses.

## Relasi dan batas akses
Satu student → banyak case dan check-in. Satu case → members, facts, diagnosis, rekomendasi, assignment, plan. Satu assignment → maksimal satu assessment selesai; assessment → banyak answers, satu result final per versi. Rujuk version IDs bukan versi terkini. Pseudonim komunitas tidak ditautkan di payload publik.
Backend memeriksa owner, role, case_members aktif, consent per sumber dan scope sebelum membaca atau membagi. Admin tidak punya akses konten klinis default; moderator hanya community. Revocation menghentikan akses berikutnya, tidak menghapus audit sah; retensi/penghapusan diputuskan lewat SOP. Data AI hanya scope yang aktif. Setiap akses klinis tercatat minimal tanpa isi catatan.
## Foundation 4A.2 · Riwayat dan hak akses

Migrasi keempat menambahkan PK `case_members.membership_id`. Indeks unik parsial membatasi satu periode terbuka per pasangan kasus dan psikolog. Setelah pencabutan, buat baris penugasan baru. Pertahankan baris lama. FK gabungan mengikat jadwal, penugasan instrumen dan consent personal pada periode, kasus dan psikolog yang sama. Consent lama tetap menjadi riwayat dan tidak berlaku pada periode baru. Pemilik dapat mencabutnya melalui fungsi privat `revoke_consent`.

Migrasi 005 mengakhiri periode aktif saat kasus ditutup, termasuk kasus lama yang sudah ditutup. Buka kembali kasus dengan periode dan persetujuan baru. Otorisasi penugasan memeriksa masa penugasan yang persis sama. Pemberian izin tambahan untuk satu hasil disimpan pada `consents.result_id` dan `parent_consent_id`. FK gabungan memeriksa pemilik hasil. Pemeriksaan akses mengabaikan `share_result_id`. Gunakan fungsi privat dalam transaksi singkat sesuai [panduan penguncian](reports/PHASE_04A_02_REFINEMENT_REPORT.md).

Kontrak [API v0.4](API_SPECIFICATION.md) membedakan izin personal dan LUMI serta target laporan. Lihat [rancangan hak minimum dan audit](reports/PHASE_04A_02_REPORT.md) sebelum menghubungkan backend. Klien dan service_role tetap tidak menerima akses tabel Calma.

## SQL
schema.sql memberi tabel dan constraint dasar, RLS default deny untuk API client. Belum ada kebijakan client-side verbatim atau migration deployment; service server harus mengotorisasi semua query. Seed hanya untuk instance dev khusus dan UUID akun synth yang disiapkan di Auth; gunakan transaksi, jangan jalankan pada produksi.

## Delta v1.1
database/002_operational_and_avatar.sql menambah metadata avatar private, status akun, permission grants, professional_verifications, operational_decisions, service_settings. RLS default deny. clinical.validate adalah grant terpisah; role admin tidak cukup, dan klinis tetap gated. Storage private, stripping EXIF dan cleanup di layanan backend; jangan menyimpan foto di log atau komunitas.
Room lokal (bukan PostgreSQL): EducationEntity (PK contentId), DraftEntity (PK draftId, ownerKey, type, encryptedPayload, updatedAt), DraftItemEntity (PK itemId, FK draftId, key, encryptedValue). Satu draft 0..n item. Hanya draf minimum berizin; jika kebijakan tidak menyetujui, simpan hanya state nonklinis. Hapus cache privat sesuai logout/policy. Lihat architecture/ROOM_ERD.mmd.
