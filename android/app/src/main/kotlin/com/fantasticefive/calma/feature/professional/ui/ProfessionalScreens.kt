package com.fantasticefive.calma.feature.professional.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.fantasticefive.calma.core.designsystem.*
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.domain.CommunityFeed
import com.fantasticefive.calma.feature.professional.domain.CommunityStory
import com.fantasticefive.calma.feature.professional.domain.canReadCommunity
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Content slots for the existing guarded student navigation host. */
@Composable
fun SpaceContent(
    session: Session,
    onCare: () -> Unit,
    onCarePlan: () -> Unit,
    onLumi: () -> Unit,
    onCommunity: () -> Unit,
    onHelp: () -> Unit,
) {
    if (!session.canReadCommunity()) {
        EmptyState("Akses ditolak", "Masuk sebagai mahasiswa untuk membuka Space.")
        TextButton(onHelp) { Text("Butuh bantuan segera? ›", color = Ocean.danger) }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Text("Temukan dukungan yang sesuai untukmu.", color = Ocean.muted)
        SpaceCard("Calma Care", "Chat konsultasi, jadwal, dan pendampingan.", "Buka Calma Care ›", onCare)
        SpaceCard("Rencana pendampingan", "Lihat rencana dan aktivitas dari psikolog.", "Lihat rencana ›", onCarePlan)
        CalmaCard(style = CardStyle.Hero) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    Text("Temani aku bercerita", style = OceanType.heroTitle)
                    Text("LUMI adalah teman AI, bukan psikolog.", color = Ocean.muted)
                    TextButton(onLumi, Modifier.heightIn(min = Space.touch)) { Text("Bercerita ›") }
                }
                Lumi(LumiExpression.Beristirahat, Modifier.width(Space.heroLumi))
            }
        }
        SpaceCard("Calma Community", "Berbagi pengalaman dengan nama samaran.", "Jelajahi komunitas ›", onCommunity)
        TextButton(onHelp) { Text("Butuh bantuan segera? ›", color = Ocean.danger) }
    }
}

@Composable
private fun SpaceCard(title: String, subtitle: String, action: String, onClick: () -> Unit) {
    CalmaCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, color = Ocean.muted)
        TextButton(onClick, Modifier.heightIn(min = Space.touch)) { Text(action) }
    }
}

@Composable
fun CommunityContent(session: Session, model: CommunityViewModel, onHelp: () -> Unit) {
    val state by model.state.collectAsStateWithLifecycle()
    LaunchedEffect(session, model) { model.refresh(session) }
    CommunityFeedContent(
        state = if (session.canReadCommunity()) state else CommunityFeed.Denied,
        onRetry = { model.refresh(session) },
        onHelp = onHelp,
    )
}

@Composable
internal fun CommunityFeedContent(state: CommunityFeed, onRetry: () -> Unit, onHelp: () -> Unit) {
    if (state == CommunityFeed.Denied) {
        EmptyState("Akses ditolak", "Community hanya tersedia untuk mahasiswa yang masuk.")
        TextButton(onHelp) { Text("Butuh bantuan segera? ›", color = Ocean.danger) }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Surface(shape = Corners.chart, color = Ocean.primary, contentColor = Ocean.surface) {
            Column(Modifier.fillMaxWidth().padding(Space.md), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text("Ruang untuk saling mendengarkan.", style = MaterialTheme.typography.headlineMedium)
                Text("Berbagi ketika kamu siap. Setiap pengalaman punya ruang.")
                Text("Nama samaran · Dukungan sebaya", style = MaterialTheme.typography.labelMedium)
            }
        }
        Text("Cerita terbaru", style = MaterialTheme.typography.titleLarge)
        when (state) {
            CommunityFeed.Loading -> LoadingState()
            CommunityFeed.Empty -> EmptyState("Belum ada cerita", "Cerita yang telah melalui moderasi akan tampil di sini.")
            CommunityFeed.Unavailable -> EmptyState("Community belum tersedia", "Layanan komunitas belum terhubung.")
            CommunityFeed.Error -> ErrorState("Cerita tidak dapat dimuat. Coba lagi.", onRetry)
            is CommunityFeed.Ready -> {
                Text("DEMO · Cerita sintetis", style = MaterialTheme.typography.labelMedium, color = Ocean.muted)
                state.stories.forEach { StoryCard(it) }
            }
            CommunityFeed.Denied -> Unit
        }
        TextButton(onHelp) { Text("Butuh bantuan segera? ›", color = Ocean.danger) }
    }
}

@Composable
private fun StoryCard(story: CommunityStory) {
    CalmaCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.xs)) {
            Surface(color = Ocean.soft, contentColor = Ocean.primary, shape = Corners.pill) {
                Box(Modifier.size(Space.swatch), contentAlignment = Alignment.Center) {
                    Text(story.pseudonym.take(1), style = MaterialTheme.typography.titleMedium)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(story.pseudonym, style = MaterialTheme.typography.titleMedium)
                Text(story.topic, style = MaterialTheme.typography.labelMedium, color = Ocean.muted)
            }
        }
        Text(story.title, style = MaterialTheme.typography.titleMedium)
        Text(story.excerpt)
    }
}
