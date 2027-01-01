package com.fantasticefive.calma.feature.student

import androidx.compose.runtime.*
import com.fantasticefive.calma.feature.auth.data.AuthFailure
import com.fantasticefive.calma.feature.auth.data.Profile
import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.forLanguageTag("id-ID"))

internal fun homeDate(now: LocalDateTime): String = now.format(dateFormat)

internal fun homeGreeting(now: LocalDateTime, name: String?): String {
    val period = when (now.hour) {
        in 5..10 -> "pagi"
        in 11..14 -> "siang"
        in 15..17 -> "sore"
        else -> "malam"
    }
    val suffix = name?.trim()?.takeIf { it.isNotEmpty() }?.let { ", $it" }.orEmpty()
    return "Selamat $period$suffix."
}

/** A new login receives fresh composition state even if its profile request is still pending. */
@Composable
internal fun homeDisplayName(session: Session, demo: Boolean, load: suspend () -> Profile?): String? =
    key(session, demo) {
        val active = session as? Session.Active
        when {
            active?.role != Role.Student -> null
            demo -> if (active.account == "mahasiswa@example.test") "Aruna" else null
            else -> produceState<String?>(null) {
                val profile = try { load() } catch (_: AuthFailure) { null }
                value = profile?.takeIf { it.id == active.account && it.role == "student" }?.display_name
            }.value
        }
    }
