# Technical Design Document
Baseline v1.2 dengan pembaruan 5.1. Foundation 1–4B tersedia. Desain modul lanjutan tetap tunduk pada gate masing-masing.

## Status 5.1

[Kontrak data lokal](LOCAL_DATA_POLICY.md) mencatat empat kunci Preferences DataStore dan klasifikasinya. Room dan KSP belum ditambahkan. Jalur produksi saat ini memakai AuthRepository, Flow dan Retrofit serta penyimpanan sesi aman. Backend memvalidasi identitas dan izin, termasuk sesudah restore. Empat operasi aktual tercatat pada api/calma-dev.json dan api/calma-test.json. Operasi lainnya di OpenAPI merupakan target.

CapsuleItem.destination memetakan satu tab ke satu tujuan bertipe. Explore menampilkan pratinjau pada student/education. Dialog, status, tour dan mask tidak menambah rute. Lihat [registry](ANDROID_ROUTES.json).

### Penyimpanan pada perangkat

PreferenceProvider menggunakan konteks Application dan scope IO berumur proses. MainActivity membuat AuthViewModel dengan repository sesi dan preferensi. Compose mengamati pengaturan dengan collectAsStateWithLifecycle. Aplikasi tetap memverifikasi role melalui server. Saat rotasi refresh, berkas sesi terenkripsi membawa penanda acak login opsional yang kompatibel dengan snapshot lama. Penanda tidak boleh digunakan sebagai kredensial. Login baru membuat penanda baru. Penutupan sesi, sesi Guest dan pergantian pemilik menginvalidasi tur. Selama Restoring jangan memutuskan hak akses atau menampilkan tur akun dari cache.

File DataStore berada di noBackupFilesDir dengan pemisahan lingkungan dan folder khusus instrumentasi. Android Backup dan transfer perangkat dikecualikan melalui dua format aturan XML. Lihat [kontrak preferensi](LOCAL_DATA_POLICY.md) dan [bukti 5.1](reports/PHASE_05_1_REPORT.md).

## Keputusan arsitektur
- Android: Kotlin, Jetpack Compose, single app tiga role (mahasiswa, psikolog, administrator), Material 3 dan Retrofit, MVVM + repository + use case untuk domain. Navigation Compose, StateFlow/coroutines, Preferences DataStore untuk pengaturan nonrahasia, rencana Room untuk metadata publik sah, secure storage untuk sesi. minSdk 26. Uji perangkat fisik tetap diperlukan.
- Backend: Supabase Auth + PostgreSQL + private Storage, REST API via Edge Functions TypeScript. Server is authoritative untuk akses, score, rule, safety routing, release. Tidak langsung memberi Android akses tabel klinis.
- Desktop: React + TypeScript responsive, shared API; role psikolog dan administrator (permission operasional terpisah), tahap tambahan.
- AI: OpenAI API kandidat; model/provider belum dikunci, budget dan privasi perlu review. Gateway backend, sumber data berizin, output schema, timeout/fallback dan rate limiting; secret hanya server. Tidak kirim diary mentah secara default.
- Repository monorepo dengan Android di android/app dan migrasi serta fungsi di supabase/. Desktop masih direncanakan. GitHub: https://github.com/Haqq-ii/Calma.git. Gunakan branch kecil, CI lint/test/build, tag demo.

## Lapisan dan dependensi
Compose screen → ViewModel / UI state → use case (jika domain kompleks) → repository → API client / local draft.
Backend route → auth middleware → authorization (role, ownership, assignment, consent) → service → deterministic clinical engine / SQL transaction → audit → serialized response.
LUMI gateway tidak boleh mengubah diagnosis, skor, aturan, assignment atau Care Plan. SPKK tidak menggunakan LLM.

## Data dan consistency
UUID; created_at UTC, tampil lokal Asia/Jakarta; check-in date lokal unik per mahasiswa. Soft-delete/retensi sesuai SOP; jangan simpan diary pada log. Transaction untuk submit assessment + result + safety event, idempotency key unik. Draf klinis offline ditahan hingga review privasi. safety message bila sinyal ada tetap lokal, upload hanya bila izin/koneksi. Jangan cache halaman pasien atau data klinis di shared device tanpa enkripsi/review.
- API error standar, 401 sesi hilang, 403 akses ditolak, 404 objek tak tersedia, 409 konflik, 422 data tidak valid, 429 limit, 5xx fallback.
- JWT/role check server; RLS default-deny untuk client, least privilege service credentials, audit dan review query.
- Reminder Android opt-in, WorkManager untuk pengingat nonpresisi, notifikasi generik tanpa skor/diagnosis; permission sesuai OS.
- Secret manager/env server, .env.example tanpa nilai, HTTPS, logs scrubbed.

## Alur state
Assessment: assigned → in_progress → submitted atau cancelled; safety event dapat muncul kapan pun. Result immutable per version.
Case: requested → accepted → assessed → follow_up → closed. Tidak menutup otomatis karena skor.
Recommendation: suggested → approved/rejected → assigned (idempotent).
Knowledge: draft → tested → pending_review → approved → active; rejected/retired. Hanya validator berwenang mengaktifkan.
Care Plan: draft → released → revised/closed. Klien melihat rilis saja.

## Kinerja dan keterawatan
Target PRD p95 <2 detik API rutin pada jaringan uji; AI tidak termasuk target rutin, streaming/fallback setelah batas respons yang disepakati. Pagination list, batching, no polling agresif. Accessibility TalkBack, 48dp, tipe dinamis, keyboard desktop, reduced motion. Unit tests pure domain; contract tests API; integrasi DB dan role; screenshot/UI QA.
## Deployment
Dev environment lokal/staging dengan data sintetis. Demo build signed/test installation sebelum expo; backup migration, rollback, mode offline demo jika perlu. Tidak rilis klinis tanpa gate.

## PAB: implementasi teknis
- Kotlin/Compose dan Navigation Compose; CalmaNavHost, start splash; route pada PAB mapping. Login menentukan subgraph, bukan role picker privilege.
- CheckInRepository interface; RemoteCheckInRepository dan FakeCheckInRepository; BaseCalmaViewModel abstract extends Android ViewModel; DailyCheckInViewModel dan ScreeningViewModel subclasses. Private MutableStateFlow, public read-only StateFlow; null safety and injected DispatcherProvider.
- Rancangan 5.2 hanya dimulai dari metadata edukasi terbit. DraftEntity dan DraftItemEntity pada ERD lama belum disetujui. WorkManager dan notifikasi masih backlog.
- CameraX PreviewView, ActivityResultContracts.RequestPermission, PickVisualMedia; private cache temporary URI via SavedStateHandle, not navigation argument. Strip metadata; validate MIME/size, private avatar object, owner authorized. Denial/permanent denial fallback. Delete staged bytes on cancel/save; backend remove old object with cleanup and audit, no avatar use in clinical/AI/community.
- Admin Android role guards (desktop setelah Android) and independent moderation.review / clinical.validate grants; no direct clinical table access, use minimal projection, reasoned mutations, audit. No admin override for clinical gate.

## Platform dan urutan delivery
- Satu APK, shared root NavHost dengan tiga subgraph; /me dan izin dari token/server menentukan role, bukan pilihan UI. Tidak memungkinkan admin self-registration. Admin module melakukan request endpoint operasional dengan typed DTO, ViewModel, Repository; permission/role diverifikasi setiap request.
- Supabase PostgreSQL adalah basis data pusat; Room bukan pengganti backend, hanya cache pendidikan/draft minimum yang diizinkan, DataStore hanya preferensi. Supabase Auth menangani autentikasi; Android memakai public anon/publishable key sesuai SDK, service-role dan AI API key hanya di server. API domain melalui Edge Functions; endpoint OpenAPI adalah kontrak, URL deployment diputuskan tim. Gunakan JWT dengan verifikasi issuer/audience/expiry dan server-side grants; RLS deny-by-default. Storage private avatar/konten sesuai grant dan signed access.
- Kotlin JUnit, Compose UI tests, backend unit/contract/integration; GitHub PR CI build/test. Dependency versions dan min SDK diverifikasi setelah project Android dibuat; jangan invent versi atau mengklaim Supabase sudah diprovision.
- ChatGPT/Codex untuk pengembangan berbeda dari API inference aplikasi. API key dan billing LUMI bukan ChatGPT Plus; gunakan local fixture demo saat belum tersedia, label jelas. Provider approval dan minimisasi data wajib.
- Fase 1 semua role Android + backend + gate PAB; fase 2 desktop React/TypeScript untuk psikolog dan admin, berbagi kontrak, tidak perlu basis data baru.
