package com.fantasticefive.calma.feature.auth.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fantasticefive.calma.R
import com.fantasticefive.calma.core.designsystem.*
import com.fantasticefive.calma.feature.baseline.data.BuildInfoRepository
import com.fantasticefive.calma.feature.baseline.ui.BaselineScreen
import com.fantasticefive.calma.feature.baseline.ui.BaselineViewModel

@Composable
internal fun AccessPage(
    title: String? = null,
    back: (() -> Unit)? = null,
    safety: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    OceanBackground {
        Column(
            Modifier.align(Alignment.TopCenter).widthIn(max = Space.contentMax)
                .fillMaxSize().safeDrawingPadding().imePadding().verticalScroll(rememberScrollState())
                .padding(Space.gutter),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    if (back != null) CalmaIconButton("Kembali", back) {
                        Text("←", style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                }
            }
            content()
            if (safety != null) TextButton(onClick = safety) {
                Text("Bantuan segera", color = Ocean.danger)
            }
        }
    }
}

@Composable
internal fun SplashScreen(onStart: () -> Unit, safety: () -> Unit, restoring: Boolean = false, error: String? = null, clear: (() -> Unit)? = null) {
    var info by rememberSaveable { mutableStateOf(false) }
    AccessPage(safety = safety) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Space.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.md),
        ) {
            Box(Modifier.size(Space.mascot).background(Ocean.infoSurface, Corners.hero), contentAlignment = Alignment.Center) {
                CalmaLogo(Modifier.size(Space.wordmark))
            }
            Image(painterResource(R.drawable.calma_wordmark), "Calma", Modifier.width(Space.wordmark * 1.8f))
            Text("Kenali dirimu, selangkah demi\nselangkah.", textAlign = TextAlign.Center)
            Lumi(LumiExpression.Menyapa, Modifier.size(Space.mascot + Space.lg))
            Text(if (demoMode) "Mode demo · Data simulasi" else "$modeLabel · Hanya data sintetis", style = MaterialTheme.typography.labelMedium)
        }
        when {
            error != null -> {
                ErrorState(error, onStart)
                if (clear != null) TextButton(clear) { Text("Hapus sesi di perangkat") }
            }
            restoring -> LoadingState()
            else -> CalmaButton("Mulai", onStart, Modifier.fillMaxWidth())
        }
        TextButton({ info = true }, Modifier.align(Alignment.CenterHorizontally)) { Text("Tentang Calma") }
        if (info) Dialog({ info = false }) {
            val model = viewModel { BaselineViewModel(BuildInfoRepository) }
            val state by model.uiState.collectAsStateWithLifecycle()
            BaselineScreen(state, model::toggleInfo)
        }
    }
}

private data class Intro(val title: String, val focus: String, val detail: String, val caption: String, val face: LumiExpression)

private val pages = listOf(
    Intro("Ruang untuk dirimu.", "Kenali perasaanmu", "Luangkan waktu sejenak untuk memahami kondisi sehari-harimu.",
        "Calma menemanimu mengenali perasaan, tanpa menghakimi.", LumiExpression.Menyapa),
    Intro("Dukungan yang tepat", "Perjalananmu sendiri", "Catat keseharian, temukan refleksi dan dukungan profesional.",
        "Skrining membantu mengenali kebutuhan. Psikolog tetap menentukan penanganan.", LumiExpression.Menemani),
    Intro("Kendali tetap padamu", "Privasi adalah pilihanmu", "Tentukan informasi yang ingin kamu bagikan.",
        "LUMI bukan tenaga profesional. Kamu dapat mengubah persetujuan kapan saja.", LumiExpression.Mendengarkan),
)

@Composable
internal fun OnboardingScreen(login: () -> Unit, register: () -> Unit, safety: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(index > 0) { index-- }
    val page = pages[index]
    val last = index == pages.lastIndex
    AccessPage(safety = safety) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Text("${index + 1} dari 3", style = MaterialTheme.typography.labelSmall)
            pages.indices.forEach {
                val active = it == index
                Spacer(Modifier.size(if (active) Space.lg else Space.xs, Space.xs)
                    .background(if (active) Ocean.primary else Ocean.mist, Corners.pill))
            }
            Spacer(Modifier.weight(1f))
            Text(modeLabel, style = MaterialTheme.typography.labelSmall)
        }
        Text(page.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
        CalmaCard(style = CardStyle.Hero) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text(page.focus, style = MaterialTheme.typography.headlineSmall)
                    Text(page.detail, style = MaterialTheme.typography.bodyMedium, color = Ocean.muted)
                }
                Lumi(page.face, Modifier.fillMaxWidth(.34f))
            }
        }
        Text(page.caption, style = MaterialTheme.typography.bodyMedium)
        CalmaButton(if (last) "Masuk" else "Lanjut", { if (last) login() else index++ }, Modifier.fillMaxWidth())
        CalmaButton(if (last) "Buat akun" else "Lewati", if (last) register else login,
            Modifier.fillMaxWidth(), ButtonStyle.Outlined)
    }
}

@Composable
internal fun SafetyScreen(back: () -> Unit) {
    AccessPage("Bantuan segera", back) {
        Text("Kamu tidak harus menghadapinya sendiri.", style = MaterialTheme.typography.headlineLarge)
        CalmaFeedback(
            "Jika merasa tidak aman atau mungkin menyakiti diri, cari bantuan orang tepercaya dan layanan darurat atau IGD terdekat.",
            FeedbackTone.Error, Modifier.fillMaxWidth(),
        )
        Text("Tidak perlu menunggu skor. Calma bukan layanan darurat dan tidak menyediakan pemantauan 24 jam.")
        Text("$modeLabel · Pencarian psikolog belum tersedia.")
        CalmaButton("Kembali", back, Modifier.fillMaxWidth(), ButtonStyle.Outlined)
    }
}
