package com.fantasticefive.calma.feature.professional

import com.fantasticefive.calma.feature.auth.data.Role
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.data.DemoCommunityRepository
import com.fantasticefive.calma.feature.professional.data.UnavailableCommunityRepository
import com.fantasticefive.calma.feature.professional.domain.CommunityFeed
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class CommunityRepositoryTest {
    private val student = Session.Active("demo-student", Role.Student, "session")

    @Test fun studentSeesChronologicalSyntheticFeed() = runBlocking {
        val result = DemoCommunityRepository().feed(student) as CommunityFeed.Ready
        assertEquals(listOf("demo-01", "demo-02"), result.stories.map { it.id })
        assertEquals(listOf("Senja", "Biru"), result.stories.map { it.pseudonym })
    }

    @Test fun emptyFeedAndUnavailableOnlineAreExplicit() = runBlocking {
        assertEquals(CommunityFeed.Empty, DemoCommunityRepository(emptyList()).feed(student))
        assertEquals(CommunityFeed.Unavailable, UnavailableCommunityRepository().feed(student))
    }

    @Test fun nonStudentSessionsCannotReadCommunity() = runBlocking {
        val denied = listOf(Session.Guest, Session.PendingConsent, Session.Restoring,
            student.copy(role = Role.Admin), student.copy(role = Role.Psychologist))
        for (session in denied) {
            assertEquals(CommunityFeed.Denied, DemoCommunityRepository().feed(session))
            assertEquals(CommunityFeed.Denied, UnavailableCommunityRepository().feed(session))
        }
    }
}
