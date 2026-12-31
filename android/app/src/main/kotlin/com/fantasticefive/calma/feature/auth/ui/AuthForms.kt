package com.fantasticefive.calma.feature.auth.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import com.fantasticefive.calma.core.designsystem.*
import com.fantasticefive.calma.feature.auth.data.AuthIssue
import com.fantasticefive.calma.feature.auth.data.DemoInput

internal val demoMode get() = com.fantasticefive.calma.BuildConfig.CALMA_MODE == "demo"
internal val modeLabel get() = if (demoMode) "Demo" else "Online · calma-" + com.fantasticefive.calma.BuildConfig.CALMA_MODE

internal enum class Form(val title: String) {
    Login("Masuk"), Register("Daftar"), Reset("Reset kata sandi")
}

internal val AuthIssue.message: String
    get() = when (this) {
        AuthIssue.InvalidName -> if (demoMode) "Gunakan nama simulasi sepanjang 2–60 karakter." else "Gunakan nama sepanjang 1–80 karakter."
        AuthIssue.InvalidEmail -> if (demoMode) "Gunakan alamat simulasi dengan akhiran @example.test." else "Periksa format email."
        AuthIssue.ShortPassword -> "Gunakan 8–128 karakter. Hindari sandi akun asli."
        AuthIssue.InvalidCredentials -> if (demoMode) "Email atau kata sandi demo belum cocok." else "Email atau kata sandi belum cocok."
        AuthIssue.Duplicate -> "Akun sudah tersedia. Silakan masuk."
        AuthIssue.Consent -> "Baca informasi privasi dan tentukan persetujuanmu."
        AuthIssue.Configuration -> "Konfigurasi proyek belum sesuai. Periksa publishable key."
        AuthIssue.Offline -> "Tidak dapat terhubung. Periksa koneksi internetmu."
        AuthIssue.Timeout -> "Waktu tunggu habis. Periksa status akun sebelum mencoba lagi."
        AuthIssue.Unconfirmed -> "Email belum dikonfirmasi. Buka tautan di email, lalu masuk kembali."
        AuthIssue.Expired -> "Sesi telah berakhir. Silakan masuk kembali."
        AuthIssue.Denied -> "Akses ditolak. Periksa status akun dengan pengelola."
        AuthIssue.RateLimit -> "Terlalu banyak permintaan. Tunggu sebelum mencoba lagi."
        AuthIssue.Conflict -> "Data sudah berubah. Muat ulang sebelum melanjutkan."
        AuthIssue.NotFound -> "Data tidak tersedia."
        AuthIssue.Unavailable -> "Layanan sedang tidak tersedia. Coba lagi nanti."
        AuthIssue.PolicyLocked -> "Kebijakan berbagi belum disetujui."
        AuthIssue.LogoutLocal -> "Sesi di perangkat telah dihapus. Keluar di server belum terverifikasi."
        AuthIssue.Unexpected -> "Permintaan belum dapat diproses. Periksa data dan coba lagi."
        AuthIssue.Storage -> "Belum dapat mengakses penyimpanan sesi. Coba lagi."
    }

@Composable
internal fun AuthForm(
    form: Form, model: AuthViewModel, state: AuthUiState,
    back: () -> Unit, go: (Form) -> Unit, safety: () -> Unit,
) {
    val register = form == Form.Register
    val reset = form == Form.Reset
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val issue = state.issue
    BackHandler(state.busy) { }
    AccessPage(form.title, { if (!state.busy) back() }, safety) {
        Text(when (form) {
            Form.Register -> "Buat akun Calma untuk mahasiswa dewasa."
            Form.Login -> "Masuk dengan akun Calma."
            Form.Reset -> "Masukkan email akunmu."
        }, style = MaterialTheme.typography.bodyMedium, color = Ocean.muted)
        Text(if (demoMode) "Mode demo · Hanya data simulasi @example.test" else "$modeLabel · Hanya data sintetis", style = MaterialTheme.typography.labelMedium)
        if (state.checkEmail && form == Form.Login) {
            CalmaFeedback("Periksa kotak masuk dan spam. Jika menerima tautan konfirmasi, buka tautan itu lalu masuk di sini.", FeedbackTone.Information)
        }
        if (register) CalmaTextField(name, { name = it; model.clearError() }, "Nama",
            Modifier.testTag("name"), enabled = !state.busy, accessField = true, errorMessage = issue?.takeIf { it == AuthIssue.InvalidName }?.message)
        CalmaTextField(email, { email = it; sent = false; model.clearError() }, "Email",
            Modifier.testTag("email"), enabled = !state.busy, accessField = true,
            errorMessage = issue?.takeIf { it == AuthIssue.InvalidEmail }?.message
                ?: if (sent && DemoInput.emailError(email) != null) AuthIssue.InvalidEmail.message else null,
            options = KeyboardOptions(keyboardType = KeyboardType.Email))
        if (!reset) CalmaPasswordField(password, { password = it; model.clearError() },
            Modifier.testTag("password"), enabled = !state.busy, accessField = true,
            errorMessage = issue?.takeIf { it == AuthIssue.ShortPassword }?.message)
        if (register) Text("Minimal 8 karakter. Jangan gunakan sandi asli.", style = MaterialTheme.typography.bodySmall)
        if (demoMode && form == Form.Login) TextButton({ go(Form.Reset) }, enabled = !state.busy) { Text("Lupa kata sandi?") }
        if (issue != null && issue !in listOf(AuthIssue.InvalidName, AuthIssue.InvalidEmail, AuthIssue.ShortPassword)) {
            CalmaFeedback(issue.message, if (issue == AuthIssue.LogoutLocal) FeedbackTone.Information else FeedbackTone.Error)
        }
        if (sent && DemoInput.emailError(email) == null) {
            CalmaFeedback("Simulasi selesai. Tidak ada email yang dikirim atau kata sandi yang diubah.", FeedbackTone.Information)
        }
        CalmaButton(when (form) {
            Form.Register -> "Lanjut"
            Form.Login -> "Masuk"
            Form.Reset -> "Simulasikan kirim tautan"
        }, {
            focus.clearFocus()
            when (form) {
                Form.Login -> model.login(email, password)
                Form.Register -> model.register(name, email, password)
                Form.Reset -> sent = true
            }
            password = ""
        }, Modifier.fillMaxWidth().testTag("submit"), loading = state.busy)
        if (form == Form.Login) {
            CalmaButton("Buat akun mahasiswa", { go(Form.Register) }, Modifier.fillMaxWidth(),
                ButtonStyle.Outlined, enabled = !state.busy)
            Text(if (demoMode) "Akun demo tersedia di panduan Phase 3." else "Akun psikolog dan administrator disediakan oleh pengelola.", style = MaterialTheme.typography.bodySmall)
        } else {
            TextButton({ go(Form.Login) }, enabled = !state.busy) { Text("Kembali ke halaman masuk") }
        }
    }
}

@Composable
internal fun ConsentScreen(model: AuthViewModel, state: AuthUiState, safety: () -> Unit) {
    var understood by rememberSaveable { mutableStateOf(false) }
    var agreed by rememberSaveable { mutableStateOf(false) }
    val cancel = { if (!state.busy) model.logout() }
    BackHandler { cancel() }
    AccessPage("Privasi & persetujuan", cancel, safety) {
        Text("Kendalikan datamu", style = MaterialTheme.typography.headlineLarge)
        CalmaCard(style = CardStyle.Secondary) {
            Text("Data sensitif", style = MaterialTheme.typography.titleMedium)
            Text("Hasil pemeriksaan, catatan harian dan diary bersifat pribadi.")
            Text(if (demoMode) "Mode demo · Akun simulasi hanya tersimpan di perangkat ini." else "$modeLabel · Nama dan email sintetis digunakan untuk membuat akun. Konfirmasikan email sebelum masuk.")
        }
        CalmaCheckbox("Saya memahami informasi privasi", understood, { understood = it }, enabled = !state.busy)
        CalmaCheckbox("Saya setuju membuat akun", agreed, { agreed = it }, enabled = !state.busy)
        Text("Berbagi hasil dengan psikolog memerlukan persetujuan terpisah.")
        state.issue?.let { CalmaFeedback(it.message, FeedbackTone.Error) }
        CalmaButton("Setuju & lanjut", { model.consent(understood, agreed) },
            Modifier.fillMaxWidth(), enabled = understood && agreed, loading = state.busy)
        TextButton(cancel, enabled = !state.busy) { Text("Batal dan keluar") }
    }
}
