# API contract
Base /v1 • JSON UTF-8 • Bearer access token • request_id • ISO 8601 UTC timestamps. Referensi mesin: api/openapi.yaml.

## Ketersediaan 5.0-D

Manifest [dev](../api/calma-dev.json) dan [test](../api/calma-test.json) mencantumkan GET /me, GET /cases, POST /consents dan POST /consents/{id}/revoke. Supabase Auth memiliki jalur tersendiri. Endpoint lain di bawah ini adalah rancangan. Alias Explore tidak menambah API. Empat preferensi UI tidak membuat grant atau memperluas scope. Jangan mengirim konteks AI berdasarkan izin profesional.

## Roles dan error
student, psychologist, admin; moderasi melalui admin dengan grant moderation.review; identitas dari token verified, bukan body. Semua endpoint klinis validasi ownership/case assignment/consent. Error envelope {code, message, request_id, field_errors?}; jangan bocorkan keberadaan pasien ke akses tidak sah. 401 auth, 403 forbidden, 404 not found, 409 conflict, 422 validation, 429 rate limit, 503 temporarily unavailable.

## Contract inti
| Method/path | Role | Tujuan |
| --- | --- | --- |
| GET /me | semua authenticated | profil dan role server |
| POST /consents | student | grant scope tertentu, versi kebijakan |
| POST /consents/{id}/revoke | student | cabut izin |
| POST /checkins | student | check-in per tanggal lokal, upsert terkontrol |
| GET /checkins | student | tren sendiri |
| POST /diary | student | simpan catatan privat |
| GET /diary | student | daftar milik sendiri |
| GET /instruments | student | SRQ dan assignment sendiri; tidak ada katalog spesifik bebas |
| POST /assessments | student | start SRQ/assignment |
| PUT /assessments/{id}/answers | student | simpan draft; deteksi safety segera |
| POST /assessments/{id}/submit | student | scoring final idempotent |
| GET /assessments/{id}/result | owner/psychologist berizin | hasil versi final |
| POST /cases | student | permintaan konsultasi langsung/berbasis hasil |
| GET /cases | student/psychologist | daftar yang diotorisasi |
| POST /cases/{id}/facts | psychologist | asesmen awal terstruktur |
| POST /cases/{id}/infer | psychologist | inference trace |
| POST /recommendations/{id}/decision | psychologist | setujui/tolak dengan alasan |
| POST /cases/{id}/diagnoses | psychologist | catat diagnosis profesional |
| POST /cases/{id}/care-plans | psychologist | buat draf |
| POST /care-plans/{id}/release | psychologist | rilis kepada mahasiswa |
| GET /knowledge | psychologist | daftar versi aturan/konten |
| POST /knowledge/rules | psychologist | draf aturan |
| POST /knowledge/rules/{id}/test | psychologist | jalankan kasus uji |
| POST /knowledge/rules/{id}/review | validator berwenang | validasi/aktivasi |
| GET /education | semua berizin | materi rilis |
| POST /lumi/messages | student | respons AI dengan konteks consent |
| GET /community/posts | student | daftar pseudonim, pagination |
| POST /community/posts | student | unggahan, moderation |
| POST /community/posts/{id}/comments | student | komentar |
| POST /community/reports | student | report |
| POST /community/blocks | student | block alias |
| GET /appointments | patient/psychologist | jadwal berizin |
| POST /appointments | psychologist | jadwal kasus |
| GET /safety/resources | publik | opsi bantuan terverifikasi, jam layanan |

## Payload dan transaksi
- Start assessment {instrument_code, assignment_id?}; hasil {assessment_id, instrument_version_id, status}. Jawaban {answers:[{item_index, response}]} (numeric coding hanya sesuai versi). Submit: Idempotency-Key wajib; server menolak incomplete/out-of-range, mengembalikan status/result yang sama pada retry.
- Result {instrument_code, version_id, score, range, interpretation, completed_at, safety_signal, disclaimer}; PSS deskriptif; tidak termasuk diagnosis. Safety routing dipicu pada edit jawaban, tidak menunggu total.
- Check-in {local_date,mood, sleep_minutes?, energy?,stress?,triggers[],activities[]}; mood ordinal 1–5, tidak membuat skor klinis. Diary {entry_date,text}; maksimum karakter usulan 10000, review.
- Fact {domain, state: present|absent|unknown, evidence_note}; saran {rule_version, reasons[],instrument_code, state}; decision {action, reason}. Approval membuat assignment idempotent, rejection tidak membuat assignment.
- LUMI {message, conversation_id?, context_scopes[]}; server menghitung scope diizinkan; response {text, safety_route, context_used, suggested_actions[]}. Konten diary raw opt-in terpisah; no diagnosis.
- List cursor pagination. GET safety tanpa auth dan cache minimal terverifikasi; no live service claim.

## Perubahan kontrak v0.4.0 · Foundation 4A.2

Draf ini memperketat payload dan tetap memakai 45 operasi. Perbarui klien saat integrasi. Seluruh identitas aktor dan pemilik berasal dari sesi yang diverifikasi server.

- `GET /cases` mengembalikan ID dan status kasus. Hanya mahasiswa pemilik yang menerima `consent_recipients` berisi pasangan `grantee_id` dan `membership_id` aktif yang terverifikasi. Daftar penerima tidak memberi akses ke data klinis.
- `POST /consents` menerima satu scope dan `policy_version` yang masih berlaku. Untuk `care`, `care.checkins` atau `care.results`, wajib kirim `case_id`, `grantee_id` dan `membership_id` dari pilihan mahasiswa. Server memeriksa pemilik, kasus terbuka, status akun dan periode penugasan yang sama. Tolak permintaan lama setelah penugasan ulang. Jangan mengganti ID secara otomatis.
- Izin dasar `care.results` hanya berlaku bagi hasil penugasan pada periode yang sama. Untuk membagikan satu hasil lama atau hasil SRQ mandiri, mahasiswa memilih hasil dan penerima secara eksplisit, lalu mengirim `POST /consents` baru dengan `scope=care.results`, `result_id`, `case_id` tujuan, `grantee_id`, `membership_id` dan `policy_version`. Server memeriksa kepemilikan dan mengikat izin tambahan ke izin dasar saat ini. Jangan menerima `parent_consent_id` dari klien atau mengirim ulang otomatis setelah pencabutan. `share_result_id` saat konsultasi hanya referensi. Izin berbagi hasil tidak membuka jawaban atau penugasan lama.
- Cabut satu izin tambahan melalui ID-nya. Pencabutan izin dasar membatalkan akses semua izin turunannya. Pemberian izin dasar baru tidak menghidupkan izin tambahan lama.
- Untuk `lumi.chat`, `lumi.checkins` dan `lumi.diary`, hilangkan ID kasus, periode, penerima dan hasil. Izin percakapan tidak mencakup sumber tambahan. Daftar scope ini hanya mencakup berbagi data Care dan LUMI. Persetujuan akun dan kebijakan sumber data memerlukan keputusan terpisah sebelum integrasi. Jangan kirim data sebelum kebijakan disetujui.
- `POST /consents/{id}/revoke` memakai ID persetujuan dan sesi pemilik tanpa body. Pencabutan berulang mengembalikan ID dan status `revoked` yang sama. Waktu pertama dipertahankan. ID asing dan tidak ditemukan sama-sama dipetakan ke 404. Cabut izin lama meskipun penugasan telah berakhir. Server memeriksa ulang setiap akses setelah pencabutan.
- `POST /community/reports` memerlukan `target_type` berupa `post` atau `comment`, `target_id` dan `reason` yang tidak kosong. Cari hanya pada jenis yang dipilih, cek visibilitas dan blokir. Moderator tidak boleh mengganti target.
- `POST /assessments` menerima SRQ-20 mandiri tanpa `assignment_id`. Empat instrumen spesifik memerlukan ID penugasan aktif yang cocok dengan pemilik, periode, versi dan persetujuan. Bentuk payload yang valid tidak membuka kunci klinis.

## Operasional/avatar (Android administrator + desktop fase 2)
POST /me/avatar (multipart image validated, size cap, strip metadata) dan DELETE /me/avatar mengembalikan owner-only avatar metadata atau removal acknowledgement. Server membuat private object key; tidak return public URL, tidak log foto. GET /admin/users, POST /admin/users/{id}/status; GET /admin/verifications, POST /admin/verifications/{id}/decision; GET /admin/moderation/reports, POST /admin/moderation/reports/{id}/decision; GET /admin/audit; GET/PATCH /admin/settings. Semua admin calls memerlukan permission eksplisit, keputusan mutasi reason required, audit metadata, no clinical projection. Moderator permission terpisah: admin + moderation.review; tidak ada role login keempat. Validator clinical tidak diwarisi dari admin. API contract draft, tests pending.

Kontrak mesin tetap 45 operasi. Route UI admin adalah 10 destinasi, bukan endpoint baru. Dashboard menghitung hanya data berizin yang benar-benar tersedia; kalau tidak ada count/total server, tampilkan jumlah dimuat, bukan klaim agregat.
