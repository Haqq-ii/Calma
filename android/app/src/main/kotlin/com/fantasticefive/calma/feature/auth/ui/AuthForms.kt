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

internal enum class Form(val title: String) {
    Login("Masuk"), Register("Daftar"), Reset("Reset kata sandi")
}

internal val AuthIssue.message: String
    get() = when (this) {
        AuthIssue.InvalidName -> "Gunakan nama simulasi sepanjang 2–60 karakter."
        AuthIssue.InvalidEmail -> "Gunakan alamat simulasi dengan akhiran @example.test."
        AuthIssue.ShortPassword -> "Gunakan 8–128 karakter. Hindari sandi akun asli."
        AuthIssue.InvalidCredentials -> "Email atau kata sandi demo belum cocok."
        AuthIssue.Duplicate -> "Akun simulasi sudah tersedia. Silakan masuk."
        AuthIssue.Consent -> "Baca informasi privasi dan tentukan persetujuanmu."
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
        })
        Text("Mode demo · Hanya data simulasi @example.test", style = MaterialTheme.typography.labelMedium)
        if (register) CalmaTextField(name, { name = it; model.clearError() }, "Nama",
            Modifier.testTag("name"), enabled = !state.busy, errorMessage = issue?.takeIf { it == AuthIssue.InvalidName }?.message)
        CalmaTextField(email, { email = it; sent = false; model.clearError() }, "Email",
            Modifier.testTag("email"), enabled = !state.busy,
            errorMessage = issue?.takeIf { it == AuthIssue.InvalidEmail }?.message
                ?: if (sent && DemoInput.emailError(email) != null) AuthIssue.InvalidEmail.message else null,
            options = KeyboardOptions(keyboardType = KeyboardType.Email))
        if (!reset) CalmaPasswordField(password, { password = it; model.clearError() },
            Modifier.testTag("password"), enabled = !state.busy,
            errorMessage = issue?.takeIf { it == AuthIssue.ShortPassword }?.message)
        if (register) Text("Minimal 8 karakter. Jangan gunakan sandi asli.", style = MaterialTheme.typography.bodySmall)
        if (form == Form.Login) TextButton({ go(Form.Reset) }, enabled = !state.busy) { Text("Lupa kata sandi?") }
        if (issue != null && issue !in listOf(AuthIssue.InvalidName, AuthIssue.InvalidEmail, AuthIssue.ShortPassword)) {
            CalmaFeedback(issue.message, FeedbackTone.Error)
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
            Text("Akun demo tersedia di panduan Phase 3.", style = MaterialTheme.typography.bodySmall)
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
            Text("Mode demo · Akun simulasi hanya tersimpan di perangkat ini.")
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
