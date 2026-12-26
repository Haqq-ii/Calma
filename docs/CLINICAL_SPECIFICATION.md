# Clinical specification — scoring and safety
Status: rancangan akademik. Registry dan golden test berikut adalah referensi algoritme mekanis, bukan hasil validasi klinis. Jangan aktifkan instrumen untuk pengguna nyata sebelum versi Bahasa Indonesia, hak penggunaan digital, instruksi asli, manual, bukti validitas populasi, safety SOP, dan approval psikolog dipastikan. Jangan merekayasa butir atau mengubah periode ingatan.

## Instrumen MVP
| Alat | Butir & periode | Respons / skor | Interpretasi referensi |
| --- | --- | --- | --- |
| SRQ-20 | 20; 30 hari | 0/1; 0–20 | <6 dan ≥6 sesuai ILP Indonesia; bukan cutoff universal |
| PHQ-9 | 9; 2 minggu | 0–3; 0–27 | 0–4 minimal, 5–9 ringan, 10–14 sedang, 15–19 sedang-berat, 20–27 berat |
| GAD-7 | 7; 2 minggu | 0–3; 0–21 | 0–4 minimal, 5–9 ringan, 10–14 sedang, 15–21 berat |
| PSS-10 | 10; 1 bulan | 0–4; 0–40 | Skor persepsi stres; 4,5,7,8 dibalik. Rentang desain 0–13/14–26/27–40 hanya deskriptif, bukan ambang diagnosis/rujukan resmi |
| ISI | 7; sesuai versi (contoh 2 minggu) | 0–4 per butir; 0–28 | 0–7 tidak bermakna klinis, 8–14 subambang, 15–21 sedang, 22–28 berat; bukan diagnosis |

SRQ tersedia mandiri; PHQ/GAD/PSS/ISI hanya assignment dari psikolog setelah asesmen. ≥10 PHQ/GAD dapat mendukung saran evaluasi profesional, bukan diagnosis/aturan penugasan otomatis. ISI tidak memakai threshold rujukan universal. CBI-S, WHO-5, SPIN, UCLA, PSQI: backlog; jangan aktifkan. Sumber utama v1.6.

## Kontrak scoring
Validasi panjang dan integer dalam rentang versi; jika missing, status incomplete dan tidak ada total. Jangan imputasi. PSS transformasi pada 4,5,7,8 (index 1-based): 4 − response; lainnya original. Total = sum transformed. Simpan skor, versi, interpretasi, periode, timestamp, disclaimer. Jangan overwrite historical result atau menjumlah lintas instrumen. Kategori tidak menyatakan diagnosis.

## Safety terpisah dari skor
SRQ item 17 Ya atau PHQ item 9 >0, serta ungkapan risiko dalam diary/LUMI atau Community (dengan kewenangan yang sesuai), memicu jalur safety segera bahkan draf atau total rendah. Tidak menginferensikan risiko klinis otomatis. UI suportif: ajak cari bantuan manusia yang aman, tampilkan opsi bantuan lokal terverifikasi dan jam layanan; bahaya langsung → layanan darurat/IGD dan orang tepercaya. Jangan menjanjikan pengawasan 24 jam. Hubungi petugas sesuai SOP, dasar hukum/izin; jangan otomatis meneruskan diary atau chat. Missing response ≠ tidak berisiko. Safety tetap bisa diakses tanpa login. LUMI tidak menggantikan bantuan profesional, tidak memutuskan diagnosis atau perawatan.

## Diagnosis dan Care Plan
Hanya profesional berwenang menentukan diagnosis 0..n dengan bukti asesmen, status sementara/terkonfirmasi/belum ditetapkan, primer/komorbid bila relevan, kode dan sistem versi bila klinisi sah memilih. Diagnosis tidak dibuat otomatis dari skor. Care Plan disusun dan dirilis psikolog; materi dan latihan yang dikurasi, terapi/rujukan hanya sesuai evaluasi. Tidak memberi obat atau resep.

## Referensi dan gate
- Kemenkes RI, KMK HK.01.07/MENKES/2015/2023, Petunjuk Teknis ILP, tabel 26: https://renbut.kemkes.go.id/regulasi/Buku%20KMK%20No%202015%20tahun%202023%20tentang%20Petunjuk%20Teknis%20ILP.pdf
- Kroenke K, Spitzer RL, Williams JBW (2001), PHQ-9. DOI 10.1046/j.1525-1497.2001.016009606.x.
- Spitzer RL et al. (2006), GAD-7. DOI 10.1001/archinte.166.10.1092.
- Cohen et al. (1983), perceived stress. DOI 10.2307/2136404; CMU scale documentation: https://www.cmu.edu/dietrich/psychology/stress-immunity-disease-lab/scales/html/pss.html
- ISI: Bastien CH et al. (2001), DOI 10.1016/S1389-9457(00)00065-4; scoring guide https://www.apaservices.org/practice/reimbursement/health-registry/insomnia-severity.pdf
- Referensi tambahan dan kewajiban hukum ada pada PRD v1.6. Legal review atas UU PDP/ketentuan layanan kesehatan diperlukan sebelum produksi.
Belum ada item resmi atau lisensi di registry; status semua alat LOCKED_FOR_CLINICAL. Gunakan demo fixtures hanya dengan label jelas.
