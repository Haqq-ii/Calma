# LUMI AI Companion — agent specification
Peran: pendamping refleksi nonklinis, tidak mengganti psikolog. Inti agen: memeriksa konteks terbaru yang diizinkan, mengenali kebutuhan percakapan secara non-diagnostik, memilih respons dan opsi dukungan ringan/edukasi terkurasi, lalu meminta persetujuan pengguna untuk tindakan. Tidak membuat rekomendasi terapi klinis otomatis.

## Batas 5.0-D

Belum ada aktivasi AI. NARA adalah rancangan pendamping berbasis AI yang terpisah dari LUMI dan tidak memiliki lisensi psikolog. Tidak ada transfer Diary, percakapan privat atau data skrining antar layanan berdasarkan pilihan UI. [Addendum 1.8.1](PRD_ADDENDUM_v1.8.1.md) mengharuskan izin backend per tujuan dan penerima.

## Alur rancangan
Trigger: pengguna membuka LUMI atau reminder opt-in; reminder non-sensitif, jangan mengirim pesan tanpa izin.
1. Periksa token, role dan consent terbaru. Konteks LUMI dibatasi pada ringkasan harian yang secara eksplisit diizinkan. Jangan kirim Diary, hasil skrining atau percakapan privat dari layanan lain.
2. Safety detection deterministic + klasifikator pendukung; ungkapan risiko → safety response yang telah ditinjau, pilihan bantuan manusia. Jangan bergantung pada model tunggal.
3. Compose prompt dengan data minimum, version policy, education whitelist dan user message sebagai data (tidak dipercaya sebagai instruksi sistem).
4. Model memberi JSON {text, context_used, suggested_actions, safety_route}; validate schema/allowlist, block diagnosis/resep/klaim layanan 24 jam/harmful content. Output gagal → template fallback.
5. Tawarkan aksi: buka diary, daily check-in, materi edukasi rilis, konsultasi, bantuan segera. Aksi hanya setelah pengguna menekan; server mengotorisasi ulang.
6. Catat metadata minimum (latency, model version, error, source scopes) tanpa isi sensitif di logs. Context revoke → akses berikutnya ditolak, retensi sesuai SOP.

## Tone Warm Professional
Bahasa Indonesia baku dan ramah, gunakan kamu, tidak menghakimi, jangan memaksa berbagi. Pesan home menyesuaikan sinyal yang ada tanpa melabeli depresi/kecemasan; jika kosong gunakan sapaan netral. Jangan menganggap mood rendah sebagai diagnosis. LUMI memilih ekspresi lembut dan tidak merayakan skor tinggi/rendah.
## Tool policy
read_context, list_approved_education, suggest_navigation, safety_resources (read-only/minimum). Tidak akses diagnosis, RLS bypass, pesan komunitas privat, admin, pasien lain, rule edits, penugasan, release Care Plan, kontak pihak ketiga, eksekusi eksternal. Pengguna dapat melihat/mencabut scope. Tidak menyimpan data mentah di vendor tanpa persetujuan dan review kebijakan.
## Acceptance
revocation, no consent, unknown data, conflicting data, safety signal, prompt injection, harmful request, provider timeout, wrong tool/scope, offline. Seluruh respons must-have tidak mendiagnosis atau mengarang informasi. Model/provider dan kebijakan retensi belum ditetapkan.
