package com.fantasticefive.calma.feature.student

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fantasticefive.calma.R
import com.fantasticefive.calma.core.designsystem.*
import com.fantasticefive.calma.navigation.Route
import java.time.LocalDateTime

@Composable
internal fun StudentHome(demo: Boolean, displayName: String?, days: List<DailyEntry> = emptyList(), onMood: ((Mood) -> Unit)? = null, open: (Route) -> Unit) {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay((60 - value.second) * 1000L - value.nano / 1_000_000L)
        }
    }
    val today = Mood.entries.find { mood -> days.any { it.day == now.toLocalDate() && it.mood == mood.level } }
    Text(homeGreeting(now, displayName),
        Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(Space.xxs)) {
        Text(homeDate(now) + if (demo) " · Demo ·" else " ·",
            style = MaterialTheme.typography.bodyMedium, color = Ocean.muted)
        Text("Home", Modifier.testTag("page"), style = MaterialTheme.typography.bodyMedium, color = Ocean.muted)
    }
    CalmaCard(style = CardStyle.Hero) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Column(Modifier.weight(1f)) {
                Text(if (today == null) "Bagaimana perasaanmu hari ini?" else "Check-in hari ini tersimpan", style = OceanType.heroTitle)
                Text("Luangkan waktu sejenak untuk dirimu.", style = OceanType.heroBody, color = Ocean.muted)
                TextButton({ open(Route.DailyCheckIn) }, contentPadding = PaddingValues(Space.micro)) {
                    Text("Mulai check-in ›", style = MaterialTheme.typography.labelMedium)
                }
            }
            Lumi(when (today) {
                Mood.VeryHeavy, Mood.Low -> LumiExpression.Menemani
                Mood.Good, Mood.VeryGood -> LumiExpression.Merayakan
                Mood.Neutral -> LumiExpression.Mendengarkan
                null -> LumiExpression.Menyapa
            }, Modifier.width(Space.heroLumi).aspectRatio(115f / 102f))
        }
    }
    MoodSelector(today, { if (onMood != null) onMood(it) else open(Route.DailyCheckIn) }, labelInset = Space.xxs)
    Text("Akses cepat", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
        listOf(
            Triple("Skrining", R.drawable.home_screening_vector, Route.Mind),
            Triple("Diary", R.drawable.home_diary_vector, Route.Diary),
            Triple("Care", R.drawable.home_care_vector, Route.Care),
            Triple("Explore", R.drawable.nav_explore, Route.Education),
        ).forEach { (label, icon, target) ->
            Surface(onClick = { open(target) }, modifier = Modifier.weight(1f),
                shape = Corners.small, color = Ocean.surface, border = BorderStroke(Space.hairline, Ocean.border)) {
                Column(Modifier.heightIn(min = 60.dp).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
                    Image(painterResource(icon), null, Modifier.size(24.dp))
                    Text(label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Ruang Jeda", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton({ open(Route.Education) }) { Text("Lihat semua ›") }
        }
        Text("Luangkan sedikit waktu untuk dirimu.", style = MaterialTheme.typography.bodySmall)
        if (demo) DemoEditorial() else Text("Belum ada konten publik yang tersedia.")
    }
    TextButton({ open(Route.Progress) }) { Text("Perkembanganmu ›") }
    MoodChart("Mood · 7 hari", if (days.isEmpty()) emptyList() else (6 downTo 0).map { offset ->
        val date = now.toLocalDate().minusDays(offset.toLong())
        val level = days.find { it.day == date }?.mood
        MoodDay(date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.forLanguageTag("id-ID")), Mood.entries.find { it.level == level })
    })
    TextButton({ open(Route.History) }) { Text("Riwayat ›") }
    CalmaCard(style = CardStyle.Secondary) {
        TextButton({ open(Route.Diary) }) { Text("Diary pribadi ›") }
        Text("Catat pikiran dan perasaanmu.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun DemoEditorial() {
    val pages = listOf(
        Triple(R.drawable.home_video, "VIDEO · DEMO", "Ambil jeda dari kesibukanmu"),
        Triple(R.drawable.home_article, "ARTIKEL · DEMO", "Jeda kecil bukan berarti malas"),
        Triple(R.drawable.home_audio, "AUDIO · DEMO", "Suasana hujan"),
    )
    val pager = rememberPagerState { pages.size }
    HorizontalPager(pager) { index ->
        val (image, label, title) = pages[index]
        Column(verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
            Image(painterResource(image), null, Modifier.fillMaxWidth().aspectRatio(350f / 126f).clip(Corners.small),
                contentScale = ContentScale.Crop)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Ocean.primary)
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(listOf("Latihan grounding untuk refleksi.", "Kenali manfaat mengambil jeda.", "Temani waktu istirahatmu.")[index],
                style = MaterialTheme.typography.bodySmall)
        }
    }
    Text("Geser untuk pilihan berikutnya · ${pager.currentPage + 1}/3", style = MaterialTheme.typography.labelSmall)
}
