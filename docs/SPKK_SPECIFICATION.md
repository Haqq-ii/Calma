# SPKK — Forward Chaining
Status: spesifikasi aturan usulan PRD v1.6, bukan kebijakan klinis aktif. Sumber fakta hanya asesmen psikolog dan data berizin. Engine deterministic, terpisah dari LLM.

## Rancangan PAIM 5.0-D

Tahap klarifikasi dari pola berizin dibedakan dari rekomendasi berbasis fakta profesional. Keduanya menunggu validasi. Sembilan aturan staging pada handoff tidak mengganti registry lama. Jangan mengaktifkan aturan, menghitung diagnosis atau membuat assignment berdasarkan kandidat AI. Perlu gate safety, versi, sumber fakta, consent, tinjauan dan persetujuan psikolog yang sah.

## Mesin inferensi
Input: case_id, version_set_id, fakta asesmen {domain, state, evidence}, hasil/informasi berizin. Working Memory menyimpan fakta present/absent/unknown, tidak menyamakan unknown dengan absent.
1. Validasi role dan consent, cek safety dulu. Bila safety signal aktif, jalur eskalasi diutamakan, jangan selesaikan prosedur rutin sampai review SOP.
2. Kumpulkan candidate active rule sesuai version set; match semua kondisi AND.
3. Urutkan prioritas menurun lalu rule ID; fire sekali per rule/fakta; simpan trace rule_id, fakta, version, output, alasan.
4. Tambahkan fakta keluaran, ulang sampai fixed point; batasi jumlah firing untuk mencegah loop.
5. Dedup rekomendasi per case/instrumen/episode, tampilkan alasan, bukti dan sumber; jangan membuat diagnosis.
6. Persetujuan psikolog terpisah, dengan alasan; server idempotent membuat assignment; reject tidak membuat assignment.
7. Rule draft invalidasi perubahan; version aktif immutable; audit review/aktivasi/retire.

| ID | Kondisi | Keluaran |
| --- | --- | --- |
| S01 | safety_signal=true | Prioritaskan Bantuan Segera & review manusia sesuai SOP |
| R01 | SRQ selesai dan skor ≥6 | Tawarkan evaluasi profesional |
| R02 | asesmen selesai, depression_need=present | Sarankan PHQ-9 |
| R03 | asesmen selesai, anxiety_need=present | Sarankan GAD-7 |
| R04 | asesmen selesai, insomnia_need=present | Sarankan ISI |
| R05 | asesmen selesai, perceived_stress_need=present | Sarankan PSS-10 |
| R06 | rekomendasi disetujui oleh psikolog berwenang, versi instrumen sah | Buat assignment idempotent |
R02–R05 dapat menghasilkan beberapa saran pada satu pasien. Stres dan burnout tidak sama; tidak ada rule CBI-S di MVP. R06 transaction approval, bukan otomatis LLM. Safety S01 menang dari R01–R06; aturan tidak mendiagnosis.

## Knowledge Base
Psikolog dapat menambah draf fakta, aturan IF–THEN, referensi, prioritas, penjelasan dan konten edukasi; jalankan fixture positif/negatif/missing/multi-domain/safety, ajukan validasi. Validator berwenang memeriksa referensi, izin, validitas lokal, hasil uji dan menyetujui versi; creator tidak mengaktifkan sendiri tanpa otorisasi yang ditetapkan. Versi lama tetap untuk jejak hasil. Kurasi video/musik/artikel/bacaan opsional; verifikasi lisensi/link, bahasa, konteks, tidak mengganti terapi.
## Uji kredibilitas
Golden mechanical tests, rule coverage, conflict/loop/dedup, compare hasil dengan manual/pakar, false-positive/negative assessment terpisah jika pilot sah. Tidak menyatakan akurasi atau efektivitas sebelum pengujian nyata; simpan hasil dan approved_by secara auditable.
