package com.fantasticefive.calma.feature.professional.data

import com.fantasticefive.calma.BuildConfig
import com.fantasticefive.calma.feature.auth.data.Session
import com.fantasticefive.calma.feature.professional.domain.CommunityFeed
import com.fantasticefive.calma.feature.professional.domain.CommunityStory
import com.fantasticefive.calma.feature.professional.domain.canReadCommunity

interface CommunityRepository {
    suspend fun feed(session: Session): CommunityFeed
}

fun createCommunityRepository(): CommunityRepository =
    if (BuildConfig.CALMA_MODE == "demo") DemoCommunityRepository() else UnavailableCommunityRepository()

/** Synthetic stories are available exclusively in the locally selected demo environment. */
class DemoCommunityRepository(
    private val stories: List<CommunityStory> = DemoStories,
) : CommunityRepository {
    override suspend fun feed(session: Session): CommunityFeed {
        if (!session.canReadCommunity()) return CommunityFeed.Denied
        return if (stories.isEmpty()) CommunityFeed.Empty
        else CommunityFeed.Ready(stories.sortedByDescending { it.publishedAtMillis })
    }
}

class UnavailableCommunityRepository : CommunityRepository {
    override suspend fun feed(session: Session): CommunityFeed =
        if (session.canReadCommunity()) CommunityFeed.Unavailable else CommunityFeed.Denied
}

private val DemoStories = listOf(
    CommunityStory("demo-01", "Senja", "Tekanan akademik", "Belajar untuk menghargai proses",
        "Aku mencoba beristirahat sejenak dan menerima bahwa setiap orang punya waktunya sendiri.", 2000),
    CommunityStory("demo-02", "Biru", "Istirahat & keseimbangan", "Hari ini akhirnya bisa istirahat",
        "Setelah beberapa hari mengerjakan tugas, aku menyisihkan waktu untuk kegiatan yang kusukai.", 1000),
)
